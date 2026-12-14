package dev.nature.client;

import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Fish;
import dev.nature.client.critter.Squirrel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Which kind of bird, butterfly or fish lives where. */
public final class Wildlife {
	private Wildlife() {}

	private static <T> T pick(RandomSource r, T[] options) {
		return options[r.nextInt(options.length)];
	}

	public static Bird.Kind songbird(Level level, BlockPos pos, RandomSource r) {
		Holder<Biome> b = level.getBiome(pos);
		if (Env.snowy(b)) {
			return r.nextInt(4) == 0 ? Bird.Kind.BLUE_JAY : Bird.Kind.SNOW_BUNTING;
		}
		if (b.is(BiomeTags.IS_JUNGLE)) {
			return r.nextInt(3) == 0 ? Bird.Kind.MACAW : Bird.Kind.PARROT;
		}
		if (b.is(BiomeTags.IS_SAVANNA) || b.is(BiomeTags.IS_BADLANDS) || Env.is(b, Biomes.DESERT)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.WEAVER, Bird.Kind.WEAVER, Bird.Kind.SPARROW});
		}
		if (b.is(BiomeTags.IS_TAIGA)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.BLUE_JAY, Bird.Kind.SPARROW, Bird.Kind.BLUE_TIT, Bird.Kind.ROBIN});
		}
		if (Env.is(b, Biomes.CHERRY_GROVE)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.GOLDFINCH, Bird.Kind.BLUE_TIT, Bird.Kind.ROBIN});
		}
		if (Env.is(b, Biomes.DARK_FOREST, Biomes.PALE_GARDEN)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.ROBIN, Bird.Kind.SPARROW, Bird.Kind.BLUE_JAY});
		}
		if (Env.wet(b)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.CARDINAL, Bird.Kind.SPARROW, Bird.Kind.CARDINAL});
		}
		if (b.is(BiomeTags.IS_FOREST)) {
			return pick(r, new Bird.Kind[] {Bird.Kind.ROBIN, Bird.Kind.BLUE_TIT, Bird.Kind.GOLDFINCH, Bird.Kind.SPARROW, Bird.Kind.CARDINAL, Bird.Kind.ROBIN});
		}
		return pick(r, new Bird.Kind[] {Bird.Kind.SPARROW, Bird.Kind.SPARROW, Bird.Kind.GOLDFINCH, Bird.Kind.ROBIN});
	}

	/** Night birds live in dark and coniferous woods. */
	public static boolean owlCountry(Holder<Biome> b) {
		return b.is(BiomeTags.IS_TAIGA) || Env.is(b, Biomes.DARK_FOREST, Biomes.PALE_GARDEN, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.FOREST, Biomes.WINDSWEPT_FOREST);
	}

	/** What comes out of a tree you chop. */
	public static Bird.Kind treeBird(Level level, BlockPos pos, RandomSource r) {
		Holder<Biome> b = level.getBiome(pos);
		if (Env.isNight(level) && owlCountry(b) && Species.OWL.on() && r.nextInt(3) == 0) {
			return Bird.Kind.OWL;
		}
		return songbird(level, pos, r);
	}

	public static Butterfly.Kind butterfly(Level level, BlockPos pos, RandomSource r) {
		Holder<Biome> b = level.getBiome(pos);
		if (b.is(BiomeTags.IS_JUNGLE)) {
			return pick(r, new Butterfly.Kind[] {Butterfly.Kind.MORPHO, Butterfly.Kind.MORPHO, Butterfly.Kind.SWALLOWTAIL});
		}
		if (Env.is(b, Biomes.CHERRY_GROVE)) {
			return pick(r, new Butterfly.Kind[] {Butterfly.Kind.CHERRY, Butterfly.Kind.CHERRY, Butterfly.Kind.CABBAGE});
		}
		if (Env.dry(b)) {
			return pick(r, new Butterfly.Kind[] {Butterfly.Kind.SWALLOWTAIL, Butterfly.Kind.MONARCH, Butterfly.Kind.BRIMSTONE});
		}
		if (Env.is(b, Biomes.MEADOW, Biomes.FLOWER_FOREST, Biomes.SUNFLOWER_PLAINS)) {
			return pick(r, new Butterfly.Kind[] {Butterfly.Kind.MONARCH, Butterfly.Kind.PEACOCK, Butterfly.Kind.BRIMSTONE, Butterfly.Kind.CABBAGE, Butterfly.Kind.SWALLOWTAIL});
		}
		return pick(r, new Butterfly.Kind[] {Butterfly.Kind.CABBAGE, Butterfly.Kind.CABBAGE, Butterfly.Kind.BRIMSTONE, Butterfly.Kind.PEACOCK, Butterfly.Kind.MONARCH});
	}

	/** Which squirrel lives here. */
	public static Squirrel.Kind squirrel(Level level, BlockPos pos, RandomSource r) {
		Holder<Biome> b = level.getBiome(pos);
		if (b.is(BiomeTags.IS_JUNGLE)) {
			return r.nextInt(4) == 0 ? Squirrel.Kind.RED : Squirrel.Kind.TRICOLOUR;
		}
		if (b.is(BiomeTags.IS_SAVANNA) || Env.is(b, Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS, Biomes.MEADOW)) {
			return r.nextInt(3) == 0 ? Squirrel.Kind.GREY : Squirrel.Kind.FOX;
		}
		if (b.is(BiomeTags.IS_TAIGA) || Env.snowy(b) || Env.is(b, Biomes.OLD_GROWTH_BIRCH_FOREST, Biomes.BIRCH_FOREST)) {
			int n = r.nextInt(5);
			return n < 3 ? Squirrel.Kind.RED : Squirrel.Kind.CHIPMUNK;
		}
		if (Env.is(b, Biomes.DARK_FOREST, Biomes.PALE_GARDEN)) {
			return r.nextInt(3) == 0 ? Squirrel.Kind.BLACK : Squirrel.Kind.GREY;
		}
		if (Env.is(b, Biomes.WINDSWEPT_FOREST, Biomes.WINDSWEPT_HILLS)) {
			return r.nextBoolean() ? Squirrel.Kind.CHIPMUNK : Squirrel.Kind.RED;
		}
		// Ordinary forests: mostly grey, some red, a chipmunk now and then, rarely a black one.
		int n = r.nextInt(20);
		return n < 10 ? Squirrel.Kind.GREY : n < 15 ? Squirrel.Kind.RED : n < 19 ? Squirrel.Kind.CHIPMUNK : Squirrel.Kind.BLACK;
	}

	public static Fish.Kind fish(Level level, BlockPos pos, RandomSource r) {
		Holder<Biome> b = level.getBiome(pos);
		if (Env.is(b, Biomes.WARM_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN, Biomes.MANGROVE_SWAMP)) {
			return r.nextBoolean() ? Fish.Kind.CLOWN : Fish.Kind.TANG;
		}
		if (b.is(BiomeTags.IS_RIVER) || b.is(BiomeTags.IS_TAIGA) || b.is(BiomeTags.IS_MOUNTAIN)) {
			return r.nextBoolean() ? Fish.Kind.TROUT : Fish.Kind.MINNOW;
		}
		if (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_BEACH)) {
			return Fish.Kind.MINNOW;
		}
		return r.nextBoolean() ? Fish.Kind.PERCH : Fish.Kind.MINNOW;
	}
}
