/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as a command. The first parameter is who used it and the others need {@link Param} or {@link Flag}.
 *
 * <pre>{@code
 * @Command(names = {"clan invite", "clan add"}, permission = "clan.invite")
 * public void invite(Player player, @Param(name = "player") Player target) { ... }
 * }</pre>
 *
 * @author Carlos Miguel
 * @since 1.0.0
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Command {

    /**
     * Names of the command. Words after the first are subcommands, and the first name is the one shown in messages.
     */
    String[] names();

    /**
     * Shown in the automatic help.
     */
    String description() default "";

    /**
     * Permission needed, or empty for everyone.
     */
    String permission() default "";

    /**
     * Runs outside the main thread. Most of the Bukkit API can't be used there.
     */
    boolean async() default false;

    boolean playerOnly() default false;

    boolean consoleOnly() default false;

    /**
     * Seconds a player waits before using it again.
     */
    int cooldown() default 0;
}
