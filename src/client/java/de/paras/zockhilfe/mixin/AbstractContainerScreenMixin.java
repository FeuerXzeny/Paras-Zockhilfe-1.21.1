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
	@Shadow protected int imageWidth;

	/** Zellgröße der Inventar-Screenshot-Box neben dem Inventar. */
	@Unique private static final int PARAS_CELL = 12;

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
		}
	}

	/** Klicks auf X / Pfeile der Screenshot-Box. Klicks in der Box gehen NICHT ans Inventar (kein Droppen). */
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
		}
		cir.setReturnValue(true);
	}

	@Unique
	private Config.InvSnapshot paras$shown() {
		Config c = Config.get();
		if (c.invShown < 0 || c.invShown >= c.invSnaps.size()) return null;
		if (!c.invInContainers && !((Object) this instanceof InventoryScreen)) return null;
		return c.invSnaps.get(c.invShown);
	}

	/** Links neben dem Inventar; wenn dort kein Platz ist, rechts daneben. */
	@Unique
	private int[] paras$pos() {
		int w = InvSnaps.width(PARAS_CELL);
		int screenW = ((AbstractContainerScreen<?>) (Object) this).width;
		int x = this.leftPos - w - 6;
		if (x < 2) x = this.leftPos + this.imageWidth + 6;
		if (x + w > screenW - 2) x = 2;
		return new int[]{x, this.topPos};
	}
}
