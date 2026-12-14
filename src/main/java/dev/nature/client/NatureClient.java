package dev.nature.client;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/**
 * Nature & Stuff: wildlife that reacts to you. Entirely client side: nothing is registered and nothing
 * is sent to the server, so it works on any server (vanilla included) and only you see your critters.
 */
public class NatureClient implements ClientModInitializer {
	private static boolean openSettings;
	/**
	 * Hooks for the screenshot capture in the development test game (src/gametest, not part of the released
	 * mod): stop wildlife appearing on its own, and ignore block changes while it builds its scenes.
	 */
	public static boolean ambientPaused;
	public static boolean reactionsMuted;

	@Override
	public void onInitializeClient() {
		NatureConfig.load();
		ClientTickEvents.END_CLIENT_TICK.register(NatureClient::tick);
		ClientCommandRegistrationCallback.EVENT.register((dispatcher, context) -> dispatcher.register(
			ClientCommands.literal("nature")
				.then(ClientCommands.literal("settings").executes(c -> {
					openSettings = true; // after the chat screen has closed
					return 1;
				}))
				.then(ClientCommands.literal("clear").executes(c -> {
					Critters.removeAll();
					c.getSource().sendFeedback(Component.literal("Cleared all critters."));
					return 1;
				}))
				.then(ClientCommands.literal("spawn").then(ClientCommands.argument("kind", StringArgumentType.word())
					.suggests((c, b) -> {
						for (Species s : Species.values()) {
							b.suggest(s.key());
						}
						return b.buildFuture();
					})
					.executes(c -> {
						String name = StringArgumentType.getString(c, "kind").toUpperCase(Locale.ROOT);
						Species s;
						try {
							s = Species.valueOf(name);
						} catch (IllegalArgumentException e) {
							c.getSource().sendError(Component.literal("Unknown critter: " + name.toLowerCase(Locale.ROOT)));
							return 0;
						}
						if (!s.on()) {
							c.getSource().sendError(Component.literal(s.title + " are turned off in the settings."));
							return 0;
						}
						int n = Spawner.debugSpawn(s, Minecraft.getInstance());
						if (n == 0) {
							c.getSource().sendError(Component.literal("No room for " + s.title.toLowerCase(Locale.ROOT) + " here (fish and ducks need water in front of you, woodpeckers a tree)."));
						}
						return n;
					})))
		));
	}

	private static void tick(Minecraft mc) {
		if (openSettings) {
			openSettings = false;
			mc.setScreenAndShow(new NatureSettingsScreen(null));
		}
		if (mc.level == null || mc.player == null) {
			Critters.clear();
			Watcher.reset();
			Visitors.reset();
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		Seasons.tick(mc.level);
		Calm.tick(mc);
		Critters.tick(mc);
		Watcher.tick(mc);
		Visitors.tick(mc);
		Spawner.tick(mc);
	}
}
