package dev.nature.client.critter;

import dev.nature.client.Calm;
import dev.nature.client.NatureConfig;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/**
 * A client-side critter. Critters are particles under the hood (so they need no registration and no
 * server), live in the mod's own particle group, and draw themselves as little voxel models through
 * {@link Shape}. Subclasses supply {@link #think()} (called every tick) and {@link #render}.
 */
public abstract class Critter extends SingleQuadParticle {
	private static final Shape SHAPE = new Shape();

	public final Species species;
	protected float yaw;
	protected float oYaw;
	protected float pitch;
	protected float oPitch;
	protected float roll;
	protected float oRoll;
	/** Free-running animation clock (wing beats, legs), advanced by subclasses. */
	protected float anim;
	protected float oAnim;
	/** 0..1, grows in when spawned and shrinks away when leaving. */
	protected float appear;
	protected float oAppear;
	protected boolean leaving;
	protected float fadeSpeed = 0.12F;
	/** Blocks per model pixel (1/16 = full-size pixels). */
	protected float modelScale = 1.0F / 16.0F;
	protected boolean grounded;
	/** Ticks in a row that movement was blocked; after a while the critter slips through instead. */
	protected int blockedTicks;
	/** While above zero the critter passes through blocks (it was stuck or wedged inside one). */
	protected int ghostTicks;
	/** Ticks since the critter last switched what it is doing. */
	protected int stateTicks;
	/** The point it last fled from (set by {@link #isThreatened} and scares). */
	protected double fearX;
	protected double fearZ;
	protected double fearY;

	protected Critter(ClientLevel level, double x, double y, double z, Species species) {
		super(level, x, y, z, Sprites.white());
		this.species = species;
		this.hasPhysics = false;
		this.gravity = 0.0F;
		this.friction = 1.0F;
		this.xd = this.yd = this.zd = 0.0;
		this.lifetime = 20 * 60 * 4 + this.random.nextInt(20 * 60 * 2);
		this.yaw = this.oYaw = this.random.nextFloat() * Mth.TWO_PI;
		this.setSize(0.25F, 0.25F);
	}

	public double x() {
		return this.x;
	}

	public double y() {
		return this.y;
	}

	public double z() {
		return this.z;
	}

	/** Turn to face a point (the gallery capture turns critters towards the camera). */
	public void lookAt(double x, double z) {
		this.yaw = this.oYaw = (float) Mth.atan2(x - this.x, z - this.z);
	}

	public double distanceTo(BlockPos pos) {
		return Math.sqrt(pos.distToCenterSqr(this.x, this.y, this.z));
	}

	@Override
	public final void tick() {
		this.xo = this.x;
		this.yo = this.y;
		this.zo = this.z;
		this.oYaw = this.yaw;
		this.oPitch = this.pitch;
		this.oRoll = this.roll;
		this.oAnim = this.anim;
		this.oAppear = this.appear;
		this.age++;
		this.stateTicks++;
		if (!this.species.on()) {
			this.leaving = true;
		}
		if (this.leaving) {
			this.appear -= this.fadeSpeed;
			if (this.appear <= 0.0F) {
				this.remove();
				return;
			}
		} else {
			this.appear = Math.min(1.0F, this.appear + this.fadeSpeed);
		}
		Player player = Minecraft.getInstance().player;
		double keep = this.keepDistance();
		if (player == null || player.distanceToSqr(this.x, this.y, this.z) > keep * keep || this.y < this.level.getMinY() - 8) {
			this.remove();
			return;
		}
		if (!this.leaving && this.age % 40 == 0 && this.age > 100 && this.offDuty() && this.random.nextInt(3) == 0) {
			this.timeUp(); // day creatures head off at nightfall, night ones at dawn
		}
		if (this.age > this.lifetime && !this.leaving) {
			this.timeUp();
		}
		this.think();
	}

	/** How far from you before it's dropped (geese high overhead go further). */
	protected double keepDistance() {
		return NatureConfig.range + 8.0;
	}

	private boolean offDuty() {
		if (NatureConfig.storms && this.level.isThundering() && this.species != Species.FISH && this.species != Species.GLOWWORM && this.species != Species.TRACKS
			&& this.species != Species.NEST && this.species != Species.TADPOLE) {
			return true; // everything takes cover in a thunderstorm
		}
		return switch (this.species) {
			case BUTTERFLY, BEE, DRAGONFLY, SONGBIRD, CROW, STARLING, WOODPECKER, HERON, SQUIRREL, LIZARD, GULL, LADYBIRD, KINGFISHER, SWALLOW -> dev.nature.client.Env.isNight(this.level);
			case MOTH, FIREFLY, OWL, HEDGEHOG, WISP -> dev.nature.client.Env.isDay(this.level);
			default -> false;
		};
	}

	/** Called once its lifetime is over; by default it just fades away (flyers fly off instead). */
	protected void timeUp() {
		this.leave();
	}

	public void leave() {
		this.leaving = true;
	}

	protected abstract void think();

	/** Draw the model. The shape is already at the critter's position, turned to its yaw, pitch and roll. */
	protected abstract void render(Shape s, float partialTicks);

	/** Something startling happened at (x, y, z). strength 1 = a normal fright. */
	public void scare(double x, double y, double z, float strength) {
		this.fearX = x;
		this.fearY = y;
		this.fearZ = z;
		this.onScared(strength);
	}

	protected void onScared(float strength) {
	}

	@Override
	public void extract(QuadParticleRenderState state, Camera camera, float partialTicks) {
		float grow = Mth.lerp(partialTicks, this.oAppear, this.appear);
		if (grow <= 0.02F) {
			return;
		}
		Vec3 cam = camera.position();
		float px = (float) (Mth.lerp(partialTicks, this.xo, this.x) - cam.x());
		float py = (float) (Mth.lerp(partialTicks, this.yo, this.y) - cam.y());
		float pz = (float) (Mth.lerp(partialTicks, this.zo, this.z) - cam.z());
		Shape s = SHAPE.begin(state, camera, px, py, pz, this.modelScale * grow * (float) NatureConfig.size, this.lightAt(partialTicks));
		s.rotateY(lerpAngle(partialTicks, this.oYaw, this.yaw));
		s.rotateX(-lerpAngle(partialTicks, this.oPitch, this.pitch));
		s.rotateZ(lerpAngle(partialTicks, this.oRoll, this.roll));
		this.render(s, partialTicks);
	}

	protected int lightAt(float partialTicks) {
		BlockPos pos = BlockPos.containing(Mth.lerp(partialTicks, this.xo, this.x), Mth.lerp(partialTicks, this.yo, this.y) + 0.1, Mth.lerp(partialTicks, this.zo, this.z));
		if (!this.level.hasChunkAt(pos)) {
			return LightCoordsUtil.FULL_BRIGHT;
		}
		if (!this.level.getBlockState(pos).isSolidRender()) {
			return LightCoordsUtil.getLightCoords(this.level, pos);
		}
		// Pressed against a trunk or wall (its position is inside the block): use the brightest open
		// neighbour, as the block's own light is zero and the critter would render black.
		int block = 0;
		int sky = 0;
		for (net.minecraft.core.Direction d : new net.minecraft.core.Direction[] {
			net.minecraft.core.Direction.UP, net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
			net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST}) {
			BlockPos n = pos.relative(d);
			if (this.level.getBlockState(n).isSolidRender()) {
				continue;
			}
			int packed = LightCoordsUtil.getLightCoords(this.level, n);
			block = Math.max(block, packed & 0xFFFF);
			sky = Math.max(sky, packed >>> 16);
		}
		return sky << 16 | block;
	}

	@Override
	protected SingleQuadParticle.Layer getLayer() {
		return SingleQuadParticle.Layer.OPAQUE;
	}

	// ---------------------------------------------------------------- helpers

	public static float lerpAngle(float t, float from, float to) {
		return from + Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * t;
	}

	/** Turn yaw towards a direction by at most maxStep radians. */
	protected void turnTowards(double dx, double dz, float maxStep) {
		if (dx * dx + dz * dz < 1.0E-8) {
			return;
		}
		float target = (float) Mth.atan2(dx, dz);
		float diff = Mth.wrapDegrees((target - this.yaw) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
		this.yaw += Math.clamp(diff, -maxStep, maxStep);
	}

	protected double forwardX() {
		return Mth.sin(this.yaw);
	}

	protected double forwardZ() {
		return Mth.cos(this.yaw);
	}

	/**
	 * Is any player close enough to frighten it? radius is the species' normal flight distance; how a
	 * player moves (running, sneaking, standing still) changes it. Remembers where the fright came from.
	 */
	protected boolean isThreatened(float radius) {
		double best = Double.MAX_VALUE;
		boolean threatened = false;
		for (Player p : this.level.players()) {
			if (p.isSpectator()) {
				continue;
			}
			double r = radius * NatureConfig.shyness * Calm.fearFactor(p);
			double d = p.distanceToSqr(this.x, this.y, this.z);
			if (d < r * r && d < best) {
				best = d;
				threatened = true;
				this.fearX = p.getX();
				this.fearY = p.getY();
				this.fearZ = p.getZ();
			}
		}
		return threatened;
	}

	protected double distanceToPlayerSqr() {
		Player p = Minecraft.getInstance().player;
		return p == null ? Double.MAX_VALUE : p.distanceToSqr(this.x, this.y, this.z);
	}

	/** Unit horizontal vector pointing away from the last fright. */
	protected Vec3 awayFromFear() {
		double dx = this.x - this.fearX;
		double dz = this.z - this.fearZ;
		double len = Math.sqrt(dx * dx + dz * dz);
		if (len < 1.0E-4) {
			float a = this.random.nextFloat() * Mth.TWO_PI;
			return new Vec3(Mth.sin(a), 0.0, Mth.cos(a));
		}
		return new Vec3(dx / len, 0.0, dz / len);
	}

	/**
	 * Move with block collisions. stepUp lets walkers climb onto blocks up to that height.
	 * Returns true if something stopped the horizontal movement.
	 */
	protected boolean moveSolid(double dx, double dy, double dz, double stepUp) {
		AABB bb = this.getBoundingBox();
		if (this.ghostTicks <= 0 && !this.level.noBlockCollision(null, bb.deflate(0.02))) {
			this.ghostTicks = 12; // wedged inside a block: slip out rather than freeze
		}
		if (this.ghostTicks > 0) {
			// Pass through: move sideways freely, and only fall once out of the block.
			this.ghostTicks--;
			this.blockedTicks = 0;
			this.setPos(this.x + dx, this.y, this.z + dz);
			AABB now = this.getBoundingBox();
			if (this.level.noBlockCollision(null, now.deflate(0.02))) {
				Vec3 fall = Entity.collideBoundingBox(CollisionContext.empty(), new Vec3(0.0, dy, 0.0), now, this.level, List.of());
				this.setPos(this.x, this.y + fall.y, this.z);
				this.grounded = dy < 0.0 && fall.y > dy + 1.0E-6;
			} else {
				this.setPos(this.x, this.y + 0.04, this.z); // drift up and out
				this.grounded = false;
				this.yd = 0.0;
			}
			return false;
		}
		CollisionContext ctx = CollisionContext.empty();
		Vec3 got = Entity.collideBoundingBox(ctx, new Vec3(dx, dy, dz), bb, this.level, List.of());
		boolean blocked = Math.abs(got.x - dx) > 1.0E-6 || Math.abs(got.z - dz) > 1.0E-6;
		if (blocked && stepUp > 0.0 && this.grounded) {
			Vec3 up = Entity.collideBoundingBox(ctx, new Vec3(0.0, stepUp, 0.0), bb, this.level, List.of());
			AABB raised = bb.move(up);
			Vec3 side = Entity.collideBoundingBox(ctx, new Vec3(dx, 0.0, dz), raised, this.level, List.of());
			if (side.horizontalDistanceSqr() > got.horizontalDistanceSqr() + 1.0E-6) {
				AABB moved = raised.move(side);
				Vec3 down = Entity.collideBoundingBox(ctx, new Vec3(0.0, -up.y - 0.01, 0.0), moved, this.level, List.of());
				this.setBoundingBox(moved.move(down));
				this.setLocationFromBoundingbox();
				this.grounded = true;
				return false;
			}
		}
		this.setBoundingBox(bb.move(got));
		this.setLocationFromBoundingbox();
		this.grounded = dy < 0.0 && got.y > dy + 1.0E-6;
		boolean wanted = dx * dx + dz * dz > 1.0E-4;
		if (blocked && wanted) {
			if (++this.blockedTicks > 15) {
				this.ghostTicks = 15; // stuck against something: go through it
			}
		} else {
			this.blockedTicks = 0;
		}
		if (Math.abs(got.y - dy) > 1.0E-6) {
			this.yd = 0.0;
		}
		return blocked;
	}

	/** Move ignoring blocks (flyers that are allowed to pass through leaves, things already checked). */
	protected void moveFree(double dx, double dy, double dz) {
		this.setPos(this.x + dx, this.y + dy, this.z + dz);
	}

	protected BlockState blockAt(double x, double y, double z) {
		return this.level.getBlockState(BlockPos.containing(x, y, z));
	}

	protected boolean isWater(double x, double y, double z) {
		return this.level.getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
	}

	protected boolean isSolid(double x, double y, double z) {
		BlockPos pos = BlockPos.containing(x, y, z);
		return !this.level.getBlockState(pos).getCollisionShape(this.level, pos).isEmpty();
	}

	/** Air or something you can fly through (plants, not leaves). */
	protected boolean isOpen(double x, double y, double z) {
		BlockPos pos = BlockPos.containing(x, y, z);
		BlockState st = this.level.getBlockState(pos);
		return st.getCollisionShape(this.level, pos).isEmpty() && st.getFluidState().isEmpty();
	}

	/** Top surface of the water column the critter is in or above, or NaN. */
	protected double waterSurface(double x, double y, double z) {
		BlockPos.MutableBlockPos m = BlockPos.containing(x, y, z).mutable();
		if (!this.level.getFluidState(m).is(FluidTags.WATER)) {
			m.move(0, -1, 0);
			if (!this.level.getFluidState(m).is(FluidTags.WATER)) {
				return Double.NaN;
			}
		}
		for (int i = 0; i < 12 && this.level.getFluidState(m.above()).is(FluidTags.WATER); i++) {
			m.move(0, 1, 0);
		}
		return m.getY() + this.level.getFluidState(m).getHeight(this.level, m);
	}

	protected float rand(float min, float max) {
		return min + this.random.nextFloat() * (max - min);
	}

	protected int dark(int rgb, float f) {
		return Shape.shadeColor(rgb, f, 1.0F) & 0xFFFFFF;
	}
}
