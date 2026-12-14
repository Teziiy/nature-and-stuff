package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A shore crab: waves its claws at you, then scuttles sideways for the water and disappears into it. */
public class Crab extends Walker {
	private boolean fleeing;
	private double goalX;
	private double goalZ;
	private int wave;

	public Crab(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.CRAB);
		this.setSize(0.25F, 0.12F);
		this.stepHeight = 0.6;
	}

	public Crab fleeFrom(double fx, double fz) {
		this.fearX = fx;
		this.fearZ = fz;
		this.startFlee();
		return this;
	}

	private void startFlee() {
		this.fleeing = true;
		this.stateTicks = 0;
		// Find water, else just away from the fright.
		BlockPos base = BlockPos.containing(this.x, this.y, this.z);
		double best = Double.MAX_VALUE;
		Vec3 away = this.awayFromFear();
		this.goalX = this.x + away.x * 8;
		this.goalZ = this.z + away.z * 8;
		for (int i = 0; i < 30; i++) {
			BlockPos p = base.offset(this.random.nextInt(17) - 8, -1 - this.random.nextInt(2), this.random.nextInt(17) - 8);
			if (this.isWater(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)) {
				double d = p.distToCenterSqr(this.x, this.y, this.z) - p.distToCenterSqr(this.fearX, this.y, this.fearZ) * 0.5;
				if (d < best) {
					best = d;
					this.goalX = p.getX() + 0.5;
					this.goalZ = p.getZ() + 0.5;
				}
			}
		}
	}

	@Override
	protected void think() {
		this.physics();
		if (this.isWater(this.x, this.y + 0.1, this.z)) {
			this.fadeSpeed = 0.1F;
			this.leave();
			return;
		}
		if (this.fleeing) {
			this.anim += 1.3F;
			double dx = this.goalX - this.x;
			double dz = this.goalZ - this.z;
			double len = Math.sqrt(dx * dx + dz * dz);
			// Body turned side-on to the direction it runs.
			this.turnTowards(dz, -dx, 0.3F);
			if (len > 0.1 && this.grounded) {
				this.xd = dx / len * 0.13;
				this.zd = dz / len * 0.13;
			}
			if (this.stateTicks > 120 || len < 0.3) {
				this.fadeSpeed = 0.06F;
				this.leave();
			}
			return;
		}
		if (this.wave > 0) {
			this.wave--;
		} else if (this.random.nextInt(80) == 0) {
			this.wave = 20;
		}
		if (this.isThreatened(4.0F)) {
			this.startFlee();
		} else if (this.random.nextInt(50) == 0) {
			this.yaw += rand(-0.6F, 0.6F);
			double side = this.random.nextBoolean() ? 1 : -1;
			this.xd = Mth.cos(this.yaw) * 0.06 * side;
			this.zd = -Mth.sin(this.yaw) * 0.06 * side;
		}
	}

	@Override
	protected void onScared(float strength) {
		if (!this.fleeing) {
			this.startFlee();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int shell = 0xC8502A;
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		s.box(0.0F, 1.0F, 0.0F, 4.0F, 1.4F, 2.8F, shell);
		s.box(0.0F, 1.8F, 0.0F, 3.2F, 0.4F, 2.2F, dark(shell, 1.1F));
		s.box(0.8F, 2.1F, 1.3F, 0.3F, 0.9F, 0.3F, shell);
		s.box(-0.8F, 2.1F, 1.3F, 0.3F, 0.9F, 0.3F, shell);
		s.cube(0.8F, 2.6F, 1.3F, 0.5F, 0x101010);
		s.cube(-0.8F, 2.6F, 1.3F, 0.5F, 0x101010);
		float wave = this.wave > 0 ? Mth.sin(this.wave * 0.6F) * 0.6F : 0.0F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 1.6F, 1.2F, 1.6F);
			s.rotateX(-0.3F - (side > 0 ? wave : -wave * 0.5F));
			s.box(0.0F, 0.0F, 0.6F, 0.6F, 0.6F, 1.4F, shell);
			s.box(0.0F, 0.2F, 1.6F, 1.2F, 1.0F, 1.1F, dark(shell, 1.15F));
			s.pop();
			for (int leg = 0; leg < 3; leg++) {
				float lift = Math.max(0.0F, Mth.sin(a + leg * 2.0F + (side > 0 ? 1.0F : 0.0F))) * 0.4F;
				s.box(side * 2.4F, 0.4F + lift, 0.7F - leg * 0.8F, 1.4F, 0.3F, 0.3F, dark(shell, 0.85F));
			}
		}
	}
}
