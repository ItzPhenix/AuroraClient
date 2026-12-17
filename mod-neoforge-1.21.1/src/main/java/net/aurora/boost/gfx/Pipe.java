package net.aurora.boost.gfx;

public final class Pipe {
	public static final Pipe GUI_TEXTURED = new Pipe(false);
	public static final Pipe SCENE = new Pipe(true);

	public final boolean flipV;

	public Pipe(boolean flipV) {
		this.flipV = flipV;
	}
}
