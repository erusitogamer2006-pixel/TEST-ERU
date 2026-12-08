package tschipp.carryon.events;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import tschipp.carryon.Constants;
import tschipp.carryon.escape.client.EscapeClient;
import tschipp.carryon.escape.client.EscapeSettingsScreen;

/**
 * Client-side Forge hooks for the Carry Escape minigame.
 */
@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE, modid = Constants.MOD_ID, value = Dist.CLIENT)
public class EscapeClientEvents
{
	/** Adds the "Carry Escape..." button to the top-left of the pause menu, for the host only. */
	@SubscribeEvent
	public static void onScreenInit(ScreenEvent.Init.Post event)
	{
		if (event.getScreen() instanceof PauseScreen pauseScreen && EscapeClient.isHost())
		{
			event.addListener(Button.builder(Component.literal("Carry Escape..."), button -> Minecraft.getInstance().setScreen(new EscapeSettingsScreen(pauseScreen)))
					.bounds(5, 5, 100, 20)
					.build());
		}
	}

	@SubscribeEvent
	public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event)
	{
		EscapeClient.reset();
	}
}
