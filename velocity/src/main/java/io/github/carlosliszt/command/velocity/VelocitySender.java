/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.velocity;

import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.proxy.Player;
import io.github.carlosliszt.command.Sender;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.UUID;

/**
 * A Velocity {@link CommandSource}.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
final class VelocitySender implements Sender {

    private final CommandSource source;

    VelocitySender(CommandSource source) {
        this.source = source;
    }

    @Override
    public String getName() {
        return source instanceof Player ? ((Player) source).getUsername() : "CONSOLE";
    }

    @Override
    public UUID getUniqueId() {
        return source instanceof Player ? ((Player) source).getUniqueId() : null;
    }

    @Override
    public boolean hasPermission(String permission) {
        return source.hasPermission(permission);
    }

    @Override
    public void sendMessage(String message) {
        source.sendMessage(LegacyComponentSerializer.legacySection().deserialize(message));
    }

    @Override
    public Object getHandle() {
        return source;
    }
}
