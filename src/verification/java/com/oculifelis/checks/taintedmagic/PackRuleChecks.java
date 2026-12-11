package com.oculifelis.checks.taintedmagic;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.authlib.GameProfile;
import com.taintedmagic.TMRegistry;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/**
 * Wand part rules from data, checked once with the bundled values and once with tests/rule_override as a world datapack.
 * 1.21.1 has no data-driven gear defaults (see BACKPORT.md), so only the wand cap, core and recharge rules are covered.
 */
@EventBusSubscriber(modid = "taintedmagic_checks")
public final class PackRuleChecks {
    @SubscribeEvent
    public static void started(ServerStartedEvent event) throws Exception {
        String mode = System.getProperty("taintedmagic.ruleTest");
        if (mode == null) return;
        boolean override = mode.equals("override");
        if (!override && !mode.equals("defaults")) throw new IllegalArgumentException(mode);
        var server = event.getServer();
        try {
            ServerLevel level = server.overworld();
            FakePlayer player = new FakePlayer(level, new GameProfile(new UUID(0, 74), "TaintedCheck"));
            parts(player, override);
            Files.writeString(Path.of("gear-rules.passed"), mode);
        } finally {
            server.halt(false);
        }
    }

    private static void parts(FakePlayer player, boolean override) {
        var rod = TMRegistry.ROD_WARPWOOD.get();
        var staff = TMRegistry.ROD_WARPWOOD_STAFF.get();
        var cap = TMRegistry.CAP_CLOTH.get();
        require(rod.capacity() == (override ? 147 : 250) && rod.craftCost() == (override ? 8 : 16), "Rod capacity and cost");
        require(staff.capacity() == (override ? 621 : 500) && staff.craftCost() == (override ? 23 : 20), "Staff capacity and cost");
        require(cap.costModifier(TTAspects.IGNIS) == (override ? .30F : .95F)
                && cap.costModifier(TTAspects.AQUA) == (override ? .45F : .95F)
                && cap.craftCost() == (override ? 7 : 3), "Actual native cap costs");
        require(staff.assemblyResearch().getPath().equals("rod_warpwood_staff"), "Staff research");
        ItemStack wand = new ItemStack(TTItems.WAND.get());
        wand.set(TTDataComponents.WAND_PARTS.get(), new WandParts(cap, rod, false));
        player.tickCount = 0;
        rod.onUpdate().onUpdate(wand, player);
        require(WandVisHelper.getVis(wand, TTAspects.IGNIS) == 100, "Fire recharge");
        require(WandVisHelper.getVis(wand, TTAspects.AQUA) == (override ? 0 : 100), "Recharge aspect selection");
        player.addEffect(new MobEffectInstance(override ? MobEffects.GLOWING : TTMobEffects.WARP_WARD, 40));
        rod.onUpdate().onUpdate(wand, player);
        require(WandVisHelper.getVis(wand, TTAspects.IGNIS) == 100, "Recharge blocker");
        player.removeAllEffects();
        wand.set(TTDataComponents.WAND_PARTS.get(), new WandParts(cap, staff, false));
        WandVisHelper.storeVis(wand, TTAspects.IGNIS, 0);
        staff.onUpdate().onUpdate(wand, player);
        require(WandVisHelper.getVis(wand, TTAspects.IGNIS) == (override ? 0 : 100), "Independent staff recharge");
    }

    private static void require(boolean pass, String name) {
        if (!pass) throw new AssertionError(name);
    }

    private PackRuleChecks() {}
}
