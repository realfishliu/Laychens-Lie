# 🧪 Laychen's Lie

**The ultimate, 100% accurate creature-capture and relocation utility for Forge, NeoForge, and Fabric across Minecraft 1.20.1 up to 26.3!**

Have you ever found a rare mob, a perfectly bred animal, or a named pet and struggled to transport it? Lead ropes break, minecarts are tedious, and standard mob-capture mods often wipe custom data.

**Laychen's Lie** introduces a magical, reusable bottle that allows you to capture *any* living creature with a simple right-click, perfectly preserving its exact state, health, equipment, and custom entity data.

---

### ✨ Features

* **100% Accurate State Preservation:** When you capture a creature, it isn't just a generic mob spawn egg. The bottle serializes and stores the entity's complete data payload (NBT in 1.20.1, Data Components in 1.21+). When released, it retains its exact health, custom name, status effects, and attributes.
* **Pre-emptive Right-Click Capture:** Works seamlessly on all living entities—even those with built-in right-click interactions like villagers (trading), horses (riding), and wolves (taming).
* **Detailed Tooltips:** Hover over a filled bottle in your inventory to instantly view the captured creature's **Entity Type** and **Current Health**.
* **Dynamic Item Names:** The filled bottle dynamically inherits the custom tagged name or default localized display name of the creature inside.
* **Visual Polish:** Empty bottles feature a permanent, magical enchanted foil glint. Filled bottles convincingly disguise themselves as enchanted blue potion bottles!
* **Inventory Friendly:** Empty bottles stack up to 64, making it easy to carry an entire arsenal of traps. Filled bottles become unstackable to safeguard your captured entities.
* **Reusable & Safe:** Releasing a creature doesn't consume the bottle! It safely uncorks and reverts to an empty Laychen's Lie, ready to be used again.

---

### 📖 How to Use

1. **Craft:** Craft an empty bottle using 4 Glass, 1 Button (any type), and 1 Diamond:
   ```
   [Glass]   [Button]   [Glass]
   [ Air ]  [Diamond]   [ Air ]
   [Glass]   [ Air  ]   [Glass]
   ```
2. **Capture:** Equip an empty **Laychen's Lie** and **Right-Click** on any living creature. The creature is stored, and the bottle in your hand transforms into an enchanted filled bottle.
3. **Inspect:** Open your inventory and hover over the filled bottle to inspect the captured mob's health and type.
4. **Release:** **Right-Click** on any block to uncork the bottle. The creature will spawn at that location, and your empty Laychen's Lie is returned to your inventory!

---

### 🌐 Supported Versions & Platforms

Laychen's Lie provides fully tested, native builds organized into standalone submodules:

| Minecraft Version | Mod Loader | Subproject Directory | Output JAR Location | Java Version |
|---|---|---|---|---|
| **26.3** | Fabric | `fabric-26.3/` | `fabric-26.3/build/libs/laychenslie-fabric-26.3-2.0.0.jar` | Java 25 |
| **26.2** | Fabric | `fabric-26.2/` | `fabric-26.2/build/libs/laychenslie-fabric-26.2-2.0.0.jar` | Java 25 |
| **26.1** | Fabric | `fabric-26.1/` | `fabric-26.1/build/libs/laychenslie-fabric-26.1-2.0.0.jar` | Java 25 |
| **1.21.11** | Fabric | `fabric-1.21.11/` | `fabric-1.21.11/build/libs/laychenslie-fabric-1.21.11-2.0.0.jar` | Java 21 |
| **1.21.8** | Fabric | `fabric-1.21.8/` | `fabric-1.21.8/build/libs/laychenslie-fabric-1.21.8-2.0.0.jar` | Java 21 |
| **1.21.7** | Fabric | `fabric-1.21.7/` | `fabric-1.21.7/build/libs/laychenslie-fabric-1.21.7-2.0.0.jar` | Java 21 |
| **1.21.1** | NeoForge | `neoforge-1.21.1/` | `neoforge-1.21.1/build/libs/laychenslie-neoforge-1.21.1-2.0.0.jar` | Java 21 |
| **1.21.1** | Fabric | `fabric-1.21.1/` | `fabric-1.21.1/build/libs/laychenslie-fabric-1.21.1-2.0.0.jar` | Java 21 |
| **1.20.1** | Fabric | `fabric-1.20.1/` | `fabric-1.20.1/build/libs/laychenslie-fabric-1.20.1-2.0.0.jar` | Java 17 |
| **1.20.1** | Forge | `forge-1.20.1/` | `forge-1.20.1/build/libs/laychenslie-forge-1.20.1-2.0.0.jar` | Java 17 |

---

### ⚙️ Technical Details

* **Platforms:** Forge, NeoForge, Fabric
* **Minecraft Versions:** 1.20.1, 1.21.1, 1.21.7, 1.21.8, 1.21.11, 26.1, 26.2, 26.3
* **Dependencies:**
  * **Forge 1.20.1:** Requires Forge (version 47.0 or higher).
  * **NeoForge 1.21.1:** Requires NeoForge (version 21.1.72 or higher).
  * **Fabric (All versions):** Requires Fabric Loader and Fabric API.

---

### 🛠️ Building the Mod

- **Build all 10 modules at once:**
  ```cmd
  build_all.bat
  ```
  or in PowerShell:
  ```powershell
  .\build_all.ps1
  ```
  *All 10 compiled JAR files are automatically copied into the [`jars/`](jars/) directory.*

- **Build an individual module:**
  Every submodule is standalone with its own Gradle wrapper:
  ```cmd
  cd fabric-26.3
  gradlew.bat build
  ```

---

### 🎮 Testing Without the Official Launcher

You do **not** need the Minecraft Launcher or a Microsoft account to test the mod! The mod development toolchains (Fabric Loom & ForgeGradle) include a built-in development client runner:

#### Option 1: Quick Interactive Test Runner (Recommended)
Double-click [`test_mod.bat`](test_mod.bat) or run in PowerShell:
```powershell
.\test_mod.ps1
```
Select any version `[1-10]`. It automatically sets the correct JDK and launches Minecraft directly with the mod loaded!

#### Option 2: Command Line via `runClient`
Navigate into any submodule and run:
```cmd
cd fabric-1.20.1
gradlew.bat runClient
```
*(For 1.21.x set `JAVA_HOME` to JDK 21; for 26.x set `JAVA_HOME` to JDK 25).*
