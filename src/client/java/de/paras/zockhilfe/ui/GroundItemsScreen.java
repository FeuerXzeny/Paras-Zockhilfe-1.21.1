package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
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

/** Größe von Items, die auf dem Boden liegen: für alle oder pro Item, mit Vorschau. */
public class GroundItemsScreen extends BaseScreen {
	private static final int CELL = 20;
	private record Entry(ItemStack stack, String id, String name) {}
	private static List<Entry> ALL;

	private EditBox search;
	private String query = "";
	private double scroll;
	private List<Entry> view = new ArrayList<>();
	private ControlList list;
	private String selected = "minecraft:diamond_sword";

	public GroundItemsScreen(Screen parent) {
		super("Items am Boden", parent);
		if (ALL == null) {
			ALL = new ArrayList<>();
			for (Item it : BuiltInRegistries.ITEM) {
				if (it == Items.AIR) continue;
				ItemStack st = new ItemStack(it);
				ALL.add(new Entry(st, DropGuard.id(it), st.getHoverName().getString()));
			}
		}
	}

	@Override protected int wantedWidth() { return 490; }
	@Override protected int wantedHeight() { return 330; }
	@Override protected boolean menuKeyCloses() { return search == null || !search.isFocused(); }

	private int lw() { return 250; }

	@Override
	protected void init() {
		layoutPanel();
		search = new EditBox(this.font, px + 14, py + 46, lw(), 16, Component.literal("Suche"));
		search.setHint(Component.literal("Item suchen ..."));
		search.setValue(query);
		search.setResponder(s -> { query = s; scroll = 0; refresh(); });
		this.addRenderableWidget(search);

		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Größe am Boden"))
			.add(ControlList.toggle("Boden-Anpassung aktiv", () -> c.groundEnabled, v -> c.groundEnabled = v))
			.add(ControlList.cycle("Darstellung", new String[]{"3D drehend (normal)", "3D zur Kamera", "3D stehend", "2D papierdünn drehend", "2D papierdünn zur Kamera", "2D papierdünn stehend"}, () -> c.groundMode, v -> c.groundMode = v))
			.add(ControlList.toggle("Auf und ab schweben", () -> c.groundBob, v -> c.groundBob = v))
			.add(ControlList.slider("Drehtempo", 0.2, 3.0, 0.1, () -> c.groundSpin, v -> c.groundSpin = (float) v, v -> String.format("%.1fx", v)))
			.add(ControlList.slider("Alle Items", 0.3, 3.0, 0.05, () -> c.groundScale, v -> c.groundScale = (float) v, v -> String.format("%.2fx", v)))
			.add(ControlList.slider("Nur das gewählte Item", 0.3, 3.0, 0.05,
					() -> c.groundItems.getOrDefault(selected, c.groundScale),
					v -> c.groundItems.put(selected, (float) v), v -> String.format("%.2fx", v)))
			.add(ControlList.button("Gewähltes Item zurücksetzen", null, () -> { c.groundItems.remove(selected); Config.save(); }, true));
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

	private int gx() { return px + 14; }
	private int gy() { return py + 68; }
	private int gh() { return ph - 68 - 12; }
	private int cols() { return Math.max(1, lw() / CELL); }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Items am Boden", "Größe gedroppter Items einstellen");
		drawBack(g, mx, my);
		search.setX(px + 14); search.setY(py + 46);

		// Raster
		int cols = cols(), rows = (view.size() + cols - 1) / cols;
		double max = Math.max(0, rows * CELL - gh());
		scroll = Math.max(0, Math.min(max, scroll));
		g.fill(gx(), gy(), gx() + lw(), gy() + gh(), 0x55000000);
		g.enableScissor(gx(), gy(), gx() + lw(), gy() + gh());
		Config c = Config.get();
		Entry hover = null;
		int first = (int) (scroll / CELL);
		for (int r = first; r <= first + gh() / CELL + 1; r++) {
			for (int col = 0; col < cols; col++) {
				int i = r * cols + col;
				if (i >= view.size()) break;
				Entry e = view.get(i);
				int x = gx() + col * CELL, y = gy() + r * CELL - (int) scroll;
				boolean sel = e.id.equals(selected);
				boolean hov = Ui.inside(mx, my, x, y, CELL, CELL) && Ui.inside(mx, my, gx(), gy(), lw(), gh());
				g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, sel ? Theme.accentA(150) : (hov ? 0x44FFFFFF : 0x22FFFFFF));
				g.renderItem(e.stack, x + 2, y + 2);
				if (c.groundItems.containsKey(e.id)) g.fill(x + 14, y + 2, x + 18, y + 6, Theme.accent());
				if (hov) hover = e;
			}
		}
		g.disableScissor();
		if (hover != null) g.setTooltipForNextFrame(font, Component.literal(hover.name), mx, my);

		// rechts: Einstellungen + Vorschau
		int rx = px + 14 + lw() + 12, rw = pw - 28 - lw() - 12;
		int listH = Math.max(90, Math.min(176, ph - 120));
		list.bounds(rx, py + 46, rw, listH);
		list.render(g, mx, my);

		int top = py + 46 + listH + 8;
		Ui.text(g, font, "VORSCHAU", rx, top, Theme.accent());
		if (!c.groundEnabled) Ui.text(g, font, "AUS - oben einschalten!", rx + 70, top, Theme.RED);
		int bh = Math.max(40, ph - (top - py) - 36);
		int by = top + 12;
		Ui.framed(g, rx, by, rw, bh, 0xFF0C1018, Theme.accentA(120));
		g.fill(rx + 1, by + bh * 2 / 3, rx + rw - 1, by + bh - 1, 0xFF3F6B2E);
		float s = c.groundEnabled ? c.groundItems.getOrDefault(selected, c.groundScale) : 1f;
		ItemStack st = ItemStack.EMPTY;
		for (Entry e : ALL) if (e.id.equals(selected)) { st = e.stack; break; }
		if (!st.isEmpty()) {
			g.enableScissor(rx + 1, by + 1, rx + rw - 1, by + bh - 1);
			g.pose().pushMatrix();
			// Animierte Vorschau: Drehung (als Breite), Schweben (auf/ab), 2D = hauchdünn von der Seite
			float ticks = (System.currentTimeMillis() % 600000L) / 50f;
			int mode = c.groundEnabled ? c.groundMode : 0;
			boolean bob = !c.groundEnabled || c.groundBob;
			double ang;
			if (mode == 1 || mode == 4) ang = 0;
			else if (mode == 2 || mode == 5) ang = 0.5;
			else ang = ticks / 20.0 * (c.groundEnabled ? c.groundSpin : 1f);
			float w = (float) Math.cos(ang);
			float minW = mode >= 3 ? 0.03f : 0.35f;
			if (Math.abs(w) < minW) w = w < 0 ? -minW : minW;
			float bobY = bob ? (float) Math.sin(ticks / 10.0) * 5f : 0f;
			g.pose().translate(rx + rw / 2f, by + bh * 0.62f - bobY);
			g.pose().scale(2.0f * s * w, 2.0f * s);
			g.renderItem(st, -8, -14);
			g.pose().popMatrix();
			g.disableScissor();
			Ui.text(g, font, st.getHoverName().getString() + "  " + String.format("%.2fx", s), rx, by + bh + 4, Theme.MUTED);
		}
		super.render(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (backHit(mx, my)) { onClose(); return true; }
		if (super.mouseClicked(e, dbl)) return true;
		if (list.click(mx, my)) return true;
		if (Ui.inside(mx, my, gx(), gy(), lw(), gh())) {
			int col = (int) ((mx - gx()) / CELL), row = (int) ((my - gy() + scroll) / CELL);
			int i = row * cols() + col;
			if (col < cols() && i >= 0 && i < view.size()) selected = view.get(i).id;
			return true;
		}
		return false;
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return list.drag(e.x()) || super.mouseDragged(e, dx, dy); }
	@Override public boolean mouseReleased(MouseButtonEvent e) { list.release(); return super.mouseReleased(e); }

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		if (x < px + 14 + lw() + 6) scroll -= sy * CELL * 2; else list.scroll(sy);
		return true;
	}
}
