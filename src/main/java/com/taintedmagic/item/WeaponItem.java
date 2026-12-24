package com.taintedmagic.item;

import com.taintedmagic.TMDataComponents;
import com.taintedmagic.TMDataComponents.HitEffect;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import javax.annotation.Nullable;

/**
 * Blades and tools. On top of {@link GearItem}'s self repair and tooltip, every hit applies the stack's
 * {@code taintedmagic:on_hit} effects, so a datapack or a recipe patch decides what a weapon inflicts. The kind sets
 * how much a hit wears the item and which vanilla actions (sweeping, digging) it can do; the tier gives
 * enchantability and repair items.
 */
public class WeaponItem extends GearItem {
    public enum Kind {
        BLADE(1, ItemAbilities.DEFAULT_SWORD_ACTIONS),
        PICKAXE(2, ItemAbilities.DEFAULT_PICKAXE_ACTIONS),
        TOOL(2, Set.of());

        final int hitWear;
        final Set<ItemAbility> actions;

        Kind(int hitWear, Set<ItemAbility> actions) {
            this.hitWear = hitWear;
            this.actions = actions;
        }
    }

    @Nullable
    private final Tier tier;
    private final Kind kind;
    private final int enchantability;

    public WeaponItem(Tier tier, Kind kind, Properties props) {
        this(tier, kind, tier.getEnchantmentValue(), props);
    }

    public WeaponItem(@Nullable Tier tier, Kind kind, int enchantability, Properties props) {
        super(props);
        this.tier = tier;
        this.kind = kind;
        this.enchantability = enchantability;
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        applyOnHit(stack, target, attacker);
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (kind.hitWear > 0) {
            stack.hurtAndBreak(kind.hitWear, attacker, EquipmentSlot.MAINHAND);
        }
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return kind != Kind.BLADE || !player.isCreative();
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility action) {
        return kind.actions.contains(action);
    }

    @Override
    public int getEnchantmentValue() {
        return enchantability;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return tier != null && tier.getRepairIngredient().test(repair);
    }

    public static void applyOnHit(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        apply(stack.getOrDefault(TMDataComponents.ON_HIT.get(), List.<HitEffect>of()), target, attacker);
    }

    static void apply(List<HitEffect> effects, LivingEntity target, LivingEntity attacker) {
        if (attacker.level().isClientSide()) {
            return;
        }
        for (HitEffect e : effects) {
            target.addEffect(new MobEffectInstance(e.effect(), e.ticks(), e.amplifier()), attacker);
        }
    }
}
