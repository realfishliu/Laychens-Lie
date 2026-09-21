package com.example.laychenslie.item;

import com.example.laychenslie.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Prediction;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;

import java.util.Optional;
import java.util.function.Consumer;

public class FilledLaychensLieItem extends Item {
    public FilledLaychensLieItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltipAdder, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, display, tooltipAdder, tooltipFlag);

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("CapturedEntity")) {
                tag.getCompound("CapturedEntity").ifPresent(entityData -> {
                    entityData.getFloat("Health").ifPresent(health -> {
                        tooltipAdder.accept(Component.literal("§cHealth: §f" + String.format("%.1f", health)));
                    });
                    entityData.getString("id").ifPresent(id -> {
                        tooltipAdder.accept(Component.literal("§7Type: §f" + id));
                    });
                });
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide()) {
            ItemStack stack = context.getItemInHand();
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains("CapturedEntity")) {
                    Optional<CompoundTag> entityDataOpt = tag.getCompound("CapturedEntity");
                    if (entityDataOpt.isPresent()) {
                        CompoundTag entityData = entityDataOpt.get();
                        ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), entityData);
                        Optional<Entity> entityOpt = EntityType.create(input, level, new EntitySpawnRequest(EntitySpawnReason.SPAWN_ITEM_USE, false));

                        if (entityOpt.isPresent()) {
                            Entity entity = entityOpt.get();
                            BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
                            entity.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
                            level.addFreshEntity(entity);

                            Player player = context.getPlayer();
                            if (player != null && !player.isCreative()) {
                                stack.shrink(1);
                                ItemStack emptyBottle = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE);

                                if (stack.isEmpty()) {
                                    player.setItemInHand(context.getHand(), emptyBottle);
                                } else {
                                    if (!player.getInventory().add(emptyBottle)) {
                                        player.drop(emptyBottle, false, Prediction.SERVER_ONLY);
                                    }
                                }
                                player.containerMenu.broadcastChanges();
                                player.inventoryMenu.broadcastChanges();
                            }
                            return InteractionResult.SUCCESS;
                        }
                    }
                }
            }
        }
        return InteractionResult.SUCCESS;
    }
}
