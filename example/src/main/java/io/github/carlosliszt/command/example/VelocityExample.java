/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.example;

import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.velocity.VelocityCommandHandler;
import org.slf4j.Logger;

/**
 * Velocity version of the example.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class VelocityExample {

    private final ProxyServer proxy;
    private final Logger logger;

    @Inject
    public VelocityExample(ProxyServer proxy, Logger logger) {
        this.proxy = proxy;
        this.logger = logger;
    }

    @Subscribe
    public void onStart(ProxyInitializeEvent event) {
        CommandHandler commands = new VelocityCommandHandler(proxy, this, logger);
        commands.registerCommands(new ClanCommands(), this);
    }

    @Command(names = {"go", "connect"}, description = "Goes to a server")
    public void go(Player player, @Param(name = "server") RegisteredServer server) {
        player.createConnectionRequest(server).fireAndForget();
    }
}
