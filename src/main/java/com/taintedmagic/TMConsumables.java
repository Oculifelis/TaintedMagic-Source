package com.taintedmagic;

import net.minecraft.world.effect.MobEffects;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

import com.taintedmagic.event.ConsumeEvents;

/**
 * The consumables group (config {@code features.consumables}): Voidsent Blood and the Magic Funguar. This class only
 * loads when the group is on.
 */
public final class TMConsumables {
    public static final DeferredItem<Item> VOIDSENT_BLOOD = TMRegistry.item("voidsent_blood", p -> p.rarity(Rarity.UNCOMMON));
    // Always edible; strong regeneration, haste and speed, and a pinch of one primal for the research pool.
    public static final DeferredItem<Item> MAGIC_FUNGUAR = TMRegistry.item("magic_funguar", p -> p.rarity(Rarity.UNCOMMON)
            .food(new FoodProperties.Builder().nutrition(5).saturationModifier(1.0F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 200, 2), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 100, 2), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 2), 1.0F).build())
            .component(TMDataComponents.ASPECT_REWARD.get(), new TMDataComponents.AspectReward(TTAspects.PRIMALS, 1)));

    private TMConsumables() {
    }

    /** Loads the class (which registers the items) and the Voidtouched and aspect reward events. */
    public static void init() {
        ConsumeEvents.register();
    }
}
