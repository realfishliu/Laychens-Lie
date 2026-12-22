package com.example.laychenslie.item;

import com.example.laychenslie.registry.ModItems;
import net.minecraft.ChatFormatting;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.Locale;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;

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
                        tooltipAdder.accept(Component.translatable("tooltip.laychenslie.health").withStyle(ChatFormatting.RED)
                            .append(Component.literal(String.format(Locale.ROOT, "%.1f", health)).withStyle(ChatFormatting.WHITE)));
                    });
                    entityData.getString("id").ifPresent(id -> {
                        tooltipAdder.accept(Component.translatable("tooltip.laychenslie.type").withStyle(ChatFormatting.GRAY)
                            .append(resolveEntityName(id).copy().withStyle(ChatFormatting.WHITE)));
                    });
                });
            }
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        ItemStack stack = context.getItemInHand();
        CustomData customData = stack.get(DataComponents.CUSTOM_DATA);
        if (customData == null) {
            return InteractionResult.PASS;
        }
        CompoundTag rootTag = customData.copyTag();
        if (!rootTag.contains("CapturedEntity")) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        Player player = context.getPlayer();
        BlockPos spawnPos = context.getClickedPos().relative(context.getClickedFace());
        if (player != null && (player.isSpectator() || !player.mayUseItemAt(spawnPos, context.getClickedFace(), stack) || !level.mayInteract(player, spawnPos))) {
            return InteractionResult.PASS;
        }
        Optional<CompoundTag> entityDataOpt = rootTag.getCompound("CapturedEntity");
        if (entityDataOpt.isPresent()) {
            CompoundTag entityData = entityDataOpt.get();
            ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), entityData);
            Optional<Entity> entityOpt = EntityType.create(input, level, new EntitySpawnRequest(EntitySpawnReason.SPAWN_ITEM_USE, false));

            if (entityOpt.isPresent()) {
                Entity entity = entityOpt.get();
                float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
                entity.setPos(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);
                entity.setYRot(yaw);
                if (entity instanceof LivingEntity living) {
                    living.setYHeadRot(yaw);
                }
                if (!level.noCollision(entity)) {
                    double sx = context.getClickedFace().getStepX() * 0.5;
                    double sy = Math.max(0.0, context.getClickedFace().getStepY() * 0.5);
                    double sz = context.getClickedFace().getStepZ() * 0.5;
                    entity.setPos(spawnPos.getX() + 0.5 + sx, spawnPos.getY() + sy, spawnPos.getZ() + 0.5 + sz);
                    if (!level.noCollision(entity)) {
                        entity.setPos(spawnPos.getX() + 0.5, spawnPos.getY() + 1.0, spawnPos.getZ() + 0.5);
                        if (!level.noCollision(entity)) {
                            return InteractionResult.PASS;
                        }
                    }
                }
                if (level.addFreshEntity(entity)) {
                    level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.BOTTLE_EMPTY, SoundSource.PLAYERS, 1.0F, 1.0F);
                    if (player != null && !player.isCreative()) {
                        stack.shrink(1);
                        ItemStack emptyBottle = new ItemStack(ModItems.EMPTY_LAYCHENS_LIE.get());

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
        return InteractionResult.PASS;
    }

    private static Component resolveEntityName(String id) {
        Identifier parsed = Identifier.tryParse(id);
        if (parsed != null) {
            Optional<EntityType<?>> type = BuiltInRegistries.ENTITY_TYPE.getOptional(parsed);
            if (type.isPresent()) {
                return type.get().getDescription();
            }
        }
        return Component.literal(id);
    }
}
