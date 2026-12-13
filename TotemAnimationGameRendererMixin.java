package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skaliert die Totem-Pop-Animation um die Bildschirmmitte (Zielmethode wird per Namensmuster gesucht). */
@Mixin(GameRenderer.class)
public class TotemAnimationGameRendererMixin {
	@Unique private static GuiGraphicsExtractor paras$g;

	@ModifyVariable(method = "/(?i)(render|extract).*itemactivation/", at = @At("HEAD"), argsOnly = true, require = 0)
	private GuiGraphicsExtractor paras$in(GuiGraphicsExtractor g) {
		Config c = Config.get();
		if (c.totemEnabled && g != null && paras$g == null) {
			Minecraft mc = Minecraft.getInstance();
			float cx = mc.getWindow().getGuiScaledWidth() / 2f, cy = mc.getWindow().getGuiScaledHeight() / 2f;
			g.pose().pushMatrix();
			g.pose().translate(cx, cy);
			g.pose().scale(Math.max(0.1f, c.totemScale));
			g.pose().translate(-cx, -cy);
			paras$g = g;
		}
		return g;
	}

	@Inject(method = "/(?i)(render|extract).*itemactivation/", at = @At("RETURN"), require = 0)
	private void paras$out(CallbackInfo ci) {
		if (paras$g != null) {
			paras$g.pose().popMatrix();
			paras$g = null;
		}
	}
}
