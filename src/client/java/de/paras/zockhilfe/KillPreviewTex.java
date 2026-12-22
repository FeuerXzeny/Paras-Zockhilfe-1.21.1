package de.paras.zockhilfe;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/** Lädt das Vorschau-Bild der festen Kill-Effekte als Textur hoch (höchstens 30-mal pro Sekunde). */
public final class KillPreviewTex {
	private static final Identifier ID = Identifier.fromNamespaceAndPath(ParasClient.MOD_ID, "kill_preview");
	private static KillPreview preview;
	private static NativeImage image;
	private static DynamicTexture texture;
	private static long last;
	private static int lastEffect = -1;
	private static boolean broken;

	private KillPreviewTex() {}

	/** Textur mit dem aktuellen Bild oder null, wenn das nicht geht. */
	public static Identifier get(int effect, int w, int h) {
		if (broken || w < 8 || h < 8) return null;
		try {
			boolean fresh = preview == null || preview.width() != w || preview.height() != h;
			if (fresh) {
				preview = new KillPreview(w, h);
				image = new NativeImage(w, h, false);
				texture = new DynamicTexture(() -> "paraszockhilfe_kill_preview", image);
				Minecraft.getInstance().getTextureManager().register(ID, texture); // gibt eine alte Textur selbst frei
			}
			long ms = System.currentTimeMillis();
			if (fresh || effect != lastEffect || ms - last >= 33 || ms < last) {
				last = ms; lastEffect = effect;
				int[] px = preview.frame(effect, ms);
				for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) image.setPixel(x, y, px[y * w + x]);
				texture.upload();
			}
			return ID;
		} catch (Throwable t) {
			broken = true;
			System.err.println("[Paras Zockhilfe] Kill-Vorschau geht nicht: " + t);
			return null;
		}
	}
}
