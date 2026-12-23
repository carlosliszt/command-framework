/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command;

/**
 * Stops a command and shows the message to who used it. Can be thrown by commands and processors.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public class CommandException extends RuntimeException {

    public CommandException(String message) {
        super(message, null, false, false);
    }
}
