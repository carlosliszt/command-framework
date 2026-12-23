/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.example;

import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.bungee.BungeeCommandHandler;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Plugin;

/**
 * BungeeCord version of the example.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class BungeeExample extends Plugin {

    @Override
    public void onEnable() {
        CommandHandler commands = new BungeeCommandHandler(this);
        commands.registerCommands(new ClanCommands(), this);
    }

    @Command(names = {"go", "connect"}, description = "Goes to a server")
    public void go(ProxiedPlayer player, @Param(name = "server") ServerInfo server) {
        player.connect(server);
    }
}
