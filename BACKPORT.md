# NeoForge 1.21.1 backport

This folder builds Tainted Thaumaturgy 0.9.7 for Minecraft 1.21.1 (NeoForge 21.1, Thaumaturge 1.1.0 for 1.21.1).
It starts from the 26.1.2 code at commit 140f724 and keeps all of its content, values, ids, data and art.

## Cuts and changes

- Armor pieces are armor items on registered armor materials, with armor layer textures in `textures/models/armor/<name>_layer_1.png` (and `_layer_2.png` for leggings) instead of equipment assets.
- Tools and weapons use tool tiers instead of tool materials. Damage, speed, durability and enchantability are the same.
- The katana's enchantability of 15 is set in code, since 1.21.1 has no enchantable component.
- Katana wear on hit is handled when it hits, since 1.21.1 has no weapon component.
- Warpwood leaves are plain leaves blocks, without the tinted leaf particles of 26.1.2.
- The Time focus moves the day time of every world, as `/time add` does, since 1.21.1 has no per-dimension world clocks. Casting it in a dimension with fixed time does nothing, as before.
- The Meteorology focus sets the weather of the overworld, which is where 1.21.1 keeps it.
- Item models live in `models/item`, since 1.21.1 has no `items/` item definitions. Block items use their block model as the parent.
- Recipes use 1.21.1 ingredient objects (`{"item": ...}`, `{"tag": ...}`, `neoforge:components`).
- The Voidsent Blood armor recipes use `taintedmagic:crafting_transmute`, a crafting recipe with the same fields as the transmute recipe of 26.1.2 (input, material, result). It keeps the input's components and adds the result's.
- The warpwood tree feature uses `dirt_provider` instead of `below_trunk_provider`.
- The tuning reload listener is a `SimpleJsonResourceReloadListener` reading `tainted/tuning`.
- The development checks register through `@GameTestHolder` instead of the test function registry. They run as 15 tests in the `taintedmagic_checks:arena` structure. 26.1.2 also counts its test environment as a test, so its run reports 16.
- Wand cap and warpwood core numbers (`taintedmagic:cap_rules`, `taintedmagic:core_rules`) and the `taintedmagic:blocks_warpwood_recharge` effect tag are data, as on 26.1.2.
- Armor, tool and weapon stats, the Funguar's food values and the Thaumic Disassembler's repair aspects are not data on 1.21.1 (`gear_defaults`, `armor_material`, `tool_material` and the food data of 26.1.2 are left out). 1.21.1 builds item properties once at startup, before any world data loads, so these values stay in code.
- The pack rule checks (`-PgearTests runGearDefaults runGearOverride`) cover only the wand rules, and the test datapack uses pack format 48.
- No Caster's Gauntlet support (warpwood circuit inlay), since Caster's Gauntlet has no 1.21.1 release.
- The config groups (`features.armor`, `features.blades`, `features.consumables`, `features.golem`, `compat.jei`) match 26.1.2. There is no `compat.casters_gauntlet` switch, since there is no Caster's Gauntlet support here.
- The Meteorology focus does nothing in a dimension with no sky light or with a ceiling, since 1.21.1 has no `canHaveWeather()`.
- The Voidwalker's Boots jump bonus is in code with their other attributes.
