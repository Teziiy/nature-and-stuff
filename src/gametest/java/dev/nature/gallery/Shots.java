package dev.nature.gallery;

import dev.nature.client.Critters;
import dev.nature.client.NatureClient;
import dev.nature.client.NatureSettingsScreen;
import dev.nature.client.Species;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Critter;
import java.nio.file.Path;
import java.util.Locale;
import net.minecraft.client.CameraType;

/**
 * The shot list for the Modrinth page. Critter shots stage the animals on the glade set (as the old tour did) and
 * film them with a moving camera; reaction shots stop the staging and let the mod's own code answer real input
 * (sprinting, sneaking, standing still, chopping, ringing, dropping bread, fishing, opening a door, tilling, a
 * real thunderstorm, a bow shot). Positions are relative to the set's origin: x east, z south, y=1 is the grass top.
 */
final class Shots {
	private Shots() {}

	private static ShowcaseCapture c;

	static void all(ShowcaseCapture cap) {
		c = cap;
		// ---------------------------------------------------------------- critters
		critter("butterfly", "meadow", 110, 1, 50, 11500, P(11.5, 2.1, 3.8), P(13.5, 2.1, 4.4), P(14, 2.3, 8), P(15.5, 2.3, 8));
		critter("bee", "bees", 90, 1, 45, 3000, P(14, 2.7, 5.2), P(14.5, 2.7, 5.2), P(14, 1.2, 8), P(14.5, 1.2, 8));
		critter("firefly", "fireflies", 140, 1, 65, 13300, P(5, 1.9, 4), P(8, 1.9, 4.5), P(6.5, 1.8, 9), P(8.5, 1.8, 9));
		critter("firefly", "logo_bg", 72, 1, 60, 13300, P(3, 2.0, 3), P(4, 2.0, 3.2), P(8, 2.0, 10), P(9, 2.0, 10));
		critter("glowworm", "glowworms", 80, 1, 85, 18000, P(0, 2.3, -11.6), P(0, 2.3, -11.2), P(0, 5, -9.5), P(0.6, 5, -9.0));
		critter("songbird", "songbirds", 100, 1, 55, 2500, P(13, 1.4, -19), P(15, 1.4, -19), P(13, 1.6, -14), P(14.5, 1.6, -14));
		critter("duck", "ducks", 120, 1, 50, 3000, P(-1.5, 1.2, 5.0), P(0.8, 1.2, 5.0), P(-0.5, 0.95, 8), P(0.5, 0.95, 8));
		critter("kingfisher", "kingfisher", 420, 1, 50, 3000, P(-1.2, 1.6, 4.6), P(-1.2, 1.6, 4.6), P(-3, 1.9, 8), P(-3, 1.9, 8));
		critter("heron", "heron", 90, 1, 40, 2500, P(5.5, 1.6, 5.5), P(5.2, 1.6, 5.2), P(3, 1.5, 8), P(3, 1.5, 8));
		if (c.want("fox") || all()) fox();
		critter("squirrel", "squirrels", 100, 1, 55, 3000, P(-14, 1.6, 1.5), P(-13, 1.6, 1.5), P(-14, 2.2, 7), P(-14, 2.2, 7));
		critter("owl", "owl", 100, 1, 45, 12200, P(-19.5, 9.8, 8.4), P(-19.2, 9.8, 7.4), P(-14, 9.4, 8), P(-14, 9.4, 8));
		critter("bat", "bats", 90, 1, 65, 12800, P(0, 2.9, -15), P(0, 2.9, -14.6), P(0, 3.4, -10), P(0, 3.4, -10));
		if (c.want("starlings") || all()) starlings();
		critter("geese", "geese", 260, 1, 80, 11000, null, null, null, null);
		critter("nest", "nest", 90, 1, 35, 3000, P(-18, 4.1, 3.3), P(-17.8, 4.1, 3.4), P(-18, 3.1, 5), P(-18, 3.1, 5));
		critter("woodpecker", "woodpecker", 100, 1, 45, 3000, P(-14, 3.8, 3.8), P(-13.6, 3.8, 3.9), P(-14, 3.5, 7.5), P(-14, 3.5, 7.5));
		critter("hedgehog", "hedgehogs", 100, 1, 40, 12800, P(14, 2.6, 5), P(14.5, 2.6, 5), P(14, 1.0, 8), P(14.5, 1.0, 8));
		critter("mouse", "mice", 90, 1, 40, 3000, Q(0, 1.5, 0.7), Q(0.2, 1.5, 0.7), Q(0, 0.1, 2.6), Q(0.2, 0.1, 2.6));
		critter("fish", "fish", 90, 1, 45, 3000, P(0, 3.2, 6), P(0, 3.2, 6), P(0, -0.5, 8.3), P(0, -0.5, 8.3));
		critter("frog", "frogs", 90, 1, 35, 3000, P(-1, 1.7, 5.3), P(-1, 1.7, 5.3), P(-1, 1.1, 8), P(-1, 1.1, 8));
		critter("tadpole", "tadpoles", 90, 1, 40, 3000, P(3, 2.7, 7.2), P(3, 2.7, 7.2), P(3, 0.1, 8.3), P(3, 0.1, 8.3));
		critter("dragonfly", "dragonflies", 90, 1, 45, 3000, P(0, 1.7, 4), P(0.5, 1.7, 4), P(0, 1.8, 7), P(0.5, 1.8, 7));
		critter("ladybird", "ladybirds", 90, 1, 40, 3000, P(-18, 3.9, 3.4), P(-18, 3.9, 3.4), P(-18, 3.0, 5), P(-18, 3.0, 5));
		critter("snail", "snails", 90, 1, 30, 3000, P(0, 1.4, -17), P(0, 1.4, -17), P(0, 1.1, -15), P(0, 1.1, -15));
		critter("ants", "ants", 90, 1, 40, 3000, P(14, 1.6, -0.5), P(14, 1.6, -0.5), P(14, 1.05, 2), P(14, 1.05, 2));
		critter("spider", "spiders", 100, 1, 50, 3000, P(-14.5, 2.4, 3), P(-14.5, 2.4, 3), P(-14.5, 2.6, 6), P(-14.5, 2.6, 6));
		critter("beetle", "beetles", 90, 1, 40, 3000, Q(0, 1.5, 0.8), Q(0, 1.5, 0.8), Q(0, 0.1, 2.9), Q(0, 0.1, 2.9));
		critter("worm", "worms", 90, 1, 40, 3000, Q(0, 1.5, 0.8), Q(0, 1.5, 0.8), Q(0, 0.1, 2.9), Q(0, 0.1, 2.9));
		critter("cricket", "crickets", 90, 1, 40, 3000, Q(0, 1.5, 0.8), Q(0, 1.5, 0.8), Q(0, 0.1, 2.9), Q(0, 0.1, 2.9));
		critter("mole", "moles", 90, 1, 40, 3000, Q(0, 1.5, 0.8), Q(0, 1.5, 0.8), Q(0, 0.1, 2.9), Q(0, 0.1, 2.9));
		critter("lizard", "lizards", 100, 1, 40, 3000, P(-12, 2.0, -12.6), P(-11.6, 2.0, -12.6), P(-11.5, 1.05, -10), P(-11.5, 1.05, -10));
		critter("hare", "hares", 100, 1, 40, 3000, P(-16, 2.0, -12.8), P(-15.6, 2.0, -12.8), P(-16, 1.2, -9.6), P(-15.6, 1.2, -9.6));
		critter("crab", "crabs", 90, 1, 45, 3000, P(0, 1.5, 17), P(0.5, 1.5, 17), P(0, 1.1, 13.5), P(0.5, 1.1, 13.5));
		critter("gull", "gulls", 140, 1, 70, 3000, P(3, 2.6, 15.5), P(2, 2.6, 15.5), P(0, 7, 8), P(-1, 7, 8));
		critter("swallow", "swallows", 140, 1, 60, 3000, P(-2, 2.2, 3), P(-1, 2.2, 3), P(0, 3, 8), P(1, 3, 8));
		critter("wisp", "wisps", 110, 1, 50, 13300, P(-0.5, 2.2, 4.5), P(0.5, 2.2, 4.5), P(0, 1.8, 9), P(0.5, 1.8, 9));
		critter("moth", "moths", 90, 1, 40, 13200, P(18, 3, 5), P(18, 3, 5), P(18, 3.3, 8), P(18, 3.3, 8));
		critter("crow", "crows", 100, 1, 45, 3000, P(13.6, 2.6, -13.3), P(14.4, 2.6, -13.3), P(14, 1.1, -11), P(14.4, 1.1, -11));
		critter("tracks", "tracks", 90, 1, 50, 1500, P(-16, 3.6, -12.5), P(-15.6, 3.6, -12.5), P(-16, 1, -9.5), P(-15.6, 1, -9.5));

		// ---------------------------------------------------------------- reactions
		if (c.want("sprint") || all()) sprint();
		if (c.want("sneak") || all()) sneak();
		if (c.want("headvisit") || all()) headVisit();
		if (c.want("chop") || all()) chop();
		if (c.want("bell") || all()) bell();
		if (c.want("feeding") || all()) feeding();
		if (c.want("fishing") || all()) fishing();
		if (c.want("campfire") || all()) campfire();
		if (c.want("door") || all()) door();
		if (c.want("garden") || all()) garden();
		if (c.want("storm") || all()) storm();
		if (c.want("leafkick") || all()) leafKick();
		if (c.want("arrow") || all()) arrow();
		if (c.want("wipe") || all()) wipe();
	}

	private static boolean all() {
		return c.only == null || c.only.isBlank();
	}

	// ------------------------------------------------------------------ positions

	/** A point on the set, relative to its origin (block centres; y=1 is the top of the grass). */
	static double[] P(double dx, double dy, double dz) {
		return new double[] {Tour.wx(dx), Tour.y0 + dy, Tour.wz(dz)};
	}

	/** Marks a point as relative to where the stop put the player (filled in once the stop is ready). */
	static double[] Q(double dx, double dy, double dz) {
		return new double[] {dx, dy, dz, 1};
	}

	private static double[] resolve(double[] p) {
		if (p == null || p.length < 4) {
			return p;
		}
		double[] pl = c.ctx.computeOnClient(mc -> new double[] {mc.player.getX(), mc.player.getY(), mc.player.getZ()});
		return new double[] {pl[0] + p[0], pl[1] + p[1], pl[2] + p[2]};
	}

	private static double[] lerp(double[] a, double[] b, double t) {
		return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
	}

	/** Puts the camera (the eye) at e, looking at t. */
	static void eye(double[] e, double[] t) {
		// (tp's own "facing" aims from the feet, not the eyes, so work the angles out here)
		double dx = t[0] - e[0], dy = t[1] - e[1], dz = t[2] - e[2];
		double yaw = Math.toDegrees(Math.atan2(-dx, dz));
		double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
		c.cmd(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", e[0], e[1] - 1.62, e[2], yaw, pitch));
	}

	// ------------------------------------------------------------------ critter shots

	private static void stage(String key) {
		c.cmd("kill @e[type=!player]");
		c.cmd("gamemode creative @a");
		int i = Tour.indexOf(key);
		c.ctx.runOnClient(mc -> {
			if (!Tour.active()) {
				Tour.resume();
			}
			Tour.show(i, 20);
		});
		c.ctx.waitFor(mc -> Tour.ready(), 1200);
		// The butterfly stop sends one butterfly straight to your head; only the real head-visit shot may show that.
		c.ctx.runOnClient(mc -> {
			for (Critter b : Critters.of(Species.BUTTERFLY)) {
				if (b instanceof Butterfly bf && bf.visiting()) {
					bf.remove();
				}
			}
		});
	}

	private static void critter(String key, String name, int frames, int step, int fov, int time,
			double[] e0, double[] e1, double[] t0, double[] t1) {
		if (!c.want(name) && !all()) {
			return;
		}
		stage(key);
		if (key.equals("butterfly") && name.equals("meadow")) {
			// more butterflies over the near flowers, where the camera can see them
			c.ctx.runOnClient(mc -> {
				var r = new java.util.Random(11);
				Butterfly.Kind[] kinds = Butterfly.Kind.values();
				for (int k = 0; k < 10; k++) {
					Butterfly.Kind kind = kinds[1 + r.nextInt(kinds.length - 1)];
					if (kind != Butterfly.Kind.MOTH) {
						Critters.addReaction(new Butterfly(mc.level, Tour.wx(11.5 + r.nextFloat() * 5), Tour.y0 + 1.8 + r.nextFloat() * 1.2, Tour.wz(5.5 + r.nextFloat() * 3), kind));
					}
				}
			});
		}
		if (key.equals("firefly")) {
			// a denser swarm close to the camera (the stop's own fireflies are spread across the whole glade)
			c.ctx.runOnClient(mc -> {
				var r = new java.util.Random(7);
				for (int k = 0; k < 40; k++) {
					Critters.addReaction(new dev.nature.client.critter.Firefly(mc.level, Tour.wx(3 + r.nextFloat() * 8), Tour.y0 + 1.4 + r.nextFloat() * 1.8, Tour.wz(5.5 + r.nextFloat() * 5)));
				}
			});
		}
		double[] a0 = resolve(e0), a1 = resolve(e1), b0 = resolve(t0), b1 = resolve(t1);
		c.cmd(name.equals("starlings") ? "gamemode creative @a" : "gamemode spectator @a"); // the flock lifts as you walk up
		c.cmd("time set " + time);
		if (a0 != null && Math.min(a0[1], a1[1]) < Tour.y0 + 3.0) {
			clearGrass(a0, a1, b0, b1);
		}
		c.fov(fov);
		if (a0 != null) {
			eye(a0, b0);
		}
		c.ctx.waitTicks(10);
		c.clip(name, frames, step, i -> {
			if (a0 != null) {
				double t = smooth(i / (double) Math.max(1, frames - 1));
				eye(lerp(a0, a1, t), lerp(b0, b1, t));
			}
		});
	}

	/** Low shots: pull up the grass tufts between the camera and its subject, as you would on a real set. */
	private static void clearGrass(double[]... pts) {
		double x0 = 1e9, x1 = -1e9, z0 = 1e9, z1 = -1e9;
		for (double[] p : pts) {
			x0 = Math.min(x0, p[0]); x1 = Math.max(x1, p[0]);
			z0 = Math.min(z0, p[2]); z1 = Math.max(z1, p[2]);
		}
		c.ctx.runOnClient(mc -> {
			Tour.quietFor(20);
			NatureClient.reactionsMuted = true;
		});
		String box = String.format(Locale.ROOT, "%d %d %d %d %d %d", (int) Math.floor(x0 - 1), Tour.y0 + 1, (int) Math.floor(z0 - 1),
			(int) Math.floor(x1 + 1), Tour.y0 + 2, (int) Math.floor(z1 - 0.6));
		for (String b : new String[] {"short_grass", "fern", "tall_grass"}) {
			c.cmd("fill " + box + " air replace " + b);
		}
		c.ctx.waitTicks(5);
	}

	/** Walk up to a flock of starlings feeding on the grass: they lift together and swirl; the camera follows them. */
	private static void starlings() {
		stage("starling");
		c.cmd("gamemode creative @a"); // the flock lifts as you walk up
		c.cmd("time set 11000");
		c.fov(70);
		double[] start = P(7, 2.62, -12);
		Path d = c.dir("starlings", 1);
		int n = 0;
		double[] cam = start.clone();
		boolean up = false;
		int after = 0;
		while (after < 170 && n < 400) {
			double[] fc = flockCentre();
			if (!up) {
				cam = lerp(start, P(7, 2.62, -4), Math.min(1, n / 80.0));
				eye(cam, fc == null ? P(7, 1.2, -1) : new double[] {fc[0], fc[1], fc[2]});
				up = fc != null && fc[1] > Tour.y0 + 2.5;
			} else {
				if (fc == null) {
					break;
				}
				after++;
				// trail along under the flock, keeping it in view
				double[] want = {fc[0] + (cam[0] - fc[0]) * 0.9, Tour.y0 + 2.62, fc[2] - 11};
				cam = lerp(cam, want, 0.08);
				eye(cam, fc);
			}
			c.ctx.waitTicks(1);
			if (!c.preview || n % 10 == 0) {
				c.shot(d, String.format(Locale.ROOT, "%04d", n));
			}
			n++;
		}
		ShowcaseCapture.log("clip starlings (" + n + " frames)");
	}

	private static double[] flockCentre() {
		return c.ctx.computeOnClient(mc -> {
			double x = 0, y = 0, z = 0;
			int k = 0;
			for (Critter b : Critters.of(Species.STARLING)) {
				x += b.x(); y += b.y(); z += b.z(); k++;
			}
			return k == 0 ? null : new double[] {x / k, y / k, z / k};
		});
	}

	/** A fox stalking a field mouse on open grass at dusk: it creeps, freezes, then leaps and pounces. */
	/**
	 * The hunt: creep, freeze, pounce. The mouse wanders where it likes, so the camera pans to keep both in
	 * view, and it films takes until one has the lot (each take keeps its own folder).
	 */
	private static void fox() {
		stage("hedgehog");
		clearGrass(P(2, 1, 5), P(12, 1, 18));
		c.cmd("gamemode spectator @a");
		c.cmd("time set 12100");
		c.fov(45);
		for (int take = 1; take <= 6; take++) {
			c.ctx.runOnClient(mc -> Critters.removeAll());
			c.ctx.waitTicks(3);
			double[] e = P(6.4, 2.0, 8.2);
			eye(e, P(6.2, 1.3, 13));
			c.ctx.waitTicks(10);
			c.ctx.runOnClient(mc -> {
				var mouse = new dev.nature.client.critter.Mouse(mc.level, Tour.wx(8), Tour.y0 + 1, Tour.wz(12.8), Tour.wx(8), Tour.wz(12.8)).ambient();
				Critters.addReaction(mouse);
				Critters.addReaction(new dev.nature.client.critter.Fox(mc.level, Tour.wx(4.3), Tour.y0 + 1, Tour.wz(13.4), false).hunting(mouse));
			});
			Path d = dir("fox_" + take, 1);
			double[] look = null;
			double[] last = null;
			int n = 0, still = 0, longest = 0, pounce = -1;
			boolean caught = false;
			while (n < 230 && (pounce < 0 || n < pounce + 50)) {
				// {fox x,y,z, look-at x,y,z, mouse alive}
				double[] now = c.ctx.computeOnClient(mc -> {
					var foxes = Critters.of(Species.FOX);
					if (foxes.isEmpty()) {
						return null;
					}
					Critter f = foxes.get(0);
					var mice = Critters.of(Species.MOUSE);
					Critter m = mice.isEmpty() ? f : mice.get(0);
					return new double[] {f.x(), f.y(), f.z(), (f.x() + m.x()) / 2, Tour.y0 + 1.35, (f.z() + m.z()) / 2, mice.isEmpty() ? 0 : 1};
				});
				if (now == null) {
					break;
				}
				if (last != null && pounce < 0) {
					still = Math.hypot(now[0] - last[0], now[2] - last[2]) < 0.002 ? still + 1 : 0;
					longest = Math.max(longest, still);
				}
				if (pounce < 0 && now[1] > Tour.y0 + 1.25) {
					pounce = n;
				}
				caught |= pounce >= 0 && now[6] == 0;
				last = now;
				double ease = pounce >= 0 ? 0.05 : 0.08;
				look = look == null ? new double[] {now[3], now[4], now[5]}
					: lerp(look, new double[] {now[3], now[4], now[5]}, ease);
				eye(e, look);
				n = frame(d, n, 1);
			}
			ShowcaseCapture.log("fox take " + take + ": " + n + " frames, longest freeze " + longest + ", pounce at " + pounce + ", caught " + caught);
			if (longest >= 12 && pounce > 25 && caught) {
				break;
			}
		}
		ShowcaseCapture.log("clip fox");
	}

	private static double smooth(double t) {
		return t * t * (3 - 2 * t);
	}

	// ------------------------------------------------------------------ reaction shots

	/** Stops the staging: from here on only the mod's own code acts, as in a normal game. */
	private static void live(String gamemode) {
		c.ctx.runOnClient(mc -> {
			Tour.stop(mc);
			NatureClient.ambientPaused = false;
			NatureClient.reactionsMuted = false;
		});
		c.cmd("gamemode " + gamemode + " @a");
	}

	private static void camera(CameraType type) {
		c.ctx.runOnClient(mc -> mc.options.setCameraType(type));
	}

	private static void hold(int ticks, Runnable press, Runnable release) {
		press.run();
		c.ctx.waitTicks(ticks);
		release.run();
	}

	private static int count(Species s) {
		return c.ctx.computeOnClient(mc -> Critters.of(s).size());
	}

	private static Path dir(String name, int step) {
		return c.dir(name, step);
	}

	private static int frame(Path dir, int n, int step) {
		c.ctx.waitTicks(step);
		if (!c.preview || n % 10 == 0) {
			c.shot(dir, String.format(Locale.ROOT, "%04d", n));
		}
		return n + 1;
	}

	/** Butterflies settled in the meadow; you break into a sprint towards them and they scatter. */
	private static void sprint() {
		stage("butterfly");
		live("survival");
		c.fov(70);
		eye(P(14, 1 + 1.62, -1), P(14, 1.4, 8));
		c.ctx.waitTicks(60);
		Path d = dir("sprint", 1);
		int n = 0;
		for (int i = 0; i < 20; i++) n = frame(d, n, 1);
		c.ctx.getInput().holdKey(o -> o.keyUp);
		c.ctx.getInput().holdKey(o -> o.keySprint);
		for (int i = 0; i < 26; i++) n = frame(d, n, 1);
		c.ctx.getInput().releaseKey(o -> o.keyUp);
		c.ctx.getInput().releaseKey(o -> o.keySprint);
		for (int i = 0; i < 34; i++) n = frame(d, n, 1);
		ShowcaseCapture.log("clip sprint");
	}

	/** Stand still until the wildlife settles, then creep up on the birds: they let you come close. */
	private static void sneak() {
		stage("songbird");
		live("survival");
		c.fov(70);
		eye(P(14, 1 + 1.62, -21), P(13, 1.8, -14));
		c.ctx.waitTicks(320); // standing still: Calm builds up after three seconds and peaks after about twelve
		Path d = dir("sneak", 1);
		int n = 0;
		for (int i = 0; i < 10; i++) n = frame(d, n, 1);
		c.ctx.getInput().holdKey(o -> o.keyShift);
		c.ctx.getInput().holdKey(o -> o.keyUp);
		for (int i = 0; i < 75; i++) n = frame(d, n, 1);
		c.ctx.getInput().releaseKey(o -> o.keyUp);
		for (int i = 0; i < 45; i++) n = frame(d, n, 1);
		c.ctx.getInput().releaseKey(o -> o.keyShift);
		ShowcaseCapture.log("clip sneak");
	}

	/** Stand still in the meadow long enough and a butterfly comes to sit on your head (third person, from the front). */
	private static void headVisit() {
		stage("bee"); // bees on the flowers; the butterflies come from the mod itself
		live("survival");
		c.ctx.runOnClient(mc -> {
			for (int i = 0; i < 4; i++) {
				Critters.addReaction(new Butterfly(mc.level, Tour.wx(12 + i), Tour.y0 + 2.2, Tour.wz(8), Butterfly.Kind.values()[1 + i]));
			}
		});
		c.fov(40);
		camera(CameraType.THIRD_PERSON_FRONT);
		eye(P(14, 1 + 1.62, 5), P(14, 1 + 1.62, 0));
		int waited = 0;
		while (waited < 4000 && !c.ctx.computeOnClient(mc -> visiting())) {
			c.ctx.waitTicks(10);
			waited += 10;
		}
		ShowcaseCapture.log("head visit after " + waited + " ticks still");
		c.clip("headvisit", 140, 1, i -> {});
		camera(CameraType.FIRST_PERSON);
	}

	private static boolean visiting() {
		for (Critter b : Critters.of(Species.BUTTERFLY)) {
			if (b instanceof Butterfly bf && bf.visiting()) {
				return true;
			}
		}
		return false;
	}

	/** Hacking at a tree trunk by hand: whatever lives in the tree takes fright. */
	private static void chop() {
		String log = (int) Math.floor(Tour.wx(-14)) + " %d " + (int) Math.floor(Tour.wz(8)) + " oak_log";
		stage("bell");
		live("survival");
		c.cmd("time set 3000");
		c.cmd("item replace entity @a weapon.mainhand with minecraft:iron_axe");
		c.cmd("attribute @p minecraft:camera_distance base set 10");
		c.fov(70);
		camera(CameraType.THIRD_PERSON_BACK);
		// No passing birds: whatever flies here was sent up by the chopping itself.
		c.ctx.runOnClient(mc -> NatureClient.ambientPaused = true);
		for (int attempt = 0; attempt < 12; attempt++) {
			for (int k = 2; k <= 3; k++) {
				c.cmd("setblock " + String.format(Locale.ROOT, log, Tour.y0 + k));
			}
			// Clear the last take's critters, so any bird in shot is one the chopping sent up.
			c.ctx.runOnClient(mc -> Critters.removeAll());
			eye(P(-14, 1 + 1.62, 5.4), P(-14, 2.7, 8));
			c.ctx.waitTicks(20);
			Path d = dir("chop", 1);
			int n = 0;
			for (int i = 0; i < 12; i++) n = frame(d, n, 1);
			int before = count(Species.SONGBIRD);
			int most = before;
			c.ctx.getInput().holdKey(o -> o.keyAttack);
			for (int i = 0; i < 18; i++) {
				n = frame(d, n, 1);
				most = Math.max(most, count(Species.SONGBIRD));
			}
			c.ctx.getInput().releaseKey(o -> o.keyAttack);
			for (int i = 0; i < 40; i++) {
				n = frame(d, n, 1);
				most = Math.max(most, count(Species.SONGBIRD));
			}
			ShowcaseCapture.log("chop attempt " + attempt + ": songbirds " + before + " -> " + most);
			if (most - before >= 2) {
				ShowcaseCapture.log("clip chop");
				break;
			}
		}
		c.ctx.runOnClient(mc -> NatureClient.ambientPaused = false);
		camera(CameraType.FIRST_PERSON);
		c.cmd("attribute @p minecraft:camera_distance base reset");
		for (int k = 2; k <= 3; k++) {
			c.cmd("setblock " + String.format(Locale.ROOT, log, Tour.y0 + k));
		}
	}

	/** Ringing the bell by hand sends birds up out of the tree. */
	private static void bell() {
		stage("bell");
		live("creative");
		c.fov(90);
		c.cmd("gamemode creative @a");
		eye(P(-9.6, 2.62, 0.6), P(-11, 2.85, 3));
		c.ctx.waitTicks(30);
		Path d = dir("bell", 1);
		int n = 0;
		for (int i = 0; i < 20; i++) n = frame(d, n, 1);
		int birds = count(Species.SONGBIRD);
		c.ctx.getInput().holdKey(o -> o.keyUse);
		for (int i = 0; i < 3; i++) n = frame(d, n, 1);
		c.ctx.getInput().releaseKey(o -> o.keyUse);
		for (int i = 0; i < 87; i++) n = frame(d, n, 1);
		ShowcaseCapture.log("clip bell: songbirds " + birds + " -> " + count(Species.SONGBIRD));
	}

	/** Dropping bread by the pond: songbirds come down to it and the ducks paddle over. */
	private static void feeding() {
		stage("duck");
		live("survival");
		c.cmd("time set 3000");
		c.cmd("item replace entity @a weapon.mainhand with minecraft:bread 16");
		c.fov(70);
		eye(P(-6.5, 1 + 1.62, 4), P(-4, 1, 7));
		c.ctx.waitTicks(20);
		Path d = dir("feeding", 2);
		int n = 0;
		for (int i = 0; i < 6; i++) n = frame(d, n, 2);
		for (int k = 0; k < 3; k++) {
			c.ctx.getInput().pressKey(o -> o.keyDrop);
			n = frame(d, n, 2);
		}
		for (int i = 0; i < 140; i++) n = frame(d, n, 2);
		ShowcaseCapture.log("clip feeding");
	}

	/** Casting into the pond: fish come to nose at the bobber, and a heron flies in to watch, then steals a fish. */
	private static void fishing() {
		stage("fish");
		live("survival");
		c.cmd("time set 3000");
		c.cmd("item replace entity @a weapon.mainhand with minecraft:fishing_rod");
		c.fov(50);
		for (int attempt = 0; attempt < 14; attempt++) {
			c.ctx.runOnClient(mc -> Critters.of(Species.HERON).forEach(Critter::remove));
			eye(P(0, 1 + 1.62, 14), P(0, 1.2, 9));
			c.ctx.waitTicks(20);
			c.ctx.getInput().pressKey(o -> o.keyUse);
			int waited = 0;
			// Wait for the one that comes to watch you fish; a wild heron passing by would keep it away.
			boolean came = false;
			int inWater = 0;
			while (!came && waited < 700) {
				c.ctx.waitTicks(5);
				waited += 5;
				inWater += c.ctx.computeOnClient(mc -> mc.player.fishing != null && mc.player.fishing.isInWater() ? 5 : 0);
				came = c.ctx.computeOnClient(mc -> {
					boolean any = false;
					for (Critter h : Critters.of(Species.HERON)) {
						if (h instanceof dev.nature.client.critter.Bird b && b.isWatching()) {
							any = true;
						} else {
							h.remove();
						}
					}
					return any;
				});
			}
			double[] shot = null;
			if (came) {
				c.ctx.waitTicks(130); // let it land and settle
				// {eye x,y,z, look-at x,y,z, angle between heron and float, heron distance, watching}
				shot = c.ctx.computeOnClient(mc -> {
					var hook = mc.player.fishing;
					if (hook == null || Critters.of(Species.HERON).isEmpty()) {
						return null;
					}
					Critter h = Critters.of(Species.HERON).get(0);
					double ex = mc.player.getX(), ez = mc.player.getZ();
					double angle = Math.toDegrees(Math.abs(Math.atan2(h.x() - ex, h.z() - ez) - Math.atan2(hook.getX() - ex, hook.getZ() - ez)));
					angle = Math.min(angle, 360 - angle);
					double hd = Math.hypot(h.x() - ex, h.z() - ez), kd = Math.hypot(hook.getX() - ex, hook.getZ() - ez);
					// look between the two of them, by direction, so both stay in frame
					double dx = (h.x() - ex) / hd * 0.65 + (hook.getX() - ex) / kd * 0.35;
					double dz = (h.z() - ez) / hd * 0.65 + (hook.getZ() - ez) / kd * 0.35;
					double len = Math.hypot(dx, dz);
					return new double[] {ex, mc.player.getEyeY(), ez, ex + dx / len * hd, h.y() + 0.5, ez + dz / len * hd,
						angle, hd, h instanceof dev.nature.client.critter.Bird b && b.isWatching() && b.isSitting() ? 1 : 0};
				});
			}
			ShowcaseCapture.log("fishing attempt " + attempt + (shot == null ? ": no heron in " + waited + " ticks, float in water for " + inWater : String.format(Locale.ROOT, ": heron %.0f deg from the float, %.1f away, waiting %b", shot[6], shot[7], shot[8] > 0)));
			if (shot == null || shot[6] > 40 || shot[7] > 11 || shot[8] == 0) {
				if (c.ctx.computeOnClient(mc -> mc.player.fishing != null)) {
					c.ctx.getInput().pressKey(o -> o.keyUse);
				}
				c.ctx.waitTicks(30);
				continue;
			}
			eye(new double[] {shot[0], shot[1], shot[2]}, new double[] {shot[3], shot[4], shot[5]});
			// Big butterflies drifting right past the lens hid the heron last time.
			c.ctx.runOnClient(mc -> Critters.of(Species.BUTTERFLY).forEach(Critter::remove));
			c.ctx.waitTicks(10);
			Path d = dir("fishing", 1);
			int n = 0;
			for (int i = 0; i < 35; i++) n = frame(d, n, 1);
			c.ctx.getInput().pressKey(o -> o.keyUse); // reel in: it makes its move
			for (int i = 0; i < 95; i++) n = frame(d, n, 1);
			ShowcaseCapture.log("clip fishing");
			return;
		}
	}

	/** A lit campfire at night: moths find it. */
	private static void campfire() {
		stage("door");
		c.ctx.runOnClient(mc -> Critters.removeAll());
		c.ctx.waitTicks(5);
		live("survival");
		c.cmd("time set 14000");
		c.fov(50);
		eye(P(20, 1 + 1.62, -3.2), P(20, 2.6, 2));
		c.ctx.waitTicks(40);
		int waited = 0;
		while (count(Species.MOTH) < 3 && waited < 1600) {
			c.ctx.waitTicks(20);
			waited += 20;
		}
		ShowcaseCapture.log("campfire: " + count(Species.MOTH) + " moths after " + waited + " ticks");
		c.clip("campfire", 140, 1, i -> {});
	}

	/** Opening an old door: now and then a spider or woodlouse is living in the frame. */
	private static void door() {
		stage("door");
		live("creative");
		c.fov(60);
		for (int attempt = 0; attempt < 60; attempt++) {
			eye(P(-7, 1 + 1.62, -13), P(-7, 2, -10));
			c.ctx.waitTicks(10);
			int before = nearDoor();
			Path d = dir("door", 1);
			int n = 0;
			for (int i = 0; i < 10; i++) n = frame(d, n, 1);
			c.ctx.getInput().pressKey(o -> o.keyUse);
			for (int i = 0; i < 70; i++) n = frame(d, n, 1);
			if (nearDoor() > before) {
				ShowcaseCapture.log("clip door on attempt " + attempt);
				return;
			}
			c.ctx.getInput().pressKey(o -> o.keyUse);
			c.ctx.waitTicks(10);
		}
		ShowcaseCapture.log("door: nothing came out");
	}

	private static int nearDoor() {
		double dx = Tour.wx(-7), dz = Tour.wz(-10);
		return c.ctx.computeOnClient(mc -> {
			int n = 0;
			for (Species s : new Species[] {Species.SPIDER, Species.BEETLE}) {
				for (Critter k : Critters.of(s)) {
					if (Math.abs(k.x() - dx) < 2.5 && Math.abs(k.z() - dz) < 2.5) {
						n++;
					}
				}
			}
			return n;
		});
	}

	/** Tilling a row of new soil and sowing it: worms come up, and garden birds drop in. */
	private static void garden() {
		stage("crow");
		c.ctx.runOnClient(mc -> Critters.removeAll());
		live("survival");
		c.cmd("time set 3000");
		c.fov(70);
		Path d = dir("garden", 1);
		int n = 0;
		for (int k = 0; k < 5; k++) {
			c.cmd("item replace entity @a weapon.mainhand with minecraft:iron_hoe");
			eye(P(8, 1 + 1.62, -9), P(10, 0.9, -12 + k));
			n = frame(d, n, 1);
			c.ctx.getInput().pressKey(o -> o.keyUse);
			for (int i = 0; i < 25; i++) n = frame(d, n, 1);
			c.cmd("item replace entity @a weapon.mainhand with minecraft:wheat_seeds 16");
			n = frame(d, n, 1);
			c.ctx.getInput().pressKey(o -> o.keyUse);
			for (int i = 0; i < 20; i++) n = frame(d, n, 1);
		}
		for (int i = 0; i < 80; i++) n = frame(d, n, 1);
		ShowcaseCapture.log("clip garden");
	}

	/** A real thunderstorm over the meadow: everything takes cover, and comes back out together after. */
	private static void storm() {
		stage("storm");
		live("spectator");
		c.cmd("time set 3000");
		c.fov(60);
		eye(P(14, 2.3, 0.5), P(14, 1.3, 8));
		Path d = dir("storm", 4);
		int n = 0;
		for (int i = 0; i < 15; i++) n = frame(d, n, 4);
		c.cmd("weather thunder");
		for (int i = 0; i < 50; i++) n = frame(d, n, 4);
		c.cmd("weather clear");
		for (int i = 0; i < 70; i++) n = frame(d, n, 4);
		ShowcaseCapture.log("clip storm");
	}

	/** Sprinting down the leaf-strewn path kicks the leaves up (third person). */
	private static void leafKick() {
		stage("butterfly");
		c.ctx.runOnClient(mc -> Critters.removeAll());
		live("survival");
		c.cmd("time set 2500");
		c.fov(70);
		camera(CameraType.THIRD_PERSON_BACK);
		eye(P(-17, 1 + 1.62, -2), P(10, 1 + 1.62, -2));
		c.ctx.waitTicks(20);
		Path d = dir("leafkick", 1);
		int n = 0;
		for (int i = 0; i < 8; i++) n = frame(d, n, 1);
		c.ctx.getInput().holdKey(o -> o.keyUp);
		c.ctx.getInput().holdKey(o -> o.keySprint);
		for (int i = 0; i < 70; i++) n = frame(d, n, 1);
		c.ctx.getInput().releaseKey(o -> o.keyUp);
		c.ctx.getInput().releaseKey(o -> o.keySprint);
		for (int i = 0; i < 12; i++) n = frame(d, n, 1);
		camera(CameraType.FIRST_PERSON);
		ShowcaseCapture.log("clip leafkick");
	}

	/** A bow shot into the tree: birds burst out of it. */
	private static void arrow() {
		stage("bell");
		live("creative");
		c.cmd("item replace entity @a weapon.mainhand with minecraft:bow");
		c.fov(70);
		for (int attempt = 0; attempt < 6; attempt++) {
			eye(P(-13, 1 + 1.62, -1), P(-14, 6, 8));
			c.ctx.waitTicks(20);
			int before = count(Species.SONGBIRD);
			Path d = dir("arrow", 1);
			int n = 0;
			for (int i = 0; i < 10; i++) n = frame(d, n, 1);
			c.ctx.getInput().holdKey(o -> o.keyUse);
			for (int i = 0; i < 22; i++) n = frame(d, n, 1);
			c.ctx.getInput().releaseKey(o -> o.keyUse);
			for (int i = 0; i < 70; i++) n = frame(d, n, 1);
			if (count(Species.SONGBIRD) > before) {
				ShowcaseCapture.log("clip arrow on attempt " + attempt);
				return;
			}
			stage("bell");
			live("creative");
		}
		ShowcaseCapture.log("arrow: no burst");
	}

	/** The same moment with the shader pack off and on, for the before/after wipe. */
	private static void wipe() {
		stage("butterfly");
		c.cmd("gamemode spectator @a");
		c.cmd("time set 1500");
		c.fov(60);
		eye(P(10, 1.6, 2), P(14, 1.3, 8));
		c.ctx.waitTicks(40);
		c.ctx.runOnClient(mc -> NatureClient.ambientPaused = true);
		Path d = c.dir("wipe", 1);
		GalleryCapture.shaders(c.ctx, false);
		c.ctx.waitTicks(60);
		c.shot(d, "0000");
		GalleryCapture.shaders(c.ctx, true);
		c.ctx.waitTicks(60);
		c.shot(d, "0001");
	}

	static void settings(ShowcaseCapture cap) {
		cap.ctx.runOnClient(mc -> mc.gui.hud.toggle());
		cap.ctx.setScreen(() -> new NatureSettingsScreen(null));
		cap.ctx.getInput().setCursorPos(2, 2);
		cap.ctx.waitTicks(10);
		Path d = cap.dir("settings", 1);
		cap.shot(d, "0000");
		cap.ctx.setScreen(() -> null);
	}

}
