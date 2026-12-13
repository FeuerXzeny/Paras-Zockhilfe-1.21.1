package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Rüstungsteile ausblenden, getrennt für dich und für andere. */
public class ArmorScreen extends BaseScreen {
	private static final String[] PARTS = {"Helm", "Brustplatte", "Hose", "Schuhe"};
	private ControlList list;

	public ArmorScreen(Screen parent) { super("Rüstung", parent); }

	@Override protected int wantedWidth() { return 360; }
	@Override protected int wantedHeight() { return 290; }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Rüstung ausblenden"))
			.add(ControlList.toggle("Ausblenden aktiv", () -> c.armorHide, v -> c.armorHide = v))
			.add(ControlList.header("Meine Rüstung"));
		for (int i = 0; i < 4; i++) {
			final int idx = i;
			list.add(ControlList.toggle(PARTS[i] + " verstecken", () -> c.armorSelf[idx], v -> c.armorSelf[idx] = v));
		}
		list.add(ControlList.header("Rüstung anderer Spieler"));
		for (int i = 0; i < 4; i++) {
			final int idx = i;
			list.add(ControlList.toggle(PARTS[i] + " verstecken", () -> c.armorOthers[idx], v -> c.armorOthers[idx] = v));
		}
		list.add(ControlList.info("Nur deine Ansicht: Der Schutz bleibt, es wird nur nicht gezeichnet."));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		list.bounds(px + 14, py + 46, pw - 28, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Rüstung", "Teile deiner und fremder Rüstung ausblenden");
		drawBack(g, mx, my);
		list.render(g, mx, my);
		super.extractRenderState(g, mx, my, delta);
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
