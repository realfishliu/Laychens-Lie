# 🧪 Laychen's Lie (NeoForge)

**The ultimate, 100% accurate creature-capture and relocation utility for NeoForge 1.21.1!**

Have you ever found a rare mob, a perfectly bred animal, or a named pet and struggled to transport it? Lead ropes break, minecarts are tedious, and standard mob-capture mods often wipe custom data.

**Laychen's Lie** introduces a magical, reusable bottle that allows you to capture *any* living creature with a simple right-click, perfectly preserving its exact state, health, and custom entity data.

---

### ✨ Features

* **100% Accurate Data Components:** Built natively for Minecraft 1.21.1 using modern `DataComponents.CUSTOM_DATA`. When you capture a creature, it stores the complete entity data payload. When released, it retains the exact same health, custom name, status effects, and attributes it had when captured.
* **Pre-emptive Right-Click Capture:** Leverages NeoForge's `PlayerInteractEvent.EntityInteract` to guarantee smooth capture before native mob interactions (villager trading, horse riding, etc.) trigger.
* **Detailed Tooltips:** Hover over a filled bottle in your inventory to instantly see the captured creature's **Entity Type** and **Current Health**.
* **Dynamic Names:** The filled bottle dynamically changes its item name to match the custom tagged name or default name of the creature inside.
* **Visual Polish:** Empty bottles feature a permanent, magical enchanted glint. Filled bottles convincingly disguise themselves as enchanted Vanilla Water Bottles!
* **Inventory Friendly:** Empty bottles stack up to 64, making it easy to carry an entire arsenal of traps. Filled bottles become unstackable to protect your captured entities.
* **Reusable & Safe:** Releasing a creature doesn't break the bottle! It safely reverts to an empty Laychen's Lie, ready to be used again.

---

### 📖 How to Use

1. **Craft:** Craft an empty bottle using 4 Glass, 1 Button (any type), and 1 Diamond:
   ```
   [Glass]   [Button]   [Glass]
   [ Air ]  [Diamond]   [ Air ]
   [Glass]   [ Air  ]   [Glass]
   ```
2. **Capture:** Equip an empty **Laychen's Lie** and **Right-Click** on any living creature. The creature will vanish, and the bottle in your hand will fill up and turn into an enchanted blue water bottle.
3. **Inspect:** Open your inventory and hover over the filled bottle to check the stats of the creature you just caught.
4. **Release:** **Right-Click** on any block to uncork the bottle. The creature will spawn exactly where you clicked, and you will get your empty Laychen's Lie back!

---

### ⚙️ Technical Details

* **Platform:** NeoForge
* **Version:** Minecraft 1.21.1
* **Java Version:** Java 21
* **Dependencies:** NeoForge 21.1.72 or higher.
