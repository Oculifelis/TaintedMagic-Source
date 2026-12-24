package com.taintedmagic;

import com.mojang.logging.LogUtils;
import com.taintedmagic.data.InscriptionHits;
import com.taintedmagic.data.TMTuning;
import com.taintedmagic.data.WandProfiles;
import com.taintedmagic.spell.TMSpellBehaviors;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import com.mojang.serialization.MapCodec;
import com.taintedmagic.data.ResearchLinks;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import org.slf4j.Logger;

/** Tainted Magic (Thaumcraft 4 addon by Pelz), reimplemented for Thaumaturge (NeoForge 1.21.1). */
@Mod(TaintedMagic.MODID)
public final class TaintedMagic {
    public static final String MODID = "taintedmagic";
    public static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, MODID);

    public TaintedMagic(IEventBus modBus, ModContainer container) {
        // The startup config is read here, before anything registers, so the group switches hold for the whole run.
        container.registerConfig(ModConfig.Type.STARTUP, TMConfig.SPEC, TMConfig.FILE);
        CONDITIONS.register("feature", () -> FeatureCondition.CODEC);
        CONDITIONS.register(modBus);
        TMDataComponents.register(modBus);
        // The groups add to the shared registers from their static fields, so they load before the registers attach.
        // A switched-off group's class is never loaded, so it registers nothing.
        if (TMConfig.Group.ARMOR.on()) {
            TMArmor.init();
        }
        if (TMConfig.Group.BLADES.on()) {
            TMBlades.init();
            NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new InscriptionHits.Listener()));
        }
        if (TMConfig.Group.CONSUMABLES.on()) {
            TMConsumables.init();
        }
        if (TMConfig.Group.GOLEM.on()) {
            TMGolems.register(modBus);
        }
        TMRegistry.register(modBus);
        WandProfiles.register(modBus);
        TMSounds.register(modBus);
        TMSpellBehaviors.register(modBus);
        ResearchLinks.init();
        NeoForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new TMTuning.Listener()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
