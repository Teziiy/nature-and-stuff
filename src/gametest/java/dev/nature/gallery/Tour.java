package dev.nature.gallery;

import dev.nature.client.Calm;
import dev.nature.client.Critters;
import dev.nature.client.Flowers;
import dev.nature.client.NatureClient;
import dev.nature.client.NatureConfig;
import dev.nature.client.Reactions;
import dev.nature.client.Seasons;
import dev.nature.client.Species;
import dev.nature.client.Wildlife;
import dev.nature.client.critter.Bat;
import dev.nature.client.critter.Ants;
import dev.nature.client.critter.Fox;
import dev.nature.client.critter.Geese;
import dev.nature.client.critter.Hedgehog;
import dev.nature.client.critter.Kingfisher;
import dev.nature.client.critter.Ladybird;
import dev.nature.client.critter.Roost;
import dev.nature.client.critter.Snail;
import dev.nature.client.critter.Swallow;
import dev.nature.client.critter.Tadpole;
import dev.nature.client.critter.Tracks;
import dev.nature.client.critter.Wisp;
import dev.nature.client.critter.Bee;
import dev.nature.client.critter.Beetle;
import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Crab;
import dev.nature.client.critter.Cricket;
import dev.nature.client.critter.Critter;
import dev.nature.client.critter.Dragonfly;
import dev.nature.client.critter.Duck;
import dev.nature.client.critter.Firefly;
import dev.nature.client.critter.Fish;
import dev.nature.client.critter.Frog;
import dev.nature.client.critter.Glowworm;
import dev.nature.client.critter.Hare;
import dev.nature.client.critter.Lizard;
import dev.nature.client.critter.Mole;
import dev.nature.client.critter.Mouse;
import dev.nature.client.critter.Nest;
import dev.nature.client.critter.Spider;
import dev.nature.client.critter.Squirrel;
import dev.nature.client.critter.Worm;
import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * /nature tour: builds a small showcase area at your feet (a tree, a pond with a beach, a flower
 * meadow, a farm with a fence, snow and desert patches and a little cave) and then shows every
 * critter one at a time in its proper setting. ] = next, [ = back, \ = show it again.
 *
 * Needs a single-player world with cheats on (it builds with ordinary commands); a Creative superflat
 * world is ideal. The critters themselves are still purely client-side.
 */
public final class Tour {
	private static final RandomSource R = RandomSource.create();
	private static final Species[] ORDER = Species.values();

	// Station centres, relative to the origin.
	static final int TREE_X = -14, TREE_Z = 8;
	static final int POND_X = 0, POND_Z = 8;
	static final int MEADOW_X = 14, MEADOW_Z = 8;
	static final int PATCH_X = -14, PATCH_Z = -10;
	static final int CAVE_X = 0, CAVE_Z = -10;
	static final int FARM_X = 14, FARM_Z = -10;
	static final int FIRE_X = 20, FIRE_Z = 2;
	static final int DOOR_X = -7, DOOR_Z = -10;
	static final int BELL_X = -11, BELL_Z = 3;

	/** Stops after the critters: things wildlife does in answer to you, the seasons and storms. */
	enum Scene {
		FEEDING("Feeding time", "Drop bread or seeds and songbirds come down to peck, while ducks paddle over to food by the water. Your own items are left alone."),
		FISHING("Fishing company", "Fish nose at your bobber and a heron may land nearby to watch. When you reel in, it stabs the water and makes off with a fish. Your catch is never affected."),
		CAMPFIRE("Campfire at night", "Moths gather over a lit campfire, and bats swoop through after them."),
		DOOR("Old doors", "Opening a door or trapdoor now and then disturbs a spider in the frame or sends a woodlouse scuttling out."),
		BELL("Bells and note blocks", "Ringing a bell or playing a note block sends birds up out of the trees."),
		GARDEN("Gardening", "Sparrows drop in on fresh seed, crows come to newly tilled soil, a robin follows your digging for worms, and bees visit crops in flower."),
		SEASONS("Seasons", "Seasons turn every few in-game days: spring nests and babies, summer insects, autumn geese and acorn-burying squirrels, winter fluffed-up birds and tracks in the snow."),
		STORM("Thunderstorms", "When a thunderstorm comes over, everything goes into hiding. Once it passes, it all comes back out together.");

		final String title;
		final String description;

		Scene(String title, String description) {
			this.title = title;
			this.description = description;
		}
	}

	private static final Scene[] SCENES = Scene.values();
	private static final int STOPS = ORDER.length + SCENES.length;

	/** Things the current scene does a little later (a heron flying in, the storm breaking...). */
	private static final java.util.List<Object[]> LATER = new java.util.ArrayList<>();
	private static int sceneTicks;

	private static void later(int ticks, Runnable r) {
		LATER.add(new Object[] {ticks, r});
	}

	private static Scene scene() {
		return index >= ORDER.length ? SCENES[index - ORDER.length] : null;
	}

	private static String stopTitle() {
		Scene sc = scene();
		return sc != null ? sc.title : ORDER[index].title;
	}

	private static String stopDescription() {
		Scene sc = scene();
		return sc != null ? sc.description : ORDER[index].description;
	}

	private static boolean active;
	static BlockPos origin;
	static int y0;
	private static int index;
	private static final Deque<String> COMMANDS = new ArrayDeque<>();
	/** Ticks until the current critter is put out (after the teleport and time change have landed). */
	private static int demoIn = -1;
	/** Ticks during which block changes are ignored (the build itself must not scare anything). */
	private static int quietTicks;
	private static int hintTicks;
	/** Runs a command on the test server (set by the gallery capture). */
	public static java.util.function.Consumer<String> runner = c -> {};

	private Tour() {}

	public static boolean active() {
		return active;
	}

	/** Block changes are ignored while the tour builds its area. */
	public static boolean quiet() {
		return quietTicks > 0;
	}

	public static void start(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			return;
		}
		origin = p.blockPosition();
		y0 = origin.getY() - 1;
		index = 0;
		active = true;
		COMMANDS.clear();
		build();
		quietTicks = 80;
		demoIn = -1;
		Critters.removeAll();
		cmd("gamemode creative");
		cmd("weather clear");
		show(0, 60);
	}

	/** Picks the tour up again after stop(), on the same set (the showcase capture uses this). */
	/** Ignore block changes for a while (set dressing must not scare anything). */
	public static void quietFor(int ticks) {
		quietTicks = Math.max(quietTicks, ticks);
	}

	public static void resume() {
		active = true;
	}

	public static void stop(Minecraft mc) {
		active = false;
		COMMANDS.clear();
		demoIn = -1;
		if (mc.player != null) {
			mc.player.sendSystemMessage(Component.literal("Nature tour ended. Wildlife spawns normally again."));
		}
	}

	private static void cmd(String c) {
		COMMANDS.add(c);
	}

	private static String at(int dx, int dy, int dz) {
		return (origin.getX() + dx) + " " + (y0 + dy) + " " + (origin.getZ() + dz);
	}

	private static void fill(int x1, int y1, int z1, int x2, int y2, int z2, String block) {
		cmd("fill " + at(x1, y1, z1) + " " + at(x2, y2, z2) + " " + block);
	}

	private static void set(int x, int y, int z, String block) {
		cmd("setblock " + at(x, y, z) + " " + block);
	}

	/** The showcase area: flat ground with six little habitats. */
	private static void build() {
		fill(-22, 1, -22, 22, 12, 22, "air");
		fill(-22, 13, -22, 22, 24, 22, "air");
		fill(-22, -3, -22, 22, -1, 22, "dirt");
		fill(-22, 0, -22, 22, 0, 22, "grass_block");

		// Tree: a trunk with a full, permanent crown.
		fill(TREE_X, 1, TREE_Z, TREE_X, 6, TREE_Z, "oak_log");
		fill(TREE_X - 2, 4, TREE_Z - 2, TREE_X + 2, 6, TREE_Z + 2, "oak_leaves[persistent=true] replace air");
		fill(TREE_X - 1, 7, TREE_Z - 1, TREE_X + 1, 8, TREE_Z + 1, "oak_leaves[persistent=true] replace air");
		// Two leafy bushes at eye level for the nests.
		fill(TREE_X - 4, 1, TREE_Z - 3, TREE_X - 4, 2, TREE_Z - 3, "oak_leaves[persistent=true]");
		fill(TREE_X + 4, 1, TREE_Z - 3, TREE_X + 4, 2, TREE_Z - 3, "oak_leaves[persistent=true]");

		// Pond, two deep with a shallow east edge for the heron, lily pads and a sandy beach behind.
		fill(POND_X - 3, -1, POND_Z - 3, POND_X + 3, 0, POND_Z + 3, "water");
		fill(POND_X + 3, -1, POND_Z - 3, POND_X + 3, -1, POND_Z + 3, "dirt");
		fill(POND_X - 3, -2, POND_Z - 3, POND_X + 3, -2, POND_Z + 3, "dirt");
		set(POND_X - 1, 1, POND_Z, "lily_pad");
		set(POND_X + 1, 1, POND_Z - 2, "lily_pad");
		set(POND_X - 2, 1, POND_Z + 2, "lily_pad");
		fill(POND_X - 4, 0, POND_Z + 4, POND_X + 4, 0, POND_Z + 7, "sand");
		fill(POND_X - 4, 1, POND_Z, POND_X - 4, 2, POND_Z, "oak_fence");

		// Meadow: grass and flowers, with a lantern on a post for the moths.
		fill(MEADOW_X - 3, 1, MEADOW_Z - 3, MEADOW_X + 3, 1, MEADOW_Z + 3, "short_grass");
		String[] flowers = {"poppy", "dandelion", "cornflower", "allium", "oxeye_daisy", "azure_bluet", "orange_tulip", "pink_tulip", "lily_of_the_valley"};
		int f = 0;
		for (int dx = -3; dx <= 3; dx += 2) {
			for (int dz = -3; dz <= 3; dz += 2) {
				set(MEADOW_X + dx + (dz % 4 == 1 ? 1 : 0), 1, MEADOW_Z + dz, flowers[f++ % flowers.length]);
			}
		}
		fill(MEADOW_X + 4, 1, MEADOW_Z, MEADOW_X + 4, 2, MEADOW_Z, "oak_fence");
		set(MEADOW_X + 4, 3, MEADOW_Z, "lantern");

		// Farm: wheat around a water source, an empty front row, and a fence in front for songbirds.
		fill(FARM_X - 3, 0, FARM_Z - 2, FARM_X + 3, 0, FARM_Z + 3, "farmland[moisture=7]");
		set(FARM_X, 0, FARM_Z + 1, "water");
		fill(FARM_X - 3, 1, FARM_Z - 1, FARM_X + 3, 1, FARM_Z + 3, "wheat[age=7]");
		set(FARM_X, 1, FARM_Z + 1, "air");
		fill(FARM_X - 5, 1, FARM_Z - 4, FARM_X + 5, 1, FARM_Z - 4, "oak_fence");

		// Snow (west half) and desert sand and terracotta (east half).
		fill(PATCH_X - 4, 0, PATCH_Z - 3, PATCH_X - 1, 0, PATCH_Z + 3, "snow_block");
		fill(PATCH_X + 1, 0, PATCH_Z - 3, PATCH_X + 4, 0, PATCH_Z + 3, "sand");
		fill(PATCH_X + 3, 0, PATCH_Z + 1, PATCH_X + 4, 0, PATCH_Z + 3, "terracotta");

		// Cave: a hollow stone box, open at the front.
		fill(CAVE_X - 3, 1, CAVE_Z - 3, CAVE_X + 3, 5, CAVE_Z + 3, "stone hollow");
		fill(CAVE_X - 1, 2, CAVE_Z - 3, CAVE_X + 1, 3, CAVE_Z - 3, "air");
		set(CAVE_X + 2, 2, CAVE_Z + 2, "torch"); // the roosting bats stir in its light

		// A row of potatoes in flower at the back of the farm, for the bees.
		fill(FARM_X - 3, 1, FARM_Z + 3, FARM_X + 3, 1, FARM_Z + 3, "potatoes[age=7]");
		// A campfire, an old door in a mossy frame, and a bell.
		set(FIRE_X, 1, FIRE_Z, "campfire[lit=true]");
		fill(DOOR_X - 1, 1, DOOR_Z, DOOR_X + 1, 3, DOOR_Z, "mossy_cobblestone");
		set(DOOR_X, 1, DOOR_Z, "oak_door[half=lower,facing=north,open=false]");
		set(DOOR_X, 2, DOOR_Z, "oak_door[half=upper,facing=north,open=false]");
		set(BELL_X, 1, BELL_Z, "bell[attachment=floor,facing=north]");
		if (dressed) {
			dress();
		}
	}


	/** Set on by the showcase capture: makes the area look like a woodland glade rather than a test site. */
	static boolean dressed;

	/** Softens the build: a rounder pond with reeds and weed, real trees behind, grass and flowers between the stations. */
	private static void dress() {
		RandomSource r = RandomSource.create(42);
		// Round the pond's corners and give it a shore.
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				set(POND_X + 3 * sx, 0, POND_Z + 3 * sz, "grass_block");
				set(POND_X + 3 * sx, -1, POND_Z + 3 * sz, "dirt");
			}
		}
		set(POND_X - 4, 0, POND_Z - 2, "gravel");
		set(POND_X - 4, 0, POND_Z + 2, "gravel");
		set(POND_X + 4, 0, POND_Z - 1, "mud");
		set(POND_X + 4, 0, POND_Z + 1, "mud");
		set(POND_X - 2, -1, POND_Z - 1, "seagrass");
		set(POND_X, -1, POND_Z + 1, "seagrass");
		set(POND_X + 1, -1, POND_Z - 1, "seagrass");
		fill(POND_X + 4, 1, POND_Z - 3, POND_X + 4, 2, POND_Z - 3, "sugar_cane");
		fill(POND_X - 3, 1, POND_Z + 4, POND_X - 3, 3, POND_Z + 4, "sugar_cane");
		// Trees all round the edge of the glade, so every shot has woodland behind it.
		int[][] trees = {{-20, 19}, {-9, 20}, {-2, 19}, {7, 20}, {19, 19}, {-21, 0}, {21, -8}, {-20, -20}, {-6, -21}, {7, -20}, {20, -19}, {-21, 12}, {21, 12}};
		for (int i = 0; i < trees.length; i++) {
			cmd("place feature minecraft:" + (i % 3 == 1 ? "fancy_oak" : "birch") + " " + at(trees[i][0], 1, trees[i][1]));
		}
		// Grass, ferns and the odd flower between the stations.
		String[] tufts = {"short_grass", "short_grass", "short_grass", "fern", "short_grass", "dandelion", "poppy", "short_grass"};
		for (int i = 0; i < 420; i++) {
			int dx = r.nextInt(45) - 22;
			int dz = r.nextInt(45) - 22;
			if (busy(dx, dz)) {
				continue;
			}
			set(dx, 1, dz, tufts[r.nextInt(tufts.length)] + " keep");
		}
		// A fuller meadow: tall grass and lilacs round its edge.
		for (int i = 0; i < 8; i++) {
			int dx = MEADOW_X + (i % 2 == 0 ? -4 : 4) + (i / 4);
			int dz = MEADOW_Z - 3 + (i % 4) * 2;
			String plant = i % 3 == 0 ? "lilac" : i % 3 == 1 ? "rose_bush" : "tall_grass";
			set(dx, 1, dz, plant + "[half=lower]");
			set(dx, 2, dz, plant + "[half=upper]");
		}
		// The cave mound: moss and grass over the stone.
		fill(CAVE_X - 3, 6, CAVE_Z - 3, CAVE_X + 3, 6, CAVE_Z + 3, "grass_block");
		fill(CAVE_X - 3, 1, CAVE_Z - 3, CAVE_X + 3, 5, CAVE_Z + 3, "mossy_cobblestone replace stone");
		fill(CAVE_X - 2, 5, CAVE_Z - 2, CAVE_X + 2, 5, CAVE_Z + 2, "stone");
		fill(CAVE_X - 3, 1, CAVE_Z - 3, CAVE_X + 3, 4, CAVE_Z - 3, "cobblestone replace mossy_cobblestone");
		fill(CAVE_X - 1, 2, CAVE_Z - 3, CAVE_X + 1, 3, CAVE_Z - 3, "air");
		// The bell up on a post, at eye level, and a path of fallen leaves along the glade to run down.
		set(BELL_X, 1, BELL_Z, "oak_fence");
		set(BELL_X, 2, BELL_Z, "bell[attachment=floor,facing=north]");
		fill(-19, 1, -3, 19, 1, -1, "leaf_litter[segment_amount=4,facing=north]");
	}

	/** Near a station, where the set has to stay as built. */
	private static boolean busy(int dx, int dz) {
		int[][] spots = {{TREE_X, TREE_Z, 5}, {POND_X, POND_Z, 5}, {MEADOW_X, MEADOW_Z, 5}, {PATCH_X, PATCH_Z, 5}, {CAVE_X, CAVE_Z, 4},
			{FARM_X, FARM_Z, 6}, {FIRE_X, FIRE_Z, 2}, {DOOR_X, DOOR_Z, 2}, {BELL_X, BELL_Z, 2}};
		for (int[] s : spots) {
			if (Math.abs(dx - s[0]) <= s[2] && Math.abs(dz - s[1]) <= s[2]) {
				return true;
			}
		}
		return false;
	}

	/** Go to critter i: teleport to its viewpoint, set day or night, then put it out after a moment. */
	/** How many stops there are: every critter, then the scenes. */
	public static int stops() {
		return STOPS;
	}

	/** A short file-name-friendly name for stop i. */
	public static String key(int i) {
		return i >= ORDER.length ? SCENES[i - ORDER.length].name().toLowerCase(java.util.Locale.ROOT) : ORDER[i].key();
	}

	/** True once the current stop's critters are out and nothing is waiting to be built. */
	public static boolean ready() {
		return active && demoIn < 0 && COMMANDS.isEmpty();
	}

	/** How long the current stop's scene still has to run (its last timed action), in ticks. */
	public static int sceneLeft() {
		int last = 0;
		for (Object[] e : LATER) {
			last = Math.max(last, (Integer) e[0]);
		}
		return Math.max(0, last - sceneTicks);
	}

	/** Stop index of a critter or scene by its key. */
	public static int indexOf(String key) {
		for (int i = 0; i < STOPS; i++) {
			if (key(i).equals(key)) {
				return i;
			}
		}
		throw new IllegalArgumentException(key);
	}

	public static void show(int i, int delay) {
		index = Math.floorMod(i, STOPS);
		LATER.clear();
		sceneTicks = 0;
		Scene sc = scene();
		if (sc != null) {
			showScene(sc, delay);
			return;
		}
		Species s = ORDER[index];
		Vec3 focus = focus(s);
		double dist = viewDistance(s);
		double vx = focus.x;
		double vz = focus.z - dist;
		cmd("tp @s " + fmt(vx) + " " + (y0 + 1) + " " + fmt(vz) + " 0 " + (s == Species.GEESE ? -40 : s == Species.LADYBIRD ? 8 : dist < 5 ? 35 : 15));
		cmd("time set " + (night(s) ? "midnight" : "noon"));
		cmd("weather clear"); // a thunderstorm would send everything into hiding
		Critters.removeAll();
		demoIn = delay;
	}

	/** Go to a scene stop: like show(), with its own viewpoint, time of day and starting state. */
	private static void showScene(Scene sc, int delay) {
		double fx;
		double fz;
		double dist;
		int pitch = 15;
		boolean night = false;
		switch (sc) {
			case FEEDING -> { fx = POND_X - 4; fz = POND_Z - 2; dist = 6.0; }
			case FISHING -> { fx = POND_X + 1; fz = POND_Z; dist = 7.0; }
			case CAMPFIRE -> { fx = FIRE_X; fz = FIRE_Z; dist = 6.5; night = true; }
			case DOOR -> { fx = DOOR_X; fz = DOOR_Z; dist = 4.5; pitch = 10; }
			case BELL -> { fx = BELL_X - 1; fz = BELL_Z + 1; dist = 8.0; pitch = -15; }
			case GARDEN -> { fx = FARM_X; fz = FARM_Z; dist = 7.0; pitch = 25; }
			case SEASONS -> { fx = TREE_X; fz = TREE_Z - 3; dist = 7.0; pitch = -5; }
			default -> { fx = MEADOW_X; fz = MEADOW_Z; dist = 7.0; }
		}
		cmd("tp @s " + fmt(wx(fx)) + " " + (y0 + 1) + " " + fmt(wz(fz) - dist) + " 0 " + pitch);
		cmd("time set " + (night ? "midnight" : "noon"));
		cmd("weather clear");
		if (sc == Scene.DOOR) {
			// Close the door again, ready to be opened.
			cmd("setblock " + at(DOOR_X, 1, DOOR_Z) + " oak_door[half=lower,facing=north,open=false]");
			cmd("setblock " + at(DOOR_X, 2, DOOR_Z) + " oak_door[half=upper,facing=north,open=false]");
		}
		Critters.removeAll();
		demoIn = delay;
	}

	private static void say(LocalPlayer p, String text) {
		p.sendSystemMessage(Component.literal(text).withStyle(ChatFormatting.AQUA));
	}

	/** Act the scene out. */
	private static void sceneDemo(Scene sc, ClientLevel level, LocalPlayer p) {
		double y = y0 + 1;
		double px = p.getX();
		double pz = p.getZ();
		switch (sc) {
			case FEEDING -> {
				double cx = wx(POND_X - 5);
				double cz = wz(POND_Z - 2);
				add(new Crumbs(level, cx, y, cz));
				// Ducks across the pond paddle over to the edge nearest the crumbs.
				Duck hen = new Duck(level, wx(POND_X + 2), y0 + 0.9, wz(POND_Z + 2), Duck.Kind.HEN);
				add(hen);
				for (int i = 0; i < 2; i++) {
					Duck d = new Duck(level, wx(POND_X + 2) + 0.5 * (i + 1), y0 + 0.9, wz(POND_Z + 2), Duck.Kind.DUCKLING);
					d.follow(hen, i);
					add(d);
				}
				Duck drake = new Duck(level, wx(POND_X + 1), y0 + 0.9, wz(POND_Z + 3), Duck.Kind.DRAKE);
				add(drake);
				hen.feed(wx(POND_X - 3), wz(POND_Z - 2));
				drake.feed(wx(POND_X - 3) + 0.4, wz(POND_Z - 1.6));
				// Songbirds fly down to peck.
				Bird.Kind[] kinds = {Bird.Kind.SPARROW, Bird.Kind.ROBIN, Bird.Kind.SPARROW, Bird.Kind.GOLDFINCH};
				for (int i = 0; i < kinds.length; i++) {
					final Bird.Kind k = kinds[i];
					final double lx = cx + Math.sin(i * 1.7) * 0.7;
					final double lz = cz + Math.cos(i * 1.7) * 0.7;
					later(20 + i * 25, () -> add(Bird.visitor(level, new Vec3(lx - 6 - R.nextFloat() * 4, y + 5, lz + 8), new Vec3(lx, y, lz), k, 1.8F, 20 * 60).watching(cx, cz)));
				}
			}
			case FISHING -> {
				double bx = wx(POND_X + 1);
				double bz = wz(POND_Z);
				Bobber bobber = new Bobber(level, bx, y0 + 0.88, bz);
				add(bobber);
				for (int i = 0; i < 6; i++) {
					add(new Fish(level, wx(POND_X - 2) + R.nextFloat() * 4, y0 - 0.4, wz(POND_Z - 2) + R.nextFloat() * 4, Fish.Kind.values()[i % Fish.Kind.values().length]));
				}
				later(60, () -> {
					say(p, "A heron flies in to watch...");
					add(Bird.visitor(level, new Vec3(wx(POND_X + 16), y + 8, wz(POND_Z + 10)), new Vec3(wx(POND_X + 3), y0 + 0.02, wz(POND_Z + 2)), Bird.Kind.HERON, 3.5F, 20 * 120).watching(bx, bz));
				});
				later(340, () -> {
					say(p, "...and when the line is reeled in, it pinches a fish.");
					bobber.reel();
				});
			}
			case CAMPFIRE -> {
				double cx = wx(FIRE_X);
				double cz = wz(FIRE_Z);
				for (int i = 0; i < 5; i++) {
					Butterfly m = new Butterfly(level, cx + R.nextFloat() * 4 - 2, y + 1.5 + R.nextFloat(), cz + R.nextFloat() * 4 - 2, Butterfly.Kind.MOTH);
					m.attractTo(cx, y + 1.6, cz);
					add(m);
				}
				for (int i = 0; i < 4; i++) {
					final int side = i % 2 == 0 ? 1 : -1;
					later(30 + i * 90, () -> add(new Bat(level, cx - side * 10, y + 3, cz + 1).burst(cx - side * 14, y + 3, cz + 1)));
				}
			}
			case DOOR -> {
				double dx = wx(DOOR_X);
				double dz = wz(DOOR_Z);
				later(30, () -> {
					say(p, "The door creaks open...");
					cmd("setblock " + at(DOOR_X, 1, DOOR_Z) + " oak_door[half=lower,facing=north,open=true]");
					cmd("setblock " + at(DOOR_X, 2, DOOR_Z) + " oak_door[half=upper,facing=north,open=true]");
				});
				later(40, () -> {
					add(new Spider(level, dx + 0.2, y0 + 3, dz - 0.3));
					add(new Beetle(level, dx - 0.2, y + 0.01, dz - 0.6, true, dx, dz + 3));
					add(new Beetle(level, dx + 0.3, y + 0.01, dz - 0.7, true, dx, dz + 3));
				});
			}
			case BELL -> {
				// Birds about the tree; then the bell rings.
				for (int i = 0; i < 4; i++) {
					Bird b = Bird.sitting(level, new Vec3(wx(TREE_X - 1) + i * 0.7, y0 + 9, wz(TREE_Z - 1)), Wildlife.songbird(level, p.blockPosition(), R));
					b.lookAt(px, pz);
					add(b);
				}
				add(Bird.sitting(level, new Vec3(wx(TREE_X - 4), y0 + 3, wz(TREE_Z - 3)), Bird.Kind.ROBIN));
				add(Bird.sitting(level, new Vec3(wx(TREE_X + 4), y0 + 3, wz(TREE_Z - 3)), Bird.Kind.BLUE_TIT));
				later(80, () -> {
					say(p, "Ding!");
					double bx = wx(BELL_X);
					double bz = wz(BELL_Z);
					for (int i = 0; i < 6; i++) {
						level.addParticle(net.minecraft.core.particles.ParticleTypes.NOTE, bx + R.nextFloat() - 0.5, y + 1.2 + R.nextFloat() * 0.5, bz + R.nextFloat() - 0.5, R.nextFloat(), 0.0, 0.0);
					}
					Critters.scare(bx, y + 0.5, bz, 14.0, 0.9F);
					Reactions.burstFromTrees(level, new BlockPos(origin.getX() + TREE_X, y0 + 5, origin.getZ() + TREE_Z), 3, 3, bx, y + 0.5, bz);
				});
			}
			case GARDEN -> {
				// Bees on the potatoes in flower.
				for (int dx = -2; dx <= 2; dx += 2) {
					add(Bee.working(level, new BlockPos(origin.getX() + FARM_X + dx, y0 + 1, origin.getZ() + FARM_Z + 3)));
				}
				// Sparrows come to the fresh seed row, a crow to the tilled soil.
				for (int i = 0; i < 2; i++) {
					final double lx = wx(FARM_X - 1.5 + i * 1.5);
					later(20 + i * 30, () -> add(Bird.visitor(level, new Vec3(lx - 8, y + 6, wz(FARM_Z + 10)), new Vec3(lx, y0 + 0.9375, wz(FARM_Z - 2)), Bird.Kind.SPARROW, 2.0F, 20 * 60).watching(lx, wz(FARM_Z - 1))));
				}
				later(90, () -> add(Bird.visitor(level, new Vec3(wx(FARM_X + 12), y + 7, wz(FARM_Z + 6)), new Vec3(wx(FARM_X + 2.5), y0 + 0.9375, wz(FARM_Z - 2)), Bird.Kind.CROW, 3.0F, 20 * 60).watching(wx(FARM_X + 2.5), wz(FARM_Z - 1))));
				// Worms turned up by digging, and a robin come to snatch them.
				for (int i = 0; i < 3; i++) {
					add(new Worm(level, px - 1 + i, y, pz + 2.6 + (i % 2) * 0.4));
				}
				later(130, () -> add(Bird.visitor(level, new Vec3(px - 8, y + 6, pz + 8), new Vec3(px - 2, y, pz + 3), Bird.Kind.ROBIN, 1.6F, 20 * 60).gardener()));
			}
			case SEASONS -> {
				say(p, "This world is in " + Seasons.current().title.toLowerCase(java.util.Locale.ROOT)
					+ (NatureConfig.seasons ? " (each season lasts " + NatureConfig.seasonDays + " days)." : " (seasons are switched off in the settings)."));
				// Spring: a nest of chicks with a parent.
				Nest nest = new Nest(level, new BlockPos(origin.getX() + TREE_X - 4, y0 + 2, origin.getZ() + TREE_Z - 3), Bird.Kind.ROBIN, false);
				add(nest);
				nest.withParent();
				// Autumn: a squirrel burying an acorn.
				Squirrel sq = new Squirrel(level, wx(TREE_X - 0.5), y, wz(TREE_Z - 5), Squirrel.Kind.RED).burying();
				sq.lookAt(px, pz);
				add(sq);
				// Winter: a bird fluffed up against the cold.
				Bird cold = Bird.sitting(level, new Vec3(wx(TREE_X + 2), y, wz(TREE_Z - 5)), Bird.Kind.ROBIN).puffed();
				cold.lookAt(px, pz);
				add(cold);
				// Autumn and spring: geese passing over.
				later(40, () -> add(new Geese(level, wx(TREE_X - 45), y + 10, wz(TREE_Z + 6), Mth.HALF_PI)));
			}
			case STORM -> {
				java.util.List<BlockPos> free = Flowers.freeAround(level, new BlockPos(origin.getX() + MEADOW_X, y0 + 1, origin.getZ() + MEADOW_Z), 3);
				Runnable fill = () -> {
					for (int i = 0; i < Math.min(5, free.size()); i++) {
						add(Butterfly.resting(level, free.get(i), Butterfly.Kind.PEACOCK));
					}
					for (int i = 0; i < 4; i++) {
						add(new Butterfly(level, wx(MEADOW_X - 2 + i), y + 1.2 + R.nextFloat(), wz(MEADOW_Z - 1), Wildlife.butterfly(level, p.blockPosition(), R)));
					}
					for (int i = 0; i < 2; i++) {
						Bird b = Bird.sitting(level, new Vec3(wx(MEADOW_X - 1 + i * 2), y, wz(MEADOW_Z - 4)), Bird.Kind.SPARROW);
						b.lookAt(px, pz);
						add(b);
					}
					add(new Bee(level, wx(MEADOW_X + 1), y + 0.8, wz(MEADOW_Z)));
				};
				fill.run();
				later(80, () -> {
					say(p, "A thunderstorm rolls in, and everything takes cover...");
					cmd("weather thunder");
				});
				later(420, () -> {
					say(p, "...and once it passes, it all comes back out together.");
					cmd("weather clear");
				});
				later(520, fill);
			}
		}
	}

	private static String fmt(double d) {
		return String.format(java.util.Locale.ROOT, "%.2f", d);
	}

	private static boolean night(Species s) {
		return s == Species.MOTH || s == Species.FIREFLY || s == Species.GLOWWORM || s == Species.OWL || s == Species.BAT || s == Species.HEDGEHOG || s == Species.WISP;
	}

	static double wx(double dx) {
		return origin.getX() + dx + 0.5;
	}

	static double wz(double dz) {
		return origin.getZ() + dz + 0.5;
	}

	/** Where to look for each critter (world coordinates, y ignored). */
	private static Vec3 focus(Species s) {
		return switch (s) {
			case BUTTERFLY, BEE, CRICKET, MOUSE -> new Vec3(wx(MEADOW_X), 0, wz(MEADOW_Z - 1));
			case MOTH -> new Vec3(wx(MEADOW_X + 4), 0, wz(MEADOW_Z));
			case FIREFLY -> new Vec3(wx((MEADOW_X + POND_X) / 2.0), 0, wz(MEADOW_Z));
			case DRAGONFLY, DUCK, FISH, FROG -> new Vec3(wx(POND_X), 0, wz(POND_Z));
			case HERON -> new Vec3(wx(POND_X + 3), 0, wz(POND_Z));
			case CRAB, GULL -> new Vec3(wx(POND_X), 0, wz(POND_Z + 5));
			case GLOWWORM, BAT -> new Vec3(wx(CAVE_X), 0, wz(CAVE_Z));
			case BEETLE, WORM, MOLE -> new Vec3(wx(CAVE_X + 6), 0, wz(CAVE_Z + 6));
			case SONGBIRD -> new Vec3(wx(FARM_X), 0, wz(FARM_Z - 4));
			case CROW -> new Vec3(wx(FARM_X), 0, wz(FARM_Z - 2));
			case STARLING -> new Vec3(wx(7), 0, wz(-1));
			case OWL, WOODPECKER, SQUIRREL, SPIDER -> new Vec3(wx(TREE_X), 0, wz(TREE_Z));
			case NEST -> new Vec3(wx(TREE_X), 0, wz(TREE_Z - 3));
			case HARE -> new Vec3(wx(PATCH_X - 2), 0, wz(PATCH_Z));
			case LIZARD -> new Vec3(wx(PATCH_X + 2), 0, wz(PATCH_Z));
			case LADYBIRD -> new Vec3(wx(TREE_X - 4), 0, wz(TREE_Z - 3));
			case ANTS -> new Vec3(wx(MEADOW_X), 0, wz(MEADOW_Z - 6));
			case SNAIL -> new Vec3(wx(CAVE_X), 0, wz(CAVE_Z - 5));
			case WISP, SWALLOW -> new Vec3(wx(POND_X), 0, wz(POND_Z));
			case TADPOLE -> new Vec3(wx(POND_X + 3), 0, wz(POND_Z));
			case KINGFISHER -> new Vec3(wx(POND_X - 3), 0, wz(POND_Z));
			case GEESE -> new Vec3(wx(0), 0, wz(0));
			case HEDGEHOG, FOX -> new Vec3(wx(MEADOW_X), 0, wz(MEADOW_Z));
			case TRACKS -> new Vec3(wx(PATCH_X - 2.5), 0, wz(PATCH_Z));
		};
	}

	private static double viewDistance(Species s) {
		return switch (s) {
			case BEETLE, WORM, CRICKET, MOUSE, SPIDER, LADYBIRD, ANTS, TADPOLE -> 3.5;
			case SNAIL -> 3.0;
			case HEDGEHOG, TRACKS, KINGFISHER -> 5.0;
			case WISP, SWALLOW -> 8.0;
			case FOX -> 11.0;
			case NEST -> 5.0;
			case MOLE, LIZARD, HARE, BEE -> 4.5;
			case GLOWWORM, BAT -> 7.0;
			case CRAB, GULL -> 11.0;
			case SONGBIRD -> 5.0;
			case STARLING -> 8.0;
			default -> 6.5;
		};
	}

	public static void tick(Minecraft mc) {
		if (quietTicks > 0) {
			quietTicks--;
		}
		if (!active) {
			return;
		}
		LocalPlayer p = mc.player;
		ClientLevel level = mc.level;
		if (p == null || level == null) {
			active = false;
			return;
		}
		NatureClient.ambientPaused = true;
		NatureClient.reactionsMuted = quietTicks > 0;
		for (int i = 0; i < 40 && !COMMANDS.isEmpty(); i++) {
			runner.accept(COMMANDS.poll());
		}
		if (!COMMANDS.isEmpty()) {
			return;
		}
		if (demoIn > 0) {
			demoIn--;
		} else if (demoIn == 0) {
			demoIn = -1;
			Scene sc = scene();
			if (sc != null) {
				sceneDemo(sc, level, p);
			} else {
				demo(ORDER[index], level, p);
			}
			Calm.settle();
			sceneTicks = 0;
		}
		if (demoIn < 0 && !LATER.isEmpty()) {
			sceneTicks++;
			for (java.util.Iterator<Object[]> it = LATER.iterator(); it.hasNext(); ) {
				Object[] e = it.next();
				if ((Integer) e[0] <= sceneTicks) {
					it.remove();
					((Runnable) e[1]).run();
					break; // one per tick, so the list isn't changed under us twice
				}
			}
		}
	}

	private static void add(Critter c) {
		Critters.addReaction(c);
	}

	/** Put out the critter(s) for this step, set up so they are easy to see. */
	private static void demo(Species s, ClientLevel level, LocalPlayer p) {
		double y = y0 + 1;
		double px = p.getX();
		double pz = p.getZ();
		switch (s) {
			case BUTTERFLY -> {
				Butterfly.Kind[] kinds = Butterfly.Kind.values();
				for (int i = 0; i < kinds.length; i++) {
					if (kinds[i] != Butterfly.Kind.MOTH) {
						add(new Butterfly(level, wx(MEADOW_X - 3 + i), y + 1.0 + R.nextFloat(), wz(MEADOW_Z - 1 + R.nextInt(3)), kinds[i]));
					}
				}
				// A family of peacocks basking, one to a flower.
				java.util.List<BlockPos> free = Flowers.freeAround(level, new BlockPos(origin.getX() + MEADOW_X, y0 + 1, origin.getZ() + MEADOW_Z), 3);
				for (int i = 0; i < Math.min(4, free.size()); i++) {
					add(Butterfly.resting(level, free.get(i), Butterfly.Kind.PEACOCK));
				}
				// One comes to see you: it dances in front of your face, then lands on your head (F5 to see it there).
				Butterfly visitor = new Butterfly(level, px + 2, y + 2, pz + 3, Butterfly.Kind.values()[0] == Butterfly.Kind.MOTH ? Butterfly.Kind.values()[1] : Butterfly.Kind.values()[0]);
				add(visitor);
				visitor.visitHead();
			}
			case MOTH -> {
				for (int i = 0; i < 4; i++) {
					add(new Butterfly(level, wx(MEADOW_X + 4), y + 2.6, wz(MEADOW_Z), Butterfly.Kind.MOTH));
				}
			}
			case BEE -> {
				// Bees working the meadow, each on its own flower; one more hovering between them.
				java.util.List<BlockPos> free = Flowers.freeAround(level, new BlockPos(origin.getX() + MEADOW_X, y0 + 1, origin.getZ() + MEADOW_Z), 3);
				for (int i = 0; i < Math.min(4, free.size()); i++) {
					add(Bee.working(level, free.get(i)));
				}
				add(new Bee(level, wx(MEADOW_X), y + 0.8, wz(MEADOW_Z - 2)));
			}
			case DRAGONFLY -> {
				for (int i = 0; i < 3; i++) {
					add(new Dragonfly(level, wx(POND_X - 1 + i), y + 0.8, wz(POND_Z - 1)));
				}
			}
			case FIREFLY -> {
				for (int i = 0; i < 24; i++) {
					add(new Firefly(level, wx(POND_X - 3 + R.nextFloat() * 20), y + 0.4 + R.nextFloat() * 2.0, wz(POND_Z - 3 + R.nextFloat() * 6)));
				}
			}
			case GLOWWORM -> {
				for (int dx = -2; dx <= 2; dx++) {
					for (int dz = -2; dz <= 2; dz++) {
						if (R.nextInt(3) > 0) {
							add(new Glowworm(level, new BlockPos(origin.getX() + CAVE_X + dx, y0 + 5, origin.getZ() + CAVE_Z + dz)));
						}
					}
				}
			}
			case CRICKET -> {
				for (int i = 0; i < 4; i++) {
					add(new Cricket(level, px + R.nextFloat() * 2 - 1, y, pz + 2.5 + R.nextFloat(), px, pz));
				}
			}
			case BEETLE -> {
				for (int i = 0; i < 6; i++) {
					add(new Beetle(level, px + R.nextFloat() - 0.5, y, pz + 2.5 + R.nextFloat() * 0.5, i % 2 == 0, px, pz));
				}
			}
			case WORM -> {
				for (int i = 0; i < 4; i++) {
					add(new Worm(level, px + R.nextFloat() * 2 - 1, y, pz + 2.5 + R.nextFloat()));
				}
			}
			case SPIDER -> {
				add(new Spider(level, wx(TREE_X - 2), y0 + 4, wz(TREE_Z - 2)));
				add(new Spider(level, wx(TREE_X + 1), y0 + 4, wz(TREE_Z - 2)));
			}
			case SONGBIRD -> {
				int i = 0;
				for (Bird.Kind k : Bird.Kind.values()) {
					if (k.species == Species.SONGBIRD) {
						Bird b = Bird.sitting(level, new Vec3(wx(FARM_X - 5 + i), y + 1.5, wz(FARM_Z - 4)), k);
						b.lookAt(px, pz);
						add(b);
						i++;
					}
				}
				// A robin hunting worms (as it does when you dig), and a bird fluffed up against the cold.
				Bird robin = Bird.sitting(level, new Vec3(px + 1.5, y, pz + 3.0), Bird.Kind.ROBIN).gardener();
				add(robin);
				for (int w = 0; w < 3; w++) {
					add(new Worm(level, px + 0.5 + w * 0.6, y, pz + 4.0 + (w % 2) * 0.5));
				}
				Bird cold = Bird.sitting(level, new Vec3(px - 1.5, y, pz + 2.5), Bird.Kind.SNOW_BUNTING).puffed();
				cold.lookAt(px, pz);
				add(cold);
			}
			case CROW -> {
				for (int i = 0; i < 3; i++) {
					Bird b = Bird.sitting(level, new Vec3(wx(FARM_X - 2 + i * 2), y0 + 0.9375, wz(FARM_Z - 2)), Bird.Kind.CROW);
					if (i == 1) {
						b.withTrinket(1); // a crow with a gold ring
					}
					b.lookAt(px, pz);
					add(b);
				}
			}
			case OWL -> {
				Bird b = Bird.sitting(level, new Vec3(wx(TREE_X), y0 + 9, wz(TREE_Z)), Bird.Kind.OWL);
				b.lookAt(px, pz);
				add(b);
			}
			case STARLING -> {
				Bird.Flock flock = new Bird.Flock(260);
				for (int i = 0; i < 14; i++) {
					Bird b = Bird.sitting(level, new Vec3(wx(7) + R.nextFloat() * 5 - 2.5, y, wz(-1) + R.nextFloat() * 4 - 2), Bird.Kind.STARLING);
					if (Critters.addReaction(b)) {
						b.joinFlock(flock);
					}
				}
			}
			case GULL -> {
				for (int i = 0; i < 3; i++) {
					add(Bird.circling(level, wx(POND_X), y0 + 9 + i * 2, wz(POND_Z), Bird.Kind.GULL));
				}
				Bird b = Bird.sitting(level, new Vec3(wx(POND_X + 1), y, wz(POND_Z + 5)), Bird.Kind.GULL);
				b.lookAt(px, pz);
				add(b);
			}
			case NEST -> {
				Nest chicks = new Nest(level, new BlockPos(origin.getX() + TREE_X - 4, y0 + 2, origin.getZ() + TREE_Z - 3), Bird.Kind.ROBIN, false);
				add(chicks);
				chicks.withParent();
				Nest eggs = new Nest(level, new BlockPos(origin.getX() + TREE_X + 4, y0 + 2, origin.getZ() + TREE_Z - 3), Bird.Kind.BLUE_TIT, true);
				add(eggs);
			}
			case WOODPECKER -> add(Bird.clinging(level, new BlockPos(origin.getX() + TREE_X, y0 + 3, origin.getZ() + TREE_Z), Direction.NORTH));
			case HERON -> {
				Bird b = Bird.sitting(level, new Vec3(wx(POND_X + 3), y0 + 0.02, wz(POND_Z)), Bird.Kind.HERON);
				b.lookAt(px - 3, pz);
				add(b);
			}
			case DUCK -> {
				Duck hen = new Duck(level, wx(POND_X), y0 + 0.9, wz(POND_Z), Duck.Kind.HEN);
				add(hen);
				for (int i = 0; i < 4; i++) {
					Duck d = new Duck(level, wx(POND_X) - (i + 1) * 0.5, y0 + 0.9, wz(POND_Z), Duck.Kind.DUCKLING);
					d.follow(hen, i);
					if (i == 0) {
						d.riding(); // one tucked up on mum's back
					}
					add(d);
				}
				add(new Duck(level, wx(POND_X - 2), y0 + 0.9, wz(POND_Z + 2), Duck.Kind.DRAKE));
			}
			case LADYBIRD -> {
				add(new Ladybird(level, wx(TREE_X - 4) - 0.2, y0 + 3, wz(TREE_Z - 3)));
				add(new Ladybird(level, wx(TREE_X - 4) + 0.2, y0 + 3, wz(TREE_Z - 3) + 0.2));
				add(new Ladybird(level, wx(TREE_X - 4) + 0.1, y0 + 3, wz(TREE_Z - 3) - 0.3));
			}
			case ANTS -> {
				double[][] path = new double[7][];
				for (int i = 0; i < path.length; i++) {
					path[i] = new double[] {wx(MEADOW_X - 2) + i * 0.7, y, wz(MEADOW_Z - 6) + Math.sin(i * 0.9) * 0.5};
				}
				add(new Ants(level, path[0][0], y, path[0][2], path));
			}
			case SNAIL -> {
				add(new Snail(level, wx(CAVE_X) - 0.5, y, wz(CAVE_Z - 5)));
				add(new Snail(level, wx(CAVE_X) + 0.6, y, wz(CAVE_Z - 5) + 0.4));
			}
			case WISP -> {
				for (int i = 0; i < 4; i++) {
					add(new Wisp(level, wx(POND_X - 2) + R.nextFloat() * 4, y + 0.6 + R.nextFloat(), wz(POND_Z - 1) + R.nextFloat() * 3));
				}
			}
			case TADPOLE -> {
				for (int i = 0; i < 8; i++) {
					add(new Tadpole(level, wx(POND_X + 3) + R.nextFloat() * 0.6 - 0.3, y0 + 0.12, wz(POND_Z - 2) + R.nextFloat() * 4));
				}
			}
			case KINGFISHER -> add(new Kingfisher(level, wx(POND_X - 4), y0 + 3, wz(POND_Z), wx(POND_X - 2), y0 + 0.89, wz(POND_Z)));
			case SWALLOW -> {
				for (int i = 0; i < 3; i++) {
					add(new Swallow(level, wx(POND_X - 2 + i * 2), y + 1.5, wz(POND_Z)));
				}
			}
			case GEESE -> add(new Geese(level, px, y + 14, pz - 25, 0.0F));
			case HEDGEHOG -> {
				add(new Hedgehog(level, wx(MEADOW_X - 1), y, wz(MEADOW_Z - 1)));
				add(new Hedgehog(level, wx(MEADOW_X + 1), y, wz(MEADOW_Z + 1)));
			}
			case FOX -> {
				Mouse m = new Mouse(level, wx(MEADOW_X + 2), y, wz(MEADOW_Z + 1), wx(MEADOW_X + 2), wz(MEADOW_Z + 1)).ambient();
				add(m);
				Fox f = new Fox(level, wx(MEADOW_X - 3), y, wz(MEADOW_Z + 3), false).hunting(m);
				add(f);
			}
			case TRACKS -> {
				double[][] hare = new double[6][];
				double[][] fox = new double[14][];
				for (int i = 0; i < hare.length; i++) {
					hare[i] = new double[] {wx(PATCH_X - 3.2), y, wz(PATCH_Z - 3) + i * 1.1, 0.0};
				}
				for (int i = 0; i < fox.length; i++) {
					fox[i] = new double[] {wx(PATCH_X - 1.8) + Math.sin(i * 0.3) * 0.3, y, wz(PATCH_Z - 3) + i * 0.45, 0.0};
				}
				add(new Tracks(level, hare[0][0], y, hare[0][2], false, hare));
				add(new Tracks(level, fox[0][0], y, fox[0][2], true, fox));
			}
			case BAT -> {
				add(new Roost(level, wx(CAVE_X), y0 + 5, wz(CAVE_Z + 1)));
				for (int i = 0; i < 3; i++) {
					add(new Bat(level, wx(CAVE_X), y0 + 3, wz(CAVE_Z - 1)).burst(wx(CAVE_X), y0 + 3, wz(CAVE_Z + 3)));
				}
			}
			case SQUIRREL -> {
				Squirrel down = Squirrel.onTrunk(level, new BlockPos(origin.getX() + TREE_X, y0 + 5, origin.getZ() + TREE_Z), Direction.NORTH, false, Squirrel.Kind.RED);
				down.scare(wx(TREE_X), y, wz(TREE_Z + 6), 0.0F);
				add(down);
				Squirrel.Kind[] kinds = Squirrel.Kind.values();
				for (int i = 0; i < kinds.length; i++) {
					Squirrel sq = new Squirrel(level, wx(TREE_X - 3 + i * 1.2), y, wz(TREE_Z - 2.5), kinds[i]);
					sq.lookAt(px, pz);
					add(sq);
				}
				// Rare finds and an acorn being buried.
				Squirrel mush = new Squirrel(level, px - 1.2, y, pz + 3.2, Squirrel.Kind.RED).carrying(1);
				mush.lookAt(px, pz);
				add(mush);
				Squirrel gold = new Squirrel(level, px, y, pz + 3.4, Squirrel.Kind.GREY).carrying(2);
				gold.lookAt(px, pz);
				add(gold);
				Squirrel digger = new Squirrel(level, px + 1.2, y, pz + 3.2, Squirrel.Kind.RED).burying();
				digger.lookAt(px + 1.2, pz - 3);
				add(digger);
				Squirrel mum = new Squirrel(level, wx(TREE_X + 4), y, wz(TREE_Z - 1), Squirrel.Kind.GREY);
				mum.lookAt(px, pz);
				add(mum);
				for (int i = 0; i < 3; i++) {
					add(new Squirrel(level, wx(TREE_X + 4) + i * 0.4 - 0.4, y, wz(TREE_Z - 1.6), Squirrel.Kind.GREY, true).follow(mum));
				}
			}
			case MOUSE -> {
				// One plain, one with cheese, one with grapes, and a little chef.
				Mouse.Snack[] snacks = {Mouse.Snack.NONE, Mouse.Snack.CHEESE, Mouse.Snack.GRAPES, Mouse.Snack.NONE};
				for (int i = 0; i < snacks.length; i++) {
					Mouse m = new Mouse(level, px - 1.5 + i, y, pz + 2.5, px, pz).ambient().dressed(snacks[i], i == 3);
					m.lookAt(px, pz);
					add(m);
				}
			}
			case HARE -> {
				add(new Hare(level, wx(PATCH_X - 3), y, wz(PATCH_Z)));
				add(new Hare(level, wx(PATCH_X - 1.5), y, wz(PATCH_Z + 1)));
			}
			case MOLE -> {
				Mole m = new Mole(level, px + 0.5, y, pz + 3.0, px, pz);
				m.lookAt(px, pz);
				add(m);
				add(new Mole(level, px - 1.5, y, pz + 3.5, px, pz));
			}
			case LIZARD -> {
				add(new Lizard(level, wx(PATCH_X + 1.5), y, wz(PATCH_Z - 1), true));
				add(new Lizard(level, wx(PATCH_X + 3.5), y, wz(PATCH_Z + 2), false));
			}
			case CRAB -> {
				for (int i = 0; i < 3; i++) {
					add(new Crab(level, wx(POND_X - 2 + i * 2), y, wz(POND_Z + 5 + (i % 2))));
				}
			}
			case FROG -> {
				add(new Frog(level, wx(POND_X - 1), y + 0.1, wz(POND_Z)));
				add(new Frog(level, wx(POND_X + 1), y + 0.1, wz(POND_Z - 2)));
				add(new Frog(level, wx(POND_X - 4), y, wz(POND_Z - 1)));
			}
			case FISH -> {
				for (Fish.Kind k : Fish.Kind.values()) {
					for (int i = 0; i < 2; i++) {
						add(new Fish(level, wx(POND_X - 2) + R.nextFloat() * 4, y0 - 0.4, wz(POND_Z - 2) + R.nextFloat() * 4, k));
					}
				}
			}
		}
	}
}
