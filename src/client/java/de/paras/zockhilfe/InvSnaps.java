package de.paras.zockhilfe;

import de.paras.zockhilfe.ui.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/**
 * Inventar-Screenshots: aktuelles Inventar unter einem Namen speichern und als
 * kleine Vorschau neben dem Inventar anzeigen. Gespeichert wird nur Item + Anzahl.
 */
public final class InvSnaps {
	private InvSnaps() {}

	public static final int SLOTS = 41;
	public static final int MAX_NAME = 24;
	/** Reihenfolge der oberen Zeile: Helm, Brust, Hose, Schuhe, (Lücke), Offhand. */
	private static final int[] TOP_ROW = {39, 38, 37, 36};

	private static Map<String, Item> byId;

	private static Item item(String id) {
		if (byId == null) {
			byId = new HashMap<>();
			for (Item it : BuiltInRegistries.ITEM) byId.put(DropGuard.id(it), it);
		}
		return byId.get(id);
	}

	/** Item-Stapel für Slot i eines Screenshots (EMPTY, wenn leer oder unbekannt). */
	public static ItemStack stack(Config.InvSnapshot sn, int i) {
		if (i < 0 || i >= sn.ids.length) return ItemStack.EMPTY;
		String id = sn.ids[i];
		if (id == null || id.isEmpty()) return ItemStack.EMPTY;
		Item it = item(id);
		if (it == null || it == Items.AIR) return ItemStack.EMPTY;
		return new ItemStack(it, Math.max(1, sn.counts[i]));
	}

	/** Speichert das aktuelle Inventar. Gleicher Name = überschreiben. Gibt true zurück, wenn überschrieben. */
	public static boolean save(String rawName) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) return false;
		String name = rawName == null ? "" : rawName.trim();
		if (name.isEmpty()) name = "Inventar " + (Config.get().invSnaps.size() + 1);
		if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME);

		Config.InvSnapshot sn = new Config.InvSnapshot();
		sn.name = name;
		sn.time = System.currentTimeMillis();
		sn.ids = new String[SLOTS];
		sn.counts = new int[SLOTS];
		int size = Math.min(SLOTS, mc.player.getInventory().getContainerSize());
		for (int i = 0; i < SLOTS; i++) {
			ItemStack s = i < size ? mc.player.getInventory().getItem(i) : ItemStack.EMPTY;
			sn.ids[i] = s.isEmpty() ? "" : DropGuard.id(s.getItem());
			sn.counts[i] = s.isEmpty() ? 0 : s.getCount();
		}

		Config c = Config.get();
		for (int i = 0; i < c.invSnaps.size(); i++) {
			if (c.invSnaps.get(i).name.equalsIgnoreCase(name)) {
				c.invSnaps.set(i, sn);
				c.invShown = i;
				Config.save();
				return true;
			}
		}
		c.invSnaps.add(sn);
		c.invShown = c.invSnaps.size() - 1;
		Config.save();
		return false;
	}

	public static void delete(int index) {
		Config c = Config.get();
		if (index < 0 || index >= c.invSnaps.size()) return;
		c.invSnaps.remove(index);
		if (c.invShown == index) c.invShown = -1;
		else if (c.invShown > index) c.invShown--;
		Config.save();
	}

	public static int itemCount(Config.InvSnapshot sn) {
		int n = 0;
		for (String id : sn.ids) if (id != null && !id.isEmpty()) n++;
		return n;
	}

	// ------------------------------------------------------------ Zeichnen

	/** Größe der Vorschau-Box in Pixeln bei Zellgröße cell. */
	public static int width(int cell) { return 8 + 9 * cell; }
	public static int height(int cell) { return 15 + cell + 4 + 3 * cell + 3 + cell + 5; }

	/** Klickbereiche der Box (relativ zu x,y): X, Pfeil links, Pfeil rechts. */
	public static boolean hitClose(double mx, double my, int x, int y, int cell) {
		return Ui.inside(mx, my, x + width(cell) - 13, y + 2, 11, 11);
	}
	public static boolean hitPrev(double mx, double my, int x, int y, int cell) {
		return Ui.inside(mx, my, x + width(cell) - 37, y + 2, 11, 11);
	}
	public static boolean hitNext(double mx, double my, int x, int y, int cell) {
		return Ui.inside(mx, my, x + width(cell) - 25, y + 2, 11, 11);
	}

	/**
	 * Zeichnet einen Screenshot als kleine Inventar-Box.
	 * @param controls true = X und Pfeile oben rechts zeichnen
	 */
	public static void draw(GuiGraphics g, Font font, Config.InvSnapshot sn, int x, int y, int cell,
							boolean controls, int mx, int my) {
		int w = width(cell), h = height(cell);
		int accent = de.paras.zockhilfe.Theme.accent();
		Ui.round(g, x - 1, y - 1, w + 2, h + 2, de.paras.zockhilfe.Theme.accentA(150));
		Ui.round(g, x, y, w, h, 0xF0101522);

		String title = sn.name;
		int maxTitle = w - (controls ? 44 : 8);
		while (font.width(title) > maxTitle && title.length() > 1) title = title.substring(0, title.length() - 1);
		if (!title.equals(sn.name)) title = title.substring(0, Math.max(1, title.length() - 1)) + ".";
		Ui.text(g, font, title, x + 4, y + 4, accent);
		if (controls) g.fill(x + 2, y + 14, x + w - 2, y + 15, de.paras.zockhilfe.Theme.accentA(60));

		if (controls) {
			button(g, font, x + w - 37, y + 2, "<", hitPrev(mx, my, x, y, cell), false);
			button(g, font, x + w - 25, y + 2, ">", hitNext(mx, my, x, y, cell), false);
			button(g, font, x + w - 13, y + 2, "x", hitClose(mx, my, x, y, cell), true);
		}

		ItemStack hover = ItemStack.EMPTY;
		int gx = x + 4;
		int row0 = y + 15;
		// obere Zeile: Rüstung + Offhand rechts
		for (int k = 0; k < TOP_ROW.length; k++) hover = slot(g, font, sn, TOP_ROW[k], gx + k * cell, row0, cell, mx, my, hover);
		hover = slot(g, font, sn, 40, gx + 8 * cell, row0, cell, mx, my, hover);
		// Inventar 9-35
		int mainY = row0 + cell + 4;
		for (int r = 0; r < 3; r++)
			for (int col = 0; col < 9; col++)
				hover = slot(g, font, sn, 9 + r * 9 + col, gx + col * cell, mainY + r * cell, cell, mx, my, hover);
		// Hotbar 0-8
		int hotY = mainY + 3 * cell + 3;
		for (int col = 0; col < 9; col++) hover = slot(g, font, sn, col, gx + col * cell, hotY, cell, mx, my, hover);

		if (!hover.isEmpty()) {
			g.setTooltipForNextFrame(font, Component.literal(hover.getHoverName().getString() + "  x" + hover.getCount()), mx, my);
		}
	}

	private static void button(GuiGraphics g, Font font, int x, int y, String s, boolean hov, boolean danger) {
		int fill = hov ? (danger ? 0xFFB91C1C : de.paras.zockhilfe.Theme.accentA(140)) : 0xFF1E2433;
		Ui.round(g, x, y, 11, 11, fill);
		Ui.center(g, font, s, x + 6, y + 2, 0xFFFFFFFF);
	}

	private static ItemStack slot(GuiGraphics g, Font font, Config.InvSnapshot sn, int i, int x, int y, int cell,
								  int mx, int my, ItemStack hover) {
		g.fill(x, y, x + cell - 1, y + cell - 1, 0x40FFFFFF);
		ItemStack st = stack(sn, i);
		if (st.isEmpty()) return hover;
		float sc = (cell - 2) / 16f;
		g.pose().pushMatrix();
		g.pose().translate(x + 0.5f, y + 0.5f);
		g.pose().scale(sc);
		g.renderItem(st, 0, 0);
		g.pose().popMatrix();
		if (st.getCount() > 1) {
			String n = String.valueOf(st.getCount());
			g.pose().pushMatrix();
			g.pose().translate(x + cell - 1, y + cell - 5);
			g.pose().scale(0.5f);
			Ui.right(g, font, n, 0, 0, 0xFFFFFFFF);
			g.pose().popMatrix();
		}
		return Ui.inside(mx, my, x, y, cell - 1, cell - 1) ? st : hover;
	}
}
