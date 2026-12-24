package com.oculifelis.checks.taintedmagic;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.research.pool.AspectPoolAccess;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.authlib.GameProfile;
import com.taintedmagic.TMDataComponents;
import com.taintedmagic.TMRegistry;
import com.taintedmagic.TMConsumables;
import com.taintedmagic.TMBlades;
import com.taintedmagic.TMArmor;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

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
            player.connection.markClientLoaded();
            parts(player, override);
            gear(level, player, override);
            food(level, player, override);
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
        require(WandVisHelper.storedIn(wand, TTAspects.IGNIS) == 100, "Fire recharge");
        require(WandVisHelper.storedIn(wand, TTAspects.AQUA) == (override ? 0 : 100), "Recharge aspect selection");
        player.addEffect(new MobEffectInstance(override ? MobEffects.GLOWING : TTMobEffects.WARP_WARD, 40));
        rod.onUpdate().onUpdate(wand, player);
        require(WandVisHelper.storedIn(wand, TTAspects.IGNIS) == 100, "Recharge blocker");
        player.removeAllEffects();
        wand.set(TTDataComponents.WAND_PARTS.get(), new WandParts(cap, staff, false));
        WandVisHelper.setStored(wand, TTAspects.IGNIS, 0);
        staff.onUpdate().onUpdate(wand, player);
        require(WandVisHelper.storedIn(wand, TTAspects.IGNIS) == (override ? 0 : 100), "Independent staff recharge");
    }

    private static void gear(ServerLevel level, FakePlayer player, boolean override) {
        ItemStack chest = new ItemStack(TMArmor.VOID_FORTRESS_CHESTPLATE.get());
        require(chest.getMaxDamage() == (override ? 51 : 40) * 16, "Armor durability");
        require(attribute(chest, "armor.chestplate", "armor") == (override ? 13 : 8), "Armor protection");
        var pick = new ItemStack(TMBlades.SHADOWMETAL_PICKAXE.get());
        require(pick.getMaxDamage() == (override ? 909 : 2200), "Pickaxe durability");
        require(pick.getDestroySpeed(Blocks.STONE.defaultBlockState()) == (override ? 7F : 17F), "Pickaxe mining speed");
        require(attribute(pick, "base_attack_damage", "attack_damage") == (override ? 10 : 8), "Pickaxe attack");
        var katana = new ItemStack(TMBlades.VOIDMETAL_KATANA.get());
        var target = EntityType.COW.create(level, EntitySpawnReason.COMMAND);
        TMBlades.VOIDMETAL_KATANA.get().hurtEnemy(katana, target, player);
        require(target.hasEffect(MobEffects.GLOWING) == override && target.hasEffect(MobEffects.WEAKNESS) == !override, "Katana hit");
        target.removeAllEffects();
        katana.set(TMDataComponents.ON_HIT.get(), List.of(new TMDataComponents.HitEffect(MobEffects.LUCK, 43, 0)));
        TMBlades.VOIDMETAL_KATANA.get().hurtEnemy(katana.copy(), target, player);
        require(target.hasEffect(MobEffects.LUCK) && !target.hasEffect(MobEffects.GLOWING) && !target.hasEffect(MobEffects.WEAKNESS), "Explicit stack effects");
        var disassembler = new ItemStack(TMBlades.THAUMIC_DISASSEMBLER.get());
        require(disassembler.getDestroySpeed(Blocks.STONE.defaultBlockState()) == (override ? 5F : 20F), "Initial mining mode");
        player.setItemInHand(InteractionHand.MAIN_HAND, disassembler);
        player.setShiftKeyDown(true);
        disassembler.use(level, player, InteractionHand.MAIN_HAND);
        require(disassembler.getDestroySpeed(Blocks.STONE.defaultBlockState()) == (override ? 3F : 8F), "Disassembler mode");
        player.setShiftKeyDown(false);
        var wand = new ItemStack(TTItems.WAND.get());
        wand.set(TTDataComponents.WAND_PARTS.get(), new WandParts(TMRegistry.CAP_CLOTH.get(), TMRegistry.ROD_WARPWOOD.get(), false));
        player.getInventory().setItem(1, wand);
        disassembler.setDamageValue(2);
        player.tickCount = 0;
        var required = override ? TTAspects.AER : TTAspects.PERDITIO;
        var other = override ? TTAspects.PERDITIO : TTAspects.AER;
        WandVisHelper.setStored(wand, other, 1000);
        TMBlades.THAUMIC_DISASSEMBLER.get().inventoryTick(disassembler, level, player, null);
        require(disassembler.getDamageValue() == 2, "Repair requires the selected aspect");
        WandVisHelper.setStored(wand, required, 1000);
        TMBlades.THAUMIC_DISASSEMBLER.get().inventoryTick(disassembler, level, player, null);
        require(disassembler.getDamageValue() == 1 && WandVisHelper.storedIn(wand, required) < 1000
                && WandVisHelper.storedIn(wand, other) == 1000, "Repair spends the selected aspect and no other");
    }

    private static double attribute(ItemStack item, String id, String name) {
        return item.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().stream()
                .filter(entry -> entry.modifier().id().equals(Identifier.withDefaultNamespace(id))
                        && entry.attribute().unwrapKey().orElseThrow().identifier().equals(Identifier.withDefaultNamespace(name)))
                .findFirst().orElseThrow().modifier().amount();
    }

    private static void food(ServerLevel level, FakePlayer player, boolean override) {
        var item = new ItemStack(TMConsumables.MAGIC_FUNGUAR.get());
        require(item.get(DataComponents.FOOD).nutrition() == (override ? 2 : 5), "Food nutrition");
        player.removeAllEffects();
        item.get(DataComponents.CONSUMABLE).onConsume(level, player, item.copy());
        require(player.hasEffect(MobEffects.GLOWING) == override && player.hasEffect(MobEffects.REGENERATION) == !override, "Food effects");
        var reg = level.registryAccess().lookupOrThrow(IAspect.REGISTRY_KEY);
        int before = TTAspects.PRIMALS.stream().mapToInt(key -> AspectPoolAccess.amount(player, reg.getOrThrow(key))).sum();
        int air = AspectPoolAccess.amount(player, reg.getOrThrow(TTAspects.AER));
        NeoForge.EVENT_BUS.post(new LivingEntityUseItemEvent.Finish(player, item, 0, ItemStack.EMPTY));
        int after = TTAspects.PRIMALS.stream().mapToInt(key -> AspectPoolAccess.amount(player, reg.getOrThrow(key))).sum();
        require(after - before == (override ? 4 : 1), "Aspect reward amount");
        if (override) require(AspectPoolAccess.amount(player, reg.getOrThrow(TTAspects.AER)) - air == 4, "Aspect reward pool");
    }

    private static void require(boolean pass, String name) {
        if (!pass) throw new AssertionError(name);
    }

    private PackRuleChecks() {}
}
