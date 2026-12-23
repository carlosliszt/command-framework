/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command;

import java.util.UUID;

/**
 * Who used a command, on any platform.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public interface Sender {

    String getName();

    /**
     * Id of the player, or {@code null} for the console.
     */
    UUID getUniqueId();

    boolean hasPermission(String permission);

    /**
     * Sends a text with {@code §} colors.
     */
    void sendMessage(String message);

    /**
     * The sender of the platform, such as a Bukkit {@code Player}.
     */
    Object getHandle();

    default boolean isPlayer() {
        return getUniqueId() != null;
    }
}
