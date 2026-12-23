/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.example;

import io.github.carlosliszt.command.CommandHandler;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.bukkit.BukkitCommandHandler;
import io.github.carlosliszt.command.message.Message;
import org.bukkit.GameMode;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Bukkit version of the example.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class BukkitExample extends JavaPlugin {

    private CommandHandler commands;

    @Override
    public void onEnable() {
        commands = new BukkitCommandHandler(this);
        commands.getMessages().set(Message.NO_PERMISSION, "&cThis is only for the staff.");
        commands.registerCommands(new ClanCommands(), this);
    }

    @Override
    public void onDisable() {
        commands.unregisterCommands();
    }

    @Command(names = {"mode", "gm"}, permission = "example.mode")
    public void mode(Player player, @Param(name = "mode") GameMode mode, @Param(name = "player", required = false) Player target) {
        Player changed = target == null ? player : target;
        changed.setGameMode(mode);
        player.sendMessage("§a" + changed.getName() + " is now in " + mode.name().toLowerCase() + ".");
    }

    @Command(names = "world time", permission = "example.world")
    public void time(CommandSender sender, @Param(name = "world") World world, @Param(name = "time", min = 0, max = 24000) long time) {
        world.setTime(time);
        sender.sendMessage("§aTime of " + world.getName() + " changed to " + time + ".");
    }
}
