package de.paras.zockhilfe;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Alle Einstellungen der Mod. Wird als JSON in config/paras_zockhilfe.json gespeichert. */
public class Config {
	/** Einstellungen eines Hit-Effekts (Hits, Mace-Hits oder Totem-Pops). */
	public static class HitProfile {
		public boolean enabled = true;
		/** 0 Ring, 1 Doppelring, 2 Kuppel, 3 Spirale, 4 Saeule, 5 Funken, 6 Puls */
		public int effect = 0;
		public int color = 0x38BDF8;
		public boolean rainbow = false;
		public float range = 3.0f;
		public float thickness = 0.7f;
		public int duration = 10;
		public int opacity = 90;
		public boolean sparks = false;
		/** Hits: 0 alle, 1 Spieler, 2 Monster. Pops: 0 alle, 1 nur andere, 2 nur ich. */
		public int filter = 0;
	}

	/** Einstellungen der Kill-Effekte. */
	public static class KillProfile {
		public boolean enabled = false;
		/** 0 Blitz, 1 K.O., 2 Seelen, 3 Feuerwerk, 4 Explosion, 5 Konfetti */
		public int effect = 0;
		public int color = 0xFACC15;
		public int opacity = 90;
		public float size = 1.0f;
		/** 0 alle, 1 nur Spieler, 2 nur Mobs (alles ausser Spielern), 3 nur feindliche Monster */
		public int filter = 0;
		/** Dauer in Ticks (20 = 1 Sekunde). */
		public int duration = 20;
	}

	/** Ein gespeichertes Inventar ("Screenshot"): Item-ID + Anzahl pro Slot. */
	public static class InvSnapshot {
		public String name = "";
		public long time = 0L;
		/** Slot 0-8 Hotbar, 9-35 Inventar, 36-39 Rüstung (Schuhe..Helm), 40 Offhand. "" = leer. */
		public String[] ids = new String[0];
		public int[] counts = new int[0];
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config instance;

	// ---------- Design ----------
	public int theme = 0;
	public int accent = 0;
	public boolean animatedBackground = true;
	/** 0 = Standard, 1 = Glas */
	public int menuStyle = 1;
	public int glassOpacity = 22;
	public int glassTint = 0;
	/** Akzentfarbe läuft langsam durch alle Farben. */
	public boolean accentRainbow = false;
	/** 0 Punkte, 1 Sterne, 2 Schnee, 3 Blasen, 4 Glühwürmchen */
	public int particleStyle = 0;
	public int particleAmount = 46;
	/** 0 dünn, 1 leuchtend, 2 keiner */
	public int panelBorder = 0;
	/** Abdunklung hinter dem Menü im Glas-Stil (Prozent). */
	public int backdropDim = 40;
	/** Updates: 0 = automatisch laden, 1 = fragen, 2 = aus. */
	public int updateMode = 1;

	// ---------- Drop Guard ----------
	public boolean dropGuard = true;
	public Set<String> protectedItems = new LinkedHashSet<>();
	/** 0 = Farbe, 1 = Schloss, 2 = keine Anzeige */
	public int indicatorMode = 1;
	public int indicatorColor = 0xFF3B30;
	public int indicatorOpacity = 45;
	public boolean altBypass = true;
	public boolean showBlockMessage = true;

	// ---------- Hand-Items (Ego-Perspektive) ----------
	public boolean handEnabled = false;
	public float handScale = 1.0f;
	public float handX = 0f;
	public float handY = 0f;
	public float handZ = 0f;

	// ---------- Totem-Pop Animation ----------
	public boolean totemEnabled = false;
	public float totemScale = 1.0f;

	// ---------- Ruestung ausblenden ----------
	public boolean armorHide = false;
	/** Reihenfolge: Helm, Brustplatte, Hose, Schuhe. true = ausblenden. */
	public boolean[] armorSelf = new boolean[4];
	public boolean[] armorOthers = new boolean[4];

	// ---------- Cosmetics ----------
	public Set<String> cosEnabled = new LinkedHashSet<>();
	public boolean cosHat = false;
	public boolean cosTop = false;
	public boolean cosCrown = false;
	public boolean cosHalo = false;
	public boolean cosHorns = false;
	public float cosScale = 1.0f;
	public float cosLift = -0.04f;
	public int cosColor = 0;
	// ---------- Begleiter-Pet (Teil der Cosmetics) ----------
	public boolean petEnabled = false;
	/** 0 Papagei, 1 Mini-Drache, 2 Geist, 3 Biene, 4 Fledermaus, 5 Katze */
	public int petType = 0;
	/** 0 auf der Schulter, 1 fliegt hinterher (Katze sitzt immer auf der Schulter) */
	public int petMode = 0;
	/** 0 rechts, 1 links */
	public int petSide = 0;
	public int petColor = 0;
	public float petScale = 1.0f;

	// ---------- HUD ----------
	public boolean hudEnabled = false;
	public boolean hudCps = true;
	public boolean hudCombo = true;
	public boolean hudTotems = true;
	public boolean hudPops = true;
	/** 0 = oben links, 1 = oben rechts, 2 = unten links, 3 = unten rechts */
	public int hudCorner = 0;
	/** Position als Anteil des freien Platzes (0 = links/oben, 1 = rechts/unten). */
	public float hudX = 0f;
	public float hudY = 0f;
	public float hudScale = 1.0f;
	public int hudBgOpacity = 44;
	public boolean hudPopsAtName = true;
	public boolean hudPopsEnemies = false;

	// ---------- Hit Tweaks (3 Profile) ----------
	public int profilesVersion = 0;
	public HitProfile hits = new HitProfile();
	public HitProfile mace = new HitProfile();
	public HitProfile pop = new HitProfile();
	public KillProfile kill = new KillProfile();

	// ---------- Items am Boden ----------
	public boolean groundEnabled = true;
	public float groundScale = 1.0f;
	/** 0 Vanilla, 1 3D zur Kamera, 2 3D stehend, 3 2D drehend, 4 2D zur Kamera, 5 2D stehend (2D = papierdünn) */
	public int groundMode = 0;
	public boolean groundBob = true;
	public float groundSpin = 1.0f;
	public Map<String, Float> groundItems = new HashMap<>();

	// ---------- Inventar-Screenshots ----------
	public List<InvSnapshot> invSnaps = new ArrayList<>();
	/** Welcher Screenshot neben dem Inventar angezeigt wird (-1 = keiner). */
	public int invShown = -1;
	/** Auch in Kisten/Öfen usw. anzeigen, nicht nur im eigenen Inventar. */
	public boolean invInContainers = true;
	/** Position der Box als Anteil des freien Platzes (0..1). -1 = Standard (oben rechts). */
	public float invBoxX = -1f;
	public float invBoxY = -1f;
	/** Zuletzt angezeigte Box (zum Wiederöffnen über den Knopf "Inventare"). */
	public int invLastShown = 0;

	// ---------- InvSee Summary (Item-Zähler neben Inventaren) ----------
	public boolean sumEnabled = false;
	public boolean sumNames = true;
	public boolean sumArmor = true;
	/** Hintergrund-Deckkraft in Prozent. */
	public int sumBg = 70;
	/** 0 = Liste, 1 = Kompakt (nur Symbole) */
	public int sumLayout = 0;
	public boolean sumOwn = false;
	public boolean sumChests = true;
	public boolean sumEnder = true;
	public boolean sumOthers = true;
	public List<String> sumItems = new ArrayList<>(List.of("minecraft:totem_of_undying", "minecraft:end_crystal",
			"minecraft:enchanted_golden_apple", "minecraft:firework_rocket", "minecraft:ender_pearl",
			"minecraft:cobweb", "minecraft:experience_bottle"));
	public float sumX = -1f;
	public float sumY = -1f;

	// ---------- Totem-Anzeige an der Hotbar ----------
	public boolean totemSlot = false;
	/** 0 = unter, 1 = ueber, 2 = rechts, 3 = links vom Totem */
	public int totemSlotNum = 0;
	public int totemSlotDist = 2;
	public int totemSlotX = 0;
	public int totemSlotY = 0;
	public int hudPopYellow = 5;
	public int hudPopRed = 8;

	// ---------- Hit Tweaks (alte Felder, nur fuer Uebernahme alter Dateien) ----------
	public boolean hitTweaks = true;
	public boolean shockwave = true;
	public int shockColor = 0x38BDF8;
	public boolean rainbow = false;
	public float range = 3.0f;
	public float size = 0.7f;
	public int density = 3;
	public int duration = 10;
	/** 0 = Ring, 1 = Doppelring, 2 = Kuppel */
	public int style = 0;
	public boolean sparks = false;
	/** 0 = alle Lebewesen, 1 = nur Spieler, 2 = nur Monster, 3 = nur Mace, 4 = nur Totem-Pop */
	public int target = 0;

	public static Config get() {
		if (instance == null) load();
		return instance;
	}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("paras_zockhilfe.json");
	}

	public static void load() {
		try {
			Path f = file();
			if (Files.exists(f)) {
				instance = GSON.fromJson(Files.readString(f), Config.class);
			}
		} catch (Exception e) {
			System.err.println("[Paras Zockhilfe] Config konnte nicht geladen werden: " + e);
		}
		if (instance == null) instance = new Config();
		if (instance.protectedItems == null) instance.protectedItems = new LinkedHashSet<>();
		if (instance.cosEnabled == null) instance.cosEnabled = new LinkedHashSet<>();
		if (instance.armorSelf == null || instance.armorSelf.length != 4) instance.armorSelf = new boolean[4];
		if (instance.armorOthers == null || instance.armorOthers.length != 4) instance.armorOthers = new boolean[4];
		if (instance.hits == null) instance.hits = new HitProfile();
		if (instance.mace == null) instance.mace = new HitProfile();
		if (instance.pop == null) instance.pop = new HitProfile();
		if (instance.kill == null) instance.kill = new KillProfile();
		if (instance.groundItems == null) instance.groundItems = new HashMap<>();
		if (instance.invSnaps == null) instance.invSnaps = new ArrayList<>();
		if (instance.sumItems == null) instance.sumItems = new ArrayList<>();
		instance.invSnaps.removeIf(sn -> sn == null || sn.ids == null || sn.counts == null || sn.ids.length != sn.counts.length);
		if (instance.invShown >= instance.invSnaps.size()) instance.invShown = -1;
		if (instance.profilesVersion < 1) {
			Config d = new Config();
			HitProfile h = instance.hits;
			h.effect = Math.max(0, Math.min(2, instance.style));
			h.color = instance.shockColor; h.rainbow = instance.rainbow; h.range = instance.range;
			h.thickness = instance.size; h.duration = instance.duration; h.sparks = instance.sparks;
			h.filter = instance.target <= 2 ? instance.target : 0;
			h.enabled = (instance.shockwave || instance.sparks) && instance.target <= 2;
			instance.mace.enabled = instance.target == 3;
			instance.mace.effect = 4; instance.mace.color = 0xFB923C; instance.mace.range = 4f;
			instance.pop.enabled = instance.target == 4;
			instance.pop.effect = 2; instance.pop.color = 0xFACC15;
			instance.profilesVersion = 1;
			if (d.profilesVersion == 0) save();
		}
		// alte Einzel-Schalter uebernehmen
		if (instance.cosHat) instance.cosEnabled.add("hat");
		if (instance.cosTop) instance.cosEnabled.add("top");
		if (instance.cosCrown) instance.cosEnabled.add("crown");
		if (instance.cosHalo) instance.cosEnabled.add("halo");
		if (instance.cosHorns) instance.cosEnabled.add("horns");
		instance.cosHat = instance.cosTop = instance.cosCrown = instance.cosHalo = instance.cosHorns = false;
	}

	public static void save() {
		try {
			Files.writeString(file(), GSON.toJson(get()));
		} catch (IOException e) {
			System.err.println("[Paras Zockhilfe] Config konnte nicht gespeichert werden: " + e);
		}
	}

	/** Groesse eines gedroppten Items (1.0 = normal). */
	public float groundScaleFor(String itemId) {
		if (!groundEnabled) return 1f;
		Float f = groundItems.get(itemId);
		return f != null ? f : groundScale;
	}

	public void resetHitTweaks() {
		hits = new HitProfile();
		mace = new HitProfile();
		mace.enabled = false; mace.effect = 4; mace.color = 0xFB923C; mace.range = 4f;
		pop = new HitProfile();
		pop.enabled = false; pop.effect = 2; pop.color = 0xFACC15;
		kill = new KillProfile();
	}
}
