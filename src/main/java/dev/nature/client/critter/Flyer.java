package dev.nature.client.critter;

import dev.nature.client.Species;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Steering for things that fly: smooth acceleration towards a point, keeping out of solid blocks. */
public abstract class Flyer extends Critter {
	protected Flyer(ClientLevel level, double x, double y, double z, Species species) {
		super(level, x, y, z, species);
	}

	/** Accelerate towards (tx, ty, tz) at up to speed blocks/tick. Returns the distance left. */
	protected double steerTo(double tx, double ty, double tz, double speed, double accel) {
		double dx = tx - this.x;
		double dy = ty - this.y;
		double dz = tz - this.z;
		double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (d > 1.0E-4) {
			double s = Math.min(speed, d * 0.5 + 0.02);
			this.xd += (dx / d * s - this.xd) * accel;
			this.yd += (dy / d * s - this.yd) * accel;
			this.zd += (dz / d * s - this.zd) * accel;
		}
		return d;
	}

	/** Accelerate in a direction (needn't be normalised). */
	protected void steerDir(double dx, double dy, double dz, double speed, double accel) {
		double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (d < 1.0E-6) {
			return;
		}
		this.xd += (dx / d * speed - this.xd) * accel;
		this.yd += (dy / d * speed - this.yd) * accel;
		this.zd += (dz / d * speed - this.zd) * accel;
	}

	/**
	 * Move by the current velocity. Leaves and plants are flown through (birds burst out of canopies);
	 * solid blocks push the flyer up and back.
	 */
	protected void fly(boolean throughLeaves) {
		if (!this.level.getFluidState(BlockPos.containing(this.x, this.y + 0.1, this.z)).isEmpty()) {
			// Taking off from water (ducks, herons): rise straight out, water doesn't block.
			this.yd = Math.max(this.yd, 0.12);
			BlockPos next = BlockPos.containing(this.x + this.xd, this.y + this.yd + 0.1, this.z + this.zd);
			if (this.level.getBlockState(next).getCollisionShape(this.level, next).isEmpty()) {
				this.moveFree(this.xd, this.yd, this.zd);
			} else {
				this.moveFree(0.0, this.yd, 0.0);
			}
			return;
		}
		double nx = this.x + this.xd;
		double ny = this.y + this.yd;
		double nz = this.z + this.zd;
		if (this.ghostTicks <= 0 && blocks(this.x, this.y + 0.1, this.z, throughLeaves) && this.stateTicks > 2) {
			this.ghostTicks = 15; // inside a block: fly straight out through it
		}
		if (this.ghostTicks > 0) {
			this.ghostTicks--;
			this.yd = Math.max(this.yd, 0.04); // never sink into the ground while passing through
			this.moveFree(this.xd, this.yd, this.zd);
			return;
		}
		if (blocks(nx, ny + 0.1, nz, throughLeaves)) {
			if (++this.blockedTicks > 6) {
				// Kept bumping into the same thing: pass through it rather than get stuck.
				this.blockedTicks = 0;
				this.ghostTicks = 15;
				this.yd = Math.max(this.yd, 0.04);
				this.moveFree(this.xd, this.yd, this.zd);
				return;
			}
			// Try climbing over it, else bounce off.
			if (!blocks(this.x, this.y + 0.6, this.z, throughLeaves)) {
				this.yd = Math.max(this.yd, 0.12);
			}
			this.xd *= -0.3;
			this.zd *= -0.3;
			if (blocks(this.x, this.y + this.yd + 0.1, this.z, throughLeaves)) {
				this.yd = -this.yd * 0.3;
			}
			nx = this.x + this.xd;
			ny = this.y + this.yd;
			nz = this.z + this.zd;
			if (blocks(nx, ny + 0.1, nz, throughLeaves)) {
				return;
			}
		}
		else {
			this.blockedTicks = 0;
		}
		this.moveFree(nx - this.x, ny - this.y, nz - this.z);
	}

	protected boolean blocks(double x, double y, double z, boolean throughLeaves) {
		BlockPos pos = BlockPos.containing(x, y, z);
		BlockState st = this.level.getBlockState(pos);
		if (st.isAir()) {
			return false;
		}
		if (throughLeaves && st.is(BlockTags.LEAVES)) {
			return false;
		}
		if (!st.getFluidState().isEmpty() && st.getCollisionShape(this.level, pos).isEmpty()) {
			return true; // don't fly into water
		}
		return !st.getCollisionShape(this.level, pos).isEmpty();
	}

	/** Face the direction of travel; pitch with the climb. */
	protected void faceVelocity(float turn, float pitchScale) {
		double h = Math.sqrt(this.xd * this.xd + this.zd * this.zd);
		if (h > 0.01) {
			this.turnTowards(this.xd, this.zd, turn);
		}
		float target = (float) Mth.atan2(this.yd, Math.max(0.05, h)) * pitchScale;
		this.pitch += (Math.clamp(target, -0.9F, 0.9F) - this.pitch) * 0.2F;
	}
}
