package com.example.laychenslie.event;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.registry.ModItems;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid = LaychensLieMod.MOD_ID)
public class ModNeoForgeEvents {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return; // NEVER cancel on client side! This ensures the interact packet is transmitted to the server!
        }

        ItemStack stack = event.getItemStack();

        // If player is holding empty bottle
        if (stack.getItem() instanceof EmptyLaychensLieItem) {
            if (event.getTarget() instanceof LivingEntity livingTarget) {
                InteractionResult result = ((EmptyLaychensLieItem) stack.getItem()).captureEntity(stack, event.getEntity(), livingTarget, event.getHand());

                if (result.consumesAction()) {
                    // Cancel on server side to block native horse riding, villager trading, etc.
                    event.setCanceled(true);
                    event.setCancellationResult(result);
                }
            }
        }
    }
}
