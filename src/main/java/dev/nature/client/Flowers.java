package dev.nature.client;

import dev.nature.client.critter.Bee;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Critter;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Flowers that butterflies and bees settle on: one critter per flower, never two on the same bloom. */
public final class Flowers {
	private Flowers() {}

	public static boolean isFlower(BlockState st) {
		return st.is(BlockTags.FLOWERS);
	}

	/** Crops in flower that bees visit: potatoes at full growth, flowering melon and pumpkin vines, berry bushes. */
	public static boolean isBloomingCrop(BlockState st) {
		if (st.is(net.minecraft.world.level.block.Blocks.POTATOES) && st.getBlock() instanceof net.minecraft.world.level.block.CropBlock crop) {
			return crop.isMaxAge(st);
		}
		if (st.is(net.minecraft.world.level.block.Blocks.MELON_STEM) || st.is(net.minecraft.world.level.block.Blocks.PUMPKIN_STEM)) {
			return st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_7) >= 5;
		}
		if (st.is(net.minecraft.world.level.block.Blocks.SWEET_BERRY_BUSH)) {
			return st.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AGE_3) == 2;
		}
		return false;
	}

	/** Anything a bee will land on. */
	public static boolean forBees(BlockState st) {
		return isFlower(st) || isBloomingCrop(st);
	}

	/** True if a butterfly or bee is already on this flower, or on its way to it. */
	public static boolean taken(BlockPos pos, Critter self) {
		for (Critter c : Critters.of(Species.BUTTERFLY)) {
			if (c != self && c instanceof Butterfly b && pos.equals(b.flower())) {
				return true;
			}
		}
		for (Critter c : Critters.of(Species.BEE)) {
			if (c != self && c instanceof Bee b && pos.equals(b.flower())) {
				return true;
			}
		}
		return false;
	}

	/** Height of the bloom: where something sitting on the flower rests. */
	public static double bloomTop(Level level, BlockPos p) {
		BlockState st = level.getBlockState(p);
		double h = st.getShape(level, p).isEmpty() ? 0.6 : st.getShape(level, p).max(Direction.Axis.Y);
		return p.getY() + Math.max(0.5, h);
	}

	/** Free flowers (open sky above) within r blocks of centre. */
	public static List<BlockPos> freeAround(Level level, BlockPos center, int r) {
		List<BlockPos> out = new ArrayList<>();
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				for (int dy = -2; dy <= 2; dy++) {
					BlockPos p = center.offset(dx, dy, dz);
					if (forBees(level.getBlockState(p)) && level.getBlockState(p.above()).isAir() && !taken(p, null)) {
						out.add(p);
					}
				}
			}
		}
		return out;
	}
}
