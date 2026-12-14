package dev.nature.client.critter;

import dev.nature.client.NatureConfig;
import dev.nature.client.render.Shape;
import dev.nature.client.render.Sprites;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The soft light glowing critters cast: a halo around the critter and faint pools of light on the
 * nearest floor and walls, so the ground under a swarm of fireflies picks up their colour. Not real
 * block light (that would mean rebuilding chunks), but it reads as light and costs almost nothing.
 */
public final class Glow {
	private static final Quaternionf FLOOR = new Quaternionf().rotateX(-Mth.HALF_PI);
	private static final Quaternionf[] WALLS = {
		new Quaternionf(), new Quaternionf().rotateY(Mth.PI), new Quaternionf().rotateY(Mth.HALF_PI), new Quaternionf().rotateY(-Mth.HALF_PI)
	};
	private static final Direction[] WALL_DIRS = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
	private static final Quaternionf q = new Quaternionf();
	private static final Vector3f v = new Vector3f();

	private Glow() {}

	/**
	 * Draw the halo at the shape's origin and pools on nearby surfaces.
	 * @param wx world position of the light (for finding surfaces)
	 * @param brightness 0..1 current brightness
	 * @param reach how far (blocks) the light falls
	 */
	public static void draw(Shape s, ClientLevel level, double wx, double wy, double wz, int rgb, float brightness, float reach, float haloSize) {
		if (brightness <= 0.01F) {
			return;
		}
		float strength = (float) NatureConfig.glowStrength;
		s.billboard(0.0F, 0.0F, 0.0F, haloSize, Sprites.get("glow"), Shape.shadeColor(rgb, 1.0F, 0.55F * brightness * Math.min(1.0F, strength)), LightCoordsUtil.FULL_BRIGHT);
		if (!NatureConfig.glowLight || strength <= 0.0F) {
			return;
		}
		Vector3f origin = s.point(0.0F, 0.0F, 0.0F, v);
		float ox = origin.x;
		float oy = origin.y;
		float oz = origin.z;
		// Floor below.
		BlockPos.MutableBlockPos m = BlockPos.containing(wx, wy, wz).mutable();
		for (int i = 0; i < Mth.ceil(reach) + 1; i++) {
			BlockPos below = m.below();
			var st = level.getBlockState(below);
			if (!st.getCollisionShape(level, below).isEmpty() || !st.getFluidState().isEmpty()) {
				double top = below.getY() + (st.getFluidState().isEmpty() ? st.getCollisionShape(level, below).max(Direction.Axis.Y) : st.getFluidState().getHeight(level, below));
				double h = wy - top;
				if (h >= 0.0 && h < reach) {
					float fall = 1.0F - (float) (h / reach);
					float size = 0.5F + (float) h * 0.6F;
					int argb = Shape.shadeColor(rgb, 1.0F, 0.22F * brightness * fall * fall * strength);
					s.worldQuad(ox, oy - (float) h + 0.01F, oz, FLOOR, size, Sprites.get("pool"), argb, LightCoordsUtil.FULL_BRIGHT, true);
				}
				break;
			}
			m.move(0, -1, 0);
		}
		// Walls beside it.
		BlockPos at = BlockPos.containing(wx, wy, wz);
		for (int i = 0; i < 4; i++) {
			Direction d = WALL_DIRS[i];
			BlockPos side = at.relative(d);
			var st = level.getBlockState(side);
			if (!st.isSolidRender()) {
				continue;
			}
			// Distance from the light to that wall face.
			double face = switch (d) {
				case NORTH -> wz - side.getZ() - 1.0;
				case SOUTH -> side.getZ() - wz;
				case WEST -> wx - side.getX() - 1.0;
				default -> side.getX() - wx;
			};
			if (face < 0.0 || face > reach * 0.8) {
				continue;
			}
			float fall = 1.0F - (float) (face / (reach * 0.8));
			float size = 0.4F + (float) face * 0.6F;
			int argb = Shape.shadeColor(rgb, 1.0F, 0.18F * brightness * fall * fall * strength);
			float px = ox + (float) (d.getStepX() * (face - 0.01));
			float pz = oz + (float) (d.getStepZ() * (face - 0.01));
			// Quad faces back towards the light.
			q.set(WALLS[i]);
			s.worldQuad(px, oy, pz, q, size, Sprites.get("pool"), argb, LightCoordsUtil.FULL_BRIGHT, true);
		}
	}
}
