package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.paras.zockhilfe.Config;
import net.minecraft.client.renderer.ItemInHandRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skaliert/verschiebt NUR das Item in der Hand (renderItem), nicht die Arme. */
@Mixin(ItemInHandRenderer.class)
public class ItemInHandRendererMixin {
	@Unique private static PoseStack paras$undoPs;
	@Unique private static float paras$s, paras$ox, paras$oy, paras$oz;

	@ModifyVariable(method = "renderItem", at = @At("HEAD"), argsOnly = true, require = 0)
	private PoseStack paras$pose(PoseStack ps) {
		Config c = Config.get();
		if (c.handEnabled && ps != null && paras$undoPs == null) {
			paras$s = Math.max(0.05f, c.handScale);
			paras$ox = c.handX; paras$oy = c.handY; paras$oz = c.handZ;
			ps.translate(paras$ox, paras$oy, paras$oz);
			ps.scale(paras$s, paras$s, paras$s);
			paras$undoPs = ps;
		}
		return ps;
	}

	@Inject(method = "renderItem", at = @At("RETURN"), require = 0)
	private void paras$after(CallbackInfo ci) {
		if (paras$undoPs != null) {
			paras$undoPs.scale(1f / paras$s, 1f / paras$s, 1f / paras$s);
			paras$undoPs.translate(-paras$ox, -paras$oy, -paras$oz);
			paras$undoPs = null;
		}
	}
}
