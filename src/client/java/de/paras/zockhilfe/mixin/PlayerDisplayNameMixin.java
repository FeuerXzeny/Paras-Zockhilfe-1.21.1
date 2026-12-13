package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.Hud;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Haengt die Totem-Pops hinter den Namen anderer Spieler. */
@Mixin(Player.class)
public class PlayerDisplayNameMixin {
	@Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true, require = 0)
	private void paras$pops(CallbackInfoReturnable<Component> cir) {
		Component suffix = Hud.popSuffix((Player) (Object) this);
		if (suffix != null && cir.getReturnValue() != null) {
			cir.setReturnValue(Component.empty().append(cir.getReturnValue()).append(suffix));
		}
	}
}
