package com.yourname.tradeplusplus.shop;

import com.yourname.tradeplusplus.utils.SignParser;
import org.bukkit.Location;
import org.bukkit.Material;

import java.util.UUID;

/**
 * Data model representing a Trade++ shop.
 * Supports both normal material-based shops and custom item shops.
 */
public class Shop {

    private final UUID ownerUUID;
    private final String ownerName;
    private final Location signLocation;
    private final Location chestLocation;
    private final Material offerMaterial;  // null for custom shops
    private final int offerAmount;
    private final Material priceMaterial;
    private final int priceAmount;
    private final boolean isCustom;
    private final String customOfferName;
    private int pendingEarnings; // accumulated price items owed to the owner

    /**
     * Normal shop constructor.
     */
    public Shop(UUID ownerUUID, String ownerName, Location signLocation, Location chestLocation,
                Material offerMaterial, int offerAmount, Material priceMaterial, int priceAmount) {
        this(ownerUUID, ownerName, signLocation, chestLocation,
                offerMaterial, offerAmount, priceMaterial, priceAmount, false, null, 0);
    }

    /**
     * Full constructor (custom item support).
     */
    public Shop(UUID ownerUUID, String ownerName, Location signLocation, Location chestLocation,
                Material offerMaterial, int offerAmount, Material priceMaterial, int priceAmount,
                boolean isCustom, String customOfferName) {
        this(ownerUUID, ownerName, signLocation, chestLocation,
                offerMaterial, offerAmount, priceMaterial, priceAmount, isCustom, customOfferName, 0);
    }

    /**
     * Full constructor with pending earnings.
     */
    public Shop(UUID ownerUUID, String ownerName, Location signLocation, Location chestLocation,
                Material offerMaterial, int offerAmount, Material priceMaterial, int priceAmount,
                boolean isCustom, String customOfferName, int pendingEarnings) {
        this.ownerUUID = ownerUUID;
        this.ownerName = ownerName;
        this.signLocation = signLocation;
        this.chestLocation = chestLocation;
        this.offerMaterial = offerMaterial;
        this.offerAmount = offerAmount;
        this.priceMaterial = priceMaterial;
        this.priceAmount = priceAmount;
        this.isCustom = isCustom;
        this.customOfferName = customOfferName;
        this.pendingEarnings = pendingEarnings;
    }

    public UUID getOwnerUUID() { return ownerUUID; }
    public String getOwnerName() { return ownerName; }
    public Location getSignLocation() { return signLocation; }
    public Location getChestLocation() { return chestLocation; }
    public Material getOfferMaterial() { return offerMaterial; }
    public int getOfferAmount() { return offerAmount; }
    public Material getPriceMaterial() { return priceMaterial; }
    public int getPriceAmount() { return priceAmount; }
    public boolean isCustom() { return isCustom; }
    public String getCustomOfferName() { return customOfferName; }

    public int getPendingEarnings() { return pendingEarnings; }
    public void setPendingEarnings(int pendingEarnings) { this.pendingEarnings = pendingEarnings; }
    public void addEarnings(int amount) { this.pendingEarnings += amount; }

    /**
     * Get the display name for the offer.
     */
    public String getOfferDisplayName() {
        if (isCustom && customOfferName != null) return customOfferName;
        if (offerMaterial != null) return SignParser.formatMaterialName(offerMaterial);
        return "Unknown";
    }

    public String getSignLocationString() { return formatLocation(signLocation); }
    public String getChestLocationString() { return formatLocation(chestLocation); }

    public static String formatLocation(Location loc) {
        if (loc == null || loc.getWorld() == null) return "unknown";
        return loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }
}
