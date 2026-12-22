package com.example.laychenslie.gametest;

import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class LaychensLieGameTests {

    @GameTest
    public void captureAndReleaseCow(GameTestHelper helper) {
        BlockPos basePos = new BlockPos(1, 1, 1);
        helper.setBlock(basePos, Blocks.STONE);
        BlockPos mobPos = basePos.above();

        Cow cow = helper.spawn(EntityTypes.COW, mobPos);
        cow.setHealth(6.0F);
        cow.setCustomName(Component.literal("Bessie"));

        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack emptyStack = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyStack);

        InteractionResult capRes = ((EmptyLaychensLieItem) emptyStack.getItem())
                .captureEntity(emptyStack, player, cow, InteractionHand.MAIN_HAND);
        helper.assertTrue(capRes.consumesAction(), "Capture should succeed");
        helper.assertTrue(cow.isRemoved(), "Captured cow must be removed from world");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Survival empty stack should decrement from 2 to 1");

        ItemStack filled = findItem(player, ModItems.FILLED_LAYCHENS_LIE);
        helper.assertTrue(!filled.isEmpty(), "Filled bottle should be added to player inventory");
        CustomData cd = filled.get(DataComponents.CUSTOM_DATA);
        helper.assertTrue(cd != null, "Filled bottle must have CUSTOM_DATA");
        CompoundTag entityTag = cd.copyTag().getCompound("CapturedEntity").orElseThrow();
        helper.assertTrue("minecraft:cow".equals(entityTag.getString("id").orElse("")), "Entity id must be minecraft:cow");
        helper.assertTrue(Math.abs(entityTag.getFloat("Health").orElse(0f) - 6.0f) < 0.1f, "Health must be 6.0");
        helper.assertTrue("Bessie".equals(filled.getHoverName().getString()), "Bottle name must match cow name");

        for (String forbidden : new String[]{"UUID", "Pos", "Motion", "FallDistance", "Passengers", "Leash", "leash"}) {
            helper.assertTrue(!entityTag.contains(forbidden), "Captured NBT must not contain " + forbidden);
        }

        // Release onto basePos (spawns at mobPos)
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);
        filled.remove(DataComponents.CUSTOM_NAME); // keep data intact; just ensure useOn works cleanly
        UseOnContext ctx = makeUseOnContext(helper, player, basePos);
        InteractionResult relRes = ModItems.FILLED_LAYCHENS_LIE.useOn(ctx);
        helper.assertTrue(relRes.consumesAction(), "Release should succeed");
        helper.assertTrue(player.getMainHandItem().is(ModItems.EMPTY_LAYCHENS_LIE), "Empty bottle should be returned to hand");

        BlockPos absMob = helper.absolutePos(mobPos);
        List<Cow> cows = helper.getLevel().getEntitiesOfClass(Cow.class, new AABB(absMob).inflate(2.0));
        helper.assertTrue(cows.size() == 1, "Exactly one cow should be released, found: " + cows.size());
        Cow released = cows.get(0);
        helper.assertTrue(Math.abs(released.getHealth() - 6.0f) < 0.1f, "Released cow health must be 6.0, got: " + released.getHealth());
        helper.assertTrue(released.hasCustomName() && "Bessie".equals(released.getCustomName().getString()), "Released cow custom name must be preserved");
        helper.succeed();
    }

    @GameTest
    public void creativeKeepsEmptyStack(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(1, 2, 1));
        Player player = helper.makeMockServerPlayer(GameType.CREATIVE);
        ItemStack emptyStack = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 16);
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyStack);

        InteractionResult res = ((EmptyLaychensLieItem) emptyStack.getItem())
                .captureEntity(emptyStack, player, pig, InteractionHand.MAIN_HAND);
        helper.assertTrue(res.consumesAction(), "Creative capture should succeed");
        helper.assertTrue(pig.isRemoved(), "Pig must be removed");
        helper.assertTrue(player.getMainHandItem().is(ModItems.EMPTY_LAYCHENS_LIE) && player.getMainHandItem().getCount() == 16,
                "Creative player must keep full stack of 16 empty bottles");
        helper.assertTrue(!findItem(player, ModItems.FILLED_LAYCHENS_LIE).isEmpty(),
                "Filled bottle must be added to creative inventory");
        helper.succeed();
    }

    @GameTest
    public void cannotCapturePlayer(GameTestHelper helper) {
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        Player target = helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack emptyStack = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyStack);

        InteractionResult res = ((EmptyLaychensLieItem) emptyStack.getItem())
                .captureEntity(emptyStack, player, target, InteractionHand.MAIN_HAND);
        helper.assertTrue(res == InteractionResult.PASS, "Capturing player must return PASS");
        helper.assertTrue(!target.isRemoved(), "Target player must not be removed");
        helper.succeed();
    }

    @GameTest
    public void ignoresDeadAndRemovedEntity(GameTestHelper helper) {
        Sheep sheep = helper.spawn(EntityTypes.SHEEP, new BlockPos(1, 2, 1));
        sheep.discard();
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack emptyStack = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyStack);

        InteractionResult res = ((EmptyLaychensLieItem) emptyStack.getItem())
                .captureEntity(emptyStack, player, sheep, InteractionHand.MAIN_HAND);
        helper.assertTrue(res == InteractionResult.PASS, "Capturing removed entity must return PASS");
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "Empty bottle must not be consumed");
        helper.succeed();
    }

    @GameTest
    public void clearsPassengersAndMotion(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityTypes.PIG, new BlockPos(1, 2, 1));
        Chicken chicken = helper.spawn(EntityTypes.CHICKEN, new BlockPos(1, 2, 1));
        chicken.startRiding(pig, true, false);
        pig.setDeltaMovement(2.0, 3.0, 2.0);
        pig.fallDistance = 50.0;

        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);
        ItemStack emptyStack = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, emptyStack);

        InteractionResult res = ((EmptyLaychensLieItem) emptyStack.getItem())
                .captureEntity(emptyStack, player, pig, InteractionHand.MAIN_HAND);
        helper.assertTrue(res.consumesAction(), "Capture should succeed");
        helper.assertTrue(pig.isRemoved(), "Pig must be removed");
        helper.assertTrue(!chicken.isRemoved(), "Passenger chicken must be ejected and kept alive");
        helper.assertTrue(!chicken.isPassenger(), "Chicken must no longer be riding");

        CompoundTag entityTag = player.getMainHandItem().get(DataComponents.CUSTOM_DATA)
                .copyTag().getCompound("CapturedEntity").orElseThrow();
        for (String forbidden : new String[]{"UUID", "Pos", "Motion", "FallDistance", "Passengers", "Leash", "leash"}) {
            helper.assertTrue(!entityTag.contains(forbidden), "Captured NBT must not contain " + forbidden);
        }
        helper.succeed();
    }

    @GameTest
    public void unknownEntityIdDoesNotConsumeOrSpawnPig(GameTestHelper helper) {
        BlockPos basePos = new BlockPos(1, 1, 1);
        helper.setBlock(basePos, Blocks.STONE);
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);

        ItemStack filled = new ItemStack(ModItems.FILLED_LAYCHENS_LIE, 1);
        CompoundTag entityTag = new CompoundTag();
        entityTag.putString("id", "laychenslie:nonexistent_mob");
        CompoundTag root = new CompoundTag();
        root.put("CapturedEntity", entityTag);
        filled.set(DataComponents.CUSTOM_DATA, CustomData.of(root));
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);

        InteractionResult res = ModItems.FILLED_LAYCHENS_LIE.useOn(makeUseOnContext(helper, player, basePos));
        helper.assertTrue(res == InteractionResult.PASS, "Unknown entity id must return PASS");
        helper.assertTrue(player.getMainHandItem().is(ModItems.FILLED_LAYCHENS_LIE), "Bottle must not be consumed");

        List<Pig> pigs = helper.getLevel().getEntitiesOfClass(Pig.class, new AABB(helper.absolutePos(basePos.above())).inflate(3.0));
        helper.assertTrue(pigs.isEmpty(), "Unknown entity id must NEVER spawn a fallback Pig");
        helper.succeed();
    }

    @GameTest
    public void emptyBottleDataDoesNotConsume(GameTestHelper helper) {
        BlockPos basePos = new BlockPos(1, 1, 1);
        helper.setBlock(basePos, Blocks.STONE);
        Player player = helper.makeMockServerPlayer(GameType.SURVIVAL);

        ItemStack filled = new ItemStack(ModItems.FILLED_LAYCHENS_LIE, 1);
        player.setItemInHand(InteractionHand.MAIN_HAND, filled);

        InteractionResult res = ModItems.FILLED_LAYCHENS_LIE.useOn(makeUseOnContext(helper, player, basePos));
        helper.assertTrue(res == InteractionResult.PASS, "Empty filled bottle must return PASS");
        helper.assertTrue(player.getMainHandItem().is(ModItems.FILLED_LAYCHENS_LIE), "Bottle must not be consumed");
        helper.succeed();
    }

    private static ItemStack findItem(Player player, net.minecraft.world.item.Item target) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.is(target)) return s;
        }
        return ItemStack.EMPTY;
    }

    private static UseOnContext makeUseOnContext(GameTestHelper helper, Player player, BlockPos relPos) {
        BlockPos absPos = helper.absolutePos(relPos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absPos), Direction.UP, absPos, false);
        return new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
    }
}
