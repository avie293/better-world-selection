package cc.avie.bws.mixin;

import cc.avie.bws.gui.ServerPreview;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.DirectJoinServerScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DirectJoinServerScreen.class)
public abstract class DirectJoinServerScreenMixin extends Screen {
	// In the free space between the title and the address
	@Unique
	private static final int PREVIEW_Y = 46;

	@Shadow
	private EditBox ipEdit;

	// Null while the screen is closed
	@Unique
	private ServerPreview preview;

	private DirectJoinServerScreenMixin(Component title) {
		super(title);
	}

	// Called when the screen opens and every time the address changes
	@Inject(method = "updateSelectButtonStatus", at = @At("TAIL"))
	private void updatePreview(CallbackInfo ci) {
		if (this.preview == null) {
			this.preview = new ServerPreview(this.minecraft);
		}
		this.preview.setAddress(this.ipEdit.getValue());
	}

	@Override
	public void tick() {
		super.tick();
		if (this.preview != null) {
			this.preview.tick();
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void drawPreview(GuiGraphicsExtractor graphics, CallbackInfo ci) {
		if (this.preview != null) {
			this.preview.draw(graphics, this.width, PREVIEW_Y);
		}
	}

	@Inject(method = "removed", at = @At("TAIL"))
	private void closePreview(CallbackInfo ci) {
		if (this.preview != null) {
			this.preview.close();
			this.preview = null;
		}
	}
}
