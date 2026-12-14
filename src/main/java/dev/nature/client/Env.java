package dev.nature.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Time of day, weather and biome checks used to decide what lives where. */
public final class Env {
	private Env() {}

	public static long dayTime(Level level) {
		return Math.floorMod(level.getOverworldClockTime(), 24000L);
	}

	public static boolean isDay(Level level) {
		return level.isBrightOutside();
	}

	public static boolean isNight(Level level) {
		long t = dayTime(level);
		return t > 13000L && t < 23000L;
	}

	/** Around sunrise: the dawn chorus. */
	public static boolean isDawn(Level level) {
		long t = dayTime(level);
		return t > 22800L || t < 1800L;
	}

	/** Dusk: bats come out. */
	public static boolean isDusk(Level level) {
		long t = dayTime(level);
		return t > 11800L && t < 14500L;
	}

	public static boolean raining(Level level) {
		return NatureConfig.weather && level.getRainLevel(1.0F) > 0.25F;
	}

	public static boolean rainingAt(Level level, BlockPos pos) {
		return NatureConfig.weather && level.isRainingAt(pos);
	}

	public static Holder<Biome> biome(Level level, BlockPos pos) {
		return level.getBiome(pos);
	}

	@SafeVarargs
	public static boolean is(Holder<Biome> b, ResourceKey<Biome>... keys) {
		for (ResourceKey<Biome> k : keys) {
			if (b.is(k)) {
				return true;
			}
		}
		return false;
	}

	public static boolean snowy(Holder<Biome> b) {
		return is(b, Biomes.SNOWY_PLAINS, Biomes.ICE_SPIKES, Biomes.SNOWY_TAIGA, Biomes.SNOWY_SLOPES, Biomes.GROVE,
			Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_BEACH, Biomes.FROZEN_RIVER, Biomes.FROZEN_OCEAN);
	}

	public static boolean dry(Holder<Biome> b) {
		return is(b, Biomes.DESERT) || b.is(BiomeTags.IS_BADLANDS) || b.is(BiomeTags.IS_SAVANNA);
	}

	public static boolean wet(Holder<Biome> b) {
		return is(b, Biomes.SWAMP, Biomes.MANGROVE_SWAMP);
	}

	public static boolean wooded(Holder<Biome> b) {
		return b.is(BiomeTags.IS_FOREST) || b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_JUNGLE)
			|| is(b, Biomes.DARK_FOREST, Biomes.PALE_GARDEN, Biomes.SWAMP, Biomes.MANGROVE_SWAMP, Biomes.CHERRY_GROVE, Biomes.WINDSWEPT_FOREST, Biomes.DAPPLED_FOREST);
	}

	public static boolean grassy(Holder<Biome> b) {
		return is(b, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.CHERRY_GROVE)
			|| b.is(BiomeTags.IS_SAVANNA);
	}

	public static boolean overworld(Level level) {
		return level.dimension() == Level.OVERWORLD;
	}
}
