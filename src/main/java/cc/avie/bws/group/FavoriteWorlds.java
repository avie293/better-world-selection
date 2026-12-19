package cc.avie.bws.group;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import cc.avie.bws.BetterWorldSelection;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import net.fabricmc.loader.api.FabricLoader;

/**
 * Keeps the folder names of the favorite worlds in the config folder.
 */
public final class FavoriteWorlds {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve(BetterWorldSelection.MOD_ID).resolve("favorite_worlds.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	// Null until the file was read
	private static Set<String> worlds;

	private FavoriteWorlds() {
	}

	public static boolean contains(String levelId) {
		return getWorlds().contains(levelId);
	}

	public static void toggle(String levelId) {
		if (!getWorlds().remove(levelId)) {
			getWorlds().add(levelId);
		}
		save();
	}

	public static void remove(String levelId) {
		if (getWorlds().remove(levelId)) {
			save();
		}
	}

	private static Set<String> getWorlds() {
		if (worlds == null) {
			worlds = new TreeSet<>();
			if (Files.exists(FILE)) {
				try (Reader reader = Files.newBufferedReader(FILE)) {
					String[] saved = GSON.fromJson(reader, String[].class);
					if (saved != null) {
						for (String levelId : saved) {
							if (levelId != null) {
								worlds.add(levelId);
							}
						}
					}
				} catch (IOException | JsonParseException e) {
					BetterWorldSelection.LOGGER.error("Could not read {}", FILE, e);
				}
			}
		}
		return worlds;
	}

	private static void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(worlds));
		} catch (IOException e) {
			BetterWorldSelection.LOGGER.error("Could not save {}", FILE, e);
		}
	}
}
