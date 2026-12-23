/*
 * Copyright (c) 2026 Carlos Miguel
 * SPDX-License-Identifier: MIT
 */
package io.github.carlosliszt.command.example;

import io.github.carlosliszt.command.CommandException;
import io.github.carlosliszt.command.Sender;
import io.github.carlosliszt.command.annotation.Command;
import io.github.carlosliszt.command.annotation.Flag;
import io.github.carlosliszt.command.annotation.Param;
import io.github.carlosliszt.command.processor.DurationProcessor;

import java.time.Duration;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Commands that work on every platform, since they only use {@link Sender}.
 *
 * @author Carlos Miguel
 * @since 2.0.0
 */
public final class ClanCommands {

    enum Role { MEMBER, OFFICER, LEADER }

    private final Map<String, String> clans = new ConcurrentHashMap<>();

    @Command(names = "clan create", description = "Creates a clan", cooldown = 30)
    public void create(Sender sender, @Param(name = "tag") String tag, @Param(name = "name", concated = true) String name) {
        if (tag.length() > 4) throw new CommandException("§cThe tag can have up to 4 letters.");
        if (clans.putIfAbsent(tag.toUpperCase(), name) != null) throw new CommandException("§cThis tag is taken.");
        sender.sendMessage("§aYou created " + name + " [" + tag.toUpperCase() + "].");
    }

    @Command(names = {"clan list", "clans"}, description = "Lists the clans")
    public void list(Sender sender, @Param(name = "page", def = "1", min = 1) int page) {
        sender.sendMessage("§eClans, page " + page + ":");
        new TreeMap<>(clans).entrySet().stream().skip((page - 1) * 10L).limit(10)
                .forEach(clan -> sender.sendMessage("§7[" + clan.getKey() + "] §f" + clan.getValue()));
    }

    @Command(names = "clan role", description = "Changes the role of a member", permission = "example.clan.role")
    public void role(Sender sender, @Param(name = "member") String member, @Param(name = "role") Role role) {
        sender.sendMessage("§a" + member + " is now " + role.name().toLowerCase() + ".");
    }

    @Command(names = "mute", description = "Mutes a player", permission = "example.mute", async = true)
    public void mute(Sender sender, @Param(name = "player") String player, @Param(name = "time") Duration time, @Flag("s") boolean silent,
                     @Param(name = "reason", concated = true, required = false) String reason) {
        String length = time.equals(DurationProcessor.FOREVER) ? "forever" : "for " + time.getSeconds() + "s";
        sender.sendMessage("§a" + player + " was muted " + length + (reason == null ? "" : ": " + reason) + (silent ? " §7(silent)" : ""));
    }
}
