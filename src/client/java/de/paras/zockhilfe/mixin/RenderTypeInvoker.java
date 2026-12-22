package de.paras.zockhilfe.mixin;

import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Zugriff, um eine eigene Zeichen-Art für die Kill-Effekte anzulegen. */
@Mixin(RenderType.class)
public interface RenderTypeInvoker {
	@Invoker("create")
	static RenderType paras$create(String name, RenderSetup setup) { throw new AssertionError(); }
}
