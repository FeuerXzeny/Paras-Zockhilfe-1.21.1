package de.paras.zockhilfe;

/** Rechnet einen festen Kill-Effekt in ein kleines Bild (für die Vorschau im Menü). Gleiche Mischung wie in der Welt. */
public final class KillRaster implements KillShow.Sink {
	public final int w, h;
	/** Fertiges Bild (ARGB, deckend). */
	public final int[] px;
	private final float[] r, g, b;
	private final double ex, ey, ez, cosY, sinY, cosP, sinP, focal, midX, midY;
	private final double[] q = new double[4 * 3];
	private final int[] qc = new int[4];
	private int n;

	/** eye = Kamera (Füße des Gegners = 0), yaw/pitch in Grad (yaw 0 = Blick nach -Z), focal = Pixel pro Block in 1 Block Abstand. */
	public KillRaster(int w, int h, double ex, double ey, double ez, double yaw, double pitch, double focal, double midX, double midY) {
		this.w = w; this.h = h; this.ex = ex; this.ey = ey; this.ez = ez; this.focal = focal; this.midX = midX; this.midY = midY;
		double y = Math.toRadians(yaw), p = Math.toRadians(pitch);
		cosY = Math.cos(y); sinY = Math.sin(y); cosP = Math.cos(p); sinP = Math.sin(p);
		px = new int[w * h]; r = new float[w * h]; g = new float[w * h]; b = new float[w * h];
	}

	public void background(int[] argb) {
		for (int i = 0; i < argb.length; i++) { r[i] = argb[i] >> 16 & 255; g[i] = argb[i] >> 8 & 255; b[i] = argb[i] & 255; }
	}

	public int[] render(int effect, double t, long seed) {
		n = 0;
		KillShow.draw(this, effect, t, seed, ex, ey, ez);
		for (int i = 0; i < px.length; i++) px[i] = 0xFF000000 | c(r[i]) << 16 | c(g[i]) << 8 | c(b[i]);
		return px;
	}

	private static int c(float v) { return v <= 0 ? 0 : v >= 255 ? 255 : (int) (v + 0.5f); }

	@Override
	public void vertex(double x, double y, double z, int argb) {
		double dx = x - ex, dy = y - ey, dz = z - ez;
		double cx = dx * cosY + dz * sinY, cz = dx * sinY - dz * cosY; // cz = nach vorne
		q[n * 3] = cx; q[n * 3 + 1] = dy * cosP - cz * sinP; q[n * 3 + 2] = cz * cosP + dy * sinP;
		qc[n] = argb;
		if (++n == 4) { n = 0; tri(0, 1, 2); tri(0, 2, 3); }
	}

	/** Dreieck, vorne an der Kamera abgeschnitten. Jeder Eckpunkt: x, y, Tiefe, a, r, g, b. */
	private void tri(int i0, int i1, int i2) {
		double[][] in = {corner(i0), corner(i1), corner(i2)}, v = new double[4][];
		int m = 0;
		final double near = 0.05;
		for (int i = 0; i < 3; i++) {
			double[] a = in[i], c = in[(i + 1) % 3];
			if (a[2] >= near) v[m++] = a;
			if ((a[2] >= near) != (c[2] >= near)) {
				double f = (near - a[2]) / (c[2] - a[2]);
				double[] s = new double[7];
				for (int k = 0; k < 7; k++) s[k] = a[k] + (c[k] - a[k]) * f;
				v[m++] = s;
			}
		}
		if (m < 3) return;
		for (int i = 0; i < m; i++) { v[i][0] = midX + v[i][0] * focal / v[i][2]; v[i][1] = midY - v[i][1] * focal / v[i][2]; }
		fill(v[0], v[1], v[2]);
		if (m == 4) fill(v[0], v[2], v[3]);
	}

	private double[] corner(int i) {
		int c = qc[i];
		return new double[]{q[i * 3], q[i * 3 + 1], q[i * 3 + 2], c >>> 24, c >> 16 & 255, c >> 8 & 255, c & 255};
	}

	private void fill(double[] a, double[] d, double[] e) {
		double area = (d[0] - a[0]) * (e[1] - a[1]) - (d[1] - a[1]) * (e[0] - a[0]);
		if (Math.abs(area) < 1e-7) return;
		int y0 = (int) Math.max(0, Math.ceil(Math.min(a[1], Math.min(d[1], e[1])) - 0.5)), y1 = (int) Math.min(h - 1, Math.ceil(Math.max(a[1], Math.max(d[1], e[1])) - 0.5) - 1);
		double s1x = (e[1] - a[1]) / area, s1y = -(e[0] - a[0]) / area, s2x = -(d[1] - a[1]) / area, s2y = (d[0] - a[0]) / area;
		for (int y = y0; y <= y1; y++) {
			double py = y + 0.5, lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
			double[][] ed = {a, d, d, e, e, a};
			for (int k = 0; k < 6; k += 2) {
				double[] u = ed[k], v = ed[k + 1];
				if (u[1] > v[1]) { u = ed[k + 1]; v = ed[k]; } // immer gleich herum rechnen: keine Lücken zwischen Nachbarn
				if ((u[1] <= py) == (v[1] <= py)) continue;
				double x = u[0] + (v[0] - u[0]) * (py - u[1]) / (v[1] - u[1]);
				lo = Math.min(lo, x); hi = Math.max(hi, x);
			}
			int x0 = (int) Math.max(0, Math.ceil(lo - 0.5)), x1 = (int) Math.min(w - 1, Math.ceil(hi - 0.5) - 1);
			if (x1 < x0) continue;
			double ox = x0 + 0.5 - a[0], oy = py - a[1], f1 = ox * s1x + oy * s1y, f2 = ox * s2x + oy * s2y;
			float ca = (float) (a[3] + (d[3] - a[3]) * f1 + (e[3] - a[3]) * f2), da = (float) ((d[3] - a[3]) * s1x + (e[3] - a[3]) * s2x);
			float cr = (float) (a[4] + (d[4] - a[4]) * f1 + (e[4] - a[4]) * f2), dr = (float) ((d[4] - a[4]) * s1x + (e[4] - a[4]) * s2x);
			float cg = (float) (a[5] + (d[5] - a[5]) * f1 + (e[5] - a[5]) * f2), dg = (float) ((d[5] - a[5]) * s1x + (e[5] - a[5]) * s2x);
			float cb = (float) (a[6] + (d[6] - a[6]) * f1 + (e[6] - a[6]) * f2), db = (float) ((d[6] - a[6]) * s1x + (e[6] - a[6]) * s2x);
			for (int x = x0, i = y * w + x0; x <= x1; x++, i++) {
				float k = 1 - ca / 255f;
				r[i] = Math.min(255, r[i] * k + cr); g[i] = Math.min(255, g[i] * k + cg); b[i] = Math.min(255, b[i] * k + cb);
				ca += da; cr += dr; cg += dg; cb += db;
			}
		}
	}
}
