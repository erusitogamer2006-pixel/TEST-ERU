package tschipp.carryon.escape;

/**
 * The difficulty presets for the escape minigame.
 *
 * Want to tune the game? Change the numbers here:
 *  - beats:     how many beats the victim must hit in a row to break free
 *  - intervalMs: time between two beats reaching the heart (lower = faster)
 *  - travelMs:  how long a beat takes to slide from the edge to the heart (lower = faster)
 *  - windowMs:  how early/late you can press and still count as a hit (lower = harder)
 */
public enum EscapeDifficulty
{
	EASY("Easy", 0x55FF55, 4, 1000, 1400, 190),
	NORMAL("Normal", 0xFFFF55, 6, 800, 1100, 140),
	HARD("Hard", 0xFF5555, 8, 600, 850, 95);

	public final String displayName;
	public final int color;
	public final int beats;
	public final int intervalMs;
	public final int travelMs;
	public final int windowMs;

	EscapeDifficulty(String displayName, int color, int beats, int intervalMs, int travelMs, int windowMs)
	{
		this.displayName = displayName;
		this.color = color;
		this.beats = beats;
		this.intervalMs = intervalMs;
		this.travelMs = travelMs;
		this.windowMs = windowMs;
	}

	/** Extra wait before the first beat starts moving, so the victim can get ready. */
	public static final int LEAD_IN_MS = 600;

	/** Time from the start of the minigame until the first beat reaches the heart. */
	public int firstBeatMs()
	{
		return LEAD_IN_MS + travelMs;
	}

	/** Roughly how long a full minigame lasts, from start to the last beat. */
	public int totalMs()
	{
		return firstBeatMs() + (beats - 1) * intervalMs + windowMs;
	}

	public static EscapeDifficulty byId(int id)
	{
		EscapeDifficulty[] values = values();
		if (id < 0 || id >= values.length)
			return NORMAL;
		return values[id];
	}
}
