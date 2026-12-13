package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.ParasScaled;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ItemEntityRenderState.class)
public class ItemEntityRenderStateMixin implements ParasScaled {
	@Unique private float paras$scale = 1f;

	@Override public float paras$getScale() { return paras$scale; }
	@Override public void paras$setScale(float scale) { this.paras$scale = scale; }
}
