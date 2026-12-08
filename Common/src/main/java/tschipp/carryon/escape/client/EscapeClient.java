package tschipp.carryon.escape.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import tschipp.carryon.escape.EscapeDifficulty;

/**
 * Client side of the "Carry Escape" feature:
 * remembers if we are the host, opens/closes the minigame and draws the pink vignette.
 */
public class EscapeClient
{
	private static final ResourceLocation VIGNETTE = new ResourceLocation("textures/misc/vignette.png");

	/** How fast the vignette fades in and out (higher = faster). */
	private static final float FADE_SPEED = 3.0f;

	private static boolean isHost = false;
	private static EscapeDifficulty difficulty = EscapeDifficulty.NORMAL;

	private static boolean vignetteOn = false;
	private static float vignetteAlpha = 0f;
	private static long lastFrameMs = 0;

	// ------------------------------------------------------------------
	// Settings
	// ------------------------------------------------------------------

	public static void setSettings(boolean host, int difficultyId)
	{
		isHost = host;
		difficulty = EscapeDifficulty.byId(difficultyId);
	}

	public static boolean isHost()
	{
		return isHost;
	}

	public static EscapeDifficulty getDifficulty()
	{
		return difficulty;
	}

	/** Called when we leave a world. */
	public static void reset()
	{
		isHost = false;
		difficulty = EscapeDifficulty.NORMAL;
		vignetteOn = false;
		vignetteAlpha = 0f;
	}

	// ------------------------------------------------------------------
	// Minigame
	// ------------------------------------------------------------------

	public static void openMinigame(int difficultyId)
	{
		Minecraft.getInstance().setScreen(new EscapeMinigameScreen(EscapeDifficulty.byId(difficultyId)));
	}

	public static void closeMinigame()
	{
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen instanceof EscapeMinigameScreen)
			mc.setScreen(null);
	}

	// ------------------------------------------------------------------
	// Pink vignette
	// ------------------------------------------------------------------

	public static void setVignette(boolean on)
	{
		vignetteOn = on;
	}

	public static void renderVignette(GuiGraphics guiGraphics, int width, int height)
	{
		// Fade the vignette smoothly towards on/off
		long now = Util.getMillis();
		float delta = lastFrameMs == 0 ? 0f : Math.min(0.1f, (now - lastFrameMs) / 1000f);
		lastFrameMs = now;

		float target = vignetteOn ? 1f : 0f;
		if (vignetteAlpha < target)
			vignetteAlpha = Math.min(target, vignetteAlpha + delta * FADE_SPEED);
		else if (vignetteAlpha > target)
			vignetteAlpha = Math.max(target, vignetteAlpha - delta * FADE_SPEED);

		if (vignetteAlpha <= 0.01f)
			return;

		// Pulse a little, like a heartbeat
		float pulse = 0.8f + 0.2f * (float) Math.sin(now / 160.0);
		float a = vignetteAlpha * pulse;

		RenderSystem.disableDepthTest();
		RenderSystem.depthMask(false);
		RenderSystem.enableBlend();

		// Pass 1: tint the screen edges pink (removes green and some blue near the edges)
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		RenderSystem.setShaderColor(0.0f, 0.85f * a, 0.45f * a, 1.0f);
		guiGraphics.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);

		// Pass 2: add a soft pink glow, so it also shows up at night
		RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
		RenderSystem.setShaderColor(0.55f * a, 0.12f * a, 0.32f * a, 1.0f);
		guiGraphics.blit(VIGNETTE, 0, 0, -90, 0.0F, 0.0F, width, height, width, height);

		// Put everything back the way Minecraft expects it
		RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.depthMask(true);
		RenderSystem.enableDepthTest();
	}
}
