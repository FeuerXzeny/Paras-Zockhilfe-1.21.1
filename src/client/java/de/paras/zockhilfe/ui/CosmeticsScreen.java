package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Cosmetics;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Cosmetics-Reiter: Mütze, Zylinder, Krone, Heiligenschein, Hörner - mit Vorschau. */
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
			.add(ControlList.info("Sichtbar in der 3. Person (F5). Nur für dich."));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 190;
		list.bounds(px + 14, py + 46, lw, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Cosmetics", "Mützen und mehr, sitzen über dem Helm");
		drawBack(g, mx, my);
		list.render(g, mx, my);

		int bx = px + 14 + lw + 10, by = py + 58, bw = 170, bh = Math.min(ph - 80, 190);
		Ui.text(g, font, "VORSCHAU", bx, py + 46, Theme.accent());
		Ui.framed(g, bx, by, bw, bh, 0xFF0C1018, Theme.accentA(120));

		Config c = Config.get();
		float S = 110f;
		int cx = bx + bw / 2;
		int headTop = by + bh - 62 - 32;
		// Hals/Koerper
		g.fill(cx - 28, headTop + 55, cx + 28, by + bh - 1, 0xFF3C7A8C);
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
		drawShapes(g, c, cx, baseY, S);
		g.disableScissor();
		Ui.text(g, font, "Frontansicht", bx, by + bh + 4, Theme.MUTED);
		super.render(g, mx, my, delta);
	}


	private void drawShapes(GuiGraphics g, Config c, int cx, float baseY, float S) {
		for (Cosmetics.Shape sh : Cosmetics.shapes(c)) {
			int col = 0xFF000000 | sh.rgb();
			int dark = 0xFF000000 | (((sh.rgb() >> 16 & 255) * 3 / 4) << 16) | (((sh.rgb() >> 8 & 255) * 3 / 4) << 8) | ((sh.rgb() & 255) * 3 / 4);
			switch (sh.kind()) {
				case BOX -> {
					int x0 = Math.round(cx + sh.x() * S), x1 = Math.round(cx + (sh.x() + sh.a()) * S);
					int y1 = Math.round(baseY - sh.u() * S), y0 = Math.round(baseY - (sh.u() + sh.b()) * S);
					g.fill(x0, y0, x1, y1, col);
					g.fill(x0, y1 - 1, x1, y1, dark);
				}
				case FRUSTUM -> {
					int yb = Math.round(baseY - sh.u() * S), yt = Math.round(baseY - (sh.u() + sh.c()) * S);
					int rows = Math.max(1, yb - yt);
					for (int i = 0; i < rows; i++) {
						float t = i / (float) rows;
						float r = sh.b() + (sh.a() - sh.b()) * t;
						float center = sh.x() + sh.shx() * (1 - t);
						int x0 = Math.round(cx + (center - r) * S), x1 = Math.round(cx + (center + r) * S);
						g.fill(x0, yt + i, Math.max(x0 + 1, x1), yt + i + 1, i % 3 == 0 ? col : (i % 3 == 1 ? col : dark));
					}
				}
				default -> {
					float cy = baseY - sh.u() * S;
					int ry = Math.max(1, Math.round(sh.b() * S));
					for (int i = -ry; i <= ry; i++) {
						float k = (float) Math.sqrt(Math.max(0, 1 - (i * i) / (float) (ry * ry)));
						int half = Math.max(1, Math.round(sh.a() * S * k));
						int x0 = Math.round(cx + sh.x() * S) - half, x1 = Math.round(cx + sh.x() * S) + half;
						g.fill(x0, Math.round(cy) + i, x1, Math.round(cy) + i + 1, i > ry / 3 ? dark : col);
					}
				}
			}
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
