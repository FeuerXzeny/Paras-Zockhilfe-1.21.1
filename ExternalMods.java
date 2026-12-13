package de.paras.zockhilfe;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.Screen;

/** Brücke zu den eingebauten Mods FancyLoot und SkyLyrics (per Reflection, damit nichts crasht wenn sie fehlen). */
public final class ExternalMods {
	private ExternalMods() {}

	public static final String[] FL_MODES = {"3D drehend (Vanilla)", "3D zur Kamera", "3D stehend", "2D drehend", "2D zur Kamera", "2D stehend (alt)"};

	// ---------------- FancyLoot ----------------
	private static Object flCfg() {
		try {
			return Class.forName("me.catsflex.fancyloot.config.ModConfiguration").getMethod("getInstance").invoke(null);
		} catch (Throwable t) { return null; }
	}

	private static void flSave(Object c) {
		try { c.getClass().getMethod("save").invoke(c); } catch (Throwable ignored) {}
	}

	public static boolean flAvailable() { return flCfg() != null; }

	public static boolean flEnabled() {
		Object c = flCfg();
		try { return c != null && c.getClass().getField("isEnabled").getBoolean(c); } catch (Throwable t) { return false; }
	}

	public static void flSetEnabled(boolean v) {
		Object c = flCfg();
		if (c == null) return;
		try { c.getClass().getField("isEnabled").setBoolean(c, v); flSave(c); } catch (Throwable ignored) {}
	}

	public static int flMode() {
		Object c = flCfg();
		try { return ((Enum<?>) c.getClass().getField("itemRenderMode").get(c)).ordinal(); } catch (Throwable t) { return 0; }
	}

	public static void flSetMode(int i) {
		Object c = flCfg();
		if (c == null) return;
		try {
			var f = c.getClass().getField("itemRenderMode");
			Object[] vals = f.getType().getEnumConstants();
			f.set(c, vals[Math.floorMod(i, vals.length)]);
			flSave(c);
		} catch (Throwable ignored) {}
	}

	// ---------------- SkyLyrics ----------------
	private static Class<?> skyCfgClass() throws Exception { return Class.forName("com.skylyrics.Config"); }

	public static boolean skyAvailable() {
		return FabricLoader.getInstance().isModLoaded("skylyrics");
	}

	public static boolean skyEnabled() {
		try {
			Class<?> c = skyCfgClass();
			Object inst = c.getField("I").get(null);
			return c.getField("lyricsEnabled").getBoolean(inst);
		} catch (Throwable t) { return false; }
	}

	public static void skySetEnabled(boolean v) {
		try {
			Class<?> c = skyCfgClass();
			Object inst = c.getField("I").get(null);
			c.getField("lyricsEnabled").setBoolean(inst, v);
			c.getMethod("save").invoke(null);
		} catch (Throwable ignored) {}
	}

	public static Screen skyScreen() {
		try {
			return (Screen) Class.forName("com.skylyrics.ui.SkyLyricsScreen").getConstructor().newInstance();
		} catch (Throwable t) { return null; }
	}
}
