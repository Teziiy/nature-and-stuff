package dev.nature.client;

import dev.nature.client.critter.Cricket;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Watches what you (and the world) are doing that isn't a block change: running through the woods,
 * shooting, lightning, fishing, hacking at a tree, wading through grass, the rain stopping.
 */
public final class Watcher {
	private static final RandomSource R = RandomSource.create();
	private static final IntOpenHashSet SEEN = new IntOpenHashSet();
	private static boolean wasSwinging;
	private static boolean hookInWater;
	private static int chopTicks;
	private static BlockPos chopping;
	private static boolean wasRaining;
	private static boolean wasThundering;
	private static int afterRain;

	private Watcher() {}

	public static boolean afterRain() {
		return afterRain > 0;
	}

	public static void reset() {
		SEEN.clear();
		chopping = null;
		hookInWater = false;
		afterRain = 0;
	}

	public static void tick(Minecraft mc) {
		ClientLevel level = mc.level;
		LocalPlayer p = mc.player;
		if (level == null || p == null || !NatureConfig.enabled) {
			return;
		}
		leafKick(level, p);
		loudThings(level, p);
		fishing(level, p);
		chopping(mc, level, p);
		grass(level, p);
		weather(level);
		boolean swing = mc.options.keyAttack.isDown();
		if (swing && !wasSwinging) {
			// Swinging your arm about shoos nearby crows and birds.
			Critters.scare(p.getX(), p.getY(), p.getZ(), 4.5, 0.6F);
		}
		wasSwinging = swing;
	}

	private static void leafKick(ClientLevel level, LocalPlayer p) {
		if (!NatureConfig.leafKick || !p.isSprinting() || !p.onGround() || R.nextInt(3) != 0) {
			return;
		}
		BlockPos feet = p.blockPosition();
		BlockState under = level.getBlockState(feet.below());
		BlockState at = level.getBlockState(feet);
		boolean litter = at.is(Blocks.LEAF_LITTER);
		if (!litter && !(under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.PODZOL) || under.is(Blocks.COARSE_DIRT) || under.is(Blocks.MOSS_BLOCK))) {
			return;
		}
		Holder<Biome> biome = level.getBiome(feet);
		ParticleOptions leaf;
		if (Env.is(biome, Biomes.CHERRY_GROVE)) {
			leaf = ParticleTypes.CHERRY_LEAVES;
		} else if (Env.is(biome, Biomes.PALE_GARDEN)) {
			leaf = ParticleTypes.PALE_OAK_LEAVES;
		} else if (litter || Env.wooded(biome) && leavesOverhead(level, feet)) {
			leaf = ColorParticleOption.create(ParticleTypes.TINTED_LEAVES, 0xFF000000 | BiomeColors.getAverageFoliageColor(level, feet));
		} else {
			return;
		}
		double back = -0.4;
		double x = p.getX() + Math.sin(Math.toRadians(p.getYRot())) * back * -1 + (R.nextFloat() - 0.5) * 0.6;
		double z = p.getZ() - Math.cos(Math.toRadians(p.getYRot())) * back * -1 + (R.nextFloat() - 0.5) * 0.6;
		level.addParticle(leaf, x, p.getY() + 0.1 + R.nextFloat() * 0.3, z, (R.nextFloat() - 0.5) * 0.1, 0.12, (R.nextFloat() - 0.5) * 0.1);
	}

	private static boolean leavesOverhead(ClientLevel level, BlockPos feet) {
		for (int i = 2; i < 14; i++) {
			if (level.getBlockState(feet.above(i)).is(BlockTags.LEAVES)) {
				return true;
			}
		}
		return false;
	}

	/** New arrows and lightning bolts startle everything around. */
	private static void loudThings(ClientLevel level, LocalPlayer p) {
		if (!NatureConfig.loudScares) {
			return;
		}
		if (SEEN.size() > 4096) {
			SEEN.clear();
		}
		for (Entity e : level.entitiesForRendering()) {
			if (e instanceof AbstractArrow arrow) {
				if (arrow.tickCount <= 2 && SEEN.add(e.getId()) && e.distanceToSqr(p) < 48 * 48) {
					Critters.scare(e.getX(), e.getY(), e.getZ(), 14.0, 1.2F);
					if (R.nextInt(2) == 0) {
						Reactions.burstFromTrees(level, e.blockPosition(), 10, 1 + R.nextInt(3), e.getX(), e.getY(), e.getZ());
					}
				}
			} else if (e instanceof LightningBolt && SEEN.add(e.getId())) {
				Critters.scare(e.getX(), e.getY(), e.getZ(), 48.0, 2.0F);
				Reactions.burstFromTrees(level, p.blockPosition(), 16, 3 + R.nextInt(4), e.getX(), e.getY(), e.getZ());
			}
		}
	}

	/** The bobber hitting the water sends fish darting away (they come back later). */
	private static void fishing(ClientLevel level, LocalPlayer p) {
		FishingHook hook = p.fishing;
		if (hook == null) {
			hookInWater = false;
			return;
		}
		boolean inWater = hook.isInWater();
		if (inWater && !hookInWater) {
			Critters.scare(hook.getX(), hook.getY(), hook.getZ(), 3.5, 1.0F);
		}
		hookInWater = inWater;
	}

	/** Hacking at a tree trunk: every so often something in the tree takes fright before it falls. */
	private static void chopping(Minecraft mc, ClientLevel level, LocalPlayer p) {
		HitResult hit = mc.hitResult;
		boolean hacking = mc.options.keyAttack.isDown() && hit instanceof BlockHitResult bhr && hit.getType() == HitResult.Type.BLOCK
			&& level.getBlockState(bhr.getBlockPos()).is(BlockTags.LOGS);
		if (!hacking) {
			chopping = null;
			chopTicks = 0;
			return;
		}
		BlockPos pos = ((BlockHitResult) hit).getBlockPos();
		if (!pos.equals(chopping)) {
			chopping = pos;
			chopTicks = 0;
		}
		if (chopTicks++ % 30 == 10 && R.nextFloat() < 0.5F) {
			Reactions.treeDisturbed(level, pos, p, 0.5F);
		}
	}

	/** Walking through grass in open country flushes out crickets. */
	private static void grass(ClientLevel level, LocalPlayer p) {
		if (!Species.CRICKET.on() || !Env.isDay(level) || Env.raining(level) || !p.onGround()) {
			return;
		}
		double speed = p.getDeltaMovement().horizontalDistance();
		if (speed < 0.05 || R.nextFloat() > 0.03F * (p.isSprinting() ? 2.0F : 1.0F)) {
			return;
		}
		Holder<Biome> biome = level.getBiome(p.blockPosition());
		if (!Env.grassy(biome)) {
			return;
		}
		// A grass tuft a couple of blocks ahead.
		double yaw = Math.toRadians(p.getYRot());
		double ax = p.getX() - Math.sin(yaw) * (1.5 + R.nextFloat() * 1.5) + (R.nextFloat() - 0.5) * 2;
		double az = p.getZ() + Math.cos(yaw) * (1.5 + R.nextFloat() * 1.5) + (R.nextFloat() - 0.5) * 2;
		BlockPos at = BlockPos.containing(ax, p.getY() + 0.2, az);
		BlockState st = level.getBlockState(at);
		if (st.is(Blocks.SHORT_GRASS) || st.is(Blocks.TALL_GRASS) || st.is(Blocks.SHORT_DRY_GRASS) || st.is(Blocks.TALL_DRY_GRASS) || st.is(Blocks.FERN)) {
			Critters.add(new Cricket(level, ax, at.getY() + 0.05, az, p.getX(), p.getZ()));
		}
	}

	private static void weather(ClientLevel level) {
		boolean raining = level.getRainLevel(1.0F) > 0.25F;
		if (wasRaining && !raining && NatureConfig.weather) {
			afterRain = 20 * 90; // worms surface for a minute and a half after the rain
		}
		wasRaining = raining;
		boolean thunder = level.isThundering();
		if (wasThundering && !thunder && NatureConfig.storms) {
			Spawner.afterStorm();
		}
		wasThundering = thunder;
		if (afterRain > 0) {
			afterRain--;
		}
	}
}
