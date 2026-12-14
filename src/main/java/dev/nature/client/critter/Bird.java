package dev.nature.client.critter;

import dev.nature.client.Env;
import dev.nature.client.Places;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Every bird: songbirds of many kinds, crows, owls, starlings, gulls, woodpeckers and herons. They sit
 * (on leaves, fences, the ground or a trunk), hop and peck, and take off when frightened, either to
 * a perch further away or out of sight.
 */
public class Bird extends Flyer {
	public enum Kind {
		SPARROW(Species.SONGBIRD, 0x8A6A48, 0xD2BFA0, 0x6E5A48, 0x5E4632, 0x3A3028, 1.0F),
		ROBIN(Species.SONGBIRD, 0x7A6A50, 0xE2622A, 0x7A6A50, 0x6A5A40, 0x2A2420, 1.0F),
		BLUE_TIT(Species.SONGBIRD, 0x9DB04A, 0xF0D040, 0x3F7FD0, 0x4A80C8, 0x2A2A2A, 0.85F),
		GOLDFINCH(Species.SONGBIRD, 0xE8C830, 0xF2DA50, 0xE8C830, 0x2A2826, 0xE0B090, 0.85F),
		CARDINAL(Species.SONGBIRD, 0xC8202A, 0xD8303A, 0xC8202A, 0xA81A22, 0xE8802A, 1.05F),
		BLUE_JAY(Species.SONGBIRD, 0x4A78C8, 0xE8E8EE, 0x5A88D8, 0x3A68B8, 0x2A2A2A, 1.15F),
		PARROT(Species.SONGBIRD, 0x3AB04A, 0xF0D040, 0x3AB04A, 0x2A80C8, 0xE8E0D0, 1.2F),
		MACAW(Species.SONGBIRD, 0xD42A2A, 0xD42A2A, 0xD42A2A, 0x2A5BD4, 0xE8E0D0, 1.35F),
		SNOW_BUNTING(Species.SONGBIRD, 0xEEEEEE, 0xF6F6F6, 0xE8E2D8, 0x3A3632, 0xD8A050, 0.95F),
		WEAVER(Species.SONGBIRD, 0xF0C020, 0xF4D040, 0x2A2420, 0xB89A30, 0x2A2420, 0.9F),
		CROW(Species.CROW, 0x24242A, 0x2C2C32, 0x24242A, 0x1C1C22, 0x1A1A1E, 1.55F),
		STARLING(Species.STARLING, 0x2A2C38, 0x343648, 0x2E3040, 0x26283A, 0xE0C040, 1.0F),
		GULL(Species.GULL, 0xF2F2F2, 0xFAFAFA, 0xF6F6F6, 0xA8B0B8, 0xF0C830, 1.75F),
		WOODPECKER(Species.WOODPECKER, 0x2A2A2A, 0xEAEAEA, 0xD02020, 0x2A2A2A, 0x5A5A5A, 1.15F),
		OWL(Species.OWL, 0x8A6A44, 0xD9C7A0, 0x8A6A44, 0x7A5A38, 0x4A4038, 1.0F),
		HERON(Species.HERON, 0x9AA2AA, 0xE0E2E4, 0xE8E8EA, 0x707880, 0xE0B030, 1.0F);

		public final Species species;
		final int body;
		final int breast;
		final int head;
		final int wing;
		final int beak;
		final float size;

		Kind(Species species, int body, int breast, int head, int wing, int beak, float size) {
			this.species = species;
			this.body = body;
			this.breast = breast;
			this.head = head;
			this.wing = wing;
			this.beak = beak;
			this.size = size;
		}

		boolean big() {
			return this == OWL || this == HERON || this == GULL || this == CROW;
		}
	}

	enum State {
		/** Sitting on something: looks around, hops, pecks. */
		SIT,
		/** Clinging to the side of a trunk (woodpecker). */
		CLING,
		/** Flying to a landing spot. */
		FLY_TO,
		/** Startled: flying away from the fright. */
		FLEE,
		/** Gliding in circles (gulls). */
		CIRCLE,
		/** Swirling with its flock (starlings). */
		FLOCK,
		/** Flying off for good. */
		AWAY
	}

	public final Kind kind;
	private State state;
	private double tx;
	private double ty;
	private double tz;
	private float headYaw;
	private float oHeadYaw;
	private float headTarget;
	private int peck;
	private float flapSpeed;
	private float glide;
	private boolean wingsOpen;
	private double circleAngle;
	private double circleRadius;
	private Flock flock;
	private float flockPhase;
	/** Facing out of the trunk when clinging. */
	private float clingYaw;
	/** Living somewhere snowy: fluffs its feathers up when perched. */
	private boolean cold;
	/** A crow's shiny find: 0 none, 1 a gold ring, 2 a bit of glass, 3 a button. */
	private int trinket;
	/** Made bold for a while (by food, digging or a fisherman): flee only from this close. 0 = normal. */
	private float bold;
	private int boldTicks;
	/** A robin that follows you while you dig, snatching up the worms. */
	private boolean gardener;
	/** Ticks left showing something in its beak (a worm, or a fish for the heron). */
	private int carry;
	private boolean carryFish;
	/** Something it's watching (a heron eyeing your bobber; birds at the bread). */
	private boolean watching;
	private double watchX;
	private double watchZ;
	/** Ticks until it flies off. */
	private int leaveIn;

	public Bird(ClientLevel level, double x, double y, double z, Kind kind) {
		super(level, x, y, z, kind.species);
		this.kind = kind;
		this.state = State.SIT;
		this.modelScale = 1.0F / 16.0F;
		this.flapSpeed = kind == Kind.OWL || kind == Kind.HERON ? 0.45F : kind == Kind.GULL || kind == Kind.CROW ? 0.6F : 1.25F;
		this.setSize(0.3F * kind.size, 0.3F * kind.size);
		this.cold = Env.snowy(level.getBiome(BlockPos.containing(x, y, z)));
		this.trinket = kind == Kind.CROW && dev.nature.client.NatureConfig.trinkets && this.random.nextInt(6) == 0 ? 1 + this.random.nextInt(3) : 0;
	}

	// ------------------------------------------------------------------ factories

	/** Sitting somewhere (perch, ground or fence). */
	public static Bird sitting(ClientLevel level, Vec3 at, Kind kind) {
		Bird b = new Bird(level, at.x, at.y, at.z, kind);
		b.state = State.SIT;
		return b;
	}

	/** Bursting out of a leaf block, away from (fx, fz). */
	public static Bird burst(ClientLevel level, BlockPos leaves, Kind kind, double fx, double fy, double fz) {
		// Come out of the open face of the leaves that you can see (the side facing you, else the top),
		// so the bird is in view from its first frame instead of hidden inside the canopy.
		double tx = fx - (leaves.getX() + 0.5);
		double tz = fz - (leaves.getZ() + 0.5);
		net.minecraft.core.Direction best = net.minecraft.core.Direction.UP;
		double bestDot = 0.2;
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			if (!level.getBlockState(leaves.relative(d)).isAir()) {
				continue;
			}
			double dot = (d.getStepX() * tx + d.getStepZ() * tz) / Math.max(0.01, Math.sqrt(tx * tx + tz * tz));
			if (dot > bestDot) {
				bestDot = dot;
				best = d;
			}
		}
		Bird b = new Bird(level, leaves.getX() + 0.5 + best.getStepX() * 0.65, leaves.getY() + (best == net.minecraft.core.Direction.UP ? 1.05 : 0.4),
			leaves.getZ() + 0.5 + best.getStepZ() * 0.65, kind);
		b.fearX = fx;
		b.fearY = fy;
		b.fearZ = fz;
		b.startFlee(1.2F);
		b.appear = b.oAppear = 1.0F;
		return b;
	}

	public static Bird circling(ClientLevel level, double cx, double cy, double cz, Kind kind) {
		Bird b = new Bird(level, cx, cy, cz, kind);
		b.state = State.CIRCLE;
		b.tx = cx;
		b.ty = cy;
		b.tz = cz;
		b.circleRadius = 5 + b.random.nextDouble() * 8;
		b.circleAngle = b.random.nextDouble() * Math.PI * 2;
		b.setPos(cx + Math.cos(b.circleAngle) * b.circleRadius, cy, cz + Math.sin(b.circleAngle) * b.circleRadius);
		b.wingsOpen = true;
		return b;
	}

	/** Woodpecker on the side of a log, facing out of the trunk towards dir. */
	public static Bird clinging(ClientLevel level, BlockPos log, net.minecraft.core.Direction side) {
		double x = log.getX() + 0.5 + side.getStepX() * 0.47;
		double z = log.getZ() + 0.5 + side.getStepZ() * 0.47;
		Bird b = new Bird(level, x, log.getY() + 0.3, z, Kind.WOODPECKER);
		b.state = State.CLING;
		// Its belly faces the trunk: it looks into the trunk.
		b.clingYaw = (float) Mth.atan2(-side.getStepX(), -side.getStepZ());
		b.yaw = b.oYaw = b.clingYaw;
		return b;
	}

	public void joinFlock(Flock flock) {
		this.flock = flock;
		this.flockPhase = this.random.nextFloat() * Mth.TWO_PI;
		flock.members.add(this);
	}

	// ------------------------------------------------------------------ behaviour

	private float fleeRadius() {
		if (this.bold > 0.0F) {
			return this.bold;
		}
		return switch (this.kind) {
			case CROW, HERON -> 9.0F;
			case STARLING -> 6.0F;
			case GULL -> 7.0F;
			case OWL -> 6.0F;
			case WOODPECKER -> 6.0F;
			default -> 5.5F;
		};
	}

	@Override
	protected void think() {
		this.oHeadYaw = this.headYaw;
		switch (this.state) {
			case SIT -> this.sit();
			case CLING -> this.cling();
			case FLY_TO -> this.flyTo();
			case FLEE -> this.flee();
			case CIRCLE -> this.circle();
			case FLOCK -> this.flock();
			case AWAY -> this.away();
		}
		if (this.state != State.SIT && this.state != State.CLING) {
			float beat = this.wingsOpen ? this.flapSpeed * (1.0F - this.glide) : 0.0F;
			this.anim += beat;
		}
	}

	private void sit() {
		this.wingsOpen = false;
		this.pitch *= 0.7F;
		this.roll *= 0.7F;
		this.xd = this.zd = 0.0;
		// Ground birds fall if their perch went away (block broken under them).
		if (!this.isSolid(this.x, this.y - 0.05, this.z) && !this.onPost()) {
			this.startFlee(0.6F);
			return;
		}
		if (this.isThreatened(this.fleeRadius())) {
			if (this.flock != null) {
				this.flock.scatter(this.fearX, this.fearZ);
			} else {
				this.startFlee(1.0F);
			}
			return;
		}
		if (this.leaveIn > 0 && --this.leaveIn == 0) {
			this.bold = 0.0F;
			this.watching = false;
			var pl = net.minecraft.client.Minecraft.getInstance().player;
			if (pl != null) {
				this.fearX = pl.getX();
				this.fearY = pl.getY();
				this.fearZ = pl.getZ();
			}
			this.startFlee(0.6F);
			return;
		}
		if (this.boldTicks > 0 && --this.boldTicks == 0) {
			this.bold = 0.0F;
			this.gardener = false;
			this.watching = false;
		}
		if (this.carry > 0) {
			this.carry--;
		}
		if (this.gardener && this.huntWorms()) {
			return;
		}
		if (this.watching) {
			this.yaw = (float) Mth.atan2(this.watchX - this.x, this.watchZ - this.z);
			if (this.kind != Kind.HERON && this.peck == 0 && this.random.nextInt(10) == 0) {
				this.peck = 12; // pecking at the crumbs
			}
		}
		if (this.bold == 0.0F && Env.raining(this.level) && this.kind.species == Species.SONGBIRD && this.random.nextInt(200) == 0) {
			this.takeShelter();
			return;
		}
		// Look around.
		if (this.random.nextInt(25) == 0) {
			this.headTarget = rand(-1.1F, 1.1F);
		}
		this.headYaw += (this.headTarget - this.headYaw) * 0.35F;
		if (this.peck > 0) {
			this.peck--;
		}
		boolean onGround = !this.blockAt(this.x, this.y - 0.05, this.z).is(BlockTags.LEAVES) && !this.onPost();
		if (onGround && this.kind != Kind.OWL && this.kind != Kind.HERON) {
			// Peck and hop around.
			if (this.peck == 0 && this.random.nextInt(30) == 0) {
				this.peck = 12;
			}
			if (this.random.nextInt(45) == 0) {
				this.yaw += rand(-1.2F, 1.2F);
				double hx = this.x + Mth.sin(this.yaw) * 0.35;
				double hz = this.z + Mth.cos(this.yaw) * 0.35;
				if (!this.isSolid(hx, this.y + 0.1, hz) && this.isSolid(hx, this.y - 0.2, hz)) {
					this.setPos(hx, this.y, hz);
					this.stateTicks = 0;
				}
			}
		} else if (this.random.nextInt(80) == 0) {
			this.yaw += rand(-0.8F, 0.8F);
		}
		if (this.kind == Kind.HERON && this.peck == 0 && this.random.nextInt(120) == 0) {
			this.peck = 16; // stab at a fish
		}
		// Now and then fly to another perch nearby.
		if (this.bold == 0.0F && this.stateTicks > 200 && this.random.nextInt(this.kind.big() ? 900 : 500) == 0) {
			Vec3 p = Places.perch(this.level, this.random, this.x, this.z, 10, this.x, this.z, 3, perchKind());
			if (p != null) {
				this.flyTo(p, 0.2);
			}
		}
	}

	/** Sitting on a fence or wall post (whose top is half a block above its own block). */
	private boolean onPost() {
		var st = this.blockAt(this.x, this.y - 0.55, this.z);
		return st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS);
	}

	private Places.Perch perchKind() {
		return switch (this.kind) {
			case CROW -> Places.Perch.FARM;
			case STARLING -> Places.Perch.GROUND;
			case GULL -> Places.Perch.SAND;
			default -> Places.Perch.TREE_OR_FENCE;
		};
	}

	private void cling() {
		this.yaw = this.clingYaw;
		this.pitch = 1.25F; // body upright against the trunk
		if (this.isThreatened(this.fleeRadius())) {
			this.startFlee(1.0F);
			return;
		}
		if (this.peck > 0) {
			this.peck--;
		} else if (this.random.nextInt(14) == 0) {
			this.peck = 10 + this.random.nextInt(14); // a burst of drumming
		}
		// Shuffle up the trunk now and then.
		if (this.random.nextInt(120) == 0) {
			double ny = this.y + 0.25;
			if (this.level.getBlockState(BlockPos.containing(this.x + Mth.sin(this.clingYaw) * 0.3, ny + 0.3, this.z + Mth.cos(this.clingYaw) * 0.3)).is(BlockTags.LOGS)) {
				this.setPos(this.x, ny, this.z);
			}
		}
		if (!this.level.getBlockState(BlockPos.containing(this.x + Mth.sin(this.clingYaw) * 0.3, this.y + 0.15, this.z + Mth.cos(this.clingYaw) * 0.3)).is(BlockTags.LOGS)) {
			this.startFlee(0.8F); // the tree went
		}
	}

	/** Fly in from somewhere and land at a spot, unafraid of you while it's there. */
	public static Bird visitor(ClientLevel level, Vec3 from, Vec3 landing, Kind kind, float bold, int ticks) {
		Bird b = new Bird(level, from.x, from.y, from.z, kind);
		b.bold = bold;
		b.boldTicks = ticks;
		b.flyTo(landing, 0.2);
		b.appear = 1.0F;
		return b;
	}

	/** Fluffed up as if in the cold. Used by the gallery capture. */
	public Bird puffed() {
		this.cold = true;
		return this;
	}

	/** Carrying a shiny find: 1 a ring, 2 glass, 3 a button. Used by the gallery capture. */
	public Bird withTrinket(int t) {
		this.trinket = t;
		return this;
	}

	/** Follow the digging and eat the worms it turns up. */
	public Bird gardener() {
		this.gardener = true;
		return this;
	}

	public boolean isGardener() {
		return this.gardener && !this.leaving;
	}

	/** Keep watching this spot (food on the ground, a fishing bobber). */
	public Bird watching(double x, double z) {
		this.watching = true;
		this.watchX = x;
		this.watchZ = z;
		return this;
	}

	public boolean isWatching() {
		return this.watching && !this.leaving;
	}

	/** You're still digging: stay on (and hop over if it's far). */
	public void dugAt(Vec3 landing) {
		this.boldTicks = Math.max(this.boldTicks, 20 * 60);
		if (this.isSitting() && landing != null && this.distanceToSqr(landing) > 3.5 * 3.5) {
			this.flyTo(landing, 0.2);
		}
	}

	private double distanceToSqr(Vec3 v) {
		double dx = v.x - this.x;
		double dy = v.y - this.y;
		double dz = v.z - this.z;
		return dx * dx + dy * dy + dz * dz;
	}

	/** The fisherman reeled in: the heron stabs at the water and makes off with a fish. */
	public void snatch() {
		if (!this.isSitting() || this.leaving) {
			return;
		}
		this.peck = 16;
		this.carry = 70;
		this.carryFish = true;
		this.leaveIn = 45;
	}

	/** A robin after the worms: hop or fly to the nearest and gulp it down. */
	private boolean huntWorms() {
		Critter best = null;
		double bd = 3.5 * 3.5;
		for (Critter c : dev.nature.client.Critters.of(Species.WORM)) {
			if (c.leaving) {
				continue;
			}
			double dx = c.x() - this.x;
			double dz = c.z() - this.z;
			double d = dx * dx + dz * dz;
			if (d < bd && Math.abs(c.y() - this.y) < 1.5) {
				bd = d;
				best = c;
			}
		}
		if (best == null) {
			return false;
		}
		double dx = best.x() - this.x;
		double dz = best.z() - this.z;
		double d = Math.sqrt(dx * dx + dz * dz);
		this.yaw = (float) Mth.atan2(dx, dz);
		if (d < 0.4) {
			best.remove();
			this.peck = 12;
			this.carry = 50;
			this.carryFish = false;
			return true;
		}
		if (d > 1.6) {
			this.flyTo(new Vec3(best.x(), best.y(), best.z()), 0.2);
			return true;
		}
		if (this.age % 5 == 0) {
			double step = Math.min(0.3, d);
			double hx = this.x + dx / d * step;
			double hz = this.z + dz / d * step;
			if (!this.isSolid(hx, this.y + 0.1, hz) && this.isSolid(hx, this.y - 0.2, hz)) {
				this.setPos(hx, this.y, hz);
			} else {
				this.flyTo(new Vec3(best.x(), best.y(), best.z()), 0.2);
			}
		}
		return true;
	}

	public void flyTo(Vec3 target, double speed) {
		this.state = State.FLY_TO;
		this.stateTicks = 0;
		this.tx = target.x;
		this.ty = target.y;
		this.tz = target.z;
		this.wingsOpen = true;
		if (this.grounded || this.yd < 0.1) {
			this.yd = 0.15;
		}
	}

	private void flyTo() {
		this.wingsOpen = true;
		double speed = this.kind.big() ? 0.22 : 0.26;
		// Approach from above, then drop onto the perch.
		double dx = this.tx - this.x;
		double dz = this.tz - this.z;
		double hd = Math.sqrt(dx * dx + dz * dz);
		double aimY = hd > 2.0 ? this.ty + Math.min(3.0, hd * 0.3) : this.ty;
		double d = this.steerTo(this.tx, aimY, this.tz, speed, 0.12);
		this.glide = hd < 2.0 ? 0.0F : 0.3F;
		this.faceVelocity(0.25F, 0.6F);
		this.fly(true);
		if (Math.abs(this.x - this.tx) < 0.2 && Math.abs(this.z - this.tz) < 0.2 && Math.abs(this.y - this.ty) < 0.3) {
			this.setPos(this.tx, this.ty, this.tz);
			this.xd = this.yd = this.zd = 0.0;
			this.state = State.SIT;
			this.stateTicks = 0;
			this.headTarget = 0.0F;
			return;
		}
		if (this.stateTicks > 400 || d > 60) {
			this.state = State.AWAY;
			this.stateTicks = 0;
		}
		if (this.isThreatened(this.fleeRadius() * 0.7F) && hd < 4.0) {
			this.startFlee(0.8F);
		}
	}

	private void startFlee(float strength) {
		if (this.flock != null && this.state != State.FLOCK) {
			this.flock.scatter(this.fearX, this.fearZ);
			return;
		}
		this.state = State.FLEE;
		this.stateTicks = 0;
		this.wingsOpen = true;
		Vec3 away = this.awayFromFear();
		float spread = rand(-0.8F, 0.8F);
		double ax = away.x * Mth.cos(spread) - away.z * Mth.sin(spread);
		double az = away.x * Mth.sin(spread) + away.z * Mth.cos(spread);
		double sp = (this.kind.big() ? 0.24 : 0.32) * Math.max(0.7, strength);
		this.xd = ax * sp * 0.6;
		this.zd = az * sp * 0.6;
		this.yd = 0.18 + this.random.nextDouble() * 0.12;
		this.tx = ax;
		this.tz = az;
		this.yaw = (float) Mth.atan2(ax, az);
	}

	private void flee() {
		double sp = this.kind.big() ? 0.26 : 0.34;
		this.steerDir(this.tx, this.stateTicks < 25 ? 0.55 : 0.12, this.tz, sp, 0.15);
		this.glide = 0.0F;
		this.faceVelocity(0.3F, 0.6F);
		this.fly(true);
		if (this.stateTicks > 30 + this.random.nextInt(30)) {
			// Settle down further away, or keep going and vanish.
			if (this.random.nextFloat() < 0.4F && !Env.raining(this.level)) {
				double fx = this.x + this.tx * 10;
				double fz = this.z + this.tz * 10;
				Vec3 p = Places.perch(this.level, this.random, fx, fz, 8, this.fearX, this.fearZ, 14, perchKind());
				if (p != null) {
					this.flyTo(p, 0.26);
					return;
				}
			}
			this.state = State.AWAY;
			this.stateTicks = 0;
		}
	}

	/** Fly into the nearest tree canopy and disappear. */
	private void takeShelter() {
		for (int i = 0; i < 12; i++) {
			BlockPos p = BlockPos.containing(this.x + rand(-6, 6), this.y + rand(-1, 4), this.z + rand(-6, 6));
			if (this.level.getBlockState(p).is(BlockTags.LEAVES)) {
				this.tx = p.getX() + 0.5;
				this.ty = p.getY() + 0.3;
				this.tz = p.getZ() + 0.5;
				this.state = State.FLY_TO;
				this.stateTicks = 0;
				this.wingsOpen = true;
				this.fadeSpeed = 0.08F;
				this.lifetime = this.age + 60; // vanishes into the leaves
				return;
			}
		}
		this.state = State.AWAY;
		this.stateTicks = 0;
	}

	@Override
	protected void timeUp() {
		if (this.state == State.SIT || this.state == State.CLING) {
			if (this.distanceToPlayerSqr() < 20 * 20) {
				this.startFlee(0.6F);
				this.fearX = this.x - this.tx;
				this.fearZ = this.z - this.tz;
				return;
			}
		}
		this.leave();
	}

	private void away() {
		this.wingsOpen = true;
		this.steerDir(this.tx == 0 && this.tz == 0 ? 1 : this.tx, 0.25, this.tz, this.kind.big() ? 0.24 : 0.3, 0.06);
		this.glide = this.kind.big() ? 0.4F : 0.1F;
		this.faceVelocity(0.2F, 0.5F);
		this.fly(true);
		if (this.stateTicks > 70 || this.distanceToPlayerSqr() > 30 * 30) {
			this.fadeSpeed = 0.05F;
			this.leave();
		}
	}

	private void circle() {
		this.wingsOpen = true;
		if (this.isThreatened(5.0F)) {
			this.circleRadius += 0.05;
		}
		this.circleAngle += 0.25 / Math.max(3.0, this.circleRadius) * (this.circleRadius % 2 < 1 ? 1 : -1);
		double gx = this.tx + Math.cos(this.circleAngle) * this.circleRadius;
		double gz = this.tz + Math.sin(this.circleAngle) * this.circleRadius;
		double gy = this.ty + Math.sin(this.age * 0.02 + this.circleRadius) * 2.0;
		this.steerTo(gx, gy, gz, 0.22, 0.08);
		this.glide = Mth.sin(this.age * 0.05F + (float) this.circleRadius) > -0.4F ? 0.9F : 0.0F;
		this.faceVelocity(0.15F, 0.4F);
		// Bank into the turn.
		this.roll += ((this.circleRadius % 2 < 1 ? -0.35F : 0.35F) - this.roll) * 0.1F;
		this.fly(false);
		if (this.stateTicks > 600 && this.random.nextInt(300) == 0) {
			Vec3 p = Places.perch(this.level, this.random, this.x, this.z, 12, 0, 0, 0, Places.Perch.SAND);
			if (p != null) {
				this.roll = 0.0F;
				this.flyTo(p, 0.2);
			}
		}
	}

	private void flock() {
		this.wingsOpen = true;
		if (this.flock == null) {
			this.state = State.AWAY;
			return;
		}
		Vec3 c = this.flock.center();
		float t = this.age * 0.09F + this.flockPhase;
		double ox = Math.cos(t) * 2.2 + Math.sin(t * 0.7F + this.flockPhase * 3) * 1.2;
		double oy = Math.sin(t * 1.3F) * 1.2;
		double oz = Math.sin(t) * 2.2 + Math.cos(t * 0.6F + this.flockPhase * 2) * 1.2;
		this.steerTo(c.x + ox, c.y + oy, c.z + oz, 0.42, 0.18);
		this.glide = 0.0F;
		this.faceVelocity(0.4F, 0.6F);
		this.fly(true);
		if (this.flock.done()) {
			this.flock = null;
			this.tx = this.xd;
			this.tz = this.zd;
			this.state = State.AWAY;
			this.stateTicks = 0;
		}
	}

	/** Called by the flock when it takes to the air. */
	void startFlocking() {
		this.state = State.FLOCK;
		this.stateTicks = 0;
		this.wingsOpen = true;
		this.yd = 0.25;
	}

	@Override
	protected void onScared(float strength) {
		if (this.state == State.SIT || this.state == State.CLING || this.state == State.FLY_TO || this.state == State.CIRCLE) {
			if (this.flock != null) {
				this.flock.scatter(this.fearX, this.fearZ);
			} else {
				this.roll = 0.0F;
				this.startFlee(strength);
			}
		}
	}

	public boolean isSitting() {
		return this.state == State.SIT || this.state == State.CLING;
	}

	// ------------------------------------------------------------------ rendering

	@Override
	protected void render(Shape s, float pt) {
		float sz = this.kind.size;
		boolean flying = this.state != State.SIT && this.state != State.CLING;
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float flap = flying ? (Mth.sin(a) * 0.95F * (1.0F - this.glide) + 0.12F + this.glide * 0.05F) : 0.0F;
		float headYaw = lerpAngle(pt, this.oHeadYaw, this.headYaw);
		float peckT = this.peck > 0 ? Mth.sin((this.peck - pt) * (this.state == State.CLING ? 1.6F : 0.5F)) : 0.0F;

		if (this.kind == Kind.OWL) {
			this.renderOwl(s, flying, flap, headYaw);
			return;
		}
		if (this.kind == Kind.HERON) {
			this.renderHeron(s, flying, flap, headYaw, peckT);
			return;
		}

		// Legs.
		if (!flying) {
			s.box(-0.75F * sz, 0.6F * sz, 0.2F * sz, 0.45F * sz, 1.2F * sz, 0.45F * sz, legColor());
			s.box(0.75F * sz, 0.6F * sz, 0.2F * sz, 0.45F * sz, 1.2F * sz, 0.45F * sz, legColor());
		}
		s.push();
		s.translate(0.0F, (flying ? 0.5F : 2.6F) * sz, 0.0F);
		if (!flying) {
			s.rotateX(-0.25F); // perched birds sit tail-down
		}
		// Body and breast.
		// Fluffed up against the cold when perched in winter or in the snow.
		float puff = !flying && (this.cold || dev.nature.client.Seasons.is(dev.nature.client.Seasons.Season.WINTER)) ? 1.22F : 1.0F;
		s.box(0.0F, 0.0F, 0.0F, 3.0F * sz * puff, 2.8F * sz * puff, 5.0F * sz, this.kind.body);
		s.box(0.0F, -0.45F * sz, 1.35F * sz, 3.1F * sz * puff, 2.1F * sz * puff, 2.4F * sz * puff, this.kind.breast);
		// Tail.
		s.push();
		s.translate(0.0F, 0.4F * sz, -2.4F * sz);
		s.rotateX(flying ? 0.05F : 0.35F);
		float tailLen = this.kind == Kind.MACAW ? 6.0F : this.kind == Kind.GULL ? 2.5F : 3.0F;
		s.box(0.0F, 0.0F, -tailLen * 0.5F * sz, 2.0F * sz, 0.6F * sz, tailLen * sz, this.kind == Kind.MACAW ? 0x2A5BD4 : this.kind.wing);
		s.pop();
		// Head.
		s.push();
		s.translate(0.0F, 1.7F * sz, 2.1F * sz);
		s.rotateY(headYaw);
		if (peckT > 0.0F) {
			s.rotateX(peckT * (this.state == State.CLING ? 0.5F : 0.9F));
		}
		s.box(0.0F, 0.0F, 0.0F, 2.6F * sz, 2.6F * sz, 2.6F * sz, this.kind.head);
		float beakLen = this.kind == Kind.CROW ? 2.0F : this.kind == Kind.WOODPECKER ? 1.8F : this.kind == Kind.GULL ? 1.6F : 1.1F;
		float beakW = this.kind == Kind.PARROT || this.kind == Kind.MACAW ? 1.0F : 0.7F;
		s.box(0.0F, -0.3F * sz, (1.3F + beakLen * 0.5F) * sz, beakW * sz, 0.7F * sz, beakLen * sz, this.kind.beak);
		if (this.carry > 0 && !this.carryFish) {
			// A worm dangling from the beak.
			s.box(0.0F, -0.9F * sz, (1.3F + beakLen) * sz, 0.4F * sz, 1.4F * sz, 0.4F * sz, 0xC87A70);
			s.box(0.0F, -0.4F * sz, (1.0F + beakLen) * sz, 0.4F * sz, 0.4F * sz, 1.0F * sz, 0xC87A70);
		}
		if (this.trinket != 0) {
			int shine = this.trinket == 1 ? 0xF2C83A : this.trinket == 2 ? 0x7AD8C8 : 0xC84A4A;
			float tz = (1.3F + beakLen * 0.85F) * sz;
			if (this.trinket == 1) {
				// A little ring hanging from the beak.
				s.box(0.0F, -1.0F * sz, tz, 0.25F * sz, 1.0F * sz, 0.25F * sz, shine);
				s.box(0.0F, -1.5F * sz, tz, 0.25F * sz, 0.25F * sz, 1.0F * sz, shine);
				s.box(0.0F, -0.55F * sz, tz, 0.25F * sz, 0.25F * sz, 1.0F * sz, shine);
				s.box(0.0F, -1.0F * sz, tz + 0.45F * sz, 0.25F * sz, 1.0F * sz, 0.25F * sz, shine);
				s.box(0.0F, -1.0F * sz, tz - 0.45F * sz, 0.25F * sz, 1.0F * sz, 0.25F * sz, shine);
			} else {
				s.box(0.0F, -0.5F * sz, tz, 0.9F * sz, 0.5F * sz, 0.9F * sz, shine);
				s.cube(0.2F * sz, -0.3F * sz, tz + 0.2F * sz, 0.25F * sz, 0xFFFFFF);
			}
		}
		s.cube(1.32F * sz, 0.35F * sz, 0.55F * sz, 0.5F * sz, 0x101010);
		s.cube(-1.32F * sz, 0.35F * sz, 0.55F * sz, 0.5F * sz, 0x101010);
		if (this.kind == Kind.WOODPECKER) {
			s.box(0.0F, 0.0F, 0.0F, 2.7F * sz, 1.3F * sz, 2.7F * sz, 0xEAEAEA); // white cheek band
			s.box(0.0F, 1.35F * sz, -0.3F * sz, 1.8F * sz, 0.4F * sz, 1.8F * sz, 0xD02020); // red cap
		}
		if (this.kind == Kind.ROBIN) {
			s.box(0.0F, -0.6F * sz, 0.5F * sz, 2.7F * sz, 1.4F * sz, 1.8F * sz, this.kind.breast); // red face
		}
		if (this.kind == Kind.CARDINAL) {
			s.box(0.0F, 1.6F * sz, -0.6F * sz, 0.8F * sz, 1.2F * sz, 0.8F * sz, this.kind.head); // crest
			s.box(0.0F, -0.4F * sz, 1.0F * sz, 2.7F * sz, 1.0F * sz, 0.8F * sz, 0x1A1A1A); // mask
		}
		if (this.kind == Kind.BLUE_JAY) {
			s.box(0.0F, 1.5F * sz, -0.7F * sz, 0.8F * sz, 1.2F * sz, 1.0F * sz, this.kind.head);
		}
		if (this.kind == Kind.GOLDFINCH) {
			s.box(0.0F, 0.2F * sz, 0.9F * sz, 2.7F * sz, 1.0F * sz, 0.9F * sz, 0xC82A2A); // red face
		}
		s.pop();
		// Wings.
		if (flying) {
			float span = (this.kind.big() ? 8.0F : 6.0F) * sz;
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 1.4F * sz, 0.9F * sz, 0.5F * sz);
				s.rotateZ(side * flap);
				s.rotateX(Mth.HALF_PI);
				s.plate(side * span * 0.5F, -0.3F * sz, span, Sprites.get("bird_wing"), Shape.opaque(this.kind.wing), side < 0, true);
				s.pop();
			}
		} else {
			for (int side = -1; side <= 1; side += 2) {
				s.box(side * 1.6F * sz, 0.25F * sz, -0.6F * sz, 0.4F * sz, 2.0F * sz, 4.0F * sz, this.kind.wing);
				if (this.kind == Kind.WOODPECKER) {
					// White shoulder patches and barred wings.
					s.box(side * 1.62F * sz, 0.6F * sz, 0.6F * sz, 0.42F * sz, 1.4F * sz, 1.2F * sz, 0xF2F2F2);
					s.box(side * 1.63F * sz, 0.4F * sz, -1.4F * sz, 0.42F * sz, 1.6F * sz, 0.4F * sz, 0xF2F2F2);
					s.box(side * 1.63F * sz, 0.4F * sz, -2.2F * sz, 0.42F * sz, 1.6F * sz, 0.4F * sz, 0xF2F2F2);
				}
			}
			if (this.kind == Kind.WOODPECKER) {
				s.box(0.0F, 1.42F * sz, 0.4F * sz, 1.6F * sz, 0.3F * sz, 1.6F * sz, 0xF2F2F2);
				s.box(0.0F, -0.3F * sz, -2.0F * sz, 1.4F * sz, 1.2F * sz, 1.0F * sz, 0xD02020); // red under the tail
			}
		}
		s.pop();
	}

	private int legColor() {
		return switch (this.kind) {
			case GULL, HERON -> 0xE0B030;
			case SNOW_BUNTING, CROW, STARLING -> 0x2A2A2A;
			default -> 0x6A5040;
		};
	}

	private void renderOwl(Shape s, boolean flying, float flap, float headYaw) {
		if (!flying) {
			s.box(-1.0F, 0.4F, 0.6F, 0.8F, 0.8F, 1.2F, 0xC8B080);
			s.box(1.0F, 0.4F, 0.6F, 0.8F, 0.8F, 1.2F, 0xC8B080);
		}
		s.push();
		s.translate(0.0F, flying ? 0.5F : 3.6F, 0.0F);
		if (flying) {
			s.rotateX(Mth.HALF_PI * 0.85F); // stretched out in flight
		}
		s.box(0.0F, 0.0F, 0.0F, 4.6F, 5.4F, 4.2F, this.kind.body);
		s.box(0.0F, -0.5F, 0.6F, 3.6F, 4.0F, 3.2F, this.kind.breast);
		// Speckles.
		s.cube(0.8F, 0.3F, 2.25F, 0.5F, 0x7A5A38);
		s.cube(-0.6F, -1.0F, 2.25F, 0.5F, 0x7A5A38);
		s.cube(0.2F, -1.9F, 2.25F, 0.5F, 0x7A5A38);
		s.box(0.0F, -2.6F, -2.6F, 3.0F, 0.6F, 2.0F, this.kind.wing); // tail
		s.push();
		s.translate(0.0F, 4.6F, 0.0F);
		s.rotateY(flying ? 0.0F : headYaw * 1.6F);
		s.box(0.0F, 0.0F, 0.0F, 4.6F, 3.8F, 4.0F, this.kind.head);
		s.box(0.0F, -0.2F, 1.55F, 3.8F, 3.0F, 1.0F, 0xE6D8B8); // face disc
		s.cube(1.0F, 0.3F, 2.1F, 1.2F, 0xF2C020); // eyes
		s.cube(-1.0F, 0.3F, 2.1F, 1.2F, 0xF2C020);
		s.cube(1.0F, 0.3F, 2.5F, 0.55F, 0x101010);
		s.cube(-1.0F, 0.3F, 2.5F, 0.55F, 0x101010);
		s.box(0.0F, -0.9F, 2.2F, 0.6F, 0.9F, 0.6F, 0x4A4038); // beak
		s.box(1.5F, 2.1F, 0.0F, 0.8F, 1.0F, 0.8F, this.kind.wing); // ear tufts
		s.box(-1.5F, 2.1F, 0.0F, 0.8F, 1.0F, 0.8F, this.kind.wing);
		s.pop();
		if (flying) {
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 2.2F, 0.0F, 1.2F);
				s.rotateX(-Mth.HALF_PI * 0.85F);
				s.rotateZ(side * flap);
				s.rotateX(Mth.HALF_PI);
				s.plate(side * 5.5F, 0.0F, 11.0F, Sprites.get("bird_wing"), Shape.opaque(this.kind.wing), side < 0, true);
				s.pop();
			}
		} else {
			s.box(2.4F, -0.2F, -0.4F, 0.5F, 4.4F, 3.6F, this.kind.wing);
			s.box(-2.4F, -0.2F, -0.4F, 0.5F, 4.4F, 3.6F, this.kind.wing);
		}
		s.pop();
	}

	private void renderHeron(Shape s, boolean flying, float flap, float headYaw, float peckT) {
		if (!flying) {
			s.box(-0.8F, 4.5F, 0.0F, 0.5F, 9.0F, 0.5F, 0x8A7A50);
			s.box(0.8F, 4.5F, 0.0F, 0.5F, 9.0F, 0.5F, 0x8A7A50);
		} else {
			s.box(0.0F, 0.0F, -7.0F, 0.5F, 0.5F, 6.0F, 0x8A7A50); // legs trail behind in flight
		}
		s.push();
		s.translate(0.0F, flying ? 0.5F : 11.0F, 0.0F);
		s.box(0.0F, 0.0F, 0.0F, 3.6F, 4.0F, 7.0F, this.kind.body);
		s.box(0.0F, -0.6F, 1.0F, 3.7F, 2.8F, 4.0F, this.kind.breast);
		s.box(0.0F, 0.4F, -4.4F, 2.6F, 0.8F, 2.4F, this.kind.wing);
		// Neck: S-curve up when standing, folded back in flight.
		s.push();
		s.translate(0.0F, 1.5F, 3.2F);
		s.rotateX(flying ? -1.2F : -0.15F + peckT * 1.1F);
		s.box(0.0F, 2.5F, 0.0F, 1.4F, 5.0F, 1.4F, this.kind.breast);
		s.translate(0.0F, 5.0F, 0.0F);
		s.rotateY(headYaw * 0.6F);
		s.rotateX(flying ? 1.2F : 0.15F - peckT * 0.4F);
		s.box(0.0F, 0.3F, 0.6F, 2.0F, 1.8F, 2.6F, this.kind.head);
		s.box(0.0F, 1.0F, -0.6F, 2.1F, 0.6F, 1.8F, 0x2A2A2A); // black crest stripe
		s.box(0.0F, 0.1F, 3.6F, 0.6F, 0.6F, 3.6F, this.kind.beak);
		if (this.carry > 0 && this.carryFish) {
			s.box(0.0F, -0.1F, 5.4F, 3.2F, 0.9F, 0.6F, 0xB8C0C8); // a fish crosswise in its bill
			s.box(1.9F, -0.1F, 5.4F, 0.7F, 1.2F, 0.4F, 0x8A949E);
		}
		s.cube(0.95F, 0.5F, 1.2F, 0.45F, 0x101010);
		s.cube(-0.95F, 0.5F, 1.2F, 0.45F, 0x101010);
		s.pop();
		if (flying) {
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 1.8F, 1.0F, 0.8F);
				s.rotateZ(side * flap);
				s.rotateX(Mth.HALF_PI);
				s.plate(side * 7.0F, 0.0F, 14.0F, Sprites.get("bird_wing"), Shape.opaque(this.kind.wing), side < 0, true);
				s.pop();
			}
		} else {
			s.box(1.9F, 0.4F, -0.8F, 0.4F, 3.0F, 6.0F, this.kind.wing);
			s.box(-1.9F, 0.4F, -0.8F, 0.4F, 3.0F, 6.0F, this.kind.wing);
		}
		s.pop();
	}

	/** Shared state of a starling flock: where the swirl is centred and how long it lasts. */
	public static final class Flock {
		final java.util.List<Bird> members = new java.util.ArrayList<>();
		private boolean flying;
		private double cx;
		private double cy;
		private double cz;
		private double dirX;
		private double dirZ;
		private int ticks;
		private int lastTick = -1;
		private final int duration;

		public Flock(int duration) {
			this.duration = duration;
		}

		void scatter(double fx, double fz) {
			if (this.flying) {
				return;
			}
			this.flying = true;
			double sx = 0;
			double sy = 0;
			double sz = 0;
			int n = 0;
			for (Bird b : this.members) {
				if (b.isAlive()) {
					sx += b.x;
					sy += b.y;
					sz += b.z;
					n++;
				}
			}
			if (n == 0) {
				return;
			}
			this.cx = sx / n;
			this.cy = sy / n + 2.0;
			this.cz = sz / n;
			double dx = this.cx - fx;
			double dz = this.cz - fz;
			double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
			this.dirX = dx / len;
			this.dirZ = dz / len;
			for (Bird b : this.members) {
				b.startFlocking();
			}
		}

		Vec3 center() {
			// Advanced once per game tick by whichever member asks first.
			Bird first = this.members.isEmpty() ? null : this.members.get(0);
			int now = first == null ? 0 : (int) first.level.getGameTime();
			if (now != this.lastTick) {
				this.lastTick = now;
				this.ticks++;
				double t = this.ticks * 0.04;
				// Rise, then swirl in a wide lazy loop drifting away from the fright.
				double drift = Math.min(1.0, this.ticks / 40.0);
				this.cx += this.dirX * 0.12 * drift + Math.cos(t * 1.7) * 0.25;
				this.cz += this.dirZ * 0.12 * drift + Math.sin(t * 1.3) * 0.25;
				this.cy += this.ticks < 40 ? 0.12 : Math.sin(t * 2.1) * 0.06;
			}
			return new Vec3(this.cx, this.cy, this.cz);
		}

		boolean done() {
			return this.ticks > this.duration;
		}
	}
}
