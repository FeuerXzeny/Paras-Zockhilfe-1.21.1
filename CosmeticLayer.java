package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import org.joml.Quaternionf;

import java.util.List;

/** Zeichnet Cosmetics (aus einfarbigen Quadern) auf den Kopf des eigenen Spielers, über dem Helm. */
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
		final List<Cosmetics.Box> boxes = Cosmetics.boxes(c);
		matrices.pushPose();
		matrices.mulPose(new Quaternionf().rotationZYX(0f, yRot * 0.017453292f, xRot * 0.017453292f));
		queue.submitCustomGeometry(matrices, RenderTypes.debugFilledBox(), (pose, vc) -> {
			for (Cosmetics.Box b : boxes) {
				float minY = -0.5f - baseUp - (b.u() + b.h());
				box(pose, vc, b.x(), minY, b.z(), b.x() + b.w(), minY + b.h(), b.z() + b.d(), b.rgb(), b.bright());
			}
		});
		matrices.popPose();
	}

	private static int shade(int rgb, float f, boolean bright) {
		if (bright) f = Math.min(1f, f + 0.3f);
		int r = (int) (((rgb >> 16) & 255) * f), g = (int) (((rgb >> 8) & 255) * f), b = (int) ((rgb & 255) * f);
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	/** Quader mit einfacher Seiten-Schattierung (Oben hell, Unten dunkel). */
	private static void box(PoseStack.Pose pose, VertexConsumer v, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, boolean bright) {
		int top = shade(rgb, 1.0f, bright), side = shade(rgb, 0.8f, bright), side2 = shade(rgb, 0.68f, bright), bottom = shade(rgb, 0.5f, bright);
		// vorne (minZ)
		v.addVertex(pose, x0, y0, z0).setColor(side); v.addVertex(pose, x1, y0, z0).setColor(side);
		v.addVertex(pose, x1, y1, z0).setColor(side); v.addVertex(pose, x0, y1, z0).setColor(side);
		// hinten (maxZ)
		v.addVertex(pose, x1, y0, z1).setColor(side); v.addVertex(pose, x0, y0, z1).setColor(side);
		v.addVertex(pose, x0, y1, z1).setColor(side); v.addVertex(pose, x1, y1, z1).setColor(side);
		// links (minX)
		v.addVertex(pose, x0, y0, z1).setColor(side2); v.addVertex(pose, x0, y0, z0).setColor(side2);
		v.addVertex(pose, x0, y1, z0).setColor(side2); v.addVertex(pose, x0, y1, z1).setColor(side2);
		// rechts (maxX)
		v.addVertex(pose, x1, y0, z0).setColor(side2); v.addVertex(pose, x1, y0, z1).setColor(side2);
		v.addVertex(pose, x1, y1, z1).setColor(side2); v.addVertex(pose, x1, y1, z0).setColor(side2);
		// y1 ist im Modellraum "oben" (nach unten positiv): y0 = oben im Bild
		v.addVertex(pose, x0, y0, z0).setColor(top); v.addVertex(pose, x1, y0, z0).setColor(top);
		v.addVertex(pose, x1, y0, z1).setColor(top); v.addVertex(pose, x0, y0, z1).setColor(top);
		v.addVertex(pose, x0, y1, z1).setColor(bottom); v.addVertex(pose, x1, y1, z1).setColor(bottom);
		v.addVertex(pose, x1, y1, z0).setColor(bottom); v.addVertex(pose, x0, y1, z0).setColor(bottom);
	}
}
