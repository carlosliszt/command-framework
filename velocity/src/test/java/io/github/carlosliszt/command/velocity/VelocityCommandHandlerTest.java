/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.velocity;

import com.velocitypowered.api.command.CommandManager;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import com.velocitypowered.api.proxy.server.ServerInfo;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Param;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.slf4j.Logger;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Commands as Velocity calls them.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
class VelocityCommandHandlerTest {

    @SuppressWarnings("unused")
    public static class Commands {
        @Command(names = "where")
        public void where(Player player, @Param(name = "server") RegisteredServer server) {
            player.sendMessage(Component.text(server.getServerInfo().getName()));
        }
    }

    @Test
    void runsAndSuggests() {
        ProxyServer proxy = mock(ProxyServer.class);
        CommandManager manager = mock(CommandManager.class);
        CommandMeta.Builder builder = mock(CommandMeta.Builder.class, RETURNS_SELF);
        RegisteredServer lobby = mock(RegisteredServer.class);
        when(builder.build()).thenReturn(mock(CommandMeta.class));
        when(manager.metaBuilder("where")).thenReturn(builder);
        when(proxy.getCommandManager()).thenReturn(manager);
        when(proxy.getServer("lobby")).thenReturn(Optional.of(lobby));
        when(proxy.getAllServers()).thenReturn(List.of(lobby));
        when(lobby.getServerInfo()).thenReturn(new ServerInfo("lobby", new InetSocketAddress("127.0.0.1", 1)));

        VelocityCommandHandler handler = new VelocityCommandHandler(proxy, this, mock(Logger.class));
        handler.registerCommands(new Commands());
        ArgumentCaptor<com.velocitypowered.api.command.Command> captor = ArgumentCaptor.forClass(com.velocitypowered.api.command.Command.class);
        verify(manager).register(any(CommandMeta.class), captor.capture());
        SimpleCommand command = (SimpleCommand) captor.getValue();

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        command.execute(invocation(player, "lobby"));
        verify(player).sendMessage(Component.text("lobby"));
        assertEquals(List.of("lobby"), command.suggest(invocation(player)));
        assertEquals(List.of(), command.suggest(invocation(player, "x")));

        CommandSource console = mock(CommandSource.class);
        command.execute(invocation(console, "lobby"));
        verify(console).sendMessage(Component.text("Only players can use this command.", NamedTextColor.RED));

        handler.unregisterCommands();
        verify(manager).unregister("where");
    }

    private static SimpleCommand.Invocation invocation(CommandSource source, String... args) {
        SimpleCommand.Invocation invocation = mock(SimpleCommand.Invocation.class);
        when(invocation.source()).thenReturn(source);
        when(invocation.arguments()).thenReturn(args);
        return invocation;
    }
}
