package com.yourname.tradeplusplus.utils;

import com.yourname.tradeplusplus.TradePlusPlus;
import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Loads messages from messages.yml and provides placeholder-based retrieval.
 */
public class MessageManager {

    private final TradePlusPlus plugin;
    private YamlConfiguration messagesConfig;

    public MessageManager(TradePlusPlus plugin) {
        this.plugin = plugin;
        loadMessages();
    }

    /**
     * Load or reload messages from messages.yml.
     */
    public void loadMessages() {
        File messagesFile = new File(plugin.getDataFolder(), "messages.yml");

        if (!messagesFile.exists()) {
            plugin.saveResource("messages.yml", false);
        }

        messagesConfig = YamlConfiguration.loadConfiguration(messagesFile);

        // Load defaults from JAR so any missing keys are still available
        InputStream defaultStream = plugin.getResource("messages.yml");
        if (defaultStream != null) {
            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(defaultStream, StandardCharsets.UTF_8));
            messagesConfig.setDefaults(defaults);
        }
    }

    /**
     * Get a message by key with placeholder replacement.
     *
     * @param key          The message key in messages.yml
     * @param placeholders Pairs of placeholder name and value, e.g. "amount", "5", "item", "Diamond"
     * @return The formatted message with colors translated
     */
    public String getMessage(String key, String... placeholders) {
        String message = messagesConfig.getString(key, "§cMissing message: " + key);

        // Replace placeholders
        if (placeholders.length >= 2) {
            for (int i = 0; i < placeholders.length - 1; i += 2) {
                String placeholder = "{" + placeholders[i] + "}";
                String value = placeholders[i + 1];
                message = message.replace(placeholder, value);
            }
        }

        // Translate color codes
        return ChatColor.translateAlternateColorCodes('&', message);
    }
}
