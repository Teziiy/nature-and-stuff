package dev.nature.client.critter;

import dev.nature.client.Species;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** Things that run and hop on the ground: gravity, stepping up blocks, simple dashes and hops. */
public abstract class Walker extends Critter {
	protected double stepHeight = 0.6;

	protected Walker(ClientLevel level, double x, double y, double z, Species species) {
		super(level, x, y, z, species);
	}

	/** Gravity, ground friction and collision. Returns true if it bumped into something sideways. */
	protected boolean physics() {
		this.yd = Math.max(-0.7, this.yd - 0.06);
		boolean blocked = this.moveSolid(this.xd, this.yd, this.zd, this.stepHeight);
		if (this.grounded) {
			this.xd *= 0.6;
			this.zd *= 0.6;
		} else {
			this.xd *= 0.96;
			this.zd *= 0.96;
		}
		return blocked;
	}

	/** Run forward along the yaw at speed (blocks/tick) while on the ground. */
	protected void run(double speed) {
		if (this.grounded) {
			this.xd = Mth.sin(this.yaw) * speed;
			this.zd = Mth.cos(this.yaw) * speed;
		}
	}

	/** A hop forward. */
	protected void hop(double forward, double up) {
		if (this.grounded) {
			this.xd = Mth.sin(this.yaw) * forward;
			this.zd = Mth.cos(this.yaw) * forward;
			this.yd = up;
			this.grounded = false;
		}
	}

	/** Would walking forward a little drop it into water or off a big ledge? */
	protected boolean dangerAhead(double dist) {
		double fx = this.x + Mth.sin(this.yaw) * dist;
		double fz = this.z + Mth.cos(this.yaw) * dist;
		if (this.isWater(fx, this.y - 0.5, fz) || this.isWater(fx, this.y + 0.1, fz)) {
			return true;
		}
		for (int i = 0; i < 4; i++) {
			if (this.isSolid(fx, this.y - 0.5 - i, fz)) {
				return false;
			}
		}
		return true;
	}

	protected double horizontalSpeed() {
		return Math.sqrt(this.xd * this.xd + this.zd * this.zd);
	}
}
