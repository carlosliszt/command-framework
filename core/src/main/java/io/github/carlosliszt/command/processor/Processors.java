/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.processor;

import io.github.carlosliszt.command.message.Message;
import io.github.carlosliszt.command.processor.Processor;

import io.github.carlosliszt.command.Sender;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Processors for common types, and shortcuts to create others.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class Processors {

    private Processors() {
    }

    /**
     * Something looked up by name, like a player or a world.
     *
     * @param names what is suggested to each sender
     */
    public static <T> Processor<T> named(Function<String, T> finder, Function<Sender, ? extends Iterable<String>> names) {
        return of((sender, supplied) -> finder.apply(supplied), names, Message.NOT_FOUND);
    }

    public static <T extends Number> Processor<T> number(Function<String, T> parser) {
        return of((sender, supplied) -> {
            try {
                T number = parser.apply(supplied);
                return Double.isNaN(number.doubleValue()) || Double.isInfinite(number.doubleValue()) ? null : number;
            } catch (NumberFormatException invalid) {
                return null;
            }
        }, null, Message.INVALID_NUMBER);
    }

    public static Processor<Boolean> bool() {
        return of((sender, supplied) -> {
            switch (supplied.toLowerCase(Locale.ROOT)) {
                case "true":
                case "on":
                case "yes":
                    return true;
                case "false":
                case "off":
                case "no":
                    return false;
                default:
                    return null;
            }
        }, sender -> Arrays.asList("on", "off"), Message.INVALID_OPTION);
    }

    /**
     * Constants of an enum, in any case. Large enums don't list every option in the error.
     */
    public static <E extends Enum<E>> Processor<E> constants(Class<E> type) {
        List<String> names = new ArrayList<>();
        for (E constant : type.getEnumConstants()) names.add(constant.name().toLowerCase(Locale.ROOT));
        return of((sender, supplied) -> {
            for (E constant : type.getEnumConstants()) {
                if (constant.name().equalsIgnoreCase(supplied)) return constant;
            }
            return null;
        }, sender -> names, names.size() > 20 ? Message.NOT_FOUND : Message.INVALID_OPTION);
    }

    private static <T> Processor<T> of(Processor<T> reader, Function<Sender, ? extends Iterable<String>> names, Message error) {
        return new Processor<T>() {
            @Override
            public T process(Sender sender, String supplied) {
                return reader.process(sender, supplied);
            }

            @Override
            public Iterable<String> suggest(Sender sender) {
                return names == null ? new ArrayList<>() : names.apply(sender);
            }

            @Override
            public Message error() {
                return error;
            }
        };
    }
}
