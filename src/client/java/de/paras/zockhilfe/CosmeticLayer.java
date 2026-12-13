package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Quaternionf;

/** Zeichnet Cosmetics (aus Blöcken) auf den Kopf des eigenen Spielers, über dem Helm. */
public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final int FULL_BRIGHT = 15728880;

	public CosmeticLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	@Override
	public void submit(PoseStack matrices, SubmitNodeCollector queue, int light, AvatarRenderState state, float yRot, float xRot) {
		Config c = Config.get();
		Minecraft mc = Minecraft.getInstance();
		if (!Cosmetics.any(c) || mc.player == null || state.isInvisible) return;
		// nur der eigene Spieler: Position vergleichen
		double dx = state.x - mc.player.getX(), dy = state.y - mc.player.getY(), dz = state.z - mc.player.getZ();
		if (dx * dx + dy * dy + dz * dz > 0.6) return;

		float baseUp = Cosmetics.baseUp(c);
		matrices.pushPose();
		matrices.mulPose(new Quaternionf().rotationZYX(0f, yRot * 0.017453292f, xRot * 0.017453292f));
		for (Cosmetics.Box b : Cosmetics.boxes(c)) {
			matrices.pushPose();
			matrices.translate(b.x(), -0.5f - baseUp - (b.u() + b.h()), b.z());
			matrices.scale(b.w(), b.h(), b.d());
			queue.order(0).submitBlock(matrices, b.block().defaultBlockState(), b.bright() ? FULL_BRIGHT : light, OverlayTexture.NO_OVERLAY, 0);
			matrices.popPose();
		}
		matrices.popPose();
	}
}
