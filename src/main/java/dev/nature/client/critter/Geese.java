package dev.nature.client.critter;

import dev.nature.client.NatureConfig;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** A skein of geese flying over high up in a V, straight across the sky, wings beating slightly out of step. */
public class Geese extends Critter {
	private final int count;
	private final double vx;
	private final double vz;

	public Geese(ClientLevel level, double x, double y, double z, float heading) {
		super(level, x, y, z, Species.GEESE);
		this.count = 7 + this.random.nextInt(8);
		this.yaw = this.oYaw = heading;
		this.vx = Mth.sin(heading) * 0.22;
		this.vz = Mth.cos(heading) * 0.22;
		this.lifetime = 20 * 40;
		this.fadeSpeed = 0.02F;
		this.setSize(4.0F, 1.0F);
	}

	@Override
	protected void think() {
		this.anim += 0.35F;
		this.setPos(this.x + this.vx, this.y + Mth.sin(this.age * 0.02F) * 0.005, this.z + this.vz);
	}

	@Override
	protected double keepDistance() {
		return NatureConfig.range + 90.0;
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float f = 16.0F / (float) NatureConfig.size;
		for (int i = 0; i < this.count; i++) {
			// Leader at the tip, the rest alternating down the two arms.
			int rank = (i + 1) / 2;
			int side = i == 0 ? 0 : (i % 2 == 0 ? 1 : -1);
			float back = rank * 1.4F * f;
			float across = side * rank * 1.2F * f;
			s.push();
			s.translate(across, Mth.sin(i * 1.7F) * 0.25F * f, -back);
			this.goose(s, a - i * 0.45F);
			s.pop();
		}
	}

	private void goose(Shape s, float a) {
		int body = 0x7A6A58;
		s.box(0.0F, 0.0F, 0.0F, 3.2F, 2.8F, 6.4F, body);
		s.box(0.0F, -0.6F, 0.6F, 3.0F, 1.6F, 4.4F, 0xC8BCA8);
		s.box(0.0F, 0.0F, -3.6F, 2.4F, 1.0F, 1.2F, 0xF0F0EC);
		// Long black neck stretched out, white chin strap.
		s.box(0.0F, 0.4F, 5.2F, 1.2F, 1.2F, 4.6F, 0x1C1C1C);
		s.box(0.0F, 0.5F, 7.9F, 1.6F, 1.5F, 1.8F, 0x1C1C1C);
		s.box(0.0F, 0.3F, 7.9F, 1.7F, 0.6F, 0.9F, 0xF0F0EC);
		s.box(0.0F, 0.3F, 9.2F, 0.8F, 0.6F, 1.2F, 0x2A2A2A);
		float flap = Mth.sin(a) * 0.7F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 1.5F, 0.6F, 0.8F);
			s.rotateZ(side * flap);
			s.box(side * 4.0F, 0.0F, 0.0F, 8.0F, 0.4F, 3.6F, 0x6A5A4A);
			s.pop();
		}
	}
}
