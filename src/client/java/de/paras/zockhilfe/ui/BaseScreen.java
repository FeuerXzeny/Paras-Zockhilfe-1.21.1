package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.ParasClient;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Gemeinsame Basis: Hintergrund, Panel, Schliessen mit M / ESC. */
public abstract class BaseScreen extends Screen {
	protected final Screen parent;
	protected int px, py, pw, ph;

	protected BaseScreen(String title, Screen parent) {
		super(Component.literal(title));
		this.parent = parent;
	}

	protected abstract int wantedWidth();
	protected abstract int wantedHeight();

	@Override
	public boolean isPauseScreen() { return false; }

	/** Wir zeichnen den Hintergrund selbst (kein Vanilla-Blur). */
	@Override
	public void renderBackground(GuiGraphics g, int mx, int my, float delta) {}

	@Override
	public void onClose() { this.minecraft.setScreen(parent); }

	protected boolean menuKeyCloses() { return true; }

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (menuKeyCloses() && ParasClient.OPEN.matches(event)) {
			this.minecraft.setScreen(null);
			return true;
		}
		return super.keyPressed(event);
	}

	protected void layoutPanel() {
		pw = Math.min(wantedWidth(), this.width - 12);
		ph = Math.min(wantedHeight(), this.height - 12);
		px = (this.width - pw) / 2;
		py = (this.height - ph) / 2;
	}

	protected static boolean glass() { return de.paras.zockhilfe.Config.get().menuStyle == 1; }

	private void drawDots(GuiGraphics g) {
		de.paras.zockhilfe.Config c = de.paras.zockhilfe.Config.get();
		if (!c.animatedBackground) return;
		long t = System.currentTimeMillis();
		int count = Math.max(5, Math.min(160, c.particleAmount));
		int style = c.particleStyle;
		for (int i = 0; i < count; i++) {
			double sx = (i * 7919L % 1000) / 1000.0;
			double sy = (i * 104729L % 1000) / 1000.0;
			int size = 1 + (i % 3 == 0 ? 1 : 0);
			int a = 30 + (i % 5) * 12;
			switch (style) {
				case 1 -> { // Sterne: stehen still und funkeln
					double tw = 0.5 + 0.5 * Math.sin(t * 0.002 + i * 1.7);
					int x = (int) (sx * this.width), y = (int) (sy * this.height);
					int al = (int) (25 + tw * 140);
					g.fill(x, y, x + 1, y + 1, Theme.accentA(al));
					if (i % 3 == 0 && tw > 0.6) {
						int al2 = (int) (al * 0.55);
						g.fill(x - 1, y, x, y + 1, Theme.accentA(al2));
						g.fill(x + 1, y, x + 2, y + 1, Theme.accentA(al2));
						g.fill(x, y - 1, x + 1, y, Theme.accentA(al2));
						g.fill(x, y + 1, x + 1, y + 2, Theme.accentA(al2));
					}
				}
				case 2 -> { // Schnee: fällt nach unten, weiß
					double speed = 0.00003 + (i % 7) * 0.000008;
					double yy = (sy + t * speed) % 1.0;
					double xx = sx + Math.sin(t * 0.0009 + i) * 0.015;
					int x = (int) (xx * this.width), y = (int) (yy * this.height);
					g.fill(x, y, x + size, y + size, Ui.argb(0xFFFFFF, a + 40));
				}
				case 3 -> { // Blasen: steigen auf, hohle Kästchen
					double speed = 0.00002 + (i % 5) * 0.000006;
					double yy = (sy - t * speed) % 1.0;
					if (yy < 0) yy += 1.0;
					double xx = sx + Math.sin(t * 0.0006 + i) * 0.02;
					int x = (int) (xx * this.width), y = (int) (yy * this.height);
					int r = 2 + (i % 4);
					int col = Theme.accentA(a + 20);
					g.fill(x - r, y - r, x + r, y - r + 1, col);
					g.fill(x - r, y + r - 1, x + r, y + r, col);
					g.fill(x - r, y - r, x - r + 1, y + r, col);
					g.fill(x + r - 1, y - r, x + r, y + r, col);
				}
				case 4 -> { // Glühwürmchen: schwirren herum und glühen
					double xx = sx + Math.sin(t * 0.00031 + i * 2.1) * 0.04 + Math.sin(t * 0.0011 + i) * 0.01;
					double yy = sy + Math.cos(t * 0.00027 + i * 1.3) * 0.04;
					int x = (int) (xx * this.width), y = (int) (yy * this.height);
					double glow = 0.4 + 0.6 * Math.max(0, Math.sin(t * 0.0025 + i * 0.9));
					g.fill(x - 2, y - 2, x + 3, y + 3, Ui.argb(0xFDE68A, (int) (30 * glow)));
					g.fill(x - 1, y - 1, x + 2, y + 2, Ui.argb(0xFDE68A, (int) (70 * glow)));
					g.fill(x, y, x + 1, y + 1, Ui.argb(0xFFFBEB, (int) (220 * glow)));
				}
				default -> { // Punkte (wie bisher)
					double speed = 0.00001 + (i % 7) * 0.000004;
					double yy = (sy - t * speed) % 1.0;
					if (yy < 0) yy += 1.0;
					double xx = sx + Math.sin(t * 0.0004 + i) * 0.01;
					int x = (int) (xx * this.width), y = (int) (yy * this.height);
					g.fill(x, y, x + size, y + size, Theme.accentA(a));
				}
			}
		}
	}

	protected void drawBackdrop(GuiGraphics g) {
		if (glass()) {
			int dim = Math.max(0, Math.min(90, de.paras.zockhilfe.Config.get().backdropDim));
			g.fill(0, 0, this.width, this.height, Ui.argb(0x000000, dim * 255 / 100));
		} else {
			g.fillGradient(0, 0, this.width, this.height, Theme.top(), Theme.bottom());
		}
		drawDots(g);
	}

	/** Leuchtender Rand: zwei weiche Schichten außen herum. */
	private void glow(GuiGraphics g, int rgb) {
		Ui.round(g, px - 4, py - 4, pw + 8, ph + 8, Ui.argb(rgb, 18));
		Ui.round(g, px - 3, py - 3, pw + 6, ph + 6, Ui.argb(rgb, 30));
		Ui.round(g, px - 2, py - 2, pw + 4, ph + 4, Ui.argb(rgb, 55));
	}

	protected void drawPanel(GuiGraphics g) {
		int border = de.paras.zockhilfe.Config.get().panelBorder;
		if (glass()) {
			int a = Math.min(255, de.paras.zockhilfe.Config.get().glassOpacity * 255 / 100);
			int tint = Theme.glassRgb();
			int dark = (((tint >> 16 & 255) / 6) << 16) | (((tint >> 8 & 255) / 6) << 8) | ((tint & 255) / 6);
			if (border == 1) glow(g, Theme.accent() & 0xFFFFFF);
			if (border != 2) Ui.round(g, px - 1, py - 1, pw + 2, ph + 2, border == 1 ? Theme.accentA(170) : Ui.argb(tint, 60));
			Ui.round(g, px, py, pw, ph, Ui.argb(dark, Math.min(255, a * 4)));
			return;
		}
		if (border == 1) glow(g, Theme.accent() & 0xFFFFFF);
		if (border != 2) Ui.round(g, px - 1, py - 1, pw + 2, ph + 2, border == 1 ? Theme.accent() : Theme.accentA(110));
		Ui.round(g, px, py, pw, ph, Theme.panel());
	}

	protected void drawTitle(GuiGraphics g, String title, String subtitle) {
		Ui.text(g, this.font, "\u00a7l" + title, px + 14, py + 12, Theme.accent());
		if (subtitle != null) Ui.text(g, this.font, subtitle, px + 14, py + 25, Theme.MUTED);
		g.fill(px + 12, py + 37, px + pw - 12, py + 38, Theme.accentA(80));
	}

	/** "< Zurueck"-Knopf oben rechts. Gibt true zurueck wenn geklickt. */
	protected boolean backHit(double mx, double my) {
		return Ui.inside(mx, my, px + pw - 74, py + 10, 62, 18);
	}

	protected void drawBack(GuiGraphics g, int mx, int my) {
		boolean hov = Ui.inside(mx, my, px + pw - 74, py + 10, 62, 18);
		Ui.framed(g, px + pw - 74, py + 10, 62, 18, hov ? Theme.accentA(90) : 0xFF0B0F1A, Theme.accentA(160));
		Ui.center(g, this.font, "< Zurueck", px + pw - 43, py + 15, Theme.TEXT);
	}
}
