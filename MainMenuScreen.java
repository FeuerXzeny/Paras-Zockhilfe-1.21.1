package de.paras.zockhilfe.ui;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.ExternalMods;
import de.paras.zockhilfe.ParasClient;
import de.paras.zockhilfe.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/** Hauptmenü: Kästchen (Standard oder Glas-Stil), scrollbar, Einstellungs-Leiste unten rechts. */
public class MainMenuScreen extends BaseScreen {
	private static final int CW = 116, GAP = 10;

	private static int CH() { return glass() ? 88 : 62; }

	/** set == null: kein AN/AUS, Kasten hat nur "Öffnen". avail == false: Mod nicht installiert. */
	private record Card(String title, String desc, ItemStack icon, BooleanSupplier avail, BooleanSupplier on,
						Consumer<Boolean> set, Function<Screen, Screen> open) {}

	private final List<Card> cards = new ArrayList<>();
	private double scroll;

	public MainMenuScreen() {
		super("Paras Zockhilfe", null);
		Config c = Config.get();
		BooleanSupplier yes = () -> true;
		cards.add(new Card("Drop Guard", "Items sperren", new ItemStack(Items.SHIELD), yes,
				() -> c.dropGuard, v -> c.dropGuard = v, p -> new DropGuardScreen(this)));
		cards.add(new Card("Hit Tweaks", "Shockwave + Funken", new ItemStack(Items.DIAMOND_SWORD), yes,
				() -> c.hitTweaks, v -> c.hitTweaks = v, p -> new HitTweaksScreen(this)));
		cards.add(new Card("Kill-Effekte", "Blitz, K.O., Feuerwerk", new ItemStack(Items.BLAZE_ROD), yes,
				() -> c.kill.enabled, v -> c.kill.enabled = v, p -> new KillScreen(this)));
		cards.add(new Card("Hand-Items", "Größe + Position", new ItemStack(Items.IRON_PICKAXE), yes,
				() -> c.handEnabled, v -> c.handEnabled = v, p -> new HandItemScreen(this)));
		cards.add(new Card("HUD", "Combo, Totems, Pops", new ItemStack(Items.CLOCK), yes,
				() -> c.hudEnabled, v -> c.hudEnabled = v, p -> new HudScreen(this)));
		cards.add(new Card("Cosmetics", "Mützen, Krone, Halo", new ItemStack(Items.GOLDEN_HELMET), yes,
				() -> de.paras.zockhilfe.Cosmetics.any(c), v -> {
					if (!v) for (int i = 0; i < de.paras.zockhilfe.Cosmetics.NAMES.length; i++) de.paras.zockhilfe.Cosmetics.set(c, i, false);
					else de.paras.zockhilfe.Cosmetics.set(c, 0, true);
				}, p -> new CosmeticsScreen(this)));
		cards.add(new Card("Rüstung", "Teile ausblenden", new ItemStack(Items.NETHERITE_CHESTPLATE), yes,
				() -> c.armorHide, v -> c.armorHide = v, p -> new ArmorScreen(this)));
		cards.add(new Card("Totem-Pop", "Animation Größe", new ItemStack(Items.TOTEM_OF_UNDYING), yes,
				() -> c.totemEnabled, v -> c.totemEnabled = v, p -> new TotemScreen(this)));
		cards.add(new Card("Boden-Items", "Größe am Boden", new ItemStack(Items.HOPPER), yes,
				() -> c.groundEnabled, v -> c.groundEnabled = v, p -> new GroundItemsScreen(this)));
		cards.add(new Card("FancyLoot", "Look von Drops", new ItemStack(Items.AMETHYST_SHARD), ExternalMods::flAvailable,
				ExternalMods::flEnabled, ExternalMods::flSetEnabled, p -> new FancyLootScreen(this)));
		cards.add(new Card("SkyLyrics", "Spotify-Lyrics in 3D", new ItemStack(Items.NOTE_BLOCK), ExternalMods::skyAvailable,
				ExternalMods::skyEnabled, ExternalMods::skySetEnabled, p -> ExternalMods.skyScreen()));
	}

	@Override protected int wantedWidth() { return 28 + 3 * CW + 2 * GAP; }
	@Override protected int wantedHeight() { return 250; }

	private int gx() { return px + 14; }
	private int gy() { return py + 54; }
	private int gw() { return pw - 28; }
	private int gh() { return ph - 54 - 34; }
	private int cols() { return Math.max(1, (gw() + GAP) / (CW + GAP)); }
	private int rows() { return (cards.size() + cols() - 1) / cols(); }
	private int contentH() { return rows() * (CH() + GAP) - GAP; }

	private int cardX(int i) {
		int cols = cols();
		int total = cols * CW + (cols - 1) * GAP;
		return gx() + (gw() - total) / 2 + (i % cols) * (CW + GAP);
	}
	private int cardY(int i) { return gy() + (i / cols()) * (CH() + GAP) - (int) scroll; }

	private void bar(GuiGraphicsExtractor g, Card c, int x, int y, boolean light) {
		int cx = x + CW / 2;
		if (!c.avail.getAsBoolean()) {
			Ui.center(g, font, "nicht installiert", cx, y, Theme.RED);
		} else if (c.set == null) {
			Ui.center(g, font, "Öffnen", cx, y, light ? 0xFFFFFFFF : Theme.accent());
		} else {
			boolean on = c.on.getAsBoolean();
			Ui.right(g, font, "AN", cx - 7, y, on ? Theme.GREEN : (light ? 0xFF6B8F7A : 0xFF2F5C43));
			Ui.center(g, font, "/", cx, y, Theme.MUTED);
			Ui.text(g, font, "AUS", cx + 7, y, on ? (light ? 0xFFA38080 : 0xFF6B3535) : Theme.RED);
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
		layoutPanel();
		scroll = Math.max(0, Math.min(Math.max(0, contentH() - gh()), scroll));
		drawBackdrop(g);
		drawPanel(g);
		Ui.center(g, font, "\u00a7lParas Zockhilfe", this.width / 2, py + 14, Theme.accent());
		g.fill(px + 12, py + 44, px + pw - 12, py + 45, Theme.accentA(80));

		g.enableScissor(gx(), gy(), gx() + gw(), gy() + gh());
		boolean inGrid = Ui.inside(mx, my, gx(), gy(), gw(), gh());
		for (int i = 0; i < cards.size(); i++) {
			Card c = cards.get(i);
			int x = cardX(i), y = cardY(i);
			if (y + CH() < gy() || y > gy() + gh()) continue;
			boolean hov = inGrid && Ui.inside(mx, my, x, y, CW, CH());
			if (glass()) {
				int a = Math.min(255, Config.get().glassOpacity * 255 / 100);
				Ui.round(g, x, y, CW, CH(), Ui.argb(Theme.glassRgb(), hov ? a + 36 : a));
				g.pose().pushMatrix();
				g.pose().translate(x + CW / 2f - 16, y + 8);
				g.pose().scale(2f);
				g.item(c.icon, 0, 0);
				g.pose().popMatrix();
				Ui.center(g, font, "\u00a7l" + c.title, x + CW / 2, y + 44, 0xFFFFFFFF);
				Ui.center(g, font, c.desc, x + CW / 2, y + 57, 0xFFE2E8F0);
				bar(g, c, x, y + CH() - 14, true);
			} else {
				Ui.round(g, x - 1, y - 1, CW + 2, CH() + 2, hov ? Theme.accent() : Theme.accentA(70));
				Ui.round(g, x, y, CW, CH(), Theme.card());
				Ui.text(g, font, "\u00a7l" + c.title, x + 8, y + 8, Theme.TEXT);
				Ui.text(g, font, c.desc, x + 8, y + 22, Theme.MUTED);
				g.fill(x + 5, y + CH() - 21, x + CW - 5, y + CH() - 20, Theme.accentA(90));
				bar(g, c, x, y + CH() - 14, false);
			}
		}
		g.disableScissor();

		if (contentH() > gh()) {
			int bh = Math.max(16, gh() * gh() / contentH());
			int by = gy() + (int) ((gh() - bh) * (scroll / (contentH() - gh())));
			g.fill(px + pw - 10, gy(), px + pw - 8, gy() + gh(), 0x30FFFFFF);
			g.fill(px + pw - 10, by, px + pw - 8, by + bh, Theme.accentA(200));
		}

		int sx = px + pw - 92, sy = py + ph - 26;
		boolean sh = Ui.inside(mx, my, sx, sy, 84, 18);
		Ui.framed(g, sx, sy, 84, 18, sh ? Theme.accentA(90) : 0xFF0B0F1A, Theme.accentA(160));
		Ui.center(g, font, "Einstellungen", sx + 42, sy + 5, Theme.TEXT);
		super.extractRenderState(g, mx, my, delta);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean dbl) {
		double mx = event.x(), my = event.y();
		int sx = px + pw - 92, sy = py + ph - 26;
		if (Ui.inside(mx, my, sx, sy, 84, 18)) {
			this.minecraft.gui.setScreen(new SettingsScreen(this));
			return true;
		}
		if (Ui.inside(mx, my, gx(), gy(), gw(), gh())) {
			for (int i = 0; i < cards.size(); i++) {
				int x = cardX(i), y = cardY(i);
				if (!Ui.inside(mx, my, x, y, CW, CH())) continue;
				Card c = cards.get(i);
				if (!c.avail.getAsBoolean()) return true;
				if (c.set != null && my >= y + CH() - 20) {
					c.set.accept(!c.on.getAsBoolean());
					Config.save();
				} else {
					Screen s = c.open.apply(this);
					if (s != null) this.minecraft.gui.setScreen(s);
				}
				return true;
			}
		}
		return super.mouseClicked(event, dbl);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sx, double sy) {
		scroll -= sy * 16;
		return true;
	}
}
