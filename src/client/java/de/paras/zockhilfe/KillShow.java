package de.paras.zockhilfe;

/**
 * Feste Kill-Effekte: Schwarzes Loch, Sonnenfinsternis, Gewitter, TNT und Supernova.
 * Farben, Größe und Dauer sind absichtlich nicht einstellbar.
 *
 * Hier steckt nur Mathe (kein Minecraft): alles wird als Vierecke in fester Reihenfolge an eine Ausgabe gegeben.
 * Koordinaten: Füße des Gegners = 0/0/0, Einheit Blöcke. Farben sind "premultiplied":
 * leuchten() addiert Licht (Alpha fast 0), decken() deckt normal ab.
 */
public final class KillShow {
	/** Nummer des ersten festen Effekts in den Einstellungen (0-5 sind die einstellbaren). */
	public static final int FIRST = 6;
	public static final String[] NAMES = {"Schwarzes Loch", "Sonnenfinsternis", "Gewitter", "TNT", "Supernova"};
	/** Länge in Sekunden. */
	private static final double[] LENGTH = {2.3, 2.6, 1.3, 2.0, 2.7};

	public interface Sink { void vertex(double x, double y, double z, int argb); }

	public static boolean is(int effect) { return effect >= FIRST && effect < FIRST + NAMES.length; }
	public static double length(int effect) { return LENGTH[effect - FIRST]; }

	private final Sink out;
	private final double camX, camY, camZ;
	private final long seed;

	private KillShow(Sink out, double camX, double camY, double camZ, long seed) {
		this.out = out; this.camX = camX; this.camY = camY; this.camZ = camZ; this.seed = seed;
	}

	/** Zeichnet den Effekt zur Zeit t (Sekunden). cam = Kamera relativ zum Gegner. */
	public static void draw(Sink out, int effect, double t, long seed, double camX, double camY, double camZ) {
		if (!is(effect) || t < 0 || t >= length(effect)) return;
		KillShow k = new KillShow(out, camX, camY, camZ, seed);
		switch (effect - FIRST) {
			case 0 -> k.blackHole(t);
			case 1 -> k.eclipse(t);
			case 2 -> k.storm(t);
			case 3 -> k.tnt(t);
			default -> k.nova(t);
		}
	}

	// ------------------------------------------------------------ Schwarzes Loch

	private static final int[] DISC = {0xFFFFFF, 0xFFE9B0, 0xFFB45A, 0xFF7FA0, 0xC45CFF, 0x8A3CFF};

	private void blackHole(double t) {
		double end = LENGTH[0];
		double grow = outBack(ramp(t, 0, 0.32)), close = ramp(t, end - 0.35, end - 0.08);
		double s = grow * (1 - close * close);
		double fade = 1 - ramp(t, end - 0.45, end - 0.1);
		double cy = 1.15, r = 0.6 * s;
		dim(0.10 * Math.min(1, grow) * fade);
		at(0, cy, 0);
		// dunkler, lilafarbener Rauch dahinter
		for (int i = 0; i < 7; i++) {
			double a = rnd(i, 1) * 6.283, d = 0.35 + rnd(i, 2) * 0.6;
			smoke(Math.cos(a + t * 0.4) * d, 0.75 + Math.sin(a) * 0.35, 0.8 + rnd(i, 3) * 0.5, 0x1A1030, 0.26 * s * fade);
		}
		disc(t, s, fade, cy, false);
		at(0, cy, 0);
		// gebogenes Licht über dem Loch
		arch(r * 1.78, 0.03, 0x7A4AD8, 0.30 * fade);
		arch(r * 1.50, 0.055, 0xFFB890, 0.60 * fade);
		arch(r * 1.27, 0.03, 0xF3DCFF, 0.75 * fade);
		glow(0, 0, r * 2.1, 0xFFD9B8, 0.45 * fade);
		glow(-r * 1.15, -r * 0.12, r * 0.95, 0xFFF3DC, 0.95 * fade);
		glow(r * 1.15, -r * 0.12, r * 0.95, 0xFFF3DC, 0.95 * fade);
		// das Loch selbst
		hole(r, 0x000000, 1);
		circle(r * 1.05, 0.032, 0xFFFFFF, 1.0 * fade);
		circle(r * 1.13, 0.03, 0xFFE2FF, 0.55 * fade);
		disc(t, s, fade, cy, true);
		streaks(t, fade, cy);
		// am Ende fällt alles in sich zusammen
		double f = bump(t, end - 0.28, end - 0.14, end);
		if (f > 0) { at(0, cy, 0); glow(0, 0, 1.5 * f + 0.2, 0xF3DCFF, 1.6 * f); flare(1.8 * f, 0.05, 0xFFFFFF, f); }
	}

	/** Leuchtende Scheibe; front = nur die Hälfte vor dem Loch, sonst nur die dahinter. */
	private void disc(double t, double s, double fade, double y, boolean front) {
		double cl = Math.max(1e-4, Math.hypot(camX, camZ)), fx = camX / cl, fz = camZ / cl;
		tiltX = fx * TILT; tiltZ = fz * TILT;
		final int seg = 72;
		// helle Mitte mit Wirbeln
		for (int ring = 0; ring < 6; ring++) {
			double r0 = (0.70 + ring * 0.11) * s, r1 = r0 + 0.13 * s;
			for (int i = 0; i < seg; i++) {
				double a0 = 6.28318 * i / seg, a1 = 6.28318 * (i + 1) / seg, am = (a0 + a1) / 2;
				if ((Math.cos(am) * fx + Math.sin(am) * fz > 0) != front) continue;
				double w0 = swirl(a0, r0, t), w1 = swirl(a1, r0, t), v0 = swirl(a0, r1, t), v1 = swirl(a1, r1, t);
				double in = (1.05 - ring * 0.175) * fade, ou = (1.05 - (ring + 1) * 0.175) * fade;
				int ci = mix(0xFFFFFF, 0xFFC98A, ring / 6.0), co = mix(0xFFFFFF, 0xFFC98A, (ring + 1) / 6.0);
				flat(a0, a1, r0, r1, y, add(ci, in * w0), add(ci, in * w1), add(co, ou * v1), add(co, ou * v0));
			}
		}
		// feine Ringe
		double[] rr = {1.02, 1.22, 1.45, 1.72, 2.0, 2.35};
		for (int k = 0; k < rr.length; k++) {
			double r = rr[k] * s, w = 0.020 + k * 0.003;
			int c = DISC[Math.min(DISC.length - 1, k)];
			for (int i = 0; i < seg; i++) {
				double a0 = 6.28318 * i / seg, a1 = 6.28318 * (i + 1) / seg, am = (a0 + a1) / 2;
				if ((Math.cos(am) * fx + Math.sin(am) * fz > 0) != front) continue;
				int hot = add(c, (0.55 - k * 0.045) * fade), soft = add(c, 0.10 * fade), none = add(c, 0);
				flat(a0, a1, r - w, r + w, y, hot, hot, hot, hot);
				flat(a0, a1, r - w * 5, r - w, y, none, none, soft, soft);
				flat(a0, a1, r + w, r + w * 5, y, soft, soft, none, none);
			}
		}
		// Glitzerpunkte, die mitkreisen und dabei nach innen wandern
		for (int i = 0; i < 90; i++) {
			double life = frac(rnd(i, 11) + t * (0.25 + 0.2 * rnd(i, 12)));
			double r = (2.4 - 1.5 * life) * s, a = rnd(i, 13) * 6.283 - t * (1.4 + 1.6 / Math.max(0.6, r));
			if ((Math.cos(a) * fx + Math.sin(a) * fz > 0) != front) continue;
			double k = Math.min(1, (2.4 - r / Math.max(0.01, s)) / 1.5);
			int c = k > 0.6 ? 0xFFF0C8 : k > 0.3 ? 0xFFA878 : 0xC070FF;
			at(Math.cos(a) * r, y + (rnd(i, 14) - 0.5) * 0.14 - TILT * r * (Math.cos(a) * fx + Math.sin(a) * fz), Math.sin(a) * r);
			dot(0.03 + 0.045 * rnd(i, 15), c, (0.6 + 0.4 * Math.sin(t * 17 + i)) * fade);
		}
		tiltX = tiltZ = 0;
	}

	/** Die Scheibe ist zur Kamera hin gekippt, damit man sie auch auf Augenhöhe gut sieht. */
	private static final double TILT = 0.30;
	private double tiltX, tiltZ;

	private double swirl(double a, double r, double t) {
		return Math.max(0, 0.62 + 0.38 * Math.sin(a * 3 + r * 9 + t * 9) * Math.sin(a * 5 - r * 6 + t * 6.5));
	}

	/** Lichtstreifen, die von außen in die Scheibe gezogen werden. */
	private void streaks(double t, double fade, double y) {
		double on = ramp(t, 0.22, 0.5) * fade;
		if (on <= 0) return;
		double cl = Math.max(1e-4, Math.hypot(camX, camZ)), kx = camX / cl * TILT, kz = camZ / cl * TILT;
		for (int i = 0; i < 58; i++) {
			double speed = 0.75 + 0.6 * rnd(i, 21), p = t * speed + rnd(i, 22) - 0.25;
			if (p < 0) continue;
			double life = frac(p);
			int turn = i + 97 * (int) p;
			double r = 5.2 - 4.3 * Math.pow(life, 0.8), a = rnd(turn, 23) * 6.283 - life * 1.7;
			double yy = y + (rnd(turn, 24) - 0.6) * 0.8 * Math.min(1, r / 3), len = (0.6 + 0.9 * rnd(turn, 25)) * Math.min(1, r / 1.6);
			double x = Math.cos(a) * r, z = Math.sin(a) * r;
			yy = Math.max(0.08, yy - x * kx - z * kz);
			// Richtung: überwiegend im Kreis, etwas nach innen
			double dx = Math.sin(a) * 0.86 - Math.cos(a) * 0.5, dz = -Math.cos(a) * 0.86 - Math.sin(a) * 0.5;
			int c = r < 1.7 ? 0xFFF6DC : rnd(turn, 26) < 0.35 ? 0xFFB070 : rnd(turn, 26) < 0.7 ? 0xFF78B0 : 0xD070FF;
			double al = on * Math.min(1, life * 6) * Math.min(1, (1 - life) * 5);
			double ye = Math.max(0.08, y - (x + dx * len) * kx - (z + dz * len) * kz);
			line(x, yy, z, x + dx * len, ye, z + dz * len, 0.018, c, al * 0.75, al * 1.1, true);
			at(x + dx * len, ye, z + dz * len);
			dot(0.09, c, al * 0.7);
		}
	}

	// ------------------------------------------------------------ Sonnenfinsternis

	private void eclipse(double t) {
		double end = LENGTH[1];
		double in = ramp(t, 0, 0.16), fade = 1 - ramp(t, end - 0.4, end - 0.02);
		double total = smooth(ramp(t, 0.1, 0.95)), pop = ramp(t, 1.68, 1.84);
		double cy = 1.5;
		dim(0.34 * in * fade);
		at(0, cy, 0);
		double sun = in * fade * (1 - 0.35 * total + 0.9 * bump(t, 1.68, 1.9, 2.4));
		// warmer Schein auf dem Boden
		ground(0, 0, 3.2, 0xC98A3A, 0.32 * sun);
		glow(0, 0, 3.4, 0xD8A868, 0.22 * sun);
		glow(0, 0, 1.9, 0xFFE2A8, 0.6 * sun);
		// Strahlenkranz
		for (int i = 0; i < 40; i++) {
			double a = 6.28318 * (i + rnd(i, 31) * 0.8) / 40, l = 0.95 + 0.95 * rnd(i, 32) * (0.85 + 0.15 * Math.sin(t * 5 + i));
			ray(a + t * 0.05, 0.45, l, 0.022 + 0.022 * rnd(i, 33), 0xFFE9BC, 0.62 * sun);
		}
		glow(0, 0, 1.2, 0xFFF4DC, 0.95 * sun);
		glow(0, 0, 0.75, 0xFFFFFF, 0.9 * sun);
		// Sternenstaub
		for (int i = 0; i < 46; i++) {
			double a = rnd(i, 41) * 6.283, d = 1.2 + rnd(i, 42) * 3.2, up = rnd(i, 43) * 3.0 - 0.2 + t * 0.12;
			at(Math.cos(a) * d, up, Math.sin(a) * d);
			dot(0.014 + 0.02 * rnd(i, 44), 0xFFFBF0, in * fade * Math.max(0, Math.sin(t * (3 + 4 * rnd(i, 45)) + i)));
		}
		// der Mond schiebt sich von links oben davor
		at(0, cy, 0);
		double mx = -2.5 * (1 - total), my = 1.05 * Math.sin((1 - total) * 2.2) * (1 - total * 0.35), mr = 0.76 - 0.2 * total;
		double moon = in * fade * (1 - 0.35 * pop);
		disk(mx, my, mr, 0x04030A, moon);
		arc(mx, my, mr * 1.0, 0.022, 0.9, 3.0, 0x9C94A8, 0.55 * moon * (1 - total));
		if (total > 0.9) circle(mr * 1.03, 0.03, 0xFFF6E0, 0.8 * moon * ramp(total, 0.9, 1));
		// Diamantring-Moment und Ringe nach außen
		double d = bump(t, 1.62, 1.82, 2.2);
		if (d > 0) {
			at(0, cy, 0);
			glow(mr * 0.72, mr * 0.72, 1.35 * d, 0xFFFAEC, 1.5 * d);
			glow(0, 0, 1.5 * d, 0xFFF4D8, 0.55 * d);
		}
		double e = ramp(t, 1.78, end);
		if (e > 0) {
			double o = easeOut(e), al = 1 - e;
			circle(0.7 + 1.75 * o, 0.05, 0xFFF9EA, 0.95 * al);
			circle(0.55 + 0.9 * o, 0.025, 0xFFE9BC, 0.5 * al);
			ring(0.35 + 2.5 * o, 0.075, 0.04, 0xFFE08A, 0.95 * al);
		}
	}

	// ------------------------------------------------------------ Gewitter

	private void storm(double t) {
		double end = LENGTH[2], hit = 0.27, fade = 1 - ramp(t, 0.72, end - 0.05);
		dim((0.34 * ramp(t, 0, 0.14) - 0.12 * ramp(t, hit, hit + 0.1)) * (1 - ramp(t, 0.6, end)));
		double haze = Math.min(1, t / 0.15) * fade;
		ground(0, 0, 2.6, 0x4A48C8, 0.35 * haze);
		int flick = (int) (t / 0.07);
		// kleine Blitze um den Körper
		if (t < 0.55) for (int i = 0; i < 4; i++) {
			double a = rnd(i + flick * 7, 51) * 6.283, b = a + 0.9 + rnd(i + flick * 7, 52) * 1.2;
			double y0 = 0.35 + rnd(i + flick * 7, 53) * 1.4, y1 = 0.35 + rnd(i + flick * 7, 54) * 1.4;
			bolt(Math.cos(a) * 0.5, y0, Math.sin(a) * 0.5, Math.cos(b) * 0.55, y1, Math.sin(b) * 0.55, 9, 0.13, 0.008, i + flick * 31, 0.95 * (1 - ramp(t, 0.4, 0.55)));
		}
		if (t < hit) return;
		double u = t - hit;
		// Haupt-Blitz mit Ästen
		double bo = (u < 0.06 ? 1 : 0.72 + 0.28 * Math.sin(t * 71)) * (1 - ramp(u, 0.42, 0.72));
		if (bo > 0) {
			int sh = (int) (u / 0.13);
			double top = 15;
			double[] p = bolt((rnd(sh, 61) - 0.5) * 1.6, top, (rnd(sh, 62) - 0.5) * 1.6, 0, 0.05, 0, 26, 0.26, 0.034, 1000 + sh, 1.15 * bo);
			for (int b = 0; b < 4; b++) {
				int j = 9 + (int) (rnd(b + sh * 5, 63) * 12);
				double a = rnd(b + sh * 5, 64) * 6.283, l = 1.2 + 1.8 * rnd(b + sh * 5, 65);
				bolt(p[j * 3], p[j * 3 + 1], p[j * 3 + 2], p[j * 3] + Math.cos(a) * l, p[j * 3 + 1] - 1.0 - 1.5 * rnd(b + sh * 5, 66), p[j * 3 + 2] + Math.sin(a) * l,
						11, 0.17, 0.012, 2000 + b + sh * 9, 0.7 * bo);
			}
			// Entladungen über den Boden
			for (int i = 0; i < 10; i++) {
				double a = 6.28318 * (i + rnd(i + flick * 3, 67)) / 10, l = (0.5 + 0.75 * rnd(i + flick * 3, 68)) * Math.min(1, 0.5 + u * 3);
				bolt(0, 0.08, 0, Math.cos(a) * l, 0.06, Math.sin(a) * l, 7, 0.10, 0.011, 3000 + i + flick * 11, 0.9 * bo);
			}
			at(0, 0.15, 0);
			glow(0, 0, 1.0, 0xA8B0FF, 0.6 * bo);
			glow(0, 0, 0.45, 0xFFFFFF, 1.3 * bo);
			ground(0, 0, 1.1, 0xD8E0FF, 0.9 * bo);
		}
		// Funken
		for (int i = 0; i < 26; i++) {
			double a = rnd(i, 71) * 6.283, v = 1.2 + 2.4 * rnd(i, 72), y = 0.1 + (1.2 + 2.2 * rnd(i, 73)) * u - 5.5 * u * u;
			if (y < 0.02) continue;
			at(Math.cos(a) * v * u, y, Math.sin(a) * v * u);
			dot(0.05, 0xE8E6FF, 1 - ramp(u, 0.3, 0.7));
		}
		double e = ramp(u, 0, 0.75), o = easeOut(e);
		ring(0.45 + 3.1 * o, 0.055, 0.05, 0xD6E8FF, 0.8 * (1 - e));
		double e2 = ramp(u, 0.1, 0.8);
		if (e2 > 0) ring(0.3 + 1.2 * easeOut(e2), 0.03, 0.06, 0x9A80FF, 0.8 * (1 - e2));
	}

	// ------------------------------------------------------------ TNT

	private static final int[] DEBRIS = {0xC23A2C, 0xD9C68A, 0x8A8784, 0x6E4E38, 0xC8C2B8};

	private void tnt(double t) {
		double end = LENGTH[3];
		double cy = 1.05;
		double flash = bump(t, 0, 0.07, 0.5);
		ground(0, 0, 5.5, 0xFFB060, 0.55 * bump(t, 0, 0.08, 0.9));
		at(0, cy, 0);
		// Rauch zuerst, damit das Feuer davor leuchtet
		for (int i = 0; i < 16; i++) {
			double s0 = 0.45 + 0.4 * rnd(i, 81), l = ramp(t, s0, s0 + 1.0);
			if (l <= 0 || l >= 1) continue;
			double a = rnd(i, 82) * 6.283, d = 0.3 + 0.8 * rnd(i, 83);
			at(Math.cos(a) * d, 1.1 + 0.9 * rnd(i, 84) + l * 1.1, Math.sin(a) * d);
			smoke(0, 0, 0.35 + 0.55 * l, 0x2A2220, 0.42 * Math.sin(Math.PI * l));
		}
		// Feuerball aus vielen Wolken: weiß -> gelb -> orange -> rot
		for (int i = 0; i < 56; i++) {
			double l = ramp(t, 0.015 * rnd(i, 91), 0.75 + 0.75 * rnd(i, 92));
			if (l <= 0 || l >= 1) continue;
			double a = rnd(i, 93) * 6.283, el = Math.asin(rnd(i, 94) * 1.5 - 0.5), d = (0.45 + 1.25 * rnd(i, 95)) * easeOut(Math.min(1, l * 2.6));
			at(Math.cos(a) * Math.cos(el) * d, Math.max(0.15, cy + Math.sin(el) * d + l * 0.55), Math.sin(a) * Math.cos(el) * d);
			int c = l < 0.25 ? mix(0xFFF6D8, 0xFFD25A, l / 0.25) : l < 0.6 ? mix(0xFFD25A, 0xFF8428, (l - 0.25) / 0.35) : mix(0xFF8428, 0xC03018, (l - 0.6) / 0.4);
			puff(0.5 + 0.5 * l, c, 0.72 * Math.pow(1 - l, 0.75));
		}
		at(0, cy, 0);
		glow(0, 0, 0.7 + 3.4 * Math.min(1, t / 0.08), 0xFFE6B0, 1.0 * flash);
		glow(0, 0, 0.7 + 2.1 * Math.min(1, t / 0.08), 0xFFFFFF, 2.6 * flash);
		glow(0, 0, 1.8, 0xFFF4CC, 1.7 * bump(t, 0.05, 0.22, 0.75));
		// Druckwelle
		double e = ramp(t, 0.03, 0.75), o = easeOut(e);
		if (e > 0) circle(0.3 + 1.95 * o, 0.06, 0xFFF2E2, 0.6 * (1 - e));
		double g = ramp(t, 0.03, 0.85), go = 1 - (1 - g) * (1 - g);
		ring(0.4 + 6.2 * go, 0.2, 0.05, 0xFF9A48, 0.75 * (1 - g));
		ring(0.4 + 6.2 * go, 0.045, 0.06, 0xFFFFFF, 0.95 * (1 - g));
		// Funken-Streifen
		for (int i = 0; i < 90; i++) {
			double a = rnd(i, 101) * 6.283, el = Math.asin(rnd(i, 102) * 1.5 - 0.6), v = 4.2 + 3.2 * rnd(i, 103), tt = t - 0.05;
			if (tt <= 0) continue;
			double[] p = fly(a, el, v, cy, tt), q = fly(a, el, v, cy, Math.max(0, tt - 0.045));
			double al = 1 - ramp(t, 0.45 + 0.4 * rnd(i, 104), 1.15 + 0.4 * rnd(i, 105));
			if (al <= 0 || p[1] < 0.03) continue;
			line(q[0], q[1], q[2], p[0], p[1], p[2], 0.016, t < 0.4 ? 0xFFFFF0 : 0xFFE08A, al * 0.5, al, true);
		}
		// Brocken: von hinten nach vorne zeichnen
		int n = 28;
		double[][] cubes = new double[n][];
		for (int i = 0; i < n; i++) {
			double a = rnd(i, 111) * 6.283, el = Math.asin(0.1 + 0.85 * rnd(i, 112)), v = 4.6 + 3.6 * rnd(i, 113);
			double x = Math.cos(a) * Math.cos(el) * drag(v, t), z = Math.sin(a) * Math.cos(el) * drag(v, t);
			double y = cy + Math.sin(el) * drag(v, t) + 0.55 * t - 2.6 * t * t, h = 0.055 + 0.05 * rnd(i, 114);
			boolean land = y < h;
			cubes[i] = new double[]{x, Math.max(h, y), z, h, land ? 0 : t * (4 + 5 * rnd(i, 115)), a + (land ? 0 : t * 5 * (rnd(i, 116) - 0.5)), i,
					Math.pow(x - camX, 2) + Math.pow(y - camY, 2) + Math.pow(z - camZ, 2)};
		}
		java.util.Arrays.sort(cubes, (p, q) -> Double.compare(q[7], p[7]));
		double ca = 1 - ramp(t, end - 0.5, end - 0.05);
		for (double[] c : cubes) cube(c[0], c[1], c[2], c[3], c[4], c[5], DEBRIS[(int) c[6] % DEBRIS.length], ca, 0.8 * flash);
	}

	private static double drag(double v, double t) { return v * (1 - Math.exp(-2.6 * t)) / 2.6; }

	private double[] fly(double a, double el, double v, double y, double t) {
		double d = v * (1 - Math.exp(-2.0 * t)) / 2.0;
		return new double[]{Math.cos(a) * Math.cos(el) * d, y + Math.sin(el) * d - 1.7 * t * t, Math.sin(a) * Math.cos(el) * d};
	}

	// ------------------------------------------------------------ Supernova

	private void nova(double t) {
		double end = LENGTH[4], boom = 1.2, cy = 1.25;
		at(0, cy, 0);
		if (t < boom) {
			double g = ramp(t, 0, 0.35), squeeze = 1 - 0.55 * ramp(t, 0.95, boom);
			dim(0.12 * g);
			glow(0, 0, 2.2 * g, 0x7FB4FF, 0.42 * g);
			glow(0, 0, 0.95 * g * squeeze, 0xCFE4FF, 0.95);
			glow(0, 0, (0.34 + 0.16 * g) * squeeze, 0xFFFFFF, 2.0);
			for (int i = 0; i < 12; i++) ray(6.28318 * (i + rnd(i, 121) * 0.7) / 12, 0.1, (0.8 + 0.9 * rnd(i, 122)) * g, 0.02, 0xDCEBFF, 0.5 * g * squeeze);
			// Licht wird von allen Seiten eingesaugt
			for (int i = 0; i < 95; i++) {
				double sp = 1.0 + 0.8 * rnd(i, 123), p = t * sp + rnd(i, 124) - 0.45;
				if (p < 0) continue;
				double life = frac(p);
				int turn = i + 131 * (int) p;
				double a = rnd(turn, 125) * 6.283, el = Math.asin(rnd(turn, 126) * 2 - 1), r = 4.4 * (1 - life * life) + 0.35;
				double dx = Math.cos(a) * Math.cos(el), dy = Math.sin(el), dz = Math.sin(a) * Math.cos(el), len = 0.22 + 0.75 * life;
				if (cy + dy * r < 0.03) continue;
				double al = Math.min(1, life * 5) * Math.min(1, (1 - life) * 4) * (1 - ramp(t, 1.0, boom));
				line(dx * (r + len), cy + dy * (r + len), dz * (r + len), dx * r, cy + dy * r, dz * r, 0.012, 0xF2F8FF, al * 0.55, al, true);
			}
			double c = ramp(t, 1.04, boom);
			if (c > 0) { at(0, cy, 0); circle(0.95 - 0.7 * c, 0.028, 0xEAF4FF, 0.95 * Math.min(1, c * 5)); }
			return;
		}
		double u = t - boom, f = bump(u, 0, 0.05, 0.55);
		ground(0, 0, 6, 0xFFF4DC, 0.5 * bump(u, 0, 0.06, 0.9));
		at(0, cy, 0);
		glow(0, 0, 3.6, 0xBFDCFF, 0.9 * f);
		glow(0, 0, 0.8 + 1.7 * Math.min(1, u / 0.06), 0xFFFFFF, 3.0 * f);
		double rf = 1 - ramp(u, 0.1, 0.32);
		if (rf > 0) {
			for (int i = 0; i < 11; i++) {
				double a = 6.28318 * (i + rnd(i, 131) * 0.7) / 11;
				ray(a, 0.3, (3.2 + 3.6 * rnd(i, 132)) * Math.min(1, u / 0.05), 0.045 + 0.05 * rnd(i, 133), 0xFFFFFF, 1.2 * rf);
			}
			flare(9 * Math.min(1, u / 0.05), 0.035, 0xBFE0FF, 0.95 * rf);
		}
		double e = ramp(u, 0.1, end - boom - 0.05), o = easeOut(Math.min(1, e * 1.05)), al = Math.pow(1 - e, 0.8);
		// goldene Welle am Boden
		double g = ramp(u, 0.06, 0.95), go = easeOut(g);
		if (g > 0) {
			ring(0.9 + 5.4 * go, 0.22, 0.05, 0xFFE9A8, 0.7 * (1 - g));
			ring(0.9 + 5.4 * go, 0.06, 0.06, 0xFFFFFF, 0.95 * (1 - g));
		}
		if (e <= 0) return;
		double R = 0.9 + 2.15 * o;
		at(0, cy, 0);
		glow(0, 0, R * 1.15, 0xA8C4E8, 0.10 * al);
		circle(R, 0.05, 0xBFDFFF, 0.8 * al);
		circle(R * 1.06, 0.12, 0x9CC4F0, 0.22 * al);
		// Sternenstaub auf der Kugel: oben bläulich, unten golden
		for (int i = 0; i < 300; i++) {
			double a = rnd(i, 141) * 6.283, el = Math.asin(rnd(i, 142) * 2 - 1), r = R * (0.72 + 0.26 * rnd(i, 143));
			double y = cy + Math.sin(el) * r;
			if (y < 0.03) continue;
			at(Math.cos(a) * Math.cos(el) * r, y, Math.sin(a) * Math.cos(el) * r);
			double tw = 0.55 + 0.45 * Math.sin(t * (9 + 8 * rnd(i, 144)) + i);
			dot(0.032 + 0.06 * rnd(i, 145) * rnd(i, 146), el > 0 ? 0xE8F3FF : 0xFFF0C4, 1.15 * al * tw);
		}
		// kleiner Reststern
		at(0, cy, 0);
		for (int i = 0; i < 8; i++) ray(6.28318 * i / 8 + 0.35, 0.05, (0.5 + 0.8 * rnd(i, 151)) * (1 - 0.4 * e), 0.022, 0xFFFFFF, 0.8 * al);
		glow(0, 0, 0.42, 0xFFFFFF, 1.1 * al);
	}

	// ------------------------------------------------------------ Bausteine

	private double cx, cy0, cz, rx, ry, rz, ux, uy, uz;

	/** Mittelpunkt für alles, was zur Kamera zeigt. */
	private void at(double x, double y, double z) {
		cx = x; cy0 = y; cz = z;
		double fx = camX - x, fy = camY - y, fz = camZ - z, l = Math.max(1e-6, Math.sqrt(fx * fx + fy * fy + fz * fz));
		fx /= l; fy /= l; fz /= l;
		double h = Math.hypot(fx, fz);
		if (h < 1e-4) { rx = 1; ry = 0; rz = 0; } else { rx = fz / h; ry = 0; rz = -fx / h; }
		ux = fy * rz - fz * ry; uy = fz * rx - fx * rz; uz = fx * ry - fy * rx;
	}

	/** Punkt auf der zur Kamera gedrehten Fläche. */
	private void p(double a, double b, int c) {
		double x = cx + rx * a + ux * b, y = cy0 + ry * a + uy * b, z = cz + rz * a + uz * b;
		if (aboveGround && y < 0.04 && camY > 0.3) {
			// auf der Sichtlinie nach vorne holen: sieht genau gleich aus, steckt aber nicht im Boden
			double f = (camY - 0.04) / (camY - y);
			x = camX + (x - camX) * f; y = 0.04; z = camZ + (z - camZ) * f;
		}
		out.vertex(x, y, z, c);
	}
	private boolean aboveGround;

	private static final double[] GR = {0, 0.22, 0.45, 0.7, 1}, GI = {1, 0.74, 0.34, 0.09, 0};

	/** Weiches Leuchten. i darf über 1 gehen (überstrahlte Mitte). */
	private void glow(double ox, double oy, double r, int rgb, double i) { soft(ox, oy, r, rgb, i, 24, false); }
	private void puff(double r, int rgb, double i) { soft(0, 0, r, rgb, i, 12, false); }
	/** Weiche dunkle Wolke (deckt ab, leuchtet nicht). */
	private void smoke(double ox, double oy, double r, int rgb, double a) { soft(ox, oy, r, rgb, a, 14, true); }

	private void soft(double ox, double oy, double r, int rgb, double i, int seg, boolean cover) {
		if (r <= 0.005 || i <= 0.003) return;
		for (int k = 0; k < 4; k++) {
			int ci = cover ? over(rgb, i * GI[k]) : add(rgb, i * GI[k]), co = cover ? over(rgb, i * GI[k + 1]) : add(rgb, i * GI[k + 1]);
			fan(ox, oy, r * GR[k], r * GR[k + 1], ci, co, seg);
		}
	}

	private void fan(double ox, double oy, double r0, double r1, int c0, int c1, int seg) {
		double ca = 1, sa = 0;
		for (int s = 1; s <= seg; s++) {
			double a = 6.283185307 * s / seg, cb = Math.cos(a), sb = Math.sin(a);
			p(ox + ca * r0, oy + sa * r0, c0); p(ox + ca * r1, oy + sa * r1, c1); p(ox + cb * r1, oy + sb * r1, c1); p(ox + cb * r0, oy + sb * r0, c0);
			ca = cb; sa = sb;
		}
	}

	/** Kleiner Leuchtpunkt. */
	private void dot(double r, int rgb, double i) {
		if (i <= 0.01) return;
		fan(0, 0, 0, r * 0.4, add(rgb, i * 1.3), add(rgb, i * 0.8), 6);
		fan(0, 0, r * 0.4, r, add(rgb, i * 0.8), add(rgb, 0), 6);
	}

	/** Gefüllte Scheibe mit leicht weichem Rand. */
	private void disk(double ox, double oy, double r, int rgb, double a) {
		if (r <= 0.005 || a <= 0.003) return;
		fan(ox, oy, 0, r * 0.985, over(rgb, a), over(rgb, a), 48);
		fan(ox, oy, r * 0.985, r, over(rgb, a), over(rgb, 0), 48);
	}
	private void hole(double r, int rgb, double a) { disk(0, 0, r, rgb, a); }

	/** Kreis-Linie, die immer zur Kamera zeigt (wirkt wie der Rand einer Kugel). */
	private void circle(double r, double w, int rgb, double i) {
		if (r <= 0.02 || i <= 0.004) return;
		w = Math.min(w, r * 0.5);
		aboveGround = true;
		fan(0, 0, r - w, r + w * 0.4, add(rgb, i), add(rgb, i), 64);
		fan(0, 0, Math.max(0, r - w * 3), r - w, add(rgb, 0), add(rgb, i * 0.3), 64);
		fan(0, 0, r + w * 0.4, r + w * 2.6, add(rgb, i * 0.3), add(rgb, 0), 64);
		aboveGround = false;
	}

	/** Bogen über dem Loch: oben hell, nach unten ausgeblendet. */
	private void arch(double r, double w, int rgb, double i) {
		if (r <= 0.02 || i <= 0.004) return;
		for (int s = 0; s < 64; s++) {
			double a = 6.283185307 * s / 64, b = 6.283185307 * (s + 1) / 64, ia = i * Math.max(0, (Math.sin(a) + 0.25) / 1.25), ib = i * Math.max(0, (Math.sin(b) + 0.25) / 1.25);
			if (ia <= 0 && ib <= 0) continue;
			double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b), m = r + w;
			p(ca * r, sa * r, add(rgb, ia * 0.35)); p(ca * m, sa * m, add(rgb, ia)); p(cb * m, sb * m, add(rgb, ib)); p(cb * r, sb * r, add(rgb, ib * 0.35));
			p(ca * m, sa * m, add(rgb, ia)); p(ca * (m + w), sa * (m + w), add(rgb, 0)); p(cb * (m + w), sb * (m + w), add(rgb, 0)); p(cb * m, sb * m, add(rgb, ib));
		}
	}

	private void arc(double ox, double oy, double r, double w, double from, double to, int rgb, double i) {
		if (i <= 0.004) return;
		int seg = 24, c = add(rgb, i);
		for (int s = 0; s < seg; s++) {
			double a = from - Math.PI / 2 + (to - from) * s / seg, b = from - Math.PI / 2 + (to - from) * (s + 1) / seg;
			p(ox + Math.cos(a) * r, oy + Math.sin(a) * r, c); p(ox + Math.cos(a) * (r + w), oy + Math.sin(a) * (r + w), c);
			p(ox + Math.cos(b) * (r + w), oy + Math.sin(b) * (r + w), c); p(ox + Math.cos(b) * r, oy + Math.sin(b) * r, c);
		}
	}

	/** Spitzer Strahl nach außen. */
	private void ray(double a, double r0, double r1, double w, int rgb, double i) {
		if (r1 <= r0 || i <= 0.004) return;
		double c = Math.cos(a), s = Math.sin(a), rm = r0 + (r1 - r0) * 0.15;
		int hot = add(rgb, i), mid = add(rgb, i * 0.8), none = add(rgb, 0);
		p(c * r0, s * r0, hot); p(c * rm - s * w, s * rm + c * w, mid); p(c * r1, s * r1, none); p(c * rm + s * w, s * rm - c * w, mid);
	}

	/** Waagerechter Lichtstreif wie bei einer Kameralinse. */
	private void flare(double len, double w, int rgb, double i) {
		if (i <= 0.004) return;
		int hot = add(rgb, i), none = add(rgb, 0);
		p(-len, 0, none); p(0, w, hot); p(len, 0, none); p(0, -w, hot);
	}

	private void tilted(double x, double y, double z, int c) { out.vertex(x, y - x * tiltX - z * tiltZ, z, c); }

	/** Stück eines flachen Rings: Farben innen a0, innen a1, außen a1, außen a0. */
	private void flat(double a0, double a1, double r0, double r1, double y, int i0, int i1, int o1, int o0) {
		double c0 = Math.cos(a0), s0 = Math.sin(a0), c1 = Math.cos(a1), s1 = Math.sin(a1);
		tilted(c0 * r0, y, s0 * r0, i0); tilted(c1 * r0, y, s1 * r0, i1); tilted(c1 * r1, y, s1 * r1, o1); tilted(c0 * r1, y, s0 * r1, o0);
	}

	/** Ring am Boden. */
	private void ring(double r, double w, double y, int rgb, double i) {
		if (i <= 0.004) return;
		w = Math.min(w, r * 0.5);
		int hot = add(rgb, i), soft = add(rgb, i * 0.25), none = add(rgb, 0);
		for (int s = 0; s < 72; s++) {
			double a = 6.283185307 * s / 72, b = 6.283185307 * (s + 1) / 72;
			flat(a, b, r - w, r + w, y, hot, hot, hot, hot);
			flat(a, b, Math.max(0, r - w * 2.6), r - w, y, none, none, soft, soft);
			flat(a, b, r + w, r + w * 2.6, y, soft, soft, none, none);
		}
	}

	/** Lichtschein auf dem Boden. */
	private void ground(double x, double z, double r, int rgb, double i) {
		if (i <= 0.004) return;
		for (int k = 0; k < 4; k++) {
			int ci = add(rgb, i * GI[k]), co = add(rgb, i * GI[k + 1]);
			for (int s = 0; s < 32; s++) flat(6.283185307 * s / 32, 6.283185307 * (s + 1) / 32, r * GR[k], r * GR[k + 1], 0.03, ci, ci, co, co);
		}
	}

	/** Leuchtlinie zwischen zwei Punkten, dreht sich zur Kamera. */
	private void line(double x0, double y0, double z0, double x1, double y1, double z1, double w, int rgb, double i0, double i1, boolean halo) {
		if (i0 <= 0.004 && i1 <= 0.004) return;
		double dx = x1 - x0, dy = y1 - y0, dz = z1 - z0, vx = camX - (x0 + x1) / 2, vy = camY - (y0 + y1) / 2, vz = camZ - (z0 + z1) / 2;
		double sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx, l = Math.sqrt(sx * sx + sy * sy + sz * sz);
		if (l < 1e-6) return;
		sx *= w / l; sy *= w / l; sz *= w / l;
		if (halo) ribbon(x0, y0, z0, x1, y1, z1, sx * 2.8, sy * 2.8, sz * 2.8, add(rgb, i0 * 0.22), add(rgb, i1 * 0.22));
		ribbon(x0, y0, z0, x1, y1, z1, sx, sy, sz, add(rgb, i0), add(rgb, i1));
	}

	/** Durchgehendes Leuchtband durch alle Punkte (ohne Knick an den Gelenken); soft = zum Rand hin ausgeblendet. */
	private void strip(double[] pt, double w, int rgb, double i, boolean soft) {
		int n = pt.length / 3, hot = add(rgb, i), edge = soft ? add(rgb, 0) : hot;
		double[] side = new double[n * 3];
		double lx = 0, ly = 0, lz = 0;
		for (int k = 0; k < n; k++) {
			int q = Math.max(0, k - 1) * 3, r = Math.min(n - 1, k + 1) * 3, o = k * 3;
			double dx = pt[r] - pt[q], dy = pt[r + 1] - pt[q + 1], dz = pt[r + 2] - pt[q + 2], vx = camX - pt[o], vy = camY - pt[o + 1], vz = camZ - pt[o + 2];
			double sx = dy * vz - dz * vy, sy = dz * vx - dx * vz, sz = dx * vy - dy * vx, l = Math.sqrt(sx * sx + sy * sy + sz * sz);
			if (l > 1e-9) { lx = sx * w / l; ly = sy * w / l; lz = sz * w / l; }
			side[o] = lx; side[o + 1] = ly; side[o + 2] = lz;
		}
		for (int k = 0; k + 1 < n; k++) for (int m = -1; m <= 1; m += 2) {
			int o = k * 3, r = o + 3;
			out.vertex(pt[o], pt[o + 1], pt[o + 2], hot); out.vertex(pt[o] + side[o] * m, pt[o + 1] + side[o + 1] * m, pt[o + 2] + side[o + 2] * m, edge);
			out.vertex(pt[r] + side[r] * m, pt[r + 1] + side[r + 1] * m, pt[r + 2] + side[r + 2] * m, edge); out.vertex(pt[r], pt[r + 1], pt[r + 2], hot);
		}
	}
	private void ribbon(double x0, double y0, double z0, double x1, double y1, double z1, double sx, double sy, double sz, int a, int b) {
		out.vertex(x0 - sx, y0 - sy, z0 - sz, a); out.vertex(x0 + sx, y0 + sy, z0 + sz, a);
		out.vertex(x1 + sx, y1 + sy, z1 + sz, b); out.vertex(x1 - sx, y1 - sy, z1 - sz, b);
	}

	/** Gezackter Blitz; gibt die Punkte zurück, damit Äste daran ansetzen können. */
	private double[] bolt(double x0, double y0, double z0, double x1, double y1, double z1, int n, double jag, double w, int id, double i) {
		double[] pt = new double[(n + 1) * 3];
		for (int k = 0; k <= n; k++) {
			double f = k / (double) n, j = (k == 0 || k == n) ? 0 : jag;
			pt[k * 3] = x0 + (x1 - x0) * f + (rnd(id * 17 + k, 201) - 0.5) * 2 * j;
			pt[k * 3 + 1] = y0 + (y1 - y0) * f + (rnd(id * 17 + k, 202) - 0.5) * j;
			pt[k * 3 + 2] = z0 + (z1 - z0) * f + (rnd(id * 17 + k, 203) - 0.5) * 2 * j;
		}
		for (int pass = 0; pass < 3; pass++) {
			double ww = pass == 0 ? w * 9 : pass == 1 ? w * 3.6 : w, ii = i * (pass == 0 ? 0.3 : pass == 1 ? 0.6 : 1);
			int c = pass == 0 ? 0x6A60FF : pass == 1 ? 0xA8A8FF : 0xFFFFFF;
			strip(pt, ww, c, ii, pass < 2);
		}
		return pt;
	}

	private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

	/** Gedrehter Würfel mit einfachem Licht von oben; nur Seiten, die man sieht. */
	private void cube(double x, double y, double z, double h, double pitch, double yaw, int rgb, double a, double lit) {
		if (a <= 0.01) return;
		double[][] v = new double[8][];
		double cp = Math.cos(pitch), sp = Math.sin(pitch), cw = Math.cos(yaw), sw = Math.sin(yaw);
		for (int i = 0; i < 8; i++) {
			double px = (i & 1) == 0 ? -h : h, py = (i & 2) == 0 ? -h : h, pz = (i & 4) == 0 ? -h : h;
			double qy = py * cp - pz * sp, qz = py * sp + pz * cp;
			v[i] = new double[]{x + px * cw - qz * sw, y + qy, z + px * sw + qz * cw};
		}
		for (int[] f : FACES) {
			double mx = 0, my = 0, mz = 0;
			for (int k : f) { mx += v[k][0] / 4; my += v[k][1] / 4; mz += v[k][2] / 4; }
			double nx = (mx - x) / h, ny = (my - y) / h, nz = (mz - z) / h;
			if (nx * (camX - mx) + ny * (camY - my) + nz * (camZ - mz) <= 0) continue;
			double br = Math.min(1.35, 0.62 + 0.38 * ny + 0.14 * nx + lit * 0.35);
			int c = over(scale(rgb, br), a);
			for (int k : f) out.vertex(v[k][0], v[k][1], v[k][2], c);
		}
	}

	/** Dunkelt die ganze Welt etwas ab: kleiner Kasten direkt um die Kamera. */
	private void dim(double a) {
		if (a <= 0.004) return;
		int c = over(0x05060C, a);
		double h = 0.3;
		for (int[] f : FACES) for (int k : f)
			out.vertex(camX + ((k & 1) == 0 ? -h : h), camY + ((k & 2) == 0 ? -h : h), camZ + ((k & 4) == 0 ? -h : h), c);
	}

	// ------------------------------------------------------------ Farben und Kurven

	private static int ch(double v) { return v <= 0 ? 0 : v >= 255 ? 255 : (int) (v + 0.5); }

	/** Licht addieren. Alpha bleibt 1/255, weil Minecraft Punkte mit Alpha 0 wegwirft. */
	private static int add(int rgb, double i) {
		return 0x01000000 | ch((rgb >> 16 & 255) * i) << 16 | ch((rgb >> 8 & 255) * i) << 8 | ch((rgb & 255) * i);
	}
	private static int over(int rgb, double a) {
		a = Math.max(0, Math.min(1, a));
		return ch(255 * a) << 24 | ch((rgb >> 16 & 255) * a) << 16 | ch((rgb >> 8 & 255) * a) << 8 | ch((rgb & 255) * a);
	}
	private static int scale(int rgb, double f) { return ch((rgb >> 16 & 255) * f) << 16 | ch((rgb >> 8 & 255) * f) << 8 | ch((rgb & 255) * f); }
	private static int mix(int a, int b, double f) {
		f = Math.max(0, Math.min(1, f));
		return ch((a >> 16 & 255) * (1 - f) + (b >> 16 & 255) * f) << 16 | ch((a >> 8 & 255) * (1 - f) + (b >> 8 & 255) * f) << 8 | ch((a & 255) * (1 - f) + (b & 255) * f);
	}

	/** 0..1 zwischen a und b. */
	private static double ramp(double t, double a, double b) { return t <= a ? 0 : t >= b ? 1 : (t - a) / (b - a); }
	/** Steigt bis m auf 1 und fällt bis b wieder auf 0. */
	private static double bump(double t, double a, double m, double b) { return t <= a || t >= b ? 0 : t < m ? (t - a) / (m - a) : Math.pow(1 - (t - m) / (b - m), 1.4); }
	private static double smooth(double x) { return x * x * (3 - 2 * x); }
	private static double easeOut(double x) { return 1 - Math.pow(1 - x, 3); }
	private static double outBack(double x) { double c = 1.4, y = x - 1; return x <= 0 ? 0 : 1 + (c + 1) * y * y * y + c * y * y; }
	private static double frac(double x) { return x - Math.floor(x); }

	/** Fester Zufallswert 0..1 (gleicher Kill = gleiches Bild, nichts zappelt). */
	private double rnd(int i, int salt) {
		long h = seed ^ (i * 0x9E3779B97F4A7C15L) ^ (salt * 0xC2B2AE3D27D4EB4FL);
		h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
		h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
		return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
	}
}
