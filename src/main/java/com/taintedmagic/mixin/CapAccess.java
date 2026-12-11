package com.taintedmagic.mixin;

import com.leclowndu93150.thaumaturge.api.wands.WandCap;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = WandCap.class, remap = false)
public interface CapAccess {
    @Mutable @Accessor("baseCostModifier")
    void taintedmagic$setBase(float value);

    @Mutable @Accessor("specialCostModifier")
    void taintedmagic$setSpecial(float value);

    @Mutable @Accessor("specialCostAspects")
    void taintedmagic$setAspects(List<ResourceKey<IAspect>> value);

    @Mutable @Accessor("craftCost")
    void taintedmagic$setCraftCost(int value);
}
