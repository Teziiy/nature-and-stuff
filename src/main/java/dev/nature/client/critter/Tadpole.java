package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** A tadpole wriggling about in the shallows near the bottom; darts off when your shadow falls on it. */
public class Tadpole extends Critter {
	private int dart;

	public Tadpole(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.TADPOLE);
		this.setSize(0.1F, 0.05F);
	}

	@Override
	protected void think() {
		if (!this.isWater(this.x, this.y, this.z)) {
			this.fadeSpeed = 0.1F;
			this.leave();
			return;
		}
		if (this.isThreatened(2.5F) && this.dart <= 0) {
			this.dart = 12;
			this.yaw = (float) Mth.atan2(this.awayFromFear().x, this.awayFromFear().z) + rand(-0.5F, 0.5F);
		}
		double speed;
		if (this.dart > 0) {
			this.dart--;
			speed = 0.09;
			this.anim += 1.6F;
		} else {
			if (this.random.nextInt(12) == 0) {
				this.yaw += rand(-0.9F, 0.9F);
			}
			boolean pause = (this.age / 30) % 3 == 0;
			speed = pause ? 0.0 : 0.018;
			this.anim += pause ? 0.15F : 0.8F;
		}
		double nx = this.x + Mth.sin(this.yaw) * speed;
		double nz = this.z + Mth.cos(this.yaw) * speed;
		double ny = this.y + (this.random.nextFloat() - 0.5F) * 0.01;
		if (this.isWater(nx, ny, nz) && !this.isSolid(nx, ny, nz)) {
			// Keep near the bottom.
			if (!this.isSolid(nx, ny - 0.5, nz)) {
				ny -= 0.01;
			}
			this.setPos(nx, ny, nz);
		} else {
			this.yaw += Mth.PI * 0.8F;
		}
	}

	@Override
	protected void onScared(float strength) {
		this.dart = 12;
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		int c = 0x2A2622;
		s.box(0.0F, 0.4F, 0.4F, 1.0F, 0.8F, 1.2F, c);
		s.cube(0.42F, 0.6F, 0.8F, 0.2F, 0x8A8060);
		s.cube(-0.42F, 0.6F, 0.8F, 0.2F, 0x8A8060);
		s.push();
		s.translate(0.0F, 0.4F, -0.2F);
		s.rotateY(Mth.sin(a) * 0.5F);
		s.box(0.0F, 0.0F, -0.5F, 0.35F, 0.5F, 1.0F, c);
		s.translate(0.0F, 0.0F, -1.0F);
		s.rotateY(Mth.sin(a - 1.2F) * 0.7F);
		s.box(0.0F, 0.0F, -0.5F, 0.15F, 0.45F, 1.0F, 0x4A4438);
		s.pop();
	}
}
