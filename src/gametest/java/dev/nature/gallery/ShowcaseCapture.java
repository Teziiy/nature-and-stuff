package dev.nature.gallery;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.function.IntConsumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Films the footage for the Modrinth page with a shader pack on: one clip per feature. Each clip is a folder of
 * numbered frames plus ticks.txt (game ticks between frames), so the page can label time-lapses and slow motion
 * honestly. Run with NATURE_GALLERY_ONLY=showcase; NATURE_SHOT picks clips (comma separated), "scout" looks around.
 */
final class ShowcaseCapture {
	static final int W = 1600, H = 900;

	final ClientGameTestContext ctx;
	final TestServerContext server;
	final Path out;
	final String only;

	ShowcaseCapture(ClientGameTestContext ctx, TestServerContext server, Path out) {
		this.ctx = ctx;
		this.server = server;
		this.out = out;
		this.only = System.getenv("NATURE_SHOT");
	}

	void run() {
		if (want("scout")) {
			scout();
			return;
		}
		setUp();
		Shots.all(this);
		if (want("settings")) {
			Shots.settings(this);
		}
	}

	/** The glade: a dressed copy of the old tour's set, cleared out of a birch forest. */
	private void setUp() {
		int x = -672, z = -288;
		int y = surface(x, z);
		cmd("gamemode creative @a");
		cmd(String.format(Locale.ROOT, "tp @a %d %d %d", x, y, z));
		ctx.waitTicks(100);
		cmd("kill @e[type=!player]");
		Tour.dressed = true;
		ctx.runOnClient(Tour::start);
		ctx.waitFor(mc -> Tour.ready(), 2400);
		ctx.waitTicks(100);
		cmd("kill @e[type=!player,type=!item]");
		log("glade at " + x + " " + y + " " + z);
	}

	final boolean preview = System.getenv("NATURE_PREVIEW") != null;

	// ------------------------------------------------------------------ scouting

	private static final String[] SCOUT = {"flower_forest", "meadow", "plains", "sunflower_plains", "cherry_grove", "forest",
		"birch_forest", "swamp", "river", "snowy_plains", "old_growth_birch_forest", "dark_forest"};

	private void scout() {
		Path dir = dir("scout", 1);
		time("noon");
		int n = 0;
		for (String b : SCOUT) {
			BlockPos p = findBiome(b);
			if (p == null) {
				log("scout " + b + ": none nearby");
				continue;
			}
			int y = surface(p.getX(), p.getZ());
			log("scout " + b + " at " + p.getX() + " " + y + " " + p.getZ());
			for (int yaw = 0; yaw < 360; yaw += 120) {
				cam(p.getX() + 0.5, y + 2.6, p.getZ() + 0.5, yaw, 8);
				ctx.waitTicks(yaw == 0 ? 120 : 30);
				shot(dir, String.format(Locale.ROOT, "%02d_%s_%03d", n, b, yaw));
			}
			n++;
		}
	}

	// ------------------------------------------------------------------ helpers

	BlockPos findBiome(String name) {
		ResourceKey<net.minecraft.world.level.biome.Biome> key = ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(name));
		return server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			var found = level.findClosestBiome3d(h -> h.is(key), BlockPos.ZERO.atY(70), 6400, 32, 64);
			return found == null ? null : found.getFirst();
		});
	}

	/** Height of the first free block above the ground (not counting leaves), loading the chunk if needed. */
	int surface(int x, int z) {
		return server.computeOnServer(s -> {
			ServerLevel level = s.overworld();
			level.getChunk(x >> 4, z >> 4);
			return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		});
	}

	void cmd(String c) {
		server.runCommand(c);
	}

	void time(String t) {
		cmd("time set " + t);
	}

	void fov(int fov) {
		ctx.runOnClient(mc -> mc.options.fov().set(fov));
	}

	void cam(double x, double y, double z, float yaw, float pitch) {
		cmd(String.format(Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", x, y, z, yaw, pitch));
	}

	boolean want(String name) {
		if (only == null || only.isBlank()) {
			return !name.equals("scout");
		}
		for (String s : only.split(",")) {
			if (s.trim().equals(name)) {
				return true;
			}
		}
		return false;
	}

	/** Records frames: before each one the camera callback runs, then {@code step} ticks pass. */
	void clip(String name, int frames, int step, IntConsumer camera) {
		Path dir = dir(name, step);
		for (int i = 0; i < frames; i++) {
			camera.accept(i);
			ctx.waitTicks(step);
			if (!preview || i % 10 == 0 || i == frames - 1) {
				shot(dir, String.format(Locale.ROOT, "%04d", i));
			}
		}
		log("clip " + name + " (" + frames + " frames, " + step + " ticks apart)");
	}

	Path dir(String name, int ticksPerFrame) {
		Path dir = out.resolve(name);
		try {
			if (Files.exists(dir)) {
				try (var s = Files.list(dir)) {
					s.forEach(p -> p.toFile().delete());
				}
			}
			Files.createDirectories(dir);
			Files.writeString(dir.resolve("ticks.txt"), Integer.toString(ticksPerFrame));
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		return dir;
	}

	void shot(Path dir, String name) {
		ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).withDestinationDir(dir).disableCounterPrefix());
	}

	static void log(String s) {
		System.out.println("[showcase] " + s);
	}
}
