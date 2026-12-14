package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.Config;
import de.paras.zockhilfe.DropGuard;
import de.paras.zockhilfe.InvSnaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;

	/** Zellgröße der Inventar-Screenshot-Box (klein, verschiebbar). */
	@Unique private static final int PARAS_CELL = 10;
	@Unique private static boolean paras$dragging;
	@Unique private static double paras$grabX, paras$grabY;
	@Unique private static boolean paras$logged;

	/** Blockiert Droppen per Q / Strg+Q und Klick ausserhalb des Fensters. */
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$guard(Slot slot, int slotId, int button, ClickType type, CallbackInfo ci) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (type == ClickType.THROW && slot != null && slot.hasItem() && DropGuard.blocks(slot.getItem())) {
			DropGuard.notifyBlocked(slot.getItem());
			ci.cancel();
		} else if (slotId == -999 && DropGuard.blocks(self.getMenu().getCarried())) {
			DropGuard.notifyBlocked(self.getMenu().getCarried());
			ci.cancel();
		}
	}

	/** Zeichnet Schloss / Farbe auf geschuetzte Items im Inventar und den Inventar-Screenshot daneben. */
	@Inject(method = "render", at = @At("TAIL"), require = 0)
	private void paras$overlay(GuiGraphics g, int mx, int my, float delta, CallbackInfo ci) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		for (Slot s : self.getMenu().slots) {
			if (s.hasItem() && DropGuard.isProtected(s.getItem())) {
				DropGuard.drawIndicator(g, this.leftPos + s.x, this.topPos + s.y);
			}
		}
		Config.InvSnapshot sn = paras$shown();
		if (sn != null) {
			int[] p = paras$pos();
			InvSnaps.draw(g, Minecraft.getInstance().font, sn, p[0], p[1], PARAS_CELL, true, mx, my);
			if (!paras$logged) {
				System.out.println("[Paras Zockhilfe] Inventar-Box wird gezeichnet bei " + p[0] + "," + p[1]);
				paras$logged = true;
			}
		}
	}

	/** Klicks auf X / Pfeile, Ziehen an der Titelleiste. Klicks in der Box gehen NICHT ans Inventar (kein Droppen). */
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$click(MouseButtonEvent e, boolean dbl, CallbackInfoReturnable<Boolean> cir) {
		Config.InvSnapshot sn = paras$shown();
		if (sn == null) return;
		int[] p = paras$pos();
		double mx = e.x(), my = e.y();
		if (mx < p[0] || my < p[1] || mx >= p[0] + InvSnaps.width(PARAS_CELL) || my >= p[1] + InvSnaps.height(PARAS_CELL)) return;
		Config c = Config.get();
		int n = c.invSnaps.size();
		if (InvSnaps.hitClose(mx, my, p[0], p[1], PARAS_CELL)) {
			c.invShown = -1;
			Config.save();
		} else if (InvSnaps.hitPrev(mx, my, p[0], p[1], PARAS_CELL)) {
			c.invShown = Math.floorMod(c.invShown - 1, n);
			Config.save();
		} else if (InvSnaps.hitNext(mx, my, p[0], p[1], PARAS_CELL)) {
			c.invShown = Math.floorMod(c.invShown + 1, n);
			Config.save();
		} else {
			// irgendwo sonst in der Box anfassen = verschieben
			paras$dragging = true;
			paras$grabX = mx - p[0];
			paras$grabY = my - p[1];
		}
		cir.setReturnValue(true);
	}

	@Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$drag(MouseButtonEvent e, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
		if (!paras$dragging) return;
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		int freeW = Math.max(1, self.width - InvSnaps.width(PARAS_CELL));
		int freeH = Math.max(1, self.height - InvSnaps.height(PARAS_CELL));
		Config c = Config.get();
		c.invBoxX = (float) Math.max(0, Math.min(1, (e.x() - paras$grabX) / freeW));
		c.invBoxY = (float) Math.max(0, Math.min(1, (e.y() - paras$grabY) / freeH));
		cir.setReturnValue(true);
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$release(MouseButtonEvent e, CallbackInfoReturnable<Boolean> cir) {
		if (!paras$dragging) return;
		paras$dragging = false;
		Config.save();
		cir.setReturnValue(true);
	}

	@Unique
	private Config.InvSnapshot paras$shown() {
		Config c = Config.get();
		if (c.invShown < 0 || c.invShown >= c.invSnaps.size()) return null;
		if (!c.invInContainers && !((Object) this instanceof InventoryScreen)) return null;
		return c.invSnaps.get(c.invShown);
	}

	/** Gespeicherte Position (Anteil des freien Platzes); Standard: oben rechts in der Ecke. */
	@Unique
	private int[] paras$pos() {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		int w = InvSnaps.width(PARAS_CELL), h = InvSnaps.height(PARAS_CELL);
		int freeW = Math.max(0, self.width - w), freeH = Math.max(0, self.height - h);
		Config c = Config.get();
		if (c.invBoxX < 0 || c.invBoxY < 0) return new int[]{Math.max(0, self.width - w - 4), 4};
		return new int[]{Math.round(c.invBoxX * freeW), Math.round(c.invBoxY * freeH)};
	}
}
