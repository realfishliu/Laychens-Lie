package com.example.laychenslie.item;

import com.example.laychenslie.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;

public class EmptyLaychensLieItem extends Item {
    public EmptyLaychensLieItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true; 
    }

    // Vanilla method is kept as a silent fallback, but the Forge Event handles the actual priority call
    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        return captureEntity(stack, player, interactionTarget, usedHand);
    }

    // Our custom capture logic called directly by the Forge Event to bypass native entity behaviors
    public InteractionResult captureEntity(ItemStack stack, Player player, LivingEntity interactionTarget, InteractionHand usedHand) {
        // Prevent catching players or dead/removed entities
        if (interactionTarget instanceof Player || !interactionTarget.isAlive()) {
            return InteractionResult.PASS;
        }

        if (player.level().isClientSide) {
            return InteractionResult.SUCCESS;
        }

        CompoundTag entityData = new CompoundTag();
        ResourceLocation entityId = ForgeRegistries.ENTITY_TYPES.getKey(interactionTarget.getType());
        
        if (entityId != null) {
            entityData.putString("id", entityId.toString());
            interactionTarget.saveWithoutId(entityData);
            
            // Remove UUID so it can be spawned as a fresh entity later without conflicts
            entityData.remove("UUID");

            ItemStack filledBottle = new ItemStack(ModItems.FILLED_LAYCHENS_LIE.get());
            CompoundTag tag = filledBottle.getOrCreateTag();
            tag.put("CapturedEntity", entityData);

            // Set the bottle's name to the entity's exact tagged or default name
            filledBottle.setHoverName(interactionTarget.getName());

            // Remove the creature from the world
            interactionTarget.discard();

            // Play sound effect for user feedback
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BOTTLE_FILL, SoundSource.PLAYERS, 1.0F, 1.0F);

            if (player.isCreative()) {
                player.setItemInHand(usedHand, filledBottle);
            } else {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    player.setItemInHand(usedHand, filledBottle);
                } else {
                    if (!player.getInventory().add(filledBottle)) {
                        player.drop(filledBottle, false);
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