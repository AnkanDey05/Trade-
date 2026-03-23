package com.yourname.tradeplusplus.listeners;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Handles right-click interactions on Trade++ shop signs.
 * - Owner: opens owner menu (Restock / Collect Earnings)
 * - Non-owner: opens trade GUI
 */
public class SignClickListener implements Listener {

    private final TradePlusPlus plugin;

    public SignClickListener(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Block block = event.getClickedBlock();
        if (block == null) return;
        if (!(block.getState() instanceof Sign)) return;

        Shop shop = plugin.getShopManager().getShopBySign(block.getLocation());
        if (shop == null) return;

        Player player = event.getPlayer();
        event.setCancelled(true);

        // Update sign stock status
        plugin.updateShopSign(shop);

        // Owner: open owner menu
        if (player.getUniqueId().equals(shop.getOwnerUUID())) {
            plugin.getShopGui().openOwnerMenu(player, shop);
            return;
        }

        // Non-owner: open trade GUI
        if (!player.hasPermission("tradeplusplus.trade")) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission-trade"));
            return;
        }

        if (!plugin.getConfig().getBoolean("allow-own-shop-trade", false)
                && player.getUniqueId().equals(shop.getOwnerUUID())) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-own-shop-trade"));
            return;
        }

        plugin.getShopGui().openTradeGui(player, shop);
    }

    /**
     * When the owner closes the chest (after restocking), update the sign status.
     */
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player)) return;
        if (event.getInventory().getLocation() == null) return;

        Shop shop = plugin.getShopManager().getShopByChest(event.getInventory().getLocation());
        if (shop == null) return;

        plugin.getServer().getScheduler().runTask(plugin, () -> plugin.updateShopSign(shop));
    }
}
