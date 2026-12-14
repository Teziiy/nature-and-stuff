package dev.nature.client;

import net.minecraft.world.level.Level;

/**
 * Seasons, counted in in-game days (Minecraft has none of its own): spring brings nests, babies and
 * tadpoles; summer the most insects; autumn geese overhead and squirrels burying acorns; winter fewer
 * insects and fluffed-up birds. Purely about which wildlife you see.
 */
public final class Seasons {
	public enum Season {
		SPRING("Spring"), SUMMER("Summer"), AUTUMN("Autumn"), WINTER("Winter");

		public final String title;

		Season(String title) {
			this.title = title;
		}
	}

	private static Season current = Season.SUMMER;

	private Seasons() {}

	public static void tick(Level level) {
		if (!NatureConfig.seasons) {
			current = Season.SUMMER;
			return;
		}
		long day = Math.max(0, level.getOverworldClockTime()) / 24000L;
		current = Season.values()[(int) ((day / Math.max(1, NatureConfig.seasonDays)) % 4)];
	}

	public static Season current() {
		return NatureConfig.seasons ? current : Season.SUMMER;
	}

	public static boolean is(Season s) {
		return current() == s;
	}

	/** How many of a kind the season brings (times its usual number). */
	public static double factor(Species s) {
		if (!NatureConfig.seasons) {
			return 1.0;
		}
		return switch (current) {
			case SPRING -> switch (s) {
				case NEST, TADPOLE -> 2.0;
				case GEESE -> 0.6;
				default -> 1.0;
			};
			case SUMMER -> switch (s) {
				case BUTTERFLY, BEE, DRAGONFLY, FIREFLY, SWALLOW, LADYBIRD, ANTS -> 1.25;
				case GEESE -> 0.0;
				case TADPOLE -> 0.5;
				default -> 1.0;
			};
			case AUTUMN -> switch (s) {
				case GEESE -> 1.5;
				case NEST, TADPOLE, SWALLOW -> 0.0;
				case BUTTERFLY, BEE -> 0.7;
				default -> 1.0;
			};
			case WINTER -> switch (s) {
				case BUTTERFLY, BEE, DRAGONFLY, FIREFLY, LADYBIRD, ANTS, SNAIL, CRICKET -> 0.4;
				case NEST, TADPOLE, SWALLOW, GEESE, HEDGEHOG -> 0.0;
				default -> 1.0;
			};
		};
	}
}
