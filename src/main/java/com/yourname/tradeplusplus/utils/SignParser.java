package com.yourname.tradeplusplus.utils;

import com.yourname.tradeplusplus.shop.Shop;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * Parses sign lines into a Shop object.
 *
 * Input format:
 *   Line 1: [trade]                   (case-insensitive)
 *   Line 2: <amount> <material>       (normal item)
 *       OR: <c> <custom name>         (custom item — any chest content counts as stock)
 *   Line 3: p<amount> <material>      (price the buyer pays)
 *   Line 4: (blank, auto-filled)
 */
public class SignParser {

    /** Max characters that fit on one sign line (approximate). */
    public static final int SIGN_LINE_MAX = 15;

    /**
     * Attempt to parse sign lines into a Shop object.
     */
    public static Shop parseSign(String[] lines, Location signLocation, Player player, String signIdentifier) {
        if (lines == null || lines.length < 3) return null;

        // Line 1: Must match the sign identifier (case-insensitive)
        String line1 = lines[0].trim();
        if (!line1.equalsIgnoreCase(signIdentifier)) return null;

        // Line 2: could be custom (<c> name) or normal (<amount> <material>)
        String line2 = lines[1].trim();
        boolean isCustom = false;
        String customOfferName = null;
        Material offerMaterial = null;
        int offerAmount = 1;

        if (line2.toUpperCase().startsWith("<C>")) {
            // Custom item mode
            isCustom = true;
            customOfferName = line2.substring(3).trim();
            if (customOfferName.isEmpty()) return null;
            offerAmount = 1; // custom items default to 1
        } else {
            // Normal: <amount> <material>
            String line2Upper = line2.toUpperCase();
            try {
                String[] offerParts = line2Upper.split("\\s+", 2);
                if (offerParts.length != 2) return null;
                offerAmount = Integer.parseInt(offerParts[0]);
                offerMaterial = Material.matchMaterial(offerParts[1]);
                if (offerMaterial == null || offerAmount <= 0) return null;
            } catch (NumberFormatException e) {
                return null;
            }
        }

        // Line 3: p<amount> <MATERIAL> (price the buyer pays)
        String line3 = lines[2].trim().toUpperCase();
        Material priceMaterial;
        int priceAmount;
        try {
            if (!line3.startsWith("P")) return null;
            String priceData = line3.substring(1).trim();
            String[] priceParts = priceData.split("\\s+", 2);
            if (priceParts.length != 2) return null;
            priceAmount = Integer.parseInt(priceParts[0]);
            priceMaterial = Material.matchMaterial(priceParts[1]);
            if (priceMaterial == null || priceAmount <= 0) return null;
        } catch (NumberFormatException e) {
            return null;
        }

        // Find the chest attached to this sign
        Location chestLocation = findAttachedChest(signLocation);
        if (chestLocation == null) return null;

        return new Shop(
                player.getUniqueId(),
                player.getName(),
                signLocation,
                chestLocation,
                offerMaterial,
                offerAmount,
                priceMaterial,
                priceAmount,
                isCustom,
                customOfferName
        );
    }

    /**
     * Find the chest that this sign is attached to.
     */
    public static Location findAttachedChest(Location signLocation) {
        Block signBlock = signLocation.getBlock();
        Block attachedBlock = null;

        if (signBlock.getBlockData() instanceof WallSign wallSign) {
            BlockFace facing = wallSign.getFacing();
            attachedBlock = signBlock.getRelative(facing.getOppositeFace());
        } else {
            attachedBlock = signBlock.getRelative(BlockFace.DOWN);
        }

        if (attachedBlock != null && attachedBlock.getState() instanceof Chest) {
            return attachedBlock.getLocation();
        }

        return null;
    }

    /**
     * Format a material name for display (e.g. IRON_INGOT -> Iron Ingot).
     */
    public static String formatMaterialName(Material material) {
        String[] parts = material.name().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) sb.append(" ");
            sb.append(parts[i].charAt(0));
            sb.append(parts[i].substring(1).toLowerCase());
        }
        return sb.toString();
    }

    /**
     * Build a sign line with optional prefix, dropping the prefix if it doesn't fit.
     *
     * @param prefix  e.g. "Selling: " or "Price: "
     * @param content e.g. "1x Diamond" or "My Custom Sword"
     * @return prefix + content if it fits, otherwise just content
     */
    public static String fitsOnSign(String prefix, String content) {
        String full = prefix + content;
        if (full.length() <= SIGN_LINE_MAX) {
            return full;
        }
        return content;
    }

    /**
     * Count how many of the offer item are in the shop chest.
     * For custom shops: count ALL items in the chest.
     * For normal shops: count only the offer material.
     */
    public static int countStock(Shop shop) {
        Block chestBlock = shop.getChestLocation().getBlock();
        if (!(chestBlock.getState() instanceof Chest chest)) return 0;
        Inventory inv = chest.getInventory();
        int count = 0;
        for (ItemStack item : inv.getContents()) {
            if (item == null) continue;
            if (shop.isCustom()) {
                // Any item in the chest counts as stock for custom shops
                count += item.getAmount();
            } else if (item.getType() == shop.getOfferMaterial()) {
                count += item.getAmount();
            }
        }
        return count;
    }
}
