package net.aurora.boost.map;

import java.util.Arrays;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

final class MapDetail {
	private static final int MAX = 6000;

	record Cell(int[] color, short[] height) {
	}

	private static final Map<Long, Cell> CELLS = new LinkedHashMap<>();
	private static int version;

	private MapDetail() {
	}

	static Cell get(long key) {
		return CELLS.get(key);
	}

	static int version() {
		return version;
	}

	static void put(long key, int[] color, short[] height) {
		Cell old = CELLS.get(key);
		if (old != null && Arrays.equals(old.color, color) && Arrays.equals(old.height, height)) return;
		CELLS.put(key, new Cell(color, height));
		version++;
		if (CELLS.size() <= MAX) return;
		Iterator<Long> it = CELLS.keySet().iterator();
		it.next();
		it.remove();
	}

	static void clear() {
		CELLS.clear();
		BlockTones.clear();
		version++;
	}
}
