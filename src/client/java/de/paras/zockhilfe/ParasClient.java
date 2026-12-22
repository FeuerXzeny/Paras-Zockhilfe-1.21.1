package de.paras.zockhilfe;

import com.mojang.blaze3d.platform.InputConstants;
import de.paras.zockhilfe.ui.MainMenuScreen;
import de.paras.zockhilfe.update.UpdateScreen;
import de.paras.zockhilfe.update.Updater;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.network.chat.Component;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.TitleScreen;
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
		OPEN = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.paraszockhilfe.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_M, category));
		RESET_POPS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.paraszockhilfe.reset_pops", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, category));

		InvBox.register();
		InvSummary.register();
		ClientTickEvents.START_CLIENT_TICK.register(DropGuard::startTick);
		ClientLifecycleEvents.CLIENT_STARTED.register(mc -> Updater.checkAsync(false));
		ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> Updater.installOnExit());
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (Updater.showPrompt && mc.screen instanceof TitleScreen title) {
				Updater.showPrompt = false;
				mc.setScreen(new UpdateScreen(title));
			}
			while (OPEN.consumeClick()) {
				if (mc.screen == null && mc.player != null) mc.setScreen(new MainMenuScreen());
			}
			while (RESET_POPS.consumeClick()) {
				Hud.resetPops();
				if (mc.player != null) mc.player.displayClientMessage(Component.literal("\u00a7bTotem-Pops zurückgesetzt"), true);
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

		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
			if (entityRenderer instanceof AvatarRenderer) {
				helper.register(new CosmeticLayer((AvatarRenderer) entityRenderer));
			}
		});

		WorldRenderEvents.BEFORE_TRANSLUCENT.register(Shockwave::render);
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(KillFx::render);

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
