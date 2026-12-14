package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** An earthworm that wriggles up out of turned soil, inches along for a while and burrows back down. */
public class Worm extends Walker {
	private static final int PINK = 0xC07070;
	/** Rises out of the ground at the start and sinks at the end (in model pixels). */
	private float sink = 1.0F;
	private float oSink = 1.0F;
	private final int stay;

	public Worm(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.WORM);
		this.stay = 100 + this.random.nextInt(160);
		this.stepHeight = 0.0;
		this.setSize(0.08F, 0.05F);
		this.fadeSpeed = 0.2F;
	}

	@Override
	protected void think() {
		this.oSink = this.sink;
		this.anim += 0.25F;
		this.physics();
		if (this.age < 20) {
			this.sink = Math.max(0.0F, this.sink - 0.05F);
		} else if (this.age > this.stay || this.isThreatened(1.2F)) {
			this.sink += 0.04F;
			if (this.sink >= 1.0F) {
				this.remove();
			}
		} else if (this.grounded) {
			// Inch forward in pulses.
			if (Mth.sin(this.anim) > 0.6F) {
				this.run(0.006);
			}
			if (this.random.nextInt(40) == 0) {
				this.yaw += rand(-0.6F, 0.6F);
			}
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float down = Mth.lerp(pt, this.oSink, this.sink) * 3.0F;
		for (int i = 0; i < 7; i++) {
			float t = i / 6.0F;
			float x = Mth.sin(a * 1.3F + i * 0.9F) * 0.35F;
			float z = 2.0F - i * 0.65F;
			// The tail end stays in the hole while it emerges and leads the way down.
			float y = 0.3F - down * (1.0F - t * 0.5F) + (i == 0 ? Mth.sin(a) * 0.15F : 0.0F);
			if (y < -0.6F) {
				continue;
			}
			s.cube(x, y, z, 0.55F, i == 2 ? 0xD08A80 : PINK);
		}
	}
}
