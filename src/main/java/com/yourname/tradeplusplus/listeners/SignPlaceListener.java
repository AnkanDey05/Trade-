package com.yourname.tradeplusplus.listeners;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.utils.SignParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

/**
 * Listens for sign placement and registers Trade++ shops.
 */
public class SignPlaceListener implements Listener {

    private final TradePlusPlus plugin;
    private final NamespacedKey shopKey;

    public SignPlaceListener(TradePlusPlus plugin) {
        this.plugin = plugin;
        this.shopKey = plugin.getShopKey();
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();

        Component line1Component = event.line(0);
        if (line1Component == null) return;

        String line1 = PlainTextComponentSerializer.plainText().serialize(line1Component);
        String identifier = plugin.getConfig().getString("sign-identifier", "[trade]");

        if (!line1.equalsIgnoreCase(identifier)) return;

        // Player wants to create a shop
        if (!player.hasPermission("tradeplusplus.create")) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission-create"));
            return;
        }

        // Check max shops
        if (plugin.getShopManager().hasReachedMaxShops(player.getUniqueId())) {
            int max = plugin.getConfig().getInt("max-shops-per-player", 10);
            player.sendMessage(plugin.getMessageManager().getMessage("max-shops-reached",
                    "max", String.valueOf(max)));
            return;
        }

        // Get all 4 lines as plain text
        String[] lines = new String[4];
        for (int i = 0; i < 4; i++) {
            Component lineComp = event.line(i);
            lines[i] = lineComp != null ? PlainTextComponentSerializer.plainText().serialize(lineComp) : "";
        }

        Block signBlock = event.getBlock();

        // Parse the sign into a Shop
        Shop shop = SignParser.parseSign(lines, signBlock.getLocation(), player, identifier);

        if (shop == null) {
            if (SignParser.findAttachedChest(signBlock.getLocation()) == null) {
                player.sendMessage(plugin.getMessageManager().getMessage("sign-not-on-chest"));
            } else {
                player.sendMessage(plugin.getMessageManager().getMessage("invalid-sign-format"));
            }
            return;
        }

        // Register the shop
        plugin.getShopManager().addShop(shop);

        // Tag the sign block with PDC
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            Block block = shop.getSignLocation().getBlock();
            if (block.getState() instanceof Sign sign) {
                PersistentDataContainer pdc = sign.getPersistentDataContainer();
                pdc.set(shopKey, PersistentDataType.STRING, shop.getOwnerUUID().toString());
                sign.update();
            }
        });

        // Format the sign display
        formatShopSign(event, shop);

        // Save shops
        plugin.getShopStorage().saveShops(plugin.getShopManager());

        player.sendMessage(plugin.getMessageManager().getMessage("shop-created"));
    }

    /**
     * Format the sign lines for a newly created shop.
     * Uses overflow-aware text for Selling/Price lines.
     */
    private void formatShopSign(SignChangeEvent event, Shop shop) {
        // Line 1: Trade++
        event.line(0, Component.text("§6§lTrade++"));

        // Line 2: Selling: <display> — drop prefix if too long
        String offerText = shop.isCustom()
                ? shop.getCustomOfferName()
                : shop.getOfferAmount() + "x " + shop.getOfferDisplayName();
        String sellingLine = SignParser.fitsOnSign("Selling: ", offerText);
        event.line(1, Component.text("§a" + sellingLine));

        // Line 3: Price: <display> — drop prefix if too long
        String priceText = shop.getPriceAmount() + "x " + SignParser.formatMaterialName(shop.getPriceMaterial());
        String priceLine = SignParser.fitsOnSign("Price: ", priceText);
        event.line(2, Component.text("§c" + priceLine));

        // Line 4: Stock status
        int stock = SignParser.countStock(shop);
        if (stock >= shop.getOfferAmount()) {
            event.line(3, Component.text("§a✔ In Stock"));
        } else {
            event.line(3, Component.text("§c✖ Out of Stock"));
        }
    }
}
