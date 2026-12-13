package de.paras.zockhilfe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Cosmetics aus eigenen Formen (Quader, Kegel/Zylinder, Kugeln). Keine Minecraft-Blöcke nötig.
 * Dieselbe Beschreibung wird für das Spiel UND die Vorschau benutzt.
 */
public final class Cosmetics {
	private Cosmetics() {}

	public enum Kind { BOX, FRUSTUM, SPHERE }

	/**
	 * BOX: x,u,z = Ecke, a,b,c = Breite,Höhe,Tiefe.
	 * FRUSTUM (Kegelstumpf/Zylinder): x,u,z = Mitte der Basis, a,b,c = Radius unten, Radius oben, Höhe; shx,shz = Verschiebung der Spitze.
	 * SPHERE: x,u,z = Mitte, a,b,c = Radien in x, Höhe, z.
	 */
	public record Shape(Kind kind, float x, float u, float z, float a, float b, float c,
						float shx, float shz, int seg, boolean open, int rgb, boolean bright) {}

	public static final String[] IDS = {"hat", "top", "crown", "halo", "horns", "diamondcrown", "cat", "bunny", "wizard",
			"cowboy", "pirate", "propeller", "flowers", "antennae"};
	public static final String[] NAMES = {"Weihnachtsmütze", "Zylinder", "Krone", "Heiligenschein", "Teufelshörner",
			"Diamant-Krone", "Katzenohren", "Hasenohren", "Zauberhut", "Cowboyhut", "Piratenhut", "Propeller-Kappe",
			"Blumenkranz", "Antennen"};
	public static final String[] COLOR_NAMES = {"Rot", "Grün", "Blau", "Lila", "Schwarz", "Orange", "Pink"};
	private static final int[] COLOR_RGB = {0xC62828, 0x4C9A2A, 0x2F5FCF, 0x8E3FC9, 0x25252B, 0xF28A1F, 0xF48FB1};

	public static final int WHITE = 0xF4F4F4, GOLD = 0xF7C531, BLACK = 0x25252B, RED = 0xC62828, PINK = 0xF48FB1,
			DIAMOND = 0x4AEDD9, PURPLE = 0x7B3FBF, BROWN = 0x8A5A32, YELLOW = 0xFFD93B, LIME = 0x8BD21E, BLUE = 0x2F5FCF,
			DARKRED = 0xA11D1D, AMETHYST = 0xB07CE8;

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
			cyl(l, s, 0, 0, 0, 0.32f, 0.32f, 0.09f, 0, 0, 16, false, WHITE, false);
			cyl(l, s, 0, 0.07f, 0, 0.26f, 0.12f, 0.46f, 0.05f, 0, 16, false, hat, false);
			cyl(l, s, 0.05f, 0.53f, 0, 0.12f, 0.07f, 0.17f, 0.12f, 0, 12, false, hat, false);
			sph(l, s, 0.19f, 0.74f, 0, 0.095f, 0.095f, 0.095f, WHITE, false);
		}
		if (on.contains("top")) {
			cyl(l, s, 0, 0, 0, 0.37f, 0.37f, 0.04f, 0, 0, 20, false, BLACK, false);
			cyl(l, s, 0, 0.04f, 0, 0.22f, 0.22f, 0.40f, 0, 0, 20, false, BLACK, false);
			cyl(l, s, 0, 0.04f, 0, 0.225f, 0.225f, 0.08f, 0, 0, 20, false, RED, false);
		}
		if (on.contains("crown")) crown(l, s, GOLD, 0.15f, 0.22f, false, 0, false);
		if (on.contains("diamondcrown")) crown(l, s, DIAMOND, 0.2f, 0.3f, true, AMETHYST, true);
		if (on.contains("halo")) {
			cyl(l, s, 0, 0.2f, 0, 0.31f, 0.31f, 0.035f, 0, 0, 28, true, GOLD, true);
			cyl(l, s, 0, 0.2f, 0, 0.27f, 0.27f, 0.035f, 0, 0, 28, true, GOLD, true);
			cyl(l, s, 0, 0.235f, 0, 0.31f, 0.27f, 0.001f, 0, 0, 28, true, GOLD, true);
		}
		if (on.contains("horns")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				cyl(l, s, sg * 0.17f, 0, -0.03f, 0.065f, 0.05f, 0.14f, sg * 0.04f, 0, 10, false, DARKRED, false);
				cyl(l, s, sg * 0.21f, 0.14f, -0.03f, 0.05f, 0.035f, 0.13f, sg * 0.05f, 0, 10, false, DARKRED, false);
				cyl(l, s, sg * 0.26f, 0.27f, -0.03f, 0.035f, 0.0f, 0.13f, sg * 0.04f, 0, 10, false, RED, false);
			}
		}
		if (on.contains("cat")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				cyl(l, s, sg * 0.15f, 0, 0, 0.1f, 0f, 0.19f, sg * 0.03f, 0, 3, false, BLACK, false);
				cyl(l, s, sg * 0.15f, 0.005f, -0.03f, 0.06f, 0f, 0.13f, sg * 0.03f, 0, 3, false, PINK, false);
			}
		}
		if (on.contains("bunny")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				sph(l, s, sg * 0.1f, 0.22f, 0, 0.065f, 0.22f, 0.035f, WHITE, false);
				sph(l, s, sg * 0.1f, 0.22f, -0.02f, 0.035f, 0.16f, 0.02f, PINK, false);
			}
		}
		if (on.contains("wizard")) {
			cyl(l, s, 0, 0, 0, 0.39f, 0.39f, 0.035f, 0, 0, 20, false, PURPLE, false);
			cyl(l, s, 0, 0.03f, 0, 0.26f, 0.13f, 0.4f, 0.03f, 0, 16, false, PURPLE, false);
			cyl(l, s, 0.03f, 0.43f, 0, 0.13f, 0.0f, 0.38f, 0.16f, 0, 14, false, PURPLE, false);
			cyl(l, s, 0, 0.03f, 0, 0.265f, 0.255f, 0.06f, 0, 0, 16, false, GOLD, false);
			sph(l, s, 0.0f, 0.3f, -0.17f, 0.035f, 0.035f, 0.02f, GOLD, true);
			sph(l, s, 0.12f, 0.2f, -0.2f, 0.03f, 0.03f, 0.02f, GOLD, true);
			sph(l, s, -0.1f, 0.5f, -0.07f, 0.03f, 0.03f, 0.02f, GOLD, true);
		}
		if (on.contains("cowboy")) {
			cyl(l, s, 0, 0, 0, 0.36f, 0.36f, 0.03f, 0, 0, 20, false, BROWN, false);
			sph(l, s, -0.39f, 0.08f, 0, 0.09f, 0.06f, 0.3f, BROWN, false);
			sph(l, s, 0.39f, 0.08f, 0, 0.09f, 0.06f, 0.3f, BROWN, false);
			cyl(l, s, 0, 0.03f, 0, 0.23f, 0.2f, 0.2f, 0, 0, 18, false, BROWN, false);
			cyl(l, s, 0, 0.03f, 0, 0.235f, 0.23f, 0.05f, 0, 0, 18, false, BLACK, false);
			sph(l, s, 0, 0.23f, 0, 0.19f, 0.03f, 0.19f, BROWN, false);
		}
		if (on.contains("pirate")) {
			sph(l, s, 0, 0.08f, 0, 0.26f, 0.12f, 0.26f, BLACK, false);
			sph(l, s, -0.31f, 0.07f, 0, 0.17f, 0.045f, 0.22f, BLACK, false);
			sph(l, s, 0.31f, 0.07f, 0, 0.17f, 0.045f, 0.22f, BLACK, false);
			sph(l, s, 0, 0.07f, -0.3f, 0.2f, 0.045f, 0.12f, BLACK, false);
			sph(l, s, 0, 0.09f, -0.38f, 0.055f, 0.055f, 0.02f, WHITE, false);
			sph(l, s, -0.02f, 0.1f, -0.395f, 0.012f, 0.012f, 0.01f, BLACK, false);
			sph(l, s, 0.02f, 0.1f, -0.395f, 0.012f, 0.012f, 0.01f, BLACK, false);
		}
		if (on.contains("propeller")) {
			sph(l, s, 0, 0.02f, 0, 0.27f, 0.13f, 0.27f, hat, false);
			sph(l, s, 0, 0.15f, 0, 0.04f, 0.04f, 0.04f, BLACK, false);
			box(l, s, -0.28f, 0.2f, -0.035f, 0.56f, 0.015f, 0.07f, RED, false);
			box(l, s, -0.035f, 0.2f, -0.28f, 0.07f, 0.015f, 0.56f, BLUE, false);
			cyl(l, s, 0, 0.15f, 0, 0.015f, 0.015f, 0.055f, 0, 0, 6, false, BLACK, false);
		}
		if (on.contains("flowers")) {
			cyl(l, s, 0, 0, 0, 0.285f, 0.285f, 0.035f, 0, 0, 24, true, LIME, false);
			int[] fc = {PINK, YELLOW, WHITE, RED, 0xFF9F43, AMETHYST};
			for (int i = 0; i < 12; i++) {
				double a = Math.PI * 2 * i / 12;
				float fx = (float) Math.cos(a) * 0.29f, fz = (float) Math.sin(a) * 0.29f;
				sph(l, s, fx, 0.03f, fz, 0.055f, 0.055f, 0.055f, fc[i % fc.length], false);
				sph(l, s, fx, 0.05f, fz, 0.022f, 0.022f, 0.022f, YELLOW, true);
			}
		}
		if (on.contains("antennae")) {
			for (int sg = -1; sg <= 1; sg += 2) {
				cyl(l, s, sg * 0.09f, 0, -0.03f, 0.014f, 0.012f, 0.24f, sg * 0.07f, 0, 6, false, BLACK, false);
				sph(l, s, sg * 0.16f, 0.27f, -0.03f, 0.055f, 0.055f, 0.055f, LIME, true);
			}
		}
		return l;
	}

	private static void crown(List<Shape> l, float s, int rgb, float spike, float mid, boolean gems, int gemRgb, boolean bright) {
		cyl(l, s, 0, 0, 0, 0.27f, 0.27f, 0.1f, 0, 0, 20, true, rgb, bright);
		for (int i = 0; i < 8; i++) {
			double a = Math.PI * 2 * i / 8;
			float h = (i % 2 == 0) ? mid : spike;
			cyl(l, s, (float) Math.cos(a) * 0.26f, 0.09f, (float) Math.sin(a) * 0.26f, 0.055f, 0f, h, 0, 0, 6, false, rgb, bright);
		}
		if (gems) {
			sph(l, s, 0, 0.06f, -0.275f, 0.04f, 0.04f, 0.02f, gemRgb, true);
			sph(l, s, -0.17f, 0.06f, -0.215f, 0.03f, 0.03f, 0.02f, gemRgb, true);
			sph(l, s, 0.17f, 0.06f, -0.215f, 0.03f, 0.03f, 0.02f, gemRgb, true);
		}
	}

	private static void box(List<Shape> l, float s, float x, float u, float z, float w, float h, float d, int rgb, boolean bright) {
		l.add(new Shape(Kind.BOX, x * s, u * s, z * s, w * s, h * s, d * s, 0, 0, 0, false, rgb, bright));
	}

	private static void cyl(List<Shape> l, float s, float cx, float u, float cz, float r0, float r1, float h,
							float shx, float shz, int seg, boolean open, int rgb, boolean bright) {
		l.add(new Shape(Kind.FRUSTUM, cx * s, u * s, cz * s, r0 * s, r1 * s, h * s, shx * s, shz * s, seg, open, rgb, bright));
	}

	private static void sph(List<Shape> l, float s, float cx, float cu, float cz, float rx, float ry, float rz, int rgb, boolean bright) {
		l.add(new Shape(Kind.SPHERE, cx * s, cu * s, cz * s, rx * s, ry * s, rz * s, 0, 0, 0, false, rgb, bright));
	}

	// ------------------------------------------------------------ Zeichnen im Spiel

	private static final float LX = 0.35f, LY = 0.85f, LZ = -0.40f;

	public static void emit(PoseStack.Pose pose, VertexConsumer vc, List<Shape> shapes, float baseUp) {
		for (Shape sh : shapes) {
			switch (sh.kind()) {
				case BOX -> emitBox(pose, vc, sh, baseUp);
				case FRUSTUM -> emitFrustum(pose, vc, sh, baseUp);
				default -> emitSphere(pose, vc, sh, baseUp);
			}
		}
	}

	private static void emitBox(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float bu) {
		float x0 = sh.x(), x1 = x0 + sh.a(), u0 = sh.u(), u1 = u0 + sh.b(), z0 = sh.z(), z1 = z0 + sh.c();
		quad(pose, vc, sh, bu, x0, u0, z0, x1, u0, z0, x1, u1, z0, x0, u1, z0);
		quad(pose, vc, sh, bu, x1, u0, z1, x0, u0, z1, x0, u1, z1, x1, u1, z1);
		quad(pose, vc, sh, bu, x0, u0, z1, x0, u0, z0, x0, u1, z0, x0, u1, z1);
		quad(pose, vc, sh, bu, x1, u0, z0, x1, u0, z1, x1, u1, z1, x1, u1, z0);
		quad(pose, vc, sh, bu, x0, u1, z0, x1, u1, z0, x1, u1, z1, x0, u1, z1);
		quad(pose, vc, sh, bu, x0, u0, z1, x1, u0, z1, x1, u0, z0, x0, u0, z0);
	}

	private static void emitFrustum(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float bu) {
		int n = Math.max(3, sh.seg());
		float cx = sh.x(), cz = sh.z(), u0 = sh.u(), u1 = sh.u() + sh.c();
		float tx = cx + sh.shx(), tz = cz + sh.shz();
		for (int i = 0; i < n; i++) {
			double a0 = Math.PI * 2 * i / n, a1 = Math.PI * 2 * (i + 1) / n;
			float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
			float bx0 = cx + c0 * sh.a(), bz0 = cz + s0 * sh.a(), bx1 = cx + c1 * sh.a(), bz1 = cz + s1 * sh.a();
			float ux0 = tx + c0 * sh.b(), uz0 = tz + s0 * sh.b(), ux1 = tx + c1 * sh.b(), uz1 = tz + s1 * sh.b();
			quad(pose, vc, sh, bu, bx0, u0, bz0, bx1, u0, bz1, ux1, u1, uz1, ux0, u1, uz0);
			if (!sh.open()) {
				if (sh.b() > 0.002f) quad(pose, vc, sh, bu, tx, u1, tz, ux0, u1, uz0, ux1, u1, uz1, tx, u1, tz);
				if (sh.a() > 0.002f) quad(pose, vc, sh, bu, cx, u0, cz, bx1, u0, bz1, bx0, u0, bz0, cx, u0, cz);
			}
		}
	}

	private static void emitSphere(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float bu) {
		final int lat = 6, lon = 10;
		for (int i = 0; i < lat; i++) {
			double p0 = -Math.PI / 2 + Math.PI * i / lat, p1 = -Math.PI / 2 + Math.PI * (i + 1) / lat;
			for (int j = 0; j < lon; j++) {
				double l0 = Math.PI * 2 * j / lon, l1 = Math.PI * 2 * (j + 1) / lon;
				quad(pose, vc, sh, bu,
						sx(sh, p0, l0), su(sh, p0), sz(sh, p0, l0), sx(sh, p0, l1), su(sh, p0), sz(sh, p0, l1),
						sx(sh, p1, l1), su(sh, p1), sz(sh, p1, l1), sx(sh, p1, l0), su(sh, p1), sz(sh, p1, l0));
			}
		}
	}

	private static float sx(Shape s, double p, double l) { return s.x() + (float) (Math.cos(p) * Math.cos(l)) * s.a(); }
	private static float su(Shape s, double p) { return s.u() + (float) Math.sin(p) * s.b(); }
	private static float sz(Shape s, double p, double l) { return s.z() + (float) (Math.cos(p) * Math.sin(l)) * s.c(); }

	/** Ein Viereck (beide Seiten sichtbar), Farbe nach Neigung zur Lichtrichtung. Koordinaten: x, u(oben), z. */
	private static void quad(PoseStack.Pose pose, VertexConsumer vc, Shape sh, float bu,
							 float x0, float u0, float z0, float x1, float u1, float z1,
							 float x2, float u2, float z2, float x3, float u3, float z3) {
		float ax = x2 - x0, au = u2 - u0, az = z2 - z0, bx = x3 - x1, bu2 = u3 - u1, bz = z3 - z1;
		float nx = au * bz - az * bu2, nu = az * bx - ax * bz, nz = ax * bu2 - au * bx;
		float len = (float) Math.sqrt(nx * nx + nu * nu + nz * nz);
		float f = 0.8f;
		if (len > 1e-8f) {
			float d = Math.abs((nx * LX + nu * LY + nz * LZ) / (len * 1.0f));
			f = 0.5f + 0.5f * Math.min(1f, d / 0.95f);
		}
		if (sh.bright()) f = Math.min(1f, f + 0.35f);
		int rgb = sh.rgb();
		int r = (int) (((rgb >> 16) & 255) * f), g = (int) (((rgb >> 8) & 255) * f), b = (int) ((rgb & 255) * f);
		int col = 0xFF000000 | (r << 16) | (g << 8) | b;
		float base = -0.5f - bu;
		v(pose, vc, x0, base - u0, z0, col); v(pose, vc, x1, base - u1, z1, col);
		v(pose, vc, x2, base - u2, z2, col); v(pose, vc, x3, base - u3, z3, col);
		v(pose, vc, x3, base - u3, z3, col); v(pose, vc, x2, base - u2, z2, col);
		v(pose, vc, x1, base - u1, z1, col); v(pose, vc, x0, base - u0, z0, col);
	}

	private static void v(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, int col) {
		vc.addVertex(pose, x, y, z).setColor(col);
	}
}
