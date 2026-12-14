package dev.nature.client;

import dev.nature.client.critter.Bat;
import dev.nature.client.critter.Bee;
import dev.nature.client.critter.Beetle;
import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Crab;
import dev.nature.client.critter.Cricket;
import dev.nature.client.critter.Critter;
import dev.nature.client.critter.Dragonfly;
import dev.nature.client.critter.Duck;
import dev.nature.client.critter.Firefly;
import dev.nature.client.critter.Fish;
import dev.nature.client.critter.Frog;
import dev.nature.client.critter.Glowworm;
import dev.nature.client.critter.Hare;
import dev.nature.client.critter.Lizard;
import dev.nature.client.critter.Mole;
import dev.nature.client.critter.Mouse;
import dev.nature.client.critter.Nest;
import dev.nature.client.critter.Spider;
import dev.nature.client.critter.Squirrel;
import dev.nature.client.critter.Worm;
import dev.nature.client.critter.Ants;
import dev.nature.client.critter.Fox;
import dev.nature.client.critter.Geese;
import dev.nature.client.critter.Hedgehog;
import dev.nature.client.critter.Kingfisher;
import dev.nature.client.critter.Ladybird;
import dev.nature.client.critter.Roost;
import dev.nature.client.critter.Snail;
import dev.nature.client.critter.Swallow;
import dev.nature.client.critter.Tadpole;
import dev.nature.client.critter.Tracks;
import dev.nature.client.critter.Wisp;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Brings wildlife into the world around you: each tick one kind of critter gets a chance to appear
 * somewhere suitable (the right biome, time, weather and spot), out of the way at the edge of view range.
 */
public final class Spawner {
	private static final RandomSource R = RandomSource.create();
	private static int turn;

	private Spawner() {}

	/** Ticks left of the "everything comes back out" rush after a thunderstorm. */
	private static int rush;

	/** The storm has passed: wildlife comes out all together for a while. */
	public static void afterStorm() {
		rush = 20 * 40;
	}

	private static boolean hidesInStorms(Species s) {
		return s != Species.FISH && s != Species.GLOWWORM && s != Species.TRACKS && s != Species.TADPOLE && s != Species.NEST;
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		Player p = mc.player;
		if (level == null || p == null || !NatureConfig.enabled || NatureClient.ambientPaused) {
			return;
		}
		Species[] all = Species.values();
		if (rush > 0) {
			rush--;
		}
		for (int i = 0; i < (rush > 0 ? 6 : 3); i++) {
			tryKind(all[turn++ % all.length], level, p);
		}
	}

	private static void tryKind(Species s, ClientLevel level, Player p) {
		if (NatureConfig.storms && level.isThundering() && hidesInStorms(s)) {
			return; // everything's tucked away until it passes
		}
		if (!Critters.room(s)) {
			if (s == Species.BUTTERFLY && s.on() && Env.isDay(level) && !Env.raining(level) && R.nextInt(3) == 0) {
				ring(p, 5, Math.min(NatureConfig.range, 20));
				if (loaded(level, ringX, ringZ)) {
					int x = Mth.floor(ringX);
					int z = Mth.floor(ringZ);
					basking(level, new BlockPos(x, Places.top(level, x, z, false), z));
				}
			}
			return;
		}
		// Busier when there are only a few around; dawn chorus for birds.
		float fill = Critters.count(s) / (float) Math.max(1, s.limit());
		float chance = 0.6F * (1.0F - fill * 0.7F);
		if (s.category == Species.Category.BIRDS && s != Species.BAT && s != Species.DUCK && s != Species.NEST) {
			chance *= 0.25F; // birds trickle in: an occasional sighting, not a crowd
		}
		if (s == Species.SQUIRREL) {
			chance = Math.min(1.0F, chance * 1.6F);
		}
		if (s == Species.BUTTERFLY) {
			chance = Math.min(1.0F, chance * 1.8F);
		}
		if (s == Species.SONGBIRD && Env.isDawn(level)) {
			chance *= 2.0F;
		}
		if (rush > 0) {
			chance = Math.min(1.0F, chance * 3.0F);
		}
		if (R.nextFloat() > chance) {
			return;
		}
		int before = Critters.count(s);
		for (int attempt = 0; attempt < 3 && Critters.count(s) == before; attempt++) {
			try {
				spawn(s, level, p);
			} catch (RuntimeException e) {
				// Unloaded chunks and odd terrain must never crash the game for the sake of a butterfly.
				return;
			}
		}
	}

	private static double ringX;
	private static double ringZ;

	/** A random point at least min and at most max blocks from the player, horizontally. */
	private static void ring(Player p, double min, double max) {
		double a = R.nextDouble() * Math.PI * 2;
		double d = min + R.nextDouble() * (max - min);
		ringX = p.getX() + Math.cos(a) * d;
		ringZ = p.getZ() + Math.sin(a) * d;
	}

	private static boolean loaded(ClientLevel level, double x, double z) {
		return level.hasChunkAt(BlockPos.containing(x, level.getSeaLevel(), z));
	}

	private static boolean underground(ClientLevel level, Player p) {
		BlockPos at = p.blockPosition();
		return !level.canSeeSky(at) && level.getBrightness(LightLayer.SKY, at) < 4;
	}

	private static void spawn(Species s, ClientLevel level, Player p) {
		int range = NatureConfig.range;
		boolean overworld = Env.overworld(level);
		boolean day = Env.isDay(level);
		boolean night = Env.isNight(level);
		boolean rain = Env.raining(level);
		boolean under = underground(level, p);
		if (!overworld) {
			return;
		}
		ring(p, 6, Math.min(range, 22));
		if (!loaded(level, ringX, ringZ)) {
			return;
		}
		int x = Mth.floor(ringX);
		int z = Mth.floor(ringZ);
		BlockPos ground = new BlockPos(x, Places.top(level, x, z, false), z);
		Holder<Biome> biome = level.getBiome(ground);
		// Surface critters only when the player is near the surface.
		boolean surfaceOk = !under && Math.abs(ground.getY() - p.getY()) < 24;

		switch (s) {
			case BUTTERFLY -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome)) return;
				// Flowers first; else any plants, bushes, crops, moss or leafy edges; else plain grass in
				// open country. Butterflies are the commonest thing you should see on a sunny walk.
				if (R.nextInt(10) < 7 && basking(level, ground)) {
					return;
				}
				BlockPos flower = find(level, ground, 5, st -> st.is(BlockTags.FLOWERS) || st.is(Blocks.FLOWERING_AZALEA) || st.is(Blocks.PINK_PETALS) || st.is(Blocks.WILDFLOWERS));
				if (flower == null && R.nextInt(2) == 0) {
					flower = find(level, ground, 4, st -> st.is(Blocks.SHORT_GRASS) || st.is(Blocks.TALL_GRASS) || st.is(Blocks.FERN) || st.is(Blocks.LARGE_FERN)
						|| st.is(BlockTags.LEAVES) || st.is(Blocks.SWEET_BERRY_BUSH) || st.is(BlockTags.CROPS) || st.is(Blocks.MOSS_CARPET) || st.is(Blocks.BUSH) || st.is(Blocks.FIREFLY_BUSH));
				}
				if (flower == null && !Env.dry(biome) && R.nextInt(3) == 0 && level.getBlockState(ground.below()).is(Blocks.GRASS_BLOCK)) {
					flower = ground;
				}
				if (flower != null) {
					int n = 1 + R.nextInt(3) / 2 + (biome.is(BiomeTags.IS_JUNGLE) || Env.is(biome, Biomes.FLOWER_FOREST, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.CHERRY_GROVE) ? 1 : 0);
					for (int i = 0; i < n; i++) {
						Critters.add(new Butterfly(level, flower.getX() + 0.5, flower.getY() + 1.2 + R.nextFloat(), flower.getZ() + 0.5, Wildlife.butterfly(level, flower, R)));
					}
				}
			}
			case MOTH -> {
				if (!night || rain) return;
				BlockPos light = findLight(level, p);
				if (light != null) {
					Critters.add(new Butterfly(level, light.getX() + 0.5 + R.nextFloat() - 0.5, light.getY() + 0.8, light.getZ() + 0.5 + R.nextFloat() - 0.5, Butterfly.Kind.MOTH));
				}
			}
			case BEE -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome)) return;
				boolean lush = Env.is(biome, Biomes.FLOWER_FOREST, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.CHERRY_GROVE);
				BlockPos flower = find(level, ground, 4, st -> st.is(BlockTags.FLOWERS) || st.is(Blocks.BEE_NEST) || st.is(Blocks.FLOWERING_AZALEA) || Flowers.isBloomingCrop(st));
				if (flower != null && R.nextInt(5) < 2) {
					// A few bees working a flower patch, each on its own flower.
					java.util.List<BlockPos> free = Flowers.freeAround(level, flower, 3);
					if (free.size() >= 2) {
						java.util.Collections.shuffle(free, new java.util.Random(R.nextLong()));
						int n = Math.min(free.size(), 2 + R.nextInt(3));
						for (int i = 0; i < n; i++) {
							Critters.addReaction(Bee.working(level, free.get(i)));
						}
						return;
					}
				}
				if (flower != null) {
					int n = lush ? 2 : 1;
					for (int i = 0; i < n; i++) {
						Critters.add(new Bee(level, flower.getX() + 0.5, flower.getY() + 0.8, flower.getZ() + 0.5));
					}
				}
			}
			case DRAGONFLY -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome)) return;
				BlockPos w = Places.waterSurface(level, x, z);
				if (w != null && Places.waterDepth(level, w) <= 4 && !biome.is(BiomeTags.IS_OCEAN)) {
					Critters.add(new Dragonfly(level, w.getX() + 0.5, w.getY() + 1.6 + R.nextFloat() * 0.8, w.getZ() + 0.5));
				}
			}
			case FIREFLY -> {
				if (!surfaceOk || !night || Env.snowy(biome) || Env.dry(biome) || level.getRainLevel(1.0F) > 0.6F) return;
				boolean favoured = Env.wet(biome) || Env.grassy(biome) || biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_RIVER);
				if (!favoured && R.nextInt(4) != 0) return;
				BlockState top = level.getBlockState(ground.below());
				if (top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.MOSS_BLOCK) || top.is(Blocks.MUD) || level.getFluidState(ground.below()).is(FluidTags.WATER) || top.is(BlockTags.DIRT)) {
					int n = 3 + R.nextInt(4);
					for (int i = 0; i < n; i++) {
						Critters.add(new Firefly(level, x + R.nextFloat() * 4 - 1.5, ground.getY() + 0.6 + R.nextFloat() * 2.2, z + R.nextFloat() * 4 - 1.5));
					}
				}
			}
			case GLOWWORM -> {
				if (!under) return;
				BlockPos ceiling = findCeiling(level, p);
				if (ceiling != null) {
					int n = 4 + R.nextInt(8);
					for (int i = 0; i < n; i++) {
						BlockPos c = ceiling.offset(R.nextInt(5) - 2, 0, R.nextInt(5) - 2);
						for (int dy = -1; dy <= 1; dy++) {
							BlockPos cc = c.above(dy);
							if (solidUnderside(level, cc)) {
								Critters.add(new Glowworm(level, cc));
								break;
							}
						}
					}
				}
			}
			case SONGBIRD -> {
				if (!surfaceOk || !day || rain) return;
				// Half of them hop about on the ground, where they're easy to see.
				Places.Perch kind = R.nextBoolean() ? Places.Perch.TREE_OR_FENCE : Places.Perch.GROUND;
				Vec3 perch = Places.perch(level, R, ringX, ringZ, 6, p.getX(), p.getZ(), 7, kind);
				if (perch == null) {
					perch = Places.perch(level, R, ringX, ringZ, 6, p.getX(), p.getZ(), 7,
						kind == Places.Perch.GROUND ? Places.Perch.TREE_OR_FENCE : Places.Perch.GROUND);
				}
				if (perch != null) {
					Bird.Kind k = Wildlife.songbird(level, BlockPos.containing(perch), R);
					Critters.add(Bird.sitting(level, perch, k));
				}
			}
			case CROW -> {
				if (!surfaceOk || !day || rain) return;
				Vec3 perch = Places.perch(level, R, ringX, ringZ, 8, p.getX(), p.getZ(), 10, Places.Perch.FARM);
				if (perch == null && Env.grassy(biome) && R.nextInt(10) == 0) {
					perch = Places.perch(level, R, ringX, ringZ, 6, p.getX(), p.getZ(), 8, Places.Perch.GROUND);
				}
				if (perch != null) {
					int n = 1 + R.nextInt(3);
					for (int i = 0; i < n; i++) {
						Vec3 at = i == 0 ? perch : Places.perch(level, R, perch.x, perch.z, 3, p.getX(), p.getZ(), 8, Places.Perch.FARM);
						if (at != null) {
							Critters.add(Bird.sitting(level, at, Bird.Kind.CROW));
						}
					}
				}
			}
			case OWL -> {
				if (!surfaceOk || !night || rain || !Wildlife.owlCountry(biome)) return;
				Vec3 perch = Places.perch(level, R, ringX, ringZ, 6, p.getX(), p.getZ(), 12, Places.Perch.TREE_OR_FENCE);
				if (perch != null) {
					Critters.add(Bird.sitting(level, perch, Bird.Kind.OWL));
				}
			}
			case STARLING -> {
				if (!surfaceOk || !day || rain || Critters.count(Species.STARLING) > 0 || !Env.grassy(biome) || R.nextInt(6) != 0) return;
				Vec3 c = Places.perch(level, R, ringX, ringZ, 4, p.getX(), p.getZ(), 14, Places.Perch.GROUND);
				if (c != null) {
					Bird.Flock flock = new Bird.Flock(220 + R.nextInt(120));
					int n = 6 + R.nextInt(5);
					for (int i = 0; i < n; i++) {
						Vec3 at = Places.perch(level, R, c.x, c.z, 3, p.getX(), p.getZ(), 10, Places.Perch.GROUND);
						if (at != null) {
							Bird b = Bird.sitting(level, at, Bird.Kind.STARLING);
							if (Critters.add(b)) {
								b.joinFlock(flock);
							}
						}
					}
				}
			}
			case GULL -> {
				if (!surfaceOk || !day || (!biome.is(BiomeTags.IS_BEACH) && !biome.is(BiomeTags.IS_OCEAN) && !Env.is(biome, Biomes.STONY_SHORE))) return;
				if (R.nextInt(3) == 0) {
					Vec3 sand = Places.perch(level, R, ringX, ringZ, 6, p.getX(), p.getZ(), 10, Places.Perch.SAND);
					if (sand != null) {
						Critters.add(Bird.sitting(level, sand, Bird.Kind.GULL));
						return;
					}
				}
				double cy = Math.max(level.getSeaLevel(), ground.getY()) + 8 + R.nextInt(10);
				Critters.add(Bird.circling(level, ringX, cy, ringZ, Bird.Kind.GULL));
			}
			case WOODPECKER -> {
				if (!surfaceOk || !day || rain || !Env.wooded(biome) && R.nextInt(4) != 0) return; // mostly woods
				BlockPos log = Places.logNear(level, ground, 4, R);
				if (log != null) {
					BlockPos at = log.above(1 + R.nextInt(2));
					if (level.getBlockState(at).is(BlockTags.LOGS)) {
						for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(R)) {
							if (level.getBlockState(at.relative(d)).isAir()) {
								Critters.add(Bird.clinging(level, at, d));
								break;
							}
						}
					}
				}
			}
			case HERON -> {
				if (!surfaceOk || !day || biome.is(BiomeTags.IS_OCEAN) || Env.snowy(biome)) return;
				BlockPos w = Places.waterSurface(level, x, z);
				if (w != null && Places.waterDepth(level, w) <= 1 && Math.abs(w.getY() - p.getY()) < 12 && !level.getBlockState(w.below()).isAir()) {
					Critters.add(Bird.sitting(level, new Vec3(w.getX() + 0.5, w.getY() + 0.02, w.getZ() + 0.5), Bird.Kind.HERON));
				}
			}
			case DUCK -> {
				if (!surfaceOk || Env.snowy(biome) || biome.is(BiomeTags.IS_OCEAN) || night) return;
				BlockPos w = Places.waterSurface(level, x, z);
				if (w != null && Places.waterDepth(level, w) >= 1 && Math.abs(w.getY() - p.getY()) < 12) {
					double wy = w.getY() + 0.9;
					if (R.nextBoolean()) {
						Duck hen = new Duck(level, w.getX() + 0.5, wy, w.getZ() + 0.5, Duck.Kind.HEN);
						if (Critters.add(hen)) {
							int chicks = R.nextInt(6);
							for (int i = 0; i < chicks; i++) {
								Duck d = new Duck(level, w.getX() + 0.5 - (i + 1) * 0.5, wy, w.getZ() + 0.5, Duck.Kind.DUCKLING);
								d.follow(hen, i);
								Critters.addReaction(d);
							}
						}
					} else {
						Critters.add(new Duck(level, w.getX() + 0.5, wy, w.getZ() + 0.5, Duck.Kind.DRAKE));
						Critters.add(new Duck(level, w.getX() + 1.3, wy, w.getZ() + 0.8, Duck.Kind.HEN));
					}
				}
			}
			case NEST -> {
				if (!surfaceOk) return;
				// Somewhere a nest could sit and be seen: the top of a leaf block with open air above,
				// on the lower edge of a tree's canopy or in a bush, as low as possible.
				java.util.List<BlockPos> spots = new java.util.ArrayList<>();
				BlockPos log = Places.logNear(level, ground, 6, R);
				BlockPos centre = log != null ? log : ground;
				int lo = log != null ? 1 : -2;
				int hi = log != null ? 7 : 2;
				for (int dx = -3; dx <= 3; dx++) {
					for (int dz = -3; dz <= 3; dz++) {
						for (int dy = lo; dy <= hi; dy++) {
							BlockPos leaf = centre.offset(dx, dy, dz);
							if (level.getBlockState(leaf).is(BlockTags.LEAVES) && level.getBlockState(leaf.above()).isAir()
								&& Math.floorMod(leaf.asLong() * 0x9E3779B97F4A7C15L >>> 33, 3) == 0) {
								spots.add(leaf);
								break; // lowest open top in this column
							}
						}
					}
				}
				if (spots.isEmpty()) return;
				spots.sort(java.util.Comparator.comparingInt(BlockPos::getY));
				BlockPos leaf = spots.get(R.nextInt(Math.min(3, spots.size())));
				for (dev.nature.client.critter.Critter c : Critters.of(Species.NEST)) {
					if (c instanceof Nest n && n.leaf().distSqr(leaf) < 36) return; // one nest per tree
				}
				Nest nest = new Nest(level, leaf, Wildlife.songbird(level, leaf, R));
				if (Critters.add(nest) && day && R.nextBoolean()) {
					nest.withParent();
				}
			}
			case BAT -> {
				if (under && R.nextInt(3) == 0) {
					BlockPos ceiling = findCeiling(level, p);
					if (ceiling != null) {
						Critters.add(new Roost(level, ceiling.getX() + 0.5, ceiling.getY(), ceiling.getZ() + 0.5));
					}
				} else if (under) {
					BlockPos air = findDarkAir(level, p);
					if (air != null) {
						Critters.add(new Bat(level, air.getX() + 0.5, air.getY() + 0.5, air.getZ() + 0.5));
					}
				} else if ((Env.isDusk(level) || night && R.nextInt(3) == 0) && !rain) {
					Critters.add(new Bat(level, ringX, ground.getY() + 3 + R.nextInt(4), ringZ));
				}
			}
			case SQUIRREL -> {
				if (!surfaceOk || !day || rain) return; // wherever there are trees
				BlockPos log = Places.logNear(level, ground, 6, R);
				if (log == null) return;
				// Walk down to the foot of the trunk (logNear can return any log in the tree).
				BlockPos base = log;
				for (int i = 0; i < 12 && level.getBlockState(base.below()).is(BlockTags.LOGS); i++) {
					base = base.below();
				}
				Squirrel.Kind kind = Wildlife.squirrel(level, base, R);
				if (R.nextInt(5) < 2) {
					// Coming down the trunk to forage, which is how you usually spot one.
					BlockPos at = base.above(2 + R.nextInt(2));
					if (level.getBlockState(at).is(BlockTags.LOGS)) {
						for (Direction d : Direction.Plane.HORIZONTAL.shuffledCopy(R)) {
							if (level.getBlockState(at.relative(d)).isAir() && level.getBlockState(at.relative(d).below()).isAir()) {
								Critters.add(Squirrel.onTrunk(level, at, d, false, kind).comingDown());
								return;
							}
						}
					}
				}
				for (int i = 0; i < 4; i++) {
					BlockPos spot = base.offset(R.nextInt(5) - 2, 0, R.nextInt(5) - 2);
					int y = Places.top(level, spot.getX(), spot.getZ(), false);
					BlockPos at = new BlockPos(spot.getX(), y, spot.getZ());
					if (Math.abs(y - base.getY()) <= 1 && level.getBlockState(at).getCollisionShape(level, at).isEmpty() && level.getFluidState(at).isEmpty()) {
						Squirrel mum = new Squirrel(level, spot.getX() + 0.5, y, spot.getZ() + 0.5, kind);
						if (Critters.add(mum) && R.nextInt(3) == 0) {
							// A mother with one to three babies in tow.
							int kits = 1 + R.nextInt(3);
							for (int k = 0; k < kits; k++) {
								Critters.addReaction(new Squirrel(level, spot.getX() + R.nextFloat(), y, spot.getZ() + R.nextFloat(), kind, true).follow(mum));
							}
						}
						return;
					}
				}
			}
			case HARE -> {
				if (!surfaceOk || !Env.snowy(biome)) return;
				BlockState top = level.getBlockState(ground.below());
				BlockState at = level.getBlockState(ground);
				if (top.is(Blocks.SNOW_BLOCK) || top.is(Blocks.GRASS_BLOCK) || at.is(Blocks.SNOW) || top.is(Blocks.POWDER_SNOW)) {
					double y = ground.getY() + (at.is(Blocks.SNOW) ? at.getCollisionShape(level, ground).max(Direction.Axis.Y) : 0.0);
					Critters.add(new Hare(level, x + 0.5, y, z + 0.5));
				}
			}
			case MOLE -> {
				// Now and then a molehill pops up in open grassland near you.
				if (!surfaceOk || !Env.grassy(biome) || R.nextInt(600) != 0) return; // a rare molehill in open grassland
				ring(p, 5, 12);
				int mx = Mth.floor(ringX);
				int mz = Mth.floor(ringZ);
				int y = Places.top(level, mx, mz, false);
				BlockPos g = new BlockPos(mx, y - 1, mz);
				if (level.getBlockState(g).is(Blocks.GRASS_BLOCK)) {
					Critters.add(new Mole(level, mx + 0.5, y, mz + 0.5, p.getX(), p.getZ()));
				}
			}
			case LIZARD -> {
				if (!surfaceOk || !day || rain || !(Env.dry(biome) || biome.is(BiomeTags.IS_JUNGLE) || biome.is(BiomeTags.IS_BEACH) || Env.is(biome, Biomes.STONY_SHORE, Biomes.STONY_PEAKS, Biomes.WINDSWEPT_HILLS))) return;
				BlockState top = level.getBlockState(ground.below());
				if (top.is(BlockTags.SAND) || top.is(BlockTags.TERRACOTTA) || top.is(Blocks.SANDSTONE) || top.is(Blocks.RED_SANDSTONE) || top.is(Blocks.STONE) || top.is(Blocks.COARSE_DIRT)) {
					Critters.add(new Lizard(level, x + 0.5, ground.getY(), z + 0.5, top.is(BlockTags.SAND) || top.is(Blocks.SANDSTONE)));
				}
			}
			case CRAB -> {
				if (!surfaceOk || Env.snowy(biome)) return;
				// Beaches, and sand or gravel at the water's edge anywhere.
				BlockState sandBelow = level.getBlockState(ground.below());
				boolean shore = biome.is(BiomeTags.IS_BEACH) || Env.is(biome, Biomes.STONY_SHORE) || waterBeside(level, ground.below());
				if (shore && (sandBelow.is(BlockTags.SAND) || sandBelow.is(Blocks.GRAVEL))) {
					Critters.add(new Crab(level, x + 0.5, ground.getY(), z + 0.5));
				}
			}
			case FROG -> {
				if (!surfaceOk || Env.snowy(biome) || biome.is(BiomeTags.IS_OCEAN) || !Env.wet(biome) && R.nextBoolean()) return;
				BlockPos top = new BlockPos(x, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
				BlockState st = level.getBlockState(top);
				if (st.is(Blocks.LILY_PAD)) {
					Critters.add(new Frog(level, x + 0.5, top.getY() + 0.1, z + 0.5));
				} else if ((st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.MUD)) && waterBeside(level, top)) {
					Critters.add(new Frog(level, x + 0.5, top.getY() + 1.0, z + 0.5));
				}
			}
			case FISH -> {
				ring(p, 6, Math.min(range, 22));
				int fx = Mth.floor(ringX);
				int fz = Mth.floor(ringZ);
				BlockPos w = Places.waterSurface(level, fx, fz);
				if (w == null || Math.abs(w.getY() - p.getY()) > 16) return;
				int depth = Places.waterDepth(level, w);
				if (depth < 2 || depth > 12) return;
				Fish.Kind k = Wildlife.fish(level, w, R);
				int n = 2 + R.nextInt(5);
				double fy = w.getY() + 0.5 - Math.min(depth - 1, 1 + R.nextInt(3));
				for (int i = 0; i < n; i++) {
					double ox = fx + 0.5 + R.nextFloat() * 2 - 1;
					double oz = fz + 0.5 + R.nextFloat() * 2 - 1;
					if (level.getFluidState(BlockPos.containing(ox, fy, oz)).is(FluidTags.WATER)) {
						Critters.add(new Fish(level, ox, fy, oz, k));
					}
				}
			}
			case SPIDER -> {
				if (!surfaceOk || !Env.wooded(biome) || !Env.is(biome, Biomes.DARK_FOREST, Biomes.PALE_GARDEN) && (day || R.nextInt(3) != 0)) return;
				for (int i = 0; i < 6; i++) {
					int lx = x + R.nextInt(5) - 2;
					int lz = z + R.nextInt(5) - 2;
					int ly = Places.top(level, lx, lz, true) - 1;
					for (int d = 0; d < 6; d++) {
						BlockPos lp = new BlockPos(lx, ly - d, lz);
						if (level.getBlockState(lp).is(BlockTags.LEAVES) && level.getBlockState(lp.below()).isAir() && level.getBlockState(lp.below(2)).isAir()) {
							Critters.add(new Spider(level, lx + 0.5, lp.getY(), lz + 0.5));
							return;
						}
					}
				}
			}
			case WORM -> {
				// Worms come up on their own only in and after rain.
				if (!surfaceOk || !(rain || Watcher.afterRain() || Env.isDawn(level) || night && R.nextInt(4) == 0)) return;
				if (level.getBlockState(ground.below()).is(Blocks.GRASS_BLOCK) || level.getBlockState(ground.below()).is(Blocks.DIRT)) {
					Critters.add(new Worm(level, x + 0.5, ground.getY(), z + 0.5));
				}
			}
			case CRICKET -> {
				// Sitting about in long grass, mostly in the warm evening and at night.
				if (!surfaceOk || Env.snowy(biome) || rain || day && R.nextInt(6) != 0) return;
				ring(p, 3, 12);
				int cx = Mth.floor(ringX);
				int cz = Mth.floor(ringZ);
				int cy = Places.top(level, cx, cz, false);
				BlockPos g = new BlockPos(cx, cy, cz);
				BlockState plant = level.getBlockState(g);
				if (level.getBlockState(g.below()).is(Blocks.GRASS_BLOCK) && (plant.isAir() || plant.is(Blocks.SHORT_GRASS) || plant.is(Blocks.TALL_GRASS) || plant.is(Blocks.FERN))) {
					Critters.add(new Cricket(level, cx + 0.5, cy, cz + 0.5, cx + 0.5, cz + 0.5).ambient());
				}
			}
			case BEETLE -> {
				// Trundling about on the forest floor, paths, sand and rock.
				if (!surfaceOk && !under || rain && R.nextBoolean()) return;
				ring(p, 3, 12);
				int bx = Mth.floor(ringX);
				int bz = Mth.floor(ringZ);
				int by = under ? p.getBlockY() : Places.top(level, bx, bz, false);
				BlockPos g = new BlockPos(bx, by, bz);
				if (Math.abs(by - p.getY()) < 4 && level.getBlockState(g).getCollisionShape(level, g).isEmpty()
					&& !level.getBlockState(g.below()).getCollisionShape(level, g.below()).isEmpty() && level.getFluidState(g).isEmpty()) {
					boolean louse = under || Env.wooded(biome) && R.nextBoolean();
					Critters.add(new Beetle(level, bx + 0.5, by, bz + 0.5, louse, bx + 0.5, bz + 0.5).ambient());
				}
			}
			case LADYBIRD -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome) || Env.dry(biome)) return;
				Vec3 at = Places.perch(level, R, ringX, ringZ, 5, p.getX(), p.getZ(), 4, R.nextBoolean() ? Places.Perch.TREE_OR_FENCE : Places.Perch.GROUND);
				if (at != null) {
					int n = 1 + R.nextInt(2);
					for (int i = 0; i < n; i++) {
						Critters.add(new Ladybird(level, at.x + R.nextFloat() * 0.6 - 0.3, at.y, at.z + R.nextFloat() * 0.6 - 0.3));
					}
				}
			}
			case ANTS -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome) || R.nextInt(25) != 0) return; // an occasional find, not everywhere
				ring(p, 4, 14);
				int ax = Mth.floor(ringX);
				int az = Mth.floor(ringZ);
				int ay = Places.top(level, ax, az, false);
				BlockState base = level.getBlockState(new BlockPos(ax, ay - 1, az));
				if (!(base.is(Blocks.GRASS_BLOCK) || base.is(BlockTags.DIRT) || base.is(BlockTags.SAND) || base.is(Blocks.COARSE_DIRT))) return;
				double[][] path = new double[7][];
				double cx = ax + 0.5;
				double cz = az + 0.5;
				float heading = R.nextFloat() * Mth.TWO_PI;
				path[0] = new double[] {cx, ay, cz};
				for (int i = 1; i < path.length; i++) {
					heading += (R.nextFloat() - 0.5F) * 1.2F;
					cx += Mth.sin(heading) * (0.6 + R.nextFloat() * 0.4);
					cz += Mth.cos(heading) * (0.6 + R.nextFloat() * 0.4);
					int ty = Places.top(level, Mth.floor(cx), Mth.floor(cz), false);
					BlockPos soil = new BlockPos(Mth.floor(cx), ty - 1, Mth.floor(cz));
					if (Math.abs(ty - ay) > 0 || !level.getFluidState(soil).isEmpty()) return;
					path[i] = new double[] {cx, ty, cz};
				}
				Critters.add(new Ants(level, ax + 0.5, ay, az + 0.5, path));
			}
			case SNAIL -> {
				if (!surfaceOk || Env.snowy(biome) || Env.dry(biome)) return;
				boolean wet = rain || Watcher.afterRain() || (!day && Env.wet(biome));
				if (!wet && R.nextInt(12) != 0) return;
				ring(p, 4, 14);
				int sx = Mth.floor(ringX);
				int sz = Mth.floor(ringZ);
				int sy = Places.top(level, sx, sz, false);
				BlockState base = level.getBlockState(new BlockPos(sx, sy - 1, sz));
				if (base.is(Blocks.GRASS_BLOCK) || base.is(Blocks.MOSS_BLOCK) || base.is(Blocks.MOSSY_COBBLESTONE) || base.is(Blocks.STONE) || base.is(Blocks.COBBLESTONE) || base.is(Blocks.PODZOL) || base.is(Blocks.MUD)) {
					int n = 1 + R.nextInt(2);
					for (int i = 0; i < n; i++) {
						Critters.add(new Snail(level, sx + 0.3 + R.nextFloat() * 0.4 + i * 0.6, sy, sz + 0.3 + R.nextFloat() * 0.4));
					}
				}
			}
			case WISP -> {
				if (!surfaceOk || !night || !Env.is(biome, Biomes.SWAMP, Biomes.MANGROVE_SWAMP)) return;
				int n = 1 + R.nextInt(3);
				for (int i = 0; i < n; i++) {
					double wx = x + R.nextFloat() * 6 - 3;
					double wz = z + R.nextFloat() * 6 - 3;
					int wy = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, Mth.floor(wx), Mth.floor(wz));
					Critters.add(new Wisp(level, wx, wy + 0.5 + R.nextFloat(), wz));
				}
			}
			case TADPOLE -> {
				if (!surfaceOk || night || Env.snowy(biome) || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER)) return;
				BlockPos w = Places.waterSurface(level, x, z);
				if (w == null || Math.abs(w.getY() - p.getY()) > 10) return;
				int depth = Places.waterDepth(level, w);
				if (depth > 2) return;
				double ty = w.getY() - (depth - 1) + 0.12;
				int n = 4 + R.nextInt(6);
				for (int i = 0; i < n; i++) {
					double tx = w.getX() + 0.5 + R.nextFloat() * 2 - 1;
					double tz = w.getZ() + 0.5 + R.nextFloat() * 2 - 1;
					if (level.getFluidState(BlockPos.containing(tx, ty, tz)).is(FluidTags.WATER)) {
						Critters.add(new Tadpole(level, tx, ty, tz));
					}
				}
			}
			case KINGFISHER -> {
				if (!surfaceOk || !day || rain || Env.snowy(biome) || biome.is(BiomeTags.IS_OCEAN)) return;
				BlockPos w = Places.waterSurface(level, x, z);
				if (w == null || Places.waterDepth(level, w) < 1 || Math.abs(w.getY() - p.getY()) > 10) return;
				for (int i = 0; i < 30; i++) {
					BlockPos q = w.offset(R.nextInt(7) - 3, 1 + R.nextInt(4), R.nextInt(7) - 3);
					BlockState st = level.getBlockState(q);
					if ((st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS) || st.is(BlockTags.FENCES)) && level.getBlockState(q.above()).isAir()) {
						double py = q.getY() + 1.0;
						Critters.add(new Kingfisher(level, q.getX() + 0.5, py, q.getZ() + 0.5, w.getX() + 0.5, w.getY() + 0.89, w.getZ() + 0.5));
						break;
					}
				}
			}
			case SWALLOW -> {
				if (!surfaceOk || !day || Env.snowy(biome) || Env.dry(biome)) return;
				if (!(Env.grassy(biome) || biome.is(BiomeTags.IS_RIVER) || Env.wet(biome)) && R.nextInt(4) != 0) return;
				int n = 2 + R.nextInt(3);
				for (int i = 0; i < n; i++) {
					Critters.add(new Swallow(level, ringX + R.nextFloat() * 4 - 2, ground.getY() + 2 + R.nextFloat() * 2, ringZ + R.nextFloat() * 4 - 2));
				}
			}
			case GEESE -> {
				if (under || !(day || Env.isDusk(level)) || rain || R.nextInt(6) != 0) return;
				double a = R.nextDouble() * Math.PI * 2;
				double sx = p.getX() + Math.cos(a) * 60;
				double sz = p.getZ() + Math.sin(a) * 60;
				double ex = p.getX() + (R.nextDouble() - 0.5) * 30;
				double ez = p.getZ() + (R.nextDouble() - 0.5) * 30;
				double gy = Math.max(p.getY(), level.getSeaLevel()) + 28 + R.nextInt(10);
				Critters.add(new Geese(level, sx, gy, sz, (float) Mth.atan2(ex - sx, ez - sz)));
			}
			case HEDGEHOG -> {
				if (!surfaceOk || day || Env.snowy(biome) || Env.dry(biome) || level.getRainLevel(1.0F) > 0.6F || R.nextInt(3) != 0) return;
				if (!(Env.grassy(biome) || Env.wooded(biome))) return;
				ring(p, 6, 16);
				int hx = Mth.floor(ringX);
				int hz = Mth.floor(ringZ);
				int hy = Places.top(level, hx, hz, false);
				if (level.getBlockState(new BlockPos(hx, hy - 1, hz)).is(Blocks.GRASS_BLOCK) || level.getBlockState(new BlockPos(hx, hy - 1, hz)).is(Blocks.PODZOL)) {
					Critters.add(new Hedgehog(level, hx + 0.5, hy, hz + 0.5));
				}
			}
			case FOX -> {
				if (!surfaceOk || rain || Env.dry(biome) || day && !Env.isDawn(level) && !Env.isDusk(level) || R.nextInt(5) != 0) return;
				if (!(Env.grassy(biome) || Env.wooded(biome) || Env.snowy(biome))) return;
				ring(p, 12, Math.min(range, 20));
				int fx = Mth.floor(ringX);
				int fz = Mth.floor(ringZ);
				int fy = Places.top(level, fx, fz, false);
				BlockState base = level.getBlockState(new BlockPos(fx, fy - 1, fz));
				if (!(base.is(Blocks.GRASS_BLOCK) || base.is(Blocks.SNOW_BLOCK) || base.is(Blocks.PODZOL) || base.is(BlockTags.DIRT))) return;
				double sy = fy + level.getBlockState(new BlockPos(fx, fy, fz)).getCollisionShape(level, new BlockPos(fx, fy, fz)).max(Direction.Axis.Y);
				Fox fox = new Fox(level, fx + 0.5, sy, fz + 0.5, Env.snowy(biome));
				// A mouse a few blocks off for it to hunt.
				float ang = R.nextFloat() * Mth.TWO_PI;
				int mx = Mth.floor(fx + 0.5 + Mth.sin(ang) * 6);
				int mz = Mth.floor(fz + 0.5 + Mth.cos(ang) * 6);
				int my = Places.top(level, mx, mz, false);
				if (Math.abs(my - fy) <= 1 && level.getFluidState(new BlockPos(mx, my - 1, mz)).isEmpty() && Species.MOUSE.on()) {
					Mouse mouse = new Mouse(level, mx + 0.5, my, mz + 0.5, mx + 0.5, mz + 0.5).ambient();
					if (Critters.addReaction(mouse)) {
						fox.hunting(mouse);
					}
				}
				Critters.add(fox);
			}
			case TRACKS -> {
				if (!surfaceOk || !Env.snowy(biome) || R.nextInt(3) != 0) return;
				boolean foxPrints = R.nextInt(3) == 0;
				double tx = ringX;
				double tz = ringZ;
				float heading = R.nextFloat() * Mth.TWO_PI;
				int n = foxPrints ? 18 : 9;
				double stride = foxPrints ? 0.45 : 1.1;
				java.util.List<double[]> path = new java.util.ArrayList<>();
				for (int i = 0; i < n; i++) {
					heading += (R.nextFloat() - 0.5F) * 0.5F;
					tx += Mth.sin(heading) * stride;
					tz += Mth.cos(heading) * stride;
					BlockPos g = new BlockPos(Mth.floor(tx), Places.top(level, Mth.floor(tx), Mth.floor(tz), false), Mth.floor(tz));
					BlockState at = level.getBlockState(g);
					BlockState below = level.getBlockState(g.below());
					if (!(at.is(Blocks.SNOW) || below.is(Blocks.SNOW_BLOCK) || below.is(Blocks.POWDER_SNOW))) break;
					double y = g.getY() + (at.is(Blocks.SNOW) ? at.getCollisionShape(level, g).max(Direction.Axis.Y) : 0.0);
					path.add(new double[] {tx, y, tz, heading});
				}
				if (path.size() >= 4) {
					double[] first = path.get(0);
					Critters.add(new Tracks(level, first[0], first[1], first[2], foxPrints, path.toArray(new double[0][])));
				}
			}
			case MOUSE -> {
				// Fields, farms and woods, mostly at dusk and night.
				if (!surfaceOk || Env.snowy(biome) || Env.dry(biome) || R.nextInt(day ? 25 : 3) != 0) return;
				ring(p, 4, 14);
				int mx = Mth.floor(ringX);
				int mz = Mth.floor(ringZ);
				int my = Places.top(level, mx, mz, false);
				BlockPos g = new BlockPos(mx, my, mz);
				BlockState below = level.getBlockState(g.below());
				if ((below.is(Blocks.GRASS_BLOCK) || below.is(Blocks.FARMLAND) || below.is(Blocks.PODZOL) || below.is(Blocks.COARSE_DIRT)) && level.getBlockState(g).getCollisionShape(level, g).isEmpty()) {
					Critters.add(new Mouse(level, mx + 0.5, my, mz + 0.5, mx + 0.5, mz + 0.5).ambient());
				}
			}
		}
	}

	/** A family of butterflies of one kind basking in a flower patch, each on a flower of its own. */
	private static boolean basking(ClientLevel level, BlockPos around) {
		if (baskingCount() >= 15) {
			return false;
		}
		java.util.List<BlockPos> free = Flowers.freeAround(level, around, 5);
		if (free.size() < 2) {
			return false;
		}
		// Keep to one clump: the flowers nearest a random one of them.
		BlockPos centre = free.get(R.nextInt(free.size()));
		free.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(centre)));
		Butterfly.Kind kind = Wildlife.butterfly(level, centre, R);
		int n = Math.min(free.size(), 2 + R.nextInt(4));
		for (int i = 0; i < n; i++) {
			Critters.addReaction(Butterfly.resting(level, free.get(i), kind));
		}
		return true;
	}

	private static int baskingCount() {
		int n = 0;
		for (dev.nature.client.critter.Critter c : Critters.of(Species.BUTTERFLY)) {
			if (c instanceof Butterfly b && b.basking()) {
				n++;
			}
		}
		return n;
	}

	private static boolean waterBeside(ClientLevel level, BlockPos pos) {
		for (Direction d : Direction.Plane.HORIZONTAL) {
			if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	private static BlockPos find(ClientLevel level, BlockPos center, int r, java.util.function.Predicate<BlockState> test) {
		for (int i = 0; i < 12; i++) {
			BlockPos p = center.offset(R.nextInt(r * 2 + 1) - r, R.nextInt(3) - 1, R.nextInt(r * 2 + 1) - r);
			if (test.test(level.getBlockState(p))) {
				return p;
			}
		}
		return null;
	}

	/** A bright light source (torch, lantern, glowstone...) near the player. */
	private static BlockPos findLight(ClientLevel level, Player p) {
		BlockPos base = p.blockPosition();
		for (int i = 0; i < 40; i++) {
			BlockPos q = base.offset(R.nextInt(33) - 16, R.nextInt(13) - 6, R.nextInt(33) - 16);
			BlockState st = level.getBlockState(q);
			if (st.getLightEmission() >= 12 && level.canSeeSky(q.above()) && level.getBlockState(q.above()).isAir()) {
				return q;
			}
		}
		return null;
	}

	private static boolean solidUnderside(ClientLevel level, BlockPos p) {
		BlockState st = level.getBlockState(p);
		BlockPos below = p.below();
		return (st.is(BlockTags.BASE_STONE_OVERWORLD) || st.is(BlockTags.DIRT) || st.is(Blocks.MOSS_BLOCK) || st.is(Blocks.DRIPSTONE_BLOCK))
			&& level.getBlockState(below).isAir() && level.getBrightness(LightLayer.BLOCK, below) < 5;
	}

	/** A cave ceiling with open air beneath it, near the player. */
	private static BlockPos findCeiling(ClientLevel level, Player p) {
		BlockPos base = p.blockPosition();
		for (int i = 0; i < 20; i++) {
			BlockPos q = base.offset(R.nextInt(29) - 14, R.nextInt(9) - 3, R.nextInt(29) - 14);
			if (q.distSqr(base) < 25 || !level.getBlockState(q).isAir()) {
				continue;
			}
			for (int up = 1; up < 10; up++) {
				BlockPos c = q.above(up);
				if (!level.getBlockState(c).isAir()) {
					if (solidUnderside(level, c)) {
						return c;
					}
					break;
				}
			}
		}
		return null;
	}

	private static BlockPos findDarkAir(ClientLevel level, Player p) {
		BlockPos base = p.blockPosition();
		for (int i = 0; i < 16; i++) {
			BlockPos q = base.offset(R.nextInt(25) - 12, R.nextInt(9) - 2, R.nextInt(25) - 12);
			if (q.distSqr(base) > 64 && level.getBlockState(q).isAir() && level.getBlockState(q.above()).isAir() && level.getBrightness(LightLayer.BLOCK, q) < 4) {
				return q;
			}
		}
		return null;
	}

	/** /nature spawn: put one (or a group) of a kind right in front of you, wherever you are. */
	public static int debugSpawn(Species s, Minecraft mc) {
		ClientLevel level = mc.level;
		Player p = mc.player;
		if (level == null || p == null) {
			return 0;
		}
		Vec3 look = p.getLookAngle();
		double ax = p.getX() + look.x * 4;
		double az = p.getZ() + look.z * 4;
		int gx = Mth.floor(ax);
		int gz = Mth.floor(az);
		int gy = Places.top(level, gx, gz, false);
		if (Math.abs(gy - p.getY()) > 6) {
			gy = Mth.floor(p.getY());
		}
		double fx = p.getX();
		double fz = p.getZ();
		BlockPos ground = new BlockPos(gx, gy, gz);
		Critter c = switch (s) {
			case BUTTERFLY -> new Butterfly(level, ax, p.getEyeY(), az, Wildlife.butterfly(level, ground, R));
			case MOTH -> new Butterfly(level, ax, p.getEyeY(), az, Butterfly.Kind.MOTH);
			case BEE -> new Bee(level, ax, p.getEyeY() - 0.5, az);
			case DRAGONFLY -> new Dragonfly(level, ax, p.getEyeY() - 0.5, az);
			case FIREFLY -> new Firefly(level, ax, p.getEyeY() - 0.4, az);
			case GLOWWORM -> {
				BlockPos c2 = null;
				for (int up = 1; up < 8 && c2 == null; up++) {
					BlockPos q = p.blockPosition().above(up);
					if (!level.getBlockState(q).isAir()) {
						c2 = q;
					}
				}
				yield c2 == null ? null : new Glowworm(level, c2);
			}
			case CRICKET -> new Cricket(level, ax, gy, az, fx, fz);
			case BEETLE -> new Beetle(level, ax, gy, az, R.nextBoolean(), fx, fz);
			case WORM -> new Worm(level, ax, gy, az);
			case SPIDER -> new Spider(level, ax, p.getY() + 3.5, az);
			case SONGBIRD -> Bird.sitting(level, new Vec3(ax, gy, az), Wildlife.songbird(level, ground, R));
			case CROW -> Bird.sitting(level, new Vec3(ax, gy, az), Bird.Kind.CROW);
			case OWL -> Bird.sitting(level, new Vec3(ax, gy, az), Bird.Kind.OWL);
			case STARLING -> {
				Bird.Flock flock = new Bird.Flock(260);
				for (int i = 0; i < 12; i++) {
					Bird b = Bird.sitting(level, new Vec3(ax + R.nextFloat() * 4 - 2, gy, az + R.nextFloat() * 4 - 2), Bird.Kind.STARLING);
					if (Critters.addReaction(b)) {
						b.joinFlock(flock);
					}
				}
				yield null;
			}
			case GULL -> Bird.sitting(level, new Vec3(ax, gy, az), Bird.Kind.GULL);
			case WOODPECKER -> {
				BlockPos log = Places.logNear(level, p.blockPosition(), 6, R);
				Critter w = null;
				if (log != null) {
					BlockPos at = log.above();
					for (Direction d : Direction.Plane.HORIZONTAL) {
						if (level.getBlockState(at).is(BlockTags.LOGS) && level.getBlockState(at.relative(d)).isAir()) {
							w = Bird.clinging(level, at, d);
							break;
						}
					}
				}
				yield w;
			}
			case HERON -> Bird.sitting(level, new Vec3(ax, gy, az), Bird.Kind.HERON);
			case DUCK -> {
				BlockPos w = Places.waterSurface(level, gx, gz);
				yield w == null ? null : new Duck(level, w.getX() + 0.5, w.getY() + 0.9, w.getZ() + 0.5, Duck.Kind.DRAKE);
			}
			case NEST -> {
				BlockPos leaf = null;
				for (int dx = -5; dx <= 5 && leaf == null; dx++) {
					for (int dz = -5; dz <= 5 && leaf == null; dz++) {
						for (int dy = -2; dy <= 6 && leaf == null; dy++) {
							BlockPos q = p.blockPosition().offset(dx, dy, dz);
							if (level.getBlockState(q).is(BlockTags.LEAVES) && level.getBlockState(q.above()).isAir()) {
								leaf = q;
							}
						}
					}
				}
				if (leaf == null) {
					leaf = ground.below();
				}
				Nest n = new Nest(level, leaf, Wildlife.songbird(level, leaf, R));
				Critters.addReaction(n);
				n.withParent();
				yield null;
			}
			case LADYBIRD -> new Ladybird(level, ax, gy, az);
			case ANTS -> new Ants(level, ax, gy, az, new double[][] {{ax, gy, az}, {ax + 1, gy, az + 0.5}, {ax + 2, gy, az + 0.2}, {ax + 3, gy, az + 1}});
			case SNAIL -> new Snail(level, ax, gy, az);
			case WISP -> new Wisp(level, ax, gy + 1.0, az);
			case TADPOLE -> {
				BlockPos w = Places.waterSurface(level, gx, gz);
				if (w != null) {
					for (int i = 0; i < 6; i++) {
						Critters.addReaction(new Tadpole(level, w.getX() + R.nextFloat(), w.getY() + 0.2 - Math.min(1, Places.waterDepth(level, w) - 1), w.getZ() + R.nextFloat()));
					}
				}
				yield null;
			}
			case KINGFISHER -> new Kingfisher(level, ax, p.getEyeY(), az, ax + 2, gy, az);
			case SWALLOW -> new Swallow(level, ax, gy + 2, az);
			case GEESE -> new Geese(level, p.getX() - look.x * 30, p.getY() + 14, p.getZ() - look.z * 30, (float) Mth.atan2(look.x, look.z));
			case HEDGEHOG -> new Hedgehog(level, ax, gy, az);
			case FOX -> {
				Fox f = new Fox(level, ax, gy, az, false);
				Mouse m = new Mouse(level, ax + look.x * 5, gy, az + look.z * 5, fx, fz).ambient();
				if (Critters.addReaction(m)) {
					f.hunting(m);
				}
				yield f;
			}
			case TRACKS -> {
				double[][] path = new double[8][];
				for (int i = 0; i < 8; i++) {
					path[i] = new double[] {ax + look.x * i, gy, az + look.z * i, Mth.atan2(look.x, look.z)};
				}
				yield new Tracks(level, ax, gy, az, R.nextBoolean(), path);
			}
			case BAT -> new Bat(level, ax, p.getEyeY(), az);
			case SQUIRREL -> new Squirrel(level, ax, gy, az, Wildlife.squirrel(level, ground, R));
			case MOUSE -> new Mouse(level, ax, gy, az, fx, fz);
			case HARE -> new Hare(level, ax, gy, az);
			case MOLE -> new Mole(level, ax, gy, az, fx, fz);
			case LIZARD -> new Lizard(level, ax, gy, az, true);
			case CRAB -> new Crab(level, ax, gy, az);
			case FROG -> new Frog(level, ax, gy, az);
			case FISH -> {
				BlockPos w = Places.waterSurface(level, gx, gz);
				if (w == null) {
					yield null;
				}
				for (int i = 0; i < 5; i++) {
					Critters.addReaction(new Fish(level, w.getX() + R.nextFloat(), w.getY() + 0.3 - Math.min(1, Places.waterDepth(level, w) - 1), w.getZ() + R.nextFloat(), Wildlife.fish(level, w, R)));
				}
				yield null;
			}
		};
		if (c != null) {
			return Critters.addReaction(c) ? 1 : 0;
		}
		return s == Species.STARLING || s == Species.FISH ? 1 : 0;
	}
}
