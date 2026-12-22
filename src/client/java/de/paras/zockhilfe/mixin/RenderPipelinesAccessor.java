package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Grundeinstellung "einfarbige Flächen" von Minecraft. */
@Mixin(RenderPipelines.class)
public interface RenderPipelinesAccessor {
	@Accessor("DEBUG_FILLED_SNIPPET")
	static RenderPipeline.Snippet paras$filled() { throw new AssertionError(); }
}
