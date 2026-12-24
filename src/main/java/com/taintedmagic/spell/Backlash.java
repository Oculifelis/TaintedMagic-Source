package com.taintedmagic.spell;

import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.taintedmagic.spell.AfflictEffect.Affliction;
import java.util.List;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What casting an effect can cost the player who casts it, as the original's Eldritch and Taint foci did: a {@code chance}
 * per cast of {@code warp} points of sticky warp and of the listed {@code effects}. A part setting named by
 * {@code blocked_by} (the original's Sanity and Tainturgy upgrades) turns it off. It is rolled once per cast whether or not
 * the spell hits; a channelled spell rolls each pulse at the share of a second the pulse covers.
 */
public record Backlash(float chance, Optional<String> blockedBy, int warp, List<Affliction> effects) {
    private static final float TICKS_PER_SECOND = 20;

    public static final Codec<Backlash> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(Backlash::chance),
            Codec.STRING.optionalFieldOf("blocked_by").forGetter(Backlash::blockedBy),
            Codec.intRange(0, 100).optionalFieldOf("warp", 0).forGetter(Backlash::warp),
            Affliction.CODEC.listOf().optionalFieldOf("effects", List.of()).forGetter(Backlash::effects)).apply(i, Backlash::new));

    static void register() {
        NeoForge.EVENT_BUS.addListener(Backlash::onCast);
    }

    private static void onCast(SpellCastEvent.Post event) {
        if (!(event.caster() instanceof ServerPlayer player)) {
            return;
        }
        for (SpellNode node : event.spell().nodes()) {
            Spells.part(player.level().registryAccess(), node.part()).ifPresent(part -> {
                if (part.behavior() instanceof AfflictEffect afflict) {
                    afflict.backlash().filter(b -> !b.blocked(part, node) && b.strikes(event, player)).ifPresent(b -> b.hit(player));
                }
            });
        }
    }

    private boolean blocked(SpellPart part, SpellNode node) {
        return blockedBy.flatMap(part::setting)
                .map(spec -> spec.clamp(node.settings().getOrDefault(spec.key(), spec.defaultValue())) > 0).orElse(false);
    }

    private boolean strikes(SpellCastEvent event, ServerPlayer player) {
        if (player.getRandom().nextFloat() >= chance) {
            return false;
        }
        if (event.style() != CastStyle.CHANNELED) {
            return true;
        }
        int pulse = Spells.analyze(event.spell(), Spells.tierOf(event.focus()).orElse(null), player.level().registryAccess(), player)
                .pulseInterval();
        return player.getRandom().nextFloat() < pulse / TICKS_PER_SECOND;
    }

    private void hit(ServerPlayer player) {
        if (warp > 0) {
            WarpHelper.addWarp(player, warp, WarpType.NORMAL);
        }
        for (Affliction a : effects) {
            player.addEffect(a.instance(1, 0));
        }
    }
}
