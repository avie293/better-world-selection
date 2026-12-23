package cc.avie.bws.gui;

import net.minecraft.client.gui.components.AbstractScrollArea;

/**
 * Moves a list towards where the mouse wheel scrolled it over a few frames, instead of jumping there.
 */
public final class SmoothScroll {
	// How fast the list catches up, higher is faster
	private static final double SPEED = 18.0;

	// Long pauses between two frames should not make the list jump
	private static final double MAX_FRAME_TIME = 0.1;

	// Close enough to stop
	private static final double DONE_DISTANCE = 0.5;

	private double target;
	// The scroll amount set by the last frame, NaN while not moving
	private double expected = Double.NaN;
	private long lastFrame;

	public void scroll(AbstractScrollArea area, double amount) {
		// Scrolling again while moving adds to where the list is going
		double from = this.isMoving(area) ? this.target : area.scrollAmount();
		if (!this.isMoving(area)) {
			this.lastFrame = System.nanoTime();
		}
		this.target = Math.clamp(from + amount, 0.0, area.maxScrollAmount());
		this.expected = area.scrollAmount();
	}

	public void tick(AbstractScrollArea area) {
		if (!this.isMoving(area)) {
			// Something else scrolled the list, like the scrollbar or a selected entry
			this.expected = Double.NaN;
			return;
		}

		long now = System.nanoTime();
		double frameTime = Math.min((now - this.lastFrame) / 1.0E9, MAX_FRAME_TIME);
		this.lastFrame = now;

		// The list can get shorter while moving, for example after deleting
		double target = Math.clamp(this.target, 0.0, area.maxScrollAmount());
		double current = area.scrollAmount();
		double next = current + (target - current) * (1.0 - Math.exp(-SPEED * frameTime));
		if (Math.abs(target - next) < DONE_DISTANCE) {
			area.setScrollAmount(target);
			this.expected = Double.NaN;
		} else {
			area.setScrollAmount(next);
			this.expected = area.scrollAmount();
		}
	}

	private boolean isMoving(AbstractScrollArea area) {
		return area.scrollAmount() == this.expected;
	}
}
