package ru.seekblock.seekblocks.command;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;
import ru.seekblock.seekblocks.SeekBlocks;
import ru.seekblock.seekblocks.utils.LanguageUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class SkCommand implements TabExecutor {

    private final SeekBlocks plugin;

    public SkCommand(SeekBlocks plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("seekblocks.admin")) {
            LanguageUtil.send(plugin, sender, "no-permission");
            return true;
        }

        if (args.length == 0) {
            LanguageUtil.sendHelp(plugin, sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "reload":
                plugin.getConfigManager().reloadConfig();
                LanguageUtil.reload(plugin);
                LanguageUtil.send(plugin, sender, "reload-success");
                break;

            case "add":
                if (args.length < 2) {
                    LanguageUtil.send(plugin, sender, "usage-add");
                    return true;
                }

                String blockName = args[1].toUpperCase();
                Material material = Material.matchMaterial(blockName);

                if (material == null) {
                    LanguageUtil.send(plugin, sender, "block-not-found", blockName);
                    return true;
                }

                if (!material.isBlock()) {
                    LanguageUtil.send(plugin, sender, "not-a-block", blockName);
                    return true;
                }

                if (material.name().contains("WATER") || material.name().contains("LAVA") ||
                        material.name().contains("BUBBLE") || material.name().contains("PORTAL")) {
                    LanguageUtil.send(plugin, sender, "cannot-add-fluid");
                    return true;
                }

                List<String> allowedBlocks = plugin.getConfig().getStringList("allowed-blocks");
                if (allowedBlocks.contains(material.name())) {
                    LanguageUtil.send(plugin, sender, "block-already-exists", material.name());
                    return true;
                }

                allowedBlocks.add(material.name());
                plugin.getConfig().set("allowed-blocks", allowedBlocks);
                plugin.saveConfig();
                plugin.getConfigManager().reloadConfig();

                LanguageUtil.send(plugin, sender, "block-added", material.name());
                break;

            case "remove":
                if (args.length < 2) {
                    LanguageUtil.send(plugin, sender, "usage-remove");
                    return true;
                }

                String removeBlock = args[1].toUpperCase();
                List<String> currentBlocks = plugin.getConfig().getStringList("allowed-blocks");

                if (!currentBlocks.contains(removeBlock)) {
                    LanguageUtil.send(plugin, sender, "block-not-in-config", removeBlock);
                    return true;
                }

                currentBlocks.remove(removeBlock);
                plugin.getConfig().set("allowed-blocks", currentBlocks);
                plugin.saveConfig();
                plugin.getConfigManager().reloadConfig();

                LanguageUtil.send(plugin, sender, "block-removed", removeBlock);
                break;

            case "list":
                List<String> blocks = plugin.getConfig().getStringList("allowed-blocks");
                LanguageUtil.send(plugin, sender, "allowed-blocks-header", String.valueOf(blocks.size()));
                for (String block : blocks) {
                    sender.sendMessage("§7- §f" + block);
                }
                break;

            case "help":
            default:
                LanguageUtil.sendHelp(plugin, sender);
                break;
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!sender.hasPermission("seekblocks.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            return StringUtil.copyPartialMatches(args[0], Arrays.asList("reload", "add", "remove", "list", "help"), new ArrayList<>());
        }

        if (args.length == 2) {
            if (args[0].equalsIgnoreCase("add")) {
                return StringUtil.copyPartialMatches(args[1], getAllBlockMaterials(), new ArrayList<>());
            }

            if (args[0].equalsIgnoreCase("remove")) {
                List<String> currentBlocks = plugin.getConfig().getStringList("allowed-blocks");
                return StringUtil.copyPartialMatches(args[1], currentBlocks, new ArrayList<>());
            }
        }

        return Collections.emptyList();
    }

    private List<String> getAllBlockMaterials() {
        return Arrays.stream(Material.values())
                .filter(Material::isBlock)
                .filter(m -> !m.name().contains("WATER"))
                .filter(m -> !m.name().contains("LAVA"))
                .filter(m -> !m.name().contains("BUBBLE"))
                .filter(m -> !m.name().contains("PORTAL"))
                .filter(m -> !m.name().contains("AIR"))
                .filter(m -> !m.name().contains("STRUCTURE"))
                .filter(m -> !m.name().contains("COMMAND"))
                .filter(m -> !m.name().contains("BARRIER"))
                .filter(m -> !m.name().contains("LIGHT"))
                .map(Material::name)
                .sorted()
                .collect(Collectors.toList());
    }
}