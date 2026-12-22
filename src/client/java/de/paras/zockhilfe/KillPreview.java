package de.paras.zockhilfe;

/** Bild für die Vorschau der festen Kill-Effekte: Boden, Himmel, Figur und darüber der echte Effekt. */
public final class KillPreview {
	private static final double EY = 2.6, EZ = 5.2;
	private static final double PAUSE = 0.7;
	private final KillRaster ras;
	private final int[] empty;

	public KillPreview(int w, int h) {
		ras = new KillRaster(w, h, 0, EY, EZ, 0, -15, Math.min(w, h) * 0.98, w / 2.0, h * 0.52);
		empty = new int[w * h];
		for (int y = 0; y < h; y++) {
			double f = y / (double) h;
			int c = 0xFF000000 | (int) (44 + 40 * f) << 16 | (int) (54 + 44 * f) << 8 | (int) (78 + 50 * f);
			for (int x = 0; x < w; x++) empty[y * w + x] = c;
		}
		ras.background(empty);
		for (int x = -9; x < 9; x++) for (int z = -9; z < 5; z++) {
			int c = ((x + z) & 1) == 0 ? 0xFF3A3638 : 0xFF33302F;
			ras.vertex(x, 0, z, c); ras.vertex(x + 1, 0, z, c); ras.vertex(x + 1, 0, z + 1, c); ras.vertex(x, 0, z + 1, c);
		}
		System.arraycopy(ras.render(-1, 0, 0), 0, empty, 0, empty.length);
	}

	public int width() { return ras.w; }
	public int height() { return ras.h; }

	/** ms = Uhrzeit; der Effekt läuft in Schleife mit kurzer Pause. */
	public int[] frame(int effect, long ms) {
		double all = KillShow.length(effect) + PAUSE;
		double t = ms % (long) (all * 1000) / 1000.0 - PAUSE * 0.6;
		ras.background(empty);
		double a = t < 0.15 ? 1 : Math.max(0, 1 - (t - 0.15) / 0.5);
		if (a > 0) {
			box(-0.25, 0, -0.02, 0.75, 0x4B5563, a); box(0.02, 0, 0.25, 0.75, 0x4B5563, a);
			box(-0.25, 0.75, 0.25, 1.42, 0x6B7280, a);
			box(-0.48, 0.72, -0.27, 1.42, 0x7C8594, a); box(0.27, 0.72, 0.48, 1.42, 0x7C8594, a);
			box(-0.23, 1.44, 0.23, 1.9, 0x9CA3AF, a);
		}
		return ras.render(effect, t, ms / (long) (all * 1000) * 7919 + 77);
	}

	private void box(double x0, double y0, double x1, double y1, int rgb, double a) {
		int c = (int) (255 * a) << 24 | (int) ((rgb >> 16 & 255) * a) << 16 | (int) ((rgb >> 8 & 255) * a) << 8 | (int) ((rgb & 255) * a);
		ras.vertex(x0, y0, 0, c); ras.vertex(x1, y0, 0, c); ras.vertex(x1, y1, 0, c); ras.vertex(x0, y1, 0, c);
	}
}
