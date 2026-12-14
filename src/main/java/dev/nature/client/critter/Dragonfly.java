package dev.nature.client.critter;

import dev.nature.client.Env;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Hovers low over water, darting from spot to spot in straight bursts; zips off when you approach. */
public class Dragonfly extends Flyer {
	private static final int[] COLORS = {0x2A8AD8, 0x2AB88A, 0xD84A2A, 0x6A3AC8};

	private final int color;
	private double homeX;
	private double homeY;
	private double homeZ;
	private double wx;
	private double wy;
	private double wz;
	private int hover;
	private boolean fleeing;

	public Dragonfly(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.DRAGONFLY);
		this.color = COLORS[this.random.nextInt(COLORS.length)];
		this.homeX = this.wx = x;
		this.homeY = this.wy = y;
		this.homeZ = this.wz = z;
	}

	@Override
	protected void think() {
		this.anim += 3.1F;
		if (this.fleeing) {
			Vec3 away = this.awayFromFear();
			this.steerDir(away.x, 0.35, away.z, 0.45, 0.35);
			this.faceVelocity(0.8F, 0.2F);
			this.fly(false);
			if (this.stateTicks > 30) {
				this.leave();
			}
			return;
		}
		if (this.isThreatened(3.5F)) {
			this.fleeing = true;
			this.stateTicks = 0;
			return;
		}
		if (this.hover > 0) {
			this.hover--;
			this.xd *= 0.6;
			this.zd *= 0.6;
			this.yd = Mth.sin(this.age * 0.3F) * 0.006;
		} else {
			double d = this.steerTo(this.wx, this.wy, this.wz, 0.32, 0.4);
			if (d < 0.2) {
				this.hover = 15 + this.random.nextInt(60);
				this.wx = this.homeX + rand(-4F, 4F);
				this.wy = this.homeY + rand(0.2F, 1.2F);
				this.wz = this.homeZ + rand(-4F, 4F);
			}
			this.faceVelocity(0.9F, 0.1F);
		}
		this.fly(false);
		if (Env.raining(this.level) || !Env.isDay(this.level)) {
			this.fleeing = true;
			this.stateTicks = 0;
		}
	}

	@Override
	protected void onScared(float strength) {
		this.fleeing = true;
		this.stateTicks = 0;
	}

	@Override
	protected void render(Shape s, float pt) {
		// Long thin abdomen, thorax, big eyes.
		s.box(0.0F, 0.0F, -2.6F, 0.5F, 0.5F, 5.0F, this.color);
		s.box(0.0F, 0.0F, -5.3F, 0.4F, 0.4F, 0.6F, dark(this.color, 0.6F));
		s.box(0.0F, 0.1F, 0.4F, 1.0F, 1.0F, 1.4F, dark(this.color, 0.8F));
		s.cube(0.35F, 0.2F, 1.4F, 0.7F, 0x1E2A3A);
		s.cube(-0.35F, 0.2F, 1.4F, 0.7F, 0x1E2A3A);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		s.translucent(true);
		for (int pair = 0; pair < 2; pair++) {
			float flap = (this.hover > 0 ? 0.08F : 0.0F) + Mth.sin(a + pair * 1.4F) * 0.25F;
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 0.4F, 0.5F, pair == 0 ? 0.6F : -0.1F);
				s.rotateZ(side * flap);
				s.rotateY(side * (pair == 0 ? -0.15F : 0.2F));
				s.rotateX(Mth.HALF_PI);
				s.plate(side * 2.6F, 0.0F, 5.2F, Sprites.get("dragonfly_wing"), 0xD0FFFFFF, side < 0, true);
				s.pop();
			}
		}
		s.translucent(false);
	}
}
