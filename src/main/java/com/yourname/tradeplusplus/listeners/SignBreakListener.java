package com.yourname.tradeplusplus.listeners;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;

/**
 * Handles sign and chest breaking for Trade++ shops.
 * - Owner or admin can break, non-owner is blocked.
 */
public class SignBreakListener implements Listener {

    private final TradePlusPlus plugin;

    public SignBreakListener(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();

        // Check if breaking a shop sign
        if (block.getState() instanceof Sign) {
            Shop shop = plugin.getShopManager().getShopBySign(block.getLocation());
            if (shop == null) return;

            // Owner or admin can remove
            if (player.getUniqueId().equals(shop.getOwnerUUID())
                    || player.hasPermission("tradeplusplus.admin")) {
                plugin.getShopManager().removeShopBySign(block.getLocation());
                plugin.getShopStorage().saveShops(plugin.getShopManager());
                player.sendMessage(plugin.getMessageManager().getMessage("shop-removed"));
            } else {
                event.setCancelled(true);
                player.sendMessage(plugin.getMessageManager().getMessage("cannot-break-sign"));
            }
            return;
        }

        // Check if breaking a shop chest
        Shop chestShop = plugin.getShopManager().getShopByChest(block.getLocation());
        if (chestShop == null) return;

        // Owner or admin can break the chest (removing the shop)
        if (player.getUniqueId().equals(chestShop.getOwnerUUID())
                || player.hasPermission("tradeplusplus.admin")) {
            plugin.getShopManager().removeShopByChest(block.getLocation());
            plugin.getShopStorage().saveShops(plugin.getShopManager());
            player.sendMessage(plugin.getMessageManager().getMessage("shop-removed"));
        } else {
            event.setCancelled(true);
            player.sendMessage(plugin.getMessageManager().getMessage("cannot-break-chest"));
        }
    }
}
