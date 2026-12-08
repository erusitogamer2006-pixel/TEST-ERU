package tschipp.carryon.networking.clientbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.escape.client.EscapeClient;
import tschipp.carryon.networking.PacketBase;

/**
 * Server -> carried player: open (or force-close) the escape minigame.
 */
public class ClientboundEscapeMinigamePacket extends PacketBase
{
	boolean start;
	int difficultyId;

	public ClientboundEscapeMinigamePacket(FriendlyByteBuf buf)
	{
		this.start = buf.readBoolean();
		this.difficultyId = buf.readVarInt();
	}

	public ClientboundEscapeMinigamePacket(boolean start, int difficultyId)
	{
		this.start = start;
		this.difficultyId = difficultyId;
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeBoolean(start);
		buf.writeVarInt(difficultyId);
	}

	@Override
	public void handle(Player player)
	{
		if (start)
			EscapeClient.openMinigame(difficultyId);
		else
			EscapeClient.closeMinigame();
	}
}
