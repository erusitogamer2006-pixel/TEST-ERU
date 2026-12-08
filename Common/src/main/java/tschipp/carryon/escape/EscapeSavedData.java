package tschipp.carryon.escape;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Stores the escape difficulty inside the world save,
 * so the host's choice is remembered next time the world is opened.
 * (Saved in the world folder as data/carryon_escape.dat)
 */
public class EscapeSavedData extends SavedData
{
	private static final String NAME = "carryon_escape";

	private EscapeDifficulty difficulty = EscapeDifficulty.NORMAL;

	public static EscapeSavedData get(MinecraftServer server)
	{
		return server.overworld().getDataStorage().computeIfAbsent(EscapeSavedData::load, EscapeSavedData::new, NAME);
	}

	public static EscapeSavedData load(CompoundTag tag)
	{
		EscapeSavedData data = new EscapeSavedData();
		data.difficulty = EscapeDifficulty.byId(tag.getInt("difficulty"));
		return data;
	}

	@Override
	public CompoundTag save(CompoundTag tag)
	{
		tag.putInt("difficulty", difficulty.ordinal());
		return tag;
	}

	public EscapeDifficulty getDifficulty()
	{
		return difficulty;
	}

	public void setDifficulty(EscapeDifficulty difficulty)
	{
		this.difficulty = difficulty;
		this.setDirty();
	}
}
