package de.paras.zockhilfe.mixin;

import de.paras.zockhilfe.Hud;
import de.paras.zockhilfe.KillFx;
import de.paras.zockhilfe.Shockwave;
import net.minecraft.world.entity.Entity;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Erkennt Totem-Pops (Entity-Event 35) fuer die Shockwave. */
@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
	@ModifyVariable(method = "handleEntityEvent", at = @At("HEAD"), argsOnly = true, require = 0)
	private ClientboundEntityEventPacket paras$totem(ClientboundEntityEventPacket packet) {
		Minecraft mc = Minecraft.getInstance();
		if (packet != null && mc.level != null && mc.isSameThread() && packet.getEventId() == 3) {
			KillFx.onDeath(packet.getEntity(mc.level));
		}
		if (packet != null && mc.level != null && mc.isSameThread() && packet.getEventId() == 35) {
			Entity popped = packet.getEntity(mc.level);
			Shockwave.onTotemPop(popped);
			Hud.onTotemPop(popped);
		}
		return packet;
	}
}
