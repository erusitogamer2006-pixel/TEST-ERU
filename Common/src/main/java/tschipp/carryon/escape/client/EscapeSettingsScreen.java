package tschipp.carryon.escape.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import tschipp.carryon.Constants;
import tschipp.carryon.escape.EscapeDifficulty;
import tschipp.carryon.networking.serverbound.ServerboundEscapeSettingsPacket;
import tschipp.carryon.platform.Services;

/**
 * Settings screen for the escape minigame. Opened from the pause menu (Esc).
 * Only the host sees the button for it, and the server ignores changes from anyone else.
 */
public class EscapeSettingsScreen extends Screen
{
	private final Screen parent;
	private EscapeDifficulty selected;

	public EscapeSettingsScreen(Screen parent)
	{
		super(Component.literal("Carry Escape Settings"));
		this.parent = parent;
		this.selected = EscapeClient.getDifficulty();
	}

	@Override
	protected void init()
	{
		int cx = this.width / 2;
		int top = this.height / 4;

		this.addRenderableWidget(CycleButton.<EscapeDifficulty>builder(d -> Component.literal(d.displayName).withStyle(s -> s.withColor(d.color)))
				.withValues(EscapeDifficulty.values())
				.withInitialValue(selected)
				.create(cx - 100, top + 30, 200, 20, Component.literal("Difficulty"), (button, value) -> selected = value));

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> this.onClose())
				.bounds(cx - 100, top + 130, 200, 20)
				.build());
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick)
	{
		this.renderBackground(g);
		int cx = this.width / 2;
		int top = this.height / 4;

		g.drawCenteredString(this.font, this.title, cx, top, 0xFFFFFF);
		g.drawCenteredString(this.font, "Only you (the host) can see and change this.", cx, top + 14, 0xAAAAAA);

		// Explain what the selected difficulty means
		int y = top + 62;
		g.drawCenteredString(this.font, "Beats to hit: " + selected.beats, cx, y, 0xDDDDDD);
		g.drawCenteredString(this.font, "Beat speed: " + speedLabel(selected), cx, y + 12, 0xDDDDDD);
		g.drawCenteredString(this.font, "Timing window: ±" + selected.windowMs + " ms", cx, y + 24, 0xDDDDDD);
		g.drawCenteredString(this.font, "Players you carry press Shift to start it.", cx, y + 44, 0x999999);

		super.render(g, mouseX, mouseY, partialTick);
	}

	private static String speedLabel(EscapeDifficulty d)
	{
		return switch (d)
		{
			case EASY -> "Slow";
			case NORMAL -> "Medium";
			case HARD -> "Fast";
		};
	}

	@Override
	public void onClose()
	{
		// Only send the change if something actually changed
		if (selected != EscapeClient.getDifficulty())
			Services.PLATFORM.sendPacketToServer(Constants.PACKET_ID_ESCAPE_SET_SETTINGS, new ServerboundEscapeSettingsPacket(selected.ordinal()));

		if (this.minecraft != null)
			this.minecraft.setScreen(parent);
	}
}
