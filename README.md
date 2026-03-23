# Trade++ — Minecraft Barter Shop Plugin

<div align="center">

**A barter-based chest shop plugin for Paper 1.21.x**

*No economy. No money. Just items for items.*

[![Paper API](https://img.shields.io/badge/Paper%20API-1.21.1-blue?style=flat-square)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-21-orange?style=flat-square)](https://adoptium.net/)
[![License](https://img.shields.io/badge/License-MIT-green?style=flat-square)](LICENSE)

</div>

---

## 🤖 Vibe Coded

> *"To be honest I don't know much about Java, this project is made with help of Claude Opus 4.6 😅"*

This entire plugin was built through AI-assisted development — from the Gradle build system to every listener, GUI, and command. The power of vibe coding!

---

## ✨ Features

### 🏪 Easy Shop Creation
Place a chest, slap a sign on it, and you're in business:
```
[trade]
1 diamond
p30 iron_ingot
```
That's it. Case-insensitive, no fuss.

### 🎨 Custom Item Shops
Sell enchanted swords, named items, or any custom gear:
```
[trade]
<c> Legendary Flame Sword
p5 diamond
```
Whatever you put in the chest becomes your stock — enchantments, names, lore, all preserved.

### 💰 Separated Earnings
Payments from buyers are stored virtually — they **never mix with your stock**. Collect your earnings through the Owner Menu whenever you're ready.

### 📦 Owner Menu
Right-click your shop sign to open a management GUI:
- **📦 Restock Items** — opens your chest to add/manage stock
- **💰 Collect Earnings** — receive all accumulated payments  
- **❌ Close** — close the menu

### 🛒 Browsable Custom Shop GUI
Buyers see **actual items** from the chest — real textures, enchantments, names, and lore. Click any item to buy it instantly.

### 🔒 Chest Protection
Shop chests are fully protected. Only the shop owner can access them.

### 📍 Smart Sign Display
Signs auto-format with live stock status:
```
Trade++
Selling: 1x Diamond
Price: 30x Iron Ingot
✔ In Stock
```
Long item names? The "Selling:" / "Price:" prefix auto-drops to fit.

---

## 📋 Commands

| Command | Description |
|---------|-------------|
| `/tpp help` | Show help and sign format |
| `/tpp list` | List all your shops |
| `/tpp info` | Info about the shop you're looking at |
| `/tpp remove` | Remove the shop you're looking at |
| `/sell <item\|hand> <qty> <buyItem\|hand> <qty>` | Create a shop by looking at a sign |
| `/sell custom_item <name> <qty> <buyItem\|hand> <qty>` | Create a custom item shop |
| `/trade nearby` | GUI showing all shops within 50 blocks |
| `/myshops` | GUI showing all your shops with stock & earnings |

> **Tip:** Use `hand` as the item name to use whatever you're currently holding!

---

## 🔑 Permissions

| Permission | Default | Description |
|------------|---------|-------------|
| `tradeplusplus.create` | Everyone | Create shops |
| `tradeplusplus.trade` | Everyone | Trade at shops |
| `tradeplusplus.admin` | OP only | Bypass protection, manage all shops |

---

## ⚙️ Configuration

```yaml
# config.yml
max-shops-per-player: 10    # 0 = unlimited
allow-own-shop-trade: false  # Can owners buy from their own shop?
sign-identifier: "[trade]"   # Tag on line 1 (case-insensitive)
shop-color: "&6"             # Color for the Trade++ header
```

All messages are customizable in `messages.yml`.

---

## 🚀 Installation

1. Download the latest JAR from [Releases](https://github.com/AnkanDey05/Trade-/releases)
2. Drop it into your Paper server's `plugins/` folder
3. Restart the server
4. Config files auto-generate in `plugins/TradePlusPlus/`

### Building from Source

```bash
# Requires Java 21 and Gradle 8.x
gradle build
```

The JAR will be in `build/libs/TradePlusPlus-1.0.0.jar`.

---

## 📖 How It Works

### Creating a Normal Shop
1. Place a **Chest**
2. Place a **Sign** on any side of the chest
3. Write:
   ```
   [trade]
   <amount> <material>
   p<amount> <material>
   ```
4. Stock the chest via the Owner Menu (right-click sign)

### Creating a Custom Item Shop
1. Place a Chest + Sign
2. Write:
   ```
   [trade]
   <c> My Cool Sword
   p5 diamond
   ```
3. Put your custom items in the chest

### Trading
1. Walk up to a shop sign
2. Right-click it
3. **Normal shops:** 9-slot GUI with trade button
4. **Custom shops:** Browse actual items, click to buy
5. Items are swapped instantly!

---

## 🛠️ Tech Stack

- **Language:** Java 21
- **Build Tool:** Gradle (Kotlin DSL)
- **API:** Paper API 1.21.1
- **Config:** Bukkit YAML
- **Data:** PersistentDataContainer (PDC) + shops.yml
- **GUI:** Raw Bukkit Inventory API

---

## 📝 License

This project is open source under the [MIT License](LICENSE).

---

<div align="center">

**Made with 🤖 + ☕ by [AnkanDey05](https://github.com/AnkanDey05)**

*Powered by vibe coding with Claude Opus 4.6*

</div>
