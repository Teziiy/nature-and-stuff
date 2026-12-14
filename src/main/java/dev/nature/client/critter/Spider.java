package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A little spider that lowers itself on a silk thread from leaves or a broken web, hangs, then climbs back. */
public class Spider extends Critter {
	private static final Vector3f TMP = new Vector3f();
	private final double anchorY;
	private final double drop;
	private int hang;
	private boolean climbing;

	public Spider(ClientLevel level, double x, double anchorY, double z) {
		super(level, x, anchorY - 0.1, z, Species.SPIDER);
		this.anchorY = anchorY;
		this.drop = 1.2 + this.random.nextDouble() * 1.8;
		this.hang = 60 + this.random.nextInt(100);
	}

	@Override
	protected void think() {
		this.anim += 0.15F;
		if (!this.climbing) {
			double floor = this.anchorY - this.drop;
			if (this.y > floor && !this.isSolid(this.x, this.y - 0.15, this.z)) {
				this.setPos(this.x, Math.max(floor, this.y - 0.07), this.z);
			} else if (--this.hang <= 0 || this.isThreatened(1.0F)) {
				this.climbing = true;
			}
			this.yaw += 0.02F * Mth.sin(this.anim * 0.3F);
		} else {
			this.setPos(this.x, this.y + 0.04, this.z);
			if (this.y >= this.anchorY - 0.12) {
				this.fadeSpeed = 0.2F;
				this.leave();
			}
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		int body = 0x2A221C;
		s.cube(0.0F, 0.0F, 0.0F, 1.6F, body);
		s.cube(0.0F, 0.6F, 0.0F, 1.1F, 0x3A2E24);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		for (int side = -1; side <= 1; side += 2) {
			for (int leg = 0; leg < 4; leg++) {
				s.push();
				s.translate(side * 0.7F, 0.4F, 0.6F - leg * 0.4F);
				s.rotateY(side * (0.4F - leg * 0.3F));
				s.rotateZ(side * (0.6F + Mth.sin(a + leg) * 0.15F));
				s.box(side * 0.9F, 0.0F, 0.0F, 1.8F, 0.18F, 0.18F, 0x1A1410);
				s.pop();
			}
		}
		// The thread up to where it hangs from.
		Vector3f top = s.point(0.0F, 0.9F, 0.0F, TMP);
		float len = (float) (this.anchorY - Mth.lerp(pt, this.yo, this.y));
		int segs = Math.max(1, Mth.ceil(len / 0.12F));
		Quaternionf face = new Quaternionf().rotateY((float) Math.atan2(-top.x, -top.z));
		for (int i = 0; i < segs; i++) {
			s.worldQuad(top.x, top.y + 0.06F + i * 0.12F, top.z, face, 0.06F, Sprites.get("thread"), 0xB0FFFFFF, s.light(), true);
		}
	}
}
