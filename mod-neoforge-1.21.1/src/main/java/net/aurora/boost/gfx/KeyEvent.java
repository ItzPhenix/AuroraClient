package net.aurora.boost.gfx;

public record KeyEvent(int key, int scancode, int modifiers) {
	public boolean isEscape() {
		return key == 256;
	}

	public boolean isConfirmation() {
		return key == 257 || key == 335;
	}

	public boolean hasShiftDown() {
		return (modifiers & 1) != 0;
	}

	public boolean hasControlDown() {
		return (modifiers & 2) != 0;
	}

	public boolean hasAltDown() {
		return (modifiers & 4) != 0;
	}

	public boolean isSelectAll() {
		return hasControlDown() && !hasShiftDown() && !hasAltDown() && key == 65;
	}

	public boolean isCopy() {
		return hasControlDown() && !hasShiftDown() && !hasAltDown() && key == 67;
	}

	public boolean isPaste() {
		return hasControlDown() && !hasShiftDown() && !hasAltDown() && key == 86;
	}

	public boolean isCut() {
		return hasControlDown() && !hasShiftDown() && !hasAltDown() && key == 88;
	}
}
