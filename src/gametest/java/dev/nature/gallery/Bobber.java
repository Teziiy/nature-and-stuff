package dev.nature.gallery;

import dev.nature.client.Critters;
import dev.nature.client.Species;
import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Critter;
import dev.nature.client.critter.Fish;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;

/**
 * A pretend fishing float for the tour's fishing scene: fish come and nose at it, and when it's "reeled
 * in" any heron that was watching makes off with a fish. Only a picture; no real line or hook.
 */
public class Bobber extends Critter {
	public Bobber(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.FISH);
		this.lifetime = 20 * 120;
		this.setSize(0.2F, 0.2F);
	}

	@Override
	protected void think() {
		this.anim += 0.08F;
		if (this.age % 25 == 0) {
			java.util.List<Fish> near = new java.util.ArrayList<>();
			for (Critter c : Critters.of(Species.FISH)) {
				if (c instanceof Fish f) {
					double dx = f.x() - this.x;
					double dz = f.z() - this.z;
					if (dx * dx + dz * dz < 36) {
						near.add(f);
					}
				}
			}
			if (!near.isEmpty()) {
				near.get(this.random.nextInt(near.size())).nibble(this.x, this.y, this.z);
			}
		}
	}

	/** Reel in: a little splash, and a watching heron stabs at the water for a fish. */
	public void reel() {
		for (int i = 0; i < 5; i++) {
			this.level.addParticle(ParticleTypes.SPLASH, this.x + rand(-0.2F, 0.2F), this.y + 0.1, this.z + rand(-0.2F, 0.2F), 0.0, 0.15, 0.0);
		}
		for (Critter c : Critters.of(Species.HERON)) {
			if (c instanceof Bird b && b.isWatching()) {
				b.snatch();
			}
		}
		this.remove();
	}

	@Override
	protected void render(Shape s, float pt) {
		float bob = Mth.sin(Mth.lerp(pt, this.oAnim, this.anim)) * 0.3F;
		s.box(0.0F, bob, 0.0F, 1.6F, 1.4F, 1.6F, 0xF0F0F0);
		s.box(0.0F, 1.3F + bob, 0.0F, 1.6F, 1.2F, 1.6F, 0xD02020);
		s.box(0.0F, 2.6F + bob, 0.0F, 0.3F, 1.6F, 0.3F, 0x2A2A2A);
	}
}
