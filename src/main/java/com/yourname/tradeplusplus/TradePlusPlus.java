package com.yourname.tradeplusplus;

import com.yourname.tradeplusplus.commands.MyShopsCommand;
import com.yourname.tradeplusplus.commands.SellCommand;
import com.yourname.tradeplusplus.commands.TradeNearbyCommand;
import com.yourname.tradeplusplus.commands.TppCommand;
import com.yourname.tradeplusplus.gui.ShopGui;
import com.yourname.tradeplusplus.listeners.*;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.shop.ShopManager;
import com.yourname.tradeplusplus.storage.ShopStorage;
import com.yourname.tradeplusplus.utils.MessageManager;
import com.yourname.tradeplusplus.utils.SignParser;
import net.kyori.adventure.text.Component;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin class for TradePlusPlus.
 */
public class TradePlusPlus extends JavaPlugin {

    private ShopManager shopManager;
    private ShopStorage shopStorage;
    private MessageManager messageManager;
    private ShopGui shopGui;
    private NamespacedKey shopKey;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        shopKey = new NamespacedKey(this, "tradeplusplus-shop");

        messageManager = new MessageManager(this);
        shopManager = new ShopManager(this);
        shopStorage = new ShopStorage(this);
        shopGui = new ShopGui(this);

        shopStorage.loadShops(shopManager);

        // Update all signs on startup to reflect current stock
        for (Shop shop : shopManager.getAllShops()) {
            updateShopSign(shop);
        }

        getServer().getPluginManager().registerEvents(new SignPlaceListener(this), this);
        getServer().getPluginManager().registerEvents(new SignClickListener(this), this);
        getServer().getPluginManager().registerEvents(new SignBreakListener(this), this);
        getServer().getPluginManager().registerEvents(new ChestProtectListener(this), this);
        getServer().getPluginManager().registerEvents(shopGui, this);

        // Register /tpp command
        TppCommand tppCommand = new TppCommand(this);
        PluginCommand tppCmd = getCommand("tradeplusplus");
        if (tppCmd != null) {
            tppCmd.setExecutor(tppCommand);
            tppCmd.setTabCompleter(tppCommand);
        }

        // Register /sell command
        SellCommand sellCommand = new SellCommand(this);
        PluginCommand sellCmd = getCommand("sell");
        if (sellCmd != null) {
            sellCmd.setExecutor(sellCommand);
            sellCmd.setTabCompleter(sellCommand);
        }

        // Register /trade command
        TradeNearbyCommand tradeNearbyCommand = new TradeNearbyCommand(this);
        PluginCommand tradeCmd = getCommand("trade");
        if (tradeCmd != null) {
            tradeCmd.setExecutor(tradeNearbyCommand);
            tradeCmd.setTabCompleter(tradeNearbyCommand);
        }

        // Register /myshops command
        MyShopsCommand myShopsCommand = new MyShopsCommand(this);
        PluginCommand myShopsCmd = getCommand("myshops");
        if (myShopsCmd != null) {
            myShopsCmd.setExecutor(myShopsCommand);
            myShopsCmd.setTabCompleter(myShopsCommand);
        }

        getLogger().info("TradePlusPlus enabled! " + shopManager.getAllShops().size() + " shops loaded.");
    }

    @Override
    public void onDisable() {
        if (shopStorage != null && shopManager != null) {
            shopStorage.saveShopsSync(shopManager);
        }
        getLogger().info("TradePlusPlus disabled. All shops saved.");
    }

    public ShopManager getShopManager() { return shopManager; }
    public ShopStorage getShopStorage() { return shopStorage; }
    public MessageManager getMessageManager() { return messageManager; }
    public ShopGui getShopGui() { return shopGui; }
    public NamespacedKey getShopKey() { return shopKey; }

    /**
     * Update a shop sign to reflect current stock status.
     * Uses overflow-aware text for Selling/Price lines.
     */
    public void updateShopSign(Shop shop) {
        Block block = shop.getSignLocation().getBlock();
        if (!(block.getState() instanceof Sign sign)) return;

        var side = sign.getSide(Side.FRONT);

        // Line 1: Trade++
        side.line(0, Component.text("§6§lTrade++"));

        // Line 2: Selling line (overflow-aware)
        String offerText = shop.isCustom()
                ? shop.getCustomOfferName()
                : shop.getOfferAmount() + "x " + shop.getOfferDisplayName();
        String sellingLine = SignParser.fitsOnSign("Selling: ", offerText);
        side.line(1, Component.text("§a" + sellingLine));

        // Line 3: Price line (overflow-aware)
        String priceText = shop.getPriceAmount() + "x " + SignParser.formatMaterialName(shop.getPriceMaterial());
        String priceLine = SignParser.fitsOnSign("Price: ", priceText);
        side.line(2, Component.text("§c" + priceLine));

        // Line 4: Stock status
        int stock = SignParser.countStock(shop);
        if (stock >= shop.getOfferAmount()) {
            side.line(3, Component.text("§a✔ In Stock"));
        } else {
            side.line(3, Component.text("§c✖ Out of Stock"));
        }

        sign.update();
    }

    /**
     * Format a sign for a newly created shop via /sell command.
     * Same as updateShopSign but also tags with PDC.
     */
    public void formatAndTagSign(Shop shop) {
        Block block = shop.getSignLocation().getBlock();
        if (!(block.getState() instanceof Sign sign)) return;

        sign.getPersistentDataContainer().set(shopKey,
                org.bukkit.persistence.PersistentDataType.STRING,
                shop.getOwnerUUID().toString());

        var side = sign.getSide(Side.FRONT);

        side.line(0, Component.text("§6§lTrade++"));

        String offerText = shop.isCustom()
                ? shop.getCustomOfferName()
                : shop.getOfferAmount() + "x " + shop.getOfferDisplayName();
        side.line(1, Component.text("§a" + SignParser.fitsOnSign("Selling: ", offerText)));

        String priceText = shop.getPriceAmount() + "x " + SignParser.formatMaterialName(shop.getPriceMaterial());
        side.line(2, Component.text("§c" + SignParser.fitsOnSign("Price: ", priceText)));

        int stock = SignParser.countStock(shop);
        if (stock >= shop.getOfferAmount()) {
            side.line(3, Component.text("§a✔ In Stock"));
        } else {
            side.line(3, Component.text("§c✖ Out of Stock"));
        }

        sign.update();
    }
}
