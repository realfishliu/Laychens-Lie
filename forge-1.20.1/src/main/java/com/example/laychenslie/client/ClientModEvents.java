package com.example.laychenslie.client;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.registry.ModItems;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = LaychensLieMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Vanilla water color tint for layer0
        event.register((stack, tintIndex) -> {
            return tintIndex == 0 ? 0xFF385DC6 : -1; 
        }, ModItems.FILLED_LAYCHENS_LIE.get());
    }
}