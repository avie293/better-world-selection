package cc.avie.bws.compat.essential.mixin;

import java.net.InetSocketAddress;

import cc.avie.bws.compat.essential.EssentialServers;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.ServerConnectionDetails;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Only does something if Essential is installed
@Mixin(ServerStatusPinger.class)
public class EssentialServerPingMixin {
	// Essential reads the address from this message and pings it from its own servers. Since 26.4 vanilla sends the resolved
	// address there, which is only a placeholder (127.0.0.1) for the worlds of friends. They were shown as unreachable.
	@WrapOperation(
		method = "pingServer",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/resolver/ServerAddress;createConnectionDetails(Ljava/net/InetSocketAddress;)Lnet/minecraft/network/ServerConnectionDetails;")
	)
	private ServerConnectionDetails sendOriginalAddress(ServerAddress address, InetSocketAddress resolved, Operation<ServerConnectionDetails> original, @Local(argsOnly = true) ServerData server) {
		if (EssentialServers.isPingedByEssential(server, address.getHost())) {
			return new ServerConnectionDetails(address.getHost(), address.getPort(), address.getProperties());
		}
		return original.call(address, resolved);
	}
}
