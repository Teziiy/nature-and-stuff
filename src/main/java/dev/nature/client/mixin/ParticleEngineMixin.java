package dev.nature.client.mixin;

import dev.nature.client.Critters;
import net.minecraft.client.Camera;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the critters right after vanilla's particles. Client-side only. */
@Mixin(ParticleEngine.class)
public abstract class ParticleEngineMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void nature$extractCritters(ParticlesRenderState state, Frustum frustum, Camera camera, float partialTicks, CallbackInfo ci) {
		Critters.extract(state, frustum, camera, partialTicks);
	}
}
