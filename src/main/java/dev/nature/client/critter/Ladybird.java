package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** A ladybird crawling over a leaf, flower or grass top; now and then it opens its wing cases and flies a short hop. */
public class Ladybird extends Flyer {
	private boolean flying;
	private double tx;
	private double ty;
	private double tz;
	private final boolean yellow;

	public Ladybird(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.LADYBIRD);
		this.yellow = this.random.nextInt(8) == 0;
		this.setSize(0.1F, 0.08F);
	}

	@Override
	protected void think() {
		if (this.isThreatened(1.4F) && !this.flying) {
			this.takeOff(this.x + this.awayFromFear().x * 3, this.y + 1.0, this.z + this.awayFromFear().z * 3);
		}
		if (this.flying) {
			this.anim += 2.2F;
			double d = this.steerTo(this.tx, this.ty, this.tz, 0.09, 0.03);
			this.faceVelocity(0.5F, 0.3F);
			this.fly(true);
			if (d < 0.25 || this.stateTicks > 120) {
				// Land on whatever is below.
				this.yd = -0.04;
				this.moveSolid(0, -0.08, 0, 0.0);
				if (this.grounded || this.stateTicks > 160) {
					this.flying = false;
					this.stateTicks = 0;
					this.xd = this.zd = this.yd = 0.0;
					this.pitch = 0.0F;
				}
			}
			return;
		}
		this.anim += 0.6F;
		// Crawl about the top of its block, turning at the edges.
		if (this.random.nextInt(20) == 0) {
			this.yaw += rand(-1.0F, 1.0F);
		}
		double nx = this.x + Mth.sin(this.yaw) * 0.008;
		double nz = this.z + Mth.cos(this.yaw) * 0.008;
		if (this.isSolid(nx, this.y - 0.05, nz) && !this.isSolid(nx, this.y + 0.05, nz)) {
			this.setPos(nx, this.y, nz);
		} else {
			this.yaw += Mth.PI * 0.7F;
		}
		if (!this.isSolid(this.x, this.y - 0.05, this.z)) {
			this.moveSolid(0, -0.05, 0, 0.0); // its perch went
		}
		if (this.stateTicks > 200 && this.random.nextInt(400) == 0) {
			this.takeOff(this.x + rand(-3, 3), this.y + rand(0.3F, 1.2F), this.z + rand(-3, 3));
		}
	}

	private void takeOff(double x, double y, double z) {
		this.flying = true;
		this.stateTicks = 0;
		this.tx = x;
		this.ty = y;
		this.tz = z;
		this.yd = 0.05;
	}

	@Override
	protected void onScared(float strength) {
		if (!this.flying) {
			this.takeOff(this.x + this.awayFromFear().x * 3, this.y + 1.0, this.z + this.awayFromFear().z * 3);
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int shell = this.yellow ? 0xE8B820 : 0xD01818;
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		s.box(0.0F, 0.45F, 0.95F, 0.9F, 0.6F, 0.5F, 0x101010); // head
		s.cube(0.25F, 0.6F, 1.1F, 0.18F, 0xF0F0F0);
		s.cube(-0.25F, 0.6F, 1.1F, 0.18F, 0xF0F0F0);
		if (this.flying) {
			// Wing cases lifted, thin wings whirring.
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 0.3F, 0.85F, 0.3F);
				s.rotateZ(side * 0.9F);
				s.box(side * 0.35F, 0.0F, -0.2F, 0.7F, 0.25F, 1.3F, shell);
				s.pop();
				s.push();
				s.translate(side * 0.2F, 0.8F, 0.0F);
				s.rotateZ(side * (0.4F + Mth.sin(a) * 0.6F));
				s.box(side * 0.8F, 0.0F, -0.3F, 1.5F, 0.05F, 1.0F, 0xC8C0B0);
				s.pop();
			}
			s.box(0.0F, 0.5F, 0.0F, 0.8F, 0.6F, 1.4F, 0x101010);
			return;
		}
		s.box(0.0F, 0.5F, -0.05F, 1.3F, 0.75F, 1.5F, shell);
		s.box(0.0F, 0.88F, -0.05F, 0.1F, 0.05F, 1.5F, 0x101010);
		s.cube(0.35F, 0.9F, 0.2F, 0.28F, 0x101010);
		s.cube(-0.35F, 0.9F, 0.2F, 0.28F, 0x101010);
		s.cube(0.3F, 0.9F, -0.4F, 0.25F, 0x101010);
		s.cube(-0.3F, 0.9F, -0.4F, 0.25F, 0x101010);
	}
}
