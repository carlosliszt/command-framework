# ⛧ command-framework

**Commands for Bukkit, BungeeCord and Velocity.** Write a method, say what each argument is, and the framework takes care
of reading, checking, suggesting and explaining it.

![Java 8+](https://img.shields.io/badge/Java-8%2B-8b0000?style=flat-square)
![Bukkit 1.8+](https://img.shields.io/badge/Bukkit-1.8%2B-8b0000?style=flat-square)
![BungeeCord](https://img.shields.io/badge/BungeeCord-8b0000?style=flat-square)
![Velocity 3](https://img.shields.io/badge/Velocity-3-8b0000?style=flat-square)
![MIT](https://img.shields.io/badge/license-MIT-8b0000?style=flat-square)

```java
@Command(names = "mute", description = "Mutes a player", permission = "example.mute")
public void mute(Sender sender, @Param(name = "player") Player player, @Param(name = "time") Duration time,
                 @Flag("s") boolean silent, @Param(name = "reason", concated = true, required = false) String reason) {
    // ...
}
```

```
/mute                         Usage: /mute <player> <time> [-s] [reason]
/mute Bob soon                time: soon is not a duration. Try 30m, 12h or 7d.
/mute Bob 7d -s spam in chat  runs with a Player, a Duration, true and "spam in chat"
```

- **Typed arguments:** numbers with limits, durations, enums, players, worlds and servers. Add your own types.
- **Subcommands:** write them with spaces, like `clan create`. `/clan` lists the ones the sender can use.
- **Tab completion:** comes from the types, with nothing else to write.
- **No plugin.yml entries:** commands are registered in code, and can be removed too.
- **Mistakes show up on startup:** a command declared wrong fails when it is registered, not when a player runs it.
- **Same code everywhere:** a command that receives `Sender` works on the three platforms.

## Installing

Add JitPack and the module of your platform: `bukkit`, `bungee` or `velocity`. Shade it into your plugin.

```gradle
repositories {
    maven { url = 'https://jitpack.io' }
}

dependencies {
    implementation 'com.github.carlosliszt.command-framework:bukkit:2.0.0'
}
```

Then register the objects that have commands:

```java
@Override
public void onEnable() {
    CommandHandler commands = new BukkitCommandHandler(this);
    commands.registerCommands(new ClanCommands(), new StaffCommands());
}
```

| Platform | Handler | Java |
|---|---|---|
| Bukkit, Spigot, Paper | `new BukkitCommandHandler(plugin)` | 8 |
| BungeeCord | `new BungeeCommandHandler(plugin)` | 8 |
| Velocity | `new VelocityCommandHandler(proxy, plugin, logger)` | 11 |

## Commands

The first parameter is who used the command: `Sender`, or a type of the platform such as `CommandSender` or `Player`.
With a player type, the console is refused.

| `@Command` | |
|---|---|
| `names` | The first is the main one and the others are aliases. Spaces make subcommands |
| `description` | Shown in the help |
| `permission` | Without it, the command doesn't appear in the help or in tab completion |
| `cooldown` | Seconds a player waits before using it again |
| `async` | Runs outside the main thread |
| `playerOnly`, `consoleOnly` | Who can use it |

| `@Param` | |
|---|---|
| `name` | Shown in the usage and in errors |
| `required = false` | Can be left out, and is `null` in that case |
| `def` | Value used when it is left out |
| `min`, `max` | Limits of a number |
| `options` | The only texts accepted |
| `concated` | Takes everything that is left. Only for the last one |

`@Flag("s")` is a `boolean` that is true when the player writes `-s`, in any position.

Throw a `CommandException` to stop and send a message:

```java
if (tag.length() > 4) throw new CommandException("§cThe tag can have up to 4 letters.");
```

## Your own types

A `Processor` turns text into an object. Return `null` when the text is not valid:

```java
commands.registerProcessor(Clan.class, Processors.named(clans::find, sender -> clans.names()));
```

From then on, any command can have a `Clan` parameter, with errors and tab completion. Enums work without one.

## Messages

Every text can be changed, one by one or from a section of your configuration:

```java
commands.getMessages().set(Message.NO_PERMISSION, "&cThis is only for the staff.");
commands.getMessages().load(getConfig().getConfigurationSection("messages").getValues(false));
```

The keys are the names of [`Message`](core/src/main/java/io/github/carlosliszt/command/message/Message.java) in lowercase with
dashes, such as `no-permission`.

## Building

```
./gradlew build
```

You need JDK 17. The build also creates `example/build/libs/command-example.jar`, one plugin that runs on the three
platforms, with commands like the ones shown here.

## License

[MIT](LICENSE)
