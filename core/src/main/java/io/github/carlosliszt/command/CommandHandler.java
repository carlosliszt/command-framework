/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command;

import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Flag;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.argument.Argument;
import io.github.carlosliszt.command.argument.Words;
import io.github.carlosliszt.command.internal.CommandMethod;
import io.github.carlosliszt.command.internal.CommandNode;
import io.github.carlosliszt.command.message.Message;
import io.github.carlosliszt.command.message.Messages;
import io.github.carlosliszt.command.processor.DurationProcessor;
import io.github.carlosliszt.command.processor.Processor;

import io.github.carlosliszt.command.processor.Processors;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Registers and runs commands. Each platform has its own version, created with the plugin.
 *
 * <p>Register processors before the commands that use them. Mistakes in a command, such as a type without a processor, are
 * reported when it is registered.
 *
 * @author Carlos Miguel
 * @since 1.0.0
 */
public abstract class CommandHandler {

    private final Map<Class<?>, Processor<?>> processors = new HashMap<>();
    private final Map<String, CommandNode> roots = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private final Messages messages = new Messages();

    protected CommandHandler() {
        registerProcessor(String.class, (sender, supplied) -> supplied);
        registerProcessor(Integer.class, Processors.number(Integer::valueOf));
        registerProcessor(Long.class, Processors.number(Long::valueOf));
        registerProcessor(Double.class, Processors.number(Double::valueOf));
        registerProcessor(Float.class, Processors.number(Float::valueOf));
        registerProcessor(Boolean.class, Processors.bool());
        registerProcessor(Duration.class, new DurationProcessor());
    }

    /**
     * Changes the texts sent to players.
     */
    public final Messages getMessages() {
        return messages;
    }

    /**
     * Teaches how to read a type. Replaces the processor the type had. Enums work without one.
     */
    public final <T> void registerProcessor(Class<T> type, Processor<? extends T> processor) {
        processors.put(type, processor);
    }

    /**
     * Registers every method with {@link Command} of the objects.
     *
     * @throws IllegalArgumentException if a command is wrong or its name is taken. Nothing is registered in that case
     */
    public final void registerCommands(Object... holders) {
        Map<String, CommandMethod> paths = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Object holder : holders) {
            for (Method method : holder.getClass().getDeclaredMethods()) {
                Command info = method.getAnnotation(Command.class);
                if (info == null) continue;

                CommandMethod command = read(info, holder, method);
                if (info.names().length == 0) throw wrong(method, "has no name");
                for (String name : info.names()) {
                    String path = name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
                    if (path.isEmpty()) throw wrong(method, "has an empty name");
                    CommandNode taken = find(path);
                    if (paths.put(path, command) != null || taken != null && taken.getMethod() != null) {
                        throw wrong(method, "uses /" + path + ", which already exists");
                    }
                }
            }
        }

        Map<String, String> added = new TreeMap<>();
        paths.forEach((path, command) -> {
            String[] words = path.split(" ");
            if (!roots.containsKey(words[0])) added.put(words[0], "");
            CommandNode node = roots.computeIfAbsent(words[0], name -> new CommandNode());
            for (int i = 1; i < words.length; i++) node = node.create(words[i]);
            node.setMethod(command);
            if (path.equalsIgnoreCase(command.getInfo().names()[0].trim().replaceAll("\\s+", " "))) command.setMain(node);
            if (words.length == 1 && added.containsKey(path)) added.put(path, command.getInfo().description());
        });
        added.forEach(this::registerRoot);
    }

    /**
     * Removes every command registered here. Needed on platforms where plugins can be reloaded.
     */
    public final void unregisterCommands() {
        roots.keySet().forEach(this::unregisterRoot);
        roots.clear();
    }

    private CommandNode find(String path) {
        String[] words = path.split(" ");
        CommandNode node = roots.get(words[0]);
        for (int i = 1; i < words.length && node != null; i++) node = node.ownChild(words[i]);
        return node;
    }

    private CommandMethod read(Command info, Object holder, Method method) {
        Parameter[] parameters = method.getParameters();
        if (parameters.length == 0) throw wrong(method, "needs the sender as its first parameter");

        Class<?> sender = parameters[0].getType();
        boolean player = getPlayerType().isAssignableFrom(sender);
        if (sender != Sender.class && !player && !sender.isAssignableFrom(getPlayerType())) {
            throw wrong(method, "can't receive " + sender.getSimpleName() + " as the sender");
        }

        List<Argument> arguments = new ArrayList<>();
        Argument last = null;
        for (int i = 1; i < parameters.length; i++) {
            Class<?> type = parameters[i].getType();
            Flag flag = parameters[i].getAnnotation(Flag.class);
            if (flag != null) {
                if (type != boolean.class) throw wrong(method, "has a flag that is not a boolean");
                arguments.add(Argument.flag(flag.value()));
                continue;
            }

            Param param = parameters[i].getAnnotation(Param.class);
            if (param == null) throw wrong(method, "has a parameter without @Param or @Flag");

            Processor<?> processor = getProcessor(type);
            if (processor == null) throw wrong(method, "has no processor for " + type.getSimpleName());

            Argument argument = Argument.of(param, processor);
            if (last != null && last.isConcated()) throw wrong(method, "has an argument after a concated one");
            if (last != null && !last.isRequired() && argument.isRequired()) throw wrong(method, "has a required argument after an optional one");
            if (type.isPrimitive() && !argument.isRequired() && !argument.hasDefault()) {
                throw wrong(method, "has an optional " + type + ". Use a default or " + box(type).getSimpleName());
            }
            arguments.add(last = argument);
        }
        return new CommandMethod(info, holder, method, arguments, player || info.playerOnly());
    }

    private static IllegalArgumentException wrong(Method method, String problem) {
        return new IllegalArgumentException(method.getDeclaringClass().getSimpleName() + "." + method.getName() + " " + problem);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private Processor<?> getProcessor(Class<?> type) {
        Processor<?> processor = processors.get(box(type));
        return processor == null && type.isEnum() ? Processors.constants((Class) type) : processor;
    }

    private static Class<?> box(Class<?> type) {
        return type == int.class ? Integer.class : type == long.class ? Long.class : type == double.class ? Double.class
                : type == float.class ? Float.class : type == boolean.class ? Boolean.class : type;
    }

    /**
     * Runs what was typed. Called by the platform.
     *
     * @param root first word of the command, without the slash
     */
    protected final void execute(Sender sender, String root, String[] args) {
        CommandNode node = roots.get(root);
        if (node == null) return;

        StringBuilder label = new StringBuilder(root);
        int used = 0;
        for (CommandNode child; used < args.length && (child = node.child(args[used])) != null; used++) {
            node = child;
            label.append(' ').append(args[used]);
        }

        CommandMethod command = node.getMethod();
        List<String> words = Words.of(args, used);
        try {
            if (command == null) {
                sendHelp(sender, node, label.toString());
                return;
            }

            command.check(sender, messages);
            Object[] values = command.read(sender, words, messages);
            if (values == null) {
                if (!words.isEmpty() && !node.children().isEmpty()) sendHelp(sender, node, label.toString());
                else sender.sendMessage(messages.format(Message.USAGE, "usage", label + command.usage()));
                return;
            }
            command.startCooldown(sender, nanoTime(), messages);

            if (command.getInfo().async()) runAsync(() -> invoke(sender, command, values, label.toString()));
            else invoke(sender, command, values, label.toString());
        } catch (CommandException exception) {
            sender.sendMessage(exception.getMessage());
        } catch (RuntimeException exception) {
            fail(sender, label.toString(), exception);
        }
    }

    private void invoke(Sender sender, CommandMethod command, Object[] values, String label) {
        try {
            command.invoke(values);
        } catch (CommandException exception) {
            sender.sendMessage(exception.getMessage());
        } catch (Throwable exception) {
            fail(sender, label, exception);
        }
    }

    private void fail(Sender sender, String label, Throwable exception) {
        logError("Error in /" + label + ", used by " + sender.getName(), exception);
        sender.sendMessage(messages.format(Message.ERROR));
    }

    private void sendHelp(Sender sender, CommandNode node, String label) {
        List<String> lines = new ArrayList<>();
        addHelp(sender, node, label, lines);
        if (lines.isEmpty()) throw new CommandException(messages.format(Message.NO_PERMISSION));

        sender.sendMessage(messages.format(Message.HELP_HEADER, "command", label));
        lines.forEach(sender::sendMessage);
    }

    private void addHelp(Sender sender, CommandNode node, String label, List<String> lines) {
        if (node.getMethod() != null && node.getMethod().canUse(sender)) {
            lines.add(messages.format(Message.HELP_LINE, "usage", label + node.getMethod().usage(), "description", node.getMethod().getInfo().description()));
        }
        node.children().forEach((name, child) -> {
            if (!child.isAlias()) addHelp(sender, child, label + " " + name, lines);
        });
    }

    /**
     * Options for the last word of {@code args}. Called by the platform.
     */
    protected final List<String> suggest(Sender sender, String root, String[] args) {
        CommandNode node = roots.get(root);
        if (node == null || args.length == 0) return Collections.emptyList();

        int used = 0;
        for (CommandNode child; used < args.length - 1 && (child = node.child(args[used])) != null; used++) node = child;

        String word = args[args.length - 1];
        List<String> before = Words.of(args, used), options = new ArrayList<>();
        if (!word.isEmpty()) before.remove(before.size() - 1);
        if (before.isEmpty()) {
            node.children().forEach((name, child) -> {
                if (!child.isAlias() && child.canUse(sender)) options.add(name);
            });
        }
        if (node.getMethod() != null && node.getMethod().canUse(sender)) options.addAll(node.getMethod().suggest(sender, before, word));

        options.removeIf(option -> !option.regionMatches(true, 0, word, 0, word.length()));
        return options;
    }

    /**
     * Time used by the cooldowns.
     */
    protected long nanoTime() {
        return System.nanoTime();
    }

    /**
     * Type of the players. A command that receives it can't be used by the console.
     */
    protected abstract Class<?> getPlayerType();

    protected abstract void registerRoot(String name, String description);

    protected abstract void unregisterRoot(String name);

    protected abstract void runAsync(Runnable task);

    protected abstract void logError(String message, Throwable error);
}
