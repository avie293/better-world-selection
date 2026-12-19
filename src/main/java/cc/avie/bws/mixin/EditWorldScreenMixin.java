package cc.avie.bws.mixin;

import cc.avie.bws.gui.WorldDataPacks;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.LayoutElement;
import net.minecraft.client.gui.layouts.LinearLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.EditWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelStorageSource;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EditWorldScreen.class)
public abstract class EditWorldScreenMixin extends Screen {
	// Same sizes as the save and cancel buttons
	@Unique
	private static final int HALF_BUTTON_WIDTH = 98;

	@Unique
	private static final int HALF_BUTTON_GAP = 4;

	@Shadow
	@Final
	private LevelStorageSource.LevelStorageAccess levelAccess;

	private EditWorldScreenMixin(Component title) {
		super(title);
	}

	// Shares the row with the reset icon button (the sixth added element), another row would not fit on small screens
	@WrapOperation(
		method = "<init>",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/gui/layouts/LinearLayout;addChild(Lnet/minecraft/client/gui/layouts/LayoutElement;)Lnet/minecraft/client/gui/layouts/LayoutElement;",
			ordinal = 5
		)
	)
	private LayoutElement addDataPacksButton(LinearLayout layout, LayoutElement resetIconButton, Operation<LayoutElement> original) {
		((Button) resetIconButton).setWidth(HALF_BUTTON_WIDTH);

		LinearLayout row = LinearLayout.horizontal().spacing(HALF_BUTTON_GAP);
		row.addChild(resetIconButton);
		row.addChild(Button.builder(Component.translatable("selectWorld.dataPacks"),
				button -> WorldDataPacks.openScreen(this.minecraft, this, this.levelAccess)).width(HALF_BUTTON_WIDTH).build());
		original.call(layout, row);
		return resetIconButton;
	}
}
