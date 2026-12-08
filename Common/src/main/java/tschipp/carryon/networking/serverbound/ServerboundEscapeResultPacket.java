package tschipp.carryon.networking.serverbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.escape.EscapeManager;
import tschipp.carryon.networking.PacketBase;

/**
 * Carried player -> server: "I finished the minigame, here is the result".
 * The server double-checks it before letting anyone go.
 */
public class ServerboundEscapeResultPacket extends PacketBase
{
	boolean won;

	public ServerboundEscapeResultPacket(FriendlyByteBuf buf)
	{
		this.won = buf.readBoolean();
	}

	public ServerboundEscapeResultPacket(boolean won)
	{
		this.won = won;
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeBoolean(won);
	}

	@Override
	public void handle(Player player)
	{
		if (player instanceof ServerPlayer serverPlayer)
			EscapeManager.onResult(serverPlayer, won);
	}
}
