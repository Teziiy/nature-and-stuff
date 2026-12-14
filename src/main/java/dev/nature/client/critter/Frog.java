package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;

/** A little pond frog on a lily pad or the bank. Throat puffing; leaps into the water when you come near. */
public class Frog extends Walker {
	private boolean leaping;
	private int throat;

	public Frog(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.FROG);
		this.setSize(0.2F, 0.15F);
		this.stepHeight = 0.0;
	}

	@Override
	protected void think() {
		this.throat++;
		if (this.isWater(this.x, this.y + 0.05, this.z) && !this.grounded) {
			// Plop.
			for (int i = 0; i < 6; i++) {
				this.level.addParticle(ParticleTypes.SPLASH, this.x + rand(-0.2F, 0.2F), this.y + 0.1, this.z + rand(-0.2F, 0.2F), 0.0, 0.1, 0.0);
			}
			this.remove();
			return;
		}
		boolean wasGrounded = this.grounded;
		this.physics();
		if (this.leaping && wasGrounded && this.grounded && this.stateTicks > 3) {
			this.leap(); // keep hopping until it reaches water
		}
		if (this.leaping && this.stateTicks > 80) {
			this.leave();
		}
		if (!this.leaping && this.isThreatened(3.5F)) {
			this.leap();
		}
	}

	private void leap() {
		this.leaping = true;
		this.stateTicks = 0;
		// Towards the nearest water.
		BlockPos base = BlockPos.containing(this.x, this.y, this.z);
		double best = Double.MAX_VALUE;
		double tx = this.x - this.fearX;
		double tz = this.z - this.fearZ;
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				for (int dy = -1; dy <= 0; dy++) {
					BlockPos p = base.offset(dx, dy, dz);
					if ((dx != 0 || dz != 0) && this.isWater(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5) && this.level.getBlockState(p.above()).isAir()) {
						double d = dx * dx + dz * dz;
						if (d < best) {
							best = d;
							tx = dx;
							tz = dz;
						}
					}
				}
			}
		}
		this.yaw = (float) Mth.atan2(tx, tz);
		this.grounded = true;
		this.hop(0.16 + Math.min(0.1, Math.sqrt(best) * 0.03), 0.34);
	}

	@Override
	protected void onScared(float strength) {
		if (!this.leaping) {
			this.leap();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int skin = 0x5A9A3A;
		boolean air = !this.grounded;
		s.push();
		s.rotateX(air ? 0.3F : -0.2F);
		s.box(0.0F, 1.0F, 0.0F, 2.6F, 1.6F, 3.0F, skin);
		s.box(0.0F, 0.6F, 0.4F, 2.2F, 0.8F, 2.4F, 0xD8D8A0);
		s.cube(0.8F, 2.0F, 1.0F, 0.9F, skin);
		s.cube(-0.8F, 2.0F, 1.0F, 0.9F, skin);
		s.cube(0.8F, 2.2F, 1.3F, 0.5F, 0x101010);
		s.cube(-0.8F, 2.2F, 1.3F, 0.5F, 0x101010);
		float puff = Math.max(0.0F, Mth.sin(this.throat * 0.25F)) * 0.6F;
		if (!air) {
			s.box(0.0F, 0.55F, 1.6F, 1.2F + puff, 0.7F + puff, 0.6F + puff * 0.5F, 0xE8E0B0);
		}
		float stretch = air ? 2.0F : 0.0F;
		s.box(1.4F, 0.4F, -1.0F - stretch, 1.0F, 0.7F, 2.0F + stretch, dark(skin, 0.85F));
		s.box(-1.4F, 0.4F, -1.0F - stretch, 1.0F, 0.7F, 2.0F + stretch, dark(skin, 0.85F));
		s.box(1.0F, 0.3F, 1.4F, 0.6F, 0.6F, 0.6F, dark(skin, 0.85F));
		s.box(-1.0F, 0.3F, 1.4F, 0.6F, 0.6F, 0.6F, dark(skin, 0.85F));
		s.pop();
	}
}
