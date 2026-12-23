package net.aurora.boost.util;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public final class SafeFile {
	private SafeFile() {
	}

	public static void write(Path file, String text) throws IOException {
		Files.createDirectories(file.toAbsolutePath().getParent());
		Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(tmp, text, StandardCharsets.UTF_8);
		Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
	}

	public static void keepBroken(Path file) {
		try {
			if (Files.exists(file)) Files.copy(file, file.resolveSibling(file.getFileName() + ".defekt"), StandardCopyOption.REPLACE_EXISTING);
		} catch (IOException ignored) {
		}
	}
}
