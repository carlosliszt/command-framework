/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.bukkit;

import io.github.carlosliszt.command.annotation.Param;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Commands going through a real Bukkit command map.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
class BukkitCommandHandlerTest {

    public interface CraftServer extends Server {
        SimpleCommandMap getCommandMap();
    }

    private final CraftServer server = mock(CraftServer.class);
    private final Plugin plugin = mock(Plugin.class);
    private final Player bob = player("Bob"), hidden = player("Ghost");
    private final CommandSender console = mock(CommandSender.class);
    private SimpleCommandMap map;

    @SuppressWarnings("unused")
    public static class Commands {
        @io.github.carlosliszt.command.annotation.Command(names = {"poke", "help"})
        public void poke(CommandSender sender, @Param(name = "player") Player target) {
            sender.sendMessage("poked " + target.getName());
        }

        @io.github.carlosliszt.command.annotation.Command(names = "jump")
        public void jump(Player player) {
            player.sendMessage("jumped");
        }
    }

    private static Player player(String name) {
        Player player = mock(Player.class);
        when(player.getName()).thenReturn(name);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        return player;
    }

    @BeforeEach
    void start() throws ReflectiveOperationException {
        Field field = Bukkit.class.getDeclaredField("server");
        field.setAccessible(true);
        field.set(null, server);

        PluginManager plugins = mock(PluginManager.class);
        when(server.getPluginManager()).thenReturn(plugins);
        map = new SimpleCommandMap(server);
        when(server.getCommandMap()).thenReturn(map);
        when(server.getPlayerExact("Bob")).thenReturn(bob);
        when(server.getPlayerExact("Ghost")).thenReturn(hidden);
        doReturn(Arrays.asList(bob, hidden)).when(server).getOnlinePlayers();
        when(plugin.getServer()).thenReturn(server);
        when(plugin.getName()).thenReturn("Test");
        when(plugin.isEnabled()).thenReturn(true);
        when(plugin.getLogger()).thenReturn(Logger.getAnonymousLogger());
        when(bob.canSee(bob)).thenReturn(true);
    }

    @Test
    void runsAndSuggests() {
        new BukkitCommandHandler(plugin).registerCommands(new Commands());

        assertTrue(map.dispatch(console, "poke Bob"));
        verify(console).sendMessage("poked Bob");
        assertTrue(map.dispatch(console, "test:poke Ghost"));
        verify(console).sendMessage("poked Ghost");
        assertEquals(List.of("Bob", "Ghost"), map.tabComplete(console, "poke "));

        map.dispatch(console, "jump");
        verify(console).sendMessage("§cOnly players can use this command.");
        map.dispatch(bob, "jump");
        verify(bob).sendMessage("jumped");
    }

    @Test
    void hiddenPlayersLookOffline() {
        new BukkitCommandHandler(plugin).registerCommands(new Commands());

        assertEquals(List.of("Bob"), map.tabComplete(bob, "poke "));
        map.dispatch(bob, "poke Ghost");
        verify(bob).sendMessage("§cplayer: Ghost was not found.");
        map.dispatch(bob, "poke Nobody");
        verify(bob).sendMessage("§cplayer: Nobody was not found.");
    }

    @Test
    void replacesExistingCommandsAndLeavesNothingBehind() {
        Command original = mock(Command.class);
        when(original.getName()).thenReturn("help");
        when(original.getLabel()).thenReturn("help");
        map.register("help", "other", original);

        BukkitCommandHandler handler = new BukkitCommandHandler(plugin);
        handler.registerCommands(new Commands());
        map.dispatch(console, "help Bob");
        verify(console).sendMessage("poked Bob");

        handler.unregisterCommands();
        for (String name : List.of("poke", "test:poke", "help", "test:help", "jump")) assertNull(map.getCommand(name), name);

        clearInvocations(console);
        new BukkitCommandHandler(plugin).registerCommands(new Commands());
        map.dispatch(console, "poke Bob");
        verify(console).sendMessage(anyString());
    }
}
