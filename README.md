# ULListener

> Run Minecraft server commands when [UltimateLogger] logs match conditions.

ULListener is an addon for [UltimateLogger]. UltimateLogger can fire a Discord webhook when a log matches a condition — ULListener does the same thing, but **runs commands** instead of (or in addition to) posting a webhook. Use it to react to in-game events: reward a player for mining diamond, alert staff when someone asks for help in chat, mute a banned word before it's stored, and so on.

```yaml
listeners:
  help-alert:
    log-type: player_chat
    condition: "message|contains|help"
    run-as: CONSOLE
    commands:
      - "say {player_name} might need help!"

  diamond-reward:
    log-type: block_break
    condition: "block_type|=|DIAMOND_ORE"
    run-as: PLAYER
    commands:
      - "give {player_name} diamond 1"
      - command: "playsound entity.player.levelup master {player_name}"
        delay: 20   # 1 second after the previous command
```

## Requirements

- **[UltimateLogger] 1.2.5** or later (hard dependency).
- **Paper / Spigot 1.20+** (api-version `1.20`).
- **Java 17**.

## Installation

1. Install [UltimateLogger] on your server.
2. Drop `ULListener.jar` into your `plugins/` folder.
3. Start the server once to generate `plugins/ULListener/config.yml`.
4. Edit `config.yml`, then run `/ull reload`.

## Configuration

Listeners live in ULListener's own `config.yml`. Each listener is a named entry under `listeners:`:

| Option        | Default     | Description                                                                                       |
| ------------- | ----------- | ------------------------------------------------------------------------------------------------- |
| `enabled`     | `true`      | Whether this listener is active.                                                                  |
| `log-type`    | *(required)* | The UltimateLogger log type to match (e.g. `player_chat`, `block_break`), or `*` for any type.   |
| `condition`   | *(none)*    | A condition in UltimateLogger's grammar. Empty or omitted means **always match** this log type.   |
| `run-as`      | `CONSOLE`   | `CONSOLE` (server console) or `PLAYER` (the player named in the log).                             |
| `cancel-log`  | `false`     | If `true`, a match **cancels the log** — UltimateLogger will not store it and its webhooks will not fire. |
| `delay-ticks` | `0`         | Ticks to wait before the first command (20 ticks = 1 second).                                     |
| `commands`    | *(required)* | A list of commands. Each entry is either a plain string or a map with a per-command `delay`.     |

`commands` accepts two entry styles:

```yaml
commands:
  - "say this runs immediately"
  - command: "say this runs a second later"
    delay: 20
```

A `delay` on a command is the number of ticks to wait **after the previous command**.

### Condition syntax

Conditions use **exactly the same grammar as UltimateLogger webhooks**, so anything that works there works here:

```
field|operator|value        a single condition
;                           AND
&                           OR
```

Operators: `=` `!=` `>` `<` `>=` `<=` `startswith` `endswith` `contains`

```yaml
condition: "message|contains|help"                              # message contains "help"
condition: "player_name|=|Steve;block_type|=|DIAMOND_ORE"       # Steve AND diamond ore
condition: "player_name|=|Steve&player_name|=|Alex"             # Steve OR Alex
```

Leave `condition` blank or omit it to match every log of the given `log-type` unconditionally.

### Placeholders

Commands are templates. Write any UltimateLogger data field as `{field}` and it is filled from the matched log:

| Log type      | Common fields                                                                                  |
| ------------- | ---------------------------------------------------------------------------------------------- |
| `player_chat` | `{player_name}` `{message}`                                                                    |
| `block_break` | `{player_name}` `{block_type}` `{location_world}` `{location_x}` `{location_y}` `{location_z}` |

Two built-ins are always available: `{log_type}` and `{log_id}` (`{log_id}` is `0` at match time, before the log is written to the database). Fields differ per log type — they come from UltimateLogger's log definitions. Unknown fields resolve to an empty string.

## Commands

All commands require the `ullistener.admin` permission (op by default). Base command: `/ullistener`, alias `/ull`.

| Command            | Description                                            |
| ------------------ | ------------------------------------------------------ |
| `/ull reload`      | Reload `config.yml`.                                   |
| `/ull list`        | List all configured listeners.                         |
| `/ull info <id>`   | Show a listener's parsed configuration.                |
| `/ull test <id>`   | Dry-run preview of a listener (commands are **not** executed). |
| `/ull help`        | Show the help message.                                 |

`info` and `test` both support tab-completion of listener ids.

## How it works

ULListener subscribes to UltimateLogger's `LogQueuedEvent`, which fires **before** the log is written to the database and **before** webhooks are sent. When a log matches a listener:

- Condition strings are parsed with UltimateLogger's own `FilterSerializer`, so matching behaves identically to a webhook condition.
- `{placeholder}` tokens are resolved from the log payload.
- Commands are dispatched on the **main server thread** (the event may fire off-thread, e.g. for chat logs).
- If `run-as: PLAYER`, the player is resolved from the log's `player_uuid` (falling back to `player_name`). If the player is offline, that listener's commands are skipped.
- If `cancel-log: true`, the event is cancelled — UltimateLogger stores nothing and fires none of its own webhooks for that log.

ULListener runs commands; it does not prevent UltimateLogger webhooks unless you set `cancel-log: true`. If you want both a command **and** the webhook, leave `cancel-log: false`.

## Building from source

```bash
git clone https://github.com/xef5000/ULListener.git
cd ULListener
./gradlew build
```

The plugin jar is written to `build/libs/`. Requires Java 17 and an internet connection (Paper API and UltimateLogger are pulled from their respective repositories).

## License

This project does not currently declare a license. All rights are reserved by default — please open an issue if you'd like to use the code.

[UltimateLogger]: https://github.com/xef5000/UltimateLogger
