package com.taintedmagic.client;

import com.leclowndu93150.thaumaturge.client.entity.TTModelLayers;
import com.leclowndu93150.thaumaturge.client.model.gear.FortressArmorModel;
import com.taintedmagic.TMArmor;
import com.taintedmagic.TMConfig;
import com.taintedmagic.TaintedMagic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Client side: the fortress sets wear Thaumaturge's fortress armour model, as the original wore Thaumcraft's. */
@Mod(value = TaintedMagic.MODID, dist = Dist.CLIENT)
public final class TaintedMagicClient {
    public TaintedMagicClient(IEventBus modBus) {
        if (TMConfig.Group.ARMOR.on()) {
            modBus.addListener(TaintedMagicClient::onClientExtensions);
        }
    }

    private static void onClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new FortressModel(), TMArmor.SHADOW_FORTRESS_HELMET.get(), TMArmor.SHADOW_FORTRESS_CHESTPLATE.get(),
                TMArmor.SHADOW_FORTRESS_LEGGINGS.get(), TMArmor.VOID_FORTRESS_HELMET.get(),
                TMArmor.VOID_FORTRESS_CHESTPLATE.get(), TMArmor.VOID_FORTRESS_LEGGINGS.get());
    }

    /** Picks the head, chest or legs part of the fortress model by the slot being drawn. */
    private static final class FortressModel implements IClientItemExtensions {
        private HumanoidModel<LivingEntity> head;
        private HumanoidModel<LivingEntity> chest;
        private HumanoidModel<LivingEntity> legs;

        @Override
        public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
            if (slot == EquipmentSlot.LEGS) {
                if (legs == null) legs = bake(TTModelLayers.FORTRESS_ARMOR_LEGS);
                return legs;
            }
            if (slot == EquipmentSlot.HEAD) {
                if (head == null) head = bake(TTModelLayers.FORTRESS_ARMOR_HEAD);
                return head;
            }
            if (chest == null) chest = bake(TTModelLayers.FORTRESS_ARMOR_CHEST);
            return chest;
        }

        private static HumanoidModel<LivingEntity> bake(ModelLayerLocation layer) {
            return new FortressArmorModel(Minecraft.getInstance().getEntityModels().bakeLayer(layer));
        }
    }
}
