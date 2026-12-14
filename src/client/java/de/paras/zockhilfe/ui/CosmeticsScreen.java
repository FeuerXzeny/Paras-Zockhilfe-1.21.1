package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Cosmetics;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Cosmetics-Reiter: 14 Kopfteile aus einfarbigen Kästen - mit Vorschau. */
public class CosmeticsScreen extends BaseScreen {
	private ControlList list;
	private boolean showHelmet = true;

	public CosmeticsScreen(Screen parent) { super("Cosmetics", parent); }

	@Override protected int wantedWidth() { return 470; }
	@Override protected int wantedHeight() { return 290; }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Cosmetics"));
		for (int i = 0; i < Cosmetics.NAMES.length; i++) {
			final int idx = i;
			list.add(ControlList.toggle(Cosmetics.NAMES[i], () -> Cosmetics.get(c, idx), v -> Cosmetics.set(c, idx, v)));
		}
		list.add(ControlList.header("Einstellungen"))
			.add(ControlList.slider("Größe", 0.5, 1.8, 0.05, () -> c.cosScale, v -> c.cosScale = (float) v, v -> String.format("%.2fx", v)))
			.add(ControlList.slider("Höhe über dem Helm", -0.15, 0.6, 0.01, () -> c.cosLift, v -> c.cosLift = (float) v, v -> String.format("%+.2f", v)))
			.add(ControlList.cycle("Mützenfarbe", Cosmetics.COLOR_NAMES, () -> c.cosColor, v -> c.cosColor = v))
			.add(ControlList.toggle("Helm in der Vorschau", () -> showHelmet, v -> showHelmet = v))
			.add(ControlList.header("Begleiter-Pet"))
			.add(ControlList.toggle("Pet anzeigen", () -> c.petEnabled, v -> c.petEnabled = v))
			.add(ControlList.cycle("Pet", de.paras.zockhilfe.Pets.NAMES, () -> c.petType, v -> c.petType = v))
			.add(ControlList.cycle("Position", de.paras.zockhilfe.Pets.MODES, () -> c.petMode, v -> c.petMode = v))
			.add(ControlList.cycle("Seite", de.paras.zockhilfe.Pets.SIDES, () -> c.petSide, v -> c.petSide = v))
			.add(ControlList.cycle("Papagei-Farbe", de.paras.zockhilfe.Pets.PARROT_COLORS, () -> c.petColor, v -> c.petColor = v))
			.add(ControlList.slider("Pet-Größe", 0.5, 1.6, 0.05, () -> c.petScale, v -> c.petScale = (float) v, v -> String.format("%.2fx", v)))
			.add(ControlList.info("Die Katze sitzt immer auf der Schulter."))
			.add(ControlList.info("Sichtbar in der 3. Person (F5). Nur für dich."));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 190;
		list.bounds(px + 14, py + 46, lw, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Cosmetics", "Hüte über dem Helm und Begleiter-Pets");
		drawBack(g, mx, my);
		list.render(g, mx, my);

		int bx = px + 14 + lw + 10, by = py + 58, bw = 170, bh = Math.min(ph - 80, 190);
		Ui.text(g, font, "VORSCHAU", bx, py + 46, Theme.accent());
		Ui.framed(g, bx, by, bw, bh, 0xFF0C1018, Theme.accentA(120));

		Config c = Config.get();
		float S = 110f;
		int cx = bx + bw / 2;
		int headTop = by + bh - 62 - 32;
		int neckY = headTop + (int) (0.5f * S);
		boolean petBehind = c.petEnabled && !de.paras.zockhilfe.Pets.onShoulder(c);
		g.enableScissor(bx + 1, by + 1, bx + bw - 1, by + bh - 1);
		if (petBehind) drawBoxes(g, de.paras.zockhilfe.Pets.shapes(c), cx, neckY + de.paras.zockhilfe.Pets.anchorY(c) * S, S);
		g.disableScissor();
		// Hals/Koerper + Arme
		g.fill(cx - 28, headTop + 55, cx + 28, by + bh - 1, 0xFF3C7A8C);
		g.fill(cx - 55, neckY, cx - 28, by + bh - 1, 0xFF34707F);
		g.fill(cx + 28, neckY, cx + 55, by + bh - 1, 0xFF34707F);
		// Kopf (0.5 Bloecke breit)
		int hw = (int) (0.5f * S / 2f);
		g.fill(cx - hw, headTop, cx + hw, headTop + 2 * hw, 0xFFC69C6D);
		g.fill(cx - hw + 8, headTop + 20, cx - hw + 16, headTop + 26, 0xFF3A2A1A);
		g.fill(cx + hw - 16, headTop + 20, cx + hw - 8, headTop + 26, 0xFF3A2A1A);
		g.fill(cx - 8, headTop + 38, cx + 8, headTop + 41, 0xFF7A4A2A);
		if (showHelmet) {
			int t = (int) (0.0625f * S);
			g.fill(cx - hw - t, headTop - t, cx + hw + t, headTop, 0xFF9AA3AD);
			g.fill(cx - hw - t, headTop, cx - hw, headTop + 2 * hw, 0xFF9AA3AD);
			g.fill(cx + hw, headTop, cx + hw + t, headTop + 2 * hw, 0xFF9AA3AD);
		}
		float baseY = headTop - Cosmetics.baseUp(c) * S + (showHelmet ? 0 : 0.0625f * S);
		g.enableScissor(bx + 1, by + 1, bx + bw - 1, by + bh - 1);
		drawBoxes(g, Cosmetics.shapes(c), cx, baseY, S);
		if (c.petEnabled && !petBehind) drawBoxes(g, de.paras.zockhilfe.Pets.shapes(c), cx, neckY + de.paras.zockhilfe.Pets.anchorY(c) * S, S);
		g.disableScissor();
		Ui.text(g, font, "Frontansicht", bx, by + bh + 4, Theme.MUTED);
		super.render(g, mx, my, delta);
	}


	/** Frontansicht: Kästen von hinten nach vorne, Vorderseite + helle Oberkante + dunkle Unterkante. */
	private void drawBoxes(GuiGraphics g, java.util.List<Cosmetics.Shape> shapes, int cx, float baseY, float S) {
		java.util.List<Cosmetics.Shape> list = new java.util.ArrayList<>(shapes);
		list.sort((a, b) -> Float.compare(b.z() + b.c(), a.z() + a.c()));
		for (Cosmetics.Shape sh : list) {
			float lift = sh.bright() ? 0.18f : 0f;
			int front = Cosmetics.shade(sh.rgb(), Cosmetics.SHADE_FRONT + lift);
			int low = Cosmetics.shade(sh.rgb(), (Cosmetics.SHADE_FRONT + lift) * 0.86f);
			int top = Cosmetics.shade(sh.rgb(), Cosmetics.SHADE_TOP + lift);
			int x0 = Math.round(cx + sh.x() * S), x1 = Math.round(cx + (sh.x() + sh.a()) * S);
			int y1 = Math.round(baseY - sh.u() * S), y0 = Math.round(baseY - (sh.u() + sh.b()) * S);
			if (x1 <= x0) x1 = x0 + 1;
			if (y1 <= y0) y1 = y0 + 1;
			int midY = (y0 + y1) / 2;
			g.fill(x0, y0, x1, midY, front);
			g.fill(x0, midY, x1, y1, low);
			if (y1 - y0 >= 4) g.fill(x0, y0, x1, y0 + 1, top);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (backHit(e.x(), e.y())) { onClose(); return true; }
		if (list.click(e.x(), e.y())) return true;
		return super.mouseClicked(e, dbl);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return list.drag(e.x()) || super.mouseDragged(e, dx, dy); }
	@Override public boolean mouseReleased(MouseButtonEvent e) { list.release(); return super.mouseReleased(e); }
	@Override public boolean mouseScrolled(double x, double y, double sx, double sy) { list.scroll(sy); return true; }
}
