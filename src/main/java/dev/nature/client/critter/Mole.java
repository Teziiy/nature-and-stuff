package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A mole: pushes up out of the ground in a spray of soil, sniffs about blinking at the daylight,
 * and dives back down, quicker if you come near.
 */
public class Mole extends Critter {
	private float rise;
	private float oRise;
	private final int lookTicks;
	private boolean diving;
	private float sniff;
	private float oSniff;

	public Mole(ClientLevel level, double x, double y, double z, double fx, double fz) {
		super(level, x, y, z, Species.MOLE);
		this.lookTicks = 50 + this.random.nextInt(70);
		this.fadeSpeed = 0.5F;
		// Face away-ish from the digger, curious glance back.
		this.yaw = (float) Mth.atan2(x - fx, z - fz) + Mth.PI + rand(-0.8F, 0.8F);
		this.dirt(8);
	}

	private void dirt(int count) {
		BlockPos below = BlockPos.containing(this.x, this.y - 0.5, this.z);
		BlockState st = this.level.getBlockState(below);
		if (st.isAir()) {
			return;
		}
		for (int i = 0; i < count; i++) {
			this.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st), this.x + rand(-0.25F, 0.25F), this.y + 0.05, this.z + rand(-0.25F, 0.25F),
				rand(-0.1F, 0.1F), 0.2, rand(-0.1F, 0.1F));
		}
	}

	@Override
	protected void think() {
		this.oRise = this.rise;
		this.oSniff = this.sniff;
		if (!this.diving) {
			this.rise = Math.min(1.0F, this.rise + 0.06F);
			if (this.rise >= 1.0F) {
				this.sniff += 0.5F;
				if (this.random.nextInt(30) == 0) {
					this.yaw += rand(-1.0F, 1.0F);
				}
			}
			if (this.stateTicks > this.lookTicks || this.isThreatened(1.6F)) {
				this.diving = true;
				this.dirt(5);
			}
		} else {
			this.rise -= 0.09F;
			if (this.rise <= 0.0F) {
				this.remove();
			}
		}
		// Its hole was filled or dug out from under it.
		if (this.level.getBlockState(BlockPos.containing(this.x, this.y - 0.2, this.z)).isAir()) {
			this.remove();
		}
	}

	@Override
	protected void onScared(float strength) {
		this.diving = true;
	}

	@Override
	protected void render(Shape s, float pt) {
		float r = Mth.lerp(pt, this.oRise, this.rise);
		float sn = Mth.sin(Mth.lerp(pt, this.oSniff, this.sniff)) * 0.12F;
		int fur = 0x3A3438;
		// Mound of earth it pushed up.
		s.box(0.0F, 0.3F, 0.0F, 5.0F, 0.6F, 5.0F, 0x5A3E2A);
		s.push();
		s.translate(0.0F, -4.0F + r * 4.6F, 0.0F);
		s.rotateX(-0.5F + sn);
		s.box(0.0F, 1.8F, 0.0F, 3.4F, 3.6F, 3.4F, fur);
		s.box(0.0F, 2.6F, 1.9F, 1.0F, 0.9F, 1.4F, 0xD89090); // pink snout
		s.cube(0.0F, 2.6F, 2.7F, 0.6F, 0xB06A6A);
		s.cube(1.0F, 3.0F, 1.7F, 0.3F, 0x0A0A0A);
		s.cube(-1.0F, 3.0F, 1.7F, 0.3F, 0x0A0A0A);
		// Big pink digging paws on the rim.
		s.box(1.9F, 0.9F, 1.6F, 1.6F, 0.5F, 1.4F, 0xE0A0A0);
		s.box(-1.9F, 0.9F, 1.6F, 1.6F, 0.5F, 1.4F, 0xE0A0A0);
		s.pop();
	}
}
