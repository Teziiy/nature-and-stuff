package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** A hedgehog snuffling about at night; curls into a spiky ball when you come close, then trundles off. */
public class Hedgehog extends Walker {
	private int curled;
	private float curl;
	private float oCurl;
	private int pause;
	private boolean done;

	public Hedgehog(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.HEDGEHOG);
		this.setSize(0.3F, 0.25F);
		this.stepHeight = 0.6;
	}

	@Override
	protected void think() {
		this.oCurl = this.curl;
		this.physics();
		if (this.curled > 0) {
			this.curled--;
			this.curl = Math.min(1.0F, this.curl + 0.25F);
			if (this.isThreatened(2.5F)) {
				this.curled = Math.max(this.curled, 30); // stay balled up while you're right there
			}
			if (this.curled == 0) {
				this.done = true; // uncurl and trundle away from where you were
				this.yaw = (float) Mth.atan2(this.awayFromFear().x, this.awayFromFear().z);
			}
			return;
		}
		this.curl = Math.max(0.0F, this.curl - 0.08F);
		if (this.isThreatened(3.0F)) {
			this.curled = 60 + this.random.nextInt(60);
			this.xd = this.zd = 0.0;
			return;
		}
		if (this.pause > 0) {
			this.pause--;
			this.anim += 0.15F; // snuffling nose
			return;
		}
		this.anim += 0.7F;
		if (this.random.nextInt(this.done ? 40 : 15) == 0) {
			this.yaw += rand(-0.7F, 0.7F);
		}
		if (this.dangerAhead(0.5)) {
			this.yaw += Mth.PI * 0.6F;
		}
		this.run(this.done ? 0.05 : 0.025);
		if (!this.done && this.random.nextInt(50) == 0) {
			this.pause = 20 + this.random.nextInt(50);
		}
		if (this.done && this.stateTicks > 200 && this.random.nextInt(100) == 0) {
			this.fadeSpeed = 0.05F;
			this.leave();
		}
	}

	@Override
	protected void onScared(float strength) {
		this.curled = 60 + this.random.nextInt(60);
	}

	@Override
	protected void render(Shape s, float pt) {
		float c = Mth.lerp(pt, this.oCurl, this.curl);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		int spine = 0x5A4430;
		int tip = 0xC8B49A;
		if (c > 0.6F) {
			// Curled into a spiky ball.
			s.box(0.0F, 2.4F, 0.0F, 4.4F, 4.0F, 4.4F, spine);
			for (int i = 0; i < 18; i++) {
				s.push();
				s.translate(0.0F, 2.4F, 0.0F);
				s.rotateY(i * 2.4F);
				s.rotateX(-0.9F + (i % 6) * 0.35F);
				s.box(0.0F, 0.0F, 2.4F, 0.5F, 0.5F, 1.2F, i % 2 == 0 ? tip : spine);
				s.pop();
			}
			return;
		}
		// Body: a low dome of spines, pale face and snout, little feet.
		s.box(0.0F, 2.0F, -0.3F, 4.6F, 3.0F, 5.6F, spine);
		s.box(0.0F, 3.4F, -0.4F, 3.6F, 0.8F, 4.6F, dark(spine, 1.15F));
		for (int i = 0; i < 14; i++) {
			float zz = -2.6F + (i % 7) * 0.8F;
			float xx = (i < 7 ? -1.2F : 1.2F);
			s.push();
			s.translate(xx, 3.6F, zz);
			s.rotateX(-0.6F);
			s.box(0.0F, 0.0F, -0.5F, 0.4F, 0.4F, 1.4F, i % 3 == 0 ? tip : dark(spine, 0.85F));
			s.pop();
		}
		float sniff = Mth.sin(a * 1.6F) * 0.15F;
		s.box(0.0F, 1.6F, 2.8F, 2.6F, 2.0F, 1.8F, 0xB89A78);
		s.box(0.0F, 1.2F, 4.0F + sniff, 1.2F, 1.0F, 1.4F, 0xB89A78);
		s.cube(0.0F, 1.3F, 4.8F + sniff, 0.6F, 0x141010);
		s.cube(0.75F, 2.1F, 3.4F, 0.4F, 0x141010);
		s.cube(-0.75F, 2.1F, 3.4F, 0.4F, 0x141010);
		float leg = Mth.sin(a) * 0.4F;
		s.box(1.4F, 0.35F, 1.6F + leg, 0.6F, 0.7F, 0.6F, 0x8A6A50);
		s.box(-1.4F, 0.35F, 1.6F - leg, 0.6F, 0.7F, 0.6F, 0x8A6A50);
		s.box(1.4F, 0.35F, -1.8F - leg, 0.6F, 0.7F, 0.6F, 0x8A6A50);
		s.box(-1.4F, 0.35F, -1.8F + leg, 0.6F, 0.7F, 0.6F, 0x8A6A50);
	}
}
