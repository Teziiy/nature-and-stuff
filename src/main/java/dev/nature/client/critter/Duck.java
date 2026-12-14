package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A mallard on a river or pond: drakes, hens and ducklings that follow their mother in a line. They
 * dabble (tip up, tail in the air), paddle away from you and, if you rush at them, take off.
 */
public class Duck extends Flyer {
	public enum Kind { DRAKE, HEN, DUCKLING }

	public final Kind kind;
	private Duck mother;
	private int followIndex;
	/** Ducklings following this hen: a mother with a brood never flies off and leaves them. */
	private int brood;
	private boolean flying;
	private boolean paddling;
	private int dabble;
	private double homeX;
	private double homeZ;
	private double wx;
	private double wz;
	/** Riding on mum's back (a duckling). */
	private boolean riding;
	/** Bread or seed on the water or bank it's paddling over to. */
	private double foodX;
	private double foodZ;
	private int foodTicks;

	public Duck(ClientLevel level, double x, double y, double z, Kind kind) {
		super(level, x, y, z, Species.DUCK);
		this.kind = kind;
		this.homeX = this.wx = x;
		this.homeZ = this.wz = z;
		this.setSize(0.3F, 0.2F);
	}

	public void follow(Duck mother, int index) {
		this.mother = mother;
		this.followIndex = index;
		mother.brood++;
		this.homeX = mother.homeX;
		this.homeZ = mother.homeZ;
		this.riding = index < 2 && dev.nature.client.NatureConfig.ducklingRides && this.random.nextInt(4) == 0;
	}

	/** Ride on mum's back. Used by the gallery capture. */
	public Duck riding() {
		this.riding = true;
		return this;
	}

	/** Someone's thrown bread or seed: paddle over and dabble at it for a while. */
	public void feed(double x, double z) {
		this.foodX = x;
		this.foodZ = z;
		this.foodTicks = 20 * 30;
	}

	private boolean hasMother() {
		return this.mother != null && this.mother.isAlive() && !this.mother.flying && !this.mother.leaving;
	}

	/** Whole family leaves together: when mum goes, the ducklings go too. */
	@Override
	public void leave() {
		super.leave();
		if (this.brood > 0) {
			for (Critter c : dev.nature.client.Critters.of(Species.DUCK)) {
				if (c instanceof Duck d && d.mother == this && !d.leaving) {
					d.leave();
				}
			}
		}
	}

	@Override
	protected void think() {
		if (this.flying) {
			this.anim += 1.2F;
			Vec3 away = this.awayFromFear();
			this.steerDir(away.x, this.stateTicks < 30 ? 0.35 : 0.12, away.z, 0.3, 0.12);
			this.faceVelocity(0.2F, 0.5F);
			this.fly(false);
			if (this.stateTicks > 80) {
				this.fadeSpeed = 0.05F;
				this.leave();
			}
			return;
		}
		double surface = this.waterSurface(this.x, this.y + 0.2, this.z);
		if (Double.isNaN(surface)) {
			this.leave(); // water gone
			return;
		}
		this.pitch *= 0.8F;
		boolean family = this.kind == Kind.DUCKLING && this.hasMother();
		if (this.riding && family && this.mother.dabble <= 0) {
			// Tucked up on mum's back, going wherever she goes.
			this.xd = this.zd = 0.0;
			this.yaw = this.mother.yaw;
			double up = 2.5 / 16.0 * dev.nature.client.NatureConfig.size;
			this.setPos(this.mother.x - Mth.sin(this.mother.yaw) * (0.04 + this.followIndex * 0.12), this.mother.y + up, this.mother.z - Mth.cos(this.mother.yaw) * (0.04 + this.followIndex * 0.12));
			if (this.random.nextInt(1500) == 0) {
				this.riding = false; // slides off for a paddle
			}
			return;
		}
		this.riding = false;
		if (this.foodTicks > 0) {
			this.foodTicks--;
		}
		boolean scared = !family && this.isThreatened(this.foodTicks > 0 ? 2.2F : this.kind == Kind.DUCKLING ? 5.0F : 6.0F);
		double speed = 0.03;
		if (family) {
			// Line up behind mum, wherever she goes; hurry to catch up if she's paddling off.
			double back = 0.45 * (this.followIndex + 1);
			this.wx = this.mother.x - Mth.sin(this.mother.yaw) * back;
			this.wz = this.mother.z - Mth.cos(this.mother.yaw) * back;
			double gap = Math.sqrt((this.wx - this.x) * (this.wx - this.x) + (this.wz - this.z) * (this.wz - this.z));
			speed = Math.max(0.05, Math.min(0.14, this.mother.speedNow() + gap * 0.06));
			this.paddling = this.mother.paddling;
			this.dabble = 0;
		} else if (scared) {
			if (this.kind != Kind.DUCKLING && this.brood == 0 && this.isThreatened(2.6F)) {
				this.takeOff();
				return;
			}
			Vec3 away = this.awayFromFear();
			this.wx = this.x + away.x * 4;
			this.wz = this.z + away.z * 4;
			this.paddling = true;
			this.dabble = 0;
			// A mother leads her brood away at a pace they can keep up with.
			speed = this.brood > 0 ? 0.065 : 0.09;
		} else if (this.foodTicks > 0) {
			// Bustle over to the bread and dabble at it.
			double fx = this.foodX - this.x;
			double fz = this.foodZ - this.z;
			this.paddling = true;
			if (fx * fx + fz * fz > 0.6 * 0.6) {
				this.wx = this.foodX + rand(-0.3F, 0.3F);
				this.wz = this.foodZ + rand(-0.3F, 0.3F);
				speed = this.brood > 0 ? 0.04 : 0.06;
				this.dabble = 0;
			} else {
				speed = 0.0;
				if (this.dabble <= 0 && this.random.nextInt(30) == 0) {
					this.dabble = 15;
				} else if (this.dabble > 0) {
					this.dabble--;
				}
			}
		} else {
			this.paddling = false;
			if (this.random.nextInt(80) == 0) {
				this.wx = this.homeX + rand(-4, 4);
				this.wz = this.homeZ + rand(-4, 4);
			}
			if (this.dabble > 0) {
				this.dabble--;
				speed = 0.0;
			} else if (this.kind != Kind.DUCKLING && this.random.nextInt(300) == 0) {
				this.dabble = 40 + this.random.nextInt(40);
			}
		}
		double dx = this.wx - this.x;
		double dz = this.wz - this.z;
		double d = Math.sqrt(dx * dx + dz * dz);
		if (this.brood > 0 && this.dabble <= 0 && !scared && this.foodTicks <= 0) {
			speed = Math.min(speed, 0.025); // mum dawdles so the little ones keep up
		}
		if (d > 0.1 && speed > 0) {
			float steer = family ? 0.3F : 0.15F;
			this.xd += (dx / d * speed - this.xd) * steer;
			this.zd += (dz / d * speed - this.zd) * steer;
			this.turnTowards(dx, dz, 0.15F);
		} else {
			this.xd *= 0.8;
			this.zd *= 0.8;
		}
		double nx = this.x + this.xd;
		double nz = this.z + this.zd;
		double ns = this.waterSurface(nx, this.y + 0.2, nz);
		if (Double.isNaN(ns) || Math.abs(ns - surface) > 0.3 || !this.isOpen(nx, surface + 0.25, nz)) {
			// Bank ahead: turn round (ducklings just wait for mum to come round).
			if (family) {
				this.xd *= 0.3;
				this.zd *= 0.3;
			} else {
				this.xd = -this.xd;
				this.zd = -this.zd;
				this.wx = this.homeX;
				this.wz = this.homeZ;
			}
			nx = this.x;
			nz = this.z;
		}
		this.setPos(nx, surface - (this.kind == Kind.DUCKLING ? 0.035 : 0.06) + Mth.sin(this.age * 0.12F) * 0.01, nz);
		this.anim += (float) Math.sqrt(this.xd * this.xd + this.zd * this.zd) * 8.0F;
	}

	private double speedNow() {
		return Math.sqrt(this.xd * this.xd + this.zd * this.zd);
	}

	private void takeOff() {
		this.flying = true;
		this.stateTicks = 0;
		this.yd = 0.25;
		this.dabble = 0;
		for (int i = 0; i < 8; i++) {
			this.level.addParticle(ParticleTypes.SPLASH, this.x + rand(-0.3F, 0.3F), this.y + 0.1, this.z + rand(-0.3F, 0.3F), 0.0, 0.15, 0.0);
		}
	}

	@Override
	protected void onScared(float strength) {
		if (this.kind == Kind.DUCKLING && this.hasMother()) {
			return; // stays with mum; she does the fleeing
		}
		if (strength > 0.9F && this.kind != Kind.DUCKLING && this.brood == 0) {
			this.takeOff();
		} else {
			Vec3 away = this.awayFromFear();
			this.wx = this.x + away.x * 5;
			this.wz = this.z + away.z * 5;
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float k = this.kind == Kind.DUCKLING ? 0.62F : 1.0F;
		int body = switch (this.kind) {
			case DRAKE -> 0xB8B4AC;
			case HEN -> 0x8A6A48;
			case DUCKLING -> 0xC8A848;
		};
		int breast = this.kind == Kind.DRAKE ? 0x7A4A30 : body;
		int head = switch (this.kind) {
			case DRAKE -> 0x2A6A3A;
			case HEN -> 0x7A5A3A;
			case DUCKLING -> 0xD8C050;
		};
		int beak = this.kind == Kind.DRAKE ? 0xE0C040 : 0xD08A30;
		boolean tipped = this.dabble > 0 && !this.flying;
		s.push();
		if (tipped) {
			s.translate(0.0F, 1.0F * k, 0.0F);
			s.rotateX(1.9F); // head down, tail up
		}
		s.box(0.0F, 1.4F * k, 0.0F, 3.8F * k, 2.8F * k, 6.0F * k, body);
		s.box(0.0F, 1.2F * k, 2.0F * k, 3.9F * k, 2.4F * k, 2.0F * k, breast);
		s.box(0.0F, 2.6F * k, -3.4F * k, 2.0F * k, 0.8F * k, 1.4F * k, this.kind == Kind.DRAKE ? 0x2A2A2A : body);
		s.box(1.95F * k, 1.8F * k, -0.4F * k, 0.3F * k, 1.6F * k, 4.0F * k, this.kind == Kind.DRAKE ? 0x8A8A88 : dark(body, 0.85F));
		s.box(-1.95F * k, 1.8F * k, -0.4F * k, 0.3F * k, 1.6F * k, 4.0F * k, this.kind == Kind.DRAKE ? 0x8A8A88 : dark(body, 0.85F));
		if (this.kind != Kind.DUCKLING) {
			s.box(1.97F * k, 1.6F * k, -1.0F * k, 0.3F * k, 0.6F * k, 1.4F * k, 0x3A5AC8); // blue speculum
			s.box(-1.97F * k, 1.6F * k, -1.0F * k, 0.3F * k, 0.6F * k, 1.4F * k, 0x3A5AC8);
		}
		// Neck and head.
		s.box(0.0F, 3.2F * k, 2.4F * k, 1.4F * k, 2.0F * k, 1.4F * k, head);
		if (this.kind == Kind.DRAKE) {
			s.box(0.0F, 2.6F * k, 2.4F * k, 1.5F * k, 0.35F * k, 1.5F * k, 0xF0F0F0); // white ring
		}
		s.box(0.0F, 4.6F * k, 2.9F * k, 2.2F * k, 2.2F * k, 2.6F * k, head);
		s.box(0.0F, 4.1F * k, 4.8F * k, 1.4F * k, 0.6F * k, 1.6F * k, beak);
		s.cube(1.12F * k, 5.0F * k, 3.4F * k, 0.4F * k, 0x0A0A0A);
		s.cube(-1.12F * k, 5.0F * k, 3.4F * k, 0.4F * k, 0x0A0A0A);
		if (this.flying) {
			float flap = Mth.sin(Mth.lerp(pt, this.oAnim, this.anim)) * 0.9F;
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 1.8F, 2.2F, 0.4F);
				s.rotateZ(side * flap);
				s.rotateX(Mth.HALF_PI);
				s.plate(side * 4.5F, 0.0F, 9.0F, Sprites.get("bird_wing"), Shape.opaque(dark(body, 0.9F)), side < 0, true);
				s.pop();
			}
		}
		s.pop();
		// Paddling legs show when tipped up.
		if (tipped) {
			float p = Mth.sin(this.age * 0.6F) * 0.5F;
			s.box(0.8F * k, 5.0F * k, -3.0F + p, 0.5F * k, 0.5F * k, 1.0F * k, 0xE08A30);
			s.box(-0.8F * k, 5.0F * k, -3.0F - p, 0.5F * k, 0.5F * k, 1.0F * k, 0xE08A30);
		}
	}
}
