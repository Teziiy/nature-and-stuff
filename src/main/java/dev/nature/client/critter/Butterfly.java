package dev.nature.client.critter;

import dev.nature.client.Calm;
import dev.nature.client.Env;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Butterflies (and moths): flutter about a home point, land on flowers and slowly fan their wings, and
 * flit up and away when you come too close. Moths circle a light instead.
 */
public class Butterfly extends Flyer {
	public enum Kind {
		MONARCH("monarch", 0x2A1E16),
		CABBAGE("cabbage", 0x3A3A36),
		MORPHO("morpho", 0x1A1E2A),
		BRIMSTONE("brimstone", 0x5A5230),
		CHERRY("cherry", 0x3A2830),
		PEACOCK("peacock", 0x2A1A16),
		SWALLOWTAIL("swallowtail", 0x1E1C1A),
		MOTH("moth", 0x5A5044);

		final String sprite;
		final int body;

		Kind(String sprite, int body) {
			this.sprite = sprite;
			this.body = body;
		}
	}

	enum State { FLUTTER, REST, FLEE }

	public final Kind kind;
	private State state = State.FLUTTER;
	private double homeX;
	private double homeY;
	private double homeZ;
	private double wx;
	private double wy;
	private double wz;
	private int restTicks;
	private final float size;
	/** The flower it is sitting on (one butterfly or bee per flower). */
	private BlockPos flower;
	/** Part of a group basking in a flower patch: settles again quickly after each flutter. */
	private boolean basking;
	/** Coming to (or sitting on) your head because you've stood still so long. */
	private int headVisit;
	private boolean onHead;

	public boolean basking() {
		return this.basking;
	}

	public BlockPos flower() {
		return this.state == State.REST ? this.flower : null;
	}

	/** Sitting on a flower, wings slowly fanning (a group basking in a flower patch). */
	public static Butterfly resting(ClientLevel level, BlockPos flowerPos, Kind kind) {
		Butterfly b = new Butterfly(level, flowerPos.getX() + 0.5, dev.nature.client.Flowers.bloomTop(level, flowerPos), flowerPos.getZ() + 0.5, kind);
		b.basking = true;
		b.homeY = flowerPos.getY() + 0.3;
		b.landAt(flowerPos, b.x, b.y, b.z);
		b.restTicks = 300 + b.random.nextInt(600);
		b.yaw = b.oYaw = b.rand(-Mth.PI, Mth.PI);
		return b;
	}

	public Butterfly(ClientLevel level, double x, double y, double z, Kind kind) {
		super(level, x, y, z, kind == Kind.MOTH ? Species.MOTH : Species.BUTTERFLY);
		this.kind = kind;
		this.homeX = x;
		this.homeY = y;
		this.homeZ = z;
		this.wx = x;
		this.wy = y;
		this.wz = z;
		this.size = kind == Kind.MORPHO || kind == Kind.SWALLOWTAIL ? 1.2F : kind == Kind.MOTH ? 0.8F : 1.0F;
		this.anim = this.random.nextFloat() * 10.0F;
	}

	/** You've kept still a long time: flutter in front of your face for a moment, then settle on your head. */
	public void visitHead() {
		if (this.kind == Kind.MOTH || this.state == State.FLEE) {
			return;
		}
		this.headVisit = 1;
		this.state = State.FLUTTER;
		this.stateTicks = 0;
		this.flower = null;
	}

	public boolean visiting() {
		return this.headVisit > 0 || this.onHead;
	}

	private static boolean stillPlayer(Player p) {
		return p != null && Calm.stillTicks() > 5;
	}

	/** Fly over to something (a flower just planted, a light). */
	public void attractTo(double x, double y, double z) {
		this.homeX = x;
		this.homeY = y;
		this.homeZ = z;
		this.state = State.FLUTTER;
		this.stateTicks = 0;
	}

	@Override
	protected void think() {
		boolean moth = this.kind == Kind.MOTH;
		switch (this.state) {
			case FLUTTER -> {
				this.anim += moth ? 1.3F : 0.9F;
				if (this.headVisit > 0) {
					Player p = Minecraft.getInstance().player;
					if (!stillPlayer(p)) {
						this.headVisit = 0;
						this.startFlee();
						return;
					}
					this.headVisit++;
					double tx;
					double ty;
					double tz;
					if (this.headVisit < 100) {
						// First a little dance in front of your face, so you see it coming.
						Vec3 look = p.getLookAngle();
						tx = p.getX() + look.x * 1.2 + Mth.sin(this.headVisit * 0.15F) * 0.4;
						ty = p.getEyeY() + 0.1 + Mth.sin(this.headVisit * 0.2F) * 0.2;
						tz = p.getZ() + look.z * 1.2 + Mth.cos(this.headVisit * 0.15F) * 0.4;
					} else {
						tx = p.getX();
						ty = p.getEyeY() + 0.32;
						tz = p.getZ();
					}
					this.steerTo(tx, ty, tz, 0.07, 0.15);
					this.yd += Mth.sin(this.anim * 0.5F) * 0.008;
					this.faceVelocity(0.35F, 0.2F);
					this.moveFree(this.xd, this.yd, this.zd);
					if (this.headVisit >= 100 && Math.abs(this.x - tx) < 0.15 && Math.abs(this.z - tz) < 0.15 && Math.abs(this.y - ty) < 0.15) {
						this.headVisit = 0;
						this.onHead = true;
						this.state = State.REST;
						this.stateTicks = 0;
						this.restTicks = 400 + this.random.nextInt(600);
						this.xd = this.yd = this.zd = 0.0;
					} else if (this.headVisit > 400) {
						this.headVisit = 0;
					}
					return;
				}
				if (this.isThreatened(moth ? 1.6F : 3.2F)) {
					this.startFlee();
					return;
				}
				// Pick a new nearby point every so often; moths orbit their light closely.
				double dx = this.wx - this.x;
				double dy = this.wy - this.y;
				double dz = this.wz - this.z;
				if (dx * dx + dy * dy + dz * dz < 0.15 || this.random.nextInt(moth ? 12 : 30) == 0) {
					double r = moth ? 1.1 : 2.5;
					this.wx = this.homeX + rand((float) -r, (float) r);
					this.wy = this.homeY + rand(moth ? -0.6F : 0.3F, moth ? 0.8F : 1.8F);
					this.wz = this.homeZ + rand((float) -r, (float) r);
				}
				this.steerTo(this.wx, this.wy, this.wz, moth ? 0.12 : 0.07, 0.12);
				// The bobbing, jerky butterfly flight.
				this.yd += Mth.sin(this.anim * 0.5F) * 0.012;
				this.xd += (this.random.nextFloat() - 0.5F) * 0.02;
				this.zd += (this.random.nextFloat() - 0.5F) * 0.02;
				this.faceVelocity(0.35F, 0.2F);
				this.fly(false);
				if (!moth && this.stateTicks > (this.basking ? 30 : 80) && this.random.nextInt(this.basking ? 25 : 90) == 0) {
					this.tryLand();
				}
				this.calmVisit();
				if (!moth && Env.raining(this.level) && this.random.nextInt(60) == 0) {
					this.leave();
				}
				if (moth && Env.isDay(this.level)) {
					this.leave();
				}
			}
			case REST -> {
				if (this.onHead) {
					Player p = Minecraft.getInstance().player;
					this.anim += this.random.nextInt(40) == 0 ? 3.0F : 0.05F;
					if (!stillPlayer(p) || --this.restTicks <= 0) {
						// You moved (or it's had enough): off it goes.
						this.onHead = false;
						this.state = State.FLUTTER;
						this.stateTicks = 0;
						this.homeX = this.x;
						this.homeY = this.y;
						this.homeZ = this.z;
						this.yd = 0.08;
						return;
					}
					this.setPos(p.getX(), p.getEyeY() + 0.32, p.getZ());
					return;
				}
				this.xd = this.yd = this.zd = 0.0;
				this.pitch *= 0.8F;
				// Slowly fan the wings while resting.
				this.anim += this.random.nextInt(40) == 0 ? 3.0F : 0.05F;
				if (--this.restTicks <= 0 || this.isThreatened(2.6F) || !this.blockBelowOk()) {
					if (this.isThreatened(2.6F)) {
						this.startFlee();
					} else {
						this.state = State.FLUTTER;
						this.stateTicks = 0;
						this.yd = 0.05;
					}
				}
			}
			case FLEE -> {
				this.anim += 1.4F;
				Vec3 away = this.awayFromFear();
				this.steerDir(away.x + (this.random.nextFloat() - 0.5F), 0.7, away.z + (this.random.nextFloat() - 0.5F), 0.16, 0.2);
				this.faceVelocity(0.4F, 0.2F);
				this.fly(false);
				if (this.stateTicks > 40) {
					// Settle into a new home further away.
					this.homeX = this.x;
					this.homeY = this.y - 1.0;
					this.homeZ = this.z;
					this.state = State.FLUTTER;
					this.stateTicks = 0;
				}
			}
		}
	}

	private void startFlee() {
		this.state = State.FLEE;
		this.stateTicks = 0;
		this.yd = 0.1;
	}

	@Override
	protected void onScared(float strength) {
		if (strength > 0.3F) {
			this.startFlee();
		}
	}

	private boolean blockBelowOk() {
		return !this.blockAt(this.x, this.y - 0.05, this.z).isAir() || !this.blockAt(this.x, this.y, this.z).isAir();
	}

	/** Look for a flower (or any plant/leaf top) close by to settle on. */
	private void tryLand() {
		BlockPos base = BlockPos.containing(this.x, this.y, this.z);
		for (int i = 0; i < 10; i++) {
			BlockPos p = base.offset(this.random.nextInt(5) - 2, -this.random.nextInt(4), this.random.nextInt(5) - 2);
			var st = this.level.getBlockState(p);
			if (st.is(BlockTags.FLOWERS) && this.level.getBlockState(p.above()).isAir() && !dev.nature.client.Flowers.taken(p, this)) {
				// Perch on the bloom, near the top of the plant.
				this.landAt(p, p.getX() + 0.5, dev.nature.client.Flowers.bloomTop(this.level, p), p.getZ() + 0.5);
				return;
			}
		}
	}

	private void landAt(BlockPos flowerPos, double x, double y, double z) {
		this.flower = flowerPos;
		this.setPos(x, y, z);
		this.state = State.REST;
		this.stateTicks = 0;
		this.restTicks = 80 + this.random.nextInt(200);
		this.xd = this.yd = this.zd = 0.0;
	}

	/** When you keep still for a while, a butterfly may come and settle right beside you. */
	private void calmVisit() {
		Player p = Minecraft.getInstance().player;
		if (p == null || Calm.level() < 0.85F || this.kind == Kind.MOTH || this.random.nextInt(200) != 0) {
			return;
		}
		if (p.distanceToSqr(this.x, this.y, this.z) < 14 * 14) {
			this.homeX = p.getX() + rand(-1.2F, 1.2F);
			this.homeY = p.getY() + rand(0.2F, 1.5F);
			this.homeZ = p.getZ() + rand(-1.2F, 1.2F);
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float open;
		if (this.state == State.REST) {
			open = 1.45F - (0.5F + 0.5F * Mth.sin(a)) * 1.1F; // mostly closed upright, sometimes opened flat
		} else {
			open = 0.15F + (0.5F + 0.5F * Mth.sin(a)) * 1.25F;
		}
		float k = this.size;
		s.box(0.0F, 0.0F, 0.0F, 0.6F * k, 0.6F * k, 3.0F * k, this.kind.body);
		s.cube(0.0F, 0.15F * k, 1.7F * k, 0.75F * k, this.kind.body);
		s.box(0.35F * k, 0.6F * k, 2.4F * k, 0.2F * k, 0.2F * k, 1.4F * k, this.kind.body);
		s.box(-0.35F * k, 0.6F * k, 2.4F * k, 0.2F * k, 0.2F * k, 1.4F * k, this.kind.body);
		float wing = 3.4F * k;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.3F * k, 0.2F * k, 0.0F);
			s.rotateZ(side * open);
			s.rotateX(Mth.HALF_PI);
			s.plate(side * wing * 0.5F, 0.2F * k, wing, Sprites.get("wing_" + this.kind.sprite), 0xFFFFFFFF, side < 0, true);
			s.pop();
		}
	}
}
