package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A kingfisher on a branch over the water: it bobs its head, then dives straight in with a little splash
 * and comes back up to its perch with a fish in its beak, which it gulps down.
 */
public class Kingfisher extends Flyer {
	enum State { PERCH, DIVE, UP, AWAY }

	private State state = State.PERCH;
	private final double px;
	private final double py;
	private final double pz;
	private double wx;
	private double wy;
	private double wz;
	private int fish;

	public Kingfisher(ClientLevel level, double x, double y, double z, double waterX, double waterY, double waterZ) {
		super(level, x, y, z, Species.KINGFISHER);
		this.px = x;
		this.py = y;
		this.pz = z;
		this.wx = waterX;
		this.wy = waterY;
		this.wz = waterZ;
		this.yaw = this.oYaw = (float) Mth.atan2(waterX - x, waterZ - z);
		this.setSize(0.25F, 0.25F);
	}

	@Override
	protected void think() {
		if (this.state != State.AWAY && this.isThreatened(7.0F)) {
			this.goAway();
		}
		switch (this.state) {
			case PERCH -> {
				this.xd = this.yd = this.zd = 0.0;
				this.pitch *= 0.7F;
				if (this.fish > 0 && --this.fish == 0) {
					this.anim = 0.0F; // gulped
				}
				if (this.stateTicks > 80 && this.fish == 0 && this.random.nextInt(160) == 0) {
					this.state = State.DIVE;
					this.stateTicks = 0;
					this.wx += rand(-0.8F, 0.8F);
					this.wz += rand(-0.8F, 0.8F);
				}
			}
			case DIVE -> {
				this.anim += 0.8F;
				double d = this.steerTo(this.wx, this.wy - 0.2, this.wz, 0.4, 0.35);
				this.faceVelocity(0.6F, 1.0F);
				this.moveFree(this.xd, this.yd, this.zd);
				if (d < 0.35 || this.y < this.wy || this.stateTicks > 40) {
					for (int i = 0; i < 6; i++) {
						this.level.addParticle(ParticleTypes.SPLASH, this.wx + rand(-0.25F, 0.25F), this.wy + 0.1, this.wz + rand(-0.25F, 0.25F), 0.0, 0.2, 0.0);
					}
					this.state = State.UP;
					this.stateTicks = 0;
					this.fish = this.random.nextInt(3) > 0 ? 70 : 0; // often, not always, it gets one
				}
			}
			case UP -> {
				this.anim += 1.4F;
				double d = this.steerTo(this.px, this.py, this.pz, 0.25, 0.2);
				this.faceVelocity(0.5F, 0.5F);
				this.moveFree(this.xd, this.yd, this.zd);
				if (d < 0.15 || this.stateTicks > 80) {
					this.setPos(this.px, this.py, this.pz);
					this.yaw = (float) Mth.atan2(this.wx - this.px, this.wz - this.pz);
					this.state = State.PERCH;
					this.stateTicks = 0;
				}
			}
			case AWAY -> {
				this.anim += 1.4F;
				this.steerTo(this.wx, this.wy, this.wz, 0.35, 0.15);
				this.faceVelocity(0.5F, 0.5F);
				this.fly(true);
				if (this.stateTicks > 60) {
					this.fadeSpeed = 0.08F;
					this.leave();
				}
			}
		}
	}

	private void goAway() {
		Vec3 a = this.awayFromFear();
		this.state = State.AWAY;
		this.stateTicks = 0;
		this.wx = this.x + a.x * 20;
		this.wy = this.y + 0.5;
		this.wz = this.z + a.z * 20;
	}

	@Override
	protected void onScared(float strength) {
		if (this.state != State.AWAY) {
			this.goAway();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		boolean perched = this.state == State.PERCH;
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		int blue = 0x1A8AC8;
		int orange = 0xE0702A;
		if (perched) {
			s.box(0.5F, 0.5F, 0.2F, 0.35F, 1.0F, 0.35F, 0xD04040);
			s.box(-0.5F, 0.5F, 0.2F, 0.35F, 1.0F, 0.35F, 0xD04040);
		}
		s.push();
		s.translate(0.0F, perched ? 2.4F : 0.4F, 0.0F);
		if (perched) {
			s.rotateX(-0.35F);
		}
		s.box(0.0F, 0.0F, 0.0F, 2.6F, 2.6F, 4.2F, blue);
		s.box(0.0F, -0.4F, 0.9F, 2.7F, 1.8F, 2.4F, orange);
		s.box(0.0F, 1.32F, -0.6F, 0.8F, 0.1F, 3.2F, 0x40D0F0); // bright back stripe
		s.box(0.0F, 0.2F, -2.8F, 1.4F, 0.5F, 1.6F, 0x1A6AA8);
		// Big head, long dagger beak.
		s.push();
		s.translate(0.0F, 1.5F, 2.2F);
		if (perched && this.fish == 0) {
			s.rotateX(Mth.sin(this.age * 0.3F) * 0.08F);
		}
		s.box(0.0F, 0.0F, 0.0F, 2.6F, 2.4F, 2.6F, blue);
		s.box(0.0F, -0.4F, 0.6F, 2.7F, 0.8F, 1.0F, orange);
		s.box(1.0F, -0.6F, 1.0F, 0.7F, 0.6F, 0.6F, 0xF4F0E8);
		s.box(-1.0F, -0.6F, 1.0F, 0.7F, 0.6F, 0.6F, 0xF4F0E8);
		s.cube(1.32F, 0.3F, 0.7F, 0.45F, 0x101010);
		s.cube(-1.32F, 0.3F, 0.7F, 0.45F, 0x101010);
		s.box(0.0F, -0.2F, 2.6F, 0.6F, 0.6F, 2.6F, 0x202020);
		if (this.fish > 0) {
			s.box(0.0F, -0.5F, 3.0F, 2.6F, 0.6F, 0.4F, 0xB8C0C8); // a tiny silver fish crosswise
		}
		s.pop();
		if (!perched) {
			float flap = Mth.sin(a) * 0.9F;
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 1.3F, 0.6F, 0.2F);
				s.rotateZ(side * flap);
				s.box(side * 1.8F, 0.0F, 0.0F, 3.6F, 0.3F, 2.4F, 0x1A6AA8);
				s.pop();
			}
		} else {
			s.box(1.35F, 0.3F, -0.4F, 0.3F, 1.8F, 3.6F, 0x1A6AA8);
			s.box(-1.35F, 0.3F, -0.4F, 0.3F, 1.8F, 3.6F, 0x1A6AA8);
		}
		s.pop();
	}
}
