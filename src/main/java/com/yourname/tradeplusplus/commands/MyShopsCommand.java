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
import java.util.List;

/**
 * /myshops — opens a GUI showing all shops owned by the player with stock and earnings.
 */
public class MyShopsCommand implements CommandExecutor, TabCompleter {

    private final TradePlusPlus plugin;

    public MyShopsCommand(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        List<Shop> shops = plugin.getShopManager().getShopsByOwner(player.getUniqueId());

        if (shops.isEmpty()) {
            player.sendMessage("§7You don't own any shops.");
            return true;
        }

        // Calculate GUI size
        int size = Math.min(54, ((shops.size() - 1) / 9 + 1) * 9);

        String title = "§6Trade++ §7| §fMy Shops (" + shops.size() + ")";
        Inventory gui = Bukkit.createInventory(null, size, title);

        for (int i = 0; i < shops.size() && i < size; i++) {
            Shop shop = shops.get(i);
            int stock = SignParser.countStock(shop);
            boolean inStock = stock >= shop.getOfferAmount();
            int earnings = shop.getPendingEarnings();
            String priceName = SignParser.formatMaterialName(shop.getPriceMaterial());

            // Use the actual offer material as icon, or PAPER for custom
            Material icon = shop.isCustom() ? Material.PAPER : shop.getOfferMaterial();
            ItemStack item = new ItemStack(icon, Math.max(1, Math.min(64, shop.getOfferAmount())));
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName("§e§l" + shop.getOfferDisplayName()
                        + (shop.isCustom() ? " §8(Custom)" : ""));

                List<String> lore = new ArrayList<>();
                lore.add("");
                lore.add("§7Selling: §a" + shop.getOfferAmount() + "x " + shop.getOfferDisplayName());
                lore.add("§7Price: §c" + shop.getPriceAmount() + "x " + priceName);
                lore.add("");

                // Stock info
                String stockColor = inStock ? "§a" : "§c";
                lore.add("§7Stock: " + stockColor + stock + " items"
                        + (inStock ? " §a(In Stock)" : " §c(Out of Stock!)"));

                // Earnings info
                if (earnings > 0) {
                    lore.add("§7Earnings: §e" + earnings + "x " + priceName);
                    lore.add("§8Right-click your sign to collect");
                } else {
                    lore.add("§7Earnings: §8None");
                }

                lore.add("");
                lore.add("§7Location: §f" + shop.getSignLocationString());
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            gui.setItem(i, item);
        }

        // Register as view-only GUI
        plugin.getShopGui().registerViewOnlyGui(gui);
        player.openInventory(gui);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
