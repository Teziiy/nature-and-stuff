package dev.nature.gallery;

import dev.nature.client.NatureClient;
import dev.nature.client.NatureSettingsScreen;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;

/**
 * Drives the game by itself to capture the gallery: builds a little showcase area (a tree, a pond, a meadow,
 * a farm, snow and sand, a cave, a campfire, a door and a bell), then puts out every critter and acts out
 * every scene in turn, taking screenshots. Also used to check how everything looks with a shader pack.
 *
 * Run with ./gradlew runClientGameTest. Output goes to the folder in NATURE_GALLERY_DIR (default "gallery").
 * NATURE_GALLERY_ONLY=shaders, with NATURE_SHADER_PACK set to a shader pack zip and the Sodium and Iris jars
 * passed in with -PshaderMods=folder, shoots a selection of stops with the pack on instead.
 */
public final class GalleryCapture implements FabricClientGameTest {
	private static final int W = 1600, H = 900;
	/** The stops shot with a shader pack on: a bit of everything, day and night, glowing and not. */
	private static final Set<String> SHADER_STOPS = Set.of("butterfly", "firefly", "glowworm", "songbird", "duck", "squirrel",
		"nest", "fish", "wisp", "bat", "kingfisher", "fox", "campfire", "feeding");

	private Path out;
	private ClientGameTestContext ctx;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.ctx = context;
		String dir = System.getenv("NATURE_GALLERY_DIR");
		out = Path.of(dir != null ? dir : "gallery");
		try {
			Files.createDirectories(out);
		} catch (Exception e) {
			throw new RuntimeException(e);
		}
		boolean shaders = "shaders".equals(System.getenv("NATURE_GALLERY_ONLY"));
		// NATURE_GALLERY_FROM=n skips the stops before stop n (to redo just the end of a run).
		String fromEnv = System.getenv("NATURE_GALLERY_FROM");
		int from = fromEnv != null ? Integer.parseInt(fromEnv) : 1;

		try (TestSingleplayerContext world = context.worldBuilder()
				.setUseConsistentSettings(false)
				.adjustSettings(s -> s.setSeed("nature-and-stuff"))
				.create()) {
			var server = world.getServer();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamemode creative @a");
			context.runOnClient(mc -> {
				mc.options.fov().set(70);
				mc.options.renderDistance().set(10);
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
				// Commands from the showcase builder go straight to the test server, in order.
				Tour.runner = command -> {
					MinecraftServer s = mc.getSingleplayerServer();
					if (s == null) {
						return;
					}
					String c = command.replace("@s", "@a");
					if (c.equals("gamemode creative")) {
						c = "gamemode creative @a";
					}
					final String run = c;
					s.execute(() -> s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), run));
				};
				ClientTickEvents.END_CLIENT_TICK.register(Tour::tick);
			});
			context.waitTicks(100);

			boolean showcase = "showcase".equals(System.getenv("NATURE_GALLERY_ONLY"));
			if (shaders || showcase) {
				shaders(context, true);
				context.waitTicks(100);
			}
			if (showcase) {
				new ShowcaseCapture(context, server, out).run();
				return;
			}

			context.runOnClient(Tour::start);
			context.waitFor(mc -> Tour.ready(), 2400);
			context.waitTicks(60);

			for (int i = 0; i < Tour.stops(); i++) {
				String key = Tour.key(i);
				if (i + 1 < from || shaders && !SHADER_STOPS.contains(key)) {
					continue;
				}
				// Vanilla animals wander in front of the camera, so clear them out (critters aren't entities).
				server.runCommand("kill @e[type=!player]");
				final int stop = i;
				context.runOnClient(mc -> Tour.show(stop, 20));
				context.waitFor(mc -> Tour.ready(), 1200);
				String name = String.format(Locale.ROOT, "%s%02d_%s", shaders ? "shader_" : "", i + 1, key);
				int left = context.computeOnClient(mc -> Tour.sceneLeft());
				if (left > 0) {
					// A scene: a shot as it starts, part way through, and once it has played out.
					context.waitTicks(40);
					shot(name + "_a");
					context.waitTicks(Math.max(20, left / 2));
					shot(name + "_b");
					context.waitFor(mc -> Tour.sceneLeft() == 0, 1200);
					context.waitTicks(60);
					shot(name + "_c");
				} else {
					context.waitTicks(50);
					shot(name);
				}
				log("Shot " + name);
			}

			if (!shaders) {
				// The settings screen, opened the way Mod Menu does, and Mod Menu's own mod list.
				context.runOnClient(mc -> {
					Tour.stop(mc);
					NatureClient.ambientPaused = false;
					mc.gui.hud.toggle();
				});
				context.setScreen(() -> new NatureSettingsScreen(null));
				context.getInput().setCursorPos(2, 2);
				context.waitTicks(10);
				shot("settings");
				context.setScreen(GalleryCapture::modMenuScreen);
				context.waitTicks(20);
				shot("modmenu");
				context.setScreen(() -> null);
			}
		}
	}

	/** Mod Menu's mod list, found by reflection (Mod Menu is only in the test game, not needed by the mod). */
	private static net.minecraft.client.gui.screens.Screen modMenuScreen() {
		try {
			Class<?> c = Class.forName("com.terraformersmc.modmenu.gui.ModsScreen");
			return (net.minecraft.client.gui.screens.Screen) c.getConstructor(net.minecraft.client.gui.screens.Screen.class).newInstance((Object) null);
		} catch (Exception e) {
			log("Couldn't open Mod Menu: " + e);
			return null;
		}
	}

	/** Copies the pack in NATURE_SHADER_PACK into Iris's folder and turns it on (Iris found by reflection). */
	static void shaders(ClientGameTestContext context, boolean on) {
		String packPath = System.getenv("NATURE_SHADER_PACK");
		if (packPath == null) {
			log("No NATURE_SHADER_PACK given: shooting without a pack");
			return;
		}
		context.runOnClient(mc -> {
			try {
				Path pack = Path.of(packPath);
				Class<?> iris = Class.forName("net.irisshaders.iris.Iris");
				Path packs = (Path) iris.getMethod("getShaderpacksDirectory").invoke(null);
				Files.createDirectories(packs);
				if (!Files.exists(packs.resolve(pack.getFileName()))) {
					Files.copy(pack, packs.resolve(pack.getFileName()), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
				}
				Object config = iris.getMethod("getIrisConfig").invoke(null);
				config.getClass().getMethod("setShaderPackName", String.class).invoke(config, pack.getFileName().toString());
				config.getClass().getMethod("setShadersEnabled", boolean.class).invoke(config, on);
				config.getClass().getMethod("save").invoke(config);
				iris.getMethod("reload").invoke(null);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
	}

	private void shot(String name) {
		ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).withDestinationDir(out).disableCounterPrefix());
	}

	private static void log(String s) {
		System.out.println("[gallery] " + s);
	}
}
