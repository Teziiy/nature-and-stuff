package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * A cave glow worm: a tiny glowing larva on a cave ceiling, hanging a silk thread beaded with light.
 * Groups of them look like a starry sky. They dim when you come close and slowly brighten again.
 */
public class Glowworm extends Critter {
	private static final int GLOW = 0x6AD8F0;
	private static final Vector3f TMP = new Vector3f();

	private final float threadLen;
	private float bright = 1.0F;
	private float oBright = 1.0F;
	private final float sway;

	public Glowworm(ClientLevel level, BlockPos ceiling) {
		super(level, ceiling.getX() + 0.2 + level.getRandom().nextFloat() * 0.6, ceiling.getY() - 0.02, ceiling.getZ() + 0.2 + level.getRandom().nextFloat() * 0.6, Species.GLOWWORM);
		this.threadLen = 0.3F + this.random.nextFloat() * 0.7F;
		this.sway = this.random.nextFloat() * 10.0F;
		this.lifetime = 20 * 60 * 10;
		this.fadeSpeed = 0.04F;
	}

	@Override
	protected void think() {
		this.oBright = this.bright;
		float target = this.isThreatened(3.5F) ? 0.15F : 1.0F;
		this.bright += (target - this.bright) * (target < this.bright ? 0.15F : 0.01F);
		// Its ceiling block was mined away.
		if (this.level.getBlockState(BlockPos.containing(this.x, this.y + 0.1, this.z)).isAir()) {
			this.leave();
		}
	}

	@Override
	protected int lightAt(float pt) {
		return LightCoordsUtil.FULL_BRIGHT;
	}

	@Override
	protected void render(Shape s, float pt) {
		float b = Mth.lerp(pt, this.oBright, this.bright);
		int col = Shape.shadeColor(GLOW, 0.3F + 0.7F * b, 1.0F) & 0xFFFFFF;
		// Larva on the ceiling.
		s.box(0.0F, -0.3F, 0.0F, 0.6F, 0.5F, 1.6F, col);
		// The thread, beaded with droplets of light, swaying a little.
		Vector3f top = s.point(0.0F, -0.4F, 0.0F, TMP);
		float tx = top.x;
		float ty = top.y;
		float tz = top.z;
		float sw = Mth.sin(this.age * 0.03F + this.sway) * 0.03F;
		int segs = Mth.ceil(this.threadLen / 0.12F);
		Quaternionf face = new Quaternionf().rotateY((float) Math.atan2(-tx, -tz));
		for (int i = 0; i < segs; i++) {
			float y = ty - 0.06F - i * 0.12F;
			float x = tx + sw * i / segs;
			s.worldQuad(x, y, tz, face, 0.06F, Sprites.get("thread"), Shape.shadeColor(GLOW, 0.5F + 0.5F * b, 0.55F), LightCoordsUtil.FULL_BRIGHT, true);
			if (i % 2 == 1) {
				s.worldQuad(x, y, tz, face, 0.018F, Sprites.white(), Shape.shadeColor(GLOW, 0.6F + 0.4F * b, 1.0F), LightCoordsUtil.FULL_BRIGHT, false);
			}
		}
		Glow.draw(s, this.level, this.x, this.y - 0.2, this.z, GLOW, b * 0.6F, 1.6F, 7.0F);
	}
}
