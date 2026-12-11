package com.taintedmagic.mixin;

import com.leclowndu93150.thaumaturge.api.wands.WandRod;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = WandRod.class, remap = false)
public interface RodAccess {
    @Mutable @Accessor("capacity")
    void taintedmagic$setCapacity(int value);

    @Mutable @Accessor("craftCost")
    void taintedmagic$setCraftCost(int value);
}
