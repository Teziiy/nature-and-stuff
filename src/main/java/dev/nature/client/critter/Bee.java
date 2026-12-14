package dev.nature.client.critter;

import dev.nature.client.Env;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import dev.nature.client.Flowers;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A small wild bee: hovers from flower to flower, darts off in a zig-zag when disturbed. */
public class Bee extends Flyer {
	private double homeX;
	private double homeY;
	private double homeZ;
	private double wx;
	private double wy;
	private double wz;
	private int hover;
	private boolean fleeing;
	/** Angry bees (their flower was picked) buzz around the spot for a moment before leaving. */
	private int angry;
	/** The flower it is on or heading for (one butterfly or bee per flower). */
	private BlockPos flower;
	/** Ticks left sitting on the flower, crawling over it. */
	private int onFlower;

	public BlockPos flower() {
		return this.flower;
	}

	/** Already at work on a flower (a few bees spread over a flower patch). */
	public static Bee working(ClientLevel level, BlockPos flowerPos) {
		Bee b = new Bee(level, flowerPos.getX() + 0.5, Flowers.bloomTop(level, flowerPos), flowerPos.getZ() + 0.5);
		b.homeY = flowerPos.getY() + 0.6;
		b.flower = flowerPos;
		b.onFlower = 100 + b.random.nextInt(200);
		b.yaw = b.oYaw = b.rand(-Mth.PI, Mth.PI);
		return b;
	}

	/** A free flower near home to visit next, or null. */
	private BlockPos pickFlower() {
		BlockPos home = BlockPos.containing(this.homeX, this.homeY, this.homeZ);
		for (int i = 0; i < 8; i++) {
			BlockPos p = home.offset(this.random.nextInt(7) - 3, this.random.nextInt(3) - 1, this.random.nextInt(7) - 3);
			if (Flowers.forBees(this.level.getBlockState(p)) && this.level.getBlockState(p.above()).isAir() && !Flowers.taken(p, this)) {
				return p;
			}
		}
		return null;
	}

	public Bee(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.BEE);
		this.homeX = this.wx = x;
		this.homeY = this.wy = y;
		this.homeZ = this.wz = z;
	}

	public Bee angry() {
		this.angry = 40 + this.random.nextInt(30);
		return this;
	}

	@Override
	protected void think() {
		this.anim += 2.6F;
		if (this.angry > 0) {
			this.angry--;
			double t = this.age * 0.35;
			this.steerTo(this.homeX + Math.cos(t) * 1.2, this.homeY + 0.6 + Math.sin(t * 1.7) * 0.4, this.homeZ + Math.sin(t) * 1.2, 0.18, 0.35);
			this.faceVelocity(0.6F, 0.3F);
			this.fly(false);
			if (this.angry == 0) {
				this.fleeing = true;
				this.stateTicks = 0;
			}
			return;
		}
		if (this.fleeing) {
			Vec3 away = this.awayFromFear();
			this.steerDir(away.x + Mth.sin(this.age * 0.8F) * 0.6, 0.5, away.z + Mth.cos(this.age * 0.8F) * 0.6, 0.22, 0.3);
			this.faceVelocity(0.6F, 0.3F);
			this.fly(false);
			if (this.stateTicks > 50) {
				this.leave();
			}
			return;
		}
		if (this.isThreatened(1.8F)) {
			this.fleeing = true;
			this.flower = null;
			this.onFlower = 0;
			this.stateTicks = 0;
			return;
		}
		if (this.onFlower > 0) {
			// Crawling about on the bloom, wings mostly still.
			this.onFlower--;
			this.anim -= 2.3F;
			this.xd = this.yd = this.zd = 0.0;
			if (this.random.nextInt(25) == 0) {
				this.yaw += rand(-0.8F, 0.8F);
			}
			if (this.onFlower == 0) {
				this.flower = null;
				this.yd = 0.06;
				this.hover = 0;
				this.wx = this.x;
				this.wy = this.y + 0.4;
				this.wz = this.z;
			}
			return;
		}
		if (this.flower != null && this.hover <= 0) {
			// Flying to a flower: land on it if it's still free.
			double top = Flowers.bloomTop(this.level, this.flower);
			double d = this.steerTo(this.flower.getX() + 0.5, top + 0.05, this.flower.getZ() + 0.5, 0.08, 0.2);
			this.faceVelocity(0.3F, 0.1F);
			this.fly(false);
			if (d < 0.2) {
				if (Flowers.forBees(this.level.getBlockState(this.flower))) {
					this.setPos(this.flower.getX() + 0.5, top, this.flower.getZ() + 0.5);
					this.onFlower = 80 + this.random.nextInt(160);
				} else {
					this.flower = null;
				}
			} else if (this.stateTicks > 0 && this.age % 200 == 0) {
				this.flower = null; // couldn't get there
			}
			return;
		}
		if (this.hover > 0) {
			this.hover--;
			this.steerTo(this.wx, this.wy + Mth.sin(this.age * 0.4F) * 0.03, this.wz, 0.02, 0.3);
		} else {
			double d = this.steerTo(this.wx, this.wy, this.wz, 0.1, 0.2);
			if (d < 0.15) {
				this.hover = 20 + this.random.nextInt(50);
				if (this.random.nextInt(3) > 0) {
					this.flower = this.pickFlower(); // after this hover, go and work a flower
				}
				this.wx = this.homeX + rand(-2.5F, 2.5F);
				this.wy = this.homeY + rand(-0.2F, 0.8F);
				this.wz = this.homeZ + rand(-2.5F, 2.5F);
			}
		}
		this.faceVelocity(0.3F, 0.1F);
		this.fly(false);
		if (Env.raining(this.level) || !Env.isDay(this.level)) {
			this.fleeing = true;
		}
	}

	@Override
	protected void onScared(float strength) {
		this.fleeing = true;
		this.flower = null;
		this.onFlower = 0;
		this.stateTicks = 0;
	}

	@Override
	protected void render(Shape s, float pt) {
		s.cube(0.0F, 0.0F, 1.1F, 1.0F, 0x1E1A14);
		s.box(0.0F, 0.0F, 0.0F, 1.4F, 1.4F, 1.0F, 0xE8B828);
		s.box(0.0F, 0.0F, -0.8F, 1.45F, 1.45F, 0.6F, 0x1E1A14);
		s.box(0.0F, -0.05F, -1.4F, 1.3F, 1.3F, 0.7F, 0xE8B828);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float flap = 0.3F + Mth.sin(a) * 0.45F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.4F, 0.8F, 0.2F);
			s.rotateZ(side * flap);
			s.rotateX(Mth.HALF_PI);
			s.translucent(true);
			s.plate(side * 1.0F, 0.0F, 2.0F, Sprites.get("round_wing"), 0xC0FFFFFF, side < 0, true);
			s.translucent(false);
			s.pop();
		}
	}
}
