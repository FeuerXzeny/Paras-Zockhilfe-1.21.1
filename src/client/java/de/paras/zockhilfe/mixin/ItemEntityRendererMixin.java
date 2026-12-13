package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
import de.paras.zockhilfe.ParasScaled;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Groesse von Items, die auf dem Boden liegen. */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
	@Unique private static PoseStack paras$ps;
	@Unique private static ItemEntityRenderState paras$st;
	@Unique private static PoseStack paras$undoPs;
	@Unique private static float paras$undo = 1f;

	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void paras$extract(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
		if ((Object) state instanceof ParasScaled sc) {
			sc.paras$setScale(Config.get().groundScaleFor(DropGuard.id(entity.getItem().getItem())));
		}
	}

	@ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true, require = 0)
	private PoseStack paras$pose(PoseStack ps) {
		paras$ps = ps;
		paras$apply();
		return ps;
	}

	@ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true, require = 0)
	private ItemEntityRenderState paras$state(ItemEntityRenderState st) {
		paras$st = st;
		paras$apply();
		return st;
	}

	@Unique
	private static void paras$apply() {
		if (paras$ps == null || paras$st == null) return;
		float s = 1f;
		if ((Object) paras$st instanceof ParasScaled sc) s = sc.paras$getScale();
		if (Math.abs(s - 1f) > 0.001f && s > 0.05f) {
			paras$ps.scale(s, s, s);
			paras$undoPs = paras$ps;
			paras$undo = s;
		}
		paras$ps = null;
		paras$st = null;
	}

	@Inject(method = "submit", at = @At("RETURN"), require = 0)
	private void paras$after(CallbackInfo ci) {
		if (paras$undoPs != null) {
			paras$undoPs.scale(1f / paras$undo, 1f / paras$undo, 1f / paras$undo);
			paras$undoPs = null;
		}
	}
}
