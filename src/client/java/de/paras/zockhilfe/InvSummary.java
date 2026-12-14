package de.paras.zockhilfe;

import de.paras.zockhilfe.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.ShulkerBoxScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * InvSee Summary: zählt ausgewählte Items im offenen Inventar (eigenes Inventar, Kisten,
 * Enderkiste oder fremde Inventare wie bei /invsee) und zeigt sie rechts daneben an,
 * dazu die Rüstung mit Rest-Haltbarkeit. Eigener Code, läuft über die Fabric-Screen-Events.
 */
public final class InvSummary {
	private InvSummary() {}

	public static final int MAX_ITEMS = 12;
	public static final int OWN = 0, CHEST = 1, ENDER = 2, OTHER = 3;

	private static final String[] CHEST_KEYS = {"container.chest", "container.chestDouble", "container.barrel",
			"container.shulkerBox", "container.dispenser", "container.dropper", "container.hopper"};
	private static final String[] ARMOR_SUFFIX = {"_helmet", "_chestplate", "_leggings", "_boots"};

	private static Map<String, Item> byId;
	private static boolean dragging;
	private static double grabX, grabY;

	public static Item item(String id) {
		if (byId == null) {
			byId = new HashMap<>();
			for (Item it : BuiltInRegistries.ITEM) byId.put(DropGuard.id(it), it);
		}
		return byId.get(id);
	}

	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(s, g, mx, my));
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !click(s, e));
			ScreenMouseEvents.allowMouseDrag(screen).register((s, e, h1, v1) -> !drag(s, e));
			ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !release());
		});
	}

	// ------------------------------------------------------------ Welche Art von Inventar?

	/** -1 = nicht anzeigen (z. B. Ofen, Werkbank). */
	public static int kind(Screen s) {
		if (s instanceof InventoryScreen || s instanceof CreativeModeInventoryScreen) return OWN;
		String t = s.getTitle().getString();
		if (t.equals(Component.translatable("container.enderchest").getString())) return ENDER;
		for (String k : CHEST_KEYS) if (t.equals(Component.translatable(k).getString())) return CHEST;
		// Kiste mit eigenem Namen (Amboss) gilt auch als Kiste, wenn es eine Shulker ist
		if (s instanceof ShulkerBoxScreen) return CHEST;
		// alles andere mit Kisten-Layout: /invsee, Server-Menüs, umbenannte Kisten
		if (s instanceof ContainerScreen) return OTHER;
		return -1;
	}

	private static boolean wanted(Screen s) {
		Config c = Config.get();
		if (!c.sumEnabled || c.sumItems.isEmpty()) return false;
		return switch (kind(s)) {
			case OWN -> c.sumOwn;
			case CHEST -> c.sumChests;
			case ENDER -> c.sumEnder;
			case OTHER -> c.sumOthers;
			default -> false;
		};
	}

	/** Die Slots, die gezählt werden: im eigenen Inventar nur deine, sonst nur die der Kiste. */
	private static boolean counts(Screen s, Slot slot) {
		boolean mine = slot.container instanceof Inventory;
		return kind(s) == OWN ? mine : !mine;
	}

	// ------------------------------------------------------------ Größe und Position

	private static final int HEAD = 17, ROW = 18, PAD = 6;

	private static int width(Font f) {
		Config c = Config.get();
		if (c.sumLayout == 1) return PAD * 2 + 4 * 26;
		return c.sumNames ? 150 : 70;
	}

	private static int height() {
		Config c = Config.get();
		int n = Math.min(MAX_ITEMS, c.sumItems.size());
		int body = c.sumLayout == 1 ? ((n + 3) / 4) * 26 : n * ROW;
		int armor = c.sumArmor ? 30 : 0;
		return HEAD + 4 + body + armor + 4;
	}

	private static int[] pos(Screen s, Font f) {
		int w = width(f), h = height();
		Config c = Config.get();
		if (c.sumX < 0 || c.sumY < 0) {
			// Standard: rechts neben dem Inventar-Fenster (Kisten sind 176 breit)
			int x = Math.min(s.width - w - 2, s.width / 2 + 92);
			int y = Math.max(2, s.height / 2 - 83);
			return new int[]{Math.max(2, x), Math.min(y, Math.max(2, s.height - h - 2))};
		}
		int freeW = Math.max(0, s.width - w), freeH = Math.max(0, s.height - h);
		return new int[]{Math.round(c.sumX * freeW), Math.round(c.sumY * freeH)};
	}

	// ------------------------------------------------------------ Zeichnen

	private static void draw(Screen s, GuiGraphics g, int mx, int my) {
		if (!wanted(s) || !(s instanceof AbstractContainerScreen<?> cs)) return;
		Minecraft mc = Minecraft.getInstance();
		Font f = mc.font;
		Config c = Config.get();
		int[] p = pos(s, f);
		int x = p[0], y = p[1], w = width(f), h = height();

		// zählen
		List<String> ids = c.sumItems;
		int n = Math.min(MAX_ITEMS, ids.size());
		int[] cnt = new int[n];
		ItemStack[] armor = new ItemStack[4];
		for (Slot slot : cs.getMenu().slots) {
			if (!counts(s, slot) || !slot.hasItem()) continue;
			ItemStack st = slot.getItem();
			String id = DropGuard.id(st.getItem());
			for (int i = 0; i < n; i++) if (ids.get(i).equals(id)) cnt[i] += st.getCount();
			if (kind(s) != OWN) {
				for (int a = 0; a < 4; a++) if (armor[a] == null && id.endsWith(ARMOR_SUFFIX[a])) armor[a] = st;
				if (armor[1] == null && id.equals("minecraft:elytra")) armor[1] = st;
			}
		}
		if (kind(s) == OWN && mc.player != null) {
			for (int a = 0; a < 4; a++) {
				ItemStack st = mc.player.getInventory().getItem(39 - a);
				if (!st.isEmpty()) armor[a] = st;
			}
		}

		// Kasten
		int bg = Math.max(0, Math.min(100, c.sumBg)) * 255 / 100;
		Ui.round(g, x - 1, y - 1, w + 2, h + 2, Ui.argb(0x3A4256, Math.max(60, bg)));
		Ui.round(g, x, y, w, h, Ui.argb(0x0E1220, bg));
		String title = kind(s) == OWN && mc.player != null ? mc.player.getName().getString() : s.getTitle().getString();
		while (f.width(title) > w - 2 * PAD && title.length() > 1) title = title.substring(0, title.length() - 1);
		Ui.text(g, f, title, x + PAD, y + 5, 0xFFFFFFFF);
		g.fill(x + 3, y + HEAD, x + w - 3, y + HEAD + 1, Theme.accent());

		int by = y + HEAD + 4;
		ItemStack hover = ItemStack.EMPTY;
		for (int i = 0; i < n; i++) {
			Item it = item(ids.get(i));
			if (it == null) continue;
			ItemStack icon = new ItemStack(it);
			String num = "x" + cnt[i];
			int col = cnt[i] == 0 ? 0xFF6B7280 : (i == 0 ? Theme.accent() : 0xFFFFFFFF);
			int ix, iy;
			if (c.sumLayout == 1) {
				ix = x + PAD + (i % 4) * 26 + 4;
				iy = by + (i / 4) * 26;
				g.renderItem(icon, ix, iy);
				g.pose().pushMatrix();
				g.pose().translate(ix + 8, iy + 17);
				g.pose().scale(0.75f);
				Ui.center(g, f, num, 0, 0, col);
				g.pose().popMatrix();
			} else {
				ix = x + PAD;
				iy = by + i * ROW;
				g.renderItem(icon, ix, iy);
				if (c.sumNames) {
					String name = icon.getHoverName().getString();
					int maxW = w - PAD * 2 - 20 - f.width(num) - 6;
					if (f.width(name) > maxW) {
						while (f.width(name + "...") > maxW && name.length() > 1) name = name.substring(0, name.length() - 1);
						name = name + "...";
					}
					Ui.text(g, f, name, ix + 20, iy + 4, cnt[i] == 0 ? 0xFF6B7280 : 0xFFE5E7EB);
				}
				Ui.right(g, f, num, x + w - PAD, iy + 4, col);
			}
			if (Ui.inside(mx, my, ix, iy, 16, 16)) hover = icon;
		}

		if (c.sumArmor) {
			int ay = y + h - 30;
			g.fill(x + 6, ay - 2, x + w - 6, ay - 1, 0x40FFFFFF);
			int slotW = (w - 2 * PAD) / 4;
			for (int a = 0; a < 4; a++) {
				int ax = x + PAD + a * slotW + (slotW - 16) / 2;
				ItemStack st = armor[a];
				if (st == null || st.isEmpty()) {
					Ui.center(g, f, "-", ax + 8, ay + 4, 0xFF6B7280);
					continue;
				}
				g.renderItem(st, ax, ay);
				if (st.isDamageableItem()) {
					int max = st.getMaxDamage(), left = max - st.getDamageValue();
					float frac = max > 0 ? left / (float) max : 1f;
					int dc = frac > 0.5f ? 0xFF4ADE80 : (frac > 0.2f ? 0xFFFACC15 : 0xFFF87171);
					g.pose().pushMatrix();
					g.pose().translate(ax + 8, ay + 18);
					g.pose().scale(0.75f);
					Ui.center(g, f, String.valueOf(left), 0, 0, dc);
					g.pose().popMatrix();
				}
				if (Ui.inside(mx, my, ax, ay, 16, 16)) hover = st;
			}
		}
		if (!hover.isEmpty()) g.setTooltipForNextFrame(f, hover.getHoverName(), mx, my);
	}

	// ------------------------------------------------------------ Verschieben

	private static boolean click(Screen s, MouseButtonEvent e) {
		if (!wanted(s)) return false;
		Font f = Minecraft.getInstance().font;
		int[] p = pos(s, f);
		if (!Ui.inside(e.x(), e.y(), p[0], p[1], width(f), height())) return false;
		dragging = true;
		grabX = e.x() - p[0];
		grabY = e.y() - p[1];
		return true;
	}

	private static boolean drag(Screen s, MouseButtonEvent e) {
		if (!dragging) return false;
		Font f = Minecraft.getInstance().font;
		int freeW = Math.max(1, s.width - width(f));
		int freeH = Math.max(1, s.height - height());
		Config c = Config.get();
		c.sumX = (float) Math.max(0, Math.min(1, (e.x() - grabX) / freeW));
		c.sumY = (float) Math.max(0, Math.min(1, (e.y() - grabY) / freeH));
		return true;
	}

	private static boolean release() {
		if (!dragging) return false;
		dragging = false;
		Config.save();
		return true;
	}
}
