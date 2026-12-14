package de.paras.zockhilfe;

import java.util.ArrayList;
import java.util.List;

/**
 * Begleiter-Pets aus einfarbigen Kästen (gleicher Stil wie die Hüte). Nur für den eigenen Spieler sichtbar.
 *
 * Koordinaten wie bei den Hüten: x = seitlich, u = nach oben, z = vorne(-)/hinten(+), in Blöcken.
 * Im Modell-Raum des Spielers ist y=0 die Oberkante von Körper/Schultern und y zeigt nach UNTEN,
 * deshalb gibt anchorY() den y-Wert zurück, an dem u=0 liegt.
 */
public final class Pets {
	private Pets() {}

	public static final String[] NAMES = {"Papagei", "Mini-Drache", "Geist", "Biene", "Fledermaus", "Katze"};
	public static final String[] MODES = {"Auf der Schulter", "Fliegt hinterher"};
	public static final String[] SIDES = {"Rechts", "Links"};
	public static final String[] PARROT_COLORS = {"Rot", "Blau", "Grün", "Türkis", "Grau"};
	private static final int[] PARROT_BODY = {0xD8262B, 0x2F5FCF, 0x3E9E2A, 0x52C7E0, 0x9AA0A8};
	private static final int[] PARROT_WING = {0x2F5FCF, 0xF5C02E, 0xD8262B, 0xF5C02E, 0x5E5E66};

	private static final int CAT = 5;

	public static boolean onShoulder(Config c) {
		return c.petMode == 0 || Math.floorMod(c.petType, NAMES.length) == CAT;
	}

	private static float time() { return (System.currentTimeMillis() % 3600000L) / 1000f; }

	/** Seite: rechts = -x im Modell-Raum (rechter Arm liegt bei -x). */
	private static float sideSign(Config c) { return c.petSide == 0 ? -1f : 1f; }

	/** Modell-Raum-y (nach unten positiv), an dem die Unterkante des Pets (u=0) liegt. */
	public static float anchorY(Config c) {
		if (onShoulder(c)) return -0.03f;
		return -0.42f + (float) Math.sin(time() * 2.2) * 0.05f;
	}

	public static List<Cosmetics.Shape> shapes(Config c) {
		List<Cosmetics.Shape> l = new ArrayList<>();
		float s = Math.max(0.3f, Math.min(2f, c.petScale));
		int type = Math.floorMod(c.petType, NAMES.length);
		boolean shoulder = onShoulder(c);
		float ox = sideSign(c) * (shoulder ? 0.375f : 0.62f);
		float oz = shoulder ? 0f : 0.42f;
		float t = time();
		float flap = shoulder ? 0f : (float) Math.sin(t * 14) * 0.05f;
		P p = new P(l, s, ox, oz);

		switch (type) {
			case 1 -> dragon(p, flap);
			case 2 -> ghost(p, shoulder ? 0.08f : 0f, t);
			case 3 -> bee(p, flap);
			case 4 -> bat(p, flap);
			case 5 -> cat(p, t);
			default -> {
				int ci = Math.floorMod(c.petColor, PARROT_BODY.length);
				parrot(p, PARROT_BODY[ci], PARROT_WING[ci], shoulder ? 0f : flap, shoulder ? 0.03f : 0f, t);
			}
		}
		return l;
	}

	/** Hilfsobjekt: legt Kästen relativ zum Pet-Ursprung an (skaliert). */
	private record P(List<Cosmetics.Shape> l, float s, float ox, float oz) {
		void b(float cx, float y, float cz, float w, float h, float d, int rgb, boolean bright) {
			l.add(new Cosmetics.Shape(Cosmetics.Kind.BOX, ox + (cx - w / 2f) * s, y * s, oz + (cz - d / 2f) * s,
					w * s, h * s, d * s, 0, 0, 0, false, rgb, bright));
		}
		void b(float cx, float y, float cz, float w, float h, float d, int rgb) { b(cx, y, cz, w, h, d, rgb, false); }
	}

	// ------------------------------------------------------------ Pets

	private static void parrot(P p, int col, int wing, float flap, float up, float t) {
		float y = up;
		float look = 0f;
		p.b(0.0f, y, 0, 0.035f, 0.04f, 0.03f, 0x555555);
		p.b(0.05f, y, 0, 0.035f, 0.04f, 0.03f, 0x555555);
		p.b(0.025f, y + 0.04f, 0, 0.17f, 0.24f, 0.15f, col);
		p.b(0.025f + look, y + 0.27f, -0.03f, 0.14f, 0.14f, 0.14f, col);
		p.b(0.025f + look, y + 0.36f, -0.01f, 0.04f, 0.07f, 0.06f, col);
		p.b(0.025f + look, y + 0.29f, -0.12f, 0.05f, 0.07f, 0.05f, 0xF5C02E);
		for (int sg = -1; sg <= 1; sg += 2) {
			p.b(0.025f + sg * 0.1f, y + 0.08f + flap, 0, 0.03f, 0.18f, 0.12f, wing);
			p.b(0.025f + look + sg * 0.045f, y + 0.31f, -0.105f, 0.025f, 0.025f, 0.005f, 0x111111);
		}
		p.b(0.025f, y, 0.1f, 0.08f, 0.08f, 0.12f, wing);
		p.b(0.025f, y - 0.03f, 0.16f, 0.06f, 0.05f, 0.06f, 0xF5C02E);
	}

	private static void dragon(P p, float flap) {
		p.b(0, 0, 0, 0.16f, 0.14f, 0.26f, 0x6E36B5);
		p.b(0, 0.08f, -0.18f, 0.13f, 0.12f, 0.13f, 0x6E36B5);
		p.b(0, 0.07f, -0.27f, 0.09f, 0.06f, 0.08f, 0x5A2B96);
		for (int sg = -1; sg <= 1; sg += 2) {
			p.b(sg * 0.04f, 0.2f, -0.18f, 0.025f, 0.07f, 0.025f, 0xF5C02E);
			p.b(sg * 0.17f, 0.13f + flap, 0, 0.2f, 0.02f, 0.16f, 0x3E1C6E);
			p.b(sg * 0.05f, 0.13f, -0.245f, 0.025f, 0.025f, 0.005f, 0xFFD93B, true);
		}
		p.b(0, 0.03f, 0.19f, 0.07f, 0.06f, 0.14f, 0x6E36B5);
		p.b(0, 0.04f, 0.3f, 0.04f, 0.04f, 0.1f, 0x5A2B96);
	}

	private static void ghost(P p, float up, float t) {
		float y = up;
		p.b(0, y, 0, 0.22f, 0.26f, 0.2f, 0xEEF2F7, true);
		float wob = (float) Math.sin(t * 5) * 0.01f;
		p.b(-0.075f, y - 0.06f + wob, 0, 0.06f, 0.07f, 0.2f, 0xEEF2F7, true);
		p.b(0, y - 0.08f - wob, 0, 0.06f, 0.07f, 0.2f, 0xEEF2F7, true);
		p.b(0.075f, y - 0.06f + wob, 0, 0.06f, 0.07f, 0.2f, 0xEEF2F7, true);
		for (int sg = -1; sg <= 1; sg += 2) p.b(sg * 0.05f, y + 0.14f, -0.102f, 0.04f, 0.06f, 0.005f, 0x1A1A22);
		p.b(0, y + 0.07f, -0.102f, 0.05f, 0.03f, 0.005f, 0x1A1A22);
	}

	private static void bee(P p, float flap) {
		p.b(0, 0, 0, 0.18f, 0.16f, 0.24f, 0xF5C02E);
		p.b(0, 0, 0.02f, 0.185f, 0.165f, 0.05f, 0x26262D);
		p.b(0, 0, 0.1f, 0.185f, 0.165f, 0.05f, 0x26262D);
		for (int sg = -1; sg <= 1; sg += 2) {
			p.b(sg * 0.05f, 0.09f, -0.122f, 0.04f, 0.04f, 0.005f, 0x26262D);
			p.b(sg * 0.07f, 0.16f + Math.abs(flap), -0.02f, 0.1f, 0.015f, 0.1f, 0xDDEBF7, true);
			p.b(sg * 0.04f, 0.16f, -0.13f, 0.015f, 0.06f, 0.015f, 0x26262D);
		}
		p.b(0, 0.04f, 0.14f, 0.03f, 0.03f, 0.04f, 0x26262D);
	}

	private static void bat(P p, float flap) {
		p.b(0, 0, 0, 0.12f, 0.16f, 0.1f, 0x4A3426);
		p.b(0, 0.16f, 0, 0.12f, 0.1f, 0.1f, 0x5E4230);
		for (int sg = -1; sg <= 1; sg += 2) {
			p.b(sg * 0.035f, 0.26f, 0, 0.03f, 0.05f, 0.03f, 0x4A3426);
			p.b(sg * 0.16f, 0.08f + flap, 0, 0.2f, 0.12f, 0.02f, 0x2A1E18);
			p.b(sg * 0.28f, 0.04f + flap * 1.6f, 0, 0.06f, 0.08f, 0.02f, 0x2A1E18);
			p.b(sg * 0.03f, 0.2f, -0.052f, 0.025f, 0.025f, 0.005f, 0xF87171, true);
		}
	}

	private static void cat(P p, float t) {
		float y = 0.08f; // Beine stehen auf der Schulter
		float tail = (float) Math.sin(t * 2.5) * 0.03f;
		p.b(0, y, 0, 0.14f, 0.12f, 0.26f, 0xF08A1F);
		p.b(0, y + 0.08f, -0.17f, 0.14f, 0.12f, 0.12f, 0xF08A1F);
		for (int sg = -1; sg <= 1; sg += 2) {
			p.b(sg * 0.045f, y + 0.2f, -0.18f, 0.04f, 0.05f, 0.03f, 0xF08A1F);
			p.b(sg * 0.035f, y + 0.14f, -0.232f, 0.025f, 0.025f, 0.005f, 0x3E8E2A);
			p.b(sg * 0.045f, y - 0.08f, -0.08f, 0.035f, 0.08f, 0.035f, 0xF08A1F);
			p.b(sg * 0.045f, y - 0.08f, 0.09f, 0.035f, 0.08f, 0.035f, 0xF08A1F);
		}
		p.b(tail, y + 0.12f, 0.18f, 0.03f, 0.12f, 0.03f, 0xF08A1F);
		p.b(0, y + 0.12f, -0.232f, 0.04f, 0.02f, 0.005f, 0xF39BBE);
	}
}
