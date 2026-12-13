package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Item-Schutz: Items waehlen, Inventar anklicken, Anzeige einstellen. */
public class DropGuardScreen extends BaseScreen {
	private static final String[] TABS = {"Alle Items", "Inventar", "Geschuetzt", "Einstellungen"};
	private static final int CELL = 20;

	private record Entry(Item item, ItemStack stack, String id, String name) {}
	private static List<Entry> ALL;

	private int tab;
	private EditBox search;
	private String query = "";
	private double scroll;
	private List<Entry> view = new ArrayList<>();
	private ControlList settings;
	private boolean confirmClear;

	public DropGuardScreen(Screen parent) {
		super("Drop Guard", parent);
		if (ALL == null) {
			ALL = new ArrayList<>();
			for (Item it : BuiltInRegistries.ITEM) {
				if (it == Items.AIR) continue;
				ItemStack st = new ItemStack(it);
				ALL.add(new Entry(it, st, DropGuard.id(it), st.getHoverName().getString()));
			}
		}
	}

	@Override protected int wantedWidth() { return 440; }
	@Override protected int wantedHeight() { return 290; }
	@Override protected boolean menuKeyCloses() { return search == null || !search.isFocused(); }

	@Override
	protected void init() {
		layoutPanel();
		search = new EditBox(this.font, px + 14, py + 70, pw - 28, 16, Component.literal("Suche"));
		search.setHint(Component.literal("Suchen ..."));
		search.setValue(query);
		search.setResponder(s -> { query = s; scroll = 0; refresh(); });
		this.addRenderableWidget(search);

		Config c = Config.get();
		settings = new ControlList(this.font);
		settings.add(ControlList.header("Schutz"))
			.add(ControlList.toggle("Drop Guard aktiv", () -> c.dropGuard, v -> c.dropGuard = v))
			.add(ControlList.toggle("ALT halten = bewusst droppen", () -> c.altBypass, v -> c.altBypass = v))
			.add(ControlList.toggle("Meldung beim Blockieren", () -> c.showBlockMessage, v -> c.showBlockMessage = v))
			.add(ControlList.header("Anzeige"))
			.add(ControlList.cycle("Markierung", new String[]{"Farbe", "Schloss", "Keine"}, () -> c.indicatorMode, v -> c.indicatorMode = v))
			.add(ControlList.swatches("Farbe", new int[]{0xFF3B30, 0xFB923C, 0xFACC15, 0x4ADE80, 0x38BDF8, 0xA78BFA, 0xF472B6, 0xFFFFFF},
					() -> c.indicatorColor, v -> c.indicatorColor = v, false))
			.add(ControlList.slider("Deckkraft", 10, 90, 5, () -> c.indicatorOpacity, v -> c.indicatorOpacity = (int) v, v -> (int) v + "%"))
			.add(ControlList.header("Daten"))
			.add(ControlList.info("Geschuetzt: " + c.protectedItems.size() + " Item-Typen"))
			.add(ControlList.button("", () -> confirmClear ? "Wirklich alle entfernen? Nochmal klicken" : "Alle Items entfernen",
					() -> {
						if (!confirmClear) { confirmClear = true; return; }
						c.protectedItems.clear(); Config.save(); confirmClear = false; refresh();
					}, true));
		refresh();
	}

	private void refresh() {
		view = new ArrayList<>();
		String q = query.toLowerCase(Locale.ROOT).trim();
		Config c = Config.get();
		for (Entry e : ALL) {
			if (tab == 2 && !c.protectedItems.contains(e.id)) continue;
			if (!q.isEmpty() && !e.name.toLowerCase(Locale.ROOT).contains(q) && !e.id.contains(q)) continue;
			view.add(e);
		}
	}

	private int gridX() { return px + 14; }
	private int gridY() { return py + 92; }
	private int gridW() { return pw - 28; }
	private int gridH() { return ph - 92 - 12; }
	private int cols() { return Math.max(1, gridW() / CELL); }

	private void toggle(String id) {
		Config c = Config.get();
		if (!c.protectedItems.remove(id)) c.protectedItems.add(id);
		Config.save();
		if (tab == 2) refresh();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Drop Guard", "Geschuetzte Items: " + Config.get().protectedItems.size());
		drawBack(g, mx, my);

		// Tabs
		int tx = px + 14;
		for (int i = 0; i < TABS.length; i++) {
			int w = font.width(TABS[i]) + 16;
			boolean sel = i == tab, hov = Ui.inside(mx, my, tx, py + 44, w, 18);
			Ui.framed(g, tx, py + 44, w, 18, sel ? Theme.accentA(120) : (hov ? Theme.accentA(50) : 0xFF0B0F1A), Theme.accentA(sel ? 230 : 90));
			Ui.center(g, font, TABS[i], tx + w / 2, py + 49, Theme.TEXT);
			tx += w + 4;
		}
		search.visible = tab != 1 && tab != 3;
		search.active = search.visible;

		if (tab == 3) {
			settings.bounds(px + 14, py + 70, pw - 28, ph - 82);
			settings.render(g, mx, my);
		} else if (tab == 1) {
			renderInventory(g, mx, my);
		} else {
			renderGrid(g, mx, my);
		}
		super.extractRenderState(g, mx, my, delta);
	}

	private void renderGrid(GuiGraphicsExtractor g, int mx, int my) {
		int cols = cols(), rows = (view.size() + cols - 1) / cols;
		int gx = gridX(), gy = gridY(), gh = gridH();
		double max = Math.max(0, rows * CELL - gh);
		scroll = Math.max(0, Math.min(max, scroll));
		g.fill(gx, gy, gx + gridW(), gy + gh, 0x55000000);
		g.enableScissor(gx, gy, gx + gridW(), gy + gh);
		Config c = Config.get();
		Entry hover = null;
		int first = (int) (scroll / CELL);
		for (int r = first; r <= first + gh / CELL + 1; r++) {
			for (int col = 0; col < cols; col++) {
				int i = r * cols + col;
				if (i >= view.size()) break;
				Entry e = view.get(i);
				int x = gx + col * CELL, y = gy + r * CELL - (int) scroll;
				boolean prot = c.protectedItems.contains(e.id);
				boolean hov = Ui.inside(mx, my, x, y, CELL, CELL) && Ui.inside(mx, my, gx, gy, gridW(), gh);
				g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, prot ? 0x66F87171 : (hov ? 0x44FFFFFF : 0x22FFFFFF));
				g.item(e.stack, x + 2, y + 2);
				if (prot) Ui.lock(g, x + 2, y + 2);
				if (hov) hover = e;
			}
		}
		g.disableScissor();
		if (view.isEmpty()) Ui.center(g, font, tab == 2 ? "Noch nichts geschuetzt" : "Nichts gefunden", gx + gridW() / 2, gy + 20, Theme.MUTED);
		if (hover != null) {
			g.setTooltipForNextFrame(font, Component.literal(hover.name + (c.protectedItems.contains(hover.id) ? "  [geschuetzt]" : "")), mx, my);
		}
	}

	private int invX() { return px + (pw - 9 * CELL) / 2; }
	private int invY() { return py + 80; }

	private void renderInventory(GuiGraphicsExtractor g, int mx, int my) {
		Minecraft mc = Minecraft.getInstance();
		Ui.center(g, font, "Klicke Items aus deinem Inventar an, um den Typ zu (ent)sperren", this.width / 2, py + 68, Theme.MUTED);
		if (mc.player == null) return;
		Config c = Config.get();
		ItemStack hoverStack = null;
		for (int i = 0; i < 36; i++) {
			int[] p = invPos(i);
			ItemStack s = mc.player.getInventory().getItem(i);
			boolean prot = !s.isEmpty() && c.protectedItems.contains(DropGuard.id(s.getItem()));
			boolean hov = Ui.inside(mx, my, p[0], p[1], CELL, CELL);
			g.fill(p[0] + 1, p[1] + 1, p[0] + CELL - 1, p[1] + CELL - 1, prot ? 0x66F87171 : (hov ? 0x44FFFFFF : 0x22FFFFFF));
			if (!s.isEmpty()) {
				g.item(s, p[0] + 2, p[1] + 2);
				if (prot) Ui.lock(g, p[0] + 2, p[1] + 2);
				if (hov) hoverStack = s;
			}
		}
		if (hoverStack != null) g.setTooltipForNextFrame(font, hoverStack.getHoverName(), mx, my);
	}

	/** Slot i: 0-8 Hotbar (unten), 9-35 Hauptinventar. */
	private int[] invPos(int i) {
		if (i < 9) return new int[]{invX() + i * CELL, invY() + 3 * CELL + 10};
		int k = i - 9;
		return new int[]{invX() + (k % 9) * CELL, invY() + (k / 9) * CELL};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (backHit(mx, my)) { onClose(); return true; }
		int tx = px + 14;
		for (int i = 0; i < TABS.length; i++) {
			int w = font.width(TABS[i]) + 16;
			if (Ui.inside(mx, my, tx, py + 44, w, 18)) {
				tab = i; scroll = 0; confirmClear = false;
				refresh();
				return true;
			}
			tx += w + 4;
		}
		if (super.mouseClicked(e, dbl)) return true;
		if (tab == 3) return settings.click(mx, my);
		if (tab == 1) {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null) return false;
			for (int i = 0; i < 36; i++) {
				int[] p = invPos(i);
				if (Ui.inside(mx, my, p[0], p[1], CELL, CELL)) {
					ItemStack s = mc.player.getInventory().getItem(i);
					if (!s.isEmpty()) toggle(DropGuard.id(s.getItem()));
					return true;
				}
			}
			return false;
		}
		if (Ui.inside(mx, my, gridX(), gridY(), gridW(), gridH())) {
			int col = (int) ((mx - gridX()) / CELL);
			int row = (int) ((my - gridY() + scroll) / CELL);
			int i = row * cols() + col;
			if (col < cols() && i >= 0 && i < view.size()) toggle(view.get(i).id);
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		return (tab == 3 && settings.drag(e.x())) || super.mouseDragged(e, dx, dy);
	}
	@Override public boolean mouseReleased(MouseButtonEvent e) { if (tab == 3) settings.release(); return super.mouseReleased(e); }

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (tab == 3) settings.scroll(sy); else scroll -= sy * CELL * 2;
		return true;
	}
}
