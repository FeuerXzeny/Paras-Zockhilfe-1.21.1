package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Cosmetics aus einfarbigen Kästen (keine Texturen, keine Woll-/Block-Optik).
 * Jede Seite eines Kastens bekommt eine eigene Helligkeit, dazu ein leichter
 * Verlauf nach unten. Dieselbe Beschreibung wird für das Spiel UND die Vorschau benutzt.
 */
public final class Cosmetics {
	private Cosmetics() {}

	public enum Kind { BOX }

	/** BOX: x,u,z = Ecke (u = nach oben), a,b,c = Breite, Höhe, Tiefe. Vorne ist -z. */
	public record Shape(Kind kind, float x, float u, float z, float a, float b, float c,
						float shx, float shz, int seg, boolean open, int rgb, boolean bright) {}

	public static final String[] IDS = {"hat", "top", "crown", "halo", "horns", "diamondcrown", "cat", "bunny", "wizard",
			"cowboy", "pirate", "propeller", "flowers", "antennae"};
	public static final String[] NAMES = {"Weihnachtsmütze", "Zylinder", "Krone", "Heiligenschein", "Teufelshörner",
			"Diamant-Krone", "Katzenohren", "Hasenohren", "Zauberhut", "Cowboyhut", "Piratenhut", "Propeller-Kappe",
			"Blumenkranz", "Antennen"};
	public static final String[] COLOR_NAMES = {"Rot", "Grün", "Blau", "Lila", "Schwarz", "Orange", "Pink"};
	private static final int[] COLOR_RGB = {0xC62828, 0x3E8E2A, 0x2F5FCF, 0x7E3FC9, 0x2A2A31, 0xF08A1F, 0xF07FAE};

	public static final int WHITE = 0xF2F2F2, GOLD = 0xF5C02E, BLACK = 0x26262D, RED = 0xC62828, PINK = 0xF39BBE,
			DIAMOND = 0x52E3D6, PURPLE = 0x6E36B5, BROWN = 0x8A5A32, DARKBROWN = 0x5E3B1F, YELLOW = 0xFFD93B,
			LIME = 0x7CC31E, BLUE = 0x2F5FCF, DARKRED = 0x9E1C1C, AMETHYST = 0xA66BE0, GREY = 0x6B6F78;

	/** Höhe der Basis über der Kopfoberseite (Helm-Dicke + eigener Abstand). */
	public static float baseUp(Config c) { return Math.max(0f, 0.0625f + c.cosLift); }

	public static boolean any(Config c) { return !c.cosEnabled.isEmpty(); }

	public static boolean get(Config c, int i) { return c.cosEnabled.contains(IDS[i]); }

	public static void set(Config c, int i, boolean v) {
		if (v) c.cosEnabled.add(IDS[i]); else c.cosEnabled.remove(IDS[i]);
	}

	// ------------------------------------------------------------ Formen zusammenstellen

	public static List<Shape> shapes(Config c) {
		List<Shape> l = new ArrayList<>();
		float s = Math.max(0.2f, c.cosScale);
		int hat = COLOR_RGB[Math.floorMod(c.cosColor, COLOR_RGB.length)];
		Set<String> on = c.cosEnabled;

		if (on.contains("hat")) {
			b(l, s, 0, 0, 0, 0.58f, 0.09f, 0.58f, WHITE, false);           // Krempe
			b(l, s, 0, 0.09f, 0, 0.48f, 0.13f, 0.48f, hat, false);
			b(l, s, 0.03f, 0.22f, 0, 0.38f, 0.12f, 0.38f, hat, false);
			b(l, s, 0.08f, 0.34f, 0, 0.28f, 0.10f, 0.28f, hat, false);
			b(l, s, 0.15f, 0.42f, 0, 0.19f, 0.08f, 0.19f, hat, false);
			b(l, s, 0.24f, 0.43f, 0, 0.12f, 0.07f, 0.12f, hat, false);     // Spitze kippt zur Seite
			b(l, s, 0.33f, 0.37f, 0, 0.13f, 0.13f, 0.13f, WHITE, false);   // Bommel
		}
		if (on.contains("top")) {
			b(l, s, 0, 0, 0, 0.72f, 0.04f, 0.72f, BLACK, false);
			b(l, s, 0, 0.04f, 0, 0.44f, 0.44f, 0.44f, BLACK, false);
			b(l, s, 0, 0.05f, 0, 0.455f, 0.08f, 0.455f, RED, false);
		}
		if (on.contains("crown")) crown(l, s, GOLD, 0.11f, 0.17f, RED, false);
		if (on.contains("diamondcrown")) crown(l, s, DIAMOND, 0.15f, 0.25f, AMETHYST, true);
		if (on.contains("halo")) ring(l, s, 0.24f, 0.58f, 0.05f, 0.035f, GOLD, true);
		if (on.contains("horns")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				b(l, s, sg * 0.18f, 0, -0.04f, 0.11f, 0.10f, 0.11f, DARKRED, false);
				b(l, s, sg * 0.22f, 0.10f, -0.04f, 0.09f, 0.08f, 0.09f, DARKRED, false);
				b(l, s, sg * 0.26f, 0.18f, -0.04f, 0.07f, 0.07f, 0.07f, RED, false);
				b(l, s, sg * 0.29f, 0.25f, -0.04f, 0.045f, 0.06f, 0.045f, RED, false);
			}
		}
		if (on.contains("cat")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				b(l, s, sg * 0.15f, 0, 0, 0.17f, 0.07f, 0.07f, BLACK, false);
				b(l, s, sg * 0.16f, 0.07f, 0, 0.12f, 0.07f, 0.07f, BLACK, false);
				b(l, s, sg * 0.17f, 0.14f, 0, 0.06f, 0.06f, 0.07f, BLACK, false);
				b(l, s, sg * 0.155f, 0.01f, -0.04f, 0.09f, 0.09f, 0.01f, PINK, false);
			}
		}
		if (on.contains("bunny")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				b(l, s, sg * 0.1f, 0, 0, 0.1f, 0.22f, 0.06f, WHITE, false);
				b(l, s, sg * 0.13f, 0.22f, 0, 0.1f, 0.17f, 0.06f, WHITE, false);
				b(l, s, sg * 0.1f, 0.03f, -0.035f, 0.05f, 0.18f, 0.01f, PINK, false);
				b(l, s, sg * 0.13f, 0.21f, -0.035f, 0.05f, 0.14f, 0.01f, PINK, false);
			}
		}
		if (on.contains("wizard")) {
			b(l, s, 0, 0, 0, 0.74f, 0.04f, 0.74f, PURPLE, false);
			b(l, s, 0, 0.04f, 0, 0.46f, 0.12f, 0.46f, PURPLE, false);
			b(l, s, 0, 0.045f, 0, 0.47f, 0.05f, 0.47f, GOLD, false);
			b(l, s, 0.02f, 0.16f, 0, 0.36f, 0.12f, 0.36f, PURPLE, false);
			b(l, s, 0.05f, 0.28f, 0, 0.26f, 0.12f, 0.26f, PURPLE, false);
			b(l, s, 0.09f, 0.40f, 0, 0.17f, 0.11f, 0.17f, PURPLE, false);
			b(l, s, 0.16f, 0.49f, 0, 0.10f, 0.08f, 0.10f, PURPLE, false);
			b(l, s, 0.23f, 0.50f, 0, 0.07f, 0.06f, 0.07f, PURPLE, false);   // abgeknickte Spitze
			b(l, s, -0.08f, 0.2f, -0.185f, 0.05f, 0.05f, 0.01f, GOLD, true); // Sterne vorne
			b(l, s, 0.09f, 0.31f, -0.135f, 0.04f, 0.04f, 0.01f, GOLD, true);
			b(l, s, 0.0f, 0.1f, -0.235f, 0.035f, 0.035f, 0.01f, GOLD, true);
		}
		if (on.contains("cowboy")) {
			b(l, s, 0, 0, 0, 0.82f, 0.035f, 0.64f, BROWN, false);
			for (int sg = -1; sg <= 1; sg += 2) b(l, s, sg * 0.40f, 0.035f, 0, 0.06f, 0.06f, 0.64f, BROWN, false);
			b(l, s, 0, 0.035f, 0, 0.44f, 0.21f, 0.40f, BROWN, false);
			b(l, s, 0, 0.04f, 0, 0.452f, 0.05f, 0.412f, DARKBROWN, false);
			for (int sg = -1; sg <= 1; sg += 2) b(l, s, 0, 0.245f, sg * 0.12f, 0.44f, 0.035f, 0.16f, BROWN, false);
		}
		if (on.contains("pirate")) {
			b(l, s, 0, 0, 0, 0.52f, 0.11f, 0.52f, BLACK, false);
			b(l, s, 0, 0.09f, 0.02f, 0.84f, 0.07f, 0.34f, BLACK, false);
			b(l, s, 0, 0.11f, -0.15f, 0.62f, 0.16f, 0.06f, BLACK, false);
			b(l, s, 0, 0.27f, -0.15f, 0.64f, 0.025f, 0.07f, GOLD, false);
			b(l, s, 0, 0.15f, -0.185f, 0.11f, 0.10f, 0.01f, WHITE, false);   // Totenkopf
			b(l, s, -0.025f, 0.195f, -0.1935f, 0.03f, 0.03f, 0.005f, BLACK, false);
			b(l, s, 0.025f, 0.195f, -0.1935f, 0.03f, 0.03f, 0.005f, BLACK, false);
		}
		if (on.contains("propeller")) {
			b(l, s, 0, 0, 0, 0.52f, 0.13f, 0.52f, hat, false);
			b(l, s, 0, 0.0f, -0.3f, 0.42f, 0.03f, 0.16f, hat, false);       // Schirm
			b(l, s, 0, 0.13f, 0, 0.035f, 0.09f, 0.035f, BLACK, false);
			b(l, s, 0, 0.22f, 0, 0.6f, 0.02f, 0.08f, RED, false);
			b(l, s, 0, 0.22f, 0, 0.08f, 0.02f, 0.6f, BLUE, false);
			b(l, s, 0, 0.24f, 0, 0.06f, 0.04f, 0.06f, YELLOW, false);
		}
		if (on.contains("flowers")) {
			ring(l, s, 0, 0.58f, 0.045f, 0.035f, LIME, false);
			int[] fc = {PINK, YELLOW, WHITE, RED, 0xFF9F43, AMETHYST};
			float[][] pos = {{-0.27f, -0.27f}, {0, -0.29f}, {0.27f, -0.27f}, {0.29f, 0}, {0.27f, 0.27f}, {0, 0.29f},
					{-0.27f, 0.27f}, {-0.29f, 0}, {-0.14f, -0.29f}, {0.14f, -0.29f}, {0.29f, 0.14f}, {-0.29f, 0.14f}};
			for (int i = 0; i < pos.length; i++) {
				b(l, s, pos[i][0], 0.02f, pos[i][1], 0.09f, 0.06f, 0.09f, fc[i % fc.length], false);
				b(l, s, pos[i][0], 0.08f, pos[i][1], 0.035f, 0.015f, 0.035f, YELLOW, true);
			}
		}
		if (on.contains("antennae")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				b(l, s, sg * 0.09f, 0, -0.03f, 0.03f, 0.09f, 0.03f, BLACK, false);
				b(l, s, sg * 0.12f, 0.09f, -0.03f, 0.03f, 0.09f, 0.03f, BLACK, false);
				b(l, s, sg * 0.15f, 0.18f, -0.03f, 0.03f, 0.08f, 0.03f, BLACK, false);
				b(l, s, sg * 0.165f, 0.25f, -0.03f, 0.1f, 0.1f, 0.1f, LIME, true);
			}
		}
		return l;
	}

	/** Kastenförmige Krone: Reif aus 4 Leisten, Zacken an Ecken und Mitten, Steine vorne. */
	private static void crown(List<Shape> l, float s, int rgb, float spike, float mid, int gem, boolean bright) {
		ring(l, s, 0, 0.56f, 0.06f, 0.11f, rgb, bright);
		float e = 0.25f;
		float[][] tips = {{-e, -e}, {e, -e}, {e, e}, {-e, e}};
		for (float[] t : tips) b(l, s, t[0], 0.11f, t[1], 0.07f, spike, 0.07f, rgb, bright);
		float[][] mids = {{0, -e}, {e, 0}, {0, e}, {-e, 0}};
		for (float[] t : mids) {
			b(l, s, t[0], 0.11f, t[1], 0.08f, mid * 0.75f, 0.08f, rgb, bright);
			b(l, s, t[0], 0.11f + mid * 0.75f, t[1], 0.045f, mid * 0.25f, 0.045f, rgb, bright);
		}
		b(l, s, 0, 0.03f, -0.285f, 0.07f, 0.05f, 0.01f, gem, true);
		b(l, s, -0.15f, 0.035f, -0.285f, 0.045f, 0.04f, 0.01f, gem, true);
		b(l, s, 0.15f, 0.035f, -0.285f, 0.045f, 0.04f, 0.01f, gem, true);
	}

	/** Viereckiger Reif (hohl), Mitte bei x=z=0. */
	private static void ring(List<Shape> l, float s, float u, float outer, float thick, float h, int rgb, boolean bright) {
		float o = outer / 2f, in = outer - 2 * thick;
		b(l, s, 0, u, -o + thick / 2f, outer, h, thick, rgb, bright);
		b(l, s, 0, u, o - thick / 2f, outer, h, thick, rgb, bright);
		b(l, s, -o + thick / 2f, u, 0, thick, h, in, rgb, bright);
		b(l, s, o - thick / 2f, u, 0, thick, h, in, rgb, bright);
	}

	/** Kasten, der mittig auf (cx, cz) steht, Unterkante bei u. */
	private static void b(List<Shape> l, float s, float cx, float u, float cz, float w, float h, float d, int rgb, boolean bright) {
		l.add(new Shape(Kind.BOX, (cx - w / 2f) * s, u * s, (cz - d / 2f) * s, w * s, h * s, d * s, 0, 0, 0, false, rgb, bright));
	}

	// ------------------------------------------------------------ Schattierung (auch für die Vorschau)

	/** Helligkeit je Seite: oben hell, vorne/hinten mittel, links/rechts etwas dunkler, unten dunkel. */
	public static final float SHADE_TOP = 1.0f, SHADE_FRONT = 0.84f, SHADE_SIDE = 0.70f, SHADE_BOTTOM = 0.52f;

	public static int shade(int rgb, float f) {
		f = Math.max(0f, Math.min(1.15f, f));
		int r = Math.min(255, (int) (((rgb >> 16) & 255) * f));
		int g = Math.min(255, (int) (((rgb >> 8) & 255) * f));
		int b = Math.min(255, (int) ((rgb & 255) * f));
		return 0xFF000000 | (r << 16) | (g << 8) | b;
	}

	// ------------------------------------------------------------ Zeichnen im Spiel

	/** Hüte: Basis über der Kopfoberseite (Kopf geht im Modell-Raum bis y = -0.5). */
	public static void emit(PoseStack.Pose pose, VertexConsumer vc, List<Shape> shapes, float baseUp) {
		emitAt(pose, vc, shapes, -0.5f - baseUp);
	}

	/** Zeichnet Kästen so, dass u=0 bei Modell-Raum-y = baseY liegt (y zeigt nach unten). */
	public static void emitAt(PoseStack.Pose pose, VertexConsumer vc, List<Shape> shapes, float baseY) {
		for (Shape sh : shapes) emitBox(pose, vc, sh, baseY);
	}

	private static void emitBox(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float base) {
		float x0 = sh.x(), x1 = x0 + sh.a(), u0 = sh.u(), u1 = u0 + sh.b(), z0 = sh.z(), z1 = z0 + sh.c();
		float lift = sh.bright() ? 0.18f : 0f;
		// Seitenflächen: unten etwas dunkler als oben (weicher Verlauf)
		float lo = 0.86f;
		face(pose, vc, sh, base, SHADE_FRONT + lift, lo, x0, u0, z0, x1, u0, z0, x1, u1, z0, x0, u1, z0);  // vorne
		face(pose, vc, sh, base, SHADE_FRONT + lift, lo, x1, u0, z1, x0, u0, z1, x0, u1, z1, x1, u1, z1);  // hinten
		face(pose, vc, sh, base, SHADE_SIDE + lift, lo, x0, u0, z1, x0, u0, z0, x0, u1, z0, x0, u1, z1);   // links
		face(pose, vc, sh, base, SHADE_SIDE + lift, lo, x1, u0, z0, x1, u0, z1, x1, u1, z1, x1, u1, z0);   // rechts
		face(pose, vc, sh, base, SHADE_TOP + lift, 1f, x0, u1, z0, x1, u1, z0, x1, u1, z1, x0, u1, z1);    // oben
		face(pose, vc, sh, base, SHADE_BOTTOM + lift, 1f, x0, u0, z1, x1, u0, z1, x1, u0, z0, x0, u0, z0); // unten
	}

	/**
	 * Eine Kasten-Seite (beide Seiten sichtbar). Ecken mit niedrigem u bekommen
	 * zusätzlich den Faktor {@code low} - das gibt den sanften Verlauf nach unten.
	 */
	private static void face(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float base, float f, float low,
							 float x0, float u0, float z0, float x1, float u1, float z1,
							 float x2, float u2, float z2, float x3, float u3, float z3) {
		float mid = sh.u() + sh.b() * 0.5f;
		int rgb = sh.rgb();
		int c0 = shade(rgb, f * (u0 < mid ? low : 1f));
		int c1 = shade(rgb, f * (u1 < mid ? low : 1f));
		int c2 = shade(rgb, f * (u2 < mid ? low : 1f));
		int c3 = shade(rgb, f * (u3 < mid ? low : 1f));
		v(pose, vc, x0, base - u0, z0, c0); v(pose, vc, x1, base - u1, z1, c1);
		v(pose, vc, x2, base - u2, z2, c2); v(pose, vc, x3, base - u3, z3, c3);
		v(pose, vc, x3, base - u3, z3, c3); v(pose, vc, x2, base - u2, z2, c2);
		v(pose, vc, x1, base - u1, z1, c1); v(pose, vc, x0, base - u0, z0, c0);
	}

	private static void v(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, int col) {
		vc.addVertex(pose, x, y, z).setColor(col);
	}
}
