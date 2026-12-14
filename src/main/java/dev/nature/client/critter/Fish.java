package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Small fish swimming in loose schools in shallow water; they dart away from you and from a bobber landing. */
public class Fish extends Critter {
	public enum Kind {
		MINNOW(0x8A969A, 0xC8D0D2, 0x7A8488, 0.8F),
		PERCH(0x6A7A3A, 0xD8C890, 0xD06A2A, 1.0F),
		TROUT(0x7A7060, 0xD8C8B0, 0x8A7A68, 1.2F),
		CLOWN(0xF08A2A, 0xF8F8F8, 0xF08A2A, 0.9F),
		TANG(0x2A6AD8, 0x2A5AC0, 0xF0D040, 1.0F);

		final int back;
		final int belly;
		final int tail;
		final float size;

		Kind(int back, int belly, int tail, float size) {
			this.back = back;
			this.belly = belly;
			this.tail = tail;
			this.size = size;
		}
	}

	private final Kind kind;
	private double homeX;
	private double homeY;
	private double homeZ;
	private double wx;
	private double wy;
	private double wz;
	private int dart;
	private float tailPhase;

	private int nibble;
	private double bx;
	private double by;
	private double bz;

	/** Come and nose at a fishing bobber for a bit (it never takes the bait: that's the game's business). */
	public void nibble(double x, double y, double z) {
		if (this.dart > 0 || this.nibble > 0) {
			return;
		}
		this.nibble = 50 + this.random.nextInt(60);
		this.bx = x + rand(-0.2F, 0.2F);
		this.by = y;
		this.bz = z + rand(-0.2F, 0.2F);
	}

	public Fish(ClientLevel level, double x, double y, double z, Kind kind) {
		super(level, x, y, z, Species.FISH);
		this.kind = kind;
		this.homeX = this.wx = x;
		this.homeY = this.wy = y;
		this.homeZ = this.wz = z;
		this.setSize(0.15F, 0.1F);
	}

	@Override
	protected void think() {
		if (!this.isWater(this.x, this.y, this.z)) {
			this.remove(); // the water went (drained or filled in)
			return;
		}
		double speed;
		if (this.dart > 0) {
			this.dart--;
			speed = 0.28;
		} else if (this.nibble > 0) {
			this.nibble--;
			speed = 0.05;
			boolean poke = (this.nibble / 8) % 3 == 0;
			this.wx = this.bx;
			this.wy = this.by - (poke ? 0.2 : 0.55);
			this.wz = this.bz;
			if (this.nibble == 0) {
				this.wx = this.homeX;
				this.wy = this.homeY;
				this.wz = this.homeZ;
			}
		} else {
			speed = 0.035;
			if (this.isThreatened(3.5F)) {
				this.startDart();
				speed = 0.28;
			} else if (this.random.nextInt(40) == 0 || distSq(this.wx, this.wy, this.wz) < 0.05) {
				this.wx = this.homeX + rand(-2.5F, 2.5F);
				this.wy = this.homeY + rand(-0.4F, 0.4F);
				this.wz = this.homeZ + rand(-2.5F, 2.5F);
			}
		}
		double dx = this.wx - this.x;
		double dy = this.wy - this.y;
		double dz = this.wz - this.z;
		double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
		if (d > 1.0E-3) {
			double acc = this.dart > 0 ? 0.4 : 0.08;
			this.xd += (dx / d * speed - this.xd) * acc;
			this.yd += (dy / d * speed * 0.5 - this.yd) * acc;
			this.zd += (dz / d * speed - this.zd) * acc;
		}
		// Stay under the surface and inside the water.
		double surf = this.waterSurface(this.x, this.y, this.z);
		if (!Double.isNaN(surf) && this.y + this.yd > surf - 0.15) {
			this.yd = -0.01;
		}
		double nx = this.x + this.xd;
		double ny = this.y + this.yd;
		double nz = this.z + this.zd;
		if (!this.isWater(nx, ny, nz) || this.isSolid(nx, ny, nz)) {
			this.xd = -this.xd * 0.5;
			this.zd = -this.zd * 0.5;
			this.yd = 0.0;
			this.wx = this.homeX;
			this.wz = this.homeZ;
			this.wy = this.homeY;
		} else {
			this.moveFree(this.xd, this.yd, this.zd);
		}
		this.turnTowards(this.xd, this.zd, this.dart > 0 ? 0.8F : 0.25F);
		this.tailPhase += (float) (0.4 + Math.sqrt(this.xd * this.xd + this.zd * this.zd) * 6.0);
		if (this.dart == 0 && this.stateTicks > 60 && this.distanceToPlayerSqr() > 36) {
			// Calmed down: the school regroups where it ended up.
			this.homeX = this.x;
			this.homeZ = this.z;
			this.stateTicks = 0;
		}
	}

	private double distSq(double x, double y, double z) {
		double dx = x - this.x;
		double dy = y - this.y;
		double dz = z - this.z;
		return dx * dx + dy * dy + dz * dz;
	}

	private void startDart() {
		this.dart = 12 + this.random.nextInt(10);
		this.stateTicks = 0;
		Vec3 away = this.awayFromFear();
		float spread = rand(-0.6F, 0.6F);
		double ax = away.x * Mth.cos(spread) - away.z * Mth.sin(spread);
		double az = away.x * Mth.sin(spread) + away.z * Mth.cos(spread);
		this.wx = this.x + ax * 5;
		this.wz = this.z + az * 5;
		this.wy = this.y - 0.3;
	}

	@Override
	protected void onScared(float strength) {
		this.startDart();
	}

	@Override
	protected void render(Shape s, float pt) {
		float k = this.kind.size;
		float t = Mth.lerp(pt, this.tailPhase - 0.4F, this.tailPhase);
		float bend = Mth.sin(t) * (this.dart > 0 ? 0.6F : 0.3F);
		s.rotateY(bend * 0.2F);
		s.box(0.0F, 0.2F * k, 0.0F, 1.2F * k, 1.0F * k, 3.6F * k, this.kind.back);
		s.box(0.0F, -0.5F * k, 0.1F * k, 1.1F * k, 0.8F * k, 3.2F * k, this.kind.belly);
		if (this.kind == Kind.CLOWN) {
			s.box(0.0F, 0.0F, 0.6F * k, 1.3F * k, 1.9F * k, 0.5F * k, 0xF8F8F8);
			s.box(0.0F, 0.0F, -0.8F * k, 1.3F * k, 1.9F * k, 0.5F * k, 0xF8F8F8);
		}
		if (this.kind == Kind.TROUT) {
			s.cube(0.62F * k, 0.4F * k, 0.4F * k, 0.3F * k, 0x3A3028);
			s.cube(-0.62F * k, 0.2F * k, -0.6F * k, 0.3F * k, 0x3A3028);
		}
		s.box(0.0F, 0.95F * k, 0.0F, 0.3F * k, 0.6F * k, 1.4F * k, this.kind.tail); // dorsal fin
		s.cube(0.5F * k, 0.25F * k, 1.4F * k, 0.3F * k, 0x0A0A0A);
		s.cube(-0.5F * k, 0.25F * k, 1.4F * k, 0.3F * k, 0x0A0A0A);
		s.push();
		s.translate(0.0F, 0.0F, -1.8F * k);
		s.rotateY(bend);
		s.box(0.0F, 0.0F, -0.4F * k, 0.6F * k, 0.8F * k, 0.8F * k, this.kind.back);
		s.box(0.0F, 0.0F, -1.2F * k, 0.25F * k, 1.8F * k, 0.9F * k, this.kind.tail);
		s.pop();
	}
}
