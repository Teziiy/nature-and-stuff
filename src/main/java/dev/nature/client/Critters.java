package dev.nature.client;

import dev.nature.client.critter.Critter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.QuadParticleGroup;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;

/**
 * All live critters. They are kept in the mod's own particle group (so the vanilla particle limit never
 * squeezes them out) and drawn after vanilla's particles by {@link dev.nature.client.mixin.ParticleEngineMixin}.
 */
public final class Critters {
	private static QuadParticleGroup group;
	private static ClientLevel level;
	private static final List<Critter> LIVE = new ArrayList<>();
	private static final int[] COUNTS = new int[Species.values().length];

	private Critters() {}

	private static void ensure(Minecraft mc) {
		if (group == null || mc.level != level) {
			level = mc.level;
			group = new QuadParticleGroup(mc.particleEngine, ParticleRenderType.SINGLE_QUADS);
			LIVE.clear();
			java.util.Arrays.fill(COUNTS, 0);
		}
	}

	public static int count(Species s) {
		return COUNTS[s.ordinal()];
	}

	public static int total() {
		return LIVE.size();
	}

	/** Is there room for one more of this kind (ambient spawning)? */
	public static boolean room(Species s) {
		return s.on() && count(s) < s.limit() && LIVE.size() < NatureConfig.maxCritters;
	}

	/** Ambient spawn: respects the per-kind limit. */
	public static boolean add(Critter c) {
		return room(c.species) && put(c);
	}

	/**
	 * Reaction spawn (something you did made it appear): allowed a little past the per-kind limit, so
	 * chopping a tree in a busy forest still sends birds out.
	 */
	public static boolean addReaction(Critter c) {
		Species s = c.species;
		if (!s.on() || LIVE.size() >= NatureConfig.maxCritters || count(s) >= s.limit() * 2 + 4) {
			return false;
		}
		return put(c);
	}

	private static boolean put(Critter c) {
		Minecraft mc = Minecraft.getInstance();
		ensure(mc);
		if (!group.add(c)) {
			return false;
		}
		LIVE.add(c);
		COUNTS[c.species.ordinal()]++;
		return true;
	}

	public static void tick(Minecraft mc) {
		ensure(mc);
		group.tickParticles();
		if (LIVE.removeIf(c -> !c.isAlive())) {
			java.util.Arrays.fill(COUNTS, 0);
			for (Critter c : LIVE) {
				COUNTS[c.species.ordinal()]++;
			}
		}
	}

	/** Startle every critter within radius of a point. */
	public static void scare(double x, double y, double z, double radius, float strength) {
		double r2 = radius * radius;
		for (Critter c : new ArrayList<>(LIVE)) {
			double dx = c.x() - x;
			double dy = c.y() - y;
			double dz = c.z() - z;
			if (dx * dx + dy * dy + dz * dz < r2) {
				c.scare(x, y, z, strength);
			}
		}
	}

	/** Live critters of one kind (for flocks, families and "is there one near here" checks). */
	public static List<Critter> of(Species s) {
		List<Critter> out = new ArrayList<>();
		for (Critter c : LIVE) {
			if (c.species == s) {
				out.add(c);
			}
		}
		return out;
	}

	public static boolean anyNear(Species s, double x, double y, double z, double radius) {
		double r2 = radius * radius;
		for (Critter c : LIVE) {
			if (c.species == s) {
				double dx = c.x() - x;
				double dy = c.y() - y;
				double dz = c.z() - z;
				if (dx * dx + dy * dy + dz * dz < r2) {
					return true;
				}
			}
		}
		return false;
	}

	public static void clear() {
		group = null;
		level = null;
		LIVE.clear();
		java.util.Arrays.fill(COUNTS, 0);
	}

	public static void removeAll() {
		for (Critter c : LIVE) {
			c.remove();
		}
	}

	public static void extract(ParticlesRenderState state, Frustum frustum, Camera camera, float partialTicks) {
		if (group != null && !group.isEmpty()) {
			state.add(group.extractRenderState(frustum, camera, partialTicks));
		}
	}
}
