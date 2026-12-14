package de.paras.zockhilfe;

/** Farbschemata fuer das Menue. Alle Farben sind ARGB. */
public final class Theme {
	public static final String[] NAMES = {"Mitternacht", "Schwarz", "Wald", "Violett", "Blutrot", "Ozean",
			"Sonnenuntergang", "Smaragd", "Gold", "Eis", "Kirschblüte", "Graphit"};
	private static final int[] TOP =    {0xFF0B1020, 0xFF050505, 0xFF0A1F14, 0xFF1A0B2E, 0xFF200808, 0xFF061C2B,
			0xFF2A0F2E, 0xFF04201A, 0xFF1F1606, 0xFF0B1A26, 0xFF26101C, 0xFF121417};
	private static final int[] BOTTOM = {0xFF1B1F3B, 0xFF161616, 0xFF133524, 0xFF3A1B5E, 0xFF4A1414, 0xFF0E4A6B,
			0xFF7A2E1E, 0xFF0B4A3A, 0xFF4A3510, 0xFF2C5470, 0xFF5E2440, 0xFF2A2E35};
	private static final int[] PANEL =  {0xF0141A2E, 0xF00E0E0E, 0xF00E2418, 0xF01E1033, 0xF0260E0E, 0xF00A2638,
			0xF0281224, 0xF0082A22, 0xF0241B0A, 0xF0102231, 0xF02A1220, 0xF0181B20};
	private static final int[] CARD =   {0xFF1C2340, 0xFF1C1C1C, 0xFF173525, 0xFF2B1850, 0xFF3A1717, 0xFF123A56,
			0xFF3E1C30, 0xFF0F3B30, 0xFF3A2B10, 0xFF183449, 0xFF401B30, 0xFF23272E};

	public static final String[] ACCENT_NAMES = {"Cyan", "Lila", "Pink", "Gruen", "Gelb", "Orange", "Rot", "Weiss",
			"Türkis", "Indigo", "Gold", "Mint", "Koralle", "Himmelblau"};
	public static final int[] ACCENTS = {0x38BDF8, 0xA78BFA, 0xF472B6, 0x4ADE80, 0xFACC15, 0xFB923C, 0xF87171, 0xE5E7EB,
			0x2DD4BF, 0x818CF8, 0xF59E0B, 0x6EE7B7, 0xFF7F6B, 0x7DD3FC};

	public static final String[] GLASS_NAMES = {"Klar (Weiß)", "Blau", "Violett", "Grün", "Rot", "Dunkel", "Pink", "Gold", "Türkis"};
	private static final int[] GLASS_RGB = {0xFFFFFF, 0x7C9CFF, 0xB98CFF, 0x6BE09A, 0xFF8C8C, 0x3A3A4A, 0xFF9BD0, 0xFFD27A, 0x6FE3D8};

	public static final String[] PARTICLE_NAMES = {"Punkte", "Sterne", "Schnee", "Blasen", "Glühwürmchen"};
	public static final String[] BORDER_NAMES = {"Dünn", "Leuchtend", "Keiner"};

	public static int glassRgb() {
		return GLASS_RGB[Math.floorMod(Config.get().glassTint, GLASS_RGB.length)];
	}

	public static final int TEXT = 0xFFF1F5F9;
	public static final int MUTED = 0xFF94A3B8;
	public static final int GREEN = 0xFF4ADE80;
	public static final int RED = 0xFFF87171;

	private static int idx() {
		int t = Config.get().theme;
		return Math.floorMod(t, NAMES.length);
	}

	public static int top() { return TOP[idx()]; }
	public static int bottom() { return BOTTOM[idx()]; }
	public static int panel() { return PANEL[idx()]; }
	public static int card() { return CARD[idx()]; }

	public static int accent() {
		Config c = Config.get();
		if (c.accentRainbow) {
			float h = (System.currentTimeMillis() % 12000L) / 12000f;
			return 0xFF000000 | Shockwave.hsv(h);
		}
		return 0xFF000000 | ACCENTS[Math.floorMod(c.accent, ACCENTS.length)];
	}

	/** Akzentfarbe mit eigener Deckkraft (0-255). */
	public static int accentA(int alpha) {
		return (alpha << 24) | (accent() & 0xFFFFFF);
	}
}
