package io.github.opponentindicator.mixin;

import com.mojang.blaze3d.buffers.GpuBufferSlice;
import io.github.opponentindicator.render.IndicatorHud;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.util.memory.ObjectAllocator;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the exact camera matrices of each frame (including FOV, zoom and view bobbing). */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererMixin {
	@Inject(method = "render", at = @At("HEAD"))
	private void opponentindicator$captureMatrices(ObjectAllocator allocator, RenderTickCounter tickCounter,
			boolean renderBlockOutline, Camera camera, Matrix4f viewMatrix, Matrix4f projectionMatrix,
			Matrix4f cullProjectionMatrix, GpuBufferSlice fogBuffer, Vector4f fogColor, boolean renderSky,
			CallbackInfo ci) {
		IndicatorHud.captureFrame(camera.getCameraPos(), viewMatrix, projectionMatrix);
	}
}
