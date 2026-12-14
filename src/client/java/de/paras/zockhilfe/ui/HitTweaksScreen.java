package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Shockwave;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Hit Tweaks mit drei Reitern (Hits, Mace-Hits, Totem-Pops), je eigener Effekt, Farbe und Vorschau. */
public class HitTweaksScreen extends BaseScreen {
	private static final int[] PRESETS = {0x38BDF8, 0xA78BFA, 0xF472B6, 0xF87171, 0xFB923C, 0xFACC15, 0x4ADE80, 0x2DD4BF, 0xFFFFFF, 0x000000};
	public static final String[] EFFECTS = {"Ring", "Doppelring", "Kuppel", "Spirale", "Säule", "Funken", "Puls",
			"Stern", "Tornado", "Doppelhelix", "Wellenring", "Quadrat", "Blüte"};
	private static final String[] TABS = {"Hits", "Mace-Hits", "Totem-Pops"};
	private static int tab = 0;
	private ControlList list;

	public HitTweaksScreen(Screen parent) { super("Hit Tweaks", parent); }

	@Override protected int wantedWidth() { return 480; }
	@Override protected int wantedHeight() { return 300; }

	private Config.HitProfile profile() {
		Config c = Config.get();
		return tab == 1 ? c.mace : (tab == 2 ? c.pop : c.hits);
	}

	@Override
	protected void init() {
		layoutPanel();
		buildList();
	}

	private void buildList() {
		Config c = Config.get();
		Config.HitProfile p = profile();
		list = new ControlList(this.font);
		list.add(ControlList.toggle("Alle Hit-Effekte an", () -> c.hitTweaks, v -> c.hitTweaks = v))
			.add(ControlList.toggle(TABS[tab] + " aktiv", () -> p.enabled, v -> p.enabled = v))
			.add(ControlList.cycle("Effekt", EFFECTS, () -> p.effect, v -> p.effect = v))
			.add(ControlList.swatches("Farbe", PRESETS, () -> p.color, v -> p.color = v, false))
			.add(ControlList.slider("Rot", 0, 255, 1, () -> (p.color >> 16) & 255,
					v -> p.color = ((int) v << 16) | (p.color & 0x00FFFF), v -> String.valueOf((int) v)))
			.add(ControlList.slider("Grün", 0, 255, 1, () -> (p.color >> 8) & 255,
					v -> p.color = ((int) v << 8) | (p.color & 0xFF00FF), v -> String.valueOf((int) v)))
			.add(ControlList.slider("Blau", 0, 255, 1, () -> p.color & 255,
					v -> p.color = (int) v | (p.color & 0xFFFF00), v -> String.valueOf((int) v)))
			.add(ControlList.toggle("Regenbogen", () -> p.rainbow, v -> p.rainbow = v))
			.add(ControlList.slider("Deckkraft", 10, 100, 5, () -> p.opacity, v -> p.opacity = (int) v, v -> (int) v + "%"))
			.add(ControlList.slider("Reichweite", 1, 6, 0.5, () -> p.range, v -> p.range = (float) v, v -> String.format("%.1f Blöcke", v)))
			.add(ControlList.slider("Dicke", 0.3, 1.5, 0.1, () -> p.thickness, v -> p.thickness = (float) v, v -> String.format("%.1f", v)))
			.add(ControlList.slider("Dauer", 6, 24, 1, () -> p.duration, v -> p.duration = (int) v, v -> (int) v + " Ticks"))
			.add(ControlList.toggle("Zusätzlich Funken", () -> p.sparks, v -> p.sparks = v));
		if (tab == 0) {
			list.add(ControlList.cycle("Ziele", new String[]{"Alle Lebewesen", "Nur Spieler", "Nur Monster"}, () -> p.filter, v -> p.filter = v));
		} else if (tab == 2) {
			list.add(ControlList.cycle("Wessen Pops", new String[]{"Alle", "Nur andere", "Nur meine"}, () -> p.filter, v -> p.filter = v));
		} else {
			list.add(ControlList.info("Gilt, wenn du eine Mace in der Hand hältst."));
		}
		list.add(ControlList.button("Alles zurücksetzen", null, () -> { c.resetHitTweaks(); Config.save(); buildList(); }, true));
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 180;
		list.bounds(px + 14, py + 70, lw, ph - 82);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Hit Tweaks", "Effekte beim Treffer, für Hits, Mace und Totem-Pops");
		drawBack(g, mx, my);

		// Reiter
		int tx = px + 14;
		for (int i = 0; i < TABS.length; i++) {
			int w = font.width(TABS[i]) + 18;
			boolean sel = i == tab, hov = Ui.inside(mx, my, tx, py + 44, w, 18);
			Ui.framed(g, tx, py + 44, w, 18, sel ? Theme.accentA(120) : (hov ? Theme.accentA(50) : 0xFF0B0F1A), Theme.accentA(sel ? 230 : 90));
			Ui.center(g, font, TABS[i], tx + w / 2, py + 49, Theme.TEXT);
			tx += w + 4;
		}

		list.render(g, mx, my);

		int vx = px + 14 + lw + 10, vy = py + 70, vw = 160;
		Ui.text(g, font, "VORSCHAU", vx, vy, Theme.accent());
		int bh = Math.min(ph - 82 - 40, 150);
		Ui.framed(g, vx, vy + 12, vw, bh, 0xFF07090F, Theme.accentA(120));
		drawPreview(g, vx + 1, vy + 13, vw - 2, bh - 2, profile());
		Config.HitProfile p = profile();
		g.fill(vx, vy + bh + 18, vx + 14, vy + bh + 32, 0xFF000000 | (p.rainbow ? Shockwave.hsv((System.currentTimeMillis() % 3000) / 3000f) : p.color));
		Ui.text(g, font, p.rainbow ? "Regenbogen" : String.format("#%06X", p.color & 0xFFFFFF), vx + 20, vy + bh + 21, Theme.MUTED);
		super.render(g, mx, my, delta);
	}

	private int col(Config.HitProfile p, double f, long ms) {
		return p.rainbow ? Shockwave.hsv((float) ((f + ms * 0.0003) % 1.0)) : (p.color & 0xFFFFFF);
	}

	private void drawPreview(GuiGraphics g, int x, int y, int w, int h, Config.HitProfile p) {
		long ms = System.currentTimeMillis();
		int dur = Math.max(4, p.duration) * 50;
		long cycle = dur + 700;
		double t = Math.min(1.0, (ms % cycle) / (double) dur);
		double e = 1 - Math.pow(1 - t, 3);
		int cx = x + w / 2, cy = y + (int) (h * 0.7);
		double maxR = (w / 2.0 - 6) * (p.range / 6.0) * 1.45;
		int dot = Math.max(2, Math.round(p.thickness * 3f));
		int alpha = (int) (255 * (p.opacity / 100.0) * (1 - 0.65 * t));

		g.fill(cx - 3, cy - 20, cx + 3, cy - 14, 0xFF9CA3AF);
		g.fill(cx - 3, cy - 14, cx + 3, cy - 4, 0xFF6B7280);
		g.fill(cx - 3, cy - 4, cx - 1, cy, 0xFF4B5563);
		g.fill(cx + 1, cy - 4, cx + 3, cy, 0xFF4B5563);

		switch (p.effect) {
			case 1 -> {
				ring(g, cx, cy, maxR * e, 0, alpha, dot, p, ms);
				double t2 = Math.max(0, t - 0.25) / 0.75;
				ring(g, cx, cy, maxR * 0.7 * (1 - Math.pow(1 - t2, 3)), 0, alpha, dot, p, ms);
			}
			case 2 -> {
				for (int k = 0; k < 3; k++) {
					double phi = Math.toRadians(k * 28);
					ring(g, cx, cy, maxR * e * Math.cos(phi), -Math.sin(phi) * maxR * e * 0.5, alpha, dot, p, ms);
				}
			}
			case 3 -> {
				for (int i = 0; i < 90; i++) {
					double f = i / 90.0, a = f * Math.PI * 5 + t * 5, r = maxR * e * f;
					int px = cx + (int) (Math.cos(a) * r), py = cy + (int) (Math.sin(a) * r * 0.38 - f * 16 * e);
					g.fill(px, py, px + dot, py + dot, Ui.argb(col(p, f, ms), alpha));
				}
			}
			case 4 -> {
				int hh = (int) (h * 0.62 * e);
				for (int yy = 0; yy < hh; yy++) {
					int a2 = (int) (alpha * (1 - yy / (double) Math.max(1, hh)));
					g.fill(cx - 5, cy - yy, cx + 5, cy - yy + 1, Ui.argb(col(p, yy / 40.0, ms), a2));
				}
				ring(g, cx, cy, 12 + maxR * 0.3 * e, 0, alpha, dot, p, ms);
			}
			case 5 -> {
				for (int i = 0; i < 26; i++) {
					double a = i * 2.399, r = maxR * 0.85 * e * (0.5 + (i % 5) / 8.0);
					int px = cx + (int) (Math.cos(a) * r), py = cy - 10 - (int) (Math.abs(Math.sin(a)) * r * 0.9) + (int) (e * e * 18);
					g.fill(px, py, px + 3, py + 3, Ui.argb(col(p, i / 26.0, ms), alpha));
				}
			}
			case 6 -> {
				for (int k = 0; k < 3; k++) {
					double tt = Math.max(0, Math.min(1, (ms % cycle) / (double) dur - k * 0.18));
					double ee = 1 - Math.pow(1 - tt, 2);
					ring(g, cx, cy, maxR * ee, 0, (int) (255 * (p.opacity / 100.0) * (1 - tt)), dot, p, ms);
				}
			}
			case 7 -> {
				for (int k = 0; k < 16; k++) {
					double a = Math.PI * 2 * k / 16 + t * 0.6;
					double len = maxR * e * (k % 2 == 0 ? 1.0 : 0.6);
					for (int j = 4; j < 40; j++) {
						double f = j / 40.0;
						int px = cx + (int) (Math.cos(a) * len * f), py = cy + (int) (Math.sin(a) * len * f * 0.38);
						g.fill(px, py, px + dot, py + dot, Ui.argb(col(p, k / 16.0, ms), (int) (alpha * (1 - f * 0.7))));
					}
				}
			}
			case 8 -> {
				for (int k = 0; k < 6; k++) {
					double f = k / 5.0;
					double rr = (0.25 + f * 0.9) * maxR * 0.5 * e;
					int sway = (int) (Math.sin(t * 9 + k) * 4 * f);
					ring(g, cx + sway, cy, rr, -f * h * 0.55 * e, (int) (alpha * (1 - f * 0.4)), dot, p, ms);
				}
			}
			case 9 -> {
				int hh = (int) (h * 0.62 * e);
				for (int i = 0; i < 80; i++) {
					double f = i / 80.0;
					for (int s2 = 0; s2 < 2; s2++) {
						double a = f * Math.PI * 4 + t * 8 + s2 * Math.PI;
						int px = cx + (int) (Math.cos(a) * 16), py = cy - (int) (f * hh) + (int) (Math.sin(a) * 4);
						g.fill(px, py, px + dot, py + dot, Ui.argb(col(p, f, ms), (int) (alpha * (1 - f * 0.6))));
					}
				}
			}
			case 10 -> pathPreview(g, cx, cy, a -> maxR * e * (1 + 0.12 * Math.sin(a * 7 + t * 10)), alpha, dot, p, ms);
			case 11 -> {
				double rot = t * 1.6;
				pathPreview(g, cx, cy, a -> maxR * e * 0.85 / Math.max(Math.abs(Math.cos(a - rot)), Math.abs(Math.sin(a - rot))), alpha, dot, p, ms);
			}
			case 12 -> pathPreview(g, cx, cy, a -> maxR * e * (0.45 + 0.55 * Math.abs(Math.cos(a * 3 + t * 2))), alpha, dot, p, ms);
			default -> ring(g, cx, cy, maxR * e, 0, alpha, dot, p, ms);
		}
		if (p.sparks && p.effect != 5) {
			for (int i = 0; i < 12; i++) {
				double a = i * 2.399, r = maxR * 0.55 * e;
				int px = cx + (int) (Math.cos(a) * r), py = cy - (int) ((0.3 + (i % 5) * 0.2) * e * 30) + (int) (Math.sin(a) * r * 0.38);
				g.fill(px, py, px + 2, py + 2, Ui.argb(col(p, i / 12.0, ms), alpha));
			}
		}
		if (!p.enabled) Ui.center(g, font, "aus", x + w / 2, y + 6, Theme.RED);
	}

	private void pathPreview(GuiGraphics g, int cx, int cy, java.util.function.DoubleUnaryOperator radius, int alpha, int dot, Config.HitProfile p, long ms) {
		int n = 300;
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n;
			double r = radius.applyAsDouble(a);
			if (r < 2) continue;
			int x = cx + (int) (Math.cos(a) * r);
			int y = cy + (int) (Math.sin(a) * r * 0.38);
			g.fill(x, y, x + dot, y + dot, Ui.argb(col(p, (double) i / n, ms), alpha));
		}
	}

	private void ring(GuiGraphics g, int cx, int cy, double r, double yOff, int alpha, int dot, Config.HitProfile p, long ms) {
		if (r < 2) return;
		int n = (int) Math.max(120, Math.min(360, r * 7));
		for (int i = 0; i < n; i++) {
			double a = Math.PI * 2 * i / n;
			int x = cx + (int) (Math.cos(a) * r);
			int y = cy + (int) (Math.sin(a) * r * 0.38 + yOff);
			g.fill(x, y, x + dot, y + dot, Ui.argb(col(p, (double) i / n, ms), alpha));
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (backHit(e.x(), e.y())) { onClose(); return true; }
		int tx = px + 14;
		for (int i = 0; i < TABS.length; i++) {
			int w = font.width(TABS[i]) + 18;
			if (Ui.inside(e.x(), e.y(), tx, py + 44, w, 18)) {
				tab = i;
				buildList();
				return true;
			}
			tx += w + 4;
		}
		if (list.click(e.x(), e.y())) return true;
		return super.mouseClicked(e, dbl);
	}

	@Override public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) { return list.drag(e.x()) || super.mouseDragged(e, dx, dy); }
	@Override public boolean mouseReleased(MouseButtonEvent e) { list.release(); return super.mouseReleased(e); }
	@Override public boolean mouseScrolled(double x, double y, double sx, double sy) { list.scroll(sy); return true; }
}
