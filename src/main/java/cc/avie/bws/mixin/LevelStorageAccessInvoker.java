package cc.avie.bws.mixin;

import java.io.IOException;
import java.util.function.Consumer;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LevelStorageSource.LevelStorageAccess.class)
public interface LevelStorageAccessInvoker {
	// Vanilla uses this to rename worlds, it changes the level.dat without touching anything else in it
	@Invoker("modifyLevelDataWithoutDatafix")
	void bws$modifyLevelData(Consumer<CompoundTag> modifier) throws IOException;
}
