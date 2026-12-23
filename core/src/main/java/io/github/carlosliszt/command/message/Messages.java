/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.message;

import io.github.carlosliszt.command.CommandHandler;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Texts in use by a {@link CommandHandler}.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class Messages {

    private static final Pattern COLOR = Pattern.compile("&(?=[0-9a-fk-orxA-FK-ORX])");
    private static final Pattern END = Pattern.compile("(?:\\s|§.)+$");

    private final Map<Message, String> texts = new EnumMap<>(Message.class);

    /**
     * Changes a text. Colors can use {@code &}.
     */
    public Messages set(Message message, String text) {
        texts.put(message, text);
        return this;
    }

    /**
     * Changes the texts found in {@code values}, usually a section of a configuration file. The keys are the names of
     * {@link Message} in lowercase with dashes, such as {@code no-permission}.
     */
    public Messages load(Map<String, ?> values) {
        for (Message message : Message.values()) {
            Object text = values.get(message.name().toLowerCase(Locale.ROOT).replace('_', '-'));
            if (text != null) set(message, text.toString());
        }
        return this;
    }

    /**
     * The final text.
     *
     * @param values names and values, alternating
     */
    public String format(Message message, Object... values) {
        String text = COLOR.matcher(texts.getOrDefault(message, message.getDefault())).replaceAll("§");
        StringBuilder result = new StringBuilder();
        int from = 0;
        for (int open; (open = text.indexOf('{', from)) >= 0; ) {
            int close = text.indexOf('}', open);
            if (close < 0) break;
            result.append(text, from, open).append(value(text.substring(open + 1, close), values));
            from = close + 1;
        }
        return END.matcher(result.append(text, from, text.length())).replaceAll("");
    }

    private static Object value(String name, Object[] values) {
        for (int i = 0; i + 1 < values.length; i += 2) {
            if (values[i].equals(name)) return values[i + 1];
        }
        return "{" + name + "}";
    }
}
