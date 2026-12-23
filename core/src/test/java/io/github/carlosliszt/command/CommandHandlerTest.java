/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command;

import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Flag;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.processor.DurationProcessor;
import io.github.carlosliszt.command.processor.Processors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Everything the framework does, on a fake platform.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
class CommandHandlerTest {

    enum Color {RED, GREEN, BLUE}

    interface User {
    }

    static final class Player implements User {
    }

    private final FakeHandler handler = new FakeHandler();
    private final FakeSender player = new FakeSender(new Player(), UUID.randomUUID());
    private final FakeSender console = new FakeSender(new User() {
    }, null);
    private final List<Object> calls = new ArrayList<>();

    @SuppressWarnings("unused")
    class Commands {

        @Command(names = {"clan", "c"}, description = "Shows your clan")
        void clan(User user) {
            calls.add("clan");
        }

        @Command(names = "clan create", description = "Creates a clan", permission = "clan.create")
        void create(Player user, @Param(name = "tag") String tag, @Param(name = "name", concated = true) String name) {
            calls.addAll(Arrays.asList(tag, name));
        }

        @Command(names = {"clan color", "clan paint"})
        void color(Sender sender, @Param(name = "color") Color color, @Param(name = "size", def = "3", min = 1, max = 5) int size) {
            calls.addAll(Arrays.asList(color, size));
        }

        @Command(names = "ban")
        void ban(User user, @Param(name = "player") String target, @Param(name = "time", required = false) Duration time,
                 @Flag("s") boolean silent, @Param(name = "reason", concated = true, required = false) String reason) {
            calls.addAll(Arrays.asList(target, time, silent, reason));
        }

        @Command(names = "chat", cooldown = 10)
        void chat(User user, @Param(name = "action", options = {"clear", "Lock"}) String action) {
            calls.add(action);
        }

        @Command(names = "arena wall add")
        void wall(User user) {
            calls.add("wall");
        }

        @Command(names = "stop", consoleOnly = true)
        void stop(User user) {
            calls.add("stop");
        }

        @Command(names = "fail", async = true)
        void fail(User user, @Param(name = "loud") boolean loud) {
            if (loud) throw new IllegalStateException("bug");
            throw new CommandException("Not now.");
        }
    }

    @BeforeEach
    void register() {
        handler.registerCommands(new Commands());
        player.permissions.add("clan.create");
    }

    private List<Object> run(FakeSender sender, String line) {
        calls.clear();
        sender.sent.clear();
        String[] words = line.split(" ", -1);
        handler.execute(sender, words[0], Arrays.copyOfRange(words, 1, words.length));
        return calls;
    }

    private String reply(FakeSender sender, String line) {
        assertEquals(List.of(), run(sender, line));
        return String.join("\n", sender.sent).replaceAll("§.", "");
    }

    private List<String> tab(FakeSender sender, String line) {
        String[] words = line.split(" ", -1);
        return handler.suggest(sender, words[0], Arrays.copyOfRange(words, 1, words.length));
    }

    @Test
    void registersOneCommandForEachFirstWord() {
        assertEquals(Set.of("clan", "c", "ban", "chat", "arena", "stop", "fail"), handler.registered.keySet());
        assertEquals("Shows your clan", handler.registered.get("clan"));
        handler.unregisterCommands();
        assertEquals(Set.of(), handler.registered.keySet());
        assertEquals("", reply(player, "clan"));
        handler.registerCommands(new Commands());
        assertEquals(List.of("clan"), run(player, "clan"));
    }

    @Test
    void readsArguments() {
        assertEquals(List.of("ABC", "The Brave Ones"), run(player, "clan create ABC The Brave Ones"));
        assertEquals(List.of("A B", "x"), run(player, "clan create \"A B\" x"));
        assertEquals(List.of("\"A", "B x"), run(player, "clan create \"A B x"));
        assertEquals(List.of(Color.GREEN, 3), run(player, "CLAN Color green"));
        assertEquals(List.of(Color.RED, 5), run(player, "clan paint red  5 "));
        assertEquals(List.of("Lock"), run(console, "chat lock"));
    }

    @Test
    void flagsAndDurations() {
        assertEquals(Arrays.asList("Bob", null, false, null), run(console, "ban Bob"));
        assertEquals(Arrays.asList("Bob", Duration.ofHours(36), true, "too rude"), run(console, "ban Bob 1d12h too -S rude"));
        assertEquals(Arrays.asList("Bob", DurationProcessor.FOREVER, true, null), run(console, "ban -s Bob perm"));
        assertEquals("time: soon is not a duration. Try 30m, 12h or 7d.", reply(console, "ban Bob soon"));
        assertEquals("time: 0m is not a duration. Try 30m, 12h or 7d.", reply(console, "ban Bob 0m"));
    }

    @Test
    void aliasesShareSubcommands() {
        assertEquals(List.of("clan"), run(player, "c"));
        assertEquals(List.of(Color.BLUE, 1), run(player, "c color blue 1"));
        assertEquals("Usage: /c create <tag> <name>", reply(player, "c create ABC"));
    }

    @Test
    void errorsNameTheArgument() {
        assertEquals("color: pink is not an option. Try red, green, blue.", reply(player, "clan color pink"));
        assertEquals("size: big is not a number.", reply(player, "clan color red big"));
        assertEquals("size: the minimum is 1.", reply(player, "clan color red 0"));
        assertEquals("size: the maximum is 5.", reply(player, "clan color red 6"));
        assertEquals("action: open is not an option. Try clear, Lock.", reply(player, "chat open"));
        assertEquals("Usage: /clan color <color> [size]", reply(player, "clan color red 2 3"));
        assertEquals("action: {options} is not an option. Try clear, Lock.", reply(player, "chat {options}"));
    }

    @Test
    void whoCanUse() {
        assertEquals("You don't have permission to do this.", reply(console, "clan create A B"));
        console.permissions.add("clan.create");
        assertEquals("Only players can use this command.", reply(console, "clan create A B"));
        assertEquals("Only the console can use this command.", reply(player, "stop"));
        assertEquals(List.of("stop"), run(console, "stop"));
    }

    @Test
    void helpShowsWhatTheSenderCanUse() {
        assertEquals("Commands of /clan:\n/clan Shows your clan\n/clan color <color> [size]\n/clan create <tag> <name> Creates a clan",
                reply(player, "clan what"));
        assertFalse(reply(console, "clan what").contains("create"));
        assertEquals("Commands of /arena:\n/arena wall add", reply(player, "arena"));
        assertEquals("Commands of /arena wall:\n/arena wall add", reply(player, "arena wall"));
        assertEquals(List.of("wall"), run(player, "arena wall add"));
    }

    @Test
    void cooldownIsPerPlayerAndStartsOnlyWhenItRuns() {
        assertEquals("Usage: /chat <clear|Lock>", reply(player, "chat"));
        assertEquals(List.of("clear"), run(player, "chat clear"));
        handler.time += 500_000_000L;
        assertEquals("Wait 10s to use this again.", reply(player, "chat clear"));
        assertEquals(List.of("clear"), run(new FakeSender(new Player(), UUID.randomUUID()), "chat clear"));
        assertEquals(List.of("clear"), run(console, "chat clear"));
        assertEquals(List.of("clear"), run(console, "chat clear"));
        handler.time += 9_500_000_000L;
        assertEquals(List.of("clear"), run(player, "chat clear"));
    }

    @Test
    void failuresAreAnsweredAndLogged() {
        assertEquals("Not now.", reply(player, "fail off"));
        assertEquals(List.of(), handler.errors);
        assertEquals("Something went wrong. Please tell the staff.", reply(player, "fail on"));
        assertEquals(List.of("Error in /fail, used by Tester: bug"), handler.errors);
        assertEquals(2, handler.async);
    }

    @Test
    void suggestions() {
        assertEquals(List.of("color", "create"), tab(player, "clan c"));
        assertEquals(List.of("color"), tab(console, "clan "));
        assertEquals(List.of("color", "create"), tab(player, "c "));
        assertEquals(List.of("red", "green", "blue"), tab(player, "clan color "));
        assertEquals(List.of("green"), tab(player, "clan paint G"));
        assertEquals(List.of(), tab(player, "clan color red "));
        assertEquals(List.of("clear", "Lock"), tab(player, "chat "));
        assertEquals(List.of("1h", "12h", "1d"), tab(player, "ban \"Bob Jr\" 1"));
        assertEquals(List.of("-s"), tab(player, "ban Bob -"));
        assertEquals(List.of(), tab(player, "ban -s Bob -"));
        assertEquals(List.of(), tab(player, "stop "));
        assertEquals(List.of(), tab(console, "clan create "));
        assertEquals(List.of("wall"), tab(player, "arena w"));
    }

    @Test
    void messagesCanBeChanged() {
        handler.getMessages().load(Map.of("no-permission", "&4Sem permissão.", "usage", "&eUso: /{usage}"));
        run(console, "clan create A B");
        assertEquals(List.of("§4Sem permissão."), console.sent);
        run(player, "clan create A");
        assertEquals(List.of("§eUso: /clan create <tag> <name>"), player.sent);
    }

    @Test
    void customProcessors() {
        handler.registerProcessor(Player.class, Processors.named(name -> name.equals("Bob") ? new Player() : null,
                sender -> List.of("Bob", sender.getName())));
        handler.registerCommands(new Object() {
            @Command(names = "tp")
            void teleport(Player user, @Param(name = "player") Player target) {
                calls.add(target.getClass());
            }
        });
        assertEquals(List.of(Player.class), run(player, "tp Bob"));
        assertEquals("player: Ann was not found.", reply(player, "tp Ann"));
        assertEquals(List.of("Bob", "Tester"), tab(player, "tp "));
    }

    @SuppressWarnings("unused")
    @Test
    void mistakesAreReportedWhenRegistering() {
        assertWrong("needs the sender", new Object() {
            @Command(names = "a") void a() { }
        });
        assertWrong("can't receive String", new Object() {
            @Command(names = "a") void a(String sender) { }
        });
        assertWrong("without @Param", new Object() {
            @Command(names = "a") void a(User user, String b) { }
        });
        assertWrong("no processor for Thread", new Object() {
            @Command(names = "a") void a(User user, @Param(name = "b") Thread b) { }
        });
        assertWrong("after a concated", new Object() {
            @Command(names = "a") void a(User user, @Param(name = "b", concated = true) String b, @Param(name = "c") String c) { }
        });
        assertWrong("after an optional", new Object() {
            @Command(names = "a") void a(User user, @Param(name = "b", required = false) String b, @Param(name = "c") String c) { }
        });
        assertWrong("Use a default or Integer", new Object() {
            @Command(names = "a") void a(User user, @Param(name = "b", required = false) int b) { }
        });
        assertWrong("not a boolean", new Object() {
            @Command(names = "a") void a(User user, @Flag("b") String b) { }
        });
        assertWrong("already exists", new Object() {
            @Command(names = {"new", "Clan  Create"}) void a(User user) { }
        });
        assertFalse(handler.registered.containsKey("new"));
    }

    private void assertWrong(String message, Object holder) {
        String actual = assertThrows(IllegalArgumentException.class, () -> handler.registerCommands(holder)).getMessage();
        assertTrue(actual.contains(message), actual);
    }

    private static final class FakeSender implements Sender {

        final List<String> sent = new ArrayList<>();
        final Set<String> permissions = new HashSet<>();
        private final Object handle;
        private final UUID uniqueId;

        FakeSender(Object handle, UUID uniqueId) {
            this.handle = handle;
            this.uniqueId = uniqueId;
        }

        @Override
        public String getName() {
            return "Tester";
        }

        @Override
        public UUID getUniqueId() {
            return uniqueId;
        }

        @Override
        public boolean hasPermission(String permission) {
            return permissions.contains(permission);
        }

        @Override
        public void sendMessage(String message) {
            sent.add(message);
        }

        @Override
        public Object getHandle() {
            return handle;
        }
    }

    private static final class FakeHandler extends CommandHandler {

        final Map<String, String> registered = new HashMap<>();
        final List<String> errors = new ArrayList<>();
        long time = Long.MAX_VALUE - 1_000_000_000L;
        int async;

        @Override
        protected long nanoTime() {
            return time;
        }

        @Override
        protected Class<?> getPlayerType() {
            return Player.class;
        }

        @Override
        protected void registerRoot(String name, String description) {
            registered.put(name, description);
        }

        @Override
        protected void unregisterRoot(String name) {
            registered.remove(name);
        }

        @Override
        protected void runAsync(Runnable task) {
            async++;
            task.run();
        }

        @Override
        protected void logError(String message, Throwable error) {
            errors.add(message + ": " + error.getMessage());
        }
    }
}
