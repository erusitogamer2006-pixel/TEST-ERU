package tschipp.carryon.networking.clientbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.escape.client.EscapeClient;
import tschipp.carryon.networking.PacketBase;

/**
 * Server -> host and carried player: fade the pink vignette in or out.
 */
public class ClientboundEscapeVignettePacket extends PacketBase
{
	boolean on;

	public ClientboundEscapeVignettePacket(FriendlyByteBuf buf)
	{
		this.on = buf.readBoolean();
	}

	public ClientboundEscapeVignettePacket(boolean on)
	{
		this.on = on;
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeBoolean(on);
	}

	@Override
	public void handle(Player player)
	{
		EscapeClient.setVignette(on);
	}
}
