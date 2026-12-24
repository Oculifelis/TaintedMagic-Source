package com.taintedmagic;

import com.taintedmagic.event.ConsumeEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * The consumables group (config {@code features.consumables}): Voidsent Blood and the Magic Funguar. This class only
 * loads when the group is on.
 */
public final class TMConsumables {
    public static final DeferredItem<Item> VOIDSENT_BLOOD = TMRegistry.item("voidsent_blood", p -> p.rarity(Rarity.UNCOMMON));
    // Always edible; strong regeneration, haste and speed, and a pinch of one primal for the research pool.
    public static final DeferredItem<Item> MAGIC_FUNGUAR = TMRegistry.item("magic_funguar", p -> p.rarity(Rarity.UNCOMMON));

    private TMConsumables() {
    }

    /** Loads the class (which registers the items) and the Voidtouched and aspect reward events. */
    public static void init() {
        ConsumeEvents.register();
    }
}
