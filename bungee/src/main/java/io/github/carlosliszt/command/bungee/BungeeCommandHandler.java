/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.bungee;

import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.processor.Processors;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.plugin.TabExecutor;

import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Commands on BungeeCord and its forks.
 *
 * <p>Reads {@link ProxiedPlayer} and {@link ServerInfo} arguments.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class BungeeCommandHandler extends CommandHandler {

    private final Plugin plugin;
    private final ProxyServer proxy;
    private final Map<String, Command> commands = new HashMap<>();

    public BungeeCommandHandler(Plugin plugin) {
        this.plugin = plugin;
        this.proxy = plugin.getProxy();
        registerProcessor(ProxiedPlayer.class, Processors.named(proxy::getPlayer,
                sender -> proxy.getPlayers().stream().map(ProxiedPlayer::getName).collect(Collectors.toList())));
        registerProcessor(ServerInfo.class, Processors.named(proxy::getServerInfo, sender -> proxy.getServers().keySet()));
    }

    @Override
    protected Class<?> getPlayerType() {
        return ProxiedPlayer.class;
    }

    @Override
    protected void registerRoot(String name, String description) {
        Command command = new RootCommand(name);
        proxy.getPluginManager().registerCommand(plugin, command);
        commands.put(name, command);
    }

    @Override
    protected void unregisterRoot(String name) {
        proxy.getPluginManager().unregisterCommand(commands.remove(name));
    }

    @Override
    protected void runAsync(Runnable task) {
        proxy.getScheduler().runAsync(plugin, task);
    }

    @Override
    protected void logError(String message, Throwable error) {
        plugin.getLogger().log(Level.SEVERE, message, error);
    }

    private final class RootCommand extends Command implements TabExecutor {

        RootCommand(String name) {
            super(name);
        }

        @Override
        public void execute(CommandSender sender, String[] args) {
            BungeeCommandHandler.this.execute(new BungeeSender(sender), getName(), args);
        }

        @Override
        public Iterable<String> onTabComplete(CommandSender sender, String[] args) {
            return suggest(new BungeeSender(sender), getName(), args);
        }
    }
}
