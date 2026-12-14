package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

/**
 * A will-o'-the-wisp: a faint, flickering mote of pale green-blue light drifting low over swamp water at
 * night. It keeps its distance, fading and sliding away if you come close.
 */
public class Wisp extends Flyer {
	private static final int GLOW = 0xA8F0D0;
	private double hx;
	private double hy;
	private double hz;
	private float bright;
	private float oBright;
	private final float phase;

	public Wisp(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.WISP);
		this.hx = x;
		this.hy = y;
		this.hz = z;
		this.phase = this.random.nextFloat() * 100.0F;
		this.setSize(0.1F, 0.1F);
	}

	@Override
	protected void think() {
		this.oBright = this.bright;
		boolean near = this.isThreatened(6.0F);
		float target = near ? 0.15F : 0.55F + 0.35F * Mth.sin((this.age + this.phase) * 0.07F) * Mth.sin((this.age + this.phase) * 0.023F);
		this.bright += (target - this.bright) * 0.08F;
		if (near && this.random.nextInt(10) == 0) {
			this.hx = this.x + this.awayFromFear().x * 4;
			this.hz = this.z + this.awayFromFear().z * 4;
		} else if (this.random.nextInt(80) == 0) {
			this.hx += rand(-2, 2);
			this.hz += rand(-2, 2);
		}
		double bob = Mth.sin((this.age + this.phase) * 0.05F) * 0.15;
		this.steerTo(this.hx, this.hy + bob, this.hz, near ? 0.06 : 0.015, 0.05);
		this.fly(true);
	}

	@Override
	protected int lightAt(float pt) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	protected void render(Shape s, float pt) {
		float b = Mth.lerp(pt, this.oBright, this.bright) * this.appear;
		s.cube(0.0F, 0.0F, 0.0F, 0.6F, Shape.shadeColor(0xE8FFF4, 0.4F + 0.6F * b, 1.0F) & 0xFFFFFF);
		Glow.draw(s, this.level, this.x, this.y, this.z, GLOW, b * 0.7F, 1.4F, 4.0F);
	}
}
