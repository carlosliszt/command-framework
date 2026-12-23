/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.internal;

import io.github.carlosliszt.command.CommandException;
import io.github.carlosliszt.command.Sender;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.argument.Argument;
import io.github.carlosliszt.command.argument.Words;
import io.github.carlosliszt.command.message.Message;
import io.github.carlosliszt.command.message.Messages;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * A method with {@link Command}, ready to be called.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class CommandMethod {

    private final Command info;
    private CommandNode main;
    private final Object holder;
    private final Method method;
    private final List<Argument> arguments;
    private final boolean playerOnly;
    private final Map<UUID, Long> cooldowns = new ConcurrentHashMap<>();

    public CommandMethod(Command info, Object holder, Method method, List<Argument> arguments, boolean playerOnly) {
        this.info = info;
        this.holder = holder;
        this.method = method;
        this.arguments = arguments;
        this.playerOnly = playerOnly;
        method.setAccessible(true);
    }

    public Command getInfo() {
        return info;
    }

    /**
     * Place of the first name. The other names are aliases of it.
     */
    public CommandNode getMain() {
        return main;
    }

    public void setMain(CommandNode main) {
        this.main = main;
    }

    private boolean isAllowed(Sender sender) {
        return info.permission().isEmpty() || sender.hasPermission(info.permission());
    }

    public boolean canUse(Sender sender) {
        return isAllowed(sender) && !(sender.isPlayer() ? info.consoleOnly() : playerOnly);
    }

    /**
     * @throws CommandException if {@code sender} can't use it
     */
    public void check(Sender sender, Messages messages) {
        if (!isAllowed(sender)) throw new CommandException(messages.format(Message.NO_PERMISSION));
        if (canUse(sender)) return;
        throw new CommandException(messages.format(sender.isPlayer() ? Message.CONSOLE_ONLY : Message.PLAYER_ONLY));
    }

    /**
     * Values to call the method.
     *
     * @return {@code null} if arguments are missing or left over
     */
    public Object[] read(Sender sender, List<String> typed, Messages messages) {
        List<String> words = new ArrayList<>(typed);
        Object[] values = new Object[arguments.size() + 1];
        values[0] = method.getParameterTypes()[0] == Sender.class ? sender : sender.getHandle();

        for (int i = 0; i < arguments.size(); i++) {
            Argument argument = arguments.get(i);
            if (argument.isFlag()) values[i + 1] = words.removeIf(argument.getName()::equalsIgnoreCase);
        }

        for (int i = 0; i < arguments.size(); i++) {
            Argument argument = arguments.get(i);
            if (argument.isFlag()) continue;
            if (words.isEmpty()) {
                if (argument.isRequired()) return null;
                values[i + 1] = argument.missing(sender, messages);
            } else if (argument.isConcated()) {
                values[i + 1] = argument.read(sender, String.join(" ", words), messages);
                words.clear();
            } else {
                values[i + 1] = argument.read(sender, Words.next(words), messages);
            }
        }
        return words.isEmpty() ? values : null;
    }

    /**
     * Starts the cooldown, or tells how long is left if there is one running.
     *
     * @param now in nanoseconds
     */
    public void startCooldown(Sender sender, long now, Messages messages) {
        if (info.cooldown() <= 0 || !sender.isPlayer()) return;

        cooldowns.values().removeIf(end -> end - now <= 0);
        Long end = cooldowns.putIfAbsent(sender.getUniqueId(), now + info.cooldown() * 1_000_000_000L);
        if (end != null) {
            throw new CommandException(messages.format(Message.COOLDOWN, "seconds", (end - now + 999_999_999L) / 1_000_000_000L));
        }
    }

    public void invoke(Object[] values) throws Throwable {
        try {
            method.invoke(holder, values);
        } catch (InvocationTargetException exception) {
            throw exception.getCause();
        }
    }

    /**
     * Options for the word being typed.
     *
     * @param before arguments already typed
     */
    public List<String> suggest(Sender sender, List<String> before, String word) {
        List<String> words = new ArrayList<>(before), options = new ArrayList<>();
        for (Argument argument : arguments) {
            if (argument.isFlag() && !words.removeIf(argument.getName()::equalsIgnoreCase) && word.startsWith("-")) options.add(argument.getName());
        }

        for (Argument argument : arguments) {
            if (argument.isFlag()) continue;
            if (words.isEmpty()) {
                argument.suggest(sender).forEach(options::add);
                break;
            }
            if (argument.isConcated()) break;
            Words.next(words);
        }
        return options;
    }

    public String usage() {
        StringBuilder usage = new StringBuilder();
        for (Argument argument : arguments) usage.append(' ').append(argument.usage());
        return usage.toString();
    }
}
