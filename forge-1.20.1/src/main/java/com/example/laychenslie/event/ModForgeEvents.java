package com.example.laychenslie.event;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LaychensLieMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ModForgeEvents {

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide) {
            return; // Let client send the interact packet to the server
        }

        ItemStack stack = event.getItemStack();
        
        if (stack.getItem() instanceof EmptyLaychensLieItem) {
            if (event.getTarget() instanceof LivingEntity livingTarget) {
                
                InteractionResult result = ((EmptyLaychensLieItem) stack.getItem()).captureEntity(stack, event.getEntity(), livingTarget, event.getHand());
                
                if (result.consumesAction()) {
                    // Block default entity interactions (e.g. villager trading, horse riding)
                    event.setCanceled(true);
                    event.setCancellationResult(result);
                }
            }
        }
    }
}