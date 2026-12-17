package net.aurora.boost.gfx;

public record MouseButtonEvent(double x, double y, MouseButtonInfo buttonInfo) {
	public MouseButtonEvent(double x, double y, int button) {
		this(x, y, new MouseButtonInfo(button, 0));
	}

	public int button() {
		return buttonInfo.button();
	}

	public int modifiers() {
		return buttonInfo.modifiers();
	}

	public boolean hasShiftDown() {
		return (modifiers() & 1) != 0;
	}

	public boolean hasControlDown() {
		return (modifiers() & 2) != 0;
	}
}
