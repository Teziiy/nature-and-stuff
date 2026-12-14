package dev.nature.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Finding spots for critters: perches, ground, water, leaves. */
public final class Places {
	private Places() {}

	public enum Perch {
		/** Tops of leaves and fence posts (songbirds, owls). */
		TREE_OR_FENCE,
		/** Open ground with grass (hopping birds, starlings). */
		GROUND,
		/** Farmland and crops (crows). */
		FARM,
		/** Sand and gravel (gulls on the beach). */
		SAND
	}

	/** Top solid/leaf block at (x, z) and the block there, from the heightmap. */
	public static int top(Level level, int x, int z, boolean leaves) {
		return level.getHeight(leaves ? Heightmap.Types.MOTION_BLOCKING : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
	}

	/**
	 * A random perch within radius of (cx, cz) and at least minDist from (ax, az). Returns the point the
	 * bird's feet stand on, or null.
	 */
	public static Vec3 perch(Level level, RandomSource random, double cx, double cz, double radius, double ax, double az, double minDist, Perch kind) {
		for (int i = 0; i < 14; i++) {
			int x = (int) Math.floor(cx + (random.nextDouble() * 2 - 1) * radius);
			int z = (int) Math.floor(cz + (random.nextDouble() * 2 - 1) * radius);
			double ddx = x + 0.5 - ax;
			double ddz = z + 0.5 - az;
			if (ddx * ddx + ddz * ddz < minDist * minDist) {
				continue;
			}
			int y = top(level, x, z, kind == Perch.TREE_OR_FENCE);
			BlockPos below = new BlockPos(x, y - 1, z);
			BlockState st = level.getBlockState(below);
			if (!level.getBlockState(below.above()).isAir() && !level.getBlockState(below.above()).canBeReplaced()) {
				continue;
			}
			double fx = x + 0.3 + random.nextDouble() * 0.4;
			double fz = z + 0.3 + random.nextDouble() * 0.4;
			switch (kind) {
				case TREE_OR_FENCE -> {
					if (st.is(BlockTags.LEAVES)) {
						// Prefer the lowest open leaf top in this column (side branches, near eye
						// level) over the top of the canopy, where nobody would ever see the bird.
						int ground = top(level, x, z, false);
						int best = y;
						for (int yy = y - 2; yy >= ground; yy--) {
							BlockPos lp = new BlockPos(x, yy, z);
							if (level.getBlockState(lp).is(BlockTags.LEAVES) && level.getBlockState(lp.above()).isAir()) {
								best = yy + 1;
							}
						}
						if (best != y || random.nextInt(4) == 0) {
							return new Vec3(fx, best, fz);
						}
						continue;
					}
					if (st.is(BlockTags.FENCES) || st.is(BlockTags.WALLS)) {
						return new Vec3(x + 0.5, y - 1 + 1.5, z + 0.5);
					}
				}
				case GROUND -> {
					if (st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.DIRT) || st.is(Blocks.COARSE_DIRT) || st.is(Blocks.PODZOL) || st.is(Blocks.DIRT_PATH)) {
						return new Vec3(fx, y, fz);
					}
				}
				case FARM -> {
					// Crops sit on farmland: stand on top of the crop block's farmland level, between plants.
					BlockState at = level.getBlockState(below.above());
					if (st.is(Blocks.FARMLAND) || at.is(BlockTags.CROPS)) {
						return new Vec3(fx, st.is(Blocks.FARMLAND) ? y - 0.0625 : y, fz);
					}
					BlockPos c = new BlockPos(x, y - 1, z);
					if (level.getBlockState(c).is(BlockTags.CROPS)) {
						return new Vec3(fx, y - 1 - 0.0625, fz);
					}
				}
				case SAND -> {
					if (st.is(BlockTags.SAND) || st.is(Blocks.GRAVEL)) {
						return new Vec3(fx, y, fz);
					}
				}
			}
		}
		return null;
	}

	/** Leaf blocks with at least one open side near pos (where birds can burst out). */
	public static List<BlockPos> leavesAround(Level level, BlockPos pos, int radius, int up) {
		List<BlockPos> out = new ArrayList<>();
		BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
		for (int dy = -1; dy <= up; dy++) {
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					m.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
					if (level.getBlockState(m).is(BlockTags.LEAVES) && level.getBlockState(m.above()).isAir()) {
						out.add(m.immutable());
					}
				}
			}
		}
		return out;
	}

	/** Is there a tree (log with leaves above) within radius? Returns a log position or null. */
	public static BlockPos logNear(Level level, BlockPos pos, int radius, RandomSource random) {
		for (int i = 0; i < 20; i++) {
			int x = pos.getX() + random.nextInt(radius * 2 + 1) - radius;
			int z = pos.getZ() + random.nextInt(radius * 2 + 1) - radius;
			int ground = top(level, x, z, false);
			BlockPos log = new BlockPos(x, ground, z);
			// MOTION_BLOCKING_NO_LEAVES stops on top of the trunk; walk down to a log with air beside it.
			for (int d = 1; d < 12; d++) {
				BlockPos p = log.below(d);
				if (level.getBlockState(p).is(BlockTags.LOGS)) {
					BlockPos under = p.below();
					if (!level.getBlockState(under).is(BlockTags.LOGS)) {
						return p; // bottom log
					}
				} else if (d > 1) {
					break;
				}
			}
		}
		return null;
	}

	public static boolean water(Level level, BlockPos pos) {
		return level.getFluidState(pos).is(FluidTags.WATER);
	}

	/** Water surface block near (x, z): the top water block whose block above is air, or null. */
	public static BlockPos waterSurface(Level level, int x, int z) {
		int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		BlockPos p = new BlockPos(x, y, z);
		if (level.getFluidState(p).is(FluidTags.WATER) && level.getBlockState(p.above()).isAir()) {
			return p;
		}
		return null;
	}

	/** Depth of water below a surface block (1 = one block deep). */
	public static int waterDepth(Level level, BlockPos surface) {
		int d = 0;
		BlockPos.MutableBlockPos m = surface.mutable();
		while (d < 8 && level.getFluidState(m).is(FluidTags.WATER)) {
			d++;
			m.move(0, -1, 0);
		}
		return d;
	}
}
