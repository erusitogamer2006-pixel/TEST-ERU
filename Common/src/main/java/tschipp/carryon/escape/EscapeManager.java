package tschipp.carryon.escape;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.Constants;
import tschipp.carryon.common.carry.CarryOnData.CarryType;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.networking.clientbound.ClientboundEscapeMinigamePacket;
import tschipp.carryon.networking.clientbound.ClientboundEscapeSettingsPacket;
import tschipp.carryon.networking.clientbound.ClientboundEscapeVignettePacket;
import tschipp.carryon.platform.Services;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Server side of the "Carry Escape" feature.
 *
 * How it works:
 *  1. The HOST carries another player.
 *  2. The carried player (the "victim") presses Shift. Instead of getting off,
 *     the heartbeat minigame starts on their screen, and both players get a pink vignette.
 *  3. Win (every beat hit)  -> the victim is dropped automatically.
 *     Lose (one miss)       -> the victim's Shift is locked; only the host can put them down.
 *  4. When anyone else carries a player, Carry On works like normal.
 */
public class EscapeManager
{
	/**
	 * Only turned on by loaders that have the minigame screen hooked up (Forge).
	 * While it is false, Carry On behaves exactly like the original mod.
	 */
	public static boolean enabled = false;

	private enum Phase
	{
		/** Victim is carried by the host but hasn't tried to escape yet. */
		WAITING,
		/** The minigame is running on the victim's screen. */
		MINIGAME,
		/** The victim failed. Only the host can put them down now. */
		LOCKED
	}

	private static class Session
	{
		final UUID host;
		Phase phase = Phase.WAITING;
		EscapeDifficulty difficulty = EscapeDifficulty.NORMAL;
		long startedMs;
		long lastLockedMessageMs;

		Session(UUID host)
		{
			this.host = host;
		}
	}

	/** Victim UUID -> their escape session. */
	private static final Map<UUID, Session> SESSIONS = new HashMap<>();

	// ---------------------------------------------------------------------
	// Who is the host?
	// ---------------------------------------------------------------------

	/**
	 * The host is the player who owns the world (the one who opened it to LAN).
	 * On a dedicated server there is no such player, so server operators count as the host.
	 */
	public static boolean isHost(ServerPlayer player)
	{
		MinecraftServer server = player.getServer();
		if (server == null)
			return false;

		if (server.isDedicatedServer())
			return player.hasPermissions(2);

		return server.isSingleplayerOwner(player.getGameProfile());
	}

	// ---------------------------------------------------------------------
	// Called from EscapePlayerMixin when a carried player presses Shift
	// ---------------------------------------------------------------------

	/**
	 * Returns true if the Shift-dismount should be blocked.
	 * Also starts the minigame the first time the victim presses Shift.
	 */
	public static boolean shouldBlockDismount(Player rider)
	{
		if (!enabled || !(rider instanceof ServerPlayer victim))
			return false;

		if (!(victim.getVehicle() instanceof ServerPlayer carrier))
			return false;

		if (!CarryOnDataManager.getCarryData(carrier).isCarrying(CarryType.PLAYER))
			return false;

		// Someone who isn't the host is carrying: normal Carry On, Shift works.
		if (!isHost(carrier))
			return false;

		Session session = SESSIONS.get(victim.getUUID());
		if (session == null || !session.host.equals(carrier.getUUID()))
		{
			session = new Session(carrier.getUUID());
			SESSIONS.put(victim.getUUID(), session);
		}

		switch (session.phase)
		{
			case WAITING -> startMinigame(victim, carrier, session);
			case LOCKED -> {
				long now = Util.getMillis();
				if (now - session.lastLockedMessageMs > 2000)
				{
					session.lastLockedMessageMs = now;
					victim.displayClientMessage(Component.literal("You can't escape! Only " + carrier.getGameProfile().getName() + " can put you down.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
				}
			}
			case MINIGAME -> {
				// Already playing, nothing to do.
			}
		}

		return true;
	}

	private static void startMinigame(ServerPlayer victim, ServerPlayer host, Session session)
	{
		session.phase = Phase.MINIGAME;
		session.startedMs = Util.getMillis();
		session.difficulty = EscapeSavedData.get(victim.getServer()).getDifficulty();

		Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_ESCAPE_MINIGAME, new ClientboundEscapeMinigamePacket(true, session.difficulty.ordinal()), victim);
		setVignette(victim, true);
		setVignette(host, true);

		host.displayClientMessage(Component.literal(victim.getGameProfile().getName() + " is struggling to break free!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
	}

	// ---------------------------------------------------------------------
	// Minigame result from the victim's client
	// ---------------------------------------------------------------------

	public static void onResult(ServerPlayer victim, boolean won)
	{
		Session session = SESSIONS.get(victim.getUUID());
		if (session == null || session.phase != Phase.MINIGAME)
			return;

		// Anti-cheat: a real game can't be finished faster than the beats arrive.
		long elapsed = Util.getMillis() - session.startedMs;
		long fastestPossible = (long) ((session.difficulty.firstBeatMs() + (session.difficulty.beats - 1) * session.difficulty.intervalMs - session.difficulty.windowMs) * 0.8);
		if (won && elapsed < fastestPossible)
			won = false;

		ServerPlayer host = victim.getServer().getPlayerList().getPlayer(session.host);
		finishMinigame(victim, host, session, won);
	}

	private static void finishMinigame(ServerPlayer victim, ServerPlayer host, Session session, boolean won)
	{
		setVignette(victim, false);
		if (host != null)
			setVignette(host, false);

		String victimName = victim.getGameProfile().getName();

		if (won)
		{
			SESSIONS.remove(victim.getUUID());
			// Same thing vanilla does when you press Shift to get off.
			victim.stopRiding();
			victim.setShiftKeyDown(false);

			victim.displayClientMessage(Component.literal("You broke free!").withStyle(ChatFormatting.GREEN), true);
			if (host != null)
				host.displayClientMessage(Component.literal(victimName + " broke free!").withStyle(ChatFormatting.RED), true);
		}
		else
		{
			session.phase = Phase.LOCKED;
			session.lastLockedMessageMs = Util.getMillis();

			String hostName = host != null ? host.getGameProfile().getName() : "the host";
			victim.displayClientMessage(Component.literal("You failed! Only " + hostName + " can put you down now.").withStyle(ChatFormatting.RED), true);
			if (host != null)
				host.displayClientMessage(Component.literal(victimName + " failed to escape!").withStyle(ChatFormatting.LIGHT_PURPLE), true);
		}
	}

	// ---------------------------------------------------------------------
	// Every server tick: clean up sessions and handle timeouts
	// ---------------------------------------------------------------------

	public static void tick(MinecraftServer server)
	{
		if (!enabled || SESSIONS.isEmpty())
			return;

		long now = Util.getMillis();
		Iterator<Map.Entry<UUID, Session>> it = SESSIONS.entrySet().iterator();
		while (it.hasNext())
		{
			Map.Entry<UUID, Session> entry = it.next();
			Session session = entry.getValue();
			ServerPlayer victim = server.getPlayerList().getPlayer(entry.getKey());
			ServerPlayer host = server.getPlayerList().getPlayer(session.host);

			boolean stillCarried = victim != null && host != null
					&& victim.getVehicle() == host
					&& CarryOnDataManager.getCarryData(host).isCarrying(CarryType.PLAYER);

			if (!stillCarried)
			{
				// The host put the victim down, someone left, died, etc.
				if (session.phase == Phase.MINIGAME)
				{
					if (victim != null)
					{
						setVignette(victim, false);
						Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_ESCAPE_MINIGAME, new ClientboundEscapeMinigamePacket(false, 0), victim);
					}
					if (host != null)
						setVignette(host, false);
				}
				it.remove();
				continue;
			}

			// The victim's game never reported back (lag, closed game...). Count it as a fail.
			if (session.phase == Phase.MINIGAME && now - session.startedMs > session.difficulty.totalMs() + 5000)
			{
				Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_ESCAPE_MINIGAME, new ClientboundEscapeMinigamePacket(false, 0), victim);
				finishMinigame(victim, host, session, false);
			}
		}
	}

	/** Called when the world/server stops, so old sessions don't leak into the next world. */
	public static void clear()
	{
		SESSIONS.clear();
	}

	// ---------------------------------------------------------------------
	// Settings
	// ---------------------------------------------------------------------

	/** Tell a player (when they join) whether they are the host and what the difficulty is. */
	public static void sendSettings(ServerPlayer player)
	{
		if (!enabled)
			return;

		EscapeDifficulty difficulty = EscapeSavedData.get(player.getServer()).getDifficulty();
		Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_ESCAPE_SETTINGS_SYNC, new ClientboundEscapeSettingsPacket(isHost(player), difficulty.ordinal()), player);
	}

	public static void onSetDifficulty(ServerPlayer player, int difficultyId)
	{
		// Only the host may change the settings.
		if (!isHost(player))
			return;

		EscapeSavedData.get(player.getServer()).setDifficulty(EscapeDifficulty.byId(difficultyId));
		sendSettings(player);
	}

	private static void setVignette(ServerPlayer player, boolean on)
	{
		Services.PLATFORM.sendPacketToPlayer(Constants.PACKET_ID_ESCAPE_VIGNETTE, new ClientboundEscapeVignettePacket(on), player);
	}
}
