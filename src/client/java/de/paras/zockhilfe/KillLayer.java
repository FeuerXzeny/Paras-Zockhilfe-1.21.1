package de.paras.zockhilfe;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.paras.zockhilfe.mixin.RenderPipelinesAccessor;
import de.paras.zockhilfe.mixin.RenderTypeInvoker;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/**
 * Zeichen-Art der festen Kill-Effekte: Licht wird addiert, Dunkles deckt ab, gezeichnet in fester Reihenfolge.
 * Klappt das nicht (z. B. durch eine andere Mod), wird die normale durchsichtige Art benutzt.
 */
final class KillLayer {
	private static RenderType type;
	private static boolean own;

	private KillLayer() {}

	static RenderType type() {
		if (type != null) return type;
		try {
			RenderPipeline pipe = RenderPipeline.builder(RenderPipelinesAccessor.paras$filled())
					.withLocation(Identifier.fromNamespaceAndPath(ParasClient.MOD_ID, "pipeline/kill_show"))
					.withBlend(BlendFunction.TRANSLUCENT_PREMULTIPLIED_ALPHA)
					.withDepthWrite(false)
					.withCull(false)
					.build();
			type = RenderTypeInvoker.paras$create("paraszockhilfe_kill_show", RenderSetup.builder(pipe).createRenderSetup());
			own = true;
		} catch (Throwable t) {
			System.err.println("[Paras Zockhilfe] Eigene Zeichen-Art geht nicht, nehme die normale: " + t);
			type = RenderTypes.debugFilledBox();
		}
		return type;
	}

	/** Punkte landen relativ zu dx/dy/dz (Gegner minus Kamera). */
	static KillShow.Sink sink(VertexConsumer vc, PoseStack.Pose pose, double dx, double dy, double dz) {
		return (x, y, z, c) -> vc.addVertex(pose, (float) (x + dx), (float) (y + dy), (float) (z + dz)).setColor(own ? c : normal(c));
	}

	/** Licht-Farbe in eine normale durchsichtige Farbe umrechnen (nur für den Notfall). */
	private static int normal(int c) {
		int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255, a = Math.max(c >>> 24, Math.max(r, Math.max(g, b)));
		return a == 0 ? 0 : a << 24 | r * 255 / a << 16 | g * 255 / a << 8 | b * 255 / a;
	}
}
