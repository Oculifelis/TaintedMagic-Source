package com.taintedmagic;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.neoforged.neoforge.common.conditions.ICondition;

/**
 * Data condition {@code {"type": "taintedmagic:feature", "feature": "armor"}}: true while that group is on.
 * The recipes, research and data map entries of a group carry it (tools/feature_conditions.py adds it), so they drop
 * out with the group. Unknown names are false.
 */
public record FeatureCondition(String feature) implements ICondition {
    public static final MapCodec<FeatureCondition> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("feature").forGetter(FeatureCondition::feature)).apply(i, FeatureCondition::new));

    @Override
    public boolean test(IContext context) {
        return TMConfig.Group.byKey(this.feature).map(TMConfig.Group::on).orElse(false);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
