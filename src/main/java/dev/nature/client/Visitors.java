package dev.nature.client;

import dev.nature.client.critter.Bat;
import dev.nature.client.critter.Beetle;
import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Critter;
import dev.nature.client.critter.Duck;
import dev.nature.client.critter.Fish;
import dev.nature.client.critter.Spider;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Wildlife that comes to see what you're up to: robins following your digging, birds and ducks at the
 * bread you drop, sparrows at new seed and crows on fresh-tilled soil, fish nosing your bobber and a
 * heron waiting to pinch a fish, moths and bats at your campfire, a butterfly on your head, spiders and
 * woodlice by old doors, birds lifting off at a bell. All of it is just to look at: nothing here touches
 * blocks, items, the fishing hook or the player.
 */
public final class Visitors {
	private static final RandomSource R = RandomSource.create();
	private static final java.util.Set<Integer> FED = new java.util.HashSet<>();
	private static int hookTicks;
	private static boolean hadHook;
	private static BlockPos campfire;
	private static int campfireTicks;
	private static int lastHeadVisit;

	private Visitors() {}

	public static void reset() {
		FED.clear();
		hookTicks = 0;
		hadHook = false;
		campfire = null;
	}

	private static boolean daylight(ClientLevel level) {
		return Env.overworld(level) && Env.isDay(level) && !Env.raining(level) && !NatureClient.reactionsMuted;
	}

	// ------------------------------------------------------------------ helpers

	/** A spot on the ground a little way from pos, on the side away from the player. */
	private static Vec3 groundBeside(ClientLevel level, double cx, double cy, double cz, double px, double pz, double min, double max) {
		double base = Math.atan2(cx - px, cz - pz);
		for (int i = 0; i < 12; i++) {
			double a = base + (R.nextDouble() - 0.5) * 3.2;
			double d = min + R.nextDouble() * (max - min);
			double x = cx + Math.sin(a) * d;
			double z = cz + Math.cos(a) * d;
			int bx = Mth.floor(x);
			int bz = Mth.floor(z);
			int y = Places.top(level, bx, bz, false);
			if (Math.abs(y - cy) > 2) {
				continue;
			}
			BlockPos at = new BlockPos(bx, y, bz);
			if (!level.getFluidState(at.below()).isEmpty() || !level.getBlockState(at).getCollisionShape(level, at).isEmpty()) {
				continue;
			}
			return new Vec3(x, y, z);
		}
		return null;
	}

	/** Where a visiting bird flies in from: well away from you and up a bit. */
	private static Vec3 approach(Vec3 landing, double px, double pz, double dist) {
		double a = Math.atan2(landing.x - px, landing.z - pz) + (R.nextDouble() - 0.5) * 1.4;
		return new Vec3(landing.x + Math.sin(a) * dist, landing.y + 4 + R.nextDouble() * 3, landing.z + Math.cos(a) * dist);
	}

	private static Bird nearestBird(Species s, double x, double y, double z, double r, java.util.function.Predicate<Bird> test) {
		Bird best = null;
		double bd = r * r;
		for (Critter c : Critters.of(s)) {
			if (c instanceof Bird b && test.test(b)) {
				double dx = b.x() - x;
				double dy = b.y() - y;
				double dz = b.z() - z;
				double d = dx * dx + dy * dy + dz * dz;
				if (d < bd) {
					bd = d;
					best = b;
				}
			}
		}
		return best;
	}

	// ------------------------------------------------------------------ digging and farming

	/** You dug some earth: a robin may come and follow you about, snatching up the worms. */
	public static void dug(ClientLevel level, BlockPos pos, net.minecraft.world.entity.player.Player p) {
		if (!NatureConfig.gardenBirds || !Species.SONGBIRD.on() || !daylight(level)) {
			return;
		}
		Vec3 landing = groundBeside(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getX(), p.getZ(), 1.4, 2.6);
		Bird robin = nearestBird(Species.SONGBIRD, pos.getX(), pos.getY(), pos.getZ(), 28, Bird::isGardener);
		if (robin != null) {
			robin.dugAt(landing);
			return;
		}
		if (landing == null || R.nextFloat() > 0.3F) {
			return;
		}
		Critters.addReaction(Bird.visitor(level, approach(landing, p.getX(), p.getZ(), 12), landing, Bird.Kind.ROBIN, 1.6F, 20 * 60).gardener());
	}

	/** Seeds just planted: a sparrow may drop in to see what's there. */
	public static void planted(ClientLevel level, BlockPos crop, net.minecraft.world.entity.player.Player p) {
		if (!NatureConfig.gardenBirds || !Species.SONGBIRD.on() || !daylight(level) || R.nextFloat() > 0.25F) {
			return;
		}
		Vec3 landing = new Vec3(crop.getX() + 0.5 + (R.nextFloat() - 0.5) * 0.5, crop.getY() - 0.0625, crop.getZ() + 0.5 + (R.nextFloat() - 0.5) * 0.5);
		if (landing.distanceToSqr(p.getX(), p.getY(), p.getZ()) < 2.5 * 2.5) {
			return;
		}
		Bird.Kind kind = R.nextInt(3) == 0 ? Wildlife.songbird(level, crop, R) : Bird.Kind.SPARROW;
		Critters.addReaction(Bird.visitor(level, approach(landing, p.getX(), p.getZ(), 10), landing, kind, 2.0F, 20 * 25).watching(crop.getX() + 0.5, crop.getZ() + 0.5));
	}

	/** Fresh-tilled soil: a crow may come and poke about in it. */
	public static void tilled(ClientLevel level, BlockPos soil, net.minecraft.world.entity.player.Player p) {
		if (!NatureConfig.gardenBirds || !Species.CROW.on() || !daylight(level) || R.nextFloat() > 0.2F) {
			return;
		}
		Vec3 landing = groundBeside(level, soil.getX() + 0.5, soil.getY() + 1, soil.getZ() + 0.5, p.getX(), p.getZ(), 1.5, 3.5);
		if (landing == null) {
			return;
		}
		Critters.addReaction(Bird.visitor(level, approach(landing, p.getX(), p.getZ(), 14), landing, Bird.Kind.CROW, 3.0F, 20 * 25).watching(soil.getX() + 0.5, soil.getZ() + 0.5));
	}

	// ------------------------------------------------------------------ food on the ground

	private static boolean isFood(Item item) {
		return item == Items.BREAD || item == Items.WHEAT_SEEDS || item == Items.BEETROOT_SEEDS || item == Items.MELON_SEEDS
			|| item == Items.PUMPKIN_SEEDS || item == Items.TORCHFLOWER_SEEDS || item == Items.PITCHER_POD || item == Items.WHEAT;
	}

	private static void lookForFood(ClientLevel level, LocalPlayer p) {
		if (!NatureConfig.feeding) {
			return;
		}
		AABB box = p.getBoundingBox().inflate(14, 6, 14);
		for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, box, it -> isFood(it.getItem().getItem()))) {
			if (e.tickCount < 30 || !(e.onGround() || e.isInWater()) || !FED.add(e.getId())) {
				continue;
			}
			food(level, e, p);
		}
		if (FED.size() > 200) {
			FED.clear();
		}
	}

	private static void food(ClientLevel level, ItemEntity e, LocalPlayer p) {
		if (!Env.overworld(level) || !Env.isDay(level)) {
			return;
		}
		Vec3 at = e.position();
		// Ducks on water close by paddle over; if there are none, a pair comes in from further along.
		BlockPos water = nearestWater(level, BlockPos.containing(at), 4);
		if (water != null && Species.DUCK.on()) {
			double fx = water.getX() + 0.5;
			double fz = water.getZ() + 0.5;
			int fed = 0;
			for (Critter c : Critters.of(Species.DUCK)) {
				if (c instanceof Duck d && c.distanceTo(water) < 16) {
					d.feed(fx, fz);
					fed++;
				}
			}
			if (fed == 0) {
				BlockPos far = farWater(level, water, p);
				if (far != null) {
					for (int i = 0; i < 2; i++) {
						Duck d = new Duck(level, far.getX() + 0.5 + i * 0.7, far.getY() + 0.9, far.getZ() + 0.5, i == 0 ? Duck.Kind.HEN : Duck.Kind.DRAKE);
						d.feed(fx, fz);
						Critters.addReaction(d);
					}
				}
			}
		}
		// Songbirds come down to anything on dry ground.
		if (!e.isInWater() && !Env.raining(level) && Species.SONGBIRD.on()) {
			int n = 2 + R.nextInt(2);
			BlockPos spot = BlockPos.containing(at);
			for (int i = 0; i < n; i++) {
				Vec3 landing = groundBeside(level, at.x, at.y, at.z, p.getX(), p.getZ(), 0.4, 1.0);
				if (landing == null) {
					continue;
				}
				Bird.Kind kind = i == 0 && R.nextBoolean() ? Wildlife.songbird(level, spot, R) : Bird.Kind.SPARROW;
				Bird b = Bird.visitor(level, approach(landing, p.getX(), p.getZ(), 10 + R.nextInt(5)), landing, kind, 1.8F, 20 * 40).watching(at.x, at.z);
				Critters.addReaction(b);
			}
		}
	}

	private static BlockPos nearestWater(ClientLevel level, BlockPos c, int r) {
		BlockPos best = null;
		double bd = Double.MAX_VALUE;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				BlockPos w = Places.waterSurface(level, c.getX() + dx, c.getZ() + dz);
				if (w != null && Math.abs(w.getY() - c.getY()) <= 2) {
					double d = dx * dx + dz * dz;
					if (d < bd) {
						bd = d;
						best = w;
					}
				}
			}
		}
		return best;
	}

	private static BlockPos farWater(ClientLevel level, BlockPos near, LocalPlayer p) {
		for (int i = 0; i < 20; i++) {
			BlockPos w = Places.waterSurface(level, near.getX() + R.nextInt(17) - 8, near.getZ() + R.nextInt(17) - 8);
			if (w != null && w.getY() == near.getY() && w.distSqr(near) > 25 && w.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > 49) {
				return w;
			}
		}
		return null;
	}

	// ------------------------------------------------------------------ fishing

	private static final int FLOAT_GRACE = 40;
	private static int dryTicks = FLOAT_GRACE;

	private static void fishing(ClientLevel level, LocalPlayer p) {
		FishingHook hook = p.fishing;
		// A float bobs right out of the water every few ticks, so it only counts as out after a good while dry.
		if (hook == null) {
			dryTicks = FLOAT_GRACE;
		} else if (hook.isInWater()) {
			dryTicks = 0;
		} else if (dryTicks < FLOAT_GRACE) {
			dryTicks++;
		}
		boolean inWater = dryTicks < FLOAT_GRACE;
		if (hadHook && !inWater) {
			// Reeled in: a waiting heron makes its move.
			Bird heron = nearestBird(Species.HERON, p.getX(), p.getY(), p.getZ(), 24, Bird::isWatching);
			if (heron != null) {
				heron.snatch();
			}
		}
		hadHook = inWater;
		if (!inWater || !NatureConfig.fishingVisitors) {
			hookTicks = 0;
			return;
		}
		hookTicks++;
		double hx = hook.getX();
		double hy = hook.getY();
		double hz = hook.getZ();
		if (hookTicks > 60 && hookTicks % 25 == 0) {
			java.util.List<Fish> near = new java.util.ArrayList<>();
			for (Critter c : Critters.of(Species.FISH)) {
				if (c instanceof Fish f && c.distanceTo(BlockPos.containing(hx, hy, hz)) < 7) {
					near.add(f);
				}
			}
			if (!near.isEmpty()) {
				if (R.nextBoolean()) {
					near.get(R.nextInt(near.size())).nibble(hx, hy, hz);
				}
			} else if (hookTicks == 100 && Species.FISH.on()) {
				// Nothing about: a couple of fish drift in to investigate.
				BlockPos w = Places.waterSurface(level, Mth.floor(hx), Mth.floor(hz));
				if (w != null && Places.waterDepth(level, w) >= 2) {
					Fish.Kind k = Wildlife.fish(level, w, R);
					for (int i = 0; i < 2 + R.nextInt(2); i++) {
						double a = R.nextDouble() * Math.PI * 2;
						double fx = hx + Math.sin(a) * 3;
						double fz = hz + Math.cos(a) * 3;
						double fy = w.getY() - 0.4;
						if (level.getFluidState(BlockPos.containing(fx, fy, fz)).is(FluidTags.WATER)) {
							Critters.addReaction(new Fish(level, fx, fy, fz, k));
						}
					}
				}
			}
		}
		if (hookTicks == 20 * 15 && Species.HERON.on() && Env.isDay(level) && R.nextBoolean()
			&& nearestBird(Species.HERON, p.getX(), p.getY(), p.getZ(), 24, b -> true) == null) {
			heronComes(level, p, hx, hz);
		}
	}

	/** A heron flies in and stands in the shallows nearby, eyeing your bobber. */
	private static void heronComes(ClientLevel level, LocalPlayer p, double hx, double hz) {
		if (level.getBiome(p.blockPosition()).is(BiomeTags.IS_OCEAN)) {
			return;
		}
		for (int i = 0; i < 30; i++) {
			double a = R.nextDouble() * Math.PI * 2;
			double d = 3 + R.nextDouble() * 4;
			int x = Mth.floor(hx + Math.sin(a) * d);
			int z = Mth.floor(hz + Math.cos(a) * d);
			if ((x + 0.5 - p.getX()) * (x + 0.5 - p.getX()) + (z + 0.5 - p.getZ()) * (z + 0.5 - p.getZ()) < 5 * 5) {
				continue;
			}
			Vec3 landing = null;
			BlockPos w = Places.waterSurface(level, x, z);
			if (w != null && Places.waterDepth(level, w) <= 1 && !level.getBlockState(w.below()).isAir()) {
				landing = new Vec3(x + 0.5, w.getY() + 0.02, z + 0.5);
			} else if (w == null) {
				int y = Places.top(level, x, z, false);
				BlockPos g = new BlockPos(x, y - 1, z);
				BlockState st = level.getBlockState(g);
				if ((st.is(BlockTags.SAND) || st.is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK) || st.is(net.minecraft.world.level.block.Blocks.MUD))
					&& Math.abs(y - p.getY()) < 4 && nearestWater(level, g, 1) != null) {
					landing = new Vec3(x + 0.5, y, z + 0.5);
				}
			}
			if (landing != null) {
				Bird heron = Bird.visitor(level, approach(landing, p.getX(), p.getZ(), 16), landing, Bird.Kind.HERON, 3.5F, 20 * 120).watching(hx, hz);
				Critters.addReaction(heron);
				return;
			}
		}
	}

	// ------------------------------------------------------------------ campfires

	private static void campfire(ClientLevel level, LocalPlayer p) {
		if (!NatureConfig.fireMoths || !Env.isNight(level) || Env.raining(level) || !Env.overworld(level)) {
			campfire = null;
			return;
		}
		if (campfire != null) {
			BlockState st = level.getBlockState(campfire);
			if (!st.is(BlockTags.CAMPFIRES) || !st.getValue(CampfireBlock.LIT) || campfire.distToCenterSqr(p.getX(), p.getY(), p.getZ()) > 20 * 20) {
				campfire = null;
			}
		}
		if (campfire == null) {
			BlockPos base = p.blockPosition();
			for (int i = 0; i < 40; i++) {
				BlockPos q = base.offset(R.nextInt(25) - 12, R.nextInt(9) - 4, R.nextInt(25) - 12);
				BlockState st = level.getBlockState(q);
				if (st.is(BlockTags.CAMPFIRES) && st.getValue(CampfireBlock.LIT)) {
					campfire = q;
					break;
				}
			}
			if (campfire == null) {
				return;
			}
		}
		double cx = campfire.getX() + 0.5;
		double cy = campfire.getY() + 1.6;
		double cz = campfire.getZ() + 0.5;
		// A few moths dancing over the flames.
		if (Species.MOTH.on() && R.nextInt(4) == 0) {
			int moths = 0;
			for (Critter c : Critters.of(Species.MOTH)) {
				if (c.distanceTo(campfire) < 5) {
					moths++;
				}
			}
			if (moths < 4) {
				Butterfly m = new Butterfly(level, cx + R.nextFloat() * 6 - 3, cy + 1, cz + R.nextFloat() * 6 - 3, Butterfly.Kind.MOTH);
				m.attractTo(cx, cy, cz);
				Critters.addReaction(m);
			}
		}
		// Now and then a bat swoops through after them.
		if (Species.BAT.on() && R.nextInt(40) == 0) {
			double a = R.nextDouble() * Math.PI * 2;
			double sx = cx + Math.sin(a) * 10;
			double sz = cz + Math.cos(a) * 10;
			Critters.addReaction(new Bat(level, sx, cy + 2, sz).burst(sx + Math.sin(a) * 4, cy + 2, sz + Math.cos(a) * 4));
		}
	}

	// ------------------------------------------------------------------ standing still

	private static void headVisit(ClientLevel level, LocalPlayer p) {
		if (!NatureConfig.headVisits || !Species.BUTTERFLY.on() || !daylight(level) || !p.onGround() || p.isInWater()) {
			return;
		}
		if (Calm.stillTicks() < 20 * 15 || p.tickCount - lastHeadVisit < 20 * 60 || R.nextInt(100) != 0) {
			return;
		}
		for (Critter c : Critters.of(Species.BUTTERFLY)) {
			if (c instanceof Butterfly b && b.visiting()) {
				return;
			}
		}
		Butterfly best = null;
		double bd = 14 * 14;
		for (Critter c : Critters.of(Species.BUTTERFLY)) {
			if (c instanceof Butterfly b) {
				double d = (b.x() - p.getX()) * (b.x() - p.getX()) + (b.z() - p.getZ()) * (b.z() - p.getZ());
				if (d < bd) {
					bd = d;
					best = b;
				}
			}
		}
		if (best == null) {
			Vec3 look = p.getLookAngle();
			best = new Butterfly(level, p.getX() + look.x * 6, p.getEyeY() + 0.5, p.getZ() + look.z * 6, Wildlife.butterfly(level, p.blockPosition(), R));
			if (!Critters.addReaction(best)) {
				return;
			}
		}
		best.visitHead();
		lastHeadVisit = p.tickCount;
	}

	// ------------------------------------------------------------------ doors and bells

	/** A door or trapdoor opened: now and then a spider drops from the frame or a woodlouse scuttles out. */
	public static void door(ClientLevel level, BlockPos pos, net.minecraft.world.entity.player.Player p) {
		if (!NatureConfig.doorCritters || R.nextInt(8) != 0) {
			return;
		}
		if (R.nextBoolean() && Species.SPIDER.on()) {
			for (int up = 1; up <= 3; up++) {
				BlockPos q = pos.above(up);
				BlockState st = level.getBlockState(q);
				if (!st.isAir() && !st.is(BlockTags.DOORS) && !st.getCollisionShape(level, q).isEmpty()) {
					Critters.addReaction(new Spider(level, pos.getX() + 0.5 + (R.nextFloat() - 0.5) * 0.4, q.getY(), pos.getZ() + 0.5 + (R.nextFloat() - 0.5) * 0.4));
					return;
				}
			}
		}
		if (Species.BEETLE.on()) {
			BlockPos floor = pos;
			while (floor.getY() > pos.getY() - 2 && level.getBlockState(floor.below()).getCollisionShape(level, floor.below()).isEmpty()) {
				floor = floor.below();
			}
			Critters.addReaction(new Beetle(level, pos.getX() + 0.3 + R.nextFloat() * 0.4, floor.getY() + 0.01, pos.getZ() + 0.3 + R.nextFloat() * 0.4, true, p.getX(), p.getZ()));
		}
	}

	/** A bell rung or a note block played: birds lift out of the trees round about. */
	public static void ring(ClientLevel level, BlockPos pos) {
		if (!NatureConfig.bellScares || !Env.overworld(level)) {
			return;
		}
		double x = pos.getX() + 0.5;
		double y = pos.getY() + 0.5;
		double z = pos.getZ() + 0.5;
		Critters.scare(x, y, z, 12.0, 0.9F);
		if (Env.isDay(level) && Species.SONGBIRD.on()) {
			Reactions.burstFromTrees(level, pos, 12, 2 + R.nextInt(3), x, y, z);
		}
	}

	// ------------------------------------------------------------------ tick

	private static boolean wasUse;
	private static boolean wasAttack;

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer p = mc.player;
		if (level == null || p == null || !NatureConfig.enabled || NatureClient.ambientPaused) {
			return;
		}
		fishing(level, p);
		if (p.tickCount % 10 == 0) {
			lookForFood(level, p);
		}
		if (p.tickCount % 20 == 0) {
			campfire(level, p);
		}
		headVisit(level, p);
		// Ringing a bell or playing a note block by hand.
		boolean use = mc.options.keyUse.isDown();
		boolean attack = mc.options.keyAttack.isDown();
		if ((use && !wasUse || attack && !wasAttack) && mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
			&& mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
			BlockState st = level.getBlockState(hit.getBlockPos());
			if (st.is(net.minecraft.world.level.block.Blocks.BELL) || st.is(net.minecraft.world.level.block.Blocks.NOTE_BLOCK)) {
				ring(level, hit.getBlockPos());
			}
		}
		wasUse = use;
		wasAttack = attack;
	}
}
