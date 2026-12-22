package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.KillPreviewTex;
import de.paras.zockhilfe.KillShow;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** Kill-Effekte mit Vorschau. */
public class KillScreen extends BaseScreen {
	private static final int[] PRESETS = {0xFACC15, 0x38BDF8, 0xA78BFA, 0xF472B6, 0xF87171, 0xFB923C, 0x4ADE80, 0xFFFFFF};
	private static final String[] EFFECTS = {"Blitz", "K.O.-Schriftzug", "Seelen", "Feuerwerk", "Explosion", "Konfetti",
			KillShow.NAMES[0], KillShow.NAMES[1], KillShow.NAMES[2], KillShow.NAMES[3], KillShow.NAMES[4]};
	private static final int[] CONFETTI = {0xF472B6, 0x38BDF8, 0x4ADE80, 0xFACC15, 0xFFFFFF, 0xFB923C};
	private ControlList list;

	public KillScreen(Screen parent) { super("Kill-Effekte", parent); }

	@Override protected int wantedWidth() { return 470; }
	@Override protected int wantedHeight() { return 270; }

	@Override
	protected void init() {
		layoutPanel();
		buildList();
	}

	/** Die festen Effekte sehen immer gleich aus - dafür gibt es keine Farb- und Größen-Regler. */
	private void buildList() {
		Config.KillProfile p = Config.get().kill;
		list = new ControlList(this.font);
		list.add(ControlList.header("Kill-Effekt"))
			.add(ControlList.toggle("Aktiv", () -> p.enabled, v -> p.enabled = v))
			.add(ControlList.cycle("Gilt für", new String[]{"Alle", "Nur Spieler", "Nur Mobs", "Nur Monster"}, () -> p.filter, v -> p.filter = v))
			.add(ControlList.cycle("Effekt", EFFECTS, () -> p.effect, v -> { p.effect = v; buildList(); }));
		if (KillShow.is(p.effect)) {
			list.add(ControlList.info("Fester Effekt: Farben, Größe und"))
				.add(ControlList.info("Dauer sind vorgegeben."));
		} else {
			list.add(ControlList.swatches("Farbe", PRESETS, () -> p.color, v -> p.color = v, false))
			.add(ControlList.slider("Rot", 0, 255, 1, () -> (p.color >> 16) & 255,
					v -> p.color = ((int) v << 16) | (p.color & 0x00FFFF), v -> String.valueOf((int) v)))
			.add(ControlList.slider("Grün", 0, 255, 1, () -> (p.color >> 8) & 255,
					v -> p.color = ((int) v << 8) | (p.color & 0xFF00FF), v -> String.valueOf((int) v)))
			.add(ControlList.slider("Blau", 0, 255, 1, () -> p.color & 255,
					v -> p.color = (int) v | (p.color & 0xFFFF00), v -> String.valueOf((int) v)))
			.add(ControlList.slider("Deckkraft", 10, 100, 5, () -> p.opacity, v -> p.opacity = (int) v, v -> (int) v + "%"))
			.add(ControlList.slider("Dauer", 6, 60, 2, () -> p.duration, v -> p.duration = (int) v, v -> String.format("%.1f s", v / 20.0)))
			.add(ControlList.slider("Größe", 0.5, 2.0, 0.1, () -> p.size, v -> p.size = (float) v, v -> String.format("%.1fx", v)));
		}
		list.add(ControlList.info("Startet, wenn der zuletzt von dir"))
			.add(ControlList.info("getroffene Gegner stirbt."));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 190;
		list.bounds(px + 14, py + 46, lw, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Kill-Effekte", "Was passiert, wenn du jemanden besiegst");
		drawBack(g, mx, my);
		list.render(g, mx, my);

		int bx = px + 14 + lw + 10, by = py + 58, bw = 170, bh = Math.min(ph - 80, 170);
		Ui.text(g, font, "VORSCHAU", bx, py + 46, Theme.accent());
		Ui.framed(g, bx, by, bw, bh, 0xFF07090F, Theme.accentA(120));
		drawPreview(g, bx + 1, by + 1, bw - 2, bh - 2, Config.get().kill);
		super.render(g, mx, my, delta);
	}

	private void drawPreview(GuiGraphics g, int x, int y, int w, int h, Config.KillProfile p) {
		if (KillShow.is(p.effect)) {
			Identifier id = KillPreviewTex.get(p.effect, w, h);
			if (id != null) g.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, w, h, w, h);
			else Ui.center(g, font, "Keine Vorschau", x + w / 2, y + h / 2 - 4, Theme.MUTED);
			if (!p.enabled) Ui.center(g, font, "aus", x + w / 2, y + 6, Theme.RED);
			return;
		}
		long ms = System.currentTimeMillis();
		long dmsT = Math.max(6, p.duration) * 50L;
		double t = Math.min(1.0, (ms % (dmsT + 900)) / (double) dmsT);
		int cx = x + w / 2, cy = y + (int) (h * 0.8);
		int a = (int) (255 * p.opacity / 100.0);
		float sz = p.size;
		g.enableScissor(x, y, x + w, y + h);
		boolean alive = t < 0.18 || p.effect == 1;
		int bodyA = alive ? 255 : (int) Math.max(0, 255 * (1 - (t - 0.18) * 6));
		if (bodyA > 0) {
			g.fill(cx - 4, cy - 26, cx + 4, cy - 18, Ui.argb(0x9CA3AF, bodyA));
			g.fill(cx - 4, cy - 18, cx + 4, cy - 4, Ui.argb(0x6B7280, bodyA));
			g.fill(cx - 4, cy - 4, cx - 1, cy, Ui.argb(0x4B5563, bodyA));
			g.fill(cx + 1, cy - 4, cx + 4, cy, Ui.argb(0x4B5563, bodyA));
		}
		switch (p.effect) {
			case 0 -> {
				{
					double f = Math.min(1, t / 0.08);
					int aa = (int) (a * (1 - t * t) * (0.8 + 0.2 * Math.sin(ms * 0.02)));
					if (t > 0.12 && t < 0.2) g.fill(x, y, x + w, y + h, Ui.argb(0xFFFFFF, (int) (80 * p.opacity / 100.0)));
					int px = cx, py = y;
					int steps = 9;
					int endY = (int) (y + (cy - y) * f);
					for (int i = 1; i <= steps; i++) {
						int ny = y + (endY - y) * i / steps;
						int nx = cx + (i == steps ? 0 : (int) (Math.sin(i * 2.3) * 14 * (i % 2 == 0 ? 1 : -1)));
						int x0 = Math.min(px, nx), x1 = Math.max(px, nx) + 1;
						g.fill(x0 - (int) (2 * sz), py, x1 + (int) (2 * sz), ny + 1, Ui.argb(p.color, aa / 2));
						g.fill(x0, py, x1, ny + 1, Ui.argb(0xFFFFFF, aa));
						px = nx; py = ny;
					}
				}
			}
			case 1 -> {
				if (t > 0.12 && t < 0.8) {
					double s = Math.min(1, (t - 0.12) / 0.1) * (1 + 0.15 * Math.sin(t * 60) * (1 - t)) * sz;
					int aa = (int) (a * (1 - Math.max(0, (t - 0.6) / 0.2)));
					g.pose().pushMatrix();
					g.pose().translate(cx, y + h * 0.3f);
					g.pose().scale((float) (3.0 * s));
					int tw = font.width("K.O.");
					g.drawString(font, "K.O.", -tw / 2 + 1, 1, Ui.argb(0x000000, Math.max(4, aa)), false);
					g.drawString(font, "K.O.", -tw / 2, 0, Ui.argb(p.color, Math.max(4, aa)), false);
					g.pose().popMatrix();
				}
			}
			case 2 -> {
				if (t > 0.14) {
					double u = (t - 0.14) / 0.86;
					for (int i = 0; i < 14; i++) {
						int yy = cy - 8 - (int) (u * 130 * (0.6 + (i % 4) / 6.0));
						int xx = cx + (int) (Math.sin(u * 8 + i) * 14 * sz) + (i % 5 - 2) * 7;
						g.fill(xx, yy, xx + (int) (3 * sz) + 1, yy + (int) (3 * sz) + 1, Ui.argb(p.color, (int) (a * (1 - u))));
					}
				}
			}
			case 3 -> {
				if (t > 0.14) {
					double u = (t - 0.14) / 0.86;
					for (int i = 0; i < 28; i++) {
						double an = i / 28.0 * Math.PI * 2, r = 80 * sz * Math.min(1, u * 2.2);
						int xx = cx + (int) (Math.cos(an) * r), yy = cy - 60 + (int) (Math.sin(an) * r + u * u * 50);
						g.fill(xx, yy, xx + 3, yy + 3, Ui.argb(i % 3 == 0 ? 0xFFFFFF : p.color, (int) (a * (1 - u))));
					}
				}
			}
			case 4 -> {
				if (t > 0.14 && t < 0.64) {
					double u = (t - 0.14) / 0.5;
					int r = (int) (90 * sz * (1 - Math.pow(1 - u, 3)));
					int aa = (int) (a * (1 - u));
					for (int i = 0; i < 160; i++) {
						double an = Math.PI * 2 * i / 160;
						int xx = cx + (int) (Math.cos(an) * r), yy = cy + (int) (Math.sin(an) * r * 0.38);
						g.fill(xx, yy, xx + 4, yy + 3, Ui.argb(p.color, aa));
					}
					g.fill(cx - (int) (30 * sz * (1 - u)), cy - 20, cx + (int) (30 * sz * (1 - u)), cy - 4, Ui.argb(p.color, aa / 2));
				}
			}
			default -> {
				if (t > 0.1) {
					double u = (t - 0.1) / 0.9;
					for (int m = 0; m < 36; m++) {
						int px = cx + (m * 37 % 150) - 75 + (int) (Math.sin(u * 6 + m) * 8);
						int py = y - 10 + (int) (u * 220 * (0.5 + (m % 6) / 8.0)) - (m % 3) * 20;
						if (py > y - 5 && py < y + h) g.fill(px, py, px + 4, py + 6, Ui.argb(CONFETTI[m % CONFETTI.length], (int) (a * (1 - u * 0.6))));
					}
				}
			}
		}
		g.disableScissor();
		if (!p.enabled) Ui.center(g, font, "aus", x + w / 2, y + 6, Theme.RED);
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
