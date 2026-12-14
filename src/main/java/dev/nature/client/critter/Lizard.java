package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A lizard basking on warm sand and stone: bobs its head, then darts off in quick bursts when you approach. */
public class Lizard extends Walker {
	private final int color;
	private boolean fleeing;
	private int dash;
	private int darts;
	private int bob;

	public Lizard(ClientLevel level, double x, double y, double z, boolean desert) {
		super(level, x, y, z, Species.LIZARD);
		this.color = desert ? 0xC8A060 : 0x6A8A4A;
		this.setSize(0.2F, 0.08F);
		this.stepHeight = 1.05; // scurries up blocks
	}

	@Override
	protected void think() {
		boolean blocked = this.physics();
		if (this.fleeing) {
			if (this.dash > 0) {
				this.dash--;
				this.anim += 2.2F;
				this.run(0.28);
				if (blocked) {
					this.yaw += rand(-1.6F, 1.6F);
				}
			} else if (this.darts <= 0) {
				this.fadeSpeed = 0.1F;
				this.leave();
			} else if (this.random.nextInt(8) == 0) {
				Vec3 away = this.awayFromFear();
				this.yaw = (float) Mth.atan2(away.x, away.z) + rand(-0.9F, 0.9F);
				this.dash = 6 + this.random.nextInt(8);
				this.darts--;
			}
			return;
		}
		if (this.isThreatened(4.5F)) {
			this.fleeing = true;
			this.darts = 2 + this.random.nextInt(2);
			Vec3 away = this.awayFromFear();
			this.yaw = (float) Mth.atan2(away.x, away.z);
			this.dash = 8;
			return;
		}
		if (this.bob > 0) {
			this.bob--;
		} else if (this.random.nextInt(100) == 0) {
			this.bob = 16;
		}
		if (this.random.nextInt(150) == 0) {
			this.yaw += rand(-1.0F, 1.0F);
		}
	}

	@Override
	protected void onScared(float strength) {
		if (!this.fleeing) {
			this.fleeing = true;
			this.darts = 2;
			this.dash = 8;
			this.yaw = (float) Mth.atan2(this.awayFromFear().x, this.awayFromFear().z);
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		float wiggle = this.dash > 0 ? Mth.sin(a) * 0.35F : 0.0F;
		int belly = dark(this.color, 1.2F);
		s.push();
		s.rotateY(wiggle * 0.3F);
		s.box(0.0F, 0.6F, 0.0F, 1.6F, 0.9F, 3.6F, this.color);
		s.box(0.0F, 0.35F, 0.0F, 1.4F, 0.3F, 3.2F, belly);
		// Head, bobbing.
		float bob = this.bob > 0 ? Math.abs(Mth.sin(this.bob * 0.8F)) * 0.6F : 0.0F;
		s.box(0.0F, 0.8F + bob, 2.6F, 1.3F, 0.8F, 1.8F, this.color);
		s.cube(0.6F, 1.0F + bob, 2.8F, 0.35F, 0x101010);
		s.cube(-0.6F, 1.0F + bob, 2.8F, 0.35F, 0x101010);
		// Tail.
		s.push();
		s.translate(0.0F, 0.55F, -1.8F);
		for (int i = 0; i < 5; i++) {
			s.rotateY(-wiggle * 0.5F);
			float w = 1.0F - i * 0.16F;
			s.box(0.0F, 0.0F, -0.6F, w, w * 0.6F, 1.2F, i % 2 == 0 ? this.color : dark(this.color, 0.85F));
			s.translate(0.0F, 0.0F, -1.15F);
		}
		s.pop();
		// Splayed legs.
		float l = Mth.sin(a) * 0.5F;
		s.box(1.1F, 0.3F, 1.2F + l, 0.9F, 0.3F, 0.4F, this.color);
		s.box(-1.1F, 0.3F, 1.2F - l, 0.9F, 0.3F, 0.4F, this.color);
		s.box(1.1F, 0.3F, -1.2F - l, 0.9F, 0.3F, 0.4F, this.color);
		s.box(-1.1F, 0.3F, -1.2F + l, 0.9F, 0.3F, 0.4F, this.color);
		s.pop();
	}
}
