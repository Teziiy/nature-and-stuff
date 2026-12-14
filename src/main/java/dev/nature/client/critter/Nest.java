package dev.nature.client.critter;

import dev.nature.client.Critters;
import dev.nature.client.Env;
import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A songbird's nest on a leafy branch beside the trunk: either a clutch of eggs with a parent sitting
 * on them, or a brood of chicks that crane up and gape whenever a parent flies in with food. The
 * chicks duck down out of sight when you come close, and the parent flits off.
 */
public class Nest extends Critter {
	private final BlockPos leaf;
	private final Bird.Kind kind;
	private final boolean eggs;
	private final int count;
	private final int eggColor;
	private Bird parent;
	/** 0 = heads down (hiding/sleeping), 1 = craned up, begging. */
	private float beg;
	private float oBeg;
	private int nextVisit;

	public Nest(ClientLevel level, BlockPos leaf, Bird.Kind kind) {
		this(level, leaf, kind, null);
	}

	/** eggs: force eggs (true) or chicks (false); null = whatever this spot has. */
	public Nest(ClientLevel level, BlockPos leaf, Bird.Kind kind, Boolean eggs) {
		super(level, leaf.getX() + 0.5, leaf.getY() + 1.0, leaf.getZ() + 0.5, Species.NEST);
		this.leaf = leaf;
		this.kind = kind;
		// What's in it is fixed for this spot, so the same nest looks the same when you come back.
		long h = leaf.asLong() * 0x9E3779B97F4A7C15L;
		this.eggs = eggs != null ? eggs : (h >>> 40 & 3) == 0;
		this.count = 2 + (int) (h >>> 44 & 3) % 3;
		this.eggColor = (h >>> 50 & 1) == 0 ? 0x8FD0D8 : 0xE2D8C0;
		this.yaw = this.oYaw = (h >>> 52 & 255) / 255.0F * Mth.TWO_PI;
		this.lifetime = 20 * 60 * 8;
		this.fadeSpeed = 0.05F;
		this.nextVisit = 100 + this.random.nextInt(300);
		this.setSize(0.5F, 0.25F);
	}

	public BlockPos leaf() {
		return this.leaf;
	}

	/** Put a parent on the nest straight away (sitting on the eggs, or feeding). */
	public void withParent() {
		Bird b = Bird.sitting(this.level, new Vec3(this.x, this.y + (this.eggs ? 0.12 : 0.18), this.z + (this.eggs ? 0.0 : 0.22)), this.kind);
		if (Critters.addReaction(b)) {
			this.parent = b;
		}
	}

	@Override
	protected void think() {
		this.oBeg = this.beg;
		if (!this.level.getBlockState(this.leaf).isSolidRender() && this.level.getBlockState(this.leaf).isAir()) {
			this.leave(); // the branch went
			return;
		}
		boolean scared = this.isThreatened(4.0F);
		boolean parentHere = this.parent != null && this.parent.isAlive() && this.parent.isSitting()
			&& this.parent.distanceTo(this.leaf.above()) < 1.0;
		if (this.parent != null && !this.parent.isAlive()) {
			this.parent = null;
		}
		float target;
		if (scared || this.eggs || !Env.isDay(this.level)) {
			target = 0.0F; // keep down and quiet
		} else if (parentHere) {
			target = 1.0F;
		} else {
			// Now and then one pops up hopefully.
			target = Mth.sin(this.age * 0.05F) > 0.92F ? 0.6F : 0.0F;
		}
		this.beg += (target - this.beg) * (target > this.beg ? 0.25F : 0.15F);
		this.anim += 0.9F;
		// Parents come back with food every so often while it's quiet.
		if (!scared && !parentHere && Env.isDay(this.level) && --this.nextVisit <= 0) {
			this.nextVisit = 400 + this.random.nextInt(600);
			if (this.parent == null || !this.parent.isAlive()) {
				double a = this.random.nextFloat() * Mth.TWO_PI;
				Bird b = new Bird(this.level, this.x + Mth.cos((float) a) * 9, this.y + 4, this.z + Mth.sin((float) a) * 9, this.kind);
				if (Critters.addReaction(b)) {
					b.flyTo(new Vec3(this.x, this.y + (this.eggs ? 0.12 : 0.18), this.z + (this.eggs ? 0.0 : 0.22)), 0.25);
					this.parent = b;
				}
			}
		}
	}

	@Override
	public void leave() {
		super.leave();
		if (this.parent != null && this.parent.isAlive() && this.parent.isSitting()) {
			this.parent.scare(this.x, this.y, this.z, 1.0F);
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		// The cup: a ring of woven twigs round a dark hollow, a few loose ends sticking out.
		s.box(0.0F, 0.4F, 0.0F, 6.0F, 0.8F, 6.0F, 0x4A3522);
		for (int i = 0; i < 12; i++) {
			s.push();
			s.rotateY(i * Mth.TWO_PI / 12.0F);
			s.box(0.0F, 1.3F + (i % 3) * 0.15F, 3.0F, 2.0F, 1.8F, 1.4F, i % 2 == 0 ? 0x7A5A38 : 0x6A4C30);
			s.pop();
		}
		for (int i = 0; i < 5; i++) {
			s.push();
			s.rotateY(i * 1.37F);
			s.translate(0.0F, 1.6F, 3.6F);
			s.rotateX(0.5F);
			s.box(0.0F, 0.0F, 0.6F, 0.3F, 0.3F, 2.2F, 0x8A6A44);
			s.pop();
		}
		if (this.eggs) {
			for (int i = 0; i < this.count; i++) {
				float a = i * Mth.TWO_PI / this.count + 0.4F;
				s.box(Mth.cos(a) * 1.1F, 1.3F, Mth.sin(a) * 1.1F, 1.3F, 1.6F, 1.3F, this.eggColor);
				if (this.eggColor != 0x8FD0D8) {
					s.cube(Mth.cos(a) * 1.1F + 0.3F, 1.6F, Mth.sin(a) * 1.1F + 0.66F, 0.35F, 0x6A5040); // speckle
				}
			}
			return;
		}
		// Chicks: fluffy grey bodies, and when begging, heads craned up with wide yellow gapes.
		float b = Mth.lerp(pt, this.oBeg, this.beg);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		for (int i = 0; i < this.count; i++) {
			float ang = i * Mth.TWO_PI / this.count;
			s.push();
			s.rotateY(ang); // each chick faces outwards over the rim
			s.translate(0.0F, 1.2F, 1.1F);
			s.box(0.0F, 0.6F, 0.0F, 2.0F, 1.4F, 2.0F, 0x9A8C84);
			float lift = b * (1.6F + 0.3F * Mth.sin(a * 0.7F + i * 2.1F));
			float sway = b * 0.25F * Mth.sin(a * 0.5F + i);
			s.translate(0.0F, 1.3F + lift, 0.0F);
			s.rotateZ(sway);
			s.box(0.0F, 0.0F, 0.0F, 1.0F, 1.2F + lift * 0.4F, 1.0F, 0xB8A49A); // stretched neck
			s.translate(0.0F, 0.8F + lift * 0.2F, 0.0F);
			s.cube(0.0F, 0.0F, 0.0F, 1.5F, 0xA89488);
			s.cube(0.55F, 0.2F, 0.35F, 0.35F, 0x151515);
			s.cube(-0.55F, 0.2F, 0.35F, 0.35F, 0x151515);
			// Beak: closed when down, a wide yellow gape when begging.
			float open = b * 0.9F;
			s.box(0.0F, 0.15F + open * 0.5F, 0.95F, 1.0F, 0.3F, 0.7F, 0xF2C230);
			s.box(0.0F, -0.15F - open * 0.3F, 0.95F, 1.0F, 0.3F, 0.7F, 0xF2C230);
			if (open > 0.2F) {
				s.box(0.0F, open * 0.1F, 0.9F, 0.7F, open * 0.6F, 0.5F, 0xD83A20);
			}
			s.pop();
		}
	}
}
