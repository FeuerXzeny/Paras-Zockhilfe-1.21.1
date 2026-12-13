package de.paras.zockhilfe;

import de.paras.zockhilfe.ui.Ui;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Logik des Drop Guard: welche Items sind geschuetzt, Anzeige und Blockieren. */
public final class DropGuard {
	private DropGuard() {}

	public static String id(Item item) {
		return BuiltInRegistries.ITEM.getKey(item).toString();
	}

	public static boolean isProtected(ItemStack stack) {
		Config c = Config.get();
		return c.dropGuard && !stack.isEmpty() && c.protectedItems.contains(id(stack.getItem()));
	}

	public static boolean altDown() {
		long w = Minecraft.getInstance().getWindow().handle();
		return GLFW.glfwGetKey(w, GLFW.GLFW_KEY_LEFT_ALT) == GLFW.GLFW_PRESS
				|| GLFW.glfwGetKey(w, GLFW.GLFW_KEY_RIGHT_ALT) == GLFW.GLFW_PRESS;
	}

	/** true = Drop darf NICHT passieren. */
	public static boolean blocks(ItemStack stack) {
		if (!isProtected(stack)) return false;
		if (Config.get().altBypass && altDown()) return false;
		return true;
	}

	public static void notifyBlocked(ItemStack stack) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !Config.get().showBlockMessage) return;
		mc.player.sendOverlayMessage(
				Component.literal("\u00a7bDrop Guard\u00a77 hat das Droppen von \u00a7f" + stack.getHoverName().getString()
						+ "\u00a77 verhindert" + (Config.get().altBypass ? " (ALT halten zum Droppen)" : "")));
	}

	/** Verhindert das Droppen per Q-Taste im Spiel (ohne offenes Menue). */
	public static void startTick(Minecraft mc) {
		if (mc.player == null || mc.gui.screen() != null) return;
		ItemStack held = mc.player.getMainHandItem();
		if (blocks(held)) {
			boolean any = false;
			while (mc.options.keyDrop.consumeClick()) any = true;
			if (any) notifyBlocked(held);
		}
	}

	/** Zeichnet die Markierung eines geschuetzten Items an Position x,y (16x16 Slot). */
	public static void drawIndicator(GuiGraphicsExtractor g, int x, int y) {
		Config c = Config.get();
		if (c.indicatorMode == 0) {
			g.fill(x, y, x + 16, y + 16, Ui.argb(c.indicatorColor, c.indicatorOpacity * 255 / 100));
		} else if (c.indicatorMode == 1) {
			Ui.lock(g, x, y);
		}
	}

	public static void drawHotbar(GuiGraphicsExtractor g, net.minecraft.client.DeltaTracker tracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || !Config.get().dropGuard) return;
		int w = mc.getWindow().getGuiScaledWidth();
		int h = mc.getWindow().getGuiScaledHeight();
		for (int i = 0; i < 9; i++) {
			ItemStack s = mc.player.getInventory().getItem(i);
			if (isProtected(s)) drawIndicator(g, w / 2 - 90 + i * 20 + 2, h - 16 - 3);
		}
	}
}
