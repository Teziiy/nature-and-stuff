package dev.nature.client.critter;

import dev.nature.client.NatureConfig;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/**
 * A line of footprints pressed into the snow: a hare's bounding groups of four, or a fox's neat single
 * file. Just marks on the surface; they fade after a while.
 */
public class Tracks extends Critter {
	private final boolean fox;
	private final float[] prints; // x, y, z (block offsets) and heading for each step
	private final int steps;

	public Tracks(ClientLevel level, double x, double y, double z, boolean fox, double[][] path) {
		super(level, x, y, z, Species.TRACKS);
		this.fox = fox;
		this.steps = path.length;
		this.prints = new float[this.steps * 4];
		for (int i = 0; i < this.steps; i++) {
			this.prints[i * 4] = (float) (path[i][0] - x);
			this.prints[i * 4 + 1] = (float) (path[i][1] - y);
			this.prints[i * 4 + 2] = (float) (path[i][2] - z);
			this.prints[i * 4 + 3] = (float) path[i][3];
		}
		this.yaw = this.oYaw = 0.0F;
		this.lifetime = 20 * 60 * 4;
		this.fadeSpeed = 0.01F;
		this.setSize(1.0F, 0.1F);
	}

	@Override
	protected void think() {
		this.yaw = 0.0F;
	}

	@Override
	protected void render(Shape s, float pt) {
		float f = 16.0F / (float) NatureConfig.size;
		int mark = 0xC4CCD8;
		int deep = 0xAEB8C8;
		for (int i = 0; i < this.steps; i++) {
			s.push();
			s.translate(this.prints[i * 4] * f, this.prints[i * 4 + 1] * f + 0.06F, this.prints[i * 4 + 2] * f);
			s.rotateY(this.prints[i * 4 + 3]);
			if (this.fox) {
				// One neat oval print per step, alternating a little side to side.
				float side = (i % 2 == 0 ? 0.6F : -0.6F);
				s.box(side, 0.0F, 0.0F, 1.6F, 0.08F, 2.0F, mark);
				s.box(side, 0.02F, 0.2F, 1.0F, 0.08F, 1.0F, deep);
			} else {
				// A hare's bound: two long hind prints side by side ahead of two small fore prints, one behind the other.
				s.box(0.9F, 0.0F, 1.6F, 1.1F, 0.08F, 2.8F, mark);
				s.box(-0.9F, 0.0F, 1.6F, 1.1F, 0.08F, 2.8F, mark);
				s.box(0.0F, 0.0F, -1.2F, 0.9F, 0.08F, 1.1F, deep);
				s.box(0.2F, 0.0F, -2.8F, 0.9F, 0.08F, 1.1F, deep);
			}
			s.pop();
		}
	}
}
