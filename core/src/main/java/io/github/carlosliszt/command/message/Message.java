/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.message;

/**
 * Texts sent by the framework, with the names between braces replaced. Change them with {@link Messages}.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public enum Message {

    USAGE("&cUsage: /{usage}"),
    NO_PERMISSION("&cYou don't have permission to do this."),
    PLAYER_ONLY("&cOnly players can use this command."),
    CONSOLE_ONLY("&cOnly the console can use this command."),
    COOLDOWN("&cWait {seconds}s to use this again."),
    ERROR("&cSomething went wrong. Please tell the staff."),

    INVALID("&c{param}: {value} is not valid."),
    INVALID_NUMBER("&c{param}: {value} is not a number."),
    INVALID_DURATION("&c{param}: {value} is not a duration. Try 30m, 12h or 7d."),
    INVALID_OPTION("&c{param}: {value} is not an option. Try {options}."),
    NOT_FOUND("&c{param}: {value} was not found."),
    TOO_SMALL("&c{param}: the minimum is {min}."),
    TOO_LARGE("&c{param}: the maximum is {max}."),

    HELP_HEADER("&6Commands of &e/{command}&6:"),
    HELP_LINE("&e/{usage} &7{description}");

    private final String text;

    Message(String text) {
        this.text = text;
    }

    public String getDefault() {
        return text;
    }
}
