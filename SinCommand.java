package com.sinsmp;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

public class SinCommand implements CommandExecutor, TabCompleter {

    private final SinSMP plugin;

    public SinCommand(SinSMP plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length >= 4 && args[0].equalsIgnoreCase("class") && args[1].equalsIgnoreCase("set")) {
            Player target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage(ChatColor.RED + "Player not found!");
                return true;
            }

            String sinArg = args[3].equalsIgnoreCase("to") && args.length >= 5 ? args[4] : args[3];
            SinType sin = SinType.fromString(sinArg);

            if (sin == null) {
                sender.sendMessage(ChatColor.RED + "Invalid Sin! Options: Greed, Pride, Envy, Wrath, Sloth, Gluttony, Lust, None");
                return true;
            }

            plugin.setPlayerSin(target, sin);
            sender.sendMessage(ChatColor.GREEN + "Set " + target.getName() + "'s Sin to " + sin.getFormattedName());
            return true;
        }

        sender.sendMessage(ChatColor.RED + "Usage: /sin class set <player> <sin>");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) return List.of("class");
        if (args.length == 2) return List.of("set");
        if (args.length == 3) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
        }
        if (args.length == 4) {
            return Arrays.stream(SinType.values()).map(Enum::name).collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}
