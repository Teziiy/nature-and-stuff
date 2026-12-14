package dev.nature.gallery;

import dev.nature.client.Species;
import dev.nature.client.critter.Critter;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;

/** A scatter of bread crumbs and seed on the ground for the tour's feeding scene. Just a picture: nothing to pick up. */
public class Crumbs extends Critter {
	private static final float[][] BITS = {
		{0.0F, 0.0F, 1.0F}, {2.5F, 1.2F, 0.7F}, {-2.2F, 2.0F, 0.8F}, {1.0F, -2.6F, 0.9F}, {-3.0F, -1.0F, 0.6F},
		{3.4F, -1.8F, 0.5F}, {-0.8F, 3.4F, 0.6F}, {0.6F, 1.8F, 0.5F}, {-1.6F, -2.8F, 0.5F}, {4.0F, 0.6F, 0.5F}};

	public Crumbs(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.SONGBIRD);
		this.lifetime = 20 * 90;
		this.setSize(0.6F, 0.1F);
	}

	@Override
	protected void think() {
		this.yaw = this.oYaw;
	}

	@Override
	protected void render(Shape s, float pt) {
		for (int i = 0; i < BITS.length; i++) {
			float[] b = BITS[i];
			int c = i % 3 == 0 ? 0xC8904A : i % 3 == 1 ? 0xE8D0A0 : 0x8A7A4A; // crust, crumb, seed
			s.box(b[0], b[2] * 0.5F, b[1], b[2], b[2], b[2] * (i % 2 == 0 ? 1.4F : 1.0F), c);
		}
	}
}
