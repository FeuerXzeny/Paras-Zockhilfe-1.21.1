package de.paras.zockhilfe;

import com.mojang.blaze3d.platform.InputConstants;
import de.paras.zockhilfe.ui.MainMenuScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import org.lwjgl.glfw.GLFW;

public class ParasClient implements ClientModInitializer {
	public static final String MOD_ID = "paraszockhilfe";
	public static KeyMapping OPEN;
	public static KeyMapping RESET_POPS;

	@Override
	public void onInitializeClient() {
		Config.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		OPEN = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.paraszockhilfe.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
		RESET_POPS = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.paraszockhilfe.reset_pops", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		ClientTickEvents.START_CLIENT_TICK.register(DropGuard::startTick);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (OPEN.consumeClick()) {
				if (mc.gui.screen() == null && mc.player != null) mc.gui.setScreen(new MainMenuScreen());
			}
			while (RESET_POPS.consumeClick()) {
				Hud.resetPops();
				if (mc.player != null) mc.player.sendOverlayMessage(Component.literal("\u00a7bTotem-Pops zurückgesetzt"));
			}
			Shockwave.clientTick(mc);
			KillFx.clientTick(mc);
			Hud.clientTick(mc);
		});

		AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			Shockwave.onAttack(player, entity);
			Hud.onAttack(player, entity);
			KillFx.noteHit(player, entity);
			return InteractionResult.PASS;
		});

		LivingEntityRenderLayerRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
			if (entityRenderer instanceof AvatarRenderer) {
				helper.register(new CosmeticLayer((AvatarRenderer) entityRenderer));
			}
		});

		LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register(Shockwave::render);
		LevelRenderEvents.BEFORE_TRANSLUCENT_TERRAIN.register(KillFx::render);

		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(MOD_ID, "dropguard_hotbar"), DropGuard::drawHotbar);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(MOD_ID, "info_hud"), Hud::draw);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(MOD_ID, "totem_slot"), Hud::drawTotemSlot);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
				Identifier.fromNamespaceAndPath(MOD_ID, "kill_fx"), KillFx::drawHud);
	}
}
