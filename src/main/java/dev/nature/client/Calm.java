package dev.nature.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * How calm you are. Standing still (or creeping while sneaking) for a few seconds slowly calms the
 * wildlife around you, so it lets you come closer and butterflies drift over; a sudden sprint, jump or
 * swing breaks the spell and startles anything close.
 */
public final class Calm {
	private static float calm;
	private static int still;
	private static double lx;
	private static double lz;
	private static boolean wasOnGround = true;

	private Calm() {}

	public static float level() {
		return NatureConfig.calm ? calm : 0.0F;
	}

	/** How many ticks you've stood (or crept) still. */
	public static int stillTicks() {
		return still;
	}

	/** Fully calm, as if you had been standing still for a while (the gallery capture uses this). */
	public static void settle() {
		calm = 1.0F;
		still = 100;
	}

	public static void tick(Minecraft mc) {
		LocalPlayer p = mc.player;
		if (p == null) {
			calm = 0.0F;
			return;
		}
		double dx = p.getX() - lx;
		double dz = p.getZ() - lz;
		lx = p.getX();
		lz = p.getZ();
		double speed = Math.sqrt(dx * dx + dz * dz);
		boolean jumped = wasOnGround && !p.onGround() && p.getDeltaMovement().y > 0.2;
		wasOnGround = p.onGround();
		boolean sudden = p.isSprinting() || jumped || mc.options.keyAttack.isDown();
		boolean quiet = speed < 0.02 || (p.isShiftKeyDown() && speed < 0.09);
		if (sudden) {
			if (calm > 0.3F) {
				// Breaking the stillness startles what had crept close.
				Critters.scare(p.getX(), p.getY(), p.getZ(), 4.0 + calm * 3.0, 0.7F);
			}
			still = 0;
			calm = 0.0F;
		} else if (quiet) {
			still++;
			if (still > 60) {
				calm = Math.min(1.0F, calm + 0.006F);
			}
		} else {
			still = 0;
			calm = Math.max(0.0F, calm - 0.04F);
		}
	}

	/** Multiplier on how far away a critter takes fright from this player. */
	public static double fearFactor(Player p) {
		double f;
		if (p.isSprinting()) {
			f = 1.7;
		} else if (p.isShiftKeyDown()) {
			f = 0.55;
		} else {
			f = 1.0;
		}
		Minecraft mc = Minecraft.getInstance();
		if (p == mc.player) {
			f *= 1.0 - 0.65 * level();
		}
		return f;
	}
}
