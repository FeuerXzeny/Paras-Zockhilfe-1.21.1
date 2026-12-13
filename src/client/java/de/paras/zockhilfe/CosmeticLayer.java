package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Quaternionf;

import java.util.List;

/** Zeichnet Cosmetics (eigene Formen) auf den Kopf des eigenen Spielers, über dem Helm. */
public class CosmeticLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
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

		final float baseUp = Cosmetics.baseUp(c);
		final List<Cosmetics.Shape> shapes = Cosmetics.shapes(c);
		matrices.pushPose();
		matrices.mulPose(new Quaternionf().rotationZYX(0f, yRot * 0.017453292f, xRot * 0.017453292f));
		queue.order(0).submitCustomGeometry(matrices, RenderTypes.debugFilledBox(), (pose, vc) -> Cosmetics.emit(pose, vc, shapes, baseUp));
		matrices.popPose();
	}
}
