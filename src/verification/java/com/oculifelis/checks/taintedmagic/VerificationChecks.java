package com.oculifelis.checks.taintedmagic;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.spell.CastStyle;
import com.leclowndu93150.thaumaturge.api.spell.Spell;
import com.leclowndu93150.thaumaturge.api.spell.SpellNode;
import com.leclowndu93150.thaumaturge.api.spell.Spells;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellContinuation;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellState;
import com.leclowndu93150.thaumaturge.api.spell.cast.SpellTarget;
import com.leclowndu93150.thaumaturge.api.spell.part.SpellPart;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.wands.WandParts;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import com.leclowndu93150.thaumaturge.registry.TTItems;
import com.leclowndu93150.thaumaturge.registry.TTMobEffects;
import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.taintedmagic.FeatureCondition;
import com.taintedmagic.TMArmor;
import com.taintedmagic.TMBlades;
import com.taintedmagic.TMConsumables;
import com.taintedmagic.TMDataComponents;
import com.taintedmagic.TMRegistry;
import com.taintedmagic.TaintedMagic;
import com.taintedmagic.data.InscriptionHits;
import com.taintedmagic.data.TMTuning;
import com.taintedmagic.event.GearEvents;
import com.taintedmagic.event.ToolEvents;
import com.taintedmagic.golem.TaintBreakBehavior;
import com.taintedmagic.item.SashItem;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;

/**
 * Development checks loaded from the verification source set, separate from the ordinary mod jar. Each test logs one
 * "CHECKS" line with what it measured, so the run log doubles as the test record. Every test runs in the
 * {@code taintedmagic_checks:arena} structure.
 */
@Mod(VerificationChecks.ID)
@GameTestHolder(VerificationChecks.ID)
@PrefixGameTestTemplate(false)
public final class VerificationChecks {
    public static final String ID = "taintedmagic_checks";
    private static final String TARGET = TaintedMagic.MODID;
    private static final Logger LOG = LogUtils.getLogger();
    public VerificationChecks(IEventBus bus) {
        // Tests are found through the @GameTestHolder annotation.
    }

    private static final String ARENA = "arena";

    private static JsonObject asset(String path) {
        try (InputStream stream = TaintedMagic.class.getResourceAsStream("/assets/" + TARGET + "/" + path)) {
            if (stream == null) throw new IllegalStateException("Missing asset " + TARGET + ":" + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }

    // ---- registries and data ----

    @GameTest(template = ARENA)
    public static void registered_items_have_names_and_models(GameTestHelper h) {
        JsonObject lang = asset("lang/en_us.json");
        int count = 0;
        for (var item : BuiltInRegistries.ITEM) {
            ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
            if (!TARGET.equals(key.getNamespace())) continue;
            String description = item.getDescriptionId();
            h.assertTrue(lang.has(description) && !lang.get(description).getAsString().isBlank(), "English name for " + key + " (" + description + ")");
            JsonObject model = asset("models/item/" + key.getPath() + ".json");
            h.assertTrue(model.has("parent") || model.has("textures"), "Item model for " + key);
            count++;
        }
        h.assertTrue(count > 0, "The mod registers items");
        LOG.info("CHECKS {} item registry, English names and model definitions: {} checked", TARGET, count);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void recipe_resources_load(GameTestHelper h) {
        var manager = h.getLevel().getServer().getRecipeManager();
        int required = 0, conditionalLoaded = 0, conditionalAbsent = 0;
        var resources = h.getLevel().getServer().getResourceManager().listResources("recipe", key -> TARGET.equals(key.getNamespace()) && key.getPath().endsWith(".json"));
        for (var entry : resources.entrySet()) {
            ResourceLocation file = entry.getKey();
            JsonObject json;
            try (var reader = entry.getValue().openAsReader()) {
                json = JsonParser.parseReader(reader).getAsJsonObject();
            } catch (java.io.IOException ex) {
                throw new IllegalStateException(file.toString(), ex);
            }
            String path = file.getPath().substring("recipe/".length(), file.getPath().length() - ".json".length());
            var key = ResourceLocation.fromNamespaceAndPath(TARGET, path);
            boolean loaded = manager.byKey(key).isPresent();
            if (json.has("neoforge:conditions")) {
                // A recipe gated only by our config groups has to be there while those groups are on.
                boolean expected = json.getAsJsonArray("neoforge:conditions").asList().stream().map(c -> c.getAsJsonObject())
                        .allMatch(c -> c.get("type").getAsString().equals("taintedmagic:feature")
                                && new FeatureCondition(c.get("feature").getAsString()).test(null));
                h.assertTrue(loaded || !expected, "Recipe of a group that is on loaded: " + file);
                if (loaded) conditionalLoaded++; else conditionalAbsent++;
            } else {
                h.assertTrue(loaded, "Recipe decoded and loaded: " + file);
                required++;
            }
        }
        h.assertTrue(required > 0, "The mod has unconditional recipes to verify");
        LOG.info("CHECKS {} recipes: {} required loaded, {} conditional loaded, {} conditional absent", TARGET, required, conditionalLoaded, conditionalAbsent);
        h.succeed();
    }

    private static final List<String> PARTS = List.of("eldritch", "mage_mace", "meteorology", "taint", "tainted_shockwave", "time", "vis_shard");

    private static ResourceKey<SpellPart> part(String name) {
        return ResourceKey.create(SpellPart.REGISTRY_KEY, ResourceLocation.fromNamespaceAndPath(TARGET, name));
    }

    @GameTest(template = ARENA)
    public static void spell_parts_load(GameTestHelper h) {
        var registry = h.getLevel().registryAccess().lookupOrThrow(SpellPart.REGISTRY_KEY);
        StringBuilder seen = new StringBuilder();
        for (String name : PARTS) {
            var holder = registry.get(part(name));
            h.assertTrue(holder.isPresent(), "Spell part loaded: " + name);
            SpellPart sp = holder.get().value();
            seen.append(name).append('=').append(sp.behavior().getClass().getSimpleName()).append(' ');
        }
        LOG.info("CHECKS {} spell parts: {}", TARGET, seen.toString().trim());
        h.succeed();
    }

    // ---- foci ----

    private static ServerPlayer caster(GameTestHelper h) {
        // A fake player has no client, so mods that sync on join (Curios) send it nothing.
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "tm_check"));
        Vec3 at = h.absoluteVec(new Vec3(0.5, 2, 0.5));
        player.moveTo(at.x, at.y, at.z, 0, 0);
        player.setGameMode(GameType.SURVIVAL);
        return player;
    }

    private static void cast(ServerPlayer caster, String partName, List<SpellTarget> targets) {
        Spell spell = new Spell(CastStyle.INSTANT, SpellNode.of(Spell.ORIGIN).then(SpellNode.of(part(partName))));
        Spells.cast(caster, ItemStack.EMPTY, spell, targets, 1.0F);
    }

    private static Pig pig(GameTestHelper h, int x, int z) {
        Pig pig = h.spawnWithNoFreeWill(EntityType.PIG, x, 2, z);
        pig.setHealth(pig.getMaxHealth());
        return pig;
    }

    @GameTest(template = ARENA)
    public static void taint_focus_hurts_and_afflicts(GameTestHelper h) {
        ServerPlayer player = caster(h);
        Pig pig = pig(h, 1, 1);
        float before = pig.getHealth();
        cast(player, "taint", List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))));
        h.runAfterDelay(2, () -> {
            h.assertTrue(pig.getHealth() < before, "Taint focus hurt the pig (" + before + " -> " + pig.getHealth() + ")");
            h.assertTrue(pig.hasEffect(TTMobEffects.FLUX_TAINT), "Taint focus applied flux taint");
            h.assertTrue(pig.hasEffect(MobEffects.POISON), "Taint focus applied poison");
            LOG.info("CHECKS {} taint focus: pig {} -> {}, flux taint {}s, poison {}s", TARGET, before, pig.getHealth(),
                    pig.getEffect(TTMobEffects.FLUX_TAINT).getDuration() / 20, pig.getEffect(MobEffects.POISON).getDuration() / 20);
            h.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void shockwave_focus_hits_everything_near(GameTestHelper h) {
        ServerPlayer player = caster(h);
        Pig a = pig(h, 1, 1);
        Pig b = pig(h, 3, 3);
        float before = a.getHealth();
        cast(player, "tainted_shockwave", List.of(SpellTarget.entity(a, new Vec3(0, 0, 1))));
        h.runAfterDelay(2, () -> {
            h.assertTrue(a.getHealth() < before, "Shockwave hurt the pig at the centre");
            h.assertTrue(b.getHealth() < before, "Shockwave hurt the pig nearby");
            LOG.info("CHECKS {} tainted shockwave: centre pig {} -> {}, near pig {} -> {}", TARGET, before, a.getHealth(), before, b.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void mage_mace_focus_hurts(GameTestHelper h) {
        ServerPlayer player = caster(h);
        Pig pig = pig(h, 1, 1);
        float before = pig.getHealth();
        cast(player, "mage_mace", List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))));
        h.runAfterDelay(2, () -> {
            h.assertTrue(pig.getHealth() < before, "Mage's mace focus hurt the pig (" + before + " -> " + pig.getHealth() + ")");
            LOG.info("CHECKS {} mage's mace: pig {} -> {}", TARGET, before, pig.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = ARENA)
    public static void time_focus_moves_the_clock(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = caster(h);
        h.assertTrue(!level.dimensionType().hasFixedTime(), "The test dimension has a moving clock");
        long before = level.getDayTime();
        cast(player, "time", List.of(SpellTarget.origin(player)));
        long after = level.getDayTime();
        h.assertTrue(after - before >= 11000, "Time focus moved the clock (" + before + " -> " + after + ")");
        LOG.info("CHECKS {} time focus: clock moved {} ticks", TARGET, after - before);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void meteorology_focus_toggles_rain(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer player = caster(h);
        boolean before = level.getLevelData().isRaining();
        cast(player, "meteorology", List.of(SpellTarget.origin(player)));
        boolean after = level.getLevelData().isRaining();
        h.assertTrue(before != after, "Meteorology focus toggled rain (" + before + " -> " + after + ")");
        // The focus reads the rain level the sky shows, which takes about a second to ramp, as in the original.
        h.runAfterDelay(60, () -> {
            cast(player, "meteorology", List.of(SpellTarget.origin(player)));
            boolean back = level.getLevelData().isRaining();
            h.assertTrue(back == before, "A second cast toggled it back");
            LOG.info("CHECKS {} meteorology focus: rain {} -> {} -> {}", TARGET, before, after, back);
            h.succeed();
        });
    }

    // ---- tools and gear ----

    @GameTest(template = ARENA)
    public static void katana_charged_strike(GameTestHelper h) {
        ServerPlayer player = caster(h);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 0, 0.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        var pig = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 0, 2);
        ItemStack katana = new ItemStack(TMBlades.SHADOWMETAL_KATANA.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, katana);
        player.getAttributes().addTransientAttributeModifiers(attackModifiers(katana));
        float before = pig.getHealth();
        int duration = katana.getUseDuration(player);
        katana.releaseUsing(h.getLevel(), player, duration - 40);
        h.assertTrue(pig.getHealth() < before, "A full charge strike hurt the pig (" + before + " -> " + pig.getHealth() + ")");
        h.assertTrue(pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Shadowmetal katana applied slowness on hit");
        h.assertTrue(player.getCooldowns().isOnCooldown(katana.getItem()), "The katana went on cooldown");
        LOG.info("CHECKS {} shadowmetal katana: attack {} , pig {} -> {}, slowness {}", TARGET,
                player.getAttributeValue(Attributes.ATTACK_DAMAGE), before, pig.getHealth(), pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN));
        h.succeed();
    }

    private static com.google.common.collect.Multimap<Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> attackModifiers(ItemStack stack) {
        com.google.common.collect.Multimap<Holder<net.minecraft.world.entity.ai.attributes.Attribute>, net.minecraft.world.entity.ai.attributes.AttributeModifier> map =
                com.google.common.collect.HashMultimap.create();
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY)
                .forEach(EquipmentSlot.MAINHAND, map::put);
        return map;
    }

    @GameTest(template = ARENA)
    public static void disassembler_cycles_modes(GameTestHelper h) {
        ServerPlayer player = caster(h);
        player.setShiftKeyDown(true);
        ItemStack tool = new ItemStack(TMBlades.THAUMIC_DISASSEMBLER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var start = tool.get(TMDataComponents.MINING_MODES.get());
        h.assertTrue(start != null && start.speeds().size() >= 2, "The disassembler has mining modes");
        StringBuilder order = new StringBuilder().append(start.speed());
        for (int i = 0; i < start.speeds().size(); i++) {
            tool.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            order.append(" > ").append(tool.get(TMDataComponents.MINING_MODES.get()).speed());
        }
        h.assertTrue(tool.get(TMDataComponents.MINING_MODES.get()).speed() == start.speed(), "Modes wrap around to the first one");
        LOG.info("CHECKS {} disassembler mining modes: {}", TARGET, order);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void sash_toggles_speed(GameTestHelper h) {
        ServerPlayer player = caster(h);
        player.setShiftKeyDown(true);
        ItemStack sash = new ItemStack(TMArmor.VOIDWALKER_SASH.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, sash);
        boolean before = SashItem.speedMode(sash);
        sash.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
        h.assertTrue(SashItem.speedMode(sash) != before, "Sneak-use toggled the sash speed mode");
        LOG.info("CHECKS {} voidwalker sash: speed mode {} -> {}", TARGET, before, SashItem.speedMode(sash));
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void fortress_set_bonus(GameTestHelper h) {
        ServerPlayer player = caster(h);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(TMArmor.SHADOW_FORTRESS_HELMET.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TMArmor.SHADOW_FORTRESS_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TMArmor.SHADOW_FORTRESS_LEGGINGS.get()));
        for (int i = 1; i <= 20; i++) {
            player.tickCount = i;
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        }
        var armor = player.getAttribute(Attributes.ARMOR).getModifier(TaintedMagic.id("fortress_set_armor"));
        var tough = player.getAttribute(Attributes.ARMOR_TOUGHNESS).getModifier(TaintedMagic.id("fortress_set_toughness"));
        h.assertTrue(armor != null && armor.amount() >= 2, "Three fortress pieces give the set armour bonus (" + (armor == null ? "none" : armor.amount()) + ")");
        h.assertTrue(tough != null && tough.amount() >= 2, "Three fortress pieces give the set toughness bonus");
        LOG.info("CHECKS {} fortress set: armour +{}, toughness +{}", TARGET, armor.amount(), tough.amount());
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void fortress_magic_ward(GameTestHelper h) {
        var bare = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 1);
        var armored = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 3, 2, 3);
        armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(TMArmor.SHADOW_FORTRESS_HELMET.get()));
        armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TMArmor.SHADOW_FORTRESS_CHESTPLATE.get()));
        armored.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TMArmor.SHADOW_FORTRESS_LEGGINGS.get()));
        ServerLevel level = h.getLevel();
        bare.hurt(level.damageSources().magic(), 10.0F);
        armored.hurt(level.damageSources().magic(), 10.0F);
        float lostBare = bare.getMaxHealth() - bare.getHealth();
        float lostArmored = armored.getMaxHealth() - armored.getHealth();
        h.assertTrue(lostBare > 0, "Magic damage reached the unarmoured zombie");
        h.assertTrue(lostArmored < lostBare, "Shadow fortress armour cut magic damage (" + lostBare + " vs " + lostArmored + ")");
        LOG.info("CHECKS {} fortress magic ward: bare lost {}, armoured lost {}", TARGET, lostBare, lostArmored);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void bloodlust_blood_drops(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        Pig pig = pig(h, 1, 1);
        int none = 0, max = 0, total = 0;
        for (int i = 0; i < 400; i++) {
            ItemEntity drop = ToolEvents.blood(level, pig);
            if (drop == null) { none++; continue; }
            h.assertTrue(drop.getItem().is(TMRegistry.CRYSTAL_BLOOD.get()), "Bloodlust drops crystal blood");
            max = Math.max(max, drop.getItem().getCount());
            total += drop.getItem().getCount();
        }
        int cap = (int) TMTuning.get("bloodlust.max_drops");
        h.assertTrue(max <= cap && max >= 1, "Blood drops stay within 1.." + cap + " (max seen " + max + ")");
        h.assertTrue(none > 0 && none < 400, "Some kills drop nothing, most drop blood (" + none + " of 400 empty)");
        h.assertTrue(new ItemStack(TMBlades.CRYSTAL_DAGGER.get()).is(ToolEvents.BLOODLUST), "The crystal dagger is a bloodlust weapon");
        LOG.info("CHECKS {} bloodlust: 400 kills, {} empty, max {}, mean {}", TARGET, none, max, String.format("%.2f", total / 400.0));
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void tuning_defaults_and_balance(GameTestHelper h) {
        for (var e : TMTuning.DEFAULTS.entrySet()) {
            double v = TMTuning.get(e.getKey());
            h.assertTrue(v >= e.getValue().min() && v <= e.getValue().max(), "Tuning " + e.getKey() + " in range (" + v + ")");
        }
        h.assertTrue(TMTuning.get("katana.full_charge_ticks") == 40, "Katana full charge is 40 ticks");
        h.assertTrue(TMTuning.get("golem.work_per_hardness") == 30 && TMTuning.get("golem.xp") == 1, "Taint Breaker work 30, experience 1");
        h.assertTrue(TaintBreakBehavior.work(0) == 1 && TaintBreakBehavior.work(2) == 61, "Taint Breaker work follows hardness");
        h.assertTrue(TMTuning.get("warpwood_core.base_interval_ticks") == 200, "Warpwood refill base interval is 200 ticks");
        h.assertTrue(Math.abs(TMRegistry.CAP_CLOTH.get().baseCostModifier() - 0.95F) < 1e-4, "Cloth cap cost 0.95");
        h.assertTrue(Math.abs(TMRegistry.CAP_SHADOWCLOTH.get().baseCostModifier() - 0.90F) < 1e-4, "Shadowcloth cap cost 0.90");
        h.assertTrue(Math.abs(TMRegistry.CAP_CRIMSONCLOTH.get().baseCostModifier() - 0.85F) < 1e-4, "Crimson cloth cap cost 0.85");
        h.assertTrue(Math.abs(TMRegistry.CAP_SHADOWMETAL.get().baseCostModifier() - 0.70F) < 1e-4, "Shadowmetal cap cost 0.70");
        h.assertTrue(TMRegistry.ROD_WARPWOOD.get().capacity() == 250, "Warpwood rod holds 250");
        h.assertTrue(TMRegistry.ROD_WARPWOOD_STAFF.get().capacity() == 500, "Warpwood staff holds 500");
        double[] katanas = {damage(TMBlades.THAUMIUM_KATANA.get().getDefaultInstance()), damage(TMBlades.VOIDMETAL_KATANA.get().getDefaultInstance()),
                damage(TMBlades.SHADOWMETAL_KATANA.get().getDefaultInstance())};
        h.assertTrue(katanas[0] == 14.25 && katanas[1] == 17.55 && katanas[2] == 20.75, "Katana damage 14.25 / 17.55 / 20.75");
        var food = TMConsumables.MAGIC_FUNGUAR.get().getDefaultInstance().get(DataComponents.FOOD);
        h.assertTrue(food != null && food.nutrition() == 5, "Magic funguar restores 5 hunger");
        h.assertTrue(TMConsumables.MAGIC_FUNGUAR.get().getDefaultInstance().has(TMDataComponents.ASPECT_REWARD.get()), "Magic funguar grants aspects");
        h.assertTrue(new ItemStack(TMArmor.SHADOW_FORTRESS_HELMET.get()).is(GearEvents.FORTRESS_ARMOR), "Shadow fortress helm is fortress armour");
        h.assertTrue(new ItemStack(TMArmor.VOIDWALKER_BOOTS.get()).is(GearEvents.VOIDWALKER_BOOTS), "Voidwalker boots are tagged");
        h.assertTrue(new ItemStack(TMArmor.VOIDWALKER_SASH.get()).is(GearEvents.SPEED_SASHES), "Voidwalker sash is a speed sash");
        LOG.info("CHECKS {} balance: {} tuning keys in range, caps 0.95/0.90/0.85/0.70, rods 250/500, katanas {}/{}/{}, funguar food 5",
                TARGET, TMTuning.DEFAULTS.size(), katanas[0], katanas[1], katanas[2]);
        h.succeed();
    }

    // ---- golems ----

    /** Places taint blocks, the Taint Breaker seal over them and a golem; returns the cells the seal covers. */
    private static List<net.minecraft.core.BlockPos> taintBreakerSetup(GameTestHelper h, com.leclowndu93150.thaumaturge.api.golems.parts.GolemMaterial material,
                                                                       com.leclowndu93150.thaumaturge.api.golems.parts.GolemArm arms) {
        ServerLevel level = h.getLevel();
        String[] kinds = {"taint_rock", "taint_crust", "taint_log"};
        List<net.minecraft.core.BlockPos> cells = new java.util.ArrayList<>();
        ServerPlayer player = caster(h);
        ItemStack seal = new ItemStack(com.taintedmagic.TMGolems.SEAL_TAINT_BREAKER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, seal);
        net.minecraft.core.BlockPos floor = h.absolutePos(new net.minecraft.core.BlockPos(1, -1, 0));
        var hit = new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false);
        var result = seal.getItem().onItemUseFirst(seal, new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        h.assertTrue(result.consumesAction(), "The Taint Breaker seal was placed (" + result + ")");
        var sealEntity = com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler.getSealEntity(level,
                new com.leclowndu93150.thaumaturge.api.golems.seals.SealPos(floor, net.minecraft.core.Direction.UP));
        h.assertTrue(sealEntity != null, "A seal entity exists at the placed spot");
        sealEntity.setArea(new net.minecraft.core.BlockPos(2, 1, 1));
        for (int x = 0; x < 3; x++) {
            net.minecraft.world.level.block.Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("thaumaturge", kinds[x]));
            h.assertTrue(block.defaultBlockState().is(com.taintedmagic.TMGolems.CLEARS_TAINT), kinds[x] + " is in golem_clears_taint");
            h.setBlock(x, 0, 0, block);
            cells.add(h.absolutePos(new net.minecraft.core.BlockPos(x, 0, 0)));
        }

        var golem = com.leclowndu93150.thaumaturge.registry.TTEntities.THAUMATURGE_GOLEM.get().create(level);
        Vec3 spawn = h.absoluteVec(new Vec3(1.5, 0, 1.5));
        golem.moveTo(spawn.x, spawn.y, spawn.z, 0.0F, 0.0F);
        golem.setValidSpawn();
        golem.setOwner(player);
        golem.applyBuild(new com.leclowndu93150.thaumaturge.content.golem.GolemProperties(material,
                com.leclowndu93150.thaumaturge.registry.TTGolemParts.HEAD_BASIC.get(), arms,
                com.leclowndu93150.thaumaturge.registry.TTGolemParts.LEGS_WALKER.get(),
                com.leclowndu93150.thaumaturge.registry.TTGolemParts.ADDON_NONE.get(), 0));
        golem.restrictTo(h.absolutePos(new net.minecraft.core.BlockPos(1, 0, 1)), 8);
        level.addFreshEntity(golem);
        h.assertTrue(golem.properties().traits().contains(com.leclowndu93150.thaumaturge.registry.TTGolemTraits.BREAKER.get()), "The golem has the Breaker trait");
        return cells;
    }

    @GameTest(template = ARENA, timeoutTicks = 2400)
    public static void taint_breaker_shadowmetal_clears_taint(GameTestHelper h) {
        List<net.minecraft.core.BlockPos> cells = taintBreakerSetup(h, com.taintedmagic.TMGolems.SHADOWMETAL.get(),
                com.leclowndu93150.thaumaturge.registry.TTGolemParts.ARMS_BASIC.get());
        h.succeedWhen(() -> {
            for (net.minecraft.core.BlockPos pos : cells) {
                h.assertTrue(h.getLevel().getBlockState(pos).isAir(), "Taint at " + pos + " cleared");
            }
            var area = new net.minecraft.world.phys.AABB(cells.get(0)).inflate(4);
            List<ItemEntity> drops = h.getLevel().getEntitiesOfClass(ItemEntity.class, area);
            long taintDrops = drops.stream().filter(e -> BuiltInRegistries.ITEM.getKey(e.getItem().getItem()).getPath().startsWith("taint_")).count();
            h.assertTrue(taintDrops >= 3, "Cleared taint dropped its items (" + taintDrops + ")");
            LOG.info("CHECKS {} taint breaker: shadowmetal golem cleared {} taint blocks, {} drops at tick {}", TARGET, cells.size(), taintDrops, h.getTick());
        });
    }

    @GameTest(template = ARENA, timeoutTicks = 400)
    public static void taint_breaker_ignores_other_golems(GameTestHelper h) {
        List<net.minecraft.core.BlockPos> cells = taintBreakerSetup(h, com.leclowndu93150.thaumaturge.registry.TTGolemParts.IRON.get(),
                com.leclowndu93150.thaumaturge.registry.TTGolemParts.ARMS_BREAKERS.get());
        h.runAfterDelay(300, () -> {
            for (net.minecraft.core.BlockPos pos : cells) {
                h.assertTrue(h.getLevel().getBlockState(pos).is(com.taintedmagic.TMGolems.CLEARS_TAINT), "An iron breaker golem left the taint at " + pos);
            }
            LOG.info("CHECKS {} taint breaker: iron golem with breaker arms left all {} taint blocks after 300 ticks", TARGET, cells.size());
            h.succeed();
        });
    }

    // ---- 0.9.7 audit ----

    private static ItemStack wand(int perditio) {
        ItemStack wand = new ItemStack(TTItems.WAND.get());
        wand.set(TTDataComponents.WAND_PARTS.get(), new WandParts(TMRegistry.CAP_CLOTH.get(), TMRegistry.ROD_WARPWOOD.get(), false));
        WandVisHelper.storeVis(wand, TTAspects.PERDITIO, perditio);
        return wand;
    }

    private static int perditio(ItemStack wand) {
        return WandVisHelper.getVis(wand, TTAspects.PERDITIO);
    }

    private static void repairTick(GameTestHelper h, ServerPlayer player, ItemStack tool) {
        player.tickCount = 0;
        TMBlades.THAUMIC_DISASSEMBLER.get().inventoryTick(tool, h.getLevel(), player, 0, true);
    }

    @GameTest(template = ARENA)
    public static void disassembler_repair_spends_vis(GameTestHelper h) {
        ServerPlayer player = caster(h);
        ItemStack tool = new ItemStack(TMBlades.THAUMIC_DISASSEMBLER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        ItemStack first = wand(1000);
        player.getInventory().setItem(1, first);
        int price = (int) (Math.round((float) TMTuning.get("disassembler.repair_vis") * 100)
                * WandVisHelper.getConsumptionModifier(first, player, TTAspects.PERDITIO, false));
        h.assertTrue(price > 0, "A repair has a price (" + price + ")");

        repairTick(h, player, tool);
        h.assertTrue(perditio(first) == 1000, "An undamaged tool takes no vis");
        tool.setDamageValue(3);
        repairTick(h, player, tool);
        h.assertTrue(tool.getDamageValue() == 2, "One point mended");
        h.assertTrue(perditio(first) == 1000 - price, "The wand paid " + price + " centivis, holds " + perditio(first));

        // Two wands that each hold part of the price: neither pays and nothing is mended.
        ItemStack second = wand(price - 1);
        WandVisHelper.storeVis(first, TTAspects.PERDITIO, price - 1);
        player.getInventory().setItem(2, second);
        repairTick(h, player, tool);
        h.assertTrue(tool.getDamageValue() == 2, "No repair for part of the price");
        h.assertTrue(perditio(first) == price - 1 && perditio(second) == price - 1, "Part of the price is never taken");

        // The first wand is short, the second can pay: only the second does.
        WandVisHelper.storeVis(second, TTAspects.PERDITIO, price);
        repairTick(h, player, tool);
        h.assertTrue(tool.getDamageValue() == 1 && perditio(first) == price - 1 && perditio(second) == 0, "The wand that can pay does");
        repairTick(h, player, tool);
        h.assertTrue(tool.getDamageValue() == 1, "Empty wands mend nothing");
        LOG.info("CHECKS {} disassembler repair: {} centivis a point, all or nothing", TARGET, price);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void disassembler_saves_in_every_mode(GameTestHelper h) {
        ServerPlayer player = caster(h);
        player.setShiftKeyDown(true);
        ItemStack tool = new ItemStack(TMBlades.THAUMIC_DISASSEMBLER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var ops = h.getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE);
        boolean off = false;
        for (int i = 0; i < tool.get(TMDataComponents.MINING_MODES.get()).speeds().size(); i++) {
            tool.use(h.getLevel(), player, InteractionHand.MAIN_HAND);
            float speed = tool.get(TMDataComponents.MINING_MODES.get()).speed();
            var saved = ItemStack.CODEC.encodeStart(ops, tool);
            h.assertTrue(saved.error().isEmpty(), "The disassembler saves at speed " + speed + ": " + saved.error().map(e -> e.message()).orElse(""));
            ItemStack back = ItemStack.CODEC.parse(ops, saved.getOrThrow()).getOrThrow();
            float mining = tool.getDestroySpeed(Blocks.STONE.defaultBlockState());
            h.assertTrue(back.getDestroySpeed(Blocks.STONE.defaultBlockState()) == mining
                    && tool.get(TMDataComponents.MINING_MODES.get()).equals(back.get(TMDataComponents.MINING_MODES.get())),
                    "The disassembler loads as it was at speed " + speed);
            h.assertTrue(speed == 0 ? mining < 0.001F : mining == speed, "Stone is mined at " + mining + " in mode " + speed);
            off |= speed == 0;
        }
        h.assertTrue(off, "The off mode was checked");
        LOG.info("CHECKS {} disassembler: saves and loads in every mode", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void katana_inscriptions_on_plain_hits(GameTestHelper h) {
        ServerPlayer player = caster(h);
        for (var inscription : TMDataComponents.Inscription.values()) {
            var cow = h.spawnWithNoFreeWill(EntityType.COW, 1, 2, 1);
            ItemStack katana = new ItemStack(TMBlades.THAUMIUM_KATANA.get());
            katana.set(TMDataComponents.INSCRIPTION.get(), inscription);
            TMBlades.THAUMIUM_KATANA.get().hurtEnemy(katana, cow, player);
            boolean burns = cow.getRemainingFireTicks() > 0;
            boolean taint = cow.hasEffect(TTMobEffects.FLUX_TAINT);
            boolean wither = cow.hasEffect(MobEffects.WITHER);
            h.assertTrue(burns == (inscription == TMDataComponents.Inscription.FIRE), inscription + " burning " + burns);
            h.assertTrue(taint == (inscription == TMDataComponents.Inscription.TAINT), inscription + " flux taint " + taint);
            h.assertTrue(wither == (inscription == TMDataComponents.Inscription.UNDEAD), inscription + " wither " + wither);
            cow.discard();
        }
        LOG.info("CHECKS {} katana inscriptions: plain hits burn, taint and wither", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void pack_files_checked(GameTestHelper h) {
        var bad = TaintedMagic.id("fire");
        var broken = InscriptionHits.merge(java.util.Map.of(bad, JsonParser.parseString("{\"burn_seconds\": -4}")));
        h.assertTrue(broken.get(TMDataComponents.Inscription.FIRE).burnSeconds() == 5, "A broken inscription file leaves the shipped one");
        // "a_pack" sorts before the shipped "blades" and "defaults", and still wins.
        var values = TMTuning.merge(java.util.Map.of(
                TaintedMagic.id("blades"), JsonParser.parseString("{\"katana\": {\"reach\": 5}}"),
                TaintedMagic.id("a_pack"), JsonParser.parseString("{\"katana\": {\"reach\": 9, \"cooldown_ticks\": -1, \"nonsense\": 2}}")));
        h.assertTrue(values.get("katana.reach") == 9.0, "A pack's tuning wins over the shipped file (" + values.get("katana.reach") + ")");
        var golem = TMTuning.merge(java.util.Map.of(TaintedMagic.id("a_pack"),
                JsonParser.parseString("{\"golem\": {\"work_per_hardness\": 12, \"xp\": -3}}")));
        h.assertTrue(golem.equals(java.util.Map.of("golem.work_per_hardness", 12.0)), "Golem numbers come from packs, bad ones are skipped (" + golem + ")");
        h.assertTrue(values.size() == 1, "Out of range and unknown keys are skipped (" + values + ")");
        LOG.info("CHECKS {} pack data: broken files skipped, pack tuning wins", TARGET);
        h.succeed();
    }

    private static Spell spell(String partName, String... settings) {
        SpellNode node = SpellNode.of(part(partName));
        for (String key : settings) node = node.withSetting(key, 1);
        return new Spell(CastStyle.INSTANT, SpellNode.of(Spell.ORIGIN).then(node));
    }

    /** Casts at the caster's own spot, so nothing is hit, and returns how many casts gave a point of sticky warp. */
    private static int warpFrom(ServerPlayer player, Spell spell, int casts) {
        int before = WarpHelper.getWarp(player).get(WarpType.NORMAL);
        for (int i = 0; i < casts; i++) Spells.cast(player, ItemStack.EMPTY, spell, List.of(SpellTarget.origin(player)), 1.0F);
        return WarpHelper.getWarp(player).get(WarpType.NORMAL) - before;
    }

    @GameTest(template = ARENA)
    public static void spell_backlash_and_its_upgrades(GameTestHelper h) {
        ServerPlayer player = caster(h);
        int shielded = warpFrom(player, spell("eldritch", "sanity"), 300);
        int open = warpFrom(player, spell("eldritch"), 300);
        h.assertTrue(shielded == 0, "Sanity stops the warp (" + shielded + ")");
        h.assertTrue(open >= 5 && open <= 80, "About one Eldritch cast in ten warps the caster (" + open + " of 300)");
        warpFrom(player, spell("taint", "tainturgy"), 300);
        h.assertTrue(!player.hasEffect(TTMobEffects.VIS_EXHAUST), "Tainturgy stops the Vis Exhaust");
        warpFrom(player, spell("taint"), 300);
        h.assertTrue(player.hasEffect(TTMobEffects.VIS_EXHAUST), "Taint can give its caster Vis Exhaust");
        LOG.info("CHECKS {} spell backlash: eldritch warped {} of 300 casts, none with sanity", TARGET, open);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void corrosive_swaps_the_effect(GameTestHelper h) {
        ServerPlayer player = caster(h);
        for (String name : List.of("taint", "eldritch")) {
            var normal = name.equals("taint") ? MobEffects.POISON : MobEffects.WEAKNESS;
            for (boolean corrosive : new boolean[] {false, true}) {
                Pig pig = pig(h, 1, 1);
                Spell spell = corrosive ? spell(name, "corrosive") : spell(name);
                Spells.cast(player, ItemStack.EMPTY, spell, List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))), 1.0F);
                h.assertTrue(pig.hasEffect(MobEffects.WITHER) == corrosive, name + " withers only with Corrosive");
                h.assertTrue(pig.hasEffect(normal) != corrosive, name + " keeps its normal effect only without Corrosive");
                pig.discard();
            }
        }
        LOG.info("CHECKS {} corrosive: taint and eldritch trade their effect for wither", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void mage_mace_without_its_caster(GameTestHelper h) {
        Pig pig = pig(h, 1, 1);
        float before = pig.getHealth();
        SpellNode mace = SpellNode.of(part("mage_mace")).withSetting("bloodlust", 1);
        // What a delayed spell looks like once its caster has logged out.
        Spells.resume(h.getLevel(), new SpellContinuation(List.of(mace), SpellState.DEFAULT, java.util.Optional.of(UUID.randomUUID()), UUID.randomUUID()),
                List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))));
        h.assertTrue(pig.getHealth() < before, "The mace still lands without its caster");
        LOG.info("CHECKS {} mage's mace: lands without a caster", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void shadowmetal_hoe_untills(GameTestHelper h) {
        ServerPlayer player = caster(h);
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, Blocks.FARMLAND);
        ItemStack hoe = new ItemStack(TMBlades.SHADOWMETAL_HOE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, hoe);
        BlockPos pos = h.absolutePos(at);
        hoe.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
        h.assertTrue(h.getLevel().getBlockState(pos).is(Blocks.DIRT), "The Shadowmetal hoe turns farmland back into dirt");
        h.assertTrue(hoe.getDamageValue() == 1, "Untilling wears the hoe");
        h.succeed();
    }

    private static double damage(ItemStack stack) {
        double[] out = {0};
        stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).forEach(EquipmentSlot.MAINHAND, (attr, mod) -> {
            if (attr.is(Attributes.ATTACK_DAMAGE)) out[0] += mod.amount();
        });
        return out[0];
    }

    // ---- 0.9.7.2 fixes ----

    @GameTest(template = ARENA)
    public static void void_armor_repairs_once(GameTestHelper h) {
        ServerPlayer player = caster(h);
        ItemStack helm = new ItemStack(TMArmor.VOID_FORTRESS_HELMET.get());
        helm.setDamageValue(100);
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.tickCount = helm.get(TMDataComponents.SELF_REPAIR.get());
        helm.inventoryTick(h.getLevel(), player, 39, false);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        h.assertTrue(helm.getDamageValue() == 99, "Worn void armour mends one point at a time (" + (100 - helm.getDamageValue()) + ")");
        int lines = tooltipLines(h, helm, "tooltip.taintedmagic.self_repair") + tooltipLines(h, helm, "tooltip.taintedmagic.voidtouched");
        h.assertTrue(lines == 1, "The tooltip names the self repair once (" + lines + ")");
        LOG.info("CHECKS {} void armour: mends once per interval, one tooltip line", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void offhand_katana_uses_its_own_damage(GameTestHelper h) {
        ItemStack katana = new ItemStack(TMBlades.SHADOWMETAL_KATANA.get());
        float main = strike(h, katana.copy(), ItemStack.EMPTY, InteractionHand.MAIN_HAND);
        float bare = strike(h, ItemStack.EMPTY, katana.copy(), InteractionHand.OFF_HAND);
        float axe = strike(h, new ItemStack(net.minecraft.world.item.Items.NETHERITE_AXE), katana.copy(), InteractionHand.OFF_HAND);
        h.assertTrue(main > 4, "A charged strike hurts (" + main + ")");
        h.assertTrue(Math.abs(bare - main) < 0.01, "An off hand katana strikes as hard as a main hand one (" + bare + " vs " + main + ")");
        h.assertTrue(Math.abs(axe - main) < 0.01, "The main hand item does not change the strike (" + axe + " vs " + main + ")");
        LOG.info("CHECKS {} off hand katana: main {}, empty main hand {}, axe in main hand {}", TARGET, main, bare, axe);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void spells_leave_protected_targets_alone(GameTestHelper h) {
        ServerPlayer player = caster(h);
        for (String name : List.of("taint", "eldritch")) {
            ServerPlayer target = caster(h); // a fake player can't be harmed by other players
            cast(player, name, List.of(SpellTarget.entity(target, new Vec3(0, 0, 1))));
            h.assertTrue(target.getActiveEffects().isEmpty(), name + " leaves a protected player alone (" + target.getActiveEffects() + ")");
            Pig pig = pig(h, 1, 1);
            pig.setInvulnerable(true);
            cast(player, name, List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))));
            h.assertTrue(pig.getActiveEffects().isEmpty(), name + " leaves an invulnerable pig alone");
            pig.discard();
        }
        Pig pig = pig(h, 1, 1);
        for (String name : List.of("taint", "eldritch")) cast(player, name, List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))));
        h.assertTrue(pig.hasEffect(MobEffects.POISON) && pig.hasEffect(MobEffects.WEAKNESS), "Two spells at once both leave their effects");
        LOG.info("CHECKS {} afflictions: none on protected targets, both from two quick spells", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void fortress_helmet_tooltip(GameTestHelper h) {
        for (var item : List.of(TMArmor.SHADOW_FORTRESS_HELMET.get(), TMArmor.VOID_FORTRESS_HELMET.get())) {
            ItemStack helm = new ItemStack(item);
            h.assertTrue(tooltipLines(h, helm, "item.thaumaturge.goggles_revealing") == 0, "A plain helmet names no goggles");
            helm.set(TTDataComponents.GOGGLES_UPGRADE.get(), net.minecraft.util.Unit.INSTANCE);
            helm.set(TTDataComponents.FORTRESS_MASK.get(), 1);
            h.assertTrue(tooltipLines(h, helm, "item.thaumaturge.goggles_revealing") == 1, "The tooltip names the goggles");
            h.assertTrue(tooltipLines(h, helm, "item.thaumaturge.fortress_helm.mask.1") == 1, "The tooltip names the mask");
        }
        LOG.info("CHECKS {} fortress helmets: tooltip names goggles and mask", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void crimson_blade_research_needs_its_recipe(GameTestHelper h) {
        var recipe = data("taintedmagic/recipe/infusion/crimson_blade.json").get("neoforge:conditions");
        var research = data("taintedmagic/thaumaturge/research_entry/crimson_blade.json").get("neoforge:conditions");
        h.assertTrue(recipe.equals(research), "The Crimson Blade research and recipe load together (" + research + " vs " + recipe + ")");
        LOG.info("CHECKS {} crimson blade: research and recipe share conditions", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void mixed_fortress_set_counts_once(GameTestHelper h) {
        ServerPlayer player = caster(h);
        ItemStack helm = new ItemStack(TTItems.FORTRESS_HELM.get());
        helm.set(TTDataComponents.FORTRESS_MASK.get(), 0);
        player.setItemSlot(EquipmentSlot.HEAD, helm);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(TMArmor.SHADOW_FORTRESS_CHESTPLATE.get()));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(TMArmor.SHADOW_FORTRESS_LEGGINGS.get()));
        NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent(player, EquipmentSlot.HEAD, ItemStack.EMPTY, helm));
        player.tickCount = 10;
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        double armor = setBonus(player, Attributes.ARMOR, "fortress_set_armor"), tough = setBonus(player, Attributes.ARMOR_TOUGHNESS, "fortress_set_toughness");
        h.assertTrue(armor == 3 && tough == 3, "A masked mixed set gives +3 and +3 in all (" + armor + ", " + tough + ")");
        LOG.info("CHECKS {} mixed fortress set: armour +{}, toughness +{}", TARGET, armor, tough);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void primordial_edge_skips_spectators(GameTestHelper h) {
        ServerPlayer player = caster(h);
        ServerPlayer watcher = caster(h);
        ServerPlayer friend = caster(h); // players can't harm a fake player
        Vec3 at = h.absoluteVec(new Vec3(2.5, 2, 2.5));
        watcher.moveTo(at.x, at.y, at.z, 0, 0);
        friend.moveTo(at.x, at.y, at.z, 0, 0);
        watcher.setGameMode(GameType.SPECTATOR);
        Pig pig = pig(h, 2, 2);
        ServerLevel level = h.getLevel();
        level.addNewPlayer(watcher);
        level.addNewPlayer(friend);
        try {
            for (ServerPlayer p : List.of(watcher, friend)) p.setDeltaMovement(Vec3.ZERO);
            pig.setDeltaMovement(Vec3.ZERO);
            ItemStack edge = new ItemStack(TMBlades.PRIMORDIAL_EDGE.get());
            h.assertTrue(level.getEntities(player, player.getBoundingBox().inflate(4), e -> true).containsAll(List.of(watcher, friend)), "Both players are in range");
            edge.getItem().onUseTick(level, player, edge, 71999);
            h.assertTrue(pig.getDeltaMovement().length() > 0, "The Primordial Edge pulls a pig");
            h.assertTrue(watcher.getDeltaMovement().length() == 0, "It leaves spectators alone");
            h.assertTrue(friend.getDeltaMovement().length() == 0, "It leaves protected players alone");
        } finally {
            level.removePlayerImmediately(watcher, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            level.removePlayerImmediately(friend, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        LOG.info("CHECKS {} primordial edge: pulls a pig, not a spectator or a protected player", TARGET);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void mage_mace_blood_drops_once(GameTestHelper h) {
        ServerPlayer player = caster(h);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TMBlades.CRYSTAL_DAGGER.get()));
        int drops = 0;
        for (int i = 0; i < 60; i++) {
            int one = maceKill(h, player);
            h.assertTrue(one <= 1, "One kill sheds blood once (" + one + " drops)");
            drops += one;
        }
        h.assertTrue(drops > 0, "The mace still sheds blood with a dagger in hand");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        int bare = 0;
        for (int i = 0; i < 60; i++) bare += maceKill(h, player);
        h.assertTrue(bare > 0 && bare <= 60, "The mace sheds blood on its own (" + bare + ")");
        var rules = h.getLevel().getGameRules();
        var server = h.getLevel().getServer();
        int ruled = 0;
        rules.getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT).set(false, server);
        try {
            for (int i = 0; i < 40; i++) ruled += maceKill(h, player);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(TMBlades.CRYSTAL_DAGGER.get()));
            for (int i = 0; i < 40; i++) ruled += maceKill(h, player);
        } finally {
            rules.getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT).set(true, server);
        }
        h.assertTrue(ruled == 0, "No blood while mobs drop no loot (" + ruled + ")");
        LOG.info("CHECKS {} mace blood: dagger in hand {} of 60, bare {} of 60, loot rule off {}", TARGET, drops, bare, ruled);
        h.succeed();
    }

    @GameTest(template = ARENA)
    public static void planks_hold_no_more_than_their_log(GameTestHelper h) {
        JsonObject values = data("thaumaturge/data_maps/item/base_aspects.json").getAsJsonObject("values");
        java.util.Map<String, Integer> log = new java.util.HashMap<>();
        for (var e : values.getAsJsonArray("taintedmagic:warpwood_log")) {
            log.put(e.getAsJsonObject().get("aspect").getAsString(), e.getAsJsonObject().get("amount").getAsInt());
        }
        for (var e : values.getAsJsonArray("taintedmagic:warpwood_planks")) {
            String aspect = e.getAsJsonObject().get("aspect").getAsString();
            int planks = 4 * e.getAsJsonObject().get("amount").getAsInt();
            h.assertTrue(planks <= log.getOrDefault(aspect, 0), "Four planks hold no more " + aspect + " than their log (" + planks + ")");
        }
        LOG.info("CHECKS {} warpwood: four planks hold no more than one log", TARGET);
        h.succeed();
    }

    /** A full charge with the given hands; returns the damage a fresh target took. */
    private static float strike(GameTestHelper h, ItemStack main, ItemStack off, InteractionHand hand) {
        ServerPlayer player = caster(h);
        Vec3 at = h.absoluteVec(new Vec3(1.5, 0, 0.5));
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        var target = h.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 0, 2);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(500);
        target.setHealth(500);
        player.setItemInHand(InteractionHand.MAIN_HAND, main);
        player.setItemInHand(InteractionHand.OFF_HAND, off);
        player.getAttributes().addTransientAttributeModifiers(attackModifiers(main));
        player.startUsingItem(hand);
        ItemStack katana = player.getItemInHand(hand);
        katana.releaseUsing(h.getLevel(), player, katana.getUseDuration(player) - 40);
        float dealt = 500 - target.getHealth();
        target.discard();
        return dealt;
    }

    private static int tooltipLines(GameTestHelper h, ItemStack stack, String key) {
        int found = 0;
        for (var line : stack.getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(h.getLevel()), null, net.minecraft.world.item.TooltipFlag.NORMAL)) {
            if (line.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t && t.getKey().equals(key)) found++;
        }
        return found;
    }

    private static double setBonus(ServerPlayer player, Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute, String path) {
        double sum = 0;
        for (var m : player.getAttribute(attribute).getModifiers()) {
            if (m.id().getPath().equals(path)) sum += m.amount();
        }
        return sum;
    }

    /** Kills a pig with a Bloodlust mace; returns how many blood items it left. */
    private static int maceKill(GameTestHelper h, ServerPlayer player) {
        Pig pig = pig(h, 1, 1);
        pig.setHealth(1);
        Spells.cast(player, ItemStack.EMPTY, spell("mage_mace", "bloodlust"), List.of(SpellTarget.entity(pig, new Vec3(0, 0, 1))), 1.0F);
        h.assertTrue(pig.isDeadOrDying(), "The mace killed the pig");
        int blood = 0;
        for (ItemEntity drop : h.getLevel().getEntitiesOfClass(ItemEntity.class, pig.getBoundingBox().inflate(2))) {
            if (drop.getItem().is(TMRegistry.CRYSTAL_BLOOD.get())) blood++;
            drop.discard();
        }
        pig.discard();
        return blood;
    }

    private static JsonObject data(String path) {
        try (InputStream stream = TaintedMagic.class.getResourceAsStream("/data/" + path)) {
            if (stream == null) throw new IllegalStateException("Missing data " + path);
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException ex) {
            throw new IllegalStateException(path, ex);
        }
    }
}
