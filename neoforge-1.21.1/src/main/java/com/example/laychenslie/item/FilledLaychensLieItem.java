package com.example.laychenslie.item;

import com.example.laychenslie.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.List;

public class FilledLaychensLieItem extends Item {
    public FilledLaychensLieItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltipComponents, TooltipFlag tooltipFlag) {
        super.appendHoverText(stack, context, tooltipComponents, tooltipFlag);

        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            CompoundTag tag = customData.copyTag();
            if (tag.contains("CapturedEntity")) {
                CompoundTag entityData = tag.getCompound("CapturedEntity");

                // Decode and display specific NBTs for readability
                if (entityData.contains("Health")) {
                    float health = entityData.getFloat("Health");
                    tooltipComponents.add(Component.literal("§cHealth: §f" + String.format("%.1f", health)));
                }
                if (entityData.contains("id")) {
                    tooltipComponents.add(Component.literal("§7Type: §f" + entityData.getString("id")));
                }
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            ItemStack stack = context.getItemInHand();
            CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
            if (customData != null) {
                CompoundTag tag = customData.copyTag();
                if (tag.contains("CapturedEntity")) {
                    CompoundTag entityData = tag.getCompound("CapturedEntity");
                    ResourceLocation id = ResourceLocation.tryParse(entityData.getString("id"));
                    if (id != null) {
                        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(id);
                        if (type != null) {
                            BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
                            Entity entity = type.create(level);

                            if (entity != null) {
                                // Load the exact previous data
                                entity.load(entityData);
                                // Reset the position to exactly where the player clicked
                                entity.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
                                level.addFreshEntity(entity);

                                Player player = context.getPlayer();
                                if (player != null && !player.isCreative()) {
                                    stack.shrink(1);
                                    ItemStack emptyBottle = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE.get());

                                    if (stack.isEmpty()) {
                                        player.setItemInHand(context.getHand(), emptyBottle);
                                    } else {
                                        if (!player.getInventory().add(emptyBottle)) {
                                            player.drop(emptyBottle, false);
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
        }
        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }
}
