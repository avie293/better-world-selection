package cc.avie.bws.gui;

import java.net.UnknownHostException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.network.EventLoopGroupHolder;
import net.minecraft.util.Util;

/**
 * Asks servers outside of the server list for their status, vanilla only does this inside of the list.
 */
final class ServerPing {
	// Same size as in the server list
	static final int ICON_WIDTH = 10;
	static final int ICON_HEIGHT = 8;

	private static final int STATUS_COLOR = 0xFF808080;
	private static final int INCOMPATIBLE_COLOR = 0xFFFF5555;
	private static final int ERROR_COLOR = 0xFFFF0000;

	// Not the pool of Minecraft: threads in there can have the wrong class loader, for example if the HTTP client of Mod Menu
	// started them. Looking up an address on such a thread crashes the game.
	private static final ExecutorService THREAD_POOL = Executors.newCachedThreadPool(ServerPing::createThread);

	private ServerPing() {
	}

	private static Thread createThread(Runnable task) {
		Thread thread = new Thread(task, "Better World Selection Server Ping");
		thread.setDaemon(true);
		thread.setContextClassLoader(ServerPing.class.getClassLoader());
		return thread;
	}

	/**
	 * @return the server, its values get filled in later. Null if the address is not valid.
	 */
	static ServerData start(Minecraft minecraft, ServerStatusPinger pinger, String address) {
		if (address.isBlank() || !ServerAddress.isValidAddress(address)) {
			return null;
		}

		ServerData server = new ServerData("", address, ServerData.Type.OTHER);
		server.setState(ServerData.State.PINGING);
		// Looking up the address can take a while
		THREAD_POOL.execute(() -> ping(minecraft, pinger, server));
		return server;
	}

	private static void ping(Minecraft minecraft, ServerStatusPinger pinger, ServerData server) {
		try {
			pinger.pingServer(server, () -> {
			}, () -> {
				boolean compatible = server.protocol == SharedConstants.getCurrentVersion().protocolVersion();
				server.setState(compatible ? ServerData.State.SUCCESSFUL : ServerData.State.INCOMPATIBLE);
			}, EventLoopGroupHolder.remote(minecraft.options.useNativeTransport()));
		} catch (Exception e) {
			String reason = e instanceof UnknownHostException ? "cannot_resolve" : "cannot_connect";
			server.motd = Component.translatable("multiplayer.status." + reason).withColor(ERROR_COLOR);
			server.setState(ServerData.State.UNREACHABLE);
		}
	}

	/**
	 * @return the player count, or the version if it is a different one. Null if the server did not answer.
	 */
	static Component getStatus(ServerData server) {
		return server.state() == ServerData.State.INCOMPATIBLE ? server.version : server.status;
	}

	static int getStatusColor(ServerData server) {
		return server.state() == ServerData.State.INCOMPATIBLE ? INCOMPATIBLE_COLOR : STATUS_COLOR;
	}

	// Same icons and limits as in the server list
	static Identifier getIcon(ServerData server) {
		String name = switch (server.state()) {
			case INCOMPATIBLE -> "incompatible";
			case UNREACHABLE -> "unreachable";
			case SUCCESSFUL -> {
				if (server.ping < 150L) {
					yield "ping_5";
				} else if (server.ping < 300L) {
					yield "ping_4";
				} else if (server.ping < 600L) {
					yield "ping_3";
				} else if (server.ping < 1000L) {
					yield "ping_2";
				}
				yield "ping_1";
			}
			// Vanilla only empties the status if the server did not answer
			default -> server.status == CommonComponents.EMPTY ? "unreachable" : "pinging_" + getAnimationFrame();
		};
		return Identifier.withDefaultNamespace("server_list/" + name);
	}

	// Moves from 1 to 5 and back
	private static int getAnimationFrame() {
		int frame = (int) (Util.getMillis() / 100L % 8L);
		return (frame > 4 ? 8 - frame : frame) + 1;
	}
}
