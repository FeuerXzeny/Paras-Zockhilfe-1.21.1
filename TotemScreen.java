package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Größe der Totem-Pop-Animation, mit Vorschau. */
public class TotemScreen extends BaseScreen {
	private ControlList list;
	private final ItemStack totem = new ItemStack(Items.TOTEM_OF_UNDYING);

	public TotemScreen(Screen parent) { super("Totem-Pop", parent); }

	@Override protected int wantedWidth() { return 440; }
	@Override protected int wantedHeight() { return 220; }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Totem-Pop Animation"))
			.add(ControlList.toggle("Eigene Größe aktiv", () -> c.totemEnabled, v -> c.totemEnabled = v))
			.add(ControlList.slider("Größe", 0.2, 3.0, 0.05, () -> c.totemScale, v -> c.totemScale = (float) v, v -> String.format("%.2fx", v)))
			.add(ControlList.button("Zurücksetzen", null, () -> { c.totemScale = 1f; Config.save(); }, true))
			.add(ControlList.info("Gilt für die Animation, wenn dein Totem platzt."));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 170;
		list.bounds(px + 14, py + 46, lw, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Totem-Pop", "Größe der Animation");
		drawBack(g, mx, my);
		list.render(g, mx, my);

		int bx = px + 14 + lw + 10, by = py + 58, bw = 150, bh = Math.min(ph - 80, 130);
		Ui.text(g, font, "VORSCHAU", bx, py + 46, Theme.accent());
		Ui.framed(g, bx, by, bw, bh, 0xFF0C1018, Theme.accentA(120));
		Config c = Config.get();
		float s = c.totemEnabled ? c.totemScale : 1f;
		g.enableScissor(bx + 1, by + 1, bx + bw - 1, by + bh - 1);
		g.pose().pushMatrix();
		g.pose().translate(bx + bw / 2f, by + bh / 2f);
		g.pose().scale(3f * s);
		g.item(totem, -8, -8);
		g.pose().popMatrix();
		g.disableScissor();
		Ui.text(g, font, c.totemEnabled ? String.format("%.2fx", s) : "Aus: Standardgröße", bx, by + bh + 4, c.totemEnabled ? Theme.MUTED : Theme.RED);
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
