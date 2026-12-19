package cc.avie.bws.compat.essential.mixin;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import cc.avie.bws.compat.essential.EssentialTabButton;
import cc.avie.bws.compat.essential.EssentialTabs;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Only does something if Essential is installed. The priority is higher than the one of Essential (1000), so this runs
// after its changes.
@Mixin(value = JoinMultiplayerScreen.class, priority = 1100)
public abstract class EssentialServerScreenMixin extends Screen {
	// Same as in the normal server list
	@Unique
	private static final int BUTTON_WIDTH = 74;

	@Unique
	private static final int BUTTON_GAP = 4;

	@Shadow
	@Final
	private HeaderAndFooterLayout layout;

	@Shadow
	private Button joinButton;

	private EssentialServerScreenMixin(Component title) {
		super(title);
	}

	// Empty until the screen is opened
	@Unique
	private final List<EssentialTabButton> tabs = new ArrayList<>();

	// Essential creates its buttons again every time
	@Inject(method = {"init", "repositionElements"}, at = @At("TAIL"))
	private void changeButtons(CallbackInfo ci) {
		this.tabs.forEach(this::removeWidget);
		this.tabs.clear();

		if (EssentialTabs.isEnabled()) {
			this.replaceTabs();
		}
		if (EssentialTabs.isCustomTabOpen()) {
			this.arrangeFooterButtons();
		}
	}

	@Unique
	private void replaceTabs() {
		// They are the only buttons in the header
		List<Button> originals = this.getButtons().stream()
			.filter(button -> button != this.joinButton && button.getY() < this.layout.getHeaderHeight())
			.sorted(Comparator.comparingInt(Button::getX))
			.toList();
		if (originals.size() != EssentialTabButton.TAB_COUNT) {
			return;
		}

		for (int i = 0; i < originals.size(); i++) {
			Button original = originals.get(i);
			this.removeWidget(original);
			this.tabs.add(this.addRenderableWidget(new EssentialTabButton(original, i, this.width, this.layout.getHeaderHeight())));
		}
	}

	// Essential places its own buttons for the footer of vanilla, which is higher. Joining is in the server menu or works
	// with the arrow on the server.
	@Unique
	private void arrangeFooterButtons() {
		this.removeWidget(this.joinButton);

		List<Button> buttons = this.getButtons().stream()
			.filter(button -> button.getY() > this.layout.getHeaderHeight())
			.sorted(Comparator.comparingInt(Button::getX))
			.toList();
		int footerHeight = this.layout.getFooterHeight();
		for (Button button : buttons) {
			button.setY(this.height - footerHeight + Math.ceilDiv(footerHeight - button.getHeight(), 2));
		}

		// Only refresh and back are left there, like in the normal server list
		if (EssentialTabs.isFriendsTabOpen()) {
			int x = (this.width - buttons.size() * (BUTTON_WIDTH + BUTTON_GAP) + BUTTON_GAP) / 2;
			for (Button button : buttons) {
				button.setWidth(BUTTON_WIDTH);
				button.setX(x);
				x += BUTTON_WIDTH + BUTTON_GAP;
			}
		}
	}

	@Unique
	private List<Button> getButtons() {
		return this.children().stream().filter(Button.class::isInstance).map(Button.class::cast).toList();
	}

	// Essential lets the player drag servers to another position. It does not know about the groups and the pinned entry,
	// servers would end up in the wrong place. Without this handler it leaves the servers alone.
	@Inject(method = "essential$getDragHandlerOrNull", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void disableDragging(CallbackInfoReturnable<Object> cir) {
		cir.setReturnValue(null);
	}
}
