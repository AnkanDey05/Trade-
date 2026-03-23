package com.yourname.tradeplusplus.gui;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.utils.SignParser;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

/**
 * Builds and manages all Trade++ GUIs:
 * - Normal shop trade GUI (9-slot)
 * - Custom shop browsable GUI (chest-sized, real items)
 * - Owner menu GUI (9-slot: Restock / Collect Earnings / Close)
 */
public class ShopGui implements Listener {

    private final TradePlusPlus plugin;

    // Track active GUIs and their types
    private final Map<Inventory, GuiContext> activeGuis = new HashMap<>();

    private enum GuiType {
        NORMAL_TRADE,     // 9-slot trade GUI for normal shops
        CUSTOM_BROWSE,    // Chest-sized browsable GUI for custom shops
        OWNER_MENU,       // 9-slot owner menu (Restock / Collect / Close)
        VIEW_ONLY         // Read-only display (nearby shops, my shops)
    }

    private record GuiContext(GuiType type, Shop shop) {}

    public ShopGui(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    // ==================== NORMAL SHOP TRADE GUI ====================

    /**
     * Open the standard 9-slot trade GUI for normal shops.
     */
    public void openNormalTradeGui(Player buyer, Shop shop) {
        String title = "§6Trade++ §7| §f" + shop.getOwnerName() + "'s Shop";
        Inventory gui = Bukkit.createInventory(null, 9, title);

        // Slot 0: OFFER item
        ItemStack offerDisplay = new ItemStack(shop.getOfferMaterial(), shop.getOfferAmount());
        ItemMeta offerMeta = offerDisplay.getItemMeta();
        if (offerMeta != null) {
            offerMeta.setDisplayName("§a" + shop.getOfferDisplayName());
            offerMeta.setLore(Arrays.asList(
                    "§7You will receive:",
                    "§a" + shop.getOfferAmount() + "x " + shop.getOfferDisplayName()
            ));
            offerDisplay.setItemMeta(offerMeta);
        }
        gui.setItem(0, offerDisplay);

        // Slot 4: TRADE button
        ItemStack tradeButton = new ItemStack(Material.LIME_STAINED_GLASS_PANE, 1);
        ItemMeta tradeMeta = tradeButton.getItemMeta();
        if (tradeMeta != null) {
            tradeMeta.setDisplayName("§a§lCLICK TO TRADE");
            tradeMeta.setLore(Arrays.asList(
                    "§7Click to trade!",
                    "§eYou pay: §c" + shop.getPriceAmount() + "x " + SignParser.formatMaterialName(shop.getPriceMaterial()),
                    "§eYou get: §a" + shop.getOfferAmount() + "x " + shop.getOfferDisplayName()
            ));
            tradeButton.setItemMeta(tradeMeta);
        }
        gui.setItem(4, tradeButton);

        // Slot 8: PRICE item
        ItemStack priceDisplay = new ItemStack(shop.getPriceMaterial(), shop.getPriceAmount());
        ItemMeta priceMeta = priceDisplay.getItemMeta();
        if (priceMeta != null) {
            priceMeta.setDisplayName("§c" + SignParser.formatMaterialName(shop.getPriceMaterial()));
            priceMeta.setLore(Arrays.asList(
                    "§7You must pay:",
                    "§c" + shop.getPriceAmount() + "x " + SignParser.formatMaterialName(shop.getPriceMaterial())
            ));
            priceDisplay.setItemMeta(priceMeta);
        }
        gui.setItem(8, priceDisplay);

        // Fill remaining with gray panes
        ItemStack filler = createFiller();
        for (int i = 0; i < 9; i++) {
            if (gui.getItem(i) == null) gui.setItem(i, filler);
        }

        activeGuis.put(gui, new GuiContext(GuiType.NORMAL_TRADE, shop));
        buyer.openInventory(gui);
    }

    // ==================== CUSTOM SHOP BROWSABLE GUI ====================

    /**
     * Open a browsable GUI showing actual items from the chest for custom shops.
     * GUI size matches the chest (27 for single, 54 for double).
     */
    public void openCustomBrowseGui(Player buyer, Shop shop) {
        Block chestBlock = shop.getChestLocation().getBlock();
        if (!(chestBlock.getState() instanceof Chest chest)) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("shop-out-of-stock"));
            return;
        }

        Inventory chestInv = chest.getInventory();
        int chestSize = chestInv.getSize(); // 27 for single, 54 for double

        // GUI: same size as chest + 9 for bottom control row
        int guiSize = chestSize + 9;
        if (guiSize > 54) guiSize = 54; // cap at max inventory size

        String title = "§6Trade++ §7| §f" + shop.getOwnerName() + "'s Shop";
        Inventory gui = Bukkit.createInventory(null, guiSize, title);

        // Display actual items from the chest (cloned with buy-lore added)
        String priceName = SignParser.formatMaterialName(shop.getPriceMaterial());
        for (int i = 0; i < chestSize && i < guiSize - 9; i++) {
            ItemStack original = chestInv.getItem(i);
            if (original == null || original.getType() == Material.AIR) continue;

            ItemStack display = original.clone();
            ItemMeta meta = display.getItemMeta();
            if (meta != null) {
                List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
                lore.add(""); // blank line separator
                lore.add("§7Click to buy for §c" + shop.getPriceAmount() + "x " + priceName);
                meta.setLore(lore);
                display.setItemMeta(meta);
            }
            gui.setItem(i, display);
        }

        // Bottom row: decorative + price info
        int bottomRowStart = guiSize - 9;
        ItemStack filler = createFiller();
        for (int i = bottomRowStart; i < guiSize; i++) {
            gui.setItem(i, filler);
        }

        // Center of bottom row: price info
        ItemStack priceInfo = new ItemStack(shop.getPriceMaterial(), shop.getPriceAmount());
        ItemMeta priceMeta = priceInfo.getItemMeta();
        if (priceMeta != null) {
            priceMeta.setDisplayName("§c§lPrice per item");
            priceMeta.setLore(Arrays.asList(
                    "§7Each item costs:",
                    "§c" + shop.getPriceAmount() + "x " + priceName,
                    "",
                    "§7Click any item above to buy it!"
            ));
            priceInfo.setItemMeta(priceMeta);
        }
        gui.setItem(bottomRowStart + 4, priceInfo);

        activeGuis.put(gui, new GuiContext(GuiType.CUSTOM_BROWSE, shop));
        buyer.openInventory(gui);
    }

    // ==================== OWNER MENU GUI ====================

    /**
     * Open the owner menu for managing the shop.
     */
    public void openOwnerMenu(Player owner, Shop shop) {
        String title = "§6Trade++ §7| §fShop Manager";
        Inventory gui = Bukkit.createInventory(null, 9, title);

        ItemStack filler = createFiller();
        for (int i = 0; i < 9; i++) gui.setItem(i, filler);

        // Slot 2: Restock Items (chest icon)
        ItemStack restockBtn = new ItemStack(Material.CHEST, 1);
        ItemMeta restockMeta = restockBtn.getItemMeta();
        if (restockMeta != null) {
            restockMeta.setDisplayName("§a§lRestock Items");
            restockMeta.setLore(Arrays.asList(
                    "§7Open the shop chest to",
                    "§7add or manage stock."
            ));
            restockBtn.setItemMeta(restockMeta);
        }
        gui.setItem(2, restockBtn);

        // Slot 4: Collect Earnings (gold ingot)
        String priceName = SignParser.formatMaterialName(shop.getPriceMaterial());
        ItemStack earningsBtn = new ItemStack(Material.GOLD_INGOT, Math.max(1, Math.min(64, shop.getPendingEarnings())));
        ItemMeta earningsMeta = earningsBtn.getItemMeta();
        if (earningsMeta != null) {
            if (shop.getPendingEarnings() > 0) {
                earningsMeta.setDisplayName("§e§lCollect Earnings");
                earningsMeta.setLore(Arrays.asList(
                        "§7You have earned:",
                        "§a" + shop.getPendingEarnings() + "x " + priceName,
                        "",
                        "§eClick to collect!"
                ));
            } else {
                earningsMeta.setDisplayName("§7§lNo Earnings");
                earningsMeta.setLore(Arrays.asList(
                        "§7No pending earnings.",
                        "§7Sales will appear here."
                ));
            }
            earningsBtn.setItemMeta(earningsMeta);
        }
        gui.setItem(4, earningsBtn);

        // Slot 6: Close (barrier)
        ItemStack closeBtn = new ItemStack(Material.BARRIER, 1);
        ItemMeta closeMeta = closeBtn.getItemMeta();
        if (closeMeta != null) {
            closeMeta.setDisplayName("§c§lClose");
            closeMeta.setLore(List.of("§7Close this menu."));
            closeBtn.setItemMeta(closeMeta);
        }
        gui.setItem(6, closeBtn);

        activeGuis.put(gui, new GuiContext(GuiType.OWNER_MENU, shop));
        owner.openInventory(gui);
    }

    // ==================== LEGACY ENTRY POINT ====================

    /**
     * Route to the correct GUI based on shop type.
     */
    public void openTradeGui(Player buyer, Shop shop) {
        if (shop.isCustom()) {
            openCustomBrowseGui(buyer, shop);
        } else {
            openNormalTradeGui(buyer, shop);
        }
    }

    /**
     * Register an inventory as view-only (clicks are cancelled, no actions).
     * Used by /trade nearby and /myshops.
     */
    public void registerViewOnlyGui(Inventory gui) {
        activeGuis.put(gui, new GuiContext(GuiType.VIEW_ONLY, null));
    }

    // ==================== EVENT HANDLERS ====================

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        Inventory clickedInv = event.getInventory();
        GuiContext ctx = activeGuis.get(clickedInv);
        if (ctx == null) return;

        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) return;

        switch (ctx.type) {
            case NORMAL_TRADE -> handleNormalTradeClick(player, ctx.shop, event.getRawSlot(), clickedInv);
            case CUSTOM_BROWSE -> handleCustomBrowseClick(player, ctx.shop, event.getRawSlot(), clickedInv);
            case OWNER_MENU -> handleOwnerMenuClick(player, ctx.shop, event.getRawSlot(), clickedInv);
            case VIEW_ONLY -> {} // Just cancel the click, no action
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        activeGuis.remove(event.getInventory());
    }

    // ==================== CLICK HANDLERS ====================

    private void handleNormalTradeClick(Player buyer, Shop shop, int slot, Inventory gui) {
        if (slot != 4) return;
        executeNormalTrade(buyer, shop);
    }

    private void handleCustomBrowseClick(Player buyer, Shop shop, int slot, Inventory gui) {
        Block chestBlock = shop.getChestLocation().getBlock();
        if (!(chestBlock.getState() instanceof Chest chest)) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("shop-out-of-stock"));
            buyer.closeInventory();
            return;
        }

        Inventory chestInv = chest.getInventory();
        int chestSize = chestInv.getSize();

        // Only process clicks in the item area (above bottom row)
        if (slot < 0 || slot >= chestSize) return;

        // Check if there's an actual item at this slot in the chest
        ItemStack chestItem = chestInv.getItem(slot);
        if (chestItem == null || chestItem.getType() == Material.AIR) return;

        // Check buyer has enough payment
        if (!hasEnoughItems(buyer.getInventory(), shop.getPriceMaterial(), shop.getPriceAmount())) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("trade-no-items",
                    "item", SignParser.formatMaterialName(shop.getPriceMaterial())));
            return;
        }

        // Execute: remove payment from buyer, give them the chest item, add earnings
        removeItems(buyer.getInventory(), shop.getPriceMaterial(), shop.getPriceAmount());

        // Give the actual item to buyer (preserving all NBT/enchants)
        ItemStack given = chestItem.clone();
        chestInv.setItem(slot, null); // remove from chest

        HashMap<Integer, ItemStack> overflow = buyer.getInventory().addItem(given);
        for (ItemStack drop : overflow.values()) {
            buyer.getWorld().dropItemNaturally(buyer.getLocation(), drop);
        }

        // Earnings go to virtual storage, NOT the chest
        shop.addEarnings(shop.getPriceAmount());

        buyer.sendMessage(plugin.getMessageManager().getMessage("trade-success",
                "amount", "1",
                "item", shop.getOfferDisplayName()));

        // Refresh the GUI to reflect updated chest contents
        buyer.closeInventory();
        plugin.updateShopSign(shop);
        plugin.getShopStorage().saveShops(plugin.getShopManager());

        // Re-open if chest still has stock
        if (SignParser.countStock(shop) > 0) {
            plugin.getServer().getScheduler().runTask(plugin, () -> openCustomBrowseGui(buyer, shop));
        }
    }

    private void handleOwnerMenuClick(Player owner, Shop shop, int slot, Inventory gui) {
        switch (slot) {
            case 2 -> {
                // Restock: open the actual chest
                owner.closeInventory();
                Block chestBlock = shop.getChestLocation().getBlock();
                if (chestBlock.getState() instanceof Chest chest) {
                    plugin.getServer().getScheduler().runTask(plugin, () -> {
                        owner.openInventory(chest.getInventory());
                        owner.sendActionBar(net.kyori.adventure.text.Component.text("§aRestocking your shop chest."));
                    });
                }
            }
            case 4 -> {
                // Collect Earnings
                if (shop.getPendingEarnings() <= 0) {
                    owner.sendMessage("§7No earnings to collect.");
                    return;
                }

                int earnings = shop.getPendingEarnings();
                shop.setPendingEarnings(0);

                // Give the price material items to the owner
                int remaining = earnings;
                while (remaining > 0) {
                    int giveAmount = Math.min(remaining, shop.getPriceMaterial().getMaxStackSize());
                    ItemStack earningItem = new ItemStack(shop.getPriceMaterial(), giveAmount);
                    HashMap<Integer, ItemStack> overflow = owner.getInventory().addItem(earningItem);
                    for (ItemStack drop : overflow.values()) {
                        owner.getWorld().dropItemNaturally(owner.getLocation(), drop);
                    }
                    remaining -= giveAmount;
                }

                owner.sendMessage("§aCollected §f" + earnings + "x "
                        + SignParser.formatMaterialName(shop.getPriceMaterial()) + "§a!");

                plugin.getShopStorage().saveShops(plugin.getShopManager());

                // Refresh the menu to show 0 earnings
                owner.closeInventory();
                plugin.getServer().getScheduler().runTask(plugin, () -> openOwnerMenu(owner, shop));
            }
            case 6 -> {
                // Close
                owner.closeInventory();
            }
        }
    }

    // ==================== NORMAL TRADE EXECUTION ====================

    private void executeNormalTrade(Player buyer, Shop shop) {
        if (!hasEnoughItems(buyer.getInventory(), shop.getPriceMaterial(), shop.getPriceAmount())) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("trade-no-items",
                    "item", SignParser.formatMaterialName(shop.getPriceMaterial())));
            return;
        }

        Block chestBlock = shop.getChestLocation().getBlock();
        if (!(chestBlock.getState() instanceof Chest chest)) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("shop-out-of-stock"));
            buyer.closeInventory();
            return;
        }

        Inventory chestInv = chest.getInventory();

        if (!hasEnoughItems(chestInv, shop.getOfferMaterial(), shop.getOfferAmount())) {
            buyer.sendMessage(plugin.getMessageManager().getMessage("shop-out-of-stock"));
            buyer.closeInventory();
            return;
        }

        // Remove payment from buyer
        removeItems(buyer.getInventory(), shop.getPriceMaterial(), shop.getPriceAmount());

        // Remove offer items from chest
        removeItems(chestInv, shop.getOfferMaterial(), shop.getOfferAmount());

        // Give offer items to buyer
        HashMap<Integer, ItemStack> overflow = buyer.getInventory().addItem(
                new ItemStack(shop.getOfferMaterial(), shop.getOfferAmount()));
        for (ItemStack drop : overflow.values()) {
            buyer.getWorld().dropItemNaturally(buyer.getLocation(), drop);
        }

        // Earnings go to virtual storage, NOT the chest
        shop.addEarnings(shop.getPriceAmount());

        buyer.sendMessage(plugin.getMessageManager().getMessage("trade-success",
                "amount", String.valueOf(shop.getOfferAmount()),
                "item", shop.getOfferDisplayName()));

        plugin.updateShopSign(shop);
        plugin.getShopStorage().saveShops(plugin.getShopManager());
    }

    // ==================== UTILITY METHODS ====================

    private boolean hasEnoughItems(Inventory inventory, Material material, int amount) {
        int count = 0;
        for (ItemStack item : inventory.getContents()) {
            if (item != null && item.getType() == material) count += item.getAmount();
        }
        return count >= amount;
    }

    private void removeItems(Inventory inventory, Material material, int amount) {
        int remaining = amount;
        ItemStack[] contents = inventory.getContents();
        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (item != null && item.getType() == material) {
                if (item.getAmount() <= remaining) {
                    remaining -= item.getAmount();
                    inventory.setItem(i, null);
                } else {
                    item.setAmount(item.getAmount() - remaining);
                    remaining = 0;
                }
            }
        }
    }

    private ItemStack createFiller() {
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE, 1);
        ItemMeta meta = filler.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(" ");
            filler.setItemMeta(meta);
        }
        return filler;
    }
}
