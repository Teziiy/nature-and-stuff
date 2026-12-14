package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/**
 * A swallow hawking for insects: fast, swooping loops low over water and fields, lower still when rain is
 * coming. Never lands; after a while it heads off high.
 */
public class Swallow extends Flyer {
	private final double cx;
	private final double cz;
	private double baseY;
	private double tx;
	private double ty;
	private double tz;
	private float bank;
	private float oBank;
	private boolean leavingHigh;

	public Swallow(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.SWALLOW);
		this.cx = x;
		this.cz = z;
		this.baseY = y;
		this.pickTarget();
		this.lifetime = 20 * 40 + this.random.nextInt(20 * 60);
		this.setSize(0.25F, 0.15F);
	}

	private void pickTarget() {
		double r = 3 + this.random.nextDouble() * 6;
		double ang = this.random.nextDouble() * Math.PI * 2;
		this.tx = this.cx + Math.cos(ang) * r;
		this.tz = this.cz + Math.sin(ang) * r;
		// Rain coming (or falling): skim right down near the ground and water.
		float rain = this.level.getRainLevel(1.0F);
		double low = rain > 0.05F ? 0.4 : 1.0;
		this.ty = this.ground(this.tx, this.tz) + low + this.random.nextDouble() * (rain > 0.05F ? 0.8 : 2.5);
	}

	private double ground(double x, double z) {
		int top = Mth.floor(this.baseY) + 4;
		for (int y = top; y > top - 14; y--) {
			if (this.isSolid(x, y, z) || this.isWater(x, y, z)) {
				return y + 1;
			}
		}
		return this.baseY - 2;
	}

	@Override
	protected void think() {
		this.oBank = this.bank;
		this.anim += 1.3F;
		if (this.leavingHigh) {
			this.steerTo(this.tx, this.ty, this.tz, 0.5, 0.1);
		} else {
			double d = this.steerTo(this.tx, this.ty, this.tz, 0.42, 0.12);
			if (d < 1.2 || this.random.nextInt(40) == 0) {
				this.pickTarget();
			}
			if (this.isThreatened(2.0F) && this.random.nextInt(4) == 0) {
				this.pickTarget();
			}
		}
		float before = this.yaw;
		this.faceVelocity(0.35F, 0.5F);
		float turn = Mth.wrapDegrees((this.yaw - before) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
		this.bank += (Math.clamp(turn * 6.0F, -1.1F, 1.1F) - this.bank) * 0.3F;
		this.roll = this.bank;
		this.fly(true);
	}

	@Override
	protected void timeUp() {
		this.leavingHigh = true;
		this.tx = this.x + rand(-30, 30);
		this.ty = this.y + 25;
		this.tz = this.z + rand(-30, 30);
		this.fadeSpeed = 0.02F;
		this.leave();
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float bank = Mth.lerp(pt, this.oBank, this.bank);
		s.rotateZ(bank);
		int back = 0x1A2A5A;
		s.box(0.0F, 0.0F, 0.0F, 2.0F, 1.8F, 4.4F, back);
		s.box(0.0F, -0.45F, 0.4F, 2.1F, 0.9F, 3.0F, 0xF0E6D6);
		s.box(0.0F, 0.2F, 2.6F, 1.8F, 1.6F, 1.6F, back);
		s.box(0.0F, -0.2F, 3.0F, 1.6F, 0.8F, 0.8F, 0xA8322A); // red throat
		s.cube(0.8F, 0.4F, 3.0F, 0.35F, 0x101010);
		s.cube(-0.8F, 0.4F, 3.0F, 0.35F, 0x101010);
		// Long forked tail.
		s.box(0.5F, 0.1F, -3.6F, 0.4F, 0.2F, 3.2F, back);
		s.box(-0.5F, 0.1F, -3.6F, 0.4F, 0.2F, 3.2F, back);
		// Long swept-back wings: quick beats with glides.
		float glide = Mth.sin(a * 0.15F) > 0.3F ? 0.15F : 1.0F;
		float flap = Mth.sin(a) * 0.8F * glide + 0.1F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.9F, 0.4F, 0.6F);
			s.rotateZ(side * flap);
			s.rotateY(side * -0.5F);
			s.box(side * 2.6F, 0.0F, 0.0F, 5.2F, 0.2F, 1.6F, back);
			s.pop();
		}
	}
}
