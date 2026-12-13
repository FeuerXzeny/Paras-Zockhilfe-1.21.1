package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.DropGuard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
	@Shadow protected int leftPos;
	@Shadow protected int topPos;

	/** Blockiert Droppen per Q / Strg+Q und Klick ausserhalb des Fensters. */
	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$guard(Slot slot, int slotId, int button, ContainerInput type, CallbackInfo ci) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		if (type == ContainerInput.THROW && slot != null && slot.hasItem() && DropGuard.blocks(slot.getItem())) {
			DropGuard.notifyBlocked(slot.getItem());
			ci.cancel();
		} else if (slotId == -999 && DropGuard.blocks(self.getMenu().getCarried())) {
			DropGuard.notifyBlocked(self.getMenu().getCarried());
			ci.cancel();
		}
	}

	/** Zeichnet Schloss / Farbe auf geschuetzte Items im Inventar. */
	@Inject(method = "extractRenderState", at = @At("TAIL"), require = 0)
	private void paras$overlay(GuiGraphicsExtractor g, int mx, int my, float delta, CallbackInfo ci) {
		AbstractContainerScreen<?> self = (AbstractContainerScreen<?>) (Object) this;
		for (Slot s : self.getMenu().slots) {
			if (s.hasItem() && DropGuard.isProtected(s.getItem())) {
				DropGuard.drawIndicator(g, this.leftPos + s.x, this.topPos + s.y);
			}
		}
	}
}
