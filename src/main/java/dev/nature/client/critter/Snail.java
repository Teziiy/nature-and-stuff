package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A snail creeping along in the wet, leaving a faint shiny trail; it pulls into its shell if you come close. */
public class Snail extends Walker {
	private static final Quaternionf FLAT = new Quaternionf().rotateX(-Mth.HALF_PI);
	private static final int TRAIL = 24;
	private final double[] tx = new double[TRAIL];
	private final double[] ty = new double[TRAIL];
	private final double[] tz = new double[TRAIL];
	private int trailCount;
	private int trailHead;
	private final int shell;
	private int hiding;
	private float hide;
	private float oHide;
	private final Vector3f v = new Vector3f();

	public Snail(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.SNAIL);
		this.shell = switch (this.random.nextInt(3)) {
			case 0 -> 0x9A6A3A;
			case 1 -> 0xC8A050;
			default -> 0x7A5A44;
		};
		this.stepHeight = 0.0;
		this.setSize(0.15F, 0.12F);
		this.lifetime = 20 * 60 * 3;
	}

	@Override
	protected void think() {
		this.oHide = this.hide;
		this.physics();
		if (this.isThreatened(1.6F)) {
			this.hiding = 80 + this.random.nextInt(60);
		}
		if (this.hiding > 0) {
			this.hiding--;
			this.hide = Math.min(1.0F, this.hide + 0.2F);
			this.xd = this.zd = 0.0;
			return;
		}
		this.hide = Math.max(0.0F, this.hide - 0.04F);
		if (this.hide > 0.0F) {
			return;
		}
		this.anim += 0.25F;
		if (this.random.nextInt(40) == 0) {
			this.yaw += rand(-0.5F, 0.5F);
		}
		if (this.dangerAhead(0.3) || this.isSolid(this.x + Mth.sin(this.yaw) * 0.2, this.y + 0.1, this.z + Mth.cos(this.yaw) * 0.2)) {
			this.yaw += Mth.HALF_PI;
		}
		this.run(0.006);
		// Lay down the trail every so often.
		if (this.age % 12 == 0 && this.grounded) {
			this.tx[this.trailHead] = this.x;
			this.ty[this.trailHead] = this.y;
			this.tz[this.trailHead] = this.z;
			this.trailHead = (this.trailHead + 1) % TRAIL;
			this.trailCount = Math.min(TRAIL, this.trailCount + 1);
		}
	}

	@Override
	protected void onScared(float strength) {
		this.hiding = 80 + this.random.nextInt(60);
	}

	@Override
	protected void render(Shape s, float pt) {
		// The shiny trail, in world space behind it.
		Vector3f o = s.point(0.0F, 0.0F, 0.0F, this.v);
		float ox = o.x;
		float oy = o.y;
		float oz = o.z;
		for (int i = 0; i < this.trailCount; i++) {
			int idx = Math.floorMod(this.trailHead - 1 - i, TRAIL);
			float fade = 1.0F - i / (float) TRAIL;
			int argb = Shape.shadeColor(0xD8E0EA, 1.0F, 0.28F * fade);
			s.worldQuad(ox + (float) (this.tx[idx] - this.x), oy + (float) (this.ty[idx] - this.y) + 0.005F, oz + (float) (this.tz[idx] - this.z),
				FLAT, 0.06F, Sprites.get("pool"), argb, s.light(), true);
		}
		float h = Mth.lerp(pt, this.oHide, this.hide);
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		// Body (slides back into the shell when hiding), eye stalks.
		float out = 1.0F - h;
		if (out > 0.05F) {
			float stretch = 1.0F + Mth.sin(a) * 0.06F;
			s.box(0.0F, 0.35F, 0.6F * out, 1.2F, 0.7F, 4.4F * out * stretch, 0x8A8478);
			s.box(0.0F, 0.6F, 2.4F * out, 1.0F, 0.9F, 1.0F * out, 0x8A8478);
			for (int side = -1; side <= 1; side += 2) {
				s.push();
				s.translate(side * 0.3F, 1.0F, 2.6F * out);
				s.rotateX(-0.6F);
				s.rotateZ(side * 0.3F);
				s.box(0.0F, 0.6F * out, 0.0F, 0.2F, 1.2F * out, 0.2F, 0x7A7468);
				s.cube(0.0F, 1.25F * out, 0.0F, 0.3F, 0x2A2622);
				s.pop();
			}
		}
		// Spiral shell: stacked, shrinking rings, with a darker band.
		s.box(0.0F, 1.6F, -0.4F, 1.4F, 2.4F, 2.4F, this.shell);
		s.box(0.0F, 1.7F, -0.4F, 1.5F, 1.8F, 1.8F, dark(this.shell, 0.75F));
		s.box(0.0F, 1.8F, -0.4F, 1.6F, 1.1F, 1.1F, dark(this.shell, 1.15F));
		s.box(0.0F, 1.85F, -0.4F, 1.7F, 0.5F, 0.5F, dark(this.shell, 0.6F));
	}
}
