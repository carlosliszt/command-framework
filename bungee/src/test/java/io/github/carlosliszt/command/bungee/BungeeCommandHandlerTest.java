/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.bungee;

import io.github.carlosliszt.command.annotation.Param;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.plugin.PluginManager;
import net.md_5.bungee.api.plugin.TabExecutor;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Commands as BungeeCord calls them.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
class BungeeCommandHandlerTest {

    @SuppressWarnings("unused")
    public static class Commands {
        @io.github.carlosliszt.command.annotation.Command(names = "go")
        public void go(ProxiedPlayer player, @Param(name = "server") ServerInfo server) {
            player.connect(server);
        }
    }

    @Test
    void runsAndSuggests() {
        ProxyServer proxy = mock(ProxyServer.class);
        PluginManager manager = mock(PluginManager.class);
        Plugin plugin = mock(Plugin.class);
        ServerInfo lobby = mock(ServerInfo.class);
        when(plugin.getProxy()).thenReturn(proxy);
        when(proxy.getPluginManager()).thenReturn(manager);
        when(proxy.getServers()).thenReturn(Map.of("lobby", lobby));
        when(proxy.getServerInfo("lobby")).thenReturn(lobby);

        BungeeCommandHandler handler = new BungeeCommandHandler(plugin);
        handler.registerCommands(new Commands());
        ArgumentCaptor<Command> captor = ArgumentCaptor.forClass(Command.class);
        verify(manager).registerCommand(any(), captor.capture());
        Command command = captor.getValue();
        assertEquals("go", command.getName());

        ProxiedPlayer player = mock(ProxiedPlayer.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        command.execute(player, new String[]{"lobby"});
        verify(player).connect(lobby);
        assertEquals(List.of("lobby"), ((TabExecutor) command).onTabComplete(player, new String[]{"L"}));

        CommandSender console = mock(CommandSender.class);
        command.execute(console, new String[]{"lobby"});
        ArgumentCaptor<BaseComponent[]> sent = ArgumentCaptor.forClass(BaseComponent[].class);
        verify(console).sendMessage(sent.capture());
        assertEquals("Only players can use this command.", TextComponent.toPlainText(sent.getValue()));

        handler.unregisterCommands();
        verify(manager).unregisterCommand(command);
    }
}
