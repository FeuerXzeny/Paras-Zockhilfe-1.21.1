package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Größe und Position der Items in der Ego-Perspektive, mit Vorschau. */
public class HandItemScreen extends BaseScreen {
	private ControlList list;

	public HandItemScreen(Screen parent) { super("Hand-Items", parent); }

	@Override protected int wantedWidth() { return 470; }
	@Override protected int wantedHeight() { return 270; }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Hand-Items"))
			.add(ControlList.toggle("Aktiv", () -> c.handEnabled, v -> c.handEnabled = v))
			.add(ControlList.slider("Größe", 0.3, 2.0, 0.05, () -> c.handScale, v -> c.handScale = (float) v, v -> String.format("%.2fx", v)))
			.add(ControlList.header("Position"))
			.add(ControlList.slider("Links  <->  Rechts (X)", -1, 1, 0.05, () -> c.handX, v -> c.handX = (float) v, v -> String.format("%+.2f", v)))
			.add(ControlList.slider("Unten  <->  Oben (Y)", -1, 1, 0.05, () -> c.handY, v -> c.handY = (float) v, v -> String.format("%+.2f", v)))
			.add(ControlList.slider("Hinten  <->  Vorne (Z)", -1, 1, 0.05, () -> c.handZ, v -> c.handZ = (float) v, v -> String.format("%+.2f", v)))
			.add(ControlList.button("Zurücksetzen", null, () -> {
				c.handScale = 1f; c.handX = 0f; c.handY = 0f; c.handZ = 0f; Config.save();
			}, true))
			.add(ControlList.info("Z: Plus = weiter weg vom Gesicht, Minus = näher dran."));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		int lw = pw - 28 - 190;
		list.bounds(px + 14, py + 46, lw, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Hand-Items", "Größe und Position in der Ego-Perspektive");
		drawBack(g, mx, my);
		list.render(g, mx, my);

		int vx = px + 14 + lw + 10, vy = py + 46, vw = 170;
		int bh = Math.min(ph - 58 - 14, 150);
		Ui.text(g, font, "VORSCHAU", vx, vy, Theme.accent());
		int bx = vx, by = vy + 12, bw = vw;
		Ui.framed(g, bx, by, bw, bh, 0xFF0C1018, Theme.accentA(120));
		Ui.gradient(g, bx + 1, by + 1, bx + bw - 1, by + bh * 2 / 3, 0xFF2B4C7E, 0xFF7FB2E5);
		g.fill(bx + 1, by + bh * 2 / 3, bx + bw - 1, by + bh - 1, 0xFF3F6B2E);
		g.fill(bx + bw / 2 - 1, by + bh / 2 - 4, bx + bw / 2 + 1, by + bh / 2 + 4, 0x88FFFFFF);
		g.fill(bx + bw / 2 - 4, by + bh / 2 - 1, bx + bw / 2 + 4, by + bh / 2 + 1, 0x88FFFFFF);

		Config c = Config.get();
		ItemStack stack = ItemStack.EMPTY;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) stack = mc.player.getMainHandItem();
		if (stack.isEmpty()) stack = new ItemStack(Items.DIAMOND_SWORD);

		float s = c.handEnabled ? c.handScale : 1f;
		float ox = c.handEnabled ? c.handX : 0f, oy = c.handEnabled ? c.handY : 0f, oz = c.handEnabled ? c.handZ : 0f;
		float depth = Math.max(0.3f, 1f - oz * 0.4f);
		float px0 = bx + bw * 0.78f + ox * 50f;
		float py0 = by + bh * 0.78f - oy * 50f;
		g.enableScissor(bx + 1, by + 1, bx + bw - 1, by + bh - 1);
		g.pose().pushMatrix();
		g.pose().translate(px0, py0);
		g.pose().scale(4f * s * depth);
		g.item(stack, -8, -8);
		g.pose().popMatrix();
		g.disableScissor();

		Ui.text(g, font, "Fadenkreuz = Mitte", bx, by + bh + 4, Theme.MUTED);
		if (!c.handEnabled) Ui.text(g, font, "Aus: Standardposition", bx, by + bh + 16, Theme.RED);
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
