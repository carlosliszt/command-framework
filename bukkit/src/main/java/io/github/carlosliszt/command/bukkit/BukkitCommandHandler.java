/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.bukkit;

import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.Sender;
import io.github.carlosliszt.command.processor.Processors;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginIdentifiableCommand;
import org.bukkit.command.SimpleCommandMap;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.stream.Collectors;

/**
 * Commands on Bukkit, Spigot and Paper, from 1.8.8. They don't need to be in the {@code plugin.yml}.
 *
 * <p>Reads {@link Player} and {@link World} arguments. Players hidden from the sender are treated as offline.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class BukkitCommandHandler extends CommandHandler {

    private final Plugin plugin;
    private final CommandMap commandMap;
    private final Map<String, Command> commands = new HashMap<>();

    public BukkitCommandHandler(Plugin plugin) {
        this.plugin = plugin;
        try {
            Object server = plugin.getServer();
            commandMap = (CommandMap) server.getClass().getMethod("getCommandMap").invoke(server);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("This server has no command map", exception);
        }

        registerProcessor(Player.class, Processors.named(Bukkit::getPlayerExact, sender -> Bukkit.getOnlinePlayers().stream()
                .filter(player -> canSee(sender, player)).map(Player::getName).collect(Collectors.toList()))
                .filter(BukkitCommandHandler::canSee));
        registerProcessor(World.class, Processors.named(Bukkit::getWorld,
                sender -> Bukkit.getWorlds().stream().map(World::getName).collect(Collectors.toList())));
    }

    private static boolean canSee(Sender sender, Player player) {
        return !(sender.getHandle() instanceof Player) || ((Player) sender.getHandle()).canSee(player);
    }

    @Override
    protected Class<?> getPlayerType() {
        return Player.class;
    }

    @Override
    protected void registerRoot(String name, String description) {
        RootCommand command = new RootCommand(name, description);
        Command replaced = knownCommands().remove(name);
        if (replaced != null) plugin.getLogger().warning("/" + name + " was replaced");
        commandMap.register(plugin.getName().toLowerCase(), command);
        commands.put(name, command);
    }

    @Override
    protected void unregisterRoot(String name) {
        Command command = commands.remove(name);
        command.unregister(commandMap);
        Map<String, Command> known = knownCommands();
        known.remove(name, command);
        known.remove(plugin.getName().toLowerCase() + ":" + name, command);
    }

    @SuppressWarnings("unchecked")
    private Map<String, Command> knownCommands() {
        try {
            Field field = SimpleCommandMap.class.getDeclaredField("knownCommands");
            field.setAccessible(true);
            return (Map<String, Command>) field.get(commandMap);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Unknown command map", exception);
        }
    }

    @Override
    protected void runAsync(Runnable task) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin, task);
    }

    @Override
    protected void logError(String message, Throwable error) {
        plugin.getLogger().log(Level.SEVERE, message, error);
    }

    private final class RootCommand extends Command implements PluginIdentifiableCommand {

        RootCommand(String name, String description) {
            super(name);
            setDescription(description);
        }

        @Override
        public boolean execute(CommandSender sender, String label, String[] args) {
            if (plugin.isEnabled()) BukkitCommandHandler.this.execute(new BukkitSender(sender), getName(), args);
            return true;
        }

        @Override
        public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
            return suggest(new BukkitSender(sender), getName(), args);
        }

        @Override
        public Plugin getPlugin() {
            return plugin;
        }
    }
}
