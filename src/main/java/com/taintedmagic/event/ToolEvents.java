package com.taintedmagic.event;

import com.taintedmagic.TMConfig;
import com.taintedmagic.TMDataComponents;
import com.taintedmagic.TMRegistry;
import com.taintedmagic.TaintedMagic;
import com.taintedmagic.data.TMTuning;
import com.taintedmagic.item.KatanaItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * Bloodlust: a player's kill made with a weapon in {@code #taintedmagic:bloodlust} sheds crystallised blood, and those
 * weapons say so in their tooltip. Also lets an inscribed Fortress Blade's plain hits pass through armour.
 */
public final class ToolEvents {
    public static final TagKey<Item> BLOODLUST = TagKey.create(Registries.ITEM, TaintedMagic.id("bloodlust"));

    private ToolEvents() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(ToolEvents::onDrops);
        NeoForge.EVENT_BUS.addListener(ToolEvents::onTooltip);
        NeoForge.EVENT_BUS.addListener(ToolEvents::onIncomingDamage);
    }

    private static void onDrops(LivingDropsEvent event) {
        // As in the original, only a player's kill counts, so cultists swinging Crimson Blades drop nothing extra.
        if (event.getSource().getEntity() instanceof Player killer && killer.getMainHandItem().is(BLOODLUST)
                && event.getEntity().level() instanceof ServerLevel level) {
            ItemEntity drop = blood(level, event.getEntity());
            if (drop != null) {
                event.getDrops().add(drop);
            }
        }
    }

    private static void onTooltip(ItemTooltipEvent event) {
        if (event.getItemStack().is(BLOODLUST)) {
            event.getToolTip().add(Component.translatable("tooltip.taintedmagic.bloodlust").withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** An inscribed Fortress Blade's melee hit turns into fire, magic or wither damage, which armour does not stop. */
    private static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypes.PLAYER_ATTACK) && event.getSource().getDirectEntity() instanceof Player player) {
            ItemStack weapon = player.getMainHandItem();
            if (weapon.getItem() instanceof KatanaItem && weapon.has(TMDataComponents.INSCRIPTION.get())) {
                event.addReductionModifier(DamageContainer.Reduction.ARMOR, (container, reduction) -> 0.0F);
            }
        }
    }

    /** Whether this player's kills already shed blood because of the weapon in the main hand. */
    public static boolean shedsBlood(Player killer) {
        return TMConfig.Group.BLADES.on() && killer.getMainHandItem().is(BLOODLUST);
    }

    /** Zero to {@code bloodlust.max_drops} crystal blood at the victim, or null for none. None while mobs drop no loot. */
    public static ItemEntity blood(ServerLevel level, LivingEntity victim) {
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            return null;
        }
        int count = level.getRandom().nextInt((int) TMTuning.get("bloodlust.max_drops") + 1);
        if (count == 0) {
            return null;
        }
        ItemEntity drop = new ItemEntity(level, victim.getX(), victim.getY(), victim.getZ(), new ItemStack(TMRegistry.CRYSTAL_BLOOD.get(), count));
        drop.setPickUpDelay(10);
        return drop;
    }
}
