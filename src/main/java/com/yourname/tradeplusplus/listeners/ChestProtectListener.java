package com.yourname.tradeplusplus.listeners;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Blocks unauthorized players from opening protected shop chests.
 */
public class ChestProtectListener implements Listener {

    private final TradePlusPlus plugin;

    public ChestProtectListener(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        // Only protect chest blocks
        if (!isChestMaterial(block)) return;

        Shop shop = plugin.getShopManager().getShopByChest(block.getLocation());
        if (shop == null) return;

        Player player = event.getPlayer();

        // Owner and admins can access directly
        if (player.getUniqueId().equals(shop.getOwnerUUID())
                || player.hasPermission("tradeplusplus.admin")) {
            return;
        }

        // Block non-owner access
        event.setCancelled(true);
        player.sendActionBar(Component.text("⚠ This chest belongs to a Trade++ shop. Use the sign to trade.")
                .color(NamedTextColor.RED));
    }

    private boolean isChestMaterial(Block block) {
        return switch (block.getType()) {
            case CHEST, TRAPPED_CHEST -> true;
            default -> false;
        };
    }
}
