/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.processor;

import io.github.carlosliszt.command.CommandException;
import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.Sender;
import io.github.carlosliszt.command.message.Message;

import java.util.Collections;
import java.util.function.BiPredicate;

/**
 * Reads and suggests arguments of a type. Register your own with {@link CommandHandler#registerProcessor}.
 *
 * @param <T> type of the argument
 * @author Carlos Miguel
 * @since 1.0.0
 */
@FunctionalInterface
public interface Processor<T> {

    /**
     * Converts the text.
     *
     * @return {@code null} if the text is not valid, which shows {@link #error()}
     * @throws CommandException to show another message
     */
    T process(Sender sender, String supplied);

    /**
     * Options for the argument. The ones that don't start with what was typed are removed later.
     */
    default Iterable<String> suggest(Sender sender) {
        return Collections.emptyList();
    }

    /**
     * Message for a text that is not valid. {@code {options}} has the suggestions.
     */
    default Message error() {
        return Message.INVALID;
    }

    /**
     * The same processor, treating values that {@code accepted} refuses as not valid.
     */
    default Processor<T> filter(BiPredicate<Sender, ? super T> accepted) {
        Processor<T> original = this;
        return new Processor<T>() {
            @Override
            public T process(Sender sender, String supplied) {
                T value = original.process(sender, supplied);
                return value != null && accepted.test(sender, value) ? value : null;
            }

            @Override
            public Iterable<String> suggest(Sender sender) {
                return original.suggest(sender);
            }

            @Override
            public Message error() {
                return original.error();
            }
        };
    }
}
