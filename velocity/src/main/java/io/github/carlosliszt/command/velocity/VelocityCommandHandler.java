/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.velocity;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.processor.Processors;
import org.slf4j.Logger;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Commands on Velocity 3.
 *
 * <p>Reads {@link Player} and {@link RegisteredServer} arguments.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class VelocityCommandHandler extends CommandHandler {

    private final ProxyServer proxy;
    private final Object plugin;
    private final Logger logger;

    public VelocityCommandHandler(ProxyServer proxy, Object plugin, Logger logger) {
        this.proxy = proxy;
        this.plugin = plugin;
        this.logger = logger;
        registerProcessor(Player.class, Processors.named(name -> proxy.getPlayer(name).orElse(null),
                sender -> proxy.getAllPlayers().stream().map(Player::getUsername).collect(Collectors.toList())));
        registerProcessor(RegisteredServer.class, Processors.named(name -> proxy.getServer(name).orElse(null),
                sender -> proxy.getAllServers().stream().map(server -> server.getServerInfo().getName()).collect(Collectors.toList())));
    }

    @Override
    protected Class<?> getPlayerType() {
        return Player.class;
    }

    @Override
    protected void registerRoot(String name, String description) {
        CommandManager manager = proxy.getCommandManager();
        manager.register(manager.metaBuilder(name).plugin(plugin).build(), new RootCommand(name));
    }

    @Override
    protected void unregisterRoot(String name) {
        proxy.getCommandManager().unregister(name);
    }

    @Override
    protected void runAsync(Runnable task) {
        proxy.getScheduler().buildTask(plugin, task).schedule();
    }

    @Override
    protected void logError(String message, Throwable error) {
        logger.error(message, error);
    }

    private final class RootCommand implements SimpleCommand {

        private final String name;

        RootCommand(String name) {
            this.name = name;
        }

        @Override
        public void execute(Invocation invocation) {
            VelocityCommandHandler.this.execute(new VelocitySender(invocation.source()), name, invocation.arguments());
        }

        /**
         * Velocity sends no arguments when only a space was typed.
         */
        @Override
        public List<String> suggest(Invocation invocation) {
            String[] args = invocation.arguments();
            return VelocityCommandHandler.this.suggest(new VelocitySender(invocation.source()), name,
                    args.length == 0 ? new String[]{""} : args);
        }
    }
}
