"""
Install dev-only AutoScreenshotClient (strictly under src/gametest/) and
`clientAutoShot` run config across all 23 Laychen's Lie modules.
Never touches src/main/ or release JARs.
"""
import json
import os
import re

ROOT = r"D:\spawner"

def ver_tuple(v: str):
    return tuple(int(x) for x in v.split("."))

def gen_java(module: str, loader: str, mc_ver: str) -> str:
    vt = ver_tuple(mc_ver)
    is_120 = vt < (1, 21)
    is_121_4_plus = vt >= (1, 21, 4)     # recipeAccess()
    is_121_5_plus = vt >= (1, 21, 5)     # setSelectedSlot, (ServerLevel) sp.level(), Screenshot.grab 5-arg
    is_121_11_plus = vt >= (1, 21, 11)   # new entity packages, Window.handle()
    is_26_1_plus = vt >= (26, 1)         # assemble(input), interactOn 3-arg
    is_26_2_plus = vt >= (26, 2)         # Screenshot.grab(mc, false), setScreenAndShow
    is_26_3_plus = vt >= (26, 3)         # public onMove 5-arg (SDL)

    is_forge_bus7 = (loader == "forge" and vt >= (1, 21, 8))
    is_forge_fg7 = (loader == "forge" and vt >= (1, 21))

    # Entity imports
    if is_121_11_plus:
        ent_imports = [
            "import net.minecraft.world.entity.animal.cow.Cow;",
            "import net.minecraft.world.entity.animal.equine.Horse;",
            "import net.minecraft.world.entity.npc.villager.Villager;",
        ]
    else:
        ent_imports = [
            "import net.minecraft.world.entity.animal.Cow;",
            "import net.minecraft.world.entity.animal.horse.Horse;",
            "import net.minecraft.world.entity.npc.Villager;",
        ]

    # Extra imports
    extra_imports = ["import net.minecraft.world.entity.Entity;", "import net.minecraft.world.inventory.RecipeBookType;"]
    if is_120:
        extra_imports += [
            "import net.minecraft.world.inventory.AbstractContainerMenu;",
            "import net.minecraft.world.inventory.CraftingContainer;",
            "import net.minecraft.world.inventory.MenuType;",
            "import net.minecraft.world.inventory.TransientCraftingContainer;",
        ]
    else:
        extra_imports += ["import net.minecraft.world.item.crafting.CraftingInput;"]
    if is_26_1_plus:
        extra_imports += ["import net.minecraft.world.phys.Vec3;"]
    if not is_26_2_plus:
        extra_imports += ["import java.nio.file.StandardCopyOption;"]
    else:
        extra_imports += ["import java.nio.file.Path;", "import java.nio.file.StandardCopyOption;", "import java.util.Comparator;"]
    if not is_26_3_plus:
        extra_imports += ["import java.lang.reflect.Method;", "import org.lwjgl.glfw.GLFW;"]
    if loader == "fabric":
        extra_imports += [
            "import net.fabricmc.api.ClientModInitializer;",
            "import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;",
            "import net.fabricmc.fabric.api.event.player.UseEntityCallback;",
            "import net.minecraft.world.phys.EntityHitResult;",
        ]
    elif loader == "neoforge":
        extra_imports += [
            "import net.neoforged.api.distmarker.Dist;",
            "import net.neoforged.bus.api.SubscribeEvent;",
            "import net.neoforged.fml.common.EventBusSubscriber;",
            "import net.neoforged.neoforge.client.event.ClientTickEvent;",
        ]
    elif is_forge_bus7:
        extra_imports += [
            "import net.minecraftforge.api.distmarker.Dist;",
            "import net.minecraftforge.event.TickEvent;",
            "import net.minecraftforge.fml.common.Mod;",
            "import net.minecraftforge.fml.loading.FMLEnvironment;",
        ]
    else:
        extra_imports += [
            "import net.minecraftforge.api.distmarker.Dist;",
            "import net.minecraftforge.event.TickEvent;",
            "import net.minecraftforge.eventbus.api.SubscribeEvent;",
            "import net.minecraftforge.fml.common.Mod;",
        ]

    # Item accessor
    item_empty = "ModItems.EMPTY_LAYCHENS_LIE.get()" if loader in ("forge", "neoforge") else "ModItems.EMPTY_LAYCHENS_LIE"
    item_filled = "ModItems.FILLED_LAYCHENS_LIE.get()" if loader in ("forge", "neoforge") else "ModItems.FILLED_LAYCHENS_LIE"

    # Level / slot / screen / interact / window / mouse
    server_level_expr = "(ServerLevel) sp.level()" if is_121_5_plus else "sp.serverLevel()"
    set_slot_mc = "mc.player.getInventory().setSelectedSlot(found);" if is_121_5_plus else "mc.player.getInventory().selected = found;"
    set_slot_sp0 = "sp.getInventory().setSelectedSlot(0);" if is_121_5_plus else "sp.getInventory().selected = 0;"
    set_screen_stmt = "mc.setScreenAndShow(new InventoryScreen(mc.player));" if is_26_2_plus else "mc.setScreen(new InventoryScreen(mc.player));"
    win_handle = "mc.getWindow().handle()" if is_121_11_plus else "mc.getWindow().getWindow()"
    interact_call = "sp.interactOn(target, InteractionHand.MAIN_HAND, Vec3.ZERO)" if is_26_1_plus else "sp.interactOn(target, InteractionHand.MAIN_HAND)"

    if is_26_3_plus:
        mouse_move_body = f"mc.mouseHandler.onMove({win_handle}, px, py, 0, 0);"
    else:
        mouse_move_body = f"""GLFW.glfwSetCursorPos({win_handle}, px, py);
                try {{
                    Method m = mc.mouseHandler.getClass().getDeclaredMethod("onMove", long.class, double.class, double.class);
                    m.setAccessible(true);
                    m.invoke(mc.mouseHandler, {win_handle}, px, py);
                }} catch (Throwable ignored) {{}}"""

    # Recipe check
    if is_120:
        recipe_block = f"""CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(MenuType.CRAFTING, 0) {{
                @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) {{ return ItemStack.EMPTY; }}
                @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) {{ return true; }}
            }}, 3, 3);
            grid.setItem(0, new ItemStack(Items.GLASS));
            grid.setItem(1, new ItemStack(Items.OAK_BUTTON));
            grid.setItem(2, new ItemStack(Items.GLASS));
            grid.setItem(4, new ItemStack(Items.DIAMOND));
            grid.setItem(6, new ItemStack(Items.GLASS));
            grid.setItem(8, new ItemStack(Items.GLASS));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
            boolean recipeOk = recipe.isPresent() && recipe.get().assemble(grid, level.registryAccess()).is({item_empty});"""
    else:
        mgr_expr = "level.recipeAccess()" if is_121_4_plus else "level.getRecipeManager()"
        assemble_expr = "recipe.get().value().assemble(input)" if is_26_1_plus else "recipe.get().value().assemble(input, level.registryAccess())"
        recipe_block = f"""List<ItemStack> grid = Arrays.asList(
                    new ItemStack(Items.GLASS), new ItemStack(Items.OAK_BUTTON), new ItemStack(Items.GLASS),
                    ItemStack.EMPTY,            new ItemStack(Items.DIAMOND),    ItemStack.EMPTY,
                    new ItemStack(Items.GLASS), ItemStack.EMPTY,                 new ItemStack(Items.GLASS)
            );
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var recipe = {mgr_expr}.getRecipeFor(RecipeType.CRAFTING, input, level);
            boolean recipeOk = recipe.isPresent() && {assemble_expr}.is({item_empty});"""

    # Screenshot grab / move
    if is_26_2_plus:
        grab_field = "private static final List<String> shotNames = new ArrayList<>();"
        grab_method = """private static void grab(Minecraft mc, String targetName) {
        shotNames.add(targetName);
        Screenshot.grab(mc, false);
    }"""
        move_method = """private static void moveScreenshots(Minecraft mc) {
        try {
            File srcDir = new File(mc.gameDirectory, "screenshots");
            File dstDir = new File(SHOT_DIR);
            dstDir.mkdirs();
            File[] pngs = srcDir.listFiles((d, n) -> n.endsWith(".png"));
            if (pngs == null || pngs.length == 0) return;
            Arrays.sort(pngs, Comparator.comparingLong(File::lastModified));
            int start = Math.max(0, pngs.length - shotNames.size());
            for (int i = 0; i < shotNames.size() && (start + i) < pngs.length; i++) {
                Path dst = new File(dstDir, shotNames.get(i)).toPath();
                Files.move(pngs[start + i].toPath(), dst, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            checks.add("WARN: Failed moving screenshots: " + e.getMessage());
        }
    }"""
    else:
        grab_field = ""
        if is_121_5_plus:
            grab_call = "Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, msg -> {});"
        else:
            grab_call = "Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> {});"
        grab_method = f"""private static void grab(Minecraft mc, String name) {{
        File dstDir = new File(SHOT_DIR);
        dstDir.mkdirs();
        {grab_call}
    }}"""
        move_method = """private static void moveScreenshots(Minecraft mc) {
        try {
            File srcDir = new File(mc.gameDirectory, "screenshots");
            File dstDir = new File(SHOT_DIR);
            dstDir.mkdirs();
            for (String n : new String[]{"01_arena_overview.png", "02_filled_bottle_hand.png", "03_inventory_tooltip.png"}) {
                File f = new File(srcDir, n);
                if (f.exists()) {
                    Files.move(f.toPath(), new File(dstDir, n).toPath(), StandardCopyOption.REPLACE_EXISTING);
                }
            }
        } catch (IOException e) {
            checks.add("WARN: Failed moving screenshots: " + e.getMessage());
        }
    }"""

    # Simulate interact helper
    if loader == "fabric":
        sim_method = f"""private static InteractionResult simulateInteract(ServerPlayer sp, ServerLevel level, Entity target) {{
        InteractionResult cb = UseEntityCallback.EVENT.invoker().interact(
                sp, level, InteractionHand.MAIN_HAND, target, new EntityHitResult(target));
        if (cb != InteractionResult.PASS) {{
            return cb;
        }}
        return {interact_call};
    }}"""
    else:
        sim_method = f"""private static InteractionResult simulateInteract(ServerPlayer sp, ServerLevel level, Entity target) {{
        return {interact_call};
    }}"""

    # Class header & event registration
    if loader == "fabric":
        cls_decl = """public class AutoScreenshotClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!ENABLED) return;
        ClientTickEvents.END_CLIENT_TICK.register(AutoScreenshotClient::onClientTick);
    }"""
        tick_sig = "private static void onClientTick(Minecraft mc) {\n        if (!ENABLED) return;"
    elif loader == "neoforge":
        cls_decl = """@EventBusSubscriber(modid = "laychenslie_gametest", value = Dist.CLIENT)
public class AutoScreenshotClient {"""
        tick_sig = """@SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();"""
    elif is_forge_bus7:
        cls_decl = """@Mod("laychenslie_gametest")
public class AutoScreenshotClient {
    public AutoScreenshotClient() {
        if (ENABLED && FMLEnvironment.dist == Dist.CLIENT) {
            TickEvent.ClientTickEvent.Post.BUS.addListener(AutoScreenshotClient::onClientTick);
        }
    }"""
        tick_sig = """private static void onClientTick(TickEvent.ClientTickEvent.Post event) {
        if (!ENABLED) return;
        Minecraft mc = Minecraft.getInstance();"""
    else:
        cls_decl = """@Mod.EventBusSubscriber(modid = "laychenslie_gametest", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AutoScreenshotClient {"""
        tick_sig = """@SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();"""

    imports_block = "\n".join(sorted(set([
        "import com.example.laychenslie.registry.ModItems;",
        "import net.minecraft.client.Minecraft;",
        "import net.minecraft.client.Screenshot;",
        "import net.minecraft.client.gui.screens.inventory.InventoryScreen;",
        "import net.minecraft.client.server.IntegratedServer;",
        "import net.minecraft.server.level.ServerLevel;",
        "import net.minecraft.server.level.ServerPlayer;",
        "import net.minecraft.world.InteractionHand;",
        "import net.minecraft.world.InteractionResult;",
        "import net.minecraft.world.item.ItemStack;",
        "import net.minecraft.world.item.Items;",
        "import net.minecraft.world.item.crafting.RecipeType;",
        "import net.minecraft.world.phys.AABB;",
        "import java.io.File;",
        "import java.io.IOException;",
        "import java.nio.charset.StandardCharsets;",
        "import java.nio.file.Files;",
        "import java.util.ArrayList;",
        "import java.util.Arrays;",
        "import java.util.List;",
    ] + ent_imports + extra_imports)))

    return f"""package com.example.laychenslie.gametest;

{imports_block}

{cls_decl}
    private static final boolean ENABLED = Boolean.getBoolean("laychen.autoShot");
    private static final String SHOT_DIR = System.getProperty("laychen.shotDir", "D:\\\\spawner\\\\screenshots\\\\{module}");

    private static int ticksInWorld = 0;
    private static int stage = 0;
    private static int waitTicks = 0;
    private static int shotSlot = 0;
    private static final List<String> checks = new ArrayList<>();
    {grab_field}

    {tick_sig}
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {{
            return;
        }}
        ticksInWorld++;
        if (waitTicks > 0) {{
            waitTicks--;
            return;
        }}

        switch (stage) {{
            case 0 -> {{
                if (ticksInWorld < 100) return;
                grab(mc, "01_arena_overview.png");
                checks.add("SHOT: 01_arena_overview.png captured");
                stage = 1;
                waitTicks = 30;
            }}
            case 1 -> {{
                IntegratedServer server = mc.getSingleplayerServer();
                server.execute(() -> runIntegratedChecks(server));
                stage = 2;
                waitTicks = 25;
            }}
            case 2 -> {{
                int found = findFilledBottleSlot(mc);
                if (found >= 0 && found < 9) {{
                    shotSlot = found;
                    {set_slot_mc}
                }}
                stage = 3;
                waitTicks = 12;
            }}
            case 3 -> {{
                grab(mc, "02_filled_bottle_hand.png");
                checks.add("SHOT: 02_filled_bottle_hand.png captured (slot=" + shotSlot + ")");
                mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
                {set_screen_stmt}
                stage = 4;
                waitTicks = 15;
            }}
            case 4 -> {{
                double guiScale = mc.getWindow().getGuiScale();
                int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2;
                int top = (mc.getWindow().getGuiScaledHeight() - 166) / 2;
                double px = (left + 8 + shotSlot * 18 + 8) * guiScale;
                double py = (top + 142 + 8) * guiScale;
                {mouse_move_body}
                stage = 5;
                waitTicks = 12;
            }}
            case 5 -> {{
                grab(mc, "03_inventory_tooltip.png");
                checks.add("SHOT: 03_inventory_tooltip.png captured");
                writeChecks();
                stage = 6;
                waitTicks = 20;
            }}
            case 6 -> {{
                moveScreenshots(mc);
                mc.stop();
                stage = 99;
            }}
            default -> {{}}
        }}
    }}

    private static void runIntegratedChecks(IntegratedServer server) {{
        try {{
            ServerPlayer sp = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            if (sp == null) {{
                checks.add("FAIL: No ServerPlayer found");
                return;
            }}
            ServerLevel level = {server_level_expr};
            AABB box = sp.getBoundingBox().inflate(16.0);

            {recipe_block}
            checks.add((recipeOk ? "PASS" : "FAIL") + ": Crafting recipe (4 glass + 1 button + 1 diamond -> empty_laychens_lie)");

            {set_slot_sp0}
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack({item_empty}, 16));
            List<Cow> cows = level.getEntitiesOfClass(Cow.class, box);
            if (!cows.isEmpty()) {{
                Cow cow = cows.get(0);
                InteractionResult res = simulateInteract(sp, level, cow);
                checks.add((res.consumesAction() && cow.isRemoved() ? "PASS" : "FAIL") + ": interactOn(Cow Bessie) captured=" + cow.isRemoved());
            }} else {{
                checks.add("FAIL: Cow Bessie not found in arena");
            }}

            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);
            if (!villagers.isEmpty()) {{
                Villager v = villagers.get(0);
                InteractionResult res = simulateInteract(sp, level, v);
                checks.add((res.consumesAction() && v.isRemoved() ? "PASS" : "FAIL") + ": interactOn(Villager) intercepted trade & captured=" + v.isRemoved());
            }} else {{
                checks.add("FAIL: Villager not found in arena");
            }}

            List<Horse> horses = level.getEntitiesOfClass(Horse.class, box);
            if (!horses.isEmpty()) {{
                Horse h = horses.get(0);
                InteractionResult res = simulateInteract(sp, level, h);
                checks.add((res.consumesAction() && h.isRemoved() && !sp.isPassenger() ? "PASS" : "FAIL") + ": interactOn(Horse) intercepted riding & captured=" + h.isRemoved());
            }} else {{
                checks.add("FAIL: Horse not found in arena");
            }}
        }} catch (Throwable t) {{
            checks.add("FAIL: Exception in integrated checks: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }}
    }}

    {sim_method}

    private static int findFilledBottleSlot(Minecraft mc) {{
        for (int i = 0; i < 36; i++) {{
            if (mc.player.getInventory().getItem(i).is({item_filled})) {{
                return i;
            }}
        }}
        return -1;
    }}

    {grab_method}

    {move_method}

    private static void writeChecks() {{
        try {{
            File dstDir = new File(SHOT_DIR);
            dstDir.mkdirs();
            Files.write(new File(dstDir, "checks.txt").toPath(), checks, StandardCharsets.UTF_8);
        }} catch (IOException ignored) {{}}
    }}
}}
"""

PACK_FORMATS = {
    "1.20.1": {"pack_format": 15},
    "1.21.1": {"pack_format": 34},
    "1.21.4": {"pack_format": 46},
    "1.21.7": {"pack_format": 64},
    "1.21.8": {"pack_format": 64},
    "1.21.11": {"min_format": [94, 1], "max_format": 94},
    "26.1": {"min_format": [101, 1], "max_format": [101, 1]},
    "26.2": {"min_format": [107, 1], "max_format": [107, 1]},
    "26.3": {"min_format": [121, 0], "max_format": [121, 0]},
    "26.4": {"min_format": [129, 0], "max_format": [129, 0]},
    "26.4.1": {"min_format": [129, 0], "max_format": [129, 0]},
}

def write_resources(mod_dir: str, loader: str, mc_ver: str):
    res_dir = os.path.join(mod_dir, "src", "gametest", "resources")
    os.makedirs(res_dir, exist_ok=True)
    if loader == "fabric":
        fmj_path = os.path.join(res_dir, "fabric.mod.json")
        if os.path.isfile(fmj_path):
            data = json.load(open(fmj_path, encoding="utf-8"))
        else:
            data = {
                "schemaVersion": 1,
                "id": "laychenslie_gametest",
                "version": "2.0.1",
                "name": "Laychen's Lie GameTest",
                "environment": "*",
                "entrypoints": {},
                "depends": {
                    "fabricloader": ">=0.15.0",
                    "minecraft": mc_ver,
                    "laychenslie": "*",
                    "fabric-api": "*",
                },
            }
        data.setdefault("entrypoints", {})["client"] = ["com.example.laychenslie.gametest.AutoScreenshotClient"]
        with open(fmj_path, "w", encoding="utf-8", newline="\n") as f:
            json.dump(data, f, indent=2)
    else:
        # pack.mcmeta
        pm = dict(PACK_FORMATS[mc_ver])
        pm["description"] = "Laychen's Lie GameTest resources"
        with open(os.path.join(res_dir, "pack.mcmeta"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"pack": pm}, f, indent=2)
        meta_dir = os.path.join(res_dir, "META-INF")
        os.makedirs(meta_dir, exist_ok=True)
        if loader == "neoforge":
            nf_path = os.path.join(meta_dir, "neoforge.mods.toml")
            if not os.path.isfile(nf_path):
                with open(nf_path, "w", encoding="utf-8", newline="\n") as f:
                    f.write(f"""modLoader="javafml"
loaderVersion="[4,)"
license="MIT"

[[mods]]
modId="laychenslie_gametest"
version="2.0.1"
displayName="Laychen's Lie GameTest"
description='''Dev-only automated screenshot verification for Laychen's Lie.'''

[[dependencies.laychenslie_gametest]]
modId="neoforge"
type="required"
versionRange="[{mc_ver if mc_ver.startswith('26.') else '21.'},)"
ordering="NONE"
side="BOTH"

[[dependencies.laychenslie_gametest]]
modId="laychenslie"
type="required"
versionRange="*"
ordering="AFTER"
side="BOTH"
""")
        else:
            # Forge
            main_toml = open(os.path.join(mod_dir, "src", "main", "resources", "META-INF", "mods.toml"), encoding="utf-8").read()
            ml = re.search(r'loaderVersion\s*=\s*"([^"]+)"', main_toml)
            lver = ml.group(1) if ml else "[47,)"
            fg_path = os.path.join(meta_dir, "mods.toml")
            if not os.path.isfile(fg_path):
                with open(fg_path, "w", encoding="utf-8", newline="\n") as f:
                    f.write(f"""modLoader="javafml"
loaderVersion="{lver}"
license="MIT"

[[mods]]
modId="laychenslie_gametest"
version="2.0.1"
displayName="Laychen's Lie GameTest"
description='''Dev-only automated screenshot verification for Laychen's Lie.'''

[[dependencies.laychenslie_gametest]]
modId="forge"
mandatory=true
versionRange="{lver}"
ordering="NONE"
side="BOTH"

[[dependencies.laychenslie_gametest]]
modId="laychenslie"
mandatory=true
versionRange="*"
ordering="AFTER"
side="BOTH"
""")

def patch_build_gradle(mod_dir: str, loader: str, mc_ver: str):
    bg_path = os.path.join(mod_dir, "build.gradle")
    txt = open(bg_path, encoding="utf-8").read()
    changed = False
    if "clientAutoShot" in txt:
        return False

    if loader == "fabric":
        if "sourceSets {" not in txt:
            block = """
sourceSets {
    gametest {
        compileClasspath += main.compileClasspath + main.output
        runtimeClasspath += main.runtimeClasspath + main.output
    }
}

loom {
    runs {
        clientAutoShot {
            inherit client
            name = "Client AutoShot"
            source sourceSets.gametest
            runDir "run"
        }
    }
}
"""
            txt = txt.replace("processResources {", block + "\nprocessResources {", 1)
            changed = True
        else:
            # Already has gametest sourceSet (e.g. fabric-1.20.1)
            run_snippet = """        clientAutoShot {
            inherit client
            name = "Client AutoShot"
            source sourceSets.gametest
            runDir "run"
        }"""
            txt = txt.replace('            runDir "build/gametest"\n        }', '            runDir "build/gametest"\n        }\n' + run_snippet, 1)
            changed = True
    elif loader == "neoforge":
        if "sourceSets {" not in txt:
            ss = """
sourceSets {
    gametest {
        compileClasspath += main.compileClasspath + main.output
        runtimeClasspath += main.runtimeClasspath + main.output
    }
}
"""
            txt = txt.replace("neoForge {", ss + "\nneoForge {", 1)
        run_snip = """        clientAutoShot {
            client()
            sourceSet = sourceSets.gametest
            gameDirectory = file('run')
        }
"""
        txt = txt.replace("        client {\n            client()\n        }\n", "        client {\n            client()\n        }\n" + run_snip, 1)
        if "laychenslie_gametest {" not in txt:
            txt = txt.replace(
                "        laychenslie {\n            sourceSet sourceSets.main\n        }\n",
                "        laychenslie {\n            sourceSet sourceSets.main\n        }\n        laychenslie_gametest {\n            sourceSet sourceSets.gametest\n        }\n",
                1,
            )
        changed = True
    elif loader == "forge" and ver_tuple(mc_ver) >= (1, 21):
        # FG7
        if "sourceSets {" not in txt:
            ss = """
sourceSets {
    gametest {
        compileClasspath += main.compileClasspath + main.output
        runtimeClasspath += main.runtimeClasspath + main.output
    }
}

sourceSets.main.output.resourcesDir = sourceSets.main.java.destinationDirectory
sourceSets.gametest.output.resourcesDir = sourceSets.gametest.java.destinationDirectory
"""
            txt = txt.replace("minecraft {", ss + "\nminecraft {", 1)
        run_snip = """        register('clientAutoShot') {
            mods {
                laychenslie {
                    sources(sourceSets.main, sourceSets.gametest)
                }
            }
        }
"""
        txt = txt.replace("        register('client')\n", "        register('client')\n\n" + run_snip, 1)
        changed = True

    if changed:
        with open(bg_path, "w", encoding="utf-8", newline="\n") as f:
            f.write(txt)
    return changed

def main():
    mods = sorted([d for d in os.listdir(ROOT) if re.match(r"^(fabric|forge|neoforge)-\d", d)])
    for m in mods:
        loader, mc_ver = m.split("-", 1)
        mod_dir = os.path.join(ROOT, m)
        java_path = os.path.join(mod_dir, "src", "gametest", "java", "com", "example", "laychenslie", "gametest", "AutoScreenshotClient.java")
        os.makedirs(os.path.dirname(java_path), exist_ok=True)
        # Keep existing verified fabric-26.4.1? Actually overwrite with unified version (same logic + ticksInWorld=100)
        with open(java_path, "w", encoding="utf-8", newline="\n") as f:
            f.write(gen_java(m, loader, mc_ver))
        write_resources(mod_dir, loader, mc_ver)
        bg_changed = patch_build_gradle(mod_dir, loader, mc_ver)
        print(f"[OK] {m:18s} | build.gradle={'patched' if bg_changed else 'unchanged'}")

if __name__ == "__main__":
    main()
