package dev.nature.client.critter;

import dev.nature.client.Species;
import dev.nature.client.render.Shape;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** A cricket/grasshopper: springs out of the grass in long arcing jumps away from you, then hides. */
public class Cricket extends Walker {
	private final int color;
	private int jumps;
	private int wait;

	public Cricket(ClientLevel level, double x, double y, double z, double fx, double fz) {
		super(level, x, y, z, Species.CRICKET);
		this.color = this.random.nextBoolean() ? 0x6A9A3A : 0x8A7A48;
		this.fearX = fx;
		this.fearZ = fz;
		this.jumps = 2 + this.random.nextInt(3);
		this.stepHeight = 0.0;
		this.setSize(0.1F, 0.1F);
		this.wait = this.random.nextInt(4);
	}

	/** Sitting in the grass by itself (spawned, not disturbed): hops about until you come near. */
	public Cricket ambient() {
		this.ambient = true;
		this.jumps = 0;
		this.wait = 20 + this.random.nextInt(60);
		return this;
	}

	private boolean ambient;

	@Override
	protected void think() {
		this.physics();
		if (this.ambient && this.grounded) {
			if (this.isThreatened(3.0F)) {
				this.ambient = false;
				this.jumps = 2 + this.random.nextInt(2);
				this.wait = 0;
				Player p = net.minecraft.client.Minecraft.getInstance().player;
				if (p != null) {
					this.fearX = p.getX();
					this.fearZ = p.getZ();
				}
			} else {
				this.pitch = 0.0F;
				if (--this.wait <= 0) {
					this.yaw = rand(-Mth.PI, Mth.PI);
					this.hop(0.12, 0.22);
					this.wait = 40 + this.random.nextInt(120);
				}
				return;
			}
		}
		if (!this.grounded) {
			this.pitch = (float) Math.clamp(this.yd * 2.0, -0.6, 0.6);
			return;
		}
		this.pitch = 0.0F;
		if (this.wait > 0) {
			this.wait--;
			return;
		}
		if (this.jumps > 0) {
			Vec3 away = this.awayFromFear();
			this.yaw = (float) Mth.atan2(away.x, away.z) + rand(-0.7F, 0.7F);
			this.hop(0.22 + this.random.nextDouble() * 0.1, 0.32 + this.random.nextDouble() * 0.1);
			this.jumps--;
			this.wait = 6 + this.random.nextInt(14);
		} else {
			this.fadeSpeed = 0.08F;
			this.leave(); // hidden in the grass
		}
	}

	@Override
	protected void render(Shape s, float pt) {
		s.box(0.0F, 0.6F, 0.0F, 0.8F, 0.8F, 2.4F, this.color);
		s.cube(0.0F, 0.8F, 1.4F, 0.8F, dark(this.color, 0.8F));
		// Big folded hind legs.
		float kick = this.grounded ? 0.0F : 0.7F;
		for (int side = -1; side <= 1; side += 2) {
			s.push();
			s.translate(side * 0.5F, 0.8F, 0.1F);
			s.rotateX(-0.5F - kick);
			s.box(0.0F, 0.0F, -0.9F, 0.3F, 0.4F, 1.8F, dark(this.color, 0.75F));
			s.pop();
			s.box(side * 0.45F, 0.25F, 0.9F, 0.2F, 0.5F, 0.2F, dark(this.color, 0.7F));
		}
	}
}
