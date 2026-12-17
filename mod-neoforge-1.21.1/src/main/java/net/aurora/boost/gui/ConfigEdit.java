package net.aurora.boost.gui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.google.gson.stream.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ConfigEdit {
	public enum Kind {
		BOOL, INT, DOUBLE, STRING
	}

	public static final class Field {
		public final String section;
		public final String key;
		public final Kind kind;
		public final String comment;
		public final String original;
		public String value;
		final int line;
		final List<String> path;

		Field(String section, String key, Kind kind, String value, String comment, int line, List<String> path) {
			this.section = section;
			this.key = key;
			this.kind = kind;
			this.value = value;
			this.original = value;
			this.comment = comment;
			this.line = line;
			this.path = path;
		}

		public boolean changed() {
			return !value.equals(original);
		}

		public boolean valid() {
			try {
				if (kind == Kind.INT) Long.parseLong(value.trim());
				else if (kind == Kind.DOUBLE) Double.parseDouble(value.trim());
				return true;
			} catch (NumberFormatException e) {
				return false;
			}
		}
	}

	public interface Doc {
		List<Field> fields();

		void write() throws IOException;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private ConfigEdit() {
	}

	public static boolean supported(Path p) {
		if (!Files.isRegularFile(p)) return false;
		String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
		return n.endsWith(".json") || n.endsWith(".json5") || n.endsWith(".toml") || n.endsWith(".properties") || n.endsWith(".cfg");
	}

	public static Doc open(Path p) throws IOException {
		String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
		String text = Files.readString(p, StandardCharsets.UTF_8);
		if (n.endsWith(".json") || n.endsWith(".json5")) return new JsonDoc(p, text);
		return new LineDoc(p, text, n.endsWith(".toml"));
	}

	private static final class JsonDoc implements Doc {
		private final Path file;
		private final JsonElement root;
		private final List<Field> fields = new ArrayList<>();

		JsonDoc(Path file, String text) throws IOException {
			this.file = file;
			try {
				JsonReader r = new JsonReader(new StringReader(text));
				r.setLenient(true);
				root = JsonParser.parseReader(r);
			} catch (RuntimeException e) {
				throw new IOException(e);
			}
			if (root.isJsonObject()) walk(root.getAsJsonObject(), new ArrayList<>());
		}

		private void walk(JsonObject o, List<String> path) {
			for (var e : o.entrySet()) {
				List<String> p = new ArrayList<>(path);
				p.add(e.getKey());
				JsonElement v = e.getValue();
				if (v.isJsonObject()) {
					walk(v.getAsJsonObject(), p);
				} else if (v.isJsonPrimitive()) {
					JsonPrimitive pr = v.getAsJsonPrimitive();
					Kind k = pr.isBoolean() ? Kind.BOOL : pr.isNumber() ? (pr.getAsString().matches("-?\\d+") ? Kind.INT : Kind.DOUBLE) : Kind.STRING;
					fields.add(new Field(String.join(" › ", path), e.getKey(), k, pr.getAsString(), "", -1, p));
				}
			}
		}

		@Override
		public List<Field> fields() {
			return fields;
		}

		@Override
		public void write() throws IOException {
			for (Field f : fields) {
				if (!f.changed()) continue;
				JsonObject o = root.getAsJsonObject();
				for (int i = 0; i < f.path.size() - 1; i++) o = o.getAsJsonObject(f.path.get(i));
				String key = f.path.get(f.path.size() - 1);
				switch (f.kind) {
					case BOOL -> o.addProperty(key, Boolean.parseBoolean(f.value));
					case INT -> o.addProperty(key, Long.parseLong(f.value.trim()));
					case DOUBLE -> o.addProperty(key, Double.parseDouble(f.value.trim()));
					default -> o.addProperty(key, f.value);
				}
			}
			Files.writeString(file, GSON.toJson(root) + "\n", StandardCharsets.UTF_8);
		}
	}

	private static final class LineDoc implements Doc {
		private static final Pattern TOML_LINE = Pattern.compile("^(\\s*)([A-Za-z0-9_.\\-\"']+)(\\s*=\\s*)(.*)$");
		private static final Pattern PROP_LINE = Pattern.compile("^(\\s*)([^#!=:\\s][^=:]*?)(\\s*[=:]\\s*)(.*)$");
		private final Path file;
		private final boolean toml;
		private final List<String> lines;
		private final List<Field> fields = new ArrayList<>();
		private final List<int[]> spans = new ArrayList<>();

		LineDoc(Path file, String text, boolean toml) {
			this.file = file;
			this.toml = toml;
			this.lines = new ArrayList<>(List.of(text.split("\r?\n", -1)));
			String section = "";
			StringBuilder comment = new StringBuilder();
			for (int i = 0; i < lines.size(); i++) {
				String l = lines.get(i);
				String t = l.trim();
				if (t.isEmpty()) {
					comment.setLength(0);
					continue;
				}
				if (t.startsWith("#") || t.startsWith("!") || t.startsWith("//")) {
					if (comment.length() > 0) comment.append(' ');
					comment.append(t.replaceFirst("^[#!/]+\\s*", ""));
					continue;
				}
				if (toml && t.startsWith("[")) {
					section = t.replaceAll("^\\[+|\\]+.*$", "");
					comment.setLength(0);
					continue;
				}
				Matcher m = (toml ? TOML_LINE : PROP_LINE).matcher(l);
				if (!m.matches()) {
					comment.setLength(0);
					continue;
				}
				String raw = m.group(4);
				int vs = m.start(4), ve;
				String val;
				Kind kind;
				if (raw.startsWith("\"") && raw.indexOf('"', 1) > 0) {
					int end = raw.indexOf('"', 1);
					vs += 1;
					ve = m.start(4) + end;
					val = raw.substring(1, end);
					kind = Kind.STRING;
				} else {
					String v = raw;
					int hash = toml ? raw.indexOf(" #") : -1;
					if (hash >= 0) v = raw.substring(0, hash);
					v = v.stripTrailing();
					ve = vs + v.length();
					val = v;
					if (v.equals("true") || v.equals("false")) kind = Kind.BOOL;
					else if (v.matches("-?\\d+")) kind = Kind.INT;
					else if (v.matches("-?\\d*\\.\\d+([eE][-+]?\\d+)?")) kind = Kind.DOUBLE;
					else if (!toml && !v.startsWith("[") && !v.startsWith("{")) kind = Kind.STRING;
					else {
						comment.setLength(0);
						continue;
					}
				}
				fields.add(new Field(section, m.group(2).replace("\"", ""), kind, val, comment.toString(), i, null));
				spans.add(new int[] {vs, ve});
				comment.setLength(0);
			}
		}

		@Override
		public List<Field> fields() {
			return fields;
		}

		@Override
		public void write() throws IOException {
			for (int i = 0; i < fields.size(); i++) {
				Field f = fields.get(i);
				if (!f.changed()) continue;
				int[] sp = spans.get(i);
				String l = lines.get(f.line);
				String v = f.kind == Kind.STRING && toml ? f.value.replace("\\", "\\\\").replace("\"", "\\\"") : f.value.trim();
				lines.set(f.line, l.substring(0, sp[0]) + v + l.substring(sp[1]));
			}
			Files.writeString(file, String.join("\n", lines), StandardCharsets.UTF_8);
		}
	}
}
