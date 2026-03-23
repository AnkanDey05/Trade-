package com.yourname.tradeplusplus.commands;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.utils.SignParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /trade nearby — opens a GUI showing all shops within 50 blocks.
 */
public class TradeNearbyCommand implements CommandExecutor, TabCompleter {

    private final TradePlusPlus plugin;

    public TradeNearbyCommand(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        if (args.length == 0 || !args[0].equalsIgnoreCase("nearby")) {
            player.sendMessage("§cUsage: /trade nearby");
            return true;
        }

        List<Shop> nearby = plugin.getShopManager().getNearbyShops(player.getLocation(), 50);

        if (nearby.isEmpty()) {
            player.sendMessage("§7No Trade++ shops found within 50 blocks.");
            return true;
        }

        // Sort by distance
        nearby.sort((a, b) -> {
            double distA = a.getSignLocation().distanceSquared(player.getLocation());
            double distB = b.getSignLocation().distanceSquared(player.getLocation());
            return Double.compare(distA, distB);
        });

        // Calculate GUI size (9-slot rows, max 54)
        int size = Math.min(54, ((nearby.size() - 1) / 9 + 1) * 9);

        String title = "§6Trade++ §7| §fNearby Shops (" + nearby.size() + ")";
        Inventory gui = Bukkit.createInventory(null, size, title);

        for (int i = 0; i < nearby.size() && i < size; i++) {
            Shop shop = nearby.get(i);
            double dist = Math.round(shop.getSignLocation().distance(player.getLocation()));
            int stock = SignParser.countStock(shop);
            boolean inStock = stock >= shop.getOfferAmount();
            String priceName = SignParser.formatMaterialName(shop.getPriceMaterial());

            // Use the actual offer material as icon, or PAPER for custom
            Material icon = shop.isCustom() ? Material.PAPER : shop.getOfferMaterial();
            ItemStack item = new ItemStack(icon, Math.max(1, Math.min(64, shop.getOfferAmount())));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName((inStock ? "§a" : "§c") + shop.getOwnerName() + "'s Shop");
                List<String> lore = new ArrayList<>();
                lore.add("");
                lore.add("§7Selling: §f" + shop.getOfferAmount() + "x " + shop.getOfferDisplayName());
                lore.add("§7Price: §c" + shop.getPriceAmount() + "x " + priceName);
                lore.add("");
                lore.add("§7Distance: §e" + (int) dist + " blocks");
                lore.add("§7Stock: " + (inStock ? "§a✔ In Stock" : "§c✖ Out of Stock"));
                if (shop.isCustom()) lore.add("§8(Custom Item Shop)");
                lore.add("");
                lore.add("§7Location: §f" + shop.getSignLocationString());
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            gui.setItem(i, item);
        }

        // Register the GUI so clicks are cancelled (view-only)
        plugin.getShopGui().registerViewOnlyGui(gui);
        player.openInventory(gui);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            if ("nearby".startsWith(args[0].toLowerCase())) completions.add("nearby");
            return completions;
        }
        return List.of();
    }
}
