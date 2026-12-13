package de.paras.zockhilfe;

import de.paras.zockhilfe.ui.Ui;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Info-Anzeige: Combo, CPS, Totems und Totem-Pops. Position, Größe und Hintergrund einstellbar. */
public final class Hud {
	private static final ArrayDeque<Long> CLICKS = new ArrayDeque<>();
	private static ItemStack totemStack;

	/** Erst beim ersten Zeichnen erzeugen: beim Klassenladen sind die Item-Daten in 26.2 noch nicht gebunden. */
	private static ItemStack totem() {
		if (totemStack == null) totemStack = new ItemStack(Items.TOTEM_OF_UNDYING);
		return totemStack;
	}
	private static final Map<UUID, Integer> POPS = new HashMap<>();
	private static final Map<UUID, String> NAMES = new HashMap<>();
	private static Object lastLevel;
	private static boolean wasDown;
	private static int combo;
	private static int tick;
	private static int lastHit;

	/** Vom Verschiebe-Bildschirm benutzt: zeigt die Anzeige auch wenn sie aus ist, mit Beispieldaten. */
	public static boolean preview;
	/** Letzte gezeichnete Position/Größe in Bildschirm-Pixeln. */
	public static int boxX, boxY, boxW, boxH;

	private Hud() {}

	// ------------------------------------------------------------ Zählen

	public static void onTotemPop(Entity e) {
		if (!(e instanceof Player p)) return;
		Minecraft mc = Minecraft.getInstance();
		UUID id = p.getUUID();
		POPS.merge(id, 1, Integer::sum);
		NAMES.put(id, p == mc.player ? "Du" : p.getName().getString());
	}

	public static void resetPops() {
		POPS.clear();
		NAMES.clear();
	}

	/** Roter Zusatz " [2]" hinter dem Namen anderer Spieler, sonst null. */
	public static Component popSuffix(Player p) {
		Config c = Config.get();
		Minecraft mc = Minecraft.getInstance();
		if (!c.hudPopsAtName || p == null || p == mc.player) return null;
		Integer n = POPS.get(p.getUUID());
		if (n == null || n <= 0) return null;
		ChatFormatting col = n >= c.hudPopRed ? ChatFormatting.RED : (n >= c.hudPopYellow ? ChatFormatting.YELLOW : ChatFormatting.GREEN);
		return Component.literal(" [" + n + "]").withStyle(col);
	}

	public static void clientTick(Minecraft mc) {
		tick++;
		if (mc.level != lastLevel) {
			resetPops();
			lastLevel = mc.level;
		}
		if (mc.player == null) return;
		long window = mc.getWindow().handle();
		boolean down = mc.gui.screen() == null && GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
		if (down && !wasDown) CLICKS.addLast(System.currentTimeMillis());
		wasDown = down;
		if (combo > 0 && tick - lastHit > 60) combo = 0;
	}

	public static void onAttack(Player player, Entity target) {
		if (player != Minecraft.getInstance().player) return;
		if (!(target instanceof LivingEntity)) return;
		combo++;
		lastHit = tick;
	}

	private static int cps() {
		long now = System.currentTimeMillis();
		while (!CLICKS.isEmpty() && now - CLICKS.peekFirst() > 1000) CLICKS.pollFirst();
		return CLICKS.size();
	}

	private static int totems(Minecraft mc) {
		int n = 0;
		for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
		}
		return n;
	}

	// ------------------------------------------------------------ Zeichnen

	public static void draw(GuiGraphicsExtractor g, DeltaTracker tracker) {
		Config c = Config.get();
		Minecraft mc = Minecraft.getInstance();
		boolean pv = preview;
		if (!pv && (!c.hudEnabled || mc.player == null || mc.gui.hud.isHidden())) return;
		Font font = mc.font;

		boolean showCps = c.hudCps || pv, showCombo = c.hudCombo || pv, showTotems = c.hudTotems || pv;
		int rows = (showCps ? 1 : 0) + (showCombo ? 1 : 0) + (showTotems ? 1 : 0);

		List<String[]> pops = new ArrayList<>();
		if (pv) {
			pops.add(new String[]{"Du", "2"});
			if (c.hudPopsEnemies) pops.add(new String[]{"Gegner", "1"});
		} else if (c.hudPops || c.hudPopsEnemies) {
			List<Map.Entry<UUID, Integer>> es = new ArrayList<>(POPS.entrySet());
			es.sort((a, b) -> b.getValue() - a.getValue());
			for (Map.Entry<UUID, Integer> e : es) {
				boolean self = mc.player != null && e.getKey().equals(mc.player.getUUID());
				if (self && !c.hudPops) continue;
				if (!self && !c.hudPopsEnemies) continue;
				pops.add(new String[]{NAMES.getOrDefault(e.getKey(), "?"), String.valueOf(e.getValue())});
				if (pops.size() >= 5) break;
			}
		}
		if (rows == 0 && pops.isEmpty()) return;

		int rowH = 16;
		int bw = pops.isEmpty() ? 62 : 112;
		int bh = rows * rowH + 4 + (pops.isEmpty() ? 0 : 14 + pops.size() * 12);
		float sc = Math.max(0.3f, c.hudScale);
		int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
		int x = (int) (Math.max(0f, Math.min(1f, c.hudX)) * Math.max(0, sw - bw * sc));
		int y = (int) (Math.max(0f, Math.min(1f, c.hudY)) * Math.max(0, sh - bh * sc));
		boxX = x; boxY = y; boxW = (int) (bw * sc); boxH = (int) (bh * sc);

		g.pose().pushMatrix();
		g.pose().translate((float) x, (float) y);
		g.pose().scale(sc);

		int alpha = Math.max(0, Math.min(255, c.hudBgOpacity * 255 / 100));
		if (alpha > 0) Ui.round(g, 0, 0, bw, bh, alpha << 24);
		int ry = 4;
		if (showCps) {
			Ui.text(g, font, "CPS", 6, ry + 1, 0xFFCBD5E1);
			Ui.right(g, font, String.valueOf(pv ? 8 : cps()), bw - 6, ry + 1, Theme.accent());
			ry += rowH;
		}
		if (showCombo) {
			Ui.text(g, font, "Combo", 6, ry + 1, 0xFFCBD5E1);
			Ui.right(g, font, String.valueOf(pv ? 3 : combo), bw - 6, ry + 1, Theme.accent());
			ry += rowH;
		}
		if (showTotems) {
			g.item(totem(), 4, ry - 3);
			int n = pv ? 4 : totems(mc);
			Ui.right(g, font, "x" + n, bw - 6, ry + 1, n == 0 ? Theme.RED : Theme.accent());
			ry += rowH;
		}
		if (!pops.isEmpty()) {
			Ui.text(g, font, "Totem-Pops", 6, ry, 0xFFCBD5E1);
			ry += 14;
			for (String[] p : pops) {
				String name = p[0].length() > 12 ? p[0].substring(0, 12) : p[0];
				Ui.text(g, font, name, 6, ry, 0xFFFFFFFF);
				int pn = 0;
				try { pn = Integer.parseInt(p[1]); } catch (NumberFormatException ignored) {}
				int pc = pn >= c.hudPopRed ? Theme.RED : (pn >= c.hudPopYellow ? 0xFFFACC15 : Theme.GREEN);
				Ui.right(g, font, p[1], bw - 6, ry, pc);
				ry += 12;
			}
		}
		g.pose().popMatrix();
	}

	/** Eigene Totem-Anzahl mit Icon direkt ueber der Hotbar, zwischen Herzen und Hunger. */
	public static void drawTotemSlot(GuiGraphicsExtractor g, DeltaTracker tracker) {
		Config c = Config.get();
		Minecraft mc = Minecraft.getInstance();
		if (!c.totemSlot || mc.player == null || mc.gui.hud.isHidden()) return;
		Font font = mc.font;
		int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
		int ix = w / 2 - 8 + c.totemSlotX, iy = h - 41 + c.totemSlotY;
		int n = totems(mc);
		String text = String.valueOf(n);
		int tw = font.width(text), d = c.totemSlotDist;
		int tx, ty;
		switch (c.totemSlotNum) {
			case 1 -> { tx = ix + 8 - tw / 2; ty = iy - 9 - d; }
			case 2 -> { tx = ix + 16 + d; ty = iy + 4; }
			case 3 -> { tx = ix - d - tw; ty = iy + 4; }
			default -> { tx = ix + 8 - tw / 2; ty = iy + 16 + d; }
		}
		g.item(totem(), ix, iy);
		Ui.text(g, font, text, tx, ty, n == 0 ? Theme.RED : 0xFFFFFFFF);
	}
}
