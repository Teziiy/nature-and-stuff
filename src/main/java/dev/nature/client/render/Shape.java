package dev.nature.client.render;

import java.util.ArrayDeque;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Builds a critter's little voxel model out of square quads, the only shape the particle renderer
 * draws. Model units are texture pixels (1/16 block) times the critter's scale; +Z is the critter's
 * front, +Y up. A small transform stack lets heads, wings and tails pivot.
 *
 * Particle quads are one-sided (back faces culled) with the front on their local +Z side.
 */
public final class Shape {
	private static final Quaternionf FACE_PZ = new Quaternionf();
	private static final Quaternionf FACE_NZ = new Quaternionf().rotateY(Mth.PI);
	private static final Quaternionf FACE_PX = new Quaternionf().rotateY(Mth.HALF_PI);
	private static final Quaternionf FACE_NX = new Quaternionf().rotateY(-Mth.HALF_PI);
	private static final Quaternionf FACE_PY = new Quaternionf().rotateX(-Mth.HALF_PI);
	private static final Quaternionf FACE_NY = new Quaternionf().rotateX(Mth.HALF_PI);
	private static final Quaternionf FLIP = new Quaternionf().rotateY(Mth.PI);

	private QuadParticleRenderState state;
	private SingleQuadParticle.Layer layer;
	private Camera camera;
	private float scale;
	private int light;
	private final Vector3f pos = new Vector3f();
	private final Quaternionf rot = new Quaternionf();
	private final ArrayDeque<float[]> stack = new ArrayDeque<>();

	private final Vector3f tmp = new Vector3f();
	private final Quaternionf q = new Quaternionf();

	private TextureAtlasSprite white;
	private float wu0;
	private float wu1;
	private float wv0;
	private float wv1;

	/** Start a model at a camera-relative position. scale = blocks per model pixel. */
	public Shape begin(QuadParticleRenderState state, Camera camera, float x, float y, float z, float scale, int light) {
		this.state = state;
		this.camera = camera;
		this.layer = SingleQuadParticle.Layer.OPAQUE;
		this.pos.set(x, y, z);
		this.rot.identity();
		this.scale = scale;
		this.light = light;
		this.stack.clear();
		this.white = Sprites.white();
		// The inner half of the white sprite, so nothing bleeds in from atlas neighbours.
		this.wu0 = this.white.getU(0.25F);
		this.wu1 = this.white.getU(0.75F);
		this.wv0 = this.white.getV(0.25F);
		this.wv1 = this.white.getV(0.75F);
		return this;
	}

	public int light() {
		return this.light;
	}

	public void light(int light) {
		this.light = light;
	}

	public void translucent(boolean translucent) {
		this.layer = translucent ? SingleQuadParticle.Layer.TRANSLUCENT : SingleQuadParticle.Layer.OPAQUE;
	}

	public Shape push() {
		this.stack.push(new float[] {this.pos.x, this.pos.y, this.pos.z, this.rot.x, this.rot.y, this.rot.z, this.rot.w});
		return this;
	}

	public Shape pop() {
		float[] f = this.stack.pop();
		this.pos.set(f[0], f[1], f[2]);
		this.rot.set(f[3], f[4], f[5], f[6]);
		return this;
	}

	/** Move the origin, in model pixels along the current axes. */
	public Shape translate(float x, float y, float z) {
		this.tmp.set(x, y, z).mul(this.scale).rotate(this.rot);
		this.pos.add(this.tmp);
		return this;
	}

	public Shape rotateY(float rad) {
		if (rad != 0.0F) {
			this.rot.rotateY(rad);
		}
		return this;
	}

	public Shape rotateX(float rad) {
		if (rad != 0.0F) {
			this.rot.rotateX(rad);
		}
		return this;
	}

	public Shape rotateZ(float rad) {
		if (rad != 0.0F) {
			this.rot.rotateZ(rad);
		}
		return this;
	}

	/** A solid box (sizes in model pixels) centred at (cx, cy, cz), built from cubes, only outer faces drawn. */
	public void box(float cx, float cy, float cz, float sx, float sy, float sz, int rgb) {
		float s = Math.min(sx, Math.min(sy, sz));
		if (s <= 0.0F) {
			return;
		}
		int nx = Math.max(1, Mth.ceil(sx / s - 0.01F));
		int ny = Math.max(1, Mth.ceil(sy / s - 0.01F));
		int nz = Math.max(1, Mth.ceil(sz / s - 0.01F));
		float h = s * 0.5F;
		for (int i = 0; i < nx; i++) {
			float x = nx == 1 ? cx : cx - sx * 0.5F + h + (sx - s) * i / (nx - 1);
			for (int j = 0; j < ny; j++) {
				float y = ny == 1 ? cy : cy - sy * 0.5F + h + (sy - s) * j / (ny - 1);
				for (int k = 0; k < nz; k++) {
					float z = nz == 1 ? cz : cz - sz * 0.5F + h + (sz - s) * k / (nz - 1);
					if (i == nx - 1) face(x + h, y, z, FACE_PX, h, rgb);
					if (i == 0) face(x - h, y, z, FACE_NX, h, rgb);
					if (j == ny - 1) face(x, y + h, z, FACE_PY, h, rgb);
					if (j == 0) face(x, y - h, z, FACE_NY, h, rgb);
					if (k == nz - 1) face(x, y, z + h, FACE_PZ, h, rgb);
					if (k == 0) face(x, y, z - h, FACE_NZ, h, rgb);
				}
			}
		}
	}

	public void cube(float cx, float cy, float cz, float size, int rgb) {
		box(cx, cy, cz, size, size, size, rgb);
	}

	/** One shaded, white-textured square face. */
	private void face(float x, float y, float z, Quaternionf face, float half, int rgb) {
		this.q.set(this.rot).mul(face);
		// Light the face like a block side: tops brightest, bottoms darkest.
		this.tmp.set(0.0F, 0.0F, 1.0F).rotate(this.q);
		float nx = this.tmp.x;
		float ny = this.tmp.y;
		float nz = this.tmp.z;
		float shade = 0.62F * nx * nx + 0.82F * nz * nz + (ny > 0.0F ? 1.0F : 0.55F) * ny * ny;
		emit(x, y, z, this.q, half, this.wu0, this.wu1, this.wv0, this.wv1, shadeColor(rgb, shade, 1.0F));
	}

	/**
	 * A flat textured square of the given size (model pixels) lying in the current XY plane at the origin,
	 * shifted by (ox, oy). Two-sided plates add a back face so they show from both sides.
	 */
	public void plate(float ox, float oy, float size, TextureAtlasSprite sprite, int argb, boolean flipU, boolean twoSided) {
		float half = size * 0.5F;
		float u0 = flipU ? sprite.getU1() : sprite.getU0();
		float u1 = flipU ? sprite.getU0() : sprite.getU1();
		float v0 = sprite.getV0();
		float v1 = sprite.getV1();
		this.tmp.set(ox, oy, 0.0F).mul(this.scale).rotate(this.rot).add(this.pos);
		float x = this.tmp.x;
		float y = this.tmp.y;
		float z = this.tmp.z;
		emitAbs(x, y, z, this.rot, half * this.scale, u0, u1, v0, v1, argb);
		if (twoSided) {
			this.q.set(this.rot).mul(FLIP);
			emitAbs(x, y, z, this.q, half * this.scale, u1, u0, v0, v1, darken(argb, 0.85F));
		}
	}

	/** A camera-facing square (glows), size in model pixels, at the current origin + offset. */
	public void billboard(float ox, float oy, float oz, float size, TextureAtlasSprite sprite, int argb, int light) {
		this.tmp.set(ox, oy, oz).mul(this.scale).rotate(this.rot).add(this.pos);
		SingleQuadParticle.Layer old = this.layer;
		this.layer = SingleQuadParticle.Layer.TRANSLUCENT;
		this.state.add(this.layer, this.tmp.x, this.tmp.y, this.tmp.z, this.camera.rotation().x, this.camera.rotation().y,
			this.camera.rotation().z, this.camera.rotation().w, size * 0.5F * this.scale, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(), argb, light);
		this.layer = old;
	}

	/** Raw quad in camera-relative world space (for light pools and threads). */
	public void worldQuad(float x, float y, float z, Quaternionf rotation, float half, TextureAtlasSprite sprite, int argb, int light, boolean translucent) {
		this.state.add(translucent ? SingleQuadParticle.Layer.TRANSLUCENT : SingleQuadParticle.Layer.OPAQUE, x, y, z,
			rotation.x, rotation.y, rotation.z, rotation.w, half, sprite.getU0(), sprite.getU1(), sprite.getV0(), sprite.getV1(), argb, light);
	}

	/** Camera-relative position of a model point (for attaching threads etc.). */
	public Vector3f point(float x, float y, float z, Vector3f out) {
		return out.set(x, y, z).mul(this.scale).rotate(this.rot).add(this.pos);
	}

	private void emit(float x, float y, float z, Quaternionf rotation, float half, float u0, float u1, float v0, float v1, int argb) {
		this.tmp.set(x, y, z).mul(this.scale).rotate(this.rot).add(this.pos);
		emitAbs(this.tmp.x, this.tmp.y, this.tmp.z, rotation, half * this.scale, u0, u1, v0, v1, argb);
	}

	private void emitAbs(float x, float y, float z, Quaternionf rotation, float half, float u0, float u1, float v0, float v1, int argb) {
		this.state.add(this.layer, x, y, z, rotation.x, rotation.y, rotation.z, rotation.w, half, u0, u1, v0, v1, argb, this.light);
	}

	public static int shadeColor(int rgb, float shade, float alpha) {
		int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * shade));
		int g = Math.min(255, (int) (((rgb >> 8) & 0xFF) * shade));
		int b = Math.min(255, (int) ((rgb & 0xFF) * shade));
		int a = Math.clamp((int) (alpha * 255.0F), 0, 255);
		return a << 24 | r << 16 | g << 8 | b;
	}

	public static int darken(int argb, float f) {
		int a = argb >>> 24;
		int r = (int) (((argb >> 16) & 0xFF) * f);
		int g = (int) (((argb >> 8) & 0xFF) * f);
		int b = (int) ((argb & 0xFF) * f);
		return a << 24 | r << 16 | g << 8 | b;
	}

	/** Opaque ARGB from an RGB int. */
	public static int opaque(int rgb) {
		return 0xFF000000 | rgb;
	}
}
