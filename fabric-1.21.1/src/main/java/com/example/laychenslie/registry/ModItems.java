package com.example.laychenslie.registry;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.item.FilledLaychensLieItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

public class ModItems {
    public static final Item EMPTY_LAYCHENS_LIE = register("empty_laychens_lie",
            new EmptyLaychensLieItem(new Item.Properties().stacksTo(64)));

    public static final Item FILLED_LAYCHENS_LIE = register("filled_laychens_lie",
            new FilledLaychensLieItem(new Item.Properties().stacksTo(1)));

    private static Item register(String name, Item item) {
        return Registry.register(BuiltInRegistries.ITEM, ResourceLocation.fromNamespaceAndPath(LaychensLieMod.MOD_ID, name), item);
    }

    public static void registerModItems() {
        // Triggers class loading and registration
    }
}
