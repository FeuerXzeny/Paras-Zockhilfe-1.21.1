package de.paras.zockhilfe.ui;

import com.mojang.blaze3d.platform.InputConstants;
import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.Hud;
import de.paras.zockhilfe.ParasClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.lwjgl.glfw.GLFW;

/** Einstellungen der Info-Anzeige (Combo, CPS, Totems, Totem-Pops). */
public class HudScreen extends BaseScreen {
	private ControlList list;
	private boolean capturing;

	public HudScreen(Screen parent) { super("HUD", parent); }

	@Override protected int wantedWidth() { return 360; }
	@Override protected int wantedHeight() { return 300; }

	@Override
	protected void init() {
		layoutPanel();
		Config c = Config.get();
		list = new ControlList(this.font);
		list.add(ControlList.header("Anzeige"))
			.add(ControlList.toggle("HUD aktiv", () -> c.hudEnabled, v -> c.hudEnabled = v))
			.add(ControlList.button("HUD mit der Maus verschieben", null, () -> this.minecraft.gui.setScreen(new HudEditScreen(this)), false))
			.add(ControlList.cycle("Schnell-Position", new String[]{"Oben links", "Oben rechts", "Unten links", "Unten rechts"},
					() -> (c.hudX > 0.5f ? 1 : 0) + (c.hudY > 0.5f ? 2 : 0),
					v -> { c.hudX = (v % 2 == 1) ? 1f : 0f; c.hudY = (v >= 2) ? 1f : 0f; }))
			.add(ControlList.slider("Größe", 0.6, 2.0, 0.1, () -> c.hudScale, v -> c.hudScale = (float) v, v -> String.format("%.1fx", v)))
			.add(ControlList.slider("Hintergrund-Deckkraft", 0, 100, 5, () -> c.hudBgOpacity, v -> c.hudBgOpacity = (int) v, v -> (int) v + "%"))
			.add(ControlList.header("Zeigen"))
			.add(ControlList.toggle("CPS (Klicks pro Sekunde)", () -> c.hudCps, v -> c.hudCps = v))
			.add(ControlList.toggle("Combo (Treffer in Folge)", () -> c.hudCombo, v -> c.hudCombo = v))
			.add(ControlList.toggle("Totems im Inventar", () -> c.hudTotems, v -> c.hudTotems = v))
			.add(ControlList.header("Totem an der Hotbar (zwischen Herzen und Hunger)"))
			.add(ControlList.toggle("Totem-Anzeige aktiv", () -> c.totemSlot, v -> c.totemSlot = v))
			.add(ControlList.cycle("Zahl steht", new String[]{"Unter dem Totem", "Über dem Totem", "Rechts vom Totem", "Links vom Totem"}, () -> c.totemSlotNum, v -> c.totemSlotNum = v))
			.add(ControlList.slider("Abstand Zahl zum Totem", 0, 12, 1, () -> c.totemSlotDist, v -> c.totemSlotDist = (int) v, v -> (int) v + " px"))
			.add(ControlList.slider("Position links/rechts", -60, 60, 1, () -> c.totemSlotX, v -> c.totemSlotX = (int) v, v -> String.format("%+d", (int) v)))
			.add(ControlList.slider("Position hoch/runter", -40, 40, 1, () -> c.totemSlotY, v -> c.totemSlotY = (int) v, v -> String.format("%+d", (int) v)))
			.add(ControlList.header("Totem-Pops"))
			.add(ControlList.slider("Zahl wird gelb ab", 1, 15, 1, () -> c.hudPopYellow, v -> { c.hudPopYellow = (int) v; if (c.hudPopRed < c.hudPopYellow) c.hudPopRed = c.hudPopYellow; }, v -> (int) v + " Pops"))
			.add(ControlList.slider("Zahl wird rot ab", 1, 20, 1, () -> c.hudPopRed, v -> c.hudPopRed = Math.max((int) v, c.hudPopYellow), v -> (int) v + " Pops"))
			.add(ControlList.toggle("Meine Pops in der Liste", () -> c.hudPops, v -> c.hudPops = v))
			.add(ControlList.toggle("Gegner-Pops hinter dem Namen", () -> c.hudPopsAtName, v -> c.hudPopsAtName = v))
			.add(ControlList.toggle("Gegner-Pops auch in der Liste", () -> c.hudPopsEnemies, v -> c.hudPopsEnemies = v))
			.add(ControlList.button("Pop-Zähler jetzt zurücksetzen", null, Hud::resetPops, true))
			.add(ControlList.button("", () -> capturing ? "Drücke eine Taste ... (ESC = abbrechen)"
					: "Reset-Taste: " + ParasClient.RESET_POPS.getTranslatedKeyMessage().getString() + "  (klicken zum Ändern)",
					() -> capturing = true, false))
			.add(ControlList.info("Combo springt auf 0, wenn du 3 Sekunden nicht triffst."));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		list.bounds(px + 14, py + 46, pw - 28, ph - 58);
		drawBackdrop(g);
		drawPanel(g);
		drawTitle(g, "HUD", "Combo, CPS, Totems und Totem-Pops");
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
				ParasClient.RESET_POPS.setKey(InputConstants.Type.KEYSYM.getOrCreate(event.key()));
				net.minecraft.client.KeyMapping.resetMapping();
				Minecraft.getInstance().options.save();
			}
			return true;
		}
		return super.keyPressed(event);
	}
}
