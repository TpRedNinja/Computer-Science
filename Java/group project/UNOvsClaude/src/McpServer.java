// CLAUDE-MOD (new file): a very small MCP server (Streamable HTTP transport, JSON responses only).
// It only listens on 127.0.0.1 and has no dependencies other than the JDK.
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class McpServer {
	private static final List<String> SUPPORTED_VERSIONS = List.of("2025-06-18", "2025-03-26", "2024-11-05");

	private static final String INSTRUCTIONS =
			"You are playing a console game of UNO as the player named Claude. Play loop: call wait_for_my_turn; "
			+ "when it says it is your turn, read your_hand and top_card, then call play_card (using card_number) or draw_card. "
			+ "If you play a wild card you will then be asked to call choose_color. Illegal plays are rejected without penalty. "
			+ "Repeat until the game is over. Rules: match the top card by color or type; wild cards can always be played; "
			+ "a +2 or wild four makes the next player draw and lose their turn; skip skips the next player; reverse flips the direction. "
			+ "The first player to empty their hand wins. Never reveal or guess other players' hands; you only see their card counts.";

	private final HttpServer http;
	public final int port;

	public McpServer(int port) throws IOException {
		this.port = port;
		http = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
		http.createContext("/mcp", this::handle);
		// wait_for_my_turn blocks, so every request gets its own (daemon) thread
		http.setExecutor(Executors.newCachedThreadPool(r -> {
			Thread t = new Thread(r, "mcp-http");
			t.setDaemon(true);
			return t;
		}));
		http.start();
	}

	public void stop() {
		http.stop(0);
	}

	// ------------------------------------------------------------------ HTTP

	@SuppressWarnings("unchecked")
	private void handle(HttpExchange ex) throws IOException {
		try {
			// protect against web pages talking to this server (DNS rebinding): only accept local hosts
			String origin = ex.getRequestHeaders().getFirst("Origin");
			String host = ex.getRequestHeaders().getFirst("Host");
			if ((origin != null && !isLocalOrigin(origin)) || (host != null && !isLocalHost(host))) {
				reply(ex, 403, null);
				return;
			}
			if (!ex.getRequestMethod().equals("POST")) {
				ex.getResponseHeaders().add("Allow", "POST");
				reply(ex, 405, null);
				return;
			}

			String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
			Object parsed;
			try {
				parsed = Json.parse(body);
			} catch (RuntimeException e) {
				reply(ex, 400, errorResponse(null, -32700, "Parse error"));
				return;
			}
			if (!(parsed instanceof Map)) {
				reply(ex, 400, errorResponse(null, -32600, "Invalid request"));
				return;
			}
			Map<String, Object> msg = (Map<String, Object>) parsed;
			String method = msg.get("method") instanceof String s ? s : null;
			boolean isRequest = msg.containsKey("id");
			Object id = msg.get("id");

			if (method == null) { // a response sent by the client: nothing to do
				reply(ex, 202, null);
				return;
			}
			if (!isRequest) { // notification
				if (method.equals("notifications/initialized")) ClaudeBridge.markConnected();
				reply(ex, 202, null);
				return;
			}

			Map<String, Object> params = msg.get("params") instanceof Map<?, ?> p ? (Map<String, Object>) p : new LinkedHashMap<>();
			Object result;
			switch (method) {
			case "initialize" -> result = initialize(params);
			case "ping" -> result = new LinkedHashMap<String, Object>();
			case "tools/list" -> {
				ClaudeBridge.markConnected();
				result = toolList();
			}
			case "tools/call" -> {
				ClaudeBridge.markConnected();
				result = callTool(params);
			}
			default -> {
				reply(ex, 200, errorResponse(id, -32601, "Method not found: " + method));
				return;
			}
			}
			Map<String, Object> response = new LinkedHashMap<>();
			response.put("jsonrpc", "2.0");
			response.put("id", id);
			response.put("result", result);
			reply(ex, 200, Json.write(response));
		} catch (Exception e) {
			reply(ex, 500, errorResponse(null, -32603, "Internal error: " + e));
		} finally {
			ex.close();
		}
	}

	private static void reply(HttpExchange ex, int status, String json) throws IOException {
		if (json == null) {
			ex.sendResponseHeaders(status, -1);
			return;
		}
		byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
		ex.getResponseHeaders().set("Content-Type", "application/json");
		ex.sendResponseHeaders(status, bytes.length);
		ex.getResponseBody().write(bytes);
	}

	private static String errorResponse(Object id, int code, String message) {
		Map<String, Object> err = new LinkedHashMap<>();
		err.put("code", code);
		err.put("message", message);
		Map<String, Object> response = new LinkedHashMap<>();
		response.put("jsonrpc", "2.0");
		response.put("id", id);
		response.put("error", err);
		return Json.write(response);
	}

	private static boolean isLocalOrigin(String origin) {
		try {
			return isLocalName(URI.create(origin).getHost());
		} catch (RuntimeException e) {
			return false;
		}
	}

	private static boolean isLocalHost(String hostHeader) {
		String h = hostHeader.trim();
		if (h.startsWith("[")) { // [::1]:8765
			int end = h.indexOf(']');
			return end > 0 && isLocalName(h.substring(0, end + 1));
		}
		int colon = h.lastIndexOf(':');
		return isLocalName(colon >= 0 ? h.substring(0, colon) : h);
	}

	private static boolean isLocalName(String name) {
		return name != null && (name.equalsIgnoreCase("localhost") || name.equals("127.0.0.1") || name.equals("[::1]"));
	}

	// ------------------------------------------------------------------ MCP methods

	private Map<String, Object> initialize(Map<String, Object> params) {
		String requested = params.get("protocolVersion") instanceof String s ? s : "";
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("protocolVersion", SUPPORTED_VERSIONS.contains(requested) ? requested : SUPPORTED_VERSIONS.get(0));
		Map<String, Object> caps = new LinkedHashMap<>();
		Map<String, Object> tools = new LinkedHashMap<>();
		tools.put("listChanged", false);
		caps.put("tools", tools);
		result.put("capabilities", caps);
		Map<String, Object> info = new LinkedHashMap<>();
		info.put("name", "uno-vs-claude");
		info.put("version", "1.0.0");
		result.put("serverInfo", info);
		result.put("instructions", INSTRUCTIONS);
		return result;
	}

	private Map<String, Object> toolList() {
		List<Object> tools = new ArrayList<>();
		tools.add(tool("get_game_state",
				"Look at the game right now: your hand (with card numbers), the top card, every player's card count, whose turn it is and recent events. Never changes the game.",
				schema(Map.of(), List.of())));
		tools.add(tool("wait_for_my_turn",
				"Wait (up to timeout_seconds) until the game needs something from you, then return the game state. If the state says it is not your turn yet, call this again.",
				schema(Map.of("timeout_seconds", prop("integer", "How long to wait, 1-55 seconds. Default 45.")), List.of())));
		tools.add(tool("play_card",
				"Play a card from your hand. card_number is the card_number shown in your_hand. Illegal plays are rejected without penalty.",
				schema(Map.of("card_number", prop("integer", "1-based position of the card in your_hand")), List.of("card_number"))));
		tools.add(tool("draw_card",
				"Draw a card from the deck instead of playing. Normally you may then play any playable card or draw again. If the state shows can_pass, you already drew this turn and draw_card passes your turn.",
				schema(Map.of(), List.of())));
		Map<String, Object> color = prop("string", "The color the table should play next");
		color.put("enum", List.of("RED", "BLUE", "GREEN", "YELLOW"));
		tools.add(tool("choose_color",
				"After you play a wild or wild four card, choose the color the table must play next.",
				schema(Map.of("color", color), List.of("color"))));
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("tools", tools);
		return result;
	}

	private Map<String, Object> callTool(Map<String, Object> params) {
		String name = params.get("name") instanceof String s ? s : "";
		@SuppressWarnings("unchecked")
		Map<String, Object> args = params.get("arguments") instanceof Map<?, ?> a ? (Map<String, Object>) a : new LinkedHashMap<>();
		try {
			String text = switch (name) {
			case "get_game_state" -> ClaudeBridge.toolGetState();
			case "wait_for_my_turn" -> ClaudeBridge.toolWait(Math.max(1, Math.min(55, intArg(args, "timeout_seconds", 45))));
			case "play_card" -> ClaudeBridge.toolPlayCard(intArg(args, "card_number", -1));
			case "draw_card" -> ClaudeBridge.toolDrawCard();
			case "choose_color" -> ClaudeBridge.toolChooseColor(args.get("color") instanceof String c ? c : null);
			default -> throw new IllegalArgumentException("Unknown tool: " + name);
			};
			return toolResult(text, false);
		} catch (IllegalArgumentException e) {
			return toolResult(e.getMessage(), true);
		} catch (RuntimeException e) {
			return toolResult("Internal error: " + e, true);
		}
	}

	private static int intArg(Map<String, Object> args, String key, int fallback) {
		Object v = args.get(key);
		if (v instanceof Number n) return n.intValue();
		if (v instanceof String s) {
			try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return fallback; }
		}
		return fallback;
	}

	private static Map<String, Object> toolResult(String text, boolean isError) {
		Map<String, Object> content = new LinkedHashMap<>();
		content.put("type", "text");
		content.put("text", text);
		Map<String, Object> result = new LinkedHashMap<>();
		result.put("content", List.of(content));
		result.put("isError", isError);
		return result;
	}

	private static Map<String, Object> tool(String name, String description, Map<String, Object> inputSchema) {
		Map<String, Object> t = new LinkedHashMap<>();
		t.put("name", name);
		t.put("description", description);
		t.put("inputSchema", inputSchema);
		return t;
	}

	private static Map<String, Object> schema(Map<String, Object> properties, List<String> required) {
		Map<String, Object> s = new LinkedHashMap<>();
		s.put("type", "object");
		s.put("properties", properties);
		if (!required.isEmpty()) s.put("required", required);
		return s;
	}

	private static Map<String, Object> prop(String type, String description) {
		Map<String, Object> p = new LinkedHashMap<>();
		p.put("type", type);
		p.put("description", description);
		return p;
	}
}
