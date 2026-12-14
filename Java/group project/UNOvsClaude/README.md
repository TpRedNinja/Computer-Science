# UNO vs Claude

A separate copy of the UNO console game where one player can be **Claude**, connected over MCP.
Your original UNO project is untouched. If nobody is named Claude, this plays exactly like the normal game.
Based on the version with the save file system (`SaveFile.java`); results are still written to `savefile.txt`.

## Import into Eclipse
1. File > Import > General > **Existing Projects into Workspace**
2. Choose "Select root directory" (the unzipped folder) or "Select archive file" (the zip) and tick **UNOvsClaude**
3. Finish, then right-click `src/Game.java` > Run As > Java Application

Java 21, no libraries, nothing to install.

## Playing against Claude
1. Run the game. When it asks for player names, name one player **Claude** (any capitalisation).
2. The game prints something like `MCP server is running at: http://127.0.0.1:8765/mcp` and waits.
3. Connect Claude to that URL (below), then tell Claude: *"Play UNO as Claude with the uno tools."*
4. The game starts once Claude connects. Claude's hand is never printed on the shared screen; you will see
   `Waiting for Claude to move...` followed by `Claude plays ...` or `Claude draws a card.`

Connecting Claude (these are the usual ways; menus change between versions):
* **Claude Code:** `claude mcp add --transport http uno http://127.0.0.1:8765/mcp`
* **Claude Desktop** (if it won't take a local URL directly), in `claude_desktop_config.json`:
  `{ "mcpServers": { "uno": { "command": "npx", "args": ["mcp-remote", "http://127.0.0.1:8765/mcp"] } } }`

The port is 8765 (it tries the next 9 if that one is busy). To choose another start port, add the VM argument
`-Duno.port=9000` in Run Configurations.

## What Claude can do (MCP tools)
| Tool | What it does |
|---|---|
| `wait_for_my_turn` | Waits until the game needs Claude, then returns the game state |
| `get_game_state` | Hand, top card, card counts, whose turn, recent events |
| `play_card` | Plays a card by its number in Claude's hand (illegal plays are rejected, no penalty) |
| `draw_card` | Draws one card |
| `choose_color` | Picks the colour after Claude plays a wild |

Claude only sees its own hand and everyone's card counts, like a normal player.

## What was changed from the normal game
New files: `ClaudeBridge.java`, `McpServer.java`, `Json.java`.
In `Game.java` every change is marked with a `CLAUDE-MOD` comment (search for it). They are:
player-name check, starting the server, replacing `input.nextInt()` with `ClaudeBridge.readInt(...)`,
hiding Claude's hand, and a few `ClaudeBridge.log(...)` calls so Claude can see what happened.

## Safety notes
The server only listens on 127.0.0.1 and rejects requests from web pages (Origin/Host checks), but it has no
password: any program on your computer could play Claude's seat while the game is running.
It shuts down about 10 seconds after the game ends.
