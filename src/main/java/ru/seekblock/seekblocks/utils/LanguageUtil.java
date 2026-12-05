package ru.seekblock.seekblocks.utils;

import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import ru.seekblock.seekblocks.SeekBlocks;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class LanguageUtil {

    private static final Map<String, YamlConfiguration> CACHE = new HashMap<>();
    private static String currentLang;

    private LanguageUtil() {
    }

    public static void reload(SeekBlocks plugin) {
        CACHE.clear();
        currentLang = plugin.getConfig().getString("lang", "en");

        File langDir = new File(plugin.getDataFolder(), "lang");
        if (!langDir.exists() && !langDir.mkdirs()) {
            plugin.getLogger().warning("Не удалось создать папку lang/");
        }

        for (String code : new String[]{"en", "ru"}) {
            File file = new File(langDir, code + ".yml");
            if (!file.exists()) {
                plugin.saveResource("lang/" + code + ".yml", false);
            }
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);

            InputStream in = plugin.getResource("lang/" + code + ".yml");
            if (in != null) {
                cfg.setDefaults(YamlConfiguration.loadConfiguration(
                        new InputStreamReader(in, StandardCharsets.UTF_8)));
            }
            CACHE.put(code, cfg);
        }
    }

    public static void send(SeekBlocks plugin, CommandSender sender, String key, String... args) {
        ensureLoaded(plugin);
        String message = getRaw(currentLang, key);
        for (int i = 0; i < args.length; i++) {
            message = message.replace("{" + i + "}", args[i]);
        }
        sender.sendMessage(message);
    }

    public static void send(SeekBlocks plugin, Player player, String key, String... args) {
        send(plugin, (CommandSender) player, key, args);
    }

    public static void sendHelp(SeekBlocks plugin, CommandSender sender) {
        ensureLoaded(plugin);
        String[] keys = {"header", "reload", "add", "remove", "list", "help"};
        for (String k : keys) {
            sender.sendMessage(getRaw(currentLang, "help." + k));
        }
    }

    private static String getRaw(String lang, String key) {
        YamlConfiguration cfg = CACHE.getOrDefault(lang, CACHE.get("en"));
        if (cfg == null) {
            return "§6Message not found: " + key;
        }
        String value = cfg.getString(key);
        if (value == null && !"en".equals(lang)) {
            YamlConfiguration en = CACHE.get("en");
            if (en != null) {
                value = en.getString(key);
            }
        }
        return value != null ? value : "§6Message not found: " + key;
    }

    private static void ensureLoaded(SeekBlocks plugin) {
        if (CACHE.isEmpty()) {
            reload(plugin);
        }
    }
}