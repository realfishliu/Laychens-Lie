package com.example.laychenslie;

import com.example.laychenslie.registry.ModCreativeTabs;
import com.example.laychenslie.registry.ModItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(LaychensLieMod.MOD_ID)
public class LaychensLieMod {
    public static final String MOD_ID = "laychenslie";

    public LaychensLieMod(IEventBus modEventBus) {
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
    }
}
