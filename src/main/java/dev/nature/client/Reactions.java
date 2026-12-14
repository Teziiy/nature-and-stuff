package dev.nature.client;

import dev.nature.client.critter.Bat;
import dev.nature.client.critter.Bee;
import dev.nature.client.critter.Beetle;
import dev.nature.client.critter.Bird;
import dev.nature.client.critter.Butterfly;
import dev.nature.client.critter.Crab;
import dev.nature.client.critter.Cricket;
import dev.nature.client.critter.Critter;
import dev.nature.client.critter.Frog;
import dev.nature.client.critter.Mole;
import dev.nature.client.critter.Mouse;
import dev.nature.client.critter.Spider;
import dev.nature.client.critter.Squirrel;
import dev.nature.client.critter.Worm;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What the wildlife does when blocks around you change: chopped trees, dug soil, mined caves, cut grass. */
public final class Reactions {
	private static final RandomSource RANDOM = RandomSource.create();
	private static long lastTick = -1;
	private static int removedThisTick;
	private static boolean explodedThisTick;

	private Reactions() {}

	public static void blockChanged(ClientLevel level, BlockPos pos, BlockState old, BlockState now) {
		Minecraft mc = Minecraft.getInstance();
		Player player = mc.player;
		if (player == null || mc.level != level || !NatureConfig.enabled || NatureClient.reactionsMuted) {
			return;
		}
		double range = NatureConfig.range + 8.0;
		if (player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > range * range) {
			return;
		}
		boolean broken = !old.isAir() && (now.isAir() || (!now.getFluidState().isEmpty() && old.getFluidState().isEmpty()));
		boolean placed = (old.isAir() || old.canBeReplaced()) && !now.isAir() && now.getBlock() != old.getBlock();

		if (broken) {
			long tick = level.getGameTime();
			if (tick != lastTick) {
				lastTick = tick;
				removedThisTick = 0;
				explodedThisTick = false;
			}
			if (++removedThisTick >= 6 && !explodedThisTick) {
				explodedThisTick = true;
				explosion(level, pos);
			}
			Critters.scare(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 3.0, 0.5F);
			brokenBlock(level, pos, old, player);
		} else if (placed) {
			Critters.scare(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2.0, 0.3F);
			if (now.is(BlockTags.SMALL_FLOWERS)) {
				flowerPlanted(level, pos);
			}
			if (now.is(BlockTags.CROPS) && level.getBlockState(pos.below()).is(Blocks.FARMLAND)) {
				Visitors.planted(level, pos, player);
			}
		} else {
			// Tilling soil.
			if (now.is(Blocks.FARMLAND) && (old.is(Blocks.DIRT) || old.is(Blocks.GRASS_BLOCK) || old.is(Blocks.DIRT_PATH) || old.is(Blocks.COARSE_DIRT))) {
				float chance = Env.rainingAt(level, pos.above()) ? 0.8F : 0.45F;
				int n = RANDOM.nextFloat() < chance ? 1 + RANDOM.nextInt(2) : 0;
				for (int i = 0; i < n; i++) {
					Critters.addReaction(new Worm(level, pos.getX() + 0.3 + RANDOM.nextFloat() * 0.4, pos.getY() + 0.94, pos.getZ() + 0.3 + RANDOM.nextFloat() * 0.4));
				}
				Visitors.tilled(level, pos, player);
				Visitors.dug(level, pos, player);
			}
			// Opening an old door or trapdoor can disturb whatever was living in the frame.
			if ((now.is(BlockTags.DOORS) || now.is(BlockTags.TRAPDOORS)) && now.hasProperty(BlockStateProperties.OPEN) && old.hasProperty(BlockStateProperties.OPEN)
				&& now.getValue(BlockStateProperties.OPEN) && !old.getValue(BlockStateProperties.OPEN)
				&& !(now.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) && now.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER)) {
				Visitors.door(level, pos, player);
			}
			// A bell or note block set off by redstone.
			if ((now.is(Blocks.NOTE_BLOCK) || now.is(Blocks.BELL)) && now.hasProperty(BlockStateProperties.POWERED) && old.hasProperty(BlockStateProperties.POWERED)
				&& now.getValue(BlockStateProperties.POWERED) && !old.getValue(BlockStateProperties.POWERED)) {
				Visitors.ring(level, pos);
			}
			// A gate swinging open frightens birds on the fence.
			if (now.is(BlockTags.FENCE_GATES) && now.hasProperty(BlockStateProperties.OPEN) && old.hasProperty(BlockStateProperties.OPEN)
				&& now.getValue(BlockStateProperties.OPEN) != old.getValue(BlockStateProperties.OPEN)) {
				Critters.scare(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 7.0, 1.0F);
			}
		}
		// Anything changing at the water's edge startles the fish.
		if (nextToWater(level, pos)) {
			Critters.scare(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 4.5, 1.0F);
		}
	}

	private static boolean nextToWater(ClientLevel level, BlockPos pos) {
		for (Direction d : Direction.values()) {
			if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	private static void brokenBlock(ClientLevel level, BlockPos pos, BlockState old, Player player) {
		Holder<Biome> biome = level.getBiome(pos);
		double px = player.getX();
		double pz = player.getZ();
		double cx = pos.getX() + 0.5;
		double cy = pos.getY();
		double cz = pos.getZ() + 0.5;

		if (old.is(BlockTags.LOGS)) {
			boolean loose = !level.getBlockState(pos.above()).is(BlockTags.LOGS) && !level.getBlockState(pos.below()).is(BlockTags.LOGS)
				&& Places.leavesAround(level, pos, 2, 3).isEmpty();
			if (loose) {
				bugs(level, pos, player, 0.5F, true);
			} else {
				treeDisturbed(level, pos, player, 1.0F);
			}
			return;
		}
		if (old.is(BlockTags.LEAVES)) {
			if (RANDOM.nextFloat() < 0.12F * NatureConfig.treeLife && Env.overworld(level)) {
				Critters.addReaction(Bird.burst(level, pos, Wildlife.treeBird(level, pos, RANDOM), px, player.getY(), pz));
			}
			float spider = Env.is(biome, Biomes.DARK_FOREST, Biomes.PALE_GARDEN) || Env.isNight(level) ? 0.12F : 0.03F;
			if (RANDOM.nextFloat() < spider) {
				dropSpider(level, pos);
			}
			return;
		}
		if (old.is(Blocks.COBWEB)) {
			if (RANDOM.nextFloat() < 0.7F) {
				Critters.addReaction(new Spider(level, cx, pos.getY() + 1.0, cz));
			}
			return;
		}
		if (old.is(BlockTags.DIRT) || old.is(Blocks.FARMLAND) || old.is(Blocks.DIRT_PATH) || old.is(Blocks.CLAY)) {
			if (RANDOM.nextFloat() < 0.16F) {
				BlockPos spot = groundNear(level, pos, 3);
				if (spot != null && !Critters.anyNear(Species.MOLE, cx, cy, cz, 6)) {
					Critters.addReaction(new Mole(level, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5, px, pz));
				}
			}
			Visitors.dug(level, pos, player);
			float worm = Env.rainingAt(level, pos.above()) ? 0.55F : 0.25F;
			if (RANDOM.nextFloat() < worm) {
				BlockPos spot = groundNear(level, pos, 1);
				if (spot != null) {
					Critters.addReaction(new Worm(level, spot.getX() + 0.2 + RANDOM.nextFloat() * 0.6, spot.getY() + 1.0, spot.getZ() + 0.2 + RANDOM.nextFloat() * 0.6));
				}
			}
			if (RANDOM.nextFloat() < 0.06F) {
				bugs(level, pos, player, 1.0F, false);
			}
			return;
		}
		if (old.is(BlockTags.BASE_STONE_OVERWORLD) || old.is(Blocks.COBBLESTONE) || old.is(Blocks.GRAVEL) || old.is(Blocks.MOSSY_COBBLESTONE)) {
			if (!level.canSeeSky(pos.above())) {
				// Did that open into a cave?
				int air = 0;
				BlockPos open = null;
				for (Direction d : Direction.values()) {
					BlockPos n = pos.relative(d);
					if (level.getBlockState(n).isAir() && level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, n) < 6) {
						BlockPos far = n.relative(d);
						if (level.getBlockState(far).isAir()) {
							air++;
							open = far;
						}
					}
				}
				float chance = air > 0 ? 0.12F : 0.01F;
				if (open != null && RANDOM.nextFloat() < chance && Species.BAT.on()) {
					int n = 1 + RANDOM.nextInt(3);
					for (int i = 0; i < n; i++) {
						Critters.addReaction(new Bat(level, open.getX() + 0.5, open.getY() + 0.5, open.getZ() + 0.5).burst(px, player.getY(), pz));
					}
				}
			} else if (RANDOM.nextFloat() < 0.15F) {
				bugs(level, pos, player, 1.0F, RANDOM.nextBoolean());
			}
			return;
		}
		if (old.is(BlockTags.SAND)) {
			boolean shore = biome.is(BiomeTags.IS_BEACH) || nearWater(level, pos, 4);
			if (shore && RANDOM.nextFloat() < 0.3F && !Env.snowy(biome)) {
				BlockPos spot = sandNear(level, pos);
				if (spot != null) {
					Critters.addReaction(new Crab(level, spot.getX() + 0.5, spot.getY() + 1.0, spot.getZ() + 0.5).fleeFrom(px, pz));
				}
			}
			return;
		}
		if (old.is(Blocks.SHORT_GRASS) || old.is(Blocks.TALL_GRASS) || old.is(Blocks.FERN) || old.is(Blocks.LARGE_FERN) || old.is(Blocks.BUSH)
			|| old.is(Blocks.SHORT_DRY_GRASS) || old.is(Blocks.TALL_DRY_GRASS) || old.is(Blocks.SWEET_BERRY_BUSH)) {
			if (RANDOM.nextFloat() < 0.1F) {
				Critters.addReaction(new Mouse(level, cx, cy + 0.05, cz, px, pz));
			}
			if (Env.isDay(level) && RANDOM.nextFloat() < (Env.grassy(biome) ? 0.3F : 0.12F)) {
				int n = 1 + RANDOM.nextInt(2);
				for (int i = 0; i < n; i++) {
					Critters.addReaction(new Cricket(level, cx + RANDOM.nextFloat() - 0.5, cy + 0.05, cz + RANDOM.nextFloat() - 0.5, px, pz));
				}
			}
			return;
		}
		if (old.is(BlockTags.FLOWERS)) {
			Critters.scare(cx, cy, cz, 5.0, 1.0F);
			boolean beeCountry = Env.is(biome, Biomes.FLOWER_FOREST, Biomes.MEADOW, Biomes.SUNFLOWER_PLAINS, Biomes.CHERRY_GROVE) || hiveNear(level, pos);
			if (Env.isDay(level) && RANDOM.nextFloat() < (beeCountry ? 0.45F : 0.12F)) {
				int n = 1 + RANDOM.nextInt(beeCountry ? 3 : 1);
				for (int i = 0; i < n; i++) {
					Critters.addReaction(new Bee(level, cx + RANDOM.nextFloat() - 0.5, cy + 0.5, cz + RANDOM.nextFloat() - 0.5).angry());
				}
			}
			return;
		}
		if (old.is(Blocks.LILY_PAD) || old.is(Blocks.MANGROVE_ROOTS)) {
			if (RANDOM.nextFloat() < 0.4F) {
				Critter frog = new Frog(level, cx, cy + 0.1, cz);
				frog.scare(px, player.getY(), pz, 1.0F);
				Critters.addReaction(frog);
			}
		}
	}

	/**
	 * A tree was chopped (strength 1) or is being hacked at (less): birds burst out of its leaves, a
	 * squirrel may scramble down the trunk, and everything nearby takes fright.
	 */
	public static void treeDisturbed(ClientLevel level, BlockPos log, Player player, float strength) {
		if (!NatureConfig.enabled || !Env.overworld(level)) {
			return;
		}
		Critters.scare(log.getX() + 0.5, log.getY() + 1.0, log.getZ() + 0.5, 10.0 * strength, strength);
		List<BlockPos> leaves = Places.leavesAround(level, log.above(2), 4, 8);
		if (leaves.isEmpty()) {
			return; // a log house, not a tree
		}
		Collections.shuffle(leaves, new java.util.Random(RANDOM.nextLong()));
		double life = NatureConfig.treeLife;
		int birds = 0;
		float roll = RANDOM.nextFloat();
		if (strength >= 1.0F) {
			birds = roll < 0.55F * life ? 1 + RANDOM.nextInt(Math.max(1, (int) Math.round(3 * life))) : 0;
		} else if (roll < 0.35F * life) {
			birds = 1;
		}
		for (int i = 0; i < birds && i < leaves.size(); i++) {
			Critters.addReaction(Bird.burst(level, leaves.get(i), Wildlife.treeBird(level, leaves.get(i), RANDOM), player.getX(), player.getY(), player.getZ()));
		}
		Holder<Biome> biome = level.getBiome(log);
		if (Env.wooded(biome) && !Env.snowy(biome) && Env.isDay(level) && RANDOM.nextFloat() < 0.3F * life * strength) {
			// Scramble down the trunk on the side away from the player.
			BlockPos start = log;
			for (int i = 0; i < 4 && level.getBlockState(start.above()).is(BlockTags.LOGS); i++) {
				start = start.above();
			}
			Direction away = Direction.getApproximateNearest(log.getX() + 0.5 - player.getX(), 0, log.getZ() + 0.5 - player.getZ());
			if (away.getAxis().isVertical() || !level.getBlockState(start.relative(away)).isAir()) {
				away = null;
				for (Direction d : Direction.Plane.HORIZONTAL) {
					if (level.getBlockState(start.relative(d)).isAir()) {
						away = d;
						break;
					}
				}
			}
			if (away != null && start.getY() > log.getY()) {
				Squirrel s = Squirrel.onTrunk(level, start, away, false, Wildlife.squirrel(level, start, RANDOM));
				s.scare(player.getX(), player.getY(), player.getZ(), 0.0F);
				Critters.addReaction(s);
			}
		}
	}

	/** Lots of blocks went at once: an explosion. Everything for a long way scatters. */
	private static void explosion(ClientLevel level, BlockPos pos) {
		if (!NatureConfig.loudScares) {
			return;
		}
		Critters.scare(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 28.0, 2.0F);
		burstFromTrees(level, pos, 12, 3 + RANDOM.nextInt(4), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
	}

	/** Birds fly out of tree tops around a point (explosions, gunshots of arrows, lightning). */
	public static void burstFromTrees(ClientLevel level, BlockPos around, int radius, int count, double fx, double fy, double fz) {
		if (!Species.SONGBIRD.on() || !Env.overworld(level)) {
			return;
		}
		for (int i = 0; i < count * 4 && count > 0; i++) {
			int x = around.getX() + RANDOM.nextInt(radius * 2 + 1) - radius;
			int z = around.getZ() + RANDOM.nextInt(radius * 2 + 1) - radius;
			int y = Places.top(level, x, z, true) - 1;
			BlockPos p = new BlockPos(x, y, z);
			if (level.getBlockState(p).is(BlockTags.LEAVES)) {
				Critters.addReaction(Bird.burst(level, p, Wildlife.treeBird(level, p, RANDOM), fx, fy, fz));
				count--;
			}
		}
	}

	private static void flowerPlanted(ClientLevel level, BlockPos pos) {
		if (!Env.isDay(level) || Env.raining(level) || !Species.BUTTERFLY.on()) {
			return;
		}
		// An existing butterfly comes over, or a new one arrives from a little way off.
		for (Critter c : Critters.of(Species.BUTTERFLY)) {
			if (c instanceof Butterfly b && c.distanceTo(pos) < 16 && RANDOM.nextBoolean()) {
				b.attractTo(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
				return;
			}
		}
		if (RANDOM.nextFloat() < 0.5F) {
			double a = RANDOM.nextDouble() * Math.PI * 2;
			Butterfly b = new Butterfly(level, pos.getX() + 0.5 + Math.cos(a) * 9, pos.getY() + 3, pos.getZ() + 0.5 + Math.sin(a) * 9, Wildlife.butterfly(level, pos, RANDOM));
			b.attractTo(pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5);
			Critters.addReaction(b);
		}
	}

	private static void bugs(ClientLevel level, BlockPos pos, Player player, float amount, boolean woodlice) {
		BlockPos spot = pos;
		// They run on whatever surface is under the broken block.
		BlockPos below = pos.below();
		if (level.getBlockState(below).getCollisionShape(level, below).isEmpty()) {
			return;
		}
		int n = (int) ((2 + RANDOM.nextInt(4)) * amount);
		for (int i = 0; i < n; i++) {
			Critters.addReaction(new Beetle(level, spot.getX() + 0.2 + RANDOM.nextFloat() * 0.6, spot.getY() + 0.01, spot.getZ() + 0.2 + RANDOM.nextFloat() * 0.6,
				woodlice || RANDOM.nextInt(3) == 0, player.getX(), player.getZ()));
		}
	}

	private static void dropSpider(ClientLevel level, BlockPos pos) {
		// From the underside of a leaf block near the broken one.
		for (int i = 0; i < 8; i++) {
			BlockPos p = pos.offset(RANDOM.nextInt(5) - 2, RANDOM.nextInt(3), RANDOM.nextInt(5) - 2);
			if (level.getBlockState(p).is(BlockTags.LEAVES) && level.getBlockState(p.below()).isAir() && level.getBlockState(p.below(2)).isAir()) {
				Critters.addReaction(new Spider(level, p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
				return;
			}
		}
	}

	/** A soil block with air above near pos, not pos itself. */
	private static BlockPos groundNear(ClientLevel level, BlockPos pos, int r) {
		for (int i = 0; i < 16; i++) {
			BlockPos p = pos.offset(RANDOM.nextInt(r * 2 + 1) - r, RANDOM.nextInt(3) - 1, RANDOM.nextInt(r * 2 + 1) - r);
			if (p.equals(pos)) {
				continue;
			}
			BlockState st = level.getBlockState(p);
			if ((st.is(BlockTags.DIRT) || st.is(Blocks.FARMLAND)) && level.getBlockState(p.above()).isAir()) {
				return p;
			}
		}
		return null;
	}

	private static BlockPos sandNear(ClientLevel level, BlockPos pos) {
		for (int i = 0; i < 16; i++) {
			BlockPos p = pos.offset(RANDOM.nextInt(5) - 2, RANDOM.nextInt(3) - 1, RANDOM.nextInt(5) - 2);
			if (!p.equals(pos) && level.getBlockState(p).is(BlockTags.SAND) && level.getBlockState(p.above()).isAir()) {
				return p;
			}
		}
		return null;
	}

	private static boolean nearWater(ClientLevel level, BlockPos pos, int r) {
		for (int i = 0; i < 24; i++) {
			BlockPos p = pos.offset(RANDOM.nextInt(r * 2 + 1) - r, RANDOM.nextInt(3) - 2, RANDOM.nextInt(r * 2 + 1) - r);
			if (level.getFluidState(p).is(FluidTags.WATER)) {
				return true;
			}
		}
		return false;
	}

	private static boolean hiveNear(ClientLevel level, BlockPos pos) {
		for (BlockPos p : BlockPos.betweenClosed(pos.offset(-6, -3, -6), pos.offset(6, 6, 6))) {
			if (level.getBlockState(p).is(BlockTags.BEEHIVES)) {
				return true;
			}
		}
		return false;
	}
}
