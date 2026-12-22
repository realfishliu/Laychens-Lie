package com.example.laychenslie.gametest;

import com.example.laychenslie.registry.ModItems;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

@Mod.EventBusSubscriber(modid = "laychenslie", bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public class AutoScreenshotClient {
    private static final boolean ENABLED = Boolean.getBoolean("laychen.autoShot");
    private static final String SHOT_DIR = System.getProperty("laychen.shotDir", "D:\\spawner\\screenshots\\forge-1.21.1");

    private static int ticksInWorld = 0;
    private static int stage = 0;
    private static int waitTicks = 0;
    private static int shotSlot = 0;
    private static final List<String> checks = new ArrayList<>();
    

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        if (!ENABLED) return;
        System.out.println("[AutoShot] ServerAboutToStartEvent fired, ensuring LootModifierManager...");
        try {
            Class<?> fih = Class.forName("net.minecraftforge.common.ForgeInternalHandler");
            java.lang.reflect.Field inst = fih.getDeclaredField("INSTANCE");
            inst.setAccessible(true);
            if (inst.get(null) == null) {
                Class<?> lmmCls = Class.forName("net.minecraftforge.common.loot.LootModifierManager");
                Object lmm = lmmCls.getConstructor(net.minecraft.core.HolderLookup.Provider.class)
                        .newInstance(event.getServer().registryAccess());
                inst.set(null, lmm);
                System.out.println("[AutoShot] Initialized null ForgeInternalHandler.INSTANCE");
                checks.add("INFO: Initialized null ForgeInternalHandler.INSTANCE for quickPlay");
            }
        } catch (Throwable t) {
            System.out.println("[AutoShot] ensureForgeLootModifier failed: " + t);
            checks.add("WARN: ensureForgeLootModifier: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticksInWorld++;
        if (ticksInWorld == 1) {
            ensureForgeLootModifier(mc.getSingleplayerServer());
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }

        switch (stage) {
            case 0 -> {
                if (ticksInWorld < 100) return;
                grab(mc, "01_arena_overview.png");
                checks.add("SHOT: 01_arena_overview.png captured");
                stage = 1;
                waitTicks = 30;
            }
            case 1 -> {
                IntegratedServer server = mc.getSingleplayerServer();
                server.execute(() -> runIntegratedChecks(server));
                stage = 2;
                waitTicks = 25;
            }
            case 2 -> {
                int found = findFilledBottleSlot(mc);
                if (found >= 0 && found < 9) {
                    shotSlot = found;
                    mc.player.getInventory().selected = found;
                }
                stage = 3;
                waitTicks = 12;
            }
            case 3 -> {
                grab(mc, "02_filled_bottle_hand.png");
                checks.add("SHOT: 02_filled_bottle_hand.png captured (slot=" + shotSlot + ")");
                mc.player.getRecipeBook().setOpen(RecipeBookType.CRAFTING, false);
                mc.setScreen(new InventoryScreen(mc.player));
                stage = 4;
                waitTicks = 15;
            }
            case 4 -> {
                double guiScale = mc.getWindow().getGuiScale();
                int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2;
                int top = (mc.getWindow().getGuiScaledHeight() - 166) / 2;
                double px = (left + 8 + shotSlot * 18 + 8) * guiScale;
                double py = (top + 142 + 8) * guiScale;
                GLFW.glfwSetCursorPos(mc.getWindow().getWindow(), px, py);
                try {
                    Method m = mc.mouseHandler.getClass().getDeclaredMethod("onMove", long.class, double.class, double.class);
                    m.setAccessible(true);
                    m.invoke(mc.mouseHandler, mc.getWindow().getWindow(), px, py);
                } catch (Throwable ignored) {}
                stage = 5;
                waitTicks = 12;
            }
            case 5 -> {
                grab(mc, "03_inventory_tooltip.png");
                checks.add("SHOT: 03_inventory_tooltip.png captured");
                writeChecks();
                stage = 6;
                waitTicks = 20;
            }
            case 6 -> {
                moveScreenshots(mc);
                mc.stop();
                stage = 99;
            }
            default -> {}
        }
    }

    private static void ensureForgeLootModifier(IntegratedServer server) {
        server.execute(() -> {
            try {
                Class<?> fih = Class.forName("net.minecraftforge.common.ForgeInternalHandler");
                java.lang.reflect.Field inst = fih.getDeclaredField("INSTANCE");
                inst.setAccessible(true);
                if (inst.get(null) == null) {
                    Class<?> lmmCls = Class.forName("net.minecraftforge.common.loot.LootModifierManager");
                    Object lmm = lmmCls.getConstructor(net.minecraft.core.HolderLookup.Provider.class)
                            .newInstance(server.registryAccess());
                    inst.set(null, lmm);
                    checks.add("INFO: Initialized null ForgeInternalHandler.INSTANCE for quickPlay");
                }
            } catch (Throwable t) {
                checks.add("WARN: ensureForgeLootModifier: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            }
        });
    }

    private static void runIntegratedChecks(IntegratedServer server) {
        try {
            ServerPlayer sp = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            if (sp == null) {
                checks.add("FAIL: No ServerPlayer found");
                return;
            }
            ServerLevel level = sp.serverLevel();
            AABB box = sp.getBoundingBox().inflate(16.0);

            List<ItemStack> grid = Arrays.asList(
                    new ItemStack(Items.GLASS), new ItemStack(Items.OAK_BUTTON), new ItemStack(Items.GLASS),
                    ItemStack.EMPTY,            new ItemStack(Items.DIAMOND),    ItemStack.EMPTY,
                    new ItemStack(Items.GLASS), ItemStack.EMPTY,                 new ItemStack(Items.GLASS)
            );
            CraftingInput input = CraftingInput.of(3, 3, grid);
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
            boolean recipeOk = recipe.isPresent() && recipe.get().value().assemble(input, level.registryAccess()).is(ModItems.EMPTY_LAYCHENS_LIE.get());
            checks.add((recipeOk ? "PASS" : "FAIL") + ": Crafting recipe (4 glass + 1 button + 1 diamond -> empty_laychens_lie)");

            sp.getInventory().selected = 0;
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_LAYCHENS_LIE.get(), 16));
            List<Cow> cows = level.getEntitiesOfClass(Cow.class, box);
            if (!cows.isEmpty()) {
                Cow cow = cows.get(0);
                InteractionResult res = simulateInteract(sp, level, cow);
                checks.add((res.consumesAction() && cow.isRemoved() ? "PASS" : "FAIL") + ": interactOn(Cow Bessie) captured=" + cow.isRemoved());
            } else {
                checks.add("FAIL: Cow Bessie not found in arena");
            }

            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, box);
            if (!villagers.isEmpty()) {
                Villager v = villagers.get(0);
                InteractionResult res = simulateInteract(sp, level, v);
                checks.add((res.consumesAction() && v.isRemoved() ? "PASS" : "FAIL") + ": interactOn(Villager) intercepted trade & captured=" + v.isRemoved());
            } else {
                checks.add("FAIL: Villager not found in arena");
            }

            List<Horse> horses = level.getEntitiesOfClass(Horse.class, box);
            if (!horses.isEmpty()) {
                Horse h = horses.get(0);
                InteractionResult res = simulateInteract(sp, level, h);
                checks.add((res.consumesAction() && h.isRemoved() && !sp.isPassenger() ? "PASS" : "FAIL") + ": interactOn(Horse) intercepted riding & captured=" + h.isRemoved());
            } else {
                checks.add("FAIL: Horse not found in arena");
            }
        } catch (Throwable t) {
            checks.add("FAIL: Exception in integrated checks: " + t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    private static InteractionResult simulateInteract(ServerPlayer sp, ServerLevel level, Entity target) {
        return sp.interactOn(target, InteractionHand.MAIN_HAND);
    }

    private static int findFilledBottleSlot(Minecraft mc) {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getItem(i).is(ModItems.FILLED_LAYCHENS_LIE.get())) {
                return i;
            }
        }
        return -1;
    }

    private static void grab(Minecraft mc, String name) {
        File dstDir = new File(SHOT_DIR);
        dstDir.mkdirs();
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> {});
    }

    private static void moveScreenshots(Minecraft mc) {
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
    }

    private static void writeChecks() {
        try {
            File dstDir = new File(SHOT_DIR);
            dstDir.mkdirs();
            Files.write(new File(dstDir, "checks.txt").toPath(), checks, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }
}
