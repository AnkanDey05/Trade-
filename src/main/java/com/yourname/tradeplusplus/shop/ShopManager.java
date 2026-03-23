package com.yourname.tradeplusplus.shop;

import com.yourname.tradeplusplus.TradePlusPlus;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory shop registry with CRUD operations.
 */
public class ShopManager {

    private final TradePlusPlus plugin;
    private final Map<Location, Shop> shopsBySign = new ConcurrentHashMap<>();
    private final Map<Location, Shop> shopsByChest = new ConcurrentHashMap<>();

    public ShopManager(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    /**
     * Register a new shop.
     */
    public void addShop(Shop shop) {
        shopsBySign.put(normalizeLocation(shop.getSignLocation()), shop);
        shopsByChest.put(normalizeLocation(shop.getChestLocation()), shop);
    }

    /**
     * Remove a shop by its sign location.
     */
    public Shop removeShopBySign(Location signLocation) {
        Shop shop = shopsBySign.remove(normalizeLocation(signLocation));
        if (shop != null) {
            shopsByChest.remove(normalizeLocation(shop.getChestLocation()));
        }
        return shop;
    }

    /**
     * Remove a shop by its chest location.
     */
    public Shop removeShopByChest(Location chestLocation) {
        Shop shop = shopsByChest.remove(normalizeLocation(chestLocation));
        if (shop != null) {
            shopsBySign.remove(normalizeLocation(shop.getSignLocation()));
        }
        return shop;
    }

    /**
     * Get a shop by its sign location.
     */
    public Shop getShopBySign(Location signLocation) {
        return shopsBySign.get(normalizeLocation(signLocation));
    }

    /**
     * Get a shop by its chest location.
     */
    public Shop getShopByChest(Location chestLocation) {
        return shopsByChest.get(normalizeLocation(chestLocation));
    }

    /**
     * Check if a location is a protected shop chest.
     */
    public boolean isShopChest(Location chestLocation) {
        return shopsByChest.containsKey(normalizeLocation(chestLocation));
    }

    /**
     * Check if a location is a shop sign.
     */
    public boolean isShopSign(Location signLocation) {
        return shopsBySign.containsKey(normalizeLocation(signLocation));
    }

    /**
     * Get all shops owned by a specific player.
     */
    public List<Shop> getShopsByOwner(UUID ownerUUID) {
        List<Shop> owned = new ArrayList<>();
        for (Shop shop : shopsBySign.values()) {
            if (shop.getOwnerUUID().equals(ownerUUID)) {
                owned.add(shop);
            }
        }
        return owned;
    }

    /**
     * Count shops owned by a specific player.
     */
    public int getShopCount(UUID ownerUUID) {
        int count = 0;
        for (Shop shop : shopsBySign.values()) {
            if (shop.getOwnerUUID().equals(ownerUUID)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Check if a player has reached the maximum shop limit.
     */
    public boolean hasReachedMaxShops(UUID ownerUUID) {
        int max = plugin.getConfig().getInt("max-shops-per-player", 10);
        if (max <= 0) return false; // unlimited
        return getShopCount(ownerUUID) >= max;
    }

    /**
     * Get all shops within a given radius of a location.
     */
    public List<Shop> getNearbyShops(Location center, double radius) {
        List<Shop> nearby = new ArrayList<>();
        double radiusSq = radius * radius;
        for (Shop shop : shopsBySign.values()) {
            Location signLoc = shop.getSignLocation();
            if (signLoc.getWorld() != null && signLoc.getWorld().equals(center.getWorld())) {
                if (signLoc.distanceSquared(center) <= radiusSq) {
                    nearby.add(shop);
                }
            }
        }
        return nearby;
    }

    /**
     * Get all registered shops.
     */
    public Collection<Shop> getAllShops() {
        return Collections.unmodifiableCollection(shopsBySign.values());
    }

    /**
     * Clear all shops (used during reload).
     */
    public void clearAll() {
        shopsBySign.clear();
        shopsByChest.clear();
    }

    /**
     * Normalize a location to block coordinates for consistent map lookups.
     */
    private Location normalizeLocation(Location loc) {
        return new Location(loc.getWorld(), loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
    }
}
