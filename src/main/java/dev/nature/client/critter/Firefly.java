package dev.nature.client.critter;

import dev.nature.client.Env;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A firefly: drifts lazily over grass and water at night, its tail pulsing yellow-green and softly lighting
 * the ground beneath it. Dims and drifts away when you walk through the swarm.
 */
public class Firefly extends Flyer {
	private static final int GLOW = 0xC8F040;

	private double homeX;
	private double homeY;
	private double homeZ;
	private float phase;
	private float rate;
	private float bright;
	private float oBright;
	/** Ticks left of being "startled dim". */
	private int dim;

	public Firefly(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.FIREFLY);
		this.homeX = x;
		this.homeY = y;
		this.homeZ = z;
		this.phase = this.random.nextFloat() * 20.0F;
		this.rate = 0.04F + this.random.nextFloat() * 0.05F;
		this.fadeSpeed = 0.05F;
	}

	@Override
	protected void think() {
		this.oBright = this.bright;
		this.phase += this.rate;
		// Slow pulse: mostly dark, a soft swell of light every few seconds.
		float pulse = Mth.sin(this.phase);
		float target = pulse > 0.2F ? (pulse - 0.2F) / 0.8F : 0.0F;
		if (this.dim > 0) {
			this.dim--;
			target *= 0.15F;
		}
		this.bright += (target - this.bright) * 0.25F;

		if (this.isThreatened(2.4F)) {
			this.dim = 60;
			Vec3 away = this.awayFromFear();
			this.steerDir(away.x, 0.2, away.z, 0.06, 0.1);
			this.homeX = this.x + away.x * 2.0;
			this.homeZ = this.z + away.z * 2.0;
		} else {
			if (this.random.nextInt(20) == 0) {
				this.xd += (this.random.nextFloat() - 0.5F) * 0.03;
				this.yd += (this.random.nextFloat() - 0.5F) * 0.02;
				this.zd += (this.random.nextFloat() - 0.5F) * 0.03;
			}
			// Drift back towards home.
			this.xd += (this.homeX - this.x) * 0.0015;
			this.yd += (this.homeY - this.y) * 0.003;
			this.zd += (this.homeZ - this.z) * 0.0015;
			this.xd *= 0.96;
			this.yd *= 0.94;
			this.zd *= 0.96;
		}
		this.faceVelocity(0.2F, 0.1F);
		this.fly(false);
		this.anim += 1.5F;
		if (Env.isDay(this.level) || (Env.raining(this.level) && this.random.nextInt(100) == 0)) {
			this.leave();
		}
	}

	@Override
	protected void onScared(float strength) {
		this.dim = 80;
	}

	@Override
	protected int lightAt(float pt) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	protected void render(Shape s, float pt) {
		float b = Mth.lerp(pt, this.oBright, this.bright) * Mth.lerp(pt, this.oAppear, this.appear);
		s.box(0.0F, 0.2F, 0.4F, 0.7F, 0.6F, 1.0F, 0x2A2418);
		int tail = Shape.shadeColor(GLOW, 0.35F + 0.65F * b, 1.0F) & 0xFFFFFF;
		s.box(0.0F, 0.0F, -0.5F, 0.75F, 0.7F, 0.9F, tail);
		Glow.draw(s, this.level, this.x, this.y, this.z, GLOW, b, 2.2F, 5.0F);
	}
}
