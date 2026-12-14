package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/**
 * An ant trail: a little nest mound and a line of ants marching to a spot a few blocks off and back,
 * some carrying crumbs home. Stepping on the trail scatters them for a moment.
 */
public class Ants extends Critter {
	private static final int ANTS = 12;
	private final float[] path; // x,y,z offsets of the trail's waypoints, in blocks
	private final int points;
	private final float length;
	private final float[] seg;
	private int scatter;

	public Ants(ClientLevel level, double x, double y, double z, double[][] waypoints) {
		super(level, x, y, z, Species.ANTS);
		this.points = waypoints.length;
		this.path = new float[this.points * 3];
		this.seg = new float[this.points];
		float total = 0.0F;
		for (int i = 0; i < this.points; i++) {
			this.path[i * 3] = (float) (waypoints[i][0] - x);
			this.path[i * 3 + 1] = (float) (waypoints[i][1] - y);
			this.path[i * 3 + 2] = (float) (waypoints[i][2] - z);
			if (i > 0) {
				float dx = this.path[i * 3] - this.path[i * 3 - 3];
				float dz = this.path[i * 3 + 2] - this.path[i * 3 - 1];
				total += (float) Math.sqrt(dx * dx + dz * dz);
			}
			this.seg[i] = total;
		}
		this.length = Math.max(0.5F, total);
		this.yaw = this.oYaw = 0.0F;
		this.setSize(0.5F, 0.1F);
		this.lifetime = 20 * 60 * 5;
	}

	@Override
	protected void think() {
		this.yaw = 0.0F;
		this.anim += 1.0F;
		if (this.scatter > 0) {
			this.scatter--;
		}
		if (this.isThreatened(1.2F)) {
			this.scatter = 60;
		}
	}

	@Override
	protected void onScared(float strength) {
		this.scatter = 60;
	}

	/** Point along the path at distance d (blocks) from the nest: x, y, z, heading. */
	private void at(float d, float[] out) {
		int i = 1;
		while (i < this.points - 1 && this.seg[i] < d) {
			i++;
		}
		float s0 = this.seg[i - 1];
		float span = Math.max(0.001F, this.seg[i] - s0);
		float t = Math.clamp((d - s0) / span, 0.0F, 1.0F);
		float x0 = this.path[i * 3 - 3], y0 = this.path[i * 3 - 2], z0 = this.path[i * 3 - 1];
		float x1 = this.path[i * 3], y1 = this.path[i * 3 + 1], z1 = this.path[i * 3 + 2];
		out[0] = Mth.lerp(t, x0, x1);
		out[1] = Math.max(y0, y1);
		out[2] = Mth.lerp(t, z0, z1);
		out[3] = (float) Mth.atan2(x1 - x0, z1 - z0);
	}

	private final float[] p = new float[4];

	@Override
	protected void render(Shape s, float pt) {
		float f = 16.0F / (float) dev.nature.client.NatureConfig.size; // blocks -> model pixels
		// The nest: a little heap of grains with a hole.
		s.box(0.0F, 0.4F, 0.0F, 4.0F, 0.8F, 4.0F, 0x7A5A3A);
		s.box(0.0F, 0.9F, 0.0F, 2.4F, 0.5F, 2.4F, 0x8A6A48);
		s.box(0.0F, 1.16F, 0.0F, 0.8F, 0.05F, 0.8F, 0x1A120A);
		float time = Mth.lerp(pt, this.oAnim, this.anim);
		float sc = this.scatter / 60.0F;
		for (int i = 0; i < ANTS; i++) {
			// Each ant does a round trip; outbound on one side of the trail, homebound on the other.
			float loop = this.length * 2.0F;
			float d = ((time * 0.012F + i * loop / ANTS) % loop + loop) % loop;
			boolean home = d > this.length;
			float along = home ? loop - d : d;
			this.at(along, this.p);
			float heading = this.p[3] + (home ? Mth.PI : 0.0F);
			float side = home ? 0.06F : -0.06F;
			float ax = this.p[0] + Mth.cos(this.p[3]) * side;
			float az = this.p[2] - Mth.sin(this.p[3]) * side;
			if (sc > 0.0F) {
				// Scattered: each runs off in its own direction for a bit.
				float dir = i * 2.39996F;
				ax += Mth.sin(dir) * sc * 0.6F;
				az += Mth.cos(dir) * sc * 0.6F;
				heading = dir;
			}
			float wobble = Mth.sin(time * 0.9F + i) * 0.15F;
			s.push();
			s.translate(ax * f, this.p[1] * f + 0.2F, az * f);
			s.rotateY(heading + wobble);
			s.box(0.0F, 0.15F, 0.35F, 0.28F, 0.28F, 0.28F, 0x1A1210);
			s.box(0.0F, 0.15F, 0.0F, 0.18F, 0.2F, 0.3F, 0x1A1210);
			s.box(0.0F, 0.18F, -0.4F, 0.36F, 0.34F, 0.5F, 0x221614);
			if (home && i % 3 == 0) {
				s.cube(0.0F, 0.35F, 0.6F, 0.4F, i % 2 == 0 ? 0xE8D8A8 : 0x6A9A3A); // crumb or leaf bit
			}
			s.pop();
		}
	}
}
