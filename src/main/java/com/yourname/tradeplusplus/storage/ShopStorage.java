package com.yourname.tradeplusplus.storage;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.shop.ShopManager;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.UUID;
import java.util.logging.Level;

/**
 * Handles loading and saving shop data to shops.yml.
 */
public class ShopStorage {

    private final TradePlusPlus plugin;
    private final File file;

    public ShopStorage(TradePlusPlus plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "shops.yml");
    }

    /**
     * Load all shops from shops.yml into the ShopManager.
     */
    public void loadShops(ShopManager manager) {
        if (!file.exists()) {
            plugin.getLogger().info("No shops.yml found, starting fresh.");
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("shops");
        if (section == null) return;

        int loaded = 0;
        int skipped = 0;

        for (String key : section.getKeys(false)) {
            try {
                ConfigurationSection shopSection = section.getConfigurationSection(key);
                if (shopSection == null) continue;

                String ownerStr = shopSection.getString("owner");
                String ownerName = shopSection.getString("owner-name", "Unknown");
                int offerAmount = shopSection.getInt("offer-amount", 1);
                String priceMatStr = shopSection.getString("price-material");
                int priceAmount = shopSection.getInt("price-amount", 1);
                String chestLocStr = shopSection.getString("chest-location");
                boolean isCustom = shopSection.getBoolean("is-custom", false);
                String customOfferName = shopSection.getString("custom-offer-name", null);
                int pendingEarnings = shopSection.getInt("pending-earnings", 0);

                if (ownerStr == null || priceMatStr == null || chestLocStr == null) {
                    plugin.getLogger().warning("Skipping shop " + key + ": missing data.");
                    skipped++;
                    continue;
                }

                UUID ownerUUID = UUID.fromString(ownerStr);
                Material priceMaterial = Material.matchMaterial(priceMatStr);

                if (priceMaterial == null) {
                    plugin.getLogger().warning("Skipping shop " + key + ": invalid price material.");
                    skipped++;
                    continue;
                }

                // For normal shops, offer-material is required
                Material offerMaterial = null;
                if (!isCustom) {
                    String offerMatStr = shopSection.getString("offer-material");
                    if (offerMatStr == null) {
                        plugin.getLogger().warning("Skipping shop " + key + ": missing offer material.");
                        skipped++;
                        continue;
                    }
                    offerMaterial = Material.matchMaterial(offerMatStr);
                    if (offerMaterial == null) {
                        plugin.getLogger().warning("Skipping shop " + key + ": invalid offer material.");
                        skipped++;
                        continue;
                    }
                }

                Location signLoc = parseLocation(key);
                Location chestLoc = parseLocation(chestLocStr);

                if (signLoc == null || chestLoc == null) {
                    plugin.getLogger().warning("Skipping shop " + key + ": invalid location.");
                    skipped++;
                    continue;
                }

                // Validate that the sign block still exists
                Block signBlock = signLoc.getBlock();
                if (!(signBlock.getState() instanceof Sign)) {
                    plugin.getLogger().warning("Skipping shop " + key + ": sign no longer exists.");
                    skipped++;
                    continue;
                }

                // Validate that the chest block still exists
                Block chestBlock = chestLoc.getBlock();
                if (!(chestBlock.getState() instanceof org.bukkit.block.Chest)) {
                    plugin.getLogger().warning("Skipping shop " + key + ": chest no longer exists.");
                    skipped++;
                    continue;
                }

                Shop shop = new Shop(ownerUUID, ownerName, signLoc, chestLoc,
                        offerMaterial, offerAmount, priceMaterial, priceAmount,
                        isCustom, customOfferName, pendingEarnings);
                manager.addShop(shop);
                loaded++;
            } catch (Exception e) {
                plugin.getLogger().log(Level.WARNING, "Error loading shop " + key, e);
                skipped++;
            }
        }

        plugin.getLogger().info("Loaded " + loaded + " shops. Skipped " + skipped + ".");
    }

    /**
     * Save all shops from the ShopManager to shops.yml.
     */
    public void saveShops(ShopManager manager) {
        YamlConfiguration config = buildConfig(manager);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                config.save(file);
            } catch (IOException e) {
                plugin.getLogger().log(Level.SEVERE, "Failed to save shops.yml!", e);
            }
        });
    }

    /**
     * Save shops synchronously (used during plugin disable).
     */
    public void saveShopsSync(ShopManager manager) {
        YamlConfiguration config = buildConfig(manager);

        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to save shops.yml!", e);
        }
    }

    private YamlConfiguration buildConfig(ShopManager manager) {
        YamlConfiguration config = new YamlConfiguration();

        for (Shop shop : manager.getAllShops()) {
            String key = "shops." + Shop.formatLocation(shop.getSignLocation());
            config.set(key + ".owner", shop.getOwnerUUID().toString());
            config.set(key + ".owner-name", shop.getOwnerName());
            config.set(key + ".offer-amount", shop.getOfferAmount());
            config.set(key + ".price-material", shop.getPriceMaterial().name());
            config.set(key + ".price-amount", shop.getPriceAmount());
            config.set(key + ".chest-location", Shop.formatLocation(shop.getChestLocation()));
            config.set(key + ".is-custom", shop.isCustom());
            config.set(key + ".pending-earnings", shop.getPendingEarnings());

            if (shop.isCustom()) {
                config.set(key + ".custom-offer-name", shop.getCustomOfferName());
            } else {
                config.set(key + ".offer-material", shop.getOfferMaterial().name());
            }
        }

        return config;
    }

    private Location parseLocation(String str) {
        if (str == null || str.isEmpty()) return null;
        String[] parts = str.split(",");
        if (parts.length != 4) return null;

        try {
            World world = Bukkit.getWorld(parts[0]);
            if (world == null) return null;
            int x = Integer.parseInt(parts[1]);
            int y = Integer.parseInt(parts[2]);
            int z = Integer.parseInt(parts[3]);
            return new Location(world, x, y, z);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
