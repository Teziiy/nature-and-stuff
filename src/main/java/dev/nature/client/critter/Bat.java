package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A small bat: erratic, fast flight with sharp turns. Bursts out of caves you open up, flits about at dusk. */
public class Bat extends Flyer {
	private double wx;
	private double wy;
	private double wz;
	private int flutterTicks;

	public Bat(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.BAT);
		this.wx = x;
		this.wy = y;
		this.wz = z;
		this.flutterTicks = 120 + this.random.nextInt(200);
	}

	/** Out of a hole you just mined, away from you. */
	public Bat burst(double fx, double fy, double fz) {
		this.fearX = fx;
		this.fearY = fy;
		this.fearZ = fz;
		Vec3 away = this.awayFromFear();
		this.xd = away.x * 0.3;
		this.zd = away.z * 0.3;
		this.yd = 0.1;
		this.flutterTicks = 50 + this.random.nextInt(40);
		this.wx = this.x + away.x * 8;
		this.wy = this.y + 1;
		this.wz = this.z + away.z * 8;
		return this;
	}

	@Override
	protected void think() {
		this.anim += 1.9F;
		if (this.isThreatened(3.0F) && this.random.nextInt(3) == 0) {
			Vec3 away = this.awayFromFear();
			this.wx = this.x + away.x * 6 + rand(-2, 2);
			this.wz = this.z + away.z * 6 + rand(-2, 2);
			this.wy = this.y + rand(-1, 2);
		}
		double d = this.steerTo(this.wx, this.wy, this.wz, 0.3, 0.22);
		if (d < 0.8 || this.random.nextInt(15) == 0) {
			this.wx = this.x + rand(-5, 5);
			this.wy = this.y + rand(-1.5F, 1.5F);
			this.wz = this.z + rand(-5, 5);
		}
		this.faceVelocity(0.6F, 0.4F);
		this.fly(false);
		if (--this.flutterTicks <= 0) {
			this.fadeSpeed = 0.06F;
			this.leave();
		}
	}

	@Override
	protected void onScared(float strength) {
		Vec3 away = this.awayFromFear();
		this.wx = this.x + away.x * 8;
		this.wz = this.z + away.z * 8;
	}

	@Override
	protected void render(Shape s, float pt) {
		int fur = 0x3A2E28;
		s.box(0.0F, 0.0F, 0.0F, 2.0F, 1.8F, 3.0F, fur);
		s.cube(0.0F, 0.3F, 2.0F, 1.7F, 0x4A3A32);
		s.box(0.6F, 1.4F, 2.0F, 0.5F, 1.0F, 0.4F, 0x2A201C);
		s.box(-0.6F, 1.4F, 2.0F, 0.5F, 1.0F, 0.4F, 0x2A201C);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float flap = Mth.sin(a) * 1.0F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.9F, 0.3F, 0.3F);
			s.rotateZ(side * flap);
			s.rotateX(Mth.HALF_PI);
			s.plate(side * 3.2F, 0.0F, 6.4F, Sprites.get("bat_wing"), Shape.opaque(0x2E2420), side < 0, true);
			s.pop();
		}
	}
}
