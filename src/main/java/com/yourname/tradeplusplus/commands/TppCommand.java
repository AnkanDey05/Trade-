package com.yourname.tradeplusplus.commands;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.utils.SignParser;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Command handler for /tradeplusplus (/tpp).
 */
public class TppCommand implements CommandExecutor, TabCompleter {

    private final TradePlusPlus plugin;
    private static final List<String> SUBCOMMANDS = Arrays.asList("help", "list", "remove", "info");

    public TppCommand(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        String sub = args[0].toLowerCase();

        return switch (sub) {
            case "help" -> {
                sendHelp(sender);
                yield true;
            }
            case "list" -> {
                handleList(sender);
                yield true;
            }
            case "remove" -> {
                handleRemove(sender);
                yield true;
            }
            case "info" -> {
                handleInfo(sender);
                yield true;
            }
            default -> {
                sender.sendMessage("§cUnknown subcommand. Use §f/" + label + " help §cfor a list of commands.");
                yield true;
            }
        };
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(plugin.getMessageManager().getMessage("help-header"));
        sender.sendMessage(plugin.getMessageManager().getMessage("help-create"));
        sender.sendMessage(plugin.getMessageManager().getMessage("help-commands"));
    }

    private void handleList(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }

        List<Shop> shops;
        if (player.hasPermission("tradeplusplus.admin")) {
            shops = new ArrayList<>(plugin.getShopManager().getAllShops());
        } else {
            shops = plugin.getShopManager().getShopsByOwner(player.getUniqueId());
        }

        if (shops.isEmpty()) {
            player.sendMessage(plugin.getMessageManager().getMessage("shop-list-empty"));
            return;
        }

        player.sendMessage(plugin.getMessageManager().getMessage("shop-list-header",
                "count", String.valueOf(shops.size())));

        for (Shop shop : shops) {
            player.sendMessage(plugin.getMessageManager().getMessage("shop-list-entry",
                    "offer_amount", String.valueOf(shop.getOfferAmount()),
                    "offer_item", shop.getOfferDisplayName(),
                    "price_amount", String.valueOf(shop.getPriceAmount()),
                    "price_item", SignParser.formatMaterialName(shop.getPriceMaterial()),
                    "location", shop.getSignLocationString()));
        }
    }

    private void handleRemove(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }

        Shop targetShop = findLookedAtShop(player);
        if (targetShop == null) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-shop-found"));
            return;
        }

        if (!player.getUniqueId().equals(targetShop.getOwnerUUID())
                && !player.hasPermission("tradeplusplus.admin")) {
            player.sendMessage(plugin.getMessageManager().getMessage("cannot-break-sign"));
            return;
        }

        plugin.getShopManager().removeShopBySign(targetShop.getSignLocation());
        plugin.getShopStorage().saveShops(plugin.getShopManager());
        player.sendMessage(plugin.getMessageManager().getMessage("shop-removed"));
    }

    private void handleInfo(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return;
        }

        Shop targetShop = findLookedAtShop(player);
        if (targetShop == null) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-shop-found"));
            return;
        }

        player.sendMessage(plugin.getMessageManager().getMessage("shop-info",
                "owner", targetShop.getOwnerName(),
                "offer_amount", String.valueOf(targetShop.getOfferAmount()),
                "offer_item", targetShop.getOfferDisplayName(),
                "price_amount", String.valueOf(targetShop.getPriceAmount()),
                "price_item", SignParser.formatMaterialName(targetShop.getPriceMaterial()),
                "location", targetShop.getSignLocationString()));
    }

    private Shop findLookedAtShop(Player player) {
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null) return null;

        Shop shop = plugin.getShopManager().getShopBySign(targetBlock.getLocation());
        if (shop != null) return shop;

        shop = plugin.getShopManager().getShopByChest(targetBlock.getLocation());
        return shop;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions = new ArrayList<>();
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(args[0].toLowerCase())) {
                    completions.add(sub);
                }
            }
            return completions;
        }
        return List.of();
    }
}
