package com.taintedmagic.wand;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.taintedmagic.data.WandProfiles;
import com.leclowndu93150.thaumaturge.api.wands.IWandRodOnUpdate;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.taintedmagic.TaintedMagic;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import com.taintedmagic.data.TMTuning;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Warpwood feeds on its holder's corruption: every primal gains a little vis on a timer that shortens the more
 * permanent warp the holder carries. A warp ward (which shields the mind from warp) also starves the wood.
 */
public final class WarpwoodCore implements IWandRodOnUpdate {
    private static final TagKey<MobEffect> BLOCKERS = TagKey.create(Registries.MOB_EFFECT, TaintedMagic.id("blocks_warpwood_recharge"));

    @Override
    public void onUpdate(ItemStack wand, Player player) {
        if (player.level().isClientSide() || player.getActiveEffects().stream().anyMatch(effect -> effect.getEffect().is(BLOCKERS))) {
            return;
        }
        int permanent = WarpHelper.getWarp(player).get(WarpType.PERMANENT);
        int base = (int) TMTuning.get("warpwood_core.base_interval_ticks");
        int interval = Math.max(base - Math.max(1, permanent), (int) TMTuning.get("warpwood_core.min_interval_ticks"));
        if (player.tickCount % interval != 0) {
            return;
        }
        int amount = (int) TMTuning.get("warpwood_core.vis_per_refill");
        int max = WandVisHelper.getMaxVis(wand);
        for (ResourceKey<IAspect> primal : WandProfiles.recharge(wand)) {
            if (WandVisHelper.getVis(wand, primal) < max) {
                WandVisHelper.addVis(wand, primal, amount, true);
            }
        }
    }
}
