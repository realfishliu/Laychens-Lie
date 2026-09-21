package com.example.laychenslie.event;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.registry.ModItems;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// Note: This uses Bus.FORGE to listen to in-game player events
@Mod.EventBusSubscriber(modid = LaychensLieMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModForgeEvents {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) {
            return; // NEVER cancel on client side! This ensures the interact packet is transmitted to the server!
        }

        ItemStack stack = event.getItemStack();
        
        // If the player is holding our empty bottle
        if (stack.getItem() instanceof EmptyLaychensLieItem) {
            if (event.getTarget() instanceof LivingEntity livingTarget) {
                
                // Forcefully run our custom capture logic first
                InteractionResult result = ((EmptyLaychensLieItem) stack.getItem()).captureEntity(stack, event.getEntity(), livingTarget, event.getHand());
                
                if (result.consumesAction()) {
                    // Cancel on server side to block native horse riding and villager trading
                    event.setCanceled(true);
                    event.setCancellationResult(result);
                }
            }
        }
    }
}