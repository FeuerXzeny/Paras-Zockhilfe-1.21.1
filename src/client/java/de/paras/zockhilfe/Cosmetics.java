package de.paras.zockhilfe;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Beschreibt alle Cosmetics als Listen von Quadern (aus Blöcken). Wird für Spiel UND Vorschau genutzt. */
public final class Cosmetics {
	private Cosmetics() {}

	/** Quader: x/z = linke/vordere Ecke, u = Höhe über der Basis, alles in Blöcken, schon skaliert. */
	public record Box(float x, float u, float z, float w, float h, float d, Block block, int rgb, boolean bright) {}

	public static final String[] IDS = {"hat", "top", "crown", "halo", "horns", "diamondcrown", "cat", "bunny", "wizard",
			"cowboy", "pirate", "propeller", "flowers", "antennae"};
	public static final String[] NAMES = {"Weihnachtsmütze", "Zylinder", "Krone", "Heiligenschein", "Teufelshörner",
			"Diamant-Krone", "Katzenohren", "Hasenohren", "Zauberhut", "Cowboyhut", "Piratenhut", "Propeller-Kappe",
			"Blumenkranz", "Antennen"};
	public static final String[] COLOR_NAMES = {"Rot", "Grün", "Blau", "Lila", "Schwarz", "Orange", "Pink"};
	private static final Block[] COLOR_BLOCKS = {Blocks.RED_WOOL, Blocks.GREEN_WOOL, Blocks.BLUE_WOOL, Blocks.PURPLE_WOOL,
			Blocks.BLACK_WOOL, Blocks.ORANGE_WOOL, Blocks.PINK_WOOL};
	private static final int[] COLOR_RGB = {0xB02E26, 0x5E7C16, 0x3C44AA, 0x8932B8, 0x1D1D21, 0xF9801D, 0xF38BAA};

	public static final int WHITE = 0xF2F2F2, GOLD = 0xFAD64A, BLACK = 0x1D1D21, RED = 0xB02E26, PINK = 0xF38BAA,
			DIAMOND = 0x4AEDD9, PURPLE = 0x8932B8, BROWN = 0x835432, YELLOW = 0xF8C527, LIME = 0x70B919, BLUE = 0x3C44AA;

	/** Höhe der Basis über der Kopfoberseite (Helm-Dicke + eigener Abstand). */
	public static float baseUp(Config c) { return Math.max(0f, 0.0625f + c.cosLift); }

	public static boolean any(Config c) { return !c.cosEnabled.isEmpty(); }

	public static boolean get(Config c, int i) { return c.cosEnabled.contains(IDS[i]); }

	public static void set(Config c, int i, boolean v) {
		if (v) c.cosEnabled.add(IDS[i]); else c.cosEnabled.remove(IDS[i]);
	}

	public static List<Box> boxes(Config c) {
		List<Box> l = new ArrayList<>();
		float s = Math.max(0.2f, c.cosScale);
		int ci = Math.floorMod(c.cosColor, COLOR_BLOCKS.length);
		Block hat = COLOR_BLOCKS[ci];
		int hatRgb = COLOR_RGB[ci];
		java.util.Set<String> on = c.cosEnabled;

		if (on.contains("hat")) {
			add(l, s, -0.31f, 0f, -0.31f, 0.62f, 0.1f, 0.62f, Blocks.WHITE_WOOL, WHITE, false);
			add(l, s, -0.26f, 0.1f, -0.26f, 0.52f, 0.1f, 0.52f, hat, hatRgb, false);
			add(l, s, -0.21f, 0.2f, -0.21f, 0.42f, 0.1f, 0.42f, hat, hatRgb, false);
			add(l, s, -0.16f, 0.3f, -0.16f, 0.32f, 0.1f, 0.32f, hat, hatRgb, false);
			add(l, s, -0.02f, 0.4f, -0.12f, 0.22f, 0.1f, 0.24f, hat, hatRgb, false);
			add(l, s, 0.08f, 0.5f, -0.09f, 0.16f, 0.1f, 0.18f, hat, hatRgb, false);
			add(l, s, 0.09f, 0.6f, -0.08f, 0.14f, 0.14f, 0.16f, Blocks.WHITE_WOOL, WHITE, false);
		}
		if (on.contains("top")) {
			add(l, s, -0.35f, 0f, -0.35f, 0.7f, 0.05f, 0.7f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.22f, 0.05f, -0.22f, 0.44f, 0.38f, 0.44f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.225f, 0.05f, -0.225f, 0.45f, 0.08f, 0.45f, Blocks.RED_WOOL, RED, false);
		}
		if (on.contains("crown")) crown(l, s, Blocks.GOLD_BLOCK, GOLD, 0.12f, 0.18f, null, 0, false);
		if (on.contains("diamondcrown")) crown(l, s, Blocks.DIAMOND_BLOCK, DIAMOND, 0.16f, 0.26f, Blocks.AMETHYST_BLOCK, 0x8F6BBF, true);
		if (on.contains("halo")) {
			Block g = Blocks.GOLD_BLOCK;
			add(l, s, -0.3f, 0.18f, -0.3f, 0.6f, 0.04f, 0.05f, g, GOLD, true);
			add(l, s, -0.3f, 0.18f, 0.25f, 0.6f, 0.04f, 0.05f, g, GOLD, true);
			add(l, s, -0.3f, 0.18f, -0.25f, 0.05f, 0.04f, 0.5f, g, GOLD, true);
			add(l, s, 0.25f, 0.18f, -0.25f, 0.05f, 0.04f, 0.5f, g, GOLD, true);
		}
		if (on.contains("horns")) {
			Block r = Blocks.RED_CONCRETE;
			for (int sign = -1; sign <= 1; sign += 2) {
				float[] cx = {0.20f, 0.23f, 0.27f, 0.31f};
				float[] w = {0.1f, 0.1f, 0.08f, 0.06f};
				for (int i = 0; i < 4; i++) {
					float x = sign * cx[i] - w[i] / 2f;
					add(l, s, x, 0.1f * i, -0.05f, w[i], 0.1f, w[i], r, RED, false);
				}
			}
		}
		if (on.contains("cat")) {
			for (int sign = -1; sign <= 1; sign += 2) {
				add(l, s, sign * 0.17f - 0.08f, 0f, -0.1f, 0.16f, 0.08f, 0.14f, Blocks.BLACK_WOOL, BLACK, false);
				add(l, s, sign * 0.17f - 0.055f, 0.08f, -0.08f, 0.11f, 0.08f, 0.1f, Blocks.BLACK_WOOL, BLACK, false);
				add(l, s, sign * 0.17f - 0.03f, 0.16f, -0.06f, 0.06f, 0.06f, 0.06f, Blocks.BLACK_WOOL, BLACK, false);
				add(l, s, sign * 0.17f - 0.035f, 0.02f, -0.115f, 0.07f, 0.09f, 0.02f, Blocks.PINK_WOOL, PINK, false);
			}
		}
		if (on.contains("bunny")) {
			for (int sign = -1; sign <= 1; sign += 2) {
				add(l, s, sign * 0.12f - 0.05f, 0f, -0.03f, 0.1f, 0.36f, 0.06f, Blocks.WHITE_WOOL, WHITE, false);
				add(l, s, sign * 0.12f - 0.03f, 0.04f, -0.04f, 0.06f, 0.26f, 0.02f, Blocks.PINK_WOOL, PINK, false);
			}
		}
		if (on.contains("wizard")) {
			add(l, s, -0.36f, 0f, -0.36f, 0.72f, 0.05f, 0.72f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.25f, 0.05f, -0.25f, 0.5f, 0.12f, 0.5f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.2f, 0.17f, -0.2f, 0.4f, 0.12f, 0.4f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.15f, 0.29f, -0.15f, 0.3f, 0.12f, 0.3f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.1f, 0.41f, -0.1f, 0.2f, 0.12f, 0.2f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.02f, 0.53f, -0.06f, 0.14f, 0.12f, 0.12f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, 0.06f, 0.65f, -0.04f, 0.08f, 0.1f, 0.08f, Blocks.PURPLE_WOOL, PURPLE, false);
			add(l, s, -0.255f, 0.08f, -0.13f, 0.03f, 0.05f, 0.05f, Blocks.GOLD_BLOCK, GOLD, true);
			add(l, s, 0.225f, 0.1f, 0.05f, 0.03f, 0.05f, 0.05f, Blocks.GOLD_BLOCK, GOLD, true);
			add(l, s, -0.205f, 0.22f, 0.1f, 0.03f, 0.05f, 0.05f, Blocks.GOLD_BLOCK, GOLD, true);
		}
		if (on.contains("cowboy")) {
			add(l, s, -0.4f, 0f, -0.36f, 0.8f, 0.05f, 0.72f, Blocks.BROWN_WOOL, BROWN, false);
			add(l, s, -0.44f, 0.05f, -0.36f, 0.06f, 0.07f, 0.72f, Blocks.BROWN_WOOL, BROWN, false);
			add(l, s, 0.38f, 0.05f, -0.36f, 0.06f, 0.07f, 0.72f, Blocks.BROWN_WOOL, BROWN, false);
			add(l, s, -0.23f, 0.05f, -0.23f, 0.46f, 0.2f, 0.46f, Blocks.BROWN_WOOL, BROWN, false);
			add(l, s, -0.2f, 0.25f, -0.2f, 0.4f, 0.04f, 0.4f, Blocks.BROWN_WOOL, BROWN, false);
			add(l, s, -0.235f, 0.05f, -0.235f, 0.47f, 0.05f, 0.47f, Blocks.BLACK_WOOL, BLACK, false);
		}
		if (on.contains("pirate")) {
			add(l, s, -0.27f, 0f, -0.27f, 0.54f, 0.1f, 0.54f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.5f, 0f, -0.2f, 0.25f, 0.08f, 0.4f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, 0.25f, 0f, -0.2f, 0.25f, 0.08f, 0.4f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.45f, 0.08f, -0.14f, 0.2f, 0.06f, 0.28f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, 0.25f, 0.08f, -0.14f, 0.2f, 0.06f, 0.28f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.22f, 0.1f, -0.22f, 0.44f, 0.12f, 0.44f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.07f, 0.03f, -0.285f, 0.14f, 0.12f, 0.02f, Blocks.WHITE_WOOL, WHITE, false);
			add(l, s, -0.05f, 0.1f, -0.29f, 0.03f, 0.03f, 0.01f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, 0.02f, 0.1f, -0.29f, 0.03f, 0.03f, 0.01f, Blocks.BLACK_WOOL, BLACK, false);
		}
		if (on.contains("propeller")) {
			add(l, s, -0.27f, 0f, -0.27f, 0.54f, 0.1f, 0.54f, hat, hatRgb, false);
			add(l, s, -0.2f, 0.1f, -0.2f, 0.4f, 0.06f, 0.4f, hat, hatRgb, false);
			add(l, s, -0.03f, 0.16f, -0.03f, 0.06f, 0.1f, 0.06f, Blocks.BLACK_WOOL, BLACK, false);
			add(l, s, -0.28f, 0.26f, -0.04f, 0.56f, 0.02f, 0.08f, Blocks.RED_WOOL, RED, false);
			add(l, s, -0.04f, 0.26f, -0.28f, 0.08f, 0.02f, 0.56f, Blocks.BLUE_WOOL, BLUE, false);
		}
		if (on.contains("flowers")) {
			add(l, s, -0.29f, 0f, -0.29f, 0.58f, 0.04f, 0.04f, Blocks.LIME_WOOL, LIME, false);
			add(l, s, -0.29f, 0f, 0.25f, 0.58f, 0.04f, 0.04f, Blocks.LIME_WOOL, LIME, false);
			add(l, s, -0.29f, 0f, -0.25f, 0.04f, 0.04f, 0.5f, Blocks.LIME_WOOL, LIME, false);
			add(l, s, 0.25f, 0f, -0.25f, 0.04f, 0.04f, 0.5f, Blocks.LIME_WOOL, LIME, false);
			Block[] fb = {Blocks.PINK_WOOL, Blocks.YELLOW_WOOL, Blocks.WHITE_WOOL, Blocks.RED_WOOL};
			int[] fc = {PINK, YELLOW, WHITE, RED};
			float[][] pos = {{-0.27f, -0.27f}, {-0.05f, -0.29f}, {0.17f, -0.27f}, {0.27f, -0.05f}, {0.27f, 0.17f},
					{0.05f, 0.27f}, {-0.17f, 0.27f}, {-0.29f, 0.05f}, {-0.29f, -0.17f}, {0.17f, 0.27f}, {-0.05f, 0.27f}, {0.27f, -0.27f}};
			for (int i = 0; i < pos.length; i++) {
				add(l, s, pos[i][0] - 0.03f, 0.04f, pos[i][1] - 0.03f, 0.07f, 0.07f, 0.07f, fb[i % 4], fc[i % 4], false);
			}
		}
		if (on.contains("antennae")) {
			for (int sign = -1; sign <= 1; sign += 2) {
				add(l, s, sign * 0.1f - 0.015f, 0f, -0.02f, 0.03f, 0.16f, 0.03f, Blocks.BLACK_WOOL, BLACK, false);
				add(l, s, sign * 0.14f - 0.015f, 0.16f, -0.02f, 0.03f, 0.14f, 0.03f, Blocks.BLACK_WOOL, BLACK, false);
				add(l, s, sign * 0.14f - 0.05f, 0.3f, -0.05f, 0.1f, 0.1f, 0.1f, Blocks.LIME_CONCRETE, LIME, true);
			}
		}
		return l;
	}

	private static void crown(List<Box> l, float s, Block b, int rgb, float spikeH, float midH, Block gem, int gemRgb, boolean bright) {
		add(l, s, -0.25f, 0f, -0.25f, 0.5f, 0.1f, 0.05f, b, rgb, bright);
		add(l, s, -0.25f, 0f, 0.2f, 0.5f, 0.1f, 0.05f, b, rgb, bright);
		add(l, s, -0.25f, 0f, -0.2f, 0.05f, 0.1f, 0.4f, b, rgb, bright);
		add(l, s, 0.2f, 0f, -0.2f, 0.05f, 0.1f, 0.4f, b, rgb, bright);
		float[] sx = {-0.25f, 0.19f, -0.03f};
		float[] sh = {spikeH, spikeH, midH};
		for (int i = 0; i < 3; i++) add(l, s, sx[i], 0.1f, -0.25f, 0.06f, sh[i], 0.05f, b, rgb, bright);
		add(l, s, -0.25f, 0.1f, 0.2f, 0.06f, spikeH, 0.05f, b, rgb, bright);
		add(l, s, 0.19f, 0.1f, 0.2f, 0.06f, spikeH, 0.05f, b, rgb, bright);
		add(l, s, -0.1f, 0.1f, 0.2f, 0.06f, spikeH * 0.8f, 0.05f, b, rgb, bright);
		add(l, s, 0.04f, 0.1f, 0.2f, 0.06f, spikeH * 0.8f, 0.05f, b, rgb, bright);
		if (gem != null) {
			add(l, s, -0.04f, 0.03f, -0.26f, 0.08f, 0.05f, 0.02f, gem, gemRgb, true);
			add(l, s, -0.17f, 0.03f, -0.26f, 0.05f, 0.04f, 0.02f, gem, gemRgb, true);
			add(l, s, 0.12f, 0.03f, -0.26f, 0.05f, 0.04f, 0.02f, gem, gemRgb, true);
		}
	}

	private static void add(List<Box> l, float s, float x, float u, float z, float w, float h, float d, Block b, int rgb, boolean bright) {
		l.add(new Box(x * s, u * s, z * s, w * s, h * s, d * s, b, rgb, bright));
	}
}
