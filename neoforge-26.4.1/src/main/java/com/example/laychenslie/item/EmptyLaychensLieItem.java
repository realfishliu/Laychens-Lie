package com.example.laychenslie.item;

import com.example.laychenslie.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Prediction;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;

public class EmptyLaychensLieItem extends Item {
    public EmptyLaychensLieItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        return captureEntity(stack, player, interactionTarget, usedHand);
    }

    public InteractionResult captureEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        if (player.isSpectator() || interactionTarget instanceof Player || interactionTarget instanceof EnderDragon || !interactionTarget.isAlive() || interactionTarget.isRemoved() || interactionTarget.isDeadOrDying()) {
            return InteractionResult.PASS;
        }

        if (!player.level().mayInteract(player, interactionTarget.blockPosition())) {
            return InteractionResult.PASS;
        }

        if (player.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        Identifier entityId = BuiltInRegistries.ENTITY_TYPE.getKey(interactionTarget.getType());

        if (entityId != null) {
            interactionTarget.ejectPassengers();
            interactionTarget.stopRiding();

            TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, interactionTarget.level().registryAccess());
            output.putString("id", entityId.toString());
            interactionTarget.saveWithoutId(output);

            CompoundTag entityData = output.buildResult();

            // Strip identity/position tags to avoid UUID collisions on respawn
            entityData.remove("UUID");
            entityData.remove("Pos");
            entityData.remove("Motion");
            entityData.remove("FallDistance");
            entityData.remove("Passengers");
            entityData.remove("Leash");
            entityData.remove("leash");

            ItemStack filledBottle = new ItemStack(ModItems.FILLED_LAYCHENS_LIE.get());

            CompoundTag customTag = new CompoundTag();
            customTag.put("CapturedEntity", entityData);
            filledBottle.set(DataComponents.CUSTOM_DATA, CustomData.of(customTag));

            filledBottle.set(DataComponents.CUSTOM_NAME, interactionTarget.getName());

            interactionTarget.discard();

            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);

            if (player.isCreative()) {
                if (!player.getInventory().add(filledBottle)) {
                    player.drop(filledBottle, false, Prediction.SERVER_ONLY);
                }
            } else {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    player.setItemInHand(usedHand, filledBottle);
                } else {
                    if (!player.getInventory().add(filledBottle)) {
                        player.drop(filledBottle, false, Prediction.SERVER_ONLY);
                    }
                }
            }

            player.containerMenu.broadcastChanges();
            player.inventoryMenu.broadcastChanges();

            return InteractionResult.SUCCESS;
        }

        return InteractionResult.PASS;
    }
}
