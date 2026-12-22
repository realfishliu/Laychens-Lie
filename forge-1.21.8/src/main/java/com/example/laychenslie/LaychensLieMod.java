package com.example.laychenslie;

import com.example.laychenslie.event.ModForgeEvents;
import com.example.laychenslie.registry.ModCreativeTabs;
import com.example.laychenslie.registry.ModItems;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(LaychensLieMod.MOD_ID)
public class LaychensLieMod {
    public static final String MOD_ID = "laychenslie";

    public LaychensLieMod(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();
        ModItems.ITEMS.register(modBusGroup);
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modBusGroup);
        ModForgeEvents.register();
    }
}