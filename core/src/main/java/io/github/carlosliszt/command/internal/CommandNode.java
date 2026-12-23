/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.internal;

import io.github.carlosliszt.command.Sender;

import java.util.Map;
import java.util.TreeMap;

/**
 * One word of a command. {@code /clan invite} is the node {@code invite} inside {@code clan}.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class CommandNode {

    private final Map<String, CommandNode> children = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
    private CommandMethod method;

    /**
     * Command of this word, or {@code null} if it only has subcommands.
     */
    public CommandMethod getMethod() {
        return method;
    }

    public void setMethod(CommandMethod method) {
        this.method = method;
    }

    /**
     * The word inside this one, created if it doesn't exist.
     */
    public CommandNode create(String name) {
        return children.computeIfAbsent(name, key -> new CommandNode());
    }

    /**
     * Same as {@link #child(String)}, without the subcommands an alias takes from the main name.
     */
    public CommandNode ownChild(String name) {
        return children.get(name);
    }

    public CommandNode child(String name) {
        return children().get(name);
    }

    /**
     * An alias without its own subcommands uses the ones of the main name.
     */
    public Map<String, CommandNode> children() {
        return children.isEmpty() && isAlias() ? method.getMain().children : children;
    }

    public boolean isAlias() {
        return method != null && method.getMain() != this;
    }

    /**
     * Whether {@code sender} can use this command or something inside it.
     */
    public boolean canUse(Sender sender) {
        if (method != null && method.canUse(sender)) return true;
        for (CommandNode child : children().values()) {
            if (child.canUse(sender)) return true;
        }
        return false;
    }
}
