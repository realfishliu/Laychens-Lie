package com.example.laychenslie.fabric.client;

import com.example.laychenslie.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;

public class LaychensLieFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ColorProviderRegistry.ITEM.register((stack, tintIndex) -> {
            return tintIndex == 0 ? 0xFF385DC6 : -1;
        }, ModItems.FILLED_LAYCHENS_LIE);
    }
}
