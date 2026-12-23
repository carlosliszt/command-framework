/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.argument;

import io.github.carlosliszt.command.CommandException;
import io.github.carlosliszt.command.Sender;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.message.Message;
import io.github.carlosliszt.command.message.Messages;
import io.github.carlosliszt.command.processor.Processor;

import java.util.Arrays;
import java.util.List;

/**
 * A parameter of a command method, already checked.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class Argument {

    private final String name;
    private final boolean flag;
    private final boolean concated;
    private final boolean required;
    private final Processor<?> processor;
    private final String def;
    private final List<String> options;
    private final double min;
    private final double max;

    private Argument(String name, boolean flag, boolean concated, boolean required, Processor<?> processor, String def,
                     List<String> options, double min, double max) {
        this.name = name;
        this.flag = flag;
        this.concated = concated;
        this.required = required;
        this.processor = processor;
        this.def = def;
        this.options = options;
        this.min = min;
        this.max = max;
    }

    public static Argument flag(String name) {
        return new Argument("-" + name, true, false, false, null, "", null, 0, 0);
    }

    public static Argument of(Param param, Processor<?> processor) {
        return new Argument(param.name(), false, param.concated(), param.required() && param.def().isEmpty(), processor,
                param.def(), param.options().length == 0 ? null : Arrays.asList(param.options()), param.min(), param.max());
    }

    /**
     * Name in the usage. Flags have their dash.
     */
    public String getName() {
        return name;
    }

    public boolean isFlag() {
        return flag;
    }

    public boolean isConcated() {
        return concated;
    }

    public boolean isRequired() {
        return required;
    }

    public boolean hasDefault() {
        return !def.isEmpty();
    }

    /**
     * Value when it is left out.
     */
    public Object missing(Sender sender, Messages messages) {
        return def.isEmpty() ? null : read(sender, def, messages);
    }

    /**
     * @throws CommandException if the text is not accepted
     */
    public Object read(Sender sender, String supplied, Messages messages) {
        String text = supplied;
        if (options != null) {
            text = null;
            for (String option : options) {
                if (option.equalsIgnoreCase(supplied)) text = option;
            }
            if (text == null) throw error(messages, Message.INVALID_OPTION, supplied, options);
        }

        Object value = processor.process(sender, text);
        if (value == null) throw error(messages, processor.error(), supplied, processor.suggest(sender));

        if (value instanceof Number) {
            double number = ((Number) value).doubleValue();
            if (number < min) throw new CommandException(messages.format(Message.TOO_SMALL, "param", name, "min", plain(min)));
            if (number > max) throw new CommandException(messages.format(Message.TOO_LARGE, "param", name, "max", plain(max)));
        }
        return value;
    }

    private CommandException error(Messages messages, Message message, String supplied, Iterable<String> options) {
        return new CommandException(messages.format(message, "param", name, "value", supplied, "options", String.join(", ", options)));
    }

    private static String plain(double number) {
        return number == Math.rint(number) ? String.valueOf((long) number) : String.valueOf(number);
    }

    public Iterable<String> suggest(Sender sender) {
        return options != null ? options : processor.suggest(sender);
    }

    public String usage() {
        String text = options != null ? String.join("|", options) : name;
        return required ? "<" + text + ">" : "[" + text + "]";
    }
}
