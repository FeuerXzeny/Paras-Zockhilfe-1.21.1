package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Hud;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Vollbild: Info-Anzeige mit der Maus an die gewünschte Stelle ziehen. */
public class HudEditScreen extends BaseScreen {
	private boolean dragging;
	private double grabX, grabY;

	public HudEditScreen(Screen parent) { super("HUD verschieben", parent); }

	@Override protected int wantedWidth() { return 100; }
	@Override protected int wantedHeight() { return 100; }

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		g.fill(0, 0, this.width, this.height, 0x88000000);
		Ui.center(g, font, "\u00a7lHUD verschieben", this.width / 2, 20, Theme.accent());
		Ui.center(g, font, "Kästchen mit der Maus ziehen. ESC = fertig.", this.width / 2, 34, 0xFFE2E8F0);
		Hud.preview = true;
		Hud.draw(g, null);
		Hud.preview = false;
		boolean hov = Ui.inside(mx, my, Hud.boxX, Hud.boxY, Hud.boxW, Hud.boxH);
		if (hov || dragging) {
			g.fill(Hud.boxX - 1, Hud.boxY - 1, Hud.boxX + Hud.boxW + 1, Hud.boxY, Theme.accent());
			g.fill(Hud.boxX - 1, Hud.boxY + Hud.boxH, Hud.boxX + Hud.boxW + 1, Hud.boxY + Hud.boxH + 1, Theme.accent());
			g.fill(Hud.boxX - 1, Hud.boxY, Hud.boxX, Hud.boxY + Hud.boxH, Theme.accent());
			g.fill(Hud.boxX + Hud.boxW, Hud.boxY, Hud.boxX + Hud.boxW + 1, Hud.boxY + Hud.boxH, Theme.accent());
		}
		super.extractRenderState(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		if (Ui.inside(e.x(), e.y(), Hud.boxX, Hud.boxY, Hud.boxW, Hud.boxH)) {
			dragging = true;
			grabX = e.x() - Hud.boxX;
			grabY = e.y() - Hud.boxY;
			return true;
		}
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging) {
			Config c = Config.get();
			double freeW = Math.max(1, this.width - Hud.boxW), freeH = Math.max(1, this.height - Hud.boxH);
			c.hudX = (float) Math.max(0, Math.min(1, (e.x() - grabX) / freeW));
			c.hudY = (float) Math.max(0, Math.min(1, (e.y() - grabY) / freeH));
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		if (dragging) { dragging = false; Config.save(); return true; }
		return super.mouseReleased(e);
	}

	@Override public void onClose() { Config.save(); super.onClose(); }
}
