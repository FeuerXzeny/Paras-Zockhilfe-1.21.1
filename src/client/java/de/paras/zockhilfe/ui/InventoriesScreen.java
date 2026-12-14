package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.InvSnaps;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Inventar-Screenshots: Namen eingeben, speichern, anzeigen, löschen. */
public class InventoriesScreen extends BaseScreen {
	private static final int ROW = 24;
	private static final int PREVIEW_CELL = 18;
	private static final SimpleDateFormat DATE = new SimpleDateFormat("dd.MM. HH:mm");

	private EditBox name;
	private String typed = "";
	private double scroll;
	private int selected = -1;
	private int confirmDelete = -1;
	private String message = "";
	private long messageUntil;

	public InventoriesScreen(Screen parent) { super("Inventare", parent); }

	@Override protected int wantedWidth() { return 500; }
	@Override protected int wantedHeight() { return 300; }
	@Override protected boolean menuKeyCloses() { return name == null || !name.isFocused(); }

	private int lw() { return pw - 28 - InvSnaps.width(PREVIEW_CELL) - 14; }
	private int listY() { return py + 92; }
	private int listH() { return ph - (listY() - py) - 12; }

	@Override
	protected void init() {
		layoutPanel();
		name = new EditBox(this.font, px + 14, py + 50, lw() - 96, 18, Component.literal("Name"));
		name.setHint(Component.literal("Name, z.B. clandzels"));
		name.setMaxLength(InvSnaps.MAX_NAME);
		name.setValue(typed);
		name.setResponder(s -> typed = s);
		this.addRenderableWidget(name);
		Config c = Config.get();
		if (selected < 0 && c.invShown >= 0) selected = c.invShown;
	}

	private void doSave() {
		if (this.minecraft.player == null) { flash("Nur im Spiel möglich"); return; }
		boolean over = InvSnaps.save(typed);
		Config c = Config.get();
		selected = c.invShown;
		flash(over ? "Überschrieben: " + c.invSnaps.get(selected).name : "Gespeichert: " + c.invSnaps.get(selected).name);
		typed = "";
		name.setValue("");
	}

	private void flash(String s) { message = s; messageUntil = System.currentTimeMillis() + 2500; }

	private int saveX() { return px + 14 + lw() - 90; }

	@Override
	public void render(GuiGraphics g, int mx, int my, float delta) {
		layoutPanel();
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Inventare", "Inventar speichern und neben dem Inventar anzeigen");
		drawBack(g, mx, my);
		name.setX(px + 14); name.setY(py + 50); name.setWidth(lw() - 96);

		Config c = Config.get();
		boolean sh = Ui.inside(mx, my, saveX(), py + 50, 90, 18);
		Ui.framed(g, saveX(), py + 50, 90, 18, sh ? Theme.accentA(110) : 0xFF0B0F1A, Theme.accentA(200));
		Ui.center(g, font, "Speichern", saveX() + 45, py + 55, Theme.TEXT);

		// Schalter: auch in Kisten
		int ty = py + 74;
		boolean th = Ui.inside(mx, my, px + 14, ty, lw(), 12);
		Ui.text(g, font, (c.invInContainers ? "§a[AN]" : "§c[AUS]") + "§r Auch in Kisten, Öfen usw. anzeigen",
				px + 14, ty + 2, th ? Theme.TEXT : Theme.MUTED);

		// Liste
		int lx = px + 14, ly = listY(), lh = listH(), w = lw();
		int n = c.invSnaps.size();
		double max = Math.max(0, n * ROW - lh);
		scroll = Math.max(0, Math.min(max, scroll));
		g.fill(lx, ly, lx + w, ly + lh, 0x40000000);
		if (n == 0) {
			Ui.center(g, font, "Noch nichts gespeichert.", lx + w / 2, ly + 14, Theme.MUTED);
			Ui.center(g, font, "Namen eingeben und auf Speichern drücken.", lx + w / 2, ly + 28, Theme.MUTED);
		}
		g.enableScissor(lx, ly, lx + w, ly + lh);
		for (int i = 0; i < n; i++) {
			int ry = ly + i * ROW - (int) scroll;
			if (ry + ROW < ly || ry > ly + lh) continue;
			Config.InvSnapshot sn = c.invSnaps.get(i);
			boolean hov = Ui.inside(mx, my, lx, ry, w, ROW - 2) && Ui.inside(mx, my, lx, ly, w, lh);
			boolean sel = i == selected;
			Ui.round(g, lx + 2, ry + 1, w - 4, ROW - 3, sel ? Theme.accentA(70) : (hov ? 0x30FFFFFF : 0x18FFFFFF));
			Ui.text(g, font, sn.name, lx + 8, ry + 4, Theme.TEXT);
			Ui.text(g, font, DATE.format(new Date(sn.time)) + "  -  " + InvSnaps.itemCount(sn) + " Slots belegt", lx + 8, ry + 13, Theme.MUTED);
			// Anzeigen-Knopf
			boolean shown = c.invShown == i;
			int bx = lx + w - 92;
			boolean bh = Ui.inside(mx, my, bx, ry + 4, 62, 14);
			Ui.framed(g, bx, ry + 4, 62, 14, shown ? 0xFF14532D : (bh ? Theme.accentA(90) : 0xFF0B0F1A), shown ? Theme.GREEN : Theme.accentA(160));
			Ui.center(g, font, shown ? "Angezeigt" : "Anzeigen", bx + 31, ry + 7, Theme.TEXT);
			// Löschen-Knopf
			int dx = lx + w - 26;
			boolean dh = Ui.inside(mx, my, dx, ry + 4, 18, 14);
			boolean conf = confirmDelete == i;
			Ui.framed(g, dx, ry + 4, 18, 14, conf ? 0xFFB91C1C : (dh ? 0xFF4A1A1A : 0xFF0B0F1A), 0xFFF87171);
			Ui.center(g, font, conf ? "?" : "x", dx + 9, ry + 7, 0xFFFFFFFF);
		}
		g.disableScissor();
		if (n * ROW > lh) {
			int bh = Math.max(16, lh * lh / (n * ROW));
			int by = ly + (int) ((lh - bh) * (scroll / Math.max(1, n * ROW - lh)));
			g.fill(lx + w - 2, by, lx + w, by + bh, Theme.accentA(200));
		}

		// Vorschau rechts
		int vx = px + pw - 14 - InvSnaps.width(PREVIEW_CELL), vy = py + 50;
		Ui.text(g, font, "VORSCHAU", vx, vy - 2, Theme.accent());
		if (selected >= 0 && selected < n) {
			InvSnaps.draw(g, font, c.invSnaps.get(selected), vx, vy + 10, PREVIEW_CELL, false, mx, my);
		} else {
			Ui.framed(g, vx, vy + 10, InvSnaps.width(PREVIEW_CELL), InvSnaps.height(PREVIEW_CELL), 0xFF0C1018, Theme.accentA(80));
			Ui.center(g, font, "Eintrag anklicken", vx + InvSnaps.width(PREVIEW_CELL) / 2, vy + 60, Theme.MUTED);
		}
		int iy = vy + 10 + InvSnaps.height(PREVIEW_CELL) + 6;
		Ui.text(g, font, "Im Inventar (E): Box ziehen", vx, iy, Theme.MUTED);
		Ui.text(g, font, "= verschieben, < > wechseln,", vx, iy + 10, Theme.MUTED);
		Ui.text(g, font, "x = einklappen.", vx, iy + 20, Theme.MUTED);
		boolean rh = Ui.inside(mx, my, vx, iy + 34, 160, 12);
		Ui.text(g, font, "Box-Position zurücksetzen", vx, iy + 36, rh ? Theme.TEXT : Theme.accent());

		if (System.currentTimeMillis() < messageUntil) Ui.text(g, font, message, px + 14, py + ph - 10, Theme.GREEN);
		super.render(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean dbl) {
		double mx = e.x(), my = e.y();
		if (backHit(mx, my)) { onClose(); return true; }
		Config c = Config.get();
		if (Ui.inside(mx, my, saveX(), py + 50, 90, 18)) { doSave(); return true; }
		int vx = px + pw - 14 - InvSnaps.width(PREVIEW_CELL);
		int iy = py + 50 + 10 + InvSnaps.height(PREVIEW_CELL) + 6;
		if (Ui.inside(mx, my, vx, iy + 34, 160, 12)) {
			c.invBoxX = -1f; c.invBoxY = -1f;
			Config.save();
			flash("Box sitzt wieder oben rechts");
			return true;
		}
		if (Ui.inside(mx, my, px + 14, py + 74, lw(), 12)) {
			c.invInContainers = !c.invInContainers;
			Config.save();
			return true;
		}
		int lx = px + 14, ly = listY(), lh = listH(), w = lw();
		if (Ui.inside(mx, my, lx, ly, w, lh)) {
			int i = (int) ((my - ly + scroll) / ROW);
			if (i >= 0 && i < c.invSnaps.size()) {
				int ry = ly + i * ROW - (int) scroll;
				if (Ui.inside(mx, my, lx + w - 26, ry + 4, 18, 14)) {
					if (confirmDelete == i) {
						InvSnaps.delete(i);
						if (selected == i) selected = -1; else if (selected > i) selected--;
						confirmDelete = -1;
						flash("Gelöscht");
					} else {
						confirmDelete = i;
					}
					return true;
				}
				confirmDelete = -1;
				if (Ui.inside(mx, my, lx + w - 92, ry + 4, 62, 14)) {
					if (c.invShown == i) { c.invLastShown = i; c.invShown = -1; } else c.invShown = i;
					Config.save();
				}
				selected = i;
				return true;
			}
			confirmDelete = -1;
			return true;
		}
		return super.mouseClicked(e, dbl);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (name != null && name.isFocused() && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
			doSave();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll -= sy * ROW;
		return true;
	}
}
