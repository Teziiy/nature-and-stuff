package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A white snow hare: sits and nibbles, hops about, and bolts in long bounds when you get close. */
public class Hare extends Walker {
	private boolean bolting;
	private int sitUp;

	public Hare(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.HARE);
		this.setSize(0.35F, 0.35F);
	}

	@Override
	protected void think() {
		this.physics();
		if (!this.grounded) {
			this.anim += 0.5F;
		}
		if (this.bolting) {
			if (this.grounded) {
				Vec3 away = this.awayFromFear();
				this.turnTowards(away.x, away.z, 0.5F);
				this.hop(0.38, 0.32);
			}
			if (this.stateTicks > 70) {
				this.fadeSpeed = 0.06F;
				this.leave();
			}
			return;
		}
		if (this.isThreatened(7.0F)) {
			this.bolting = true;
			this.stateTicks = 0;
			return;
		}
		if (this.sitUp > 0) {
			this.sitUp--;
		} else if (this.random.nextInt(120) == 0) {
			this.sitUp = 30 + this.random.nextInt(40); // ears up, looking around
		}
		if (this.sitUp == 0 && this.random.nextInt(60) == 0) {
			this.yaw += rand(-1.2F, 1.2F);
			if (!this.dangerAhead(0.8)) {
				this.hop(0.16, 0.24);
			}
		}
	}

	@Override
	protected void onScared(float strength) {
		this.bolting = true;
		this.stateTicks = 0;
	}

	@Override
	protected void render(Shape s, float pt) {
		int fur = 0xF2F2F0;
		boolean air = !this.grounded;
		s.push();
		s.translate(0.0F, 2.0F, 0.0F);
		s.rotateX(this.sitUp > 0 ? -0.6F : air ? 0.15F : 0.0F);
		s.box(0.0F, 0.0F, 0.0F, 3.2F, 3.0F, 4.6F, fur);
		s.push();
		s.translate(0.0F, 1.6F, 2.4F);
		if (this.sitUp > 0) {
			s.rotateX(0.6F);
		}
		s.box(0.0F, 0.2F, 0.4F, 2.6F, 2.4F, 2.6F, fur);
		s.cube(0.0F, -0.1F, 1.8F, 0.6F, 0xD8A0A0);
		s.cube(1.3F, 0.6F, 1.0F, 0.55F, 0x181818);
		s.cube(-1.3F, 0.6F, 1.0F, 0.55F, 0x181818);
		// Long ears, black tips.
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.7F, 1.4F, -0.2F);
			s.rotateX(this.sitUp > 0 ? 0.1F : -0.5F);
			s.box(0.0F, 1.5F, 0.0F, 0.8F, 3.0F, 0.5F, fur);
			s.box(0.0F, 3.2F, 0.0F, 0.85F, 0.6F, 0.55F, 0x2A2A2A);
			s.pop();
		}
		s.pop();
		s.cube(0.0F, 0.6F, -2.6F, 1.3F, 0xFFFFFF);
		float kick = air ? 0.9F : 0.0F;
		s.box(1.0F, -1.6F, 1.6F + kick * 0.5F, 0.8F, 1.4F, 0.8F, fur);
		s.box(-1.0F, -1.6F, 1.6F + kick * 0.5F, 0.8F, 1.4F, 0.8F, fur);
		s.box(1.2F, -1.6F, -1.4F - kick, 1.0F, 1.2F, 2.4F, fur);
		s.box(-1.2F, -1.6F, -1.4F - kick, 1.0F, 1.2F, 2.4F, fur);
		s.pop();
	}
}
