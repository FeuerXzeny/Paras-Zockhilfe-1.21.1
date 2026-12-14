package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
import de.paras.zockhilfe.InvSummary;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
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

/** Einstellungen der InvSee Summary: wo anzeigen, wie aussehen, welche Items zählen. */
public class InvSummaryScreen extends BaseScreen {
	private static final int CELL = 20;
	private record Entry(ItemStack stack, String id, String name) {}
	private static List<Entry> ALL;

	private EditBox search;
	private String query = "";
	private double scroll;
	private List<Entry> view = new ArrayList<>();
	private ControlList list;
	private String message = "";
	private long messageUntil;

	public InvSummaryScreen(Screen parent) {
		super("InvSee Summary", parent);
		if (ALL == null) {
			ALL = new ArrayList<>();
			for (Item it : BuiltInRegistries.ITEM) {
				if (it == Items.AIR) continue;
				ItemStack st = new ItemStack(it);
				ALL.add(new Entry(st, DropGuard.id(it), st.getHoverName().getString()));
			}
		}
	}

	@Override protected int wantedWidth() { return 540; }
	@Override protected int wantedHeight() { return 320; }
	@Override protected boolean menuKeyCloses() { return search == null || !search.isFocused(); }

	private int lw() { return 200; }
	private int rx() { return px + 14 + lw() + 12; }
	private int rw() { return pw - 28 - lw() - 12; }
	private int chosenY() { return py + 58; }
	private int searchY() { return py + 92; }
	private int gx() { return rx(); }
	private int gy() { return py + 114; }
	private int gw() { return rw(); }
	private int gh() { return ph - (gy() - py) - 12; }
	private int cols() { return Math.max(1, gw() / CELL); }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		search = new EditBox(this.font, rx(), searchY(), rw(), 16, Component.literal("Suche"));
		search.setHint(Component.literal("Items suchen, z.B. perle oder apfel"));
		search.setValue(query);
		search.setResponder(s -> { query = s; scroll = 0; refresh(); });
		this.addRenderableWidget(search);

		list = new ControlList(this.font);
		list.add(ControlList.header("Anzeige"))
			.add(ControlList.toggle("Zusammenfassung an", () -> c.sumEnabled, v -> c.sumEnabled = v))
			.add(ControlList.toggle("Item-Namen", () -> c.sumNames, v -> c.sumNames = v))
			.add(ControlList.toggle("Rüstung", () -> c.sumArmor, v -> c.sumArmor = v))
			.add(ControlList.cycle("Darstellung", new String[]{"Liste", "Kompakt"}, () -> c.sumLayout, v -> c.sumLayout = v))
			.add(ControlList.slider("Hintergrund", 0, 100, 5, () -> c.sumBg, v -> c.sumBg = (int) v, v -> (int) v + "%"))
			.add(ControlList.header("Wo anzeigen"))
			.add(ControlList.toggle("Fremde Inventare (/invsee)", () -> c.sumOthers, v -> c.sumOthers = v))
			.add(ControlList.toggle("Kisten, Fässer, Shulker", () -> c.sumChests, v -> c.sumChests = v))
			.add(ControlList.toggle("Enderkiste", () -> c.sumEnder, v -> c.sumEnder = v))
			.add(ControlList.toggle("Mein Inventar (E)", () -> c.sumOwn, v -> c.sumOwn = v))
			.add(ControlList.button("Position zurücksetzen", null, () -> {
				c.sumX = -1f; c.sumY = -1f; Config.save(); flash("Sitzt wieder rechts neben dem Inventar");
			}, false))
			.add(ControlList.info("Box im Inventar anfassen = verschieben."));
		refresh();
	}

	private void refresh() {
		view = new ArrayList<>();
		String q = query.toLowerCase(Locale.ROOT).trim();
		for (Entry e : ALL) {
			if (!q.isEmpty() && !e.name.toLowerCase(Locale.ROOT).contains(q) && !e.id.contains(q)) continue;
			view.add(e);
		}
	}

	private void flash(String s) { message = s; messageUntil = System.currentTimeMillis() + 2500; }

	private void toggle(String id) {
		Config c = Config.get();
		if (c.sumItems.remove(id)) { Config.save(); return; }
		if (c.sumItems.size() >= InvSummary.MAX_ITEMS) { flash("Maximal " + InvSummary.MAX_ITEMS + " Items - erst eins entfernen"); return; }
		c.sumItems.add(id);
		Config.save();
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "InvSee Summary", "Was gezählt wird, wenn du in ein Inventar schaust");
		drawBack(g, mx, my);
		Config c = Config.get();

		list.bounds(px + 14, py + 46, lw(), ph - 58);
		list.render(g, mx, my);

		// gezählte Items
		Ui.text(g, font, "GEZÄHLTE ITEMS  " + c.sumItems.size() + "/" + InvSummary.MAX_ITEMS, rx(), py + 46, Theme.accent());
		String hoverText = null;
		for (int i = 0; i < InvSummary.MAX_ITEMS; i++) {
			int x = rx() + i * CELL, y = chosenY();
			boolean hov = Ui.inside(mx, my, x, y, CELL, CELL);
			g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, i < c.sumItems.size() ? (hov ? 0x66F87171 : Theme.accentA(70)) : 0x18FFFFFF);
			if (i < c.sumItems.size()) {
				Item it = InvSummary.item(c.sumItems.get(i));
				if (it != null) {
					ItemStack st = new ItemStack(it);
					g.renderItem(st, x + 2, y + 2);
					if (hov) hoverText = st.getHoverName().getString() + "  (Klick = entfernen)";
				}
			}
		}
		Ui.text(g, font, "ITEMS HINZUFÜGEN", rx(), py + 82, Theme.accent());
		Ui.right(g, font, view.size() + " Items", rx() + rw(), py + 82, Theme.MUTED);
		search.setX(rx()); search.setY(searchY()); search.setWidth(rw());

		// Raster
		int cols = cols(), rows = (view.size() + cols - 1) / cols;
		double max = Math.max(0, rows * CELL - gh());
		scroll = Math.max(0, Math.min(max, scroll));
		g.fill(gx(), gy(), gx() + gw(), gy() + gh(), 0x55000000);
		g.enableScissor(gx(), gy(), gx() + gw(), gy() + gh());
		int first = (int) (scroll / CELL);
		for (int r = first; r <= first + gh() / CELL + 1; r++) {
			for (int col = 0; col < cols; col++) {
				int i = r * cols + col;
				if (i >= view.size()) break;
				Entry e = view.get(i);
				int x = gx() + col * CELL, y = gy() + r * CELL - (int) scroll;
				boolean sel = c.sumItems.contains(e.id);
				boolean hov = Ui.inside(mx, my, x, y, CELL, CELL) && Ui.inside(mx, my, gx(), gy(), gw(), gh());
				g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, sel ? Theme.accentA(110) : (hov ? 0x44FFFFFF : 0x22FFFFFF));
				g.renderItem(e.stack, x + 2, y + 2);
				if (hov) hoverText = e.name + (sel ? "  (gezählt)" : "");
			}
		}
		g.disableScissor();
		if (view.isEmpty()) Ui.center(g, font, "Nichts gefunden", gx() + gw() / 2, gy() + 20, Theme.MUTED);
		if (hoverText != null) g.setTooltipForNextFrame(font, Component.literal(hoverText), mx, my);
		if (System.currentTimeMillis() < messageUntil) Ui.right(g, font, message, px + pw - 14, py + ph - 10, Theme.RED);
		super.render(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (backHit(mx, my)) { onClose(); return true; }
		if (super.mouseClicked(e, dbl)) return true;
		if (list.click(mx, my)) return true;
		Config c = Config.get();
		for (int i = 0; i < c.sumItems.size() && i < InvSummary.MAX_ITEMS; i++) {
			if (Ui.inside(mx, my, rx() + i * CELL, chosenY(), CELL, CELL)) {
				c.sumItems.remove(i);
				Config.save();
				return true;
			}
		}
		if (Ui.inside(mx, my, gx(), gy(), gw(), gh())) {
			int col = (int) ((mx - gx()) / CELL), row = (int) ((my - gy() + scroll) / CELL);
			int i = row * cols() + col;
			if (col < cols() && i >= 0 && i < view.size()) toggle(view.get(i).id);
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return list.drag(e.x()) || super.mouseDragged(e, dx, dy); }
	@Override public boolean mouseReleased(MouseButtonEvent e) { list.release(); return super.mouseReleased(e); }

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (x < rx() - 6) list.scroll(sy); else scroll -= sy * CELL * 2;
		return true;
	}
}
