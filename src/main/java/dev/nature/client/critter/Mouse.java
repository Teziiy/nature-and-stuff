package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A field mouse: darts out of cut grass in quick zig-zag scurries and vanishes into cover. */
public class Mouse extends Walker {
	private int dash;
	private int pause;
	private int dashes;

	/** Something carried in its mouth. */
	public enum Snack { NONE, CHEESE, GRAPES }

	private Snack snack = Snack.NONE;
	private boolean chef;

	/** Dress it up (the gallery capture shows each one). */
	public Mouse dressed(Snack snack, boolean chef) {
		this.snack = snack;
		this.chef = chef;
		return this;
	}

	public Mouse(ClientLevel level, double x, double y, double z, double fx, double fz) {
		super(level, x, y, z, Species.MOUSE);
		if (dev.nature.client.NatureConfig.mouseSnacks && this.random.nextInt(4) == 0) {
			this.snack = this.random.nextInt(5) < 3 ? Snack.CHEESE : Snack.GRAPES;
		}
		this.chef = dev.nature.client.NatureConfig.chefHats && this.random.nextInt(12) == 0;
		this.fearX = fx;
		this.fearZ = fz;
		this.dashes = 3 + this.random.nextInt(3);
		this.setSize(0.15F, 0.12F);
		this.startDash();
	}

	private void startDash() {
		Vec3 away = this.awayFromFear();
		this.yaw = (float) Mth.atan2(away.x, away.z) + rand(-0.8F, 0.8F);
		this.dash = 8 + this.random.nextInt(10);
	}

	/** Foraging by itself (spawned, not disturbed). */
	public Mouse ambient() {
		this.ambient = true;
		this.dash = 0;
		this.pause = 20;
		return this;
	}

	private boolean ambient;

	@Override
	protected void think() {
		if (this.ambient) {
			this.physics();
			if (this.isThreatened(3.5F)) {
				this.ambient = false;
				Player p = net.minecraft.client.Minecraft.getInstance().player;
				if (p != null) {
					this.fearX = p.getX();
					this.fearZ = p.getZ();
				}
				this.dashes = 3 + this.random.nextInt(3);
				this.startDash();
				return;
			}
			if (this.dash > 0) {
				this.dash--;
				this.anim += 1.0F;
				this.run(0.07);
				if (this.physics()) {
					this.yaw += rand(-2.0F, 2.0F);
				}
			} else if (--this.pause <= 0) {
				this.yaw += rand(-1.5F, 1.5F);
				this.dash = 4 + this.random.nextInt(8);
				this.pause = 20 + this.random.nextInt(50);
			}
			return;
		}
		if (this.dash > 0) {
			this.dash--;
			this.anim += 1.4F;
			this.run(0.2);
			if (this.physics()) {
				this.yaw += rand(-2.0F, 2.0F);
			}
			if (this.dash == 0) {
				this.pause = 4 + this.random.nextInt(14);
				this.dashes--;
			}
		} else {
			this.physics();
			if (this.dashes <= 0) {
				this.fadeSpeed = 0.15F;
				this.leave();
			} else if (--this.pause <= 0 || this.isThreatened(3.0F)) {
				this.startDash();
			}
		}
	}

	@Override
	protected void onScared(float strength) {
		this.startDash();
	}

	@Override
	protected void render(Shape s, float pt) {
		int fur = 0x8A7060;
		float a = Mth.lerp(pt, this.oAnim, this.anim);
		s.box(0.0F, 1.0F, 0.0F, 1.8F, 1.6F, 2.8F, fur);
		s.box(0.0F, 1.1F, 1.8F, 1.4F, 1.3F, 1.4F, fur);
		s.cube(0.0F, 0.9F, 2.6F, 0.5F, 0xD09090);
		s.cube(0.7F, 2.0F, 1.6F, 0.8F, 0xC89A8A);
		s.cube(-0.7F, 2.0F, 1.6F, 0.8F, 0xC89A8A);
		s.cube(0.55F, 1.5F, 2.25F, 0.35F, 0x101010);
		s.cube(-0.55F, 1.5F, 2.25F, 0.35F, 0x101010);
		for (int i = 0; i < 5; i++) {
			s.cube(Mth.sin(a * 0.5F + i) * 0.2F * i, 0.7F + i * 0.05F, -1.6F - i * 0.5F, 0.35F, 0xC0908A);
		}
		float leg = Mth.sin(a) * 0.4F;
		s.box(0.6F, 0.2F, 0.8F + leg, 0.4F, 0.4F, 0.4F, 0xC0908A);
		s.box(-0.6F, 0.2F, 0.8F - leg, 0.4F, 0.4F, 0.4F, 0xC0908A);
		s.box(0.6F, 0.2F, -0.8F - leg, 0.4F, 0.4F, 0.5F, 0xC0908A);
		s.box(-0.6F, 0.2F, -0.8F + leg, 0.4F, 0.4F, 0.5F, 0xC0908A);
		if (this.snack == Snack.CHEESE) {
			// A wedge of cheese held crosswise in its mouth, holes and all.
			s.box(-0.3F, 0.9F, 3.2F, 1.8F, 1.3F, 1.1F, 0xF2C84A);
			s.box(1.0F, 0.75F, 3.2F, 0.9F, 0.9F, 1.1F, 0xF2C84A);
			s.box(1.65F, 0.6F, 3.2F, 0.5F, 0.5F, 1.1F, 0xF2C84A);
			s.box(-0.5F, 1.56F, 3.2F, 1.6F, 0.1F, 1.0F, 0xF8D870); // rind top
			s.cube(-0.6F, 1.0F, 3.78F, 0.4F, 0xD8A030);
			s.cube(0.3F, 0.7F, 3.78F, 0.3F, 0xD8A030);
			s.cube(1.1F, 0.9F, 3.78F, 0.3F, 0xD8A030);
		} else if (this.snack == Snack.GRAPES) {
			// A little bunch of grapes dangling from the stalk in its mouth.
			s.box(0.0F, 1.0F, 3.0F, 0.2F, 0.6F, 0.2F, 0x5A7A2A);
			s.box(0.35F, 1.2F, 3.0F, 0.6F, 0.2F, 0.4F, 0x6A9A34); // leaf
			// Three on top, two below, one at the tip.
			float[][] g = {{-0.45F, 0.5F}, {0.0F, 0.55F}, {0.45F, 0.5F}, {-0.22F, 0.05F}, {0.22F, 0.05F}, {0.0F, -0.4F}};
			for (int i = 0; i < g.length; i++) {
				s.cube(g[i][0], g[i][1], 3.05F + (i % 2) * 0.12F, 0.55F, i % 3 == 0 ? 0x7A3A8E : 0x62287A);
			}
		}
		if (this.chef) {
			// A tiny white chef's hat: band, then the puffed-up top.
			s.box(0.0F, 2.05F, 1.75F, 1.1F, 0.55F, 1.1F, 0xF0F0EE);
			s.box(0.0F, 2.75F, 1.75F, 1.6F, 0.9F, 1.6F, 0xF8F8F6);
			s.box(0.0F, 3.3F, 1.75F, 1.2F, 0.3F, 1.2F, 0xFFFFFF);
		}
	}
}
