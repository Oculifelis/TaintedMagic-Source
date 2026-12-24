package com.taintedmagic.data;

import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.api.research.ResearchParent;
import com.taintedmagic.TaintedMagic;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;

/**
 * The research tree crosses the content groups (the Crystal Dagger hangs under the crimson robes of the armor group,
 * Voidsent Blood under the praetor armor). A switched-off group takes its research entries with it, and Thaumaturge never unlocks
 * an entry whose parent is missing, so once the research registry is loaded (server and client) this drops every parent
 * of this mod's namespace that is not there (scan keys excepted). With every group on nothing changes.
 */
public final class ResearchLinks {
    private ResearchLinks() {
    }

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ResearchLinks::onTagsUpdated);
    }

    private static void onTagsUpdated(TagsUpdatedEvent event) {
        trim(event.getRegistryAccess());
    }

    private static void trim(RegistryAccess access) {
        HolderLookup.RegistryLookup<IResearchEntry> lookup;
        try {
            lookup = access.lookupOrThrow(IResearchEntry.REGISTRY_KEY);
        } catch (IllegalStateException missing) {
            return;
        }
        int[] dropped = {0};
        lookup.listElements().forEach(entry -> {
            try {
                dropped[0] += entry.value().parents().removeIf(parent -> missing(lookup, parent)) ? 1 : 0;
            } catch (UnsupportedOperationException fixed) {
                // An entry built with a fixed parent set; leave it.
            }
        });
        if (dropped[0] > 0) {
            TaintedMagic.LOG.info("Unlinked {} research entries from parents in switched-off groups", dropped[0]);
        }
    }

    private static boolean missing(HolderLookup.RegistryLookup<IResearchEntry> lookup, ResearchParent parent) {
        // "scanned/..." parents are scan keys a player earns by scanning, never research entries; keep them
        return TaintedMagic.MODID.equals(parent.id().getNamespace())
                && !parent.id().getPath().startsWith("scanned/")
                && lookup.get(ResourceKey.create(IResearchEntry.REGISTRY_KEY, parent.id())).isEmpty();
    }
}
