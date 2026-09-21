package com.example.laychenslie.registry;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.item.FilledLaychensLieItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(LaychensLieMod.MOD_ID);

    public static final DeferredItem<EmptyLaychensLieItem> EMPTY_LAYCHENS_LIE =
            ITEMS.registerItem("empty_laychens_lie", EmptyLaychensLieItem::new, new Item.Properties().stacksTo(64));

    public static final DeferredItem<FilledLaychensLieItem> FILLED_LAYCHENS_LIE =
            ITEMS.registerItem("filled_laychens_lie", FilledLaychensLieItem::new, new Item.Properties().stacksTo(1));
}
