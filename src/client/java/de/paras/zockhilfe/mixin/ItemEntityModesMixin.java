package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.paras.zockhilfe.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Eigene Darstellungsarten fuer Items am Boden (3D/flach, zur Kamera, stehend, Schweben, Drehtempo). */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityModesMixin {
	/** Drehwinkel des Items: normal, zur Kamera oder gar nicht. */
	@Redirect(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"), require = 0)
	private float paras$spin(float ageInTicks, float bobOffset) {
		Config c = Config.get();
		if (!c.groundEnabled) return ageInTicks / 20.0f + bobOffset;
		int m = c.groundMode;
		if (m == 1 || m == 4) {
			Minecraft mc = Minecraft.getInstance();
			float yaw = mc.player != null ? mc.player.getYRot() : 0f;
			return (float) (Math.PI - Math.toRadians(yaw));
		}
		if (m == 2 || m == 5) return bobOffset;
		return ageInTicks / 20.0f * c.groundSpin + bobOffset;
	}

	/** Schweben auf/ab abschalten (Sinus = 0). */
	@Redirect(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;sin(F)F"), require = 0)
	private float paras$sin(float v) {
		Config c = Config.get();
		if (c.groundEnabled && !c.groundBob) return 0f;
		return (float) Math.sin(v);
	}

	/** Flach (2D): das Item wird in seiner Tiefe fast auf null gedrueckt. Die Pose wird danach vom Spiel wieder zurueckgesetzt. */
	@ModifyArg(method = "/.*/", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"),
			index = 0, require = 0)
	private PoseStack paras$flat(PoseStack ps) {
		Config c = Config.get();
		if (c.groundEnabled && c.groundMode >= 3 && ps != null) ps.scale(1f, 1f, 0.03f);
		return ps;
	}
}
