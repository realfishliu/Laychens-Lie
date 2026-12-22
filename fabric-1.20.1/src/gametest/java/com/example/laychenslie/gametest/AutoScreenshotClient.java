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
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public class AutoScreenshotClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (!ENABLED) return;
        ClientTickEvents.END_CLIENT_TICK.register(AutoScreenshotClient::onClientTick);
    }
    private static final boolean ENABLED = Boolean.getBoolean("laychen.autoShot");
    private static final String SHOT_DIR = System.getProperty("laychen.shotDir", "D:\\spawner\\screenshots\\fabric-1.20.1");

    private static int ticksInWorld = 0;
    private static int stage = 0;
    private static int waitTicks = 0;
    private static int shotSlot = 0;
    private static final List<String> checks = new ArrayList<>();
    

    private static void onClientTick(Minecraft mc) {
        if (!ENABLED) return;
        if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticksInWorld++;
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

    private static void runIntegratedChecks(IntegratedServer server) {
        try {
            ServerPlayer sp = server.getPlayerList().getPlayers().isEmpty() ? null : server.getPlayerList().getPlayers().get(0);
            if (sp == null) {
                checks.add("FAIL: No ServerPlayer found");
                return;
            }
            ServerLevel level = sp.serverLevel();
            AABB box = sp.getBoundingBox().inflate(16.0);

            CraftingContainer grid = new TransientCraftingContainer(new AbstractContainerMenu(MenuType.CRAFTING, 0) {
                @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player p, int i) { return ItemStack.EMPTY; }
                @Override public boolean stillValid(net.minecraft.world.entity.player.Player p) { return true; }
            }, 3, 3);
            grid.setItem(0, new ItemStack(Items.GLASS));
            grid.setItem(1, new ItemStack(Items.OAK_BUTTON));
            grid.setItem(2, new ItemStack(Items.GLASS));
            grid.setItem(4, new ItemStack(Items.DIAMOND));
            grid.setItem(6, new ItemStack(Items.GLASS));
            grid.setItem(8, new ItemStack(Items.GLASS));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level);
            boolean recipeOk = recipe.isPresent() && recipe.get().assemble(grid, level.registryAccess()).is(ModItems.EMPTY_LAYCHENS_LIE);
            checks.add((recipeOk ? "PASS" : "FAIL") + ": Crafting recipe (4 glass + 1 button + 1 diamond -> empty_laychens_lie)");

            sp.getInventory().selected = 0;
            sp.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 16));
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
        InteractionResult cb = UseEntityCallback.EVENT.invoker().interact(
                sp, level, InteractionHand.MAIN_HAND, target, new EntityHitResult(target));
        if (cb != InteractionResult.PASS) {
            return cb;
        }
        return sp.interactOn(target, InteractionHand.MAIN_HAND);
    }

    private static int findFilledBottleSlot(Minecraft mc) {
        for (int i = 0; i < 36; i++) {
            if (mc.player.getInventory().getItem(i).is(ModItems.FILLED_LAYCHENS_LIE)) {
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
