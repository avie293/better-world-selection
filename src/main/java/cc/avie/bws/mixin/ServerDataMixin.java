package cc.avie.bws.mixin;

import cc.avie.bws.group.GroupedServer;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.CompoundTag;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerData.class)
public abstract class ServerDataMixin implements GroupedServer {
	@Unique
	private static final String FAVORITE_KEY = "bws_favorite";

	@Unique
	private static final String INCOMPATIBLE_KEY = "bws_incompatible";

	@Unique
	private boolean favorite;

	@Unique
	private boolean incompatible;

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag saveGroup(CompoundTag tag) {
		if (this.favorite) {
			tag.putBoolean(FAVORITE_KEY, true);
		}
		if (this.incompatible) {
			tag.putBoolean(INCOMPATIBLE_KEY, true);
		}
		return tag;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private static ServerData loadGroup(ServerData server, CompoundTag tag) {
		GroupedServer grouped = (GroupedServer) server;
		grouped.bws$setFavorite(tag.getBooleanOr(FAVORITE_KEY, false));
		grouped.bws$setIncompatible(tag.getBooleanOr(INCOMPATIBLE_KEY, false));
		return server;
	}

	@Override
	public boolean bws$isFavorite() {
		return this.favorite;
	}

	@Override
	public void bws$setFavorite(boolean favorite) {
		this.favorite = favorite;
	}

	@Override
	public boolean bws$isIncompatible() {
		return this.incompatible;
	}

	@Override
	public void bws$setIncompatible(boolean incompatible) {
		this.incompatible = incompatible;
	}
}
