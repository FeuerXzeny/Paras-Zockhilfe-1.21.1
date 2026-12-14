package de.paras.zockhilfe;

import de.paras.zockhilfe.ui.Ui;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;

/**
 * Die Inventar-Screenshot-Box im Inventar (E). Läuft über die offiziellen Fabric-Screen-Events:
 * wird als Allerletztes gezeichnet (über allem anderen) und bekommt Mausklicks zuerst.
 */
public final class InvBox {
	private InvBox() {}

	private static final int CELL = 10;
	private static final int TAB_W = 56, TAB_H = 13;
	private static boolean dragging;
	private static double grabX, grabY;
	private static boolean logged;

	/** Einmal beim Start aufrufen. */
	public static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (!(screen instanceof AbstractContainerScreen<?>)) return;
			ScreenEvents.afterRender(screen).register((s, g, mx, my, delta) -> draw(s, g, mx, my));
			ScreenMouseEvents.allowMouseClick(screen).register((s, e) -> !click(s, e));
			ScreenMouseEvents.allowMouseDrag(screen).register((s, e, h1, v1) -> !drag(s, e));
			ScreenMouseEvents.allowMouseRelease(screen).register((s, e) -> !release());
		});
	}

	private static boolean active(Screen s) {
		Config c = Config.get();
		if (c.invSnaps.isEmpty()) return false;
		return c.invInContainers || s instanceof InventoryScreen;
	}

	private static Config.InvSnapshot shown() {
		Config c = Config.get();
		if (c.invShown < 0 || c.invShown >= c.invSnaps.size()) return null;
		return c.invSnaps.get(c.invShown);
	}

	private static int boxW() { return shown() != null ? InvSnaps.width(CELL) : TAB_W; }
	private static int boxH() { return shown() != null ? InvSnaps.height(CELL) : TAB_H; }

	/** Position: gespeicherter Anteil des freien Platzes, Standard oben rechts. */
	private static int[] pos(Screen s) {
		int w = boxW(), h = boxH();
		int freeW = Math.max(0, s.width - w), freeH = Math.max(0, s.height - h);
		Config c = Config.get();
		if (c.invBoxX < 0 || c.invBoxY < 0) return new int[]{Math.max(0, s.width - w - 4), 4};
		return new int[]{Math.round(c.invBoxX * freeW), Math.round(c.invBoxY * freeH)};
	}

	private static void draw(Screen s, GuiGraphics g, int mx, int my) {
		if (!active(s)) return;
		int[] p = pos(s);
		Config.InvSnapshot sn = shown();
		if (sn != null) {
			InvSnaps.draw(g, Minecraft.getInstance().font, sn, p[0], p[1], CELL, true, mx, my);
		} else {
			// eingeklappt: kleiner Knopf zum Wiederöffnen
			boolean hov = Ui.inside(mx, my, p[0], p[1], TAB_W, TAB_H);
			Ui.round(g, p[0] - 1, p[1] - 1, TAB_W + 2, TAB_H + 2, Theme.accentA(150));
			Ui.round(g, p[0], p[1], TAB_W, TAB_H, hov ? Theme.accentA(110) : 0xF0101522);
			Ui.center(g, Minecraft.getInstance().font, "Inventare", p[0] + TAB_W / 2, p[1] + 3, Theme.TEXT);
		}
		if (!logged) {
			System.out.println("[Paras Zockhilfe] Inventar-Box wird gezeichnet bei " + p[0] + "," + p[1]);
			logged = true;
		}
	}

	/** true = Klick gehört uns (Inventar bekommt ihn nicht). */
	private static boolean click(Screen s, MouseButtonEvent e) {
		if (!active(s)) return false;
		int[] p = pos(s);
		double mx = e.x(), my = e.y();
		if (mx < p[0] || my < p[1] || mx >= p[0] + boxW() || my >= p[1] + boxH()) return false;
		Config c = Config.get();
		int n = c.invSnaps.size();
		if (shown() == null) {
			// Knopf "Inventare": letzte Box wieder zeigen (ziehen geht auch)
			c.invShown = Math.max(0, Math.min(n - 1, c.invLastShown));
			Config.save();
			return true;
		}
		if (InvSnaps.hitClose(mx, my, p[0], p[1], CELL)) {
			c.invLastShown = c.invShown;
			c.invShown = -1;
			Config.save();
		} else if (InvSnaps.hitPrev(mx, my, p[0], p[1], CELL)) {
			c.invShown = Math.floorMod(c.invShown - 1, n);
			Config.save();
		} else if (InvSnaps.hitNext(mx, my, p[0], p[1], CELL)) {
			c.invShown = Math.floorMod(c.invShown + 1, n);
			Config.save();
		} else {
			dragging = true;
			grabX = mx - p[0];
			grabY = my - p[1];
		}
		return true;
	}

	private static boolean drag(Screen s, MouseButtonEvent e) {
		if (!dragging) return false;
		int freeW = Math.max(1, s.width - boxW());
		int freeH = Math.max(1, s.height - boxH());
		Config c = Config.get();
		c.invBoxX = (float) Math.max(0, Math.min(1, (e.x() - grabX) / freeW));
		c.invBoxY = (float) Math.max(0, Math.min(1, (e.y() - grabY) / freeH));
		return true;
	}

	private static boolean release() {
		if (!dragging) return false;
		dragging = false;
		Config.save();
		return true;
	}
}
