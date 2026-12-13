package de.paras.zockhilfe.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import de.paras.zockhilfe.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blendet einzelne Rüstungsteile aus (eigene und/oder die der anderen). */
@Mixin(HumanoidArmorLayer.class)
public class ArmorHideMixin {
	@Inject(method = "renderArmorPiece", at = @At("HEAD"), cancellable = true, require = 0)
	private void paras$hide(PoseStack matrices, SubmitNodeCollector queue, ItemStack stack, EquipmentSlot slot,
							int light, HumanoidRenderState state, CallbackInfo ci) {
		Config c = Config.get();
		if (!c.armorHide) return;
		int idx = switch (slot) {
			case HEAD -> 0;
			case CHEST -> 1;
			case LEGS -> 2;
			case FEET -> 3;
			default -> -1;
		};
		if (idx < 0) return;
		Minecraft mc = Minecraft.getInstance();
		boolean self = false;
		if (mc.player != null) {
			double dx = state.x - mc.player.getX(), dy = state.y - mc.player.getY(), dz = state.z - mc.player.getZ();
			self = dx * dx + dy * dy + dz * dz < 0.6;
		}
		if (self ? c.armorSelf[idx] : c.armorOthers[idx]) ci.cancel();
	}
}
