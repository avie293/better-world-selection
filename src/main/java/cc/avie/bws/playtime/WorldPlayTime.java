package cc.avie.bws.playtime;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import cc.avie.bws.BetterWorldSelection;

import com.google.gson.JsonObject;

import net.minecraft.util.GsonHelper;
import net.minecraft.util.StrictJsonParser;
import net.minecraft.world.level.storage.LevelResource;

/**
 * Reads the play time of a world from the vanilla statistics of the player.
 */
public final class WorldPlayTime {
	private static final long TICKS_PER_SECOND = 20L;

	// Worlds that were not opened in a current version yet
	private static final String OLD_STATS_FOLDER = "stats";
	private static final String OLD_PLAY_TIME = "minecraft:play_one_minute";

	private WorldPlayTime() {
	}

	/**
	 * @return the play time in seconds, 0 if the player has not played in this world
	 */
	public static long read(Path world, UUID player) {
		String fileName = player + ".json";
		Path file = world.resolve(LevelResource.PLAYER_STATS_DIR.id()).resolve(fileName);
		if (!Files.isRegularFile(file)) {
			file = world.resolve(OLD_STATS_FOLDER).resolve(fileName);
			if (!Files.isRegularFile(file)) {
				return 0L;
			}
		}

		try (Reader reader = Files.newBufferedReader(file)) {
			JsonObject stats = GsonHelper.getAsJsonObject(StrictJsonParser.parse(reader).getAsJsonObject(), "stats", new JsonObject());
			JsonObject custom = GsonHelper.getAsJsonObject(stats, "minecraft:custom", new JsonObject());
			// Despite its name the old statistic counts ticks as well
			long ticks = GsonHelper.getAsLong(custom, "minecraft:play_time", GsonHelper.getAsLong(custom, OLD_PLAY_TIME, 0L));
			return ticks / TICKS_PER_SECOND;
		} catch (Exception e) {
			BetterWorldSelection.LOGGER.warn("Could not read the play time from {}", file, e);
			return 0L;
		}
	}
}
