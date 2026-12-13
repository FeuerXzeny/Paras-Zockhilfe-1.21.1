package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.ExternalMods;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** Einstellungen für FancyLoot (Aussehen von gedroppten Items). */
public class FancyLootScreen extends BaseScreen {
	private ControlList list;

	public FancyLootScreen(Screen parent) { super("FancyLoot", parent); }

	@Override protected int wantedWidth() { return 340; }
	@Override protected int wantedHeight() { return 190; }

	@Override
	protected void init() {
		layoutPanel();
		list = new ControlList(this.font);
		list.add(ControlList.header("Gedroppte Items"))
			.add(ControlList.toggle("FancyLoot aktiv", ExternalMods::flEnabled, ExternalMods::flSetEnabled))
			.add(ControlList.cycle("Darstellung", ExternalMods.FL_MODES, ExternalMods::flMode, ExternalMods::flSetMode))
			.add(ControlList.info("Ändert, wie Items auf dem Boden aussehen."))
			.add(ControlList.info("Wirkt sofort, keine Neustart nötig."));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		list.bounds(px + 14, py + 46, pw - 28, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "FancyLoot", "Aussehen von gedroppten Items");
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
