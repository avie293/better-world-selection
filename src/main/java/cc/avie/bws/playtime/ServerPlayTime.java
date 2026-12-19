package cc.avie.bws.playtime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import cc.avie.bws.BetterWorldSelection;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.util.Util;

/**
 * Measures the time on every server and keeps it in the server_time.dat in the game folder.
 */
public final class ServerPlayTime {
	private static final String FILE_NAME = "server_time.dat";
	private static final String SERVERS_KEY = "servers";

	// So a crash only loses the last minute
	private static final long SAVE_INTERVAL = 60_000L;

	// Address of the server -> milliseconds, null until the file was read
	private static Map<String, Long> times;

	// Time of the last measured tick, -1 while not on a server
	private static long lastTick = -1L;
	private static long lastSave;
	private static boolean changed;

	private ServerPlayTime() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(ServerPlayTime::tick);
		ClientLifecycleEvents.CLIENT_STOPPING.register(ServerPlayTime::save);
	}

	/**
	 * @return the play time in seconds, 0 if the server was not played on yet
	 */
	public static long get(Minecraft minecraft, String address) {
		return getTimes(minecraft).getOrDefault(toKey(address), 0L) / 1000L;
	}

	private static void tick(Minecraft minecraft) {
		ServerData server = minecraft.getCurrentServer();
		// LAN worlds use another port every time and the address of a Realm is not fixed either
		boolean playing = minecraft.player != null && server != null && !minecraft.hasSingleplayerServer() && !server.isLan() && !server.isRealm();
		if (!playing) {
			if (lastTick != -1L) {
				lastTick = -1L;
				save(minecraft);
			}
			return;
		}

		long now = Util.getMillis();
		if (lastTick == -1L) {
			lastSave = now;
		} else if (now > lastTick) {
			getTimes(minecraft).merge(toKey(server.ip), now - lastTick, Long::sum);
			changed = true;
		}
		lastTick = now;

		if (now - lastSave >= SAVE_INTERVAL) {
			lastSave = now;
			save(minecraft);
		}
	}

	// The same server can be written in different ways, with or without the default port for example
	private static String toKey(String address) {
		ServerAddress parsed = ServerAddress.parseString(address);
		return parsed.getHost().toLowerCase(Locale.ROOT) + ":" + parsed.getPort();
	}

	private static Map<String, Long> getTimes(Minecraft minecraft) {
		if (times == null) {
			times = new HashMap<>();
			Path file = getFile(minecraft);
			if (Files.exists(file)) {
				try {
					CompoundTag servers = NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()).getCompoundOrEmpty(SERVERS_KEY);
					for (String address : servers.keySet()) {
						times.put(address, servers.getLongOr(address, 0L));
					}
				} catch (IOException e) {
					BetterWorldSelection.LOGGER.error("Could not read {}", file, e);
				}
			}
		}
		return times;
	}

	private static void save(Minecraft minecraft) {
		if (!changed) {
			return;
		}

		CompoundTag servers = new CompoundTag();
		times.forEach(servers::putLong);
		CompoundTag root = new CompoundTag();
		root.put(SERVERS_KEY, servers);

		// Same way as vanilla saves the server list, the old file stays as a backup
		Path file = getFile(minecraft);
		try {
			Path newFile = Files.createTempFile(file.getParent(), "server_time", ".dat");
			NbtIo.writeCompressed(root, newFile);
			Util.safeReplaceFile(file, newFile, file.resolveSibling(FILE_NAME + "_old"));
			changed = false;
		} catch (IOException e) {
			BetterWorldSelection.LOGGER.error("Could not save {}", file, e);
		}
	}

	private static Path getFile(Minecraft minecraft) {
		return minecraft.gameDirectory.toPath().toAbsolutePath().resolve(FILE_NAME);
	}
}
