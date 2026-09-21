package com.example.laychenslie.fabric;

import com.example.laychenslie.LaychensLieMod;
import com.example.laychenslie.item.EmptyLaychensLieItem;
import com.example.laychenslie.registry.ModItems;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class LaychensLieFabric implements ModInitializer {
    public static final ResourceKey<CreativeModeTab> LAYCHENS_TAB_KEY = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            Identifier.fromNamespaceAndPath(LaychensLieMod.MOD_ID, "laychens_tab")
    );

    public static final CreativeModeTab LAYCHENS_TAB = FabricCreativeModeTab.builder()
            .icon(() -> new ItemStack(ModItems.EMPTY_LAYCHENS_LIE))
            .title(Component.translatable("creativetab.laychens_tab"))
            .displayItems((params, output) -> {
                output.accept(ModItems.EMPTY_LAYCHENS_LIE);
            })
            .build();

    @Override
    public void onInitialize() {
        ModItems.registerModItems();

        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, LAYCHENS_TAB_KEY, LAYCHENS_TAB);

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClientSide()) {
                return InteractionResult.PASS; // Allow client to proceed with vanilla interaction and packet transmission!
            }
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof EmptyLaychensLieItem && entity instanceof LivingEntity livingTarget) {
                InteractionResult result = ((EmptyLaychensLieItem) stack.getItem()).captureEntity(stack, player, livingTarget, hand);
                if (result.consumesAction()) {
                    return result;
                }
            }
            return InteractionResult.PASS;
        });
    }
}
