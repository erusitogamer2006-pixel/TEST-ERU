package tschipp.carryon.networking.serverbound;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.escape.EscapeManager;
import tschipp.carryon.networking.PacketBase;

/**
 * Host -> server: "change the escape difficulty".
 * The server ignores it if the sender is not the host.
 */
public class ServerboundEscapeSettingsPacket extends PacketBase
{
	int difficultyId;

	public ServerboundEscapeSettingsPacket(FriendlyByteBuf buf)
	{
		this.difficultyId = buf.readVarInt();
	}

	public ServerboundEscapeSettingsPacket(int difficultyId)
	{
		this.difficultyId = difficultyId;
	}

	@Override
	public void toBytes(FriendlyByteBuf buf)
	{
		buf.writeVarInt(difficultyId);
	}

	@Override
	public void handle(Player player)
	{
		if (player instanceof ServerPlayer serverPlayer)
			EscapeManager.onSetDifficulty(serverPlayer, difficultyId);
	}
}
