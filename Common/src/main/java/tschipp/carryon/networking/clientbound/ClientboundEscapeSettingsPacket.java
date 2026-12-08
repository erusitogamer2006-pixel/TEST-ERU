package tschipp.carryon.networking.clientbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.escape.client.EscapeClient;
import tschipp.carryon.networking.PacketBase;

/**
 * Server -> player: tells the player whether they are the host,
 * and (for the host) which difficulty is currently selected.
 */
public class ClientboundEscapeSettingsPacket extends PacketBase
{
	boolean isHost;
	int difficultyId;

	public ClientboundEscapeSettingsPacket(FriendlyByteBuf buf)
	{
		this.isHost = buf.readBoolean();
		this.difficultyId = buf.readVarInt();
	}

	public ClientboundEscapeSettingsPacket(boolean isHost, int difficultyId)
	{
		this.isHost = isHost;
		this.difficultyId = difficultyId;
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeBoolean(isHost);
		buf.writeVarInt(difficultyId);
	}

	@Override
	public void handle(Player player)
	{
		EscapeClient.setSettings(isHost, difficultyId);
	}
}
