package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A squirrel. Forages on the forest floor and dashes up the nearest trunk when you come close; when you
 * chop its tree it scrambles down the trunk and bolts.
 */
public class Squirrel extends Walker {
	enum State { FORAGE, RUN, CLIMB }

	/** fur, belly, tail tip, size, flags. */
	public enum Kind {
		/** Red squirrel: rusty with tufted ears (pine and birch woods, taiga). */
		RED(0xB5562A, 0xE8C8A0, 0xC86A34, 1.0F),
		/** Grey squirrel, with a frosted tail edge (broadleaf forests, dark forest). */
		GREY(0x8A8682, 0xDAD6CE, 0xC8C4BC, 1.05F),
		/** Rare black form of the grey squirrel. */
		BLACK(0x2C2826, 0x3C3632, 0x4A4440, 1.05F),
		/** Fox squirrel: big, grizzled orange-brown with an orange belly (savanna, plains trees). */
		FOX(0x8E6A4E, 0xD4864A, 0xC07840, 1.2F),
		/** Chipmunk: small and striped, keeps mostly to the ground (taiga, windswept and old forest). */
		CHIPMUNK(0xA0683A, 0xEAD8B8, 0x7A4E2C, 0.72F),
		/** Tricoloured jungle squirrel: black back, white side stripe, chestnut belly. */
		TRICOLOUR(0x1E1A18, 0xA8481E, 0x2A2420, 0.95F);

		final int fur;
		final int belly;
		final int tail;
		final float size;

		Kind(int fur, int belly, int tail, float size) {
			this.fur = fur;
			this.belly = belly;
			this.tail = tail;
			this.size = size;
		}
	}

	public final Kind kind;
	public final boolean baby;
	private Squirrel mother;
	private int litter;
	private State state = State.FORAGE;
	private BlockPos log;
	private Direction side;
	private boolean up;
	private int runTicks;
	private float tailWave;
	private boolean nibbling;
	/** Something special it's carrying: 0 nothing, 1 a mushroom, 2 a golden acorn. */
	private int treasure;
	/** Ticks left burying an acorn (autumn). */
	private int bury;

	public Squirrel(ClientLevel level, double x, double y, double z, Kind kind) {
		this(level, x, y, z, kind, false);
	}

	public Squirrel(ClientLevel level, double x, double y, double z, Kind kind, boolean baby) {
		super(level, x, y, z, Species.SQUIRREL);
		this.kind = kind;
		this.baby = baby;
		float k = kind.size * (baby ? 0.55F : 1.0F);
		this.modelScale *= k;
		this.setSize(0.25F * Math.max(0.6F, k), 0.25F * Math.max(0.6F, k));
		if (!baby && dev.nature.client.NatureConfig.trinkets) {
			int r = this.random.nextInt(60);
			this.treasure = r == 0 ? 2 : r < 5 ? 1 : 0;
		}
	}

	/** Carrying something special: 1 a mushroom, 2 a golden acorn. Used by the gallery capture. */
	public Squirrel carrying(int treasure) {
		this.treasure = treasure;
		return this;
	}

	/** Start burying an acorn right away. Used by the gallery capture. */
	public Squirrel burying() {
		this.treasure = 0;
		this.bury = 200;
		return this;
	}

	/** A baby that stays close to its mother and runs when she runs. */
	public Squirrel follow(Squirrel mother) {
		this.mother = mother;
		mother.litter++;
		return this;
	}

	private boolean hasMother() {
		return this.mother != null && this.mother.isAlive() && !this.mother.leaving;
	}

	/** When mum goes (up a tree, or away), the babies go with her. */
	@Override
	public void leave() {
		super.leave();
		if (this.litter > 0) {
			for (Critter c : dev.nature.client.Critters.of(Species.SQUIRREL)) {
				if (c instanceof Squirrel sq && sq.mother == this && !sq.leaving && sq.state == State.FORAGE) {
					sq.fearX = this.fearX;
					sq.fearZ = this.fearZ;
					sq.flee();
				}
			}
		}
	}

	/** On the side of a log, heading down (its tree is being chopped) or up. */
	public static Squirrel onTrunk(ClientLevel level, BlockPos log, Direction side, boolean up, Kind kind) {
		Squirrel s = new Squirrel(level, log.getX() + 0.5 + side.getStepX() * 0.52, log.getY() + 0.3, log.getZ() + 0.5 + side.getStepZ() * 0.52, kind);
		s.startClimb(log, side, up);
		return s;
	}

	private void startClimb(BlockPos log, Direction side, boolean up) {
		this.state = State.CLIMB;
		this.stateTicks = 0;
		this.log = log;
		this.side = side;
		this.up = up;
		this.xd = this.yd = this.zd = 0.0;
		this.setPos(log.getX() + 0.5 + side.getStepX() * 0.52, this.y, log.getZ() + 0.5 + side.getStepZ() * 0.52);
		this.yaw = (float) Mth.atan2(-side.getStepX(), -side.getStepZ());
	}

	@Override
	protected void think() {
		this.tailWave += 0.2F;
		switch (this.state) {
			case FORAGE -> this.forage();
			case RUN -> this.runAway();
			case CLIMB -> this.climb();
		}
	}

	private void forage() {
		this.physics();
		this.pitch *= 0.6F;
		if (this.baby && this.hasMother()) {
			Squirrel m = this.mother;
			if (m.state != State.FORAGE) {
				// Mum's off: follow her up her tree, or just bolt.
				this.fearX = m.fearX;
				this.fearZ = m.fearZ;
				this.flee();
				if (m.log != null) {
					this.log = m.log;
				}
				return;
			}
			double dx = m.x - this.x;
			double dz = m.z - this.z;
			if (dx * dx + dz * dz > 1.6 * 1.6) {
				this.nibbling = false;
				this.turnTowards(dx, dz, 0.5F);
				if (this.grounded && this.random.nextInt(4) == 0 && !this.dangerAhead(0.5)) {
					this.hop(0.14, 0.18);
				}
				this.anim += this.grounded ? 0.0F : 0.6F;
				return;
			}
		}
		if (this.isThreatened(this.baby ? 4.5F : 6.0F)) {
			this.bury = 0;
			this.flee();
			return;
		}
		// Autumn: dig a little hole, push an acorn in and pat it down.
		if (this.bury > 0) {
			this.bury--;
			this.nibbling = false;
			if (this.bury % 6 == 0 && this.bury > 20) {
				var below = BlockPos.containing(this.x, this.y - 0.1, this.z);
				var st = this.level.getBlockState(below);
				if (!st.isAir()) {
					this.level.addParticle(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, st),
						this.x + Mth.sin(this.yaw) * 0.2, this.y + 0.05, this.z + Mth.cos(this.yaw) * 0.2, 0.0, 0.1, 0.0);
				}
			}
			return;
		}
		if (!this.baby && this.grounded && this.treasure == 0 && dev.nature.client.Seasons.is(dev.nature.client.Seasons.Season.AUTUMN) && this.random.nextInt(400) == 0) {
			this.bury = 70;
			return;
		}
		if (this.random.nextInt(50) == 0) {
			this.nibbling = !this.nibbling;
		}
		if (!this.nibbling && this.random.nextInt(25) == 0) {
			this.yaw += rand(-1.5F, 1.5F);
			if (!this.dangerAhead(0.6)) {
				this.hop(0.12, 0.2);
			}
		}
		this.anim += this.grounded ? 0.0F : 0.6F;
	}

	/** Head for the nearest trunk to climb; otherwise just run. */
	private void flee() {
		this.nibbling = false;
		BlockPos base = BlockPos.containing(this.x, this.y, this.z);
		BlockPos best = null;
		double bestD = Double.MAX_VALUE;
		for (int dx = -5; dx <= 5; dx++) {
			for (int dz = -5; dz <= 5; dz++) {
				BlockPos p = base.offset(dx, 0, dz);
				if (this.level.getBlockState(p).is(BlockTags.LOGS) && this.level.getBlockState(p.above()).is(BlockTags.LOGS)) {
					double d = p.distToCenterSqr(this.fearX, this.y, this.fearZ);
					double mine = p.distToCenterSqr(this.x, this.y, this.z);
					// Prefer a trunk that isn't towards the fright.
					double score = mine - d * 0.3;
					if (score < bestD) {
						bestD = score;
						best = p;
					}
				}
			}
		}
		this.state = State.RUN;
		this.stateTicks = 0;
		this.runTicks = 40 + this.random.nextInt(30);
		this.log = best;
		if (best == null) {
			Vec3 away = this.awayFromFear();
			this.yaw = (float) Mth.atan2(away.x, away.z);
		}
	}

	private void runAway() {
		this.anim += 0.7F;
		if (this.log != null) {
			double dx = this.log.getX() + 0.5 - this.x;
			double dz = this.log.getZ() + 0.5 - this.z;
			this.turnTowards(dx, dz, 0.6F);
			if (dx * dx + dz * dz < 0.8 * 0.8) {
				// Climb the side facing us.
				Direction side = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.WEST : Direction.EAST) : (dz > 0 ? Direction.NORTH : Direction.SOUTH);
				this.startClimb(this.log, side, true);
				return;
			}
		} else if (this.random.nextInt(8) == 0) {
			this.yaw += rand(-0.4F, 0.4F);
		}
		if (this.grounded) {
			this.hop(0.24, 0.16); // bounding run
		}
		if (this.physics() && this.log == null) {
			this.yaw += rand(-1.5F, 1.5F);
		}
		if (--this.runTicks <= 0) {
			this.fadeSpeed = 0.08F;
			super.leave();
		}
	}

	private void climb() {
		this.anim += 0.8F;
		this.pitch = this.up ? Mth.HALF_PI : -Mth.HALF_PI;
		double ny = this.y + (this.up ? 0.14 : -0.12);
		BlockPos at = BlockPos.containing(this.log.getX() + 0.5, ny + 0.1, this.log.getZ() + 0.5);
		if (this.up) {
			if (!this.level.getBlockState(at).is(BlockTags.LOGS)) {
				// Into the canopy.
				this.fadeSpeed = 0.1F;
				this.leave();
				return;
			}
			this.setPos(this.x, ny, this.z);
		} else {
			if (this.isSolid(this.x, ny - 0.05, this.z) || !this.level.getBlockState(at).is(BlockTags.LOGS) && !this.level.getBlockState(at).isAir()) {
				this.land();
				return;
			}
			this.setPos(this.x, ny, this.z);
			if (this.isSolid(this.x, this.y - 0.1, this.z)) {
				this.land();
			}
		}
		if (this.stateTicks > 200) {
			this.leave();
		}
	}

	/** Climbing down on its own to forage (not fleeing): stays about once it reaches the ground. */
	public Squirrel comingDown() {
		this.calm = true;
		return this;
	}

	private boolean calm;

	private void land() {
		this.pitch = 0.0F;
		this.log = null;
		if (this.calm) {
			this.calm = false;
			this.state = State.FORAGE;
			this.stateTicks = 0;
			return;
		}
		this.state = State.RUN;
		this.stateTicks = 0;
		this.runTicks = 50 + this.random.nextInt(30);
		Vec3 away = this.awayFromFear();
		this.yaw = (float) Mth.atan2(away.x, away.z) + rand(-0.5F, 0.5F);
	}

	@Override
	protected void onScared(float strength) {
		this.calm = false;
		if (this.state == State.FORAGE) {
			this.flee();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int fur = this.kind.fur;
		int belly = this.kind.belly;
		int tailTip = this.kind.tail;
		boolean chip = this.kind == Kind.CHIPMUNK;
		float tw = chip ? 0.55F : 1.0F; // chipmunks have a thin tail
		float head = this.baby ? 1.3F : 1.0F; // babies are mostly head
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float bound = this.state == State.FORAGE ? 0.0F : Mth.sin(a) * 0.25F;
		boolean sitUp = this.state == State.FORAGE && this.nibbling;
		boolean digging = this.bury > 0 && this.state == State.FORAGE;
		if (digging && this.bury > 25) {
			s.cube(0.0F, 0.5F, 4.2F, 0.9F, 0x8A5A30); // the acorn waiting to go in
		}
		s.push();
		s.translate(0.0F, 1.6F, 0.0F);
		s.rotateX(sitUp ? -0.9F : digging ? 0.35F + Mth.sin(this.age * 1.4F) * 0.08F : bound);
		s.box(0.0F, 0.0F, 0.0F, 2.6F, 2.4F, 4.0F, fur);
		s.box(0.0F, -0.5F, 0.6F, 2.0F, 1.6F, 3.0F, belly);
		if (chip) {
			// Dark and cream stripes down the back.
			s.box(0.0F, 1.22F, -0.1F, 0.35F, 0.1F, 3.8F, 0x2A1C14);
			s.box(0.62F, 1.21F, -0.1F, 0.3F, 0.1F, 3.6F, 0xEAD8B8);
			s.box(-0.62F, 1.21F, -0.1F, 0.3F, 0.1F, 3.6F, 0xEAD8B8);
			s.box(0.95F, 1.15F, -0.1F, 0.3F, 0.2F, 3.4F, 0x2A1C14);
			s.box(-0.95F, 1.15F, -0.1F, 0.3F, 0.2F, 3.4F, 0x2A1C14);
		} else if (this.kind == Kind.TRICOLOUR) {
			// White stripe along each flank.
			s.box(1.32F, -0.2F, 0.2F, 0.1F, 0.4F, 3.6F, 0xF0F0EC);
			s.box(-1.32F, -0.2F, 0.2F, 0.1F, 0.4F, 3.6F, 0xF0F0EC);
		}
		// Head.
		s.push();
		s.translate(0.0F, 1.0F, 2.4F);
		if (sitUp) {
			s.rotateX(0.9F);
		}
		s.box(0.0F, 0.3F * head, 0.4F, 2.3F * head, 2.2F * head, 2.4F * head, fur);
		s.cube(0.0F, 0.0F, 0.4F + 1.4F * head, 0.9F, 0x3A2A22); // nose
		s.cube(1.2F * head, 0.8F * head, 0.4F + 0.6F * head, 0.5F * head, 0x101010);
		s.cube(-1.2F * head, 0.8F * head, 0.4F + 0.6F * head, 0.5F * head, 0x101010);
		if (chip) {
			s.box(1.16F * head, 0.55F * head, 0.4F + 0.2F * head, 0.1F, 0.25F, 1.8F * head, 0xEAD8B8); // cheek stripe
			s.box(-1.16F * head, 0.55F * head, 0.4F + 0.2F * head, 0.1F, 0.25F, 1.8F * head, 0xEAD8B8);
		}
		s.box(0.8F * head, 1.5F * head + 0.2F, 0.0F, 0.6F, 1.0F, 0.4F, fur);
		s.box(-0.8F * head, 1.5F * head + 0.2F, 0.0F, 0.6F, 1.0F, 0.4F, fur);
		if (this.kind == Kind.RED && !this.baby) {
			s.box(0.8F, 2.4F, 0.0F, 0.3F, 0.8F, 0.3F, dark(fur, 0.8F)); // ear tufts
			s.box(-0.8F, 2.4F, 0.0F, 0.3F, 0.8F, 0.3F, dark(fur, 0.8F));
		}
		if (this.treasure == 1) {
			// A little red-capped mushroom held in its mouth.
			s.box(0.0F, -0.9F, 2.1F, 0.4F, 1.0F, 0.4F, 0xEEE6D6);
			s.box(0.0F, -0.3F, 2.1F, 1.4F, 0.5F, 1.4F, 0xC82A22);
			s.cube(0.35F, -0.05F, 2.3F, 0.25F, 0xF4F0EA);
			s.cube(-0.3F, -0.05F, 1.9F, 0.25F, 0xF4F0EA);
		} else if (this.treasure == 2) {
			// A golden acorn, with a little shine.
			s.box(0.0F, -0.8F, 1.9F, 0.9F, 1.0F, 0.9F, 0xF2C83A);
			s.box(0.0F, -0.25F, 1.9F, 1.05F, 0.35F, 1.05F, 0xB8862A);
			s.cube(0.25F, -0.6F, 2.35F, 0.2F, 0xFFF4C0);
		} else if (sitUp) {
			s.cube(0.0F, -0.8F, 1.6F, 0.9F, chip ? 0x6A4A2A : 0x8A5A30); // acorn / seed
		}
		s.pop();
		// Tail curling up over the back (a chipmunk's is thin and held up straighter).
		s.push();
		s.translate(0.0F, 0.4F, -2.0F);
		float wave = Mth.sin(this.tailWave) * 0.15F;
		s.rotateX((chip ? -0.9F : -0.6F) + wave);
		s.box(0.0F, 0.0F, -1.2F, 2.4F * tw, 2.2F * tw, 2.6F, fur);
		s.translate(0.0F, 0.6F * tw, -2.3F);
		s.rotateX((chip ? -0.4F : -1.0F) - wave);
		s.box(0.0F, 0.0F, -1.2F, 2.6F * tw, 2.4F * tw, 2.6F, fur);
		if (this.kind == Kind.GREY && !chip) {
			s.box(0.0F, 0.0F, -1.2F, 2.9F, 2.0F, 2.2F, tailTip); // frosted edge
		}
		s.translate(0.0F, 0.0F, -2.2F);
		s.rotateX(chip ? -0.3F : -0.9F);
		s.box(0.0F, 0.0F, -0.9F, 2.2F * tw, 2.0F * tw, 2.0F, tailTip);
		s.pop();
		// Legs.
		float leg = Mth.sin(a * 1.0F) * 0.5F;
		s.box(1.0F, -1.3F, 1.4F + leg, 0.7F, 1.4F, 0.7F, fur);
		s.box(-1.0F, -1.3F, 1.4F + leg, 0.7F, 1.4F, 0.7F, fur);
		s.box(1.1F, -1.2F, -1.2F - leg, 0.9F, 1.4F, 1.3F, fur);
		s.box(-1.1F, -1.2F, -1.2F - leg, 0.9F, 1.4F, 1.3F, fur);
		s.pop();
	}
}
