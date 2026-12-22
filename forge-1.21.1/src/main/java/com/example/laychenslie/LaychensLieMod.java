package com.example.laychenslie;

import com.example.laychenslie.registry.ModCreativeTabs;
import com.example.laychenslie.registry.ModItems;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LaychensLieMod.MOD_ID)
public class LaychensLieMod {
    public static final String MOD_ID = "laychenslie";

    public LaychensLieMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();
        ModItems.ITEMS.register(modEventBus);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
    }
}