package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A fox hunting at dusk and dawn: it creeps up on a mouse low to the ground, freezes, then leaps high
 * and pounces. Sometimes it trots off with its catch; more often the mouse gets away. It is very shy and
 * slips off if it notices you. White foxes in the snow.
 */
public class Fox extends Walker {
	enum State { TROT, STALK, POUNCE, CARRY, FLEE }

	private final boolean arctic;
	private State state = State.TROT;
	private Mouse prey;
	private int freeze;
	private float crouch;
	private float oCrouch;

	public Fox(ClientLevel level, double x, double y, double z, boolean arctic) {
		super(level, x, y, z, Species.FOX);
		this.arctic = arctic;
		this.setSize(0.4F, 0.45F);
		this.stepHeight = 1.1;
	}

	/** Go after this mouse. */
	public Fox hunting(Mouse mouse) {
		this.prey = mouse;
		this.state = State.STALK;
		return this;
	}

	@Override
	protected void think() {
		this.oCrouch = this.crouch;
		boolean blocked = this.physics();
		if (this.state != State.FLEE && this.state != State.POUNCE && this.isThreatened(9.0F)) {
			this.state = State.FLEE;
			this.stateTicks = 0;
			Vec3 away = this.awayFromFear();
			this.yaw = (float) Mth.atan2(away.x, away.z);
		}
		switch (this.state) {
			case TROT -> {
				this.crouch *= 0.8F;
				this.anim += 0.5F;
				if (this.random.nextInt(30) == 0) {
					this.yaw += rand(-0.6F, 0.6F);
				}
				if (blocked || this.dangerAhead(0.7)) {
					this.yaw += Mth.HALF_PI;
				}
				this.run(0.06);
				if (this.stateTicks > 400) {
					this.fadeSpeed = 0.04F;
					this.leave();
				}
			}
			case STALK -> {
				if (this.prey == null || !this.prey.isAlive()) {
					this.state = State.TROT;
					return;
				}
				this.crouch = Math.min(1.0F, this.crouch + 0.1F);
				double dx = this.prey.x() - this.x;
				double dz = this.prey.z() - this.z;
				double d = Math.sqrt(dx * dx + dz * dz);
				this.turnTowards(dx, dz, 0.3F);
				if (this.freeze > 0) {
					this.freeze--; // stock-still, ears pricked
				} else if (d > 2.6) {
					this.anim += 0.25F;
					this.run(0.025);
					if (this.random.nextInt(50) == 0) {
						this.freeze = 15 + this.random.nextInt(25);
					}
				} else {
					// Leap: up high and down onto it.
					this.state = State.POUNCE;
					this.stateTicks = 0;
					this.xd = dx / d * 0.16;
					this.zd = dz / d * 0.16;
					this.yd = 0.42;
					this.grounded = false;
				}
				if (this.stateTicks > 600) {
					this.state = State.TROT;
				}
			}
			case POUNCE -> {
				this.crouch *= 0.6F;
				this.pitch = (float) Math.clamp(-this.yd * 2.5, -1.2, 1.2);
				if (this.grounded && this.stateTicks > 3) {
					this.pitch = 0.0F;
					boolean caught = this.prey != null && this.prey.isAlive() && this.random.nextInt(5) < 2;
					if (caught) {
						this.prey.remove();
						this.state = State.CARRY;
					} else {
						if (this.prey != null && this.prey.isAlive()) {
							this.prey.scare(this.x, this.y, this.z, 1.0F); // it bolts
						}
						this.state = State.TROT;
					}
					this.prey = null;
					this.stateTicks = 0;
				}
			}
			case CARRY -> {
				this.crouch *= 0.8F;
				this.anim += 0.5F;
				if (blocked || this.dangerAhead(0.7)) {
					this.yaw += Mth.HALF_PI;
				}
				this.run(0.07);
				if (this.stateTicks > 120) {
					this.fadeSpeed = 0.04F;
					this.leave();
				}
			}
			case FLEE -> {
				this.crouch *= 0.6F;
				this.anim += 0.9F;
				if (blocked) {
					this.yaw += rand(-1.5F, 1.5F);
				}
				if (this.grounded) {
					this.hop(0.26, 0.18);
				}
				if (this.stateTicks > 60) {
					this.fadeSpeed = 0.08F;
					this.leave();
				}
			}
		}
	}

	@Override
	protected void onScared(float strength) {
		if (this.state != State.FLEE) {
			this.state = State.FLEE;
			this.stateTicks = 0;
			Vec3 away = this.awayFromFear();
			this.yaw = (float) Mth.atan2(away.x, away.z);
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int fur = this.arctic ? 0xEEEEEA : 0xC8622A;
		int pale = this.arctic ? 0xFAFAF8 : 0xF0E6D8;
		int dark = this.arctic ? 0xB8B8B4 : 0x2A201C;
		float c = Mth.lerp(pt, this.oCrouch, this.crouch);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float low = c * 1.6F;
		float leg = Mth.sin(a) * 0.6F;
		// Legs (dark "socks").
		s.box(1.0F, 1.4F - low * 0.5F, 2.4F + leg, 0.9F, 2.8F - low, 0.9F, dark);
		s.box(-1.0F, 1.4F - low * 0.5F, 2.4F - leg, 0.9F, 2.8F - low, 0.9F, dark);
		s.box(1.0F, 1.4F - low * 0.5F, -2.4F - leg, 0.9F, 2.8F - low, 0.9F, dark);
		s.box(-1.0F, 1.4F - low * 0.5F, -2.4F + leg, 0.9F, 2.8F - low, 0.9F, dark);
		s.push();
		s.translate(0.0F, 4.0F - low, 0.0F);
		s.box(0.0F, 0.0F, 0.0F, 3.4F, 3.0F, 7.0F, fur);
		s.box(0.0F, -0.8F, 2.4F, 2.6F, 1.6F, 2.4F, pale);
		// Head with big pointed ears and a narrow snout.
		s.push();
		s.translate(0.0F, 1.4F + c * 0.4F, 4.0F);
		s.box(0.0F, 0.0F, 0.0F, 3.0F, 2.6F, 2.6F, fur);
		s.box(0.0F, -0.6F, 2.0F, 1.4F, 1.1F, 1.8F, pale);
		s.cube(0.0F, -0.4F, 2.95F, 0.6F, 0x141010);
		s.cube(0.9F, 0.5F, 1.3F, 0.45F, 0x141010);
		s.cube(-0.9F, 0.5F, 1.3F, 0.45F, 0x141010);
		s.box(1.0F, 1.9F, -0.2F, 1.0F, 1.4F, 0.4F, fur);
		s.box(-1.0F, 1.9F, -0.2F, 1.0F, 1.4F, 0.4F, fur);
		s.box(1.0F, 2.5F, -0.2F, 0.5F, 0.4F, 0.45F, dark);
		s.box(-1.0F, 2.5F, -0.2F, 0.5F, 0.4F, 0.45F, dark);
		if (this.state == State.CARRY) {
			s.box(0.0F, -1.2F, 2.6F, 2.4F, 0.9F, 0.9F, 0x8A7060); // the mouse, crosswise in its jaws
		}
		s.pop();
		// Big bushy tail with a white tip.
		s.push();
		s.translate(0.0F, 0.2F, -3.4F);
		s.rotateX(0.5F - c * 0.3F + Mth.sin(a * 0.5F) * 0.08F);
		s.box(0.0F, 0.0F, -2.2F, 2.4F, 2.4F, 4.4F, fur);
		s.box(0.0F, 0.0F, -4.9F, 2.0F, 2.0F, 1.4F, pale);
		s.pop();
		s.pop();
	}
}
