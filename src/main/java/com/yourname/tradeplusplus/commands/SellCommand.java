package com.yourname.tradeplusplus.commands;

import com.yourname.tradeplusplus.TradePlusPlus;
import com.yourname.tradeplusplus.shop.Shop;
import com.yourname.tradeplusplus.utils.SignParser;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Sign;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * /sell command — register a shop by looking at a [trade] sign on a chest.
 *
 * Usage:
 *   /sell <item|hand> <qty> <buyItem|hand> <qty>
 *   /sell custom_item <name> <qty> <buyItem|hand> <qty>
 */
public class SellCommand implements CommandExecutor, TabCompleter {

    private final TradePlusPlus plugin;

    public SellCommand(TradePlusPlus plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cThis command can only be used by players.");
            return true;
        }

        if (!player.hasPermission("tradeplusplus.create")) {
            player.sendMessage(plugin.getMessageManager().getMessage("no-permission-create"));
            return true;
        }

        if (args.length < 4) {
            player.sendMessage("§cUsage: /sell <item|hand> <qty> <buyItem|hand> <qty>");
            player.sendMessage("§cUsage: /sell custom_item <name> <qty> <buyItem|hand> <qty>");
            return true;
        }

        // Player must be looking at a sign on a chest
        Block targetBlock = player.getTargetBlockExact(5);
        if (targetBlock == null || !(targetBlock.getState() instanceof Sign)) {
            player.sendMessage("§cYou must be looking at a sign on a chest (within 5 blocks).");
            return true;
        }

        // Check sign is on a chest
        org.bukkit.Location signLoc = targetBlock.getLocation();
        org.bukkit.Location chestLoc = SignParser.findAttachedChest(signLoc);
        if (chestLoc == null) {
            player.sendMessage(plugin.getMessageManager().getMessage("sign-not-on-chest"));
            return true;
        }

        // Check if sign is already a shop
        if (plugin.getShopManager().isShopSign(signLoc)) {
            player.sendMessage("§cThis sign is already a Trade++ shop. Remove it first with /tpp remove.");
            return true;
        }

        // Check max shops
        if (plugin.getShopManager().hasReachedMaxShops(player.getUniqueId())) {
            int max = plugin.getConfig().getInt("max-shops-per-player", 10);
            player.sendMessage(plugin.getMessageManager().getMessage("max-shops-reached",
                    "max", String.valueOf(max)));
            return true;
        }

        // Parse args
        boolean isCustom = args[0].equalsIgnoreCase("custom_item");

        if (isCustom) {
            return handleCustomSell(player, args, signLoc, chestLoc);
        } else {
            return handleNormalSell(player, args, signLoc, chestLoc);
        }
    }

    /**
     * /sell <item|hand> <qty> <buyItem|hand> <qty>
     */
    private boolean handleNormalSell(Player player, String[] args, org.bukkit.Location signLoc, org.bukkit.Location chestLoc) {
        if (args.length < 4) {
            player.sendMessage("§cUsage: /sell <item|hand> <qty> <buyItem|hand> <qty>");
            return true;
        }

        // Parse offer
        Material offerMaterial = resolveMaterial(player, args[0]);
        if (offerMaterial == null) {
            player.sendMessage("§cInvalid sell item: " + args[0] + ". Use a material name or 'hand'.");
            return true;
        }

        int offerAmount;
        try {
            offerAmount = Integer.parseInt(args[1]);
            if (offerAmount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid sell quantity: " + args[1]);
            return true;
        }

        // Parse price
        Material priceMaterial = resolveMaterial(player, args[2]);
        if (priceMaterial == null) {
            player.sendMessage("§cInvalid buy item: " + args[2] + ". Use a material name or 'hand'.");
            return true;
        }

        int priceAmount;
        try {
            priceAmount = Integer.parseInt(args[3]);
            if (priceAmount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid buy quantity: " + args[3]);
            return true;
        }

        Shop shop = new Shop(player.getUniqueId(), player.getName(), signLoc, chestLoc,
                offerMaterial, offerAmount, priceMaterial, priceAmount,
                false, null);

        plugin.getShopManager().addShop(shop);
        plugin.formatAndTagSign(shop);
        plugin.getShopStorage().saveShops(plugin.getShopManager());

        player.sendMessage(plugin.getMessageManager().getMessage("shop-created"));
        return true;
    }

    /**
     * /sell custom_item <name> <qty> <buyItem|hand> <qty>
     */
    private boolean handleCustomSell(Player player, String[] args, org.bukkit.Location signLoc, org.bukkit.Location chestLoc) {
        // /sell custom_item <name...> <qty> <buyItem|hand> <qty>
        // We need at least: custom_item <name> <qty> <buyItem> <qty> = 5 args
        if (args.length < 5) {
            player.sendMessage("§cUsage: /sell custom_item <name> <qty> <buyItem|hand> <qty>");
            return true;
        }

        // The last 3 args are: <qty> <buyItem|hand> <qty>
        // Everything between args[1] and args[length-3] is the custom name
        int priceAmountIdx = args.length - 1;
        int priceMatIdx = args.length - 2;
        int offerAmountIdx = args.length - 3;

        // Build custom name from args[1] to args[offerAmountIdx-1]
        StringBuilder nameBuilder = new StringBuilder();
        for (int i = 1; i < offerAmountIdx; i++) {
            if (i > 1) nameBuilder.append(" ");
            nameBuilder.append(args[i]);
        }
        String customName = nameBuilder.toString().trim();
        if (customName.isEmpty()) {
            player.sendMessage("§cCustom item name cannot be empty.");
            return true;
        }

        int offerAmount;
        try {
            offerAmount = Integer.parseInt(args[offerAmountIdx]);
            if (offerAmount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid sell quantity: " + args[offerAmountIdx]);
            return true;
        }

        Material priceMaterial = resolveMaterial(player, args[priceMatIdx]);
        if (priceMaterial == null) {
            player.sendMessage("§cInvalid buy item: " + args[priceMatIdx] + ". Use a material name or 'hand'.");
            return true;
        }

        int priceAmount;
        try {
            priceAmount = Integer.parseInt(args[priceAmountIdx]);
            if (priceAmount <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid buy quantity: " + args[priceAmountIdx]);
            return true;
        }

        Shop shop = new Shop(player.getUniqueId(), player.getName(), signLoc, chestLoc,
                null, offerAmount, priceMaterial, priceAmount,
                true, customName);

        plugin.getShopManager().addShop(shop);
        plugin.formatAndTagSign(shop);
        plugin.getShopStorage().saveShops(plugin.getShopManager());

        player.sendMessage(plugin.getMessageManager().getMessage("shop-created"));
        return true;
    }

    /**
     * Resolve a material from a string. "hand" uses the player's held item.
     */
    private Material resolveMaterial(Player player, String input) {
        if (input.equalsIgnoreCase("hand")) {
            ItemStack held = player.getInventory().getItemInMainHand();
            if (held.getType() == Material.AIR) return null;
            return held.getType();
        }
        return Material.matchMaterial(input.toUpperCase());
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            // First arg: item name, "hand", or "custom_item"
            List<String> options = new ArrayList<>(List.of("hand", "custom_item"));
            // Add common materials
            for (Material mat : Material.values()) {
                if (mat.isItem() && !mat.isAir()) {
                    options.add(mat.name().toLowerCase());
                }
            }
            String prefix = args[0].toLowerCase();
            for (String opt : options) {
                if (opt.startsWith(prefix)) completions.add(opt);
            }
            // Limit to 20 suggestions
            if (completions.size() > 20) completions = completions.subList(0, 20);
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("custom_item")) {
                completions.add("<custom_name>");
            } else {
                completions.add("1");
            }
        } else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("custom_item")) {
                completions.add("<qty>");
            } else {
                completions.add("hand");
                for (Material mat : Material.values()) {
                    if (mat.isItem() && !mat.isAir() && mat.name().toLowerCase().startsWith(args[2].toLowerCase())) {
                        completions.add(mat.name().toLowerCase());
                    }
                }
                if (completions.size() > 20) completions = completions.subList(0, 20);
            }
        } else if (args.length == 4) {
            completions.add("1");
        }

        return completions;
    }
}
