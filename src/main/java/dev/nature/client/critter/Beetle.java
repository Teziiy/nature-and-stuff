package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Beetles and woodlice: scurry out from under what you broke, zig-zag away and burrow out of sight. */
public class Beetle extends Walker {
	private final boolean woodlouse;
	private final int color;
	private int run;

	public Beetle(ClientLevel level, double x, double y, double z, boolean woodlouse, double fx, double fz) {
		super(level, x, y, z, Species.BEETLE);
		this.woodlouse = woodlouse;
		this.color = woodlouse ? 0x6A6A70 : (this.random.nextBoolean() ? 0x1C1C22 : 0x1E3A2A);
		this.fearX = fx;
		this.fearZ = fz;
		this.run = 25 + this.random.nextInt(35);
		this.stepHeight = 0.0;
		this.setSize(0.12F, 0.08F);
		Vec3 away = this.awayFromFear();
		this.yaw = (float) Mth.atan2(away.x, away.z) + rand(-1.0F, 1.0F);
	}

	/** Wandering about by itself (spawned, not disturbed). */
	public Beetle ambient() {
		this.ambient = true;
		return this;
	}

	private boolean ambient;
	private int pauseTicks;

	@Override
	protected void think() {
		if (this.ambient) {
			if (this.isThreatened(2.2F)) {
				this.ambient = false;
				Player p = net.minecraft.client.Minecraft.getInstance().player;
				if (p != null) {
					this.fearX = p.getX();
					this.fearZ = p.getZ();
					Vec3 away = this.awayFromFear();
					this.yaw = (float) Mth.atan2(away.x, away.z);
				}
				this.run = 20 + this.random.nextInt(20);
				return;
			}
			if (this.pauseTicks > 0) {
				this.pauseTicks--;
				this.physics();
				return;
			}
			this.anim += 0.9F;
			if (this.random.nextInt(10) == 0) {
				this.yaw += rand(-0.6F, 0.6F);
			}
			this.run(this.woodlouse ? 0.02 : 0.03);
			if (this.physics()) {
				this.yaw += Mth.PI * 0.5F * (this.random.nextBoolean() ? 1 : -1);
			}
			if (this.random.nextInt(80) == 0) {
				this.pauseTicks = 20 + this.random.nextInt(60);
			}
			return;
		}
		if (this.run > 0) {
			this.run--;
			this.anim += 1.8F;
			if (this.random.nextInt(6) == 0) {
				this.yaw += rand(-0.8F, 0.8F);
			}
			this.run(this.woodlouse ? 0.05 : 0.08);
			if (this.physics()) {
				this.yaw += Mth.PI * 0.5F * (this.random.nextBoolean() ? 1 : -1);
			}
		} else {
			// Dig in: sink into the ground and vanish.
			this.physics();
			this.fadeSpeed = 0.06F;
			this.leave();
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		if (this.woodlouse) {
			for (int i = 0; i < 4; i++) {
				s.box(0.0F, 0.4F, 0.9F - i * 0.6F, 1.3F - i * 0.1F, 0.7F, 0.55F, i % 2 == 0 ? this.color : dark(this.color, 0.85F));
			}
		} else {
			s.box(0.0F, 0.45F, -0.2F, 1.3F, 0.8F, 1.8F, this.color);
			s.box(0.0F, 0.85F, -0.2F, 0.1F, 0.1F, 1.7F, dark(this.color, 0.6F)); // wing-case seam
			s.cube(0.0F, 0.4F, 0.95F, 0.7F, dark(this.color, 0.8F));
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int leg = 0; leg < 3; leg++) {
				float swing = Mth.sin(a + leg * 2.1F + (side > 0 ? Mth.PI : 0)) * 0.25F;
				s.box(side * 0.75F, 0.15F, 0.5F - leg * 0.6F + swing, 0.5F, 0.15F, 0.15F, 0x141414);
			}
		}
	}
}
