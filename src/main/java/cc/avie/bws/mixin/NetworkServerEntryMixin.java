package cc.avie.bws.mixin;

import cc.avie.bws.gui.MenuButton;
import cc.avie.bws.gui.ServerMenuHolder;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.input.MouseButtonEvent;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// LAN worlds
@Mixin(ServerSelectionList.NetworkServerEntry.class)
public abstract class NetworkServerEntryMixin extends ServerSelectionList.Entry {
	@Shadow
	@Final
	private JoinMultiplayerScreen screen;

	@Inject(method = "extractContent", at = @At("RETURN"))
	private void drawMenuButton(GuiGraphicsExtractor graphics, boolean hovered, CallbackInfo ci) {
		MenuButton.draw(graphics, this, hovered);
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void clickMenuButton(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
		if (event.isLeftMouse() && MenuButton.isMouseOver(this, event.x(), event.y())) {
			((ServerMenuHolder) this.screen).bws$openMenu(this);
			cir.setReturnValue(true);
		}
	}
}
