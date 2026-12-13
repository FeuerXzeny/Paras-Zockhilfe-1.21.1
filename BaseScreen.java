package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.ParasClient;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
	public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float delta) {}

	@Override
	public void onClose() { this.minecraft.gui.setScreen(parent); }

	protected boolean menuKeyCloses() { return true; }

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (menuKeyCloses() && ParasClient.OPEN.matches(event)) {
			this.minecraft.gui.setScreen(null);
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

	private void drawDots(GuiGraphicsExtractor g) {
		if (!de.paras.zockhilfe.Config.get().animatedBackground) return;
		long t = System.currentTimeMillis();
		for (int i = 0; i < 46; i++) {
			double sx = (i * 7919L % 1000) / 1000.0;
			double sy = (i * 104729L % 1000) / 1000.0;
			double speed = 0.00001 + (i % 7) * 0.000004;
			double yy = (sy - t * speed) % 1.0;
			if (yy < 0) yy += 1.0;
			double xx = sx + Math.sin(t * 0.0004 + i) * 0.01;
			int s = 1 + (i % 3 == 0 ? 1 : 0);
			int a = 30 + (i % 5) * 12;
			int x = (int) (xx * this.width), y = (int) (yy * this.height);
			g.fill(x, y, x + s, y + s, Theme.accentA(a));
		}
	}

	protected void drawBackdrop(GuiGraphicsExtractor g) {
		if (glass()) {
			g.fill(0, 0, this.width, this.height, 0x66000000);
		} else {
			Ui.gradient(g, 0, 0, this.width, this.height, Theme.top(), Theme.bottom());
		}
		drawDots(g);
	}

	protected void drawPanel(GuiGraphicsExtractor g) {
		if (glass()) {
			int a = Math.min(255, de.paras.zockhilfe.Config.get().glassOpacity * 255 / 100);
			int tint = Theme.glassRgb();
			int dark = (((tint >> 16 & 255) / 6) << 16) | (((tint >> 8 & 255) / 6) << 8) | ((tint & 255) / 6);
			Ui.round(g, px - 1, py - 1, pw + 2, ph + 2, Ui.argb(tint, 60));
			Ui.round(g, px, py, pw, ph, Ui.argb(dark, Math.min(255, a * 4)));
			return;
		}
		Ui.round(g, px - 1, py - 1, pw + 2, ph + 2, Theme.accentA(110));
		Ui.round(g, px, py, pw, ph, Theme.panel());
	}

	protected void drawTitle(GuiGraphicsExtractor g, String title, String subtitle) {
		Ui.text(g, this.font, "\u00a7l" + title, px + 14, py + 12, Theme.accent());
		if (subtitle != null) Ui.text(g, this.font, subtitle, px + 14, py + 25, Theme.MUTED);
		g.fill(px + 12, py + 37, px + pw - 12, py + 38, Theme.accentA(80));
	}

	/** "< Zurueck"-Knopf oben rechts. Gibt true zurueck wenn geklickt. */
	protected boolean backHit(double mx, double my) {
		return Ui.inside(mx, my, px + pw - 74, py + 10, 62, 18);
	}

	protected void drawBack(GuiGraphicsExtractor g, int mx, int my) {
		boolean hov = Ui.inside(mx, my, px + pw - 74, py + 10, 62, 18);
		Ui.framed(g, px + pw - 74, py + 10, 62, 18, hov ? Theme.accentA(90) : 0xFF0B0F1A, Theme.accentA(160));
		Ui.center(g, this.font, "< Zurueck", px + pw - 43, py + 15, Theme.TEXT);
	}
}
