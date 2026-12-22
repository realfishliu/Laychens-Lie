package com.example.laychenslie.event;

import com.example.laychenslie.item.EmptyLaychensLieItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

public class ModForgeEvents {

    public static void register() {
        PlayerInteractEvent.EntityInteract.BUS.addListener(ModForgeEvents::onEntityInteract);
    }

    public static boolean onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide()) {
            return false;
        }

        ItemStack stack = event.getItemStack();
        if (stack.getItem() instanceof EmptyLaychensLieItem emptyItem && event.getTarget() instanceof LivingEntity livingTarget) {
            InteractionResult result = emptyItem.captureEntity(stack, event.getEntity(), livingTarget, event.getHand());
            if (result.consumesAction()) {
                event.setCancellationResult(result);
                return true;
            }
        }
        return false;
    }
}