package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
import de.paras.zockhilfe.ParasScaled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.world.entity.item.ItemEntity;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Items am Boden: Größe, Darstellung (3D / papierdünn 2D), Ausrichtung, Drehtempo und Schweben.
 *
 * Vanilla macht in submit(): Pose sichern -> nach oben schieben (inkl. Schweben) -> getSpin() -> drehen -> zeichnen.
 * Wir hängen uns an getSpin() (stabile Signatur), korrigieren dort das Schweben, drehen selbst und drücken
 * das Item flach. Vanilla dreht danach um 0 Grad. Die alten Hooks auf Mth.sin(F) und
 * PoseStack.mulPose(Quaternionf) passten nicht zur aktuellen Signatur und wurden still übersprungen.
 */
@Mixin(ItemEntityRenderer.class)
public class ItemEntityRendererMixin {
	@Unique private static final float PARAS_THIN = 0.02f;

	@Unique private static PoseStack paras$ps;
	@Unique private static ItemEntityRenderState paras$st;
	@Unique private static boolean paras$scaled;
	@Unique private static PoseStack paras$undoPs;
	@Unique private static float paras$undo = 1f;
	@Unique private static boolean paras$spinSeen;
	@Unique private static boolean paras$warned;
	@Unique private static int paras$submits;

	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void paras$extract(ItemEntity entity, ItemEntityRenderState state, float partial, CallbackInfo ci) {
		if ((Object) state instanceof ParasScaled sc) {
			sc.paras$setScale(Config.get().groundScaleFor(DropGuard.id(entity.getItem().getItem())));
		}
	}

	@ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true, require = 0)
	private PoseStack paras$pose(PoseStack ps) {
		paras$ps = ps;
		paras$scaled = false;
		paras$apply();
		return ps;
	}

	@ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true, require = 0)
	private ItemEntityRenderState paras$state(ItemEntityRenderState st) {
		paras$st = st;
		paras$apply();
		return st;
	}

	/** Größe anwenden, sobald PoseStack und State beide bekannt sind. */
	@Unique
	private static void paras$apply() {
		if (paras$ps == null || paras$st == null || paras$scaled) return;
		paras$scaled = true;
		if (!Config.get().groundEnabled) { paras$st = null; return; }
		float s = 1f;
		if ((Object) paras$st instanceof ParasScaled sc) s = sc.paras$getScale();
		if (Math.abs(s - 1f) > 0.001f && s > 0.05f) {
			paras$ps.pushPose();
			paras$ps.scale(s, s, s);
			paras$undoPs = paras$ps;
			paras$undo = s;
		}
		paras$st = null;
	}

	@Inject(method = "submit", at = @At("RETURN"), require = 0)
	private void paras$after(CallbackInfo ci) {
		if (paras$undoPs != null) {
			paras$undoPs.popPose();
			paras$undoPs = null;
		}
		paras$ps = null;
		paras$st = null;
		paras$scaled = false;
		if (!paras$warned && Config.get().groundEnabled && ++paras$submits > 200) {
			if (!paras$spinSeen) {
				System.err.println("[Paras Zockhilfe] Boden-Items: getSpin-Hook greift nicht - 2D/Schweben/Ausrichtung inaktiv.");
			} else {
				System.out.println("[Paras Zockhilfe] Boden-Items: Hook aktiv.");
			}
			paras$warned = true;
		}
	}

	@Redirect(method = "submit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;getSpin(FF)F"), require = 0)
	private float paras$spin(float ageInTicks, float bobOffset) {
		paras$spinSeen = true;
		float vanilla = ageInTicks / 20.0f + bobOffset;
		Config c = Config.get();
		PoseStack ps = paras$ps;
		if (!c.groundEnabled || ps == null) return vanilla;

		if (!c.groundBob) {
			ps.translate(0f, -(float) Math.sin(ageInTicks / 10.0f + bobOffset) * 0.1f, 0f);
		}

		int m = c.groundMode;
		float angle;
		if (m == 1 || m == 4) {
			Minecraft mc = Minecraft.getInstance();
			float yaw = mc.player != null ? mc.player.getYRot() : 0f;
			angle = (float) (Math.PI - Math.toRadians(yaw));
		} else if (m == 2 || m == 5) {
			angle = bobOffset;
		} else {
			angle = ageInTicks / 20.0f * c.groundSpin + bobOffset;
		}
		ps.mulPose(new Quaternionf().rotationY(angle));
		if (m >= 3) ps.scale(1f, 1f, PARAS_THIN);
		return 0f;
	}
}
