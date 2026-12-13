package de.paras.zockhilfe.ui;

import com.mojang.blaze3d.platform.InputConstants;
import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.ParasClient;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** Design + Tastenbelegung. Die Liste passt sich dem gewählten Menü-Stil an. */
public class SettingsScreen extends BaseScreen {
	private ControlList list;
	private boolean capturing;
	private boolean confirmReset;

	public SettingsScreen(net.minecraft.client.gui.screens.Screen parent) { super("Einstellungen", parent); }

	@Override protected int wantedWidth() { return 340; }
	@Override protected int wantedHeight() { return 250; }

	@Override
	protected void init() {
		layoutPanel();
		buildList();
	}

	private void buildList() {
		Config c = Config.get();
		list = new ControlList(this.font).bounds(px + 14, py + 46, pw - 28, ph - 58);
		list.add(ControlList.header("Design"))
			.add(ControlList.cycle("Menü-Stil", new String[]{"Standard", "Glas"}, () -> c.menuStyle, v -> { c.menuStyle = v; buildList(); }));
		if (c.menuStyle == 1) {
			list.add(ControlList.slider("Glas-Deckkraft", 8, 50, 2, () -> c.glassOpacity, v -> c.glassOpacity = (int) v, v -> (int) v + "%"))
				.add(ControlList.cycle("Glas-Farbton", Theme.GLASS_NAMES, () -> c.glassTint, v -> c.glassTint = v));
		} else {
			list.add(ControlList.cycle("Hintergrund", Theme.NAMES, () -> c.theme, v -> c.theme = v));
		}
		list.add(ControlList.toggle("Animierter Hintergrund", () -> c.animatedBackground, v -> c.animatedBackground = v))
			.add(ControlList.swatches("Akzentfarbe", Theme.ACCENTS, () -> c.accent, v -> c.accent = v, true))
			.add(ControlList.header("Steuerung"))
			.add(ControlList.button("", () -> capturing ? "Drücke eine Taste ... (ESC = abbrechen)"
					: "Menü-Taste: " + ParasClient.OPEN.getTranslatedKeyMessage().getString() + "  (klicken zum Ändern)",
					() -> capturing = true, false))
			.add(ControlList.header("Daten"))
			.add(ControlList.button("", () -> confirmReset ? "Wirklich alles zurücksetzen? Nochmal klicken" : "Alle Einstellungen zurücksetzen",
					() -> {
						if (!confirmReset) { confirmReset = true; return; }
						Config d = new Config();
						c.theme = d.theme; c.menuStyle = d.menuStyle; c.glassOpacity = d.glassOpacity; c.glassTint = d.glassTint;
						c.accent = d.accent; c.animatedBackground = d.animatedBackground;
						c.resetHitTweaks();
						c.dropGuard = d.dropGuard; c.protectedItems.clear(); c.indicatorMode = d.indicatorMode;
						c.indicatorColor = d.indicatorColor; c.indicatorOpacity = d.indicatorOpacity;
						c.altBypass = d.altBypass; c.showBlockMessage = d.showBlockMessage;
						Config.save(); confirmReset = false;
					}, true))
			.add(ControlList.info("Paras Zockhilfe v1.0 - Minecraft 1.21.11"));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		list.bounds(px + 14, py + 46, pw - 28, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "Einstellungen", "Design und Tastenbelegung");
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

	@Override protected boolean menuKeyCloses() { return !capturing; }

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (capturing) {
			capturing = false;
			if (event.key() != GLFW.GLFW_KEY_ESCAPE) {
				ParasClient.OPEN.setKey(InputConstants.Type.KEYSYM.getOrCreate(event.key()));
				net.minecraft.client.KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			return true;
		}
		return super.keyPressed(event);
	}
}
