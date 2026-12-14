package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.LightLayer;

/**
 * A little cluster of bats hanging upside down from a cave ceiling, wrapped in their wings. They stir when
 * light comes near (you carrying a torch, or one placed close by) and flutter off if it gets too close.
 */
public class Roost extends Critter {
	private final int bats;
	private final float[] stir;
	private final float[] oStir;
	private final float[] spread;
	private boolean lit;

	public Roost(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z, Species.BAT);
		this.bats = 2 + this.random.nextInt(4);
		this.stir = new float[this.bats];
		this.oStir = new float[this.bats];
		this.spread = new float[this.bats * 2];
		for (int i = 0; i < this.bats; i++) {
			this.spread[i * 2] = rand(-0.4F, 0.4F);
			this.spread[i * 2 + 1] = rand(-0.4F, 0.4F);
		}
		this.lifetime = 20 * 60 * 6;
		this.setSize(0.8F, 0.4F);
	}

	private boolean lightNear() {
		Player p = Minecraft.getInstance().player;
		if (p != null && p.distanceToSqr(this.x, this.y, this.z) < 7 * 7) {
			var main = p.getMainHandItem().getItem();
			var off = p.getOffhandItem().getItem();
			if (main == Items.TORCH || off == Items.TORCH || main == Items.LANTERN || off == Items.LANTERN || main == Items.SOUL_TORCH || off == Items.SOUL_TORCH) {
				return true;
			}
		}
		return this.level.getBrightness(LightLayer.BLOCK, BlockPos.containing(this.x, this.y - 0.5, this.z)) > 7;
	}

	@Override
	protected void think() {
		if (this.age % 5 == 0) {
			this.lit = this.lightNear();
		}
		boolean light = this.lit;
		for (int i = 0; i < this.bats; i++) {
			this.oStir[i] = this.stir[i];
			float target = light ? 1.0F : 0.0F;
			this.stir[i] += (target - this.stir[i]) * 0.1F;
			this.stir[i] = Math.max(this.stir[i] * 0.995F, 0.0F);
		}
		if (this.isThreatened(3.0F) || (light && this.isThreatened(4.5F))) {
			this.flushOut();
		}
	}

	private void flushOut() {
		if (this.leaving) {
			return;
		}
		Player p = Minecraft.getInstance().player;
		double fx = p != null ? p.getX() : this.fearX;
		double fy = p != null ? p.getY() : this.fearY;
		double fz = p != null ? p.getZ() : this.fearZ;
		for (int i = 0; i < this.bats; i++) {
			dev.nature.client.Critters.addReaction(new Bat(this.level, this.x + this.spread[i * 2], this.y - 0.3, this.z + this.spread[i * 2 + 1]).burst(fx, fy, fz));
		}
		this.fadeSpeed = 1.0F;
		this.leave();
	}

	@Override
	protected void onScared(float strength) {
		if (strength >= 0.5F) {
			this.flushOut();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float f = 16.0F / (float) dev.nature.client.NatureConfig.size;
		for (int i = 0; i < this.bats; i++) {
			float st = Mth.lerp(pt, this.oStir[i], this.stir[i]);
			float twitch = st * Mth.sin(this.age * 0.6F + i * 2.0F) * 0.25F;
			s.push();
			s.translate(this.spread[i * 2] * f, 0.0F, this.spread[i * 2 + 1] * f);
			s.rotateY(i * 1.3F + st * Mth.sin(this.age * 0.1F + i) * 0.4F);
			// Hanging upside down: feet at the ceiling, wrapped body, head at the bottom.
			s.box(0.4F, -0.3F, 0.0F, 0.3F, 0.6F, 0.3F, 0x2A2420);
			s.box(-0.4F, -0.3F, 0.0F, 0.3F, 0.6F, 0.3F, 0x2A2420);
			s.box(0.0F, -2.0F, 0.0F, 2.2F, 3.0F, 1.8F, 0x2E2622);
			s.push();
			s.translate(0.0F, -1.6F, 0.0F);
			s.rotateZ(twitch);
			s.box(1.1F + st * 0.6F, 0.0F, 0.0F, 0.5F + st * 1.2F, 3.2F, 2.2F, 0x241E1A); // wings stir open a little
			s.box(-1.1F - st * 0.6F, 0.0F, 0.0F, 0.5F + st * 1.2F, 3.2F, 2.2F, 0x241E1A);
			s.pop();
			s.box(0.0F, -4.0F, 0.2F, 1.6F, 1.4F, 1.4F, 0x3A2E28);
			s.box(0.5F, -3.3F, 0.0F, 0.4F, 0.8F, 0.3F, 0x3A2E28);
			s.box(-0.5F, -3.3F, 0.0F, 0.4F, 0.8F, 0.3F, 0x3A2E28);
			if (st > 0.3F) {
				s.cube(0.4F, -4.2F, 0.95F, 0.25F, 0x101010);
				s.cube(-0.4F, -4.2F, 0.95F, 0.25F, 0x101010);
			}
			s.pop();
		}
	}
}
