package com.example.laychenslie.client;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = LaychensLieMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> {
            return tintIndex == 0 ? 0xFF385DC6 : -1;
        }, ModItems.FILLED_LAYCHENS_LIE.get());
    }
}
