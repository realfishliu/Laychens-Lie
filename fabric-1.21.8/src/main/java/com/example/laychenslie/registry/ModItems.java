package com.example.laychenslie.registry;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.item.FilledLaychensLieItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import java.util.function.Function;

public class ModItems {
    public static final Item EMPTY_LAYCHENS_LIE = register("empty_laychens_lie",
            EmptyLaychensLieItem::new, new Item.Properties().stacksTo(64));

    public static final Item FILLED_LAYCHENS_LIE = register("filled_laychens_lie",
            FilledLaychensLieItem::new, new Item.Properties().stacksTo(1));

    private static Item register(String name, Function<Item.Properties, Item> itemFactory, Item.Properties properties) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(LaychensLieMod.MOD_ID, name));
        Item item = itemFactory.apply(properties.setId(key));
        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public static void registerModItems() {
        // Triggers class loading and registration
    }
}
