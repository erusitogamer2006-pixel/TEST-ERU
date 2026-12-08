package tschipp.carryon.escape.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import tschipp.carryon.Constants;
import tschipp.carryon.escape.EscapeDifficulty;
import tschipp.carryon.networking.serverbound.ServerboundEscapeResultPacket;
import tschipp.carryon.platform.Services;

import java.util.Random;

/**
 * The heartbeat minigame.
 *
 * Beats slide in from the left or the right towards the heart in the middle.
 * When a beat reaches the heart, press the key for the side it came from:
 *   LEFT  = A (your "strafe left" key), Left Arrow or Left Click
 *   RIGHT = D (your "strafe right" key), Right Arrow or Right Click
 * Hit every beat to break free. One miss (too early, too late or wrong side) and you fail.
 */
public class EscapeMinigameScreen extends Screen
{
	private enum Side { LEFT, RIGHT }

	private static final int LEFT_COLOR = 0xFFFF66CC;   // pink
	private static final int RIGHT_COLOR = 0xFFFF4444;  // red

	// Vanilla sounds used by the minigame (change the names to use other sounds)
	private static final SoundEvent SOUND_HEARTBEAT = SoundEvent.createVariableRangeEvent(new ResourceLocation("entity.warden.heartbeat"));
	private static final SoundEvent SOUND_HIT = SoundEvent.createVariableRangeEvent(new ResourceLocation("entity.experience_orb.pickup"));
	private static final SoundEvent SOUND_WIN = SoundEvent.createVariableRangeEvent(new ResourceLocation("entity.player.levelup"));
	private static final SoundEvent SOUND_FAIL = SoundEvent.createVariableRangeEvent(new ResourceLocation("item.shield.break"));

	/** How long the "ESCAPED!" / "FAILED!" text stays before the screen closes. */
	private static final int RESULT_SHOW_MS = 900;

	private final EscapeDifficulty difficulty;
	private final Side[] sides;

	private long startMs = -1;
	private int nextBeat = 0;      // the next beat that has to be hit
	private int nextSound = 0;     // the next beat that should play its heartbeat sound
	private long lastHitMs = 0;

	private Boolean won = null;    // null while still playing
	private long resultMs = 0;

	public EscapeMinigameScreen(EscapeDifficulty difficulty)
	{
		super(Component.literal("Break free!"));
		this.difficulty = difficulty;

		Random random = new Random();
		this.sides = new Side[difficulty.beats];
		for (int i = 0; i < sides.length; i++)
			sides[i] = random.nextBoolean() ? Side.LEFT : Side.RIGHT;
	}

	@Override
	protected void init()
	{
		// init() also runs when the window is resized, so only set the start time once.
		if (startMs < 0)
			startMs = Util.getMillis();
	}

	/** The moment beat number i reaches the heart. */
	private long beatTime(int i)
	{
		return startMs + difficulty.firstBeatMs() + (long) i * difficulty.intervalMs;
	}

	// ------------------------------------------------------------------
	// Game logic
	// ------------------------------------------------------------------

	private void updateGame(long now)
	{
		if (won != null)
			return;

		// Heartbeat sound every time a beat reaches the heart
		while (nextSound < difficulty.beats && now >= beatTime(nextSound))
		{
			playSound(SOUND_HEARTBEAT, 1.0f, 1.0f);
			nextSound++;
		}

		// Too late: the beat went past the heart without being hit
		if (nextBeat < difficulty.beats && now > beatTime(nextBeat) + difficulty.windowMs)
			finish(false);
	}

	private void press(Side side)
	{
		if (won != null || nextBeat >= difficulty.beats)
			return;

		long now = Util.getMillis();
		long target = beatTime(nextBeat);

		// Ignore nervous presses while the next beat is still far away (in the outer half of the bar).
		if (now < target - difficulty.travelMs / 2)
			return;

		boolean inTime = Math.abs(now - target) <= difficulty.windowMs;
		if (inTime && sides[nextBeat] == side)
		{
			nextBeat++;
			lastHitMs = now;
			playSound(SOUND_HIT, 0.8f + 0.1f * nextBeat, 0.6f);

			if (nextBeat >= difficulty.beats)
				finish(true);
		}
		else
		{
			finish(false);
		}
	}

	private void finish(boolean success)
	{
		if (won != null)
			return;

		won = success;
		resultMs = Util.getMillis();

		if (success)
			playSound(SOUND_WIN, 1.2f, 0.7f);
		else
			playSound(SOUND_FAIL, 0.6f, 1.0f);

		Services.PLATFORM.sendPacketToServer(Constants.PACKET_ID_ESCAPE_RESULT, new ServerboundEscapeResultPacket(success));
	}

	@Override
	public void tick()
	{
		// Close the screen a moment after showing the result
		if (won != null && Util.getMillis() - resultMs > RESULT_SHOW_MS && this.minecraft != null)
			this.minecraft.setScreen(null);
	}

	private static void playSound(SoundEvent sound, float pitch, float volume)
	{
		Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
	}

	// ------------------------------------------------------------------
	// Input
	// ------------------------------------------------------------------

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers)
	{
		Minecraft mc = Minecraft.getInstance();
		if (keyCode == InputConstants.KEY_LEFT || mc.options.keyLeft.matches(keyCode, scanCode))
		{
			press(Side.LEFT);
			return true;
		}
		if (keyCode == InputConstants.KEY_RIGHT || mc.options.keyRight.matches(keyCode, scanCode))
		{
			press(Side.RIGHT);
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean mouseClicked(double mouseX, double mouseY, int button)
	{
		if (button == 0)
		{
			press(Side.LEFT);
			return true;
		}
		if (button == 1)
		{
			press(Side.RIGHT);
			return true;
		}
		return super.mouseClicked(mouseX, mouseY, button);
	}

	/** You can't just press Escape to skip the minigame. */
	@Override
	public boolean shouldCloseOnEsc()
	{
		return false;
	}

	/** Never pause the game, the host keeps walking while you struggle. */
	@Override
	public boolean isPauseScreen()
	{
		return false;
	}

	// ------------------------------------------------------------------
	// Drawing
	// ------------------------------------------------------------------

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		long now = Util.getMillis();
		updateGame(now);

		// No dark background on purpose: you still see the world (and the pink vignette).
		int cx = this.width / 2;
		int cy = this.height / 2 + 45;
		int half = Math.min(120, this.width / 2 - 30);

		// Panel
		g.fill(cx - half - 14, cy - 38, cx + half + 14, cy + 34, 0xB0200010);

		// Title + progress
		g.drawCenteredString(this.font, "BREAK FREE!", cx, cy - 32, 0xFF77BB);
		g.drawCenteredString(this.font, nextBeat + " / " + difficulty.beats, cx, cy - 20, 0xFFFFFF);

		// The bar
		g.fill(cx - half, cy - 1, cx + half, cy + 1, 0xFF6B2F4F);

		// Hit zone in the middle (its width matches how forgiving the timing is)
		int zone = Math.max(3, Math.round(half * difficulty.windowMs / (float) difficulty.travelMs));
		g.fill(cx - zone, cy - 9, cx + zone, cy + 9, 0x55FF66AA);

		// The beats
		if (won == null)
		{
			for (int i = nextBeat; i < difficulty.beats; i++)
			{
				long timeLeft = beatTime(i) - now;
				float progress = 1f - timeLeft / (float) difficulty.travelMs; // 0 = at the edge, 1 = at the heart
				if (progress < 0f)
					continue; // not visible yet

				int offset = Math.round((1f - progress) * half);
				boolean left = sides[i] == Side.LEFT;
				int x = left ? cx - offset : cx + offset;
				int color = left ? LEFT_COLOR : RIGHT_COLOR;
				g.fill(x - 4, cy - 4, x + 4, cy + 4, color);
			}
		}

		// The heart in the middle, it pumps with every beat and flashes white on a hit
		long sinceBeat = nextSound > 0 ? now - beatTime(nextSound - 1) : 9999;
		float scale = 1.6f + (sinceBeat < 150 ? 0.6f * (1f - sinceBeat / 150f) : 0f);
		int heartColor = now - lastHitMs < 120 ? 0xFFFFFF : 0xFF3377;
		g.pose().pushPose();
		g.pose().translate(cx, cy, 0);
		g.pose().scale(scale, scale, 1f);
		g.drawCenteredString(this.font, "❤", 0, -4, heartColor);
		g.pose().popPose();

		// Controls
		g.drawString(this.font, "◀ A / Left Click", cx - half, cy + 18, LEFT_COLOR);
		String rightText = "D / Right Click ▶";
		g.drawString(this.font, rightText, cx + half - this.font.width(rightText), cy + 18, RIGHT_COLOR);

		// Result
		if (won != null)
		{
			String text = won ? "ESCAPED!" : "FAILED!";
			int color = won ? 0x55FF55 : 0xFF5555;
			g.pose().pushPose();
			g.pose().translate(cx, cy - 60, 0);
			g.pose().scale(2.5f, 2.5f, 1f);
			g.drawCenteredString(this.font, text, 0, 0, color);
			g.pose().popPose();
		}

		super.render(g, mouseX, mouseY, partialTick);
	}
}
