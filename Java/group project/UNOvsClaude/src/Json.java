// CLAUDE-MOD (new file): tiny JSON reader/writer so the project needs no libraries.
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class Json {

	// ---------- writing ----------
	public static String write(Object o) {
		StringBuilder sb = new StringBuilder();
		write(o, sb);
		return sb.toString();
	}

	private static void write(Object o, StringBuilder sb) {
		if (o == null) {
			sb.append("null");
		} else if (o instanceof String s) {
			quote(s, sb);
		} else if (o instanceof Boolean || o instanceof Integer || o instanceof Long) {
			sb.append(o);
		} else if (o instanceof Number n) {
			double d = n.doubleValue();
			if (d == Math.rint(d) && Math.abs(d) < 1e15) sb.append((long) d);
			else sb.append(d);
		} else if (o instanceof Map<?, ?> m) {
			sb.append('{');
			boolean first = true;
			for (Map.Entry<?, ?> e : m.entrySet()) {
				if (!first) sb.append(',');
				first = false;
				quote(String.valueOf(e.getKey()), sb);
				sb.append(':');
				write(e.getValue(), sb);
			}
			sb.append('}');
		} else if (o instanceof List<?> l) {
			sb.append('[');
			for (int i = 0; i < l.size(); i++) {
				if (i > 0) sb.append(',');
				write(l.get(i), sb);
			}
			sb.append(']');
		} else {
			quote(o.toString(), sb);
		}
	}

	private static void quote(String s, StringBuilder sb) {
		sb.append('"');
		for (int i = 0; i < s.length(); i++) {
			char c = s.charAt(i);
			switch (c) {
			case '"' -> sb.append("\\\"");
			case '\\' -> sb.append("\\\\");
			case '\n' -> sb.append("\\n");
			case '\r' -> sb.append("\\r");
			case '\t' -> sb.append("\\t");
			default -> {
				if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
				else sb.append(c);
			}
			}
		}
		sb.append('"');
	}

	// ---------- reading ----------
	// Returns Map<String,Object>, List<Object>, String, Double, Boolean or null.
	public static Object parse(String text) {
		Parser p = new Parser(text);
		p.skipWs();
		Object v = p.value();
		p.skipWs();
		if (p.pos != text.length()) throw new IllegalArgumentException("Trailing data in JSON");
		return v;
	}

	private static class Parser {
		final String s;
		int pos = 0;

		Parser(String s) { this.s = s; }

		void skipWs() {
			while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) pos++;
		}

		Object value() {
			if (pos >= s.length()) throw new IllegalArgumentException("Unexpected end of JSON");
			char c = s.charAt(pos);
			if (c == '{') return object();
			if (c == '[') return array();
			if (c == '"') return string();
			if (s.startsWith("true", pos)) { pos += 4; return Boolean.TRUE; }
			if (s.startsWith("false", pos)) { pos += 5; return Boolean.FALSE; }
			if (s.startsWith("null", pos)) { pos += 4; return null; }
			return number();
		}

		Map<String, Object> object() {
			Map<String, Object> m = new LinkedHashMap<>();
			pos++; // {
			skipWs();
			if (s.charAt(pos) == '}') { pos++; return m; }
			while (true) {
				skipWs();
				String key = string();
				skipWs();
				expect(':');
				skipWs();
				m.put(key, value());
				skipWs();
				if (s.charAt(pos) == ',') { pos++; continue; }
				expect('}');
				return m;
			}
		}

		List<Object> array() {
			List<Object> l = new ArrayList<>();
			pos++; // [
			skipWs();
			if (s.charAt(pos) == ']') { pos++; return l; }
			while (true) {
				skipWs();
				l.add(value());
				skipWs();
				if (s.charAt(pos) == ',') { pos++; continue; }
				expect(']');
				return l;
			}
		}

		String string() {
			expect('"');
			StringBuilder sb = new StringBuilder();
			while (true) {
				char c = s.charAt(pos++);
				if (c == '"') return sb.toString();
				if (c == '\\') {
					char e = s.charAt(pos++);
					switch (e) {
					case 'n' -> sb.append('\n');
					case 't' -> sb.append('\t');
					case 'r' -> sb.append('\r');
					case 'b' -> sb.append('\b');
					case 'f' -> sb.append('\f');
					case 'u' -> { sb.append((char) Integer.parseInt(s.substring(pos, pos + 4), 16)); pos += 4; }
					default -> sb.append(e); // \" \\ \/
					}
				} else {
					sb.append(c);
				}
			}
		}

		Double number() {
			int start = pos;
			while (pos < s.length() && "+-0123456789.eE".indexOf(s.charAt(pos)) >= 0) pos++;
			if (start == pos) throw new IllegalArgumentException("Bad JSON at position " + pos);
			return Double.valueOf(s.substring(start, pos));
		}

		void expect(char c) {
			if (pos >= s.length() || s.charAt(pos) != c) throw new IllegalArgumentException("Expected '" + c + "' at position " + pos);
			pos++;
		}
	}
}
