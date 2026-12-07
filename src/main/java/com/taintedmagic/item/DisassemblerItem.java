package com.taintedmagic.item;

import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.content.wands.WandVisHelper;
import com.taintedmagic.TMDataComponents;
import com.taintedmagic.TMDataComponents.MiningModes;
import com.taintedmagic.TMMaterials;
import com.taintedmagic.data.TMTuning;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;

/**
 * The Thaumic Disassembler: one tool for every block. Sneak-use cycles its mining speed through the stack's
 * {@code taintedmagic:mining_modes} list (rewriting the tool component), and it mends itself by drawing perditio vis
 * from a wand on the hotbar.
 */
public class DisassemblerItem extends WeaponItem {
    public DisassemblerItem(Properties props) {
        super(TMMaterials.DISASSEMBLER, Kind.TOOL, props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        MiningModes modes = stack.get(TMDataComponents.MINING_MODES.get());
        if (!player.isShiftKeyDown() || modes == null || modes.speeds().isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            MiningModes next = modes.next();
            stack.set(TMDataComponents.MINING_MODES.get(), next);
            Tool tool = stack.get(DataComponents.TOOL);
            if (tool != null) {
                stack.set(DataComponents.TOOL, new Tool(tool.rules().stream()
                        .map(r -> r.speed().isPresent() ? new Tool.Rule(r.blocks(), java.util.Optional.of(next.speed()), r.correctForDrops()) : r)
                        .toList(), tool.defaultMiningSpeed(), tool.damagePerBlock()));
            }
            player.displayClientMessage(Component.translatable("tooltip.taintedmagic.disassembler.mode", formatSpeed(next.speed())), true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.4F, 1.6F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (level.isClientSide()) {
            return;
        }
        int every = (int) TMTuning.get("disassembler.repair_interval_ticks");
        if (owner instanceof Player player && stack.isDamaged() && owner.tickCount % every == 0
                && WandVisHelper.consumeVisFromHotbar(player, (float) TMTuning.get("disassembler.repair_vis"), TTAspects.PERDITIO, false)) {
            stack.setDamageValue(stack.getDamageValue() - 1);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        MiningModes modes = stack.get(TMDataComponents.MINING_MODES.get());
        if (modes != null && !modes.speeds().isEmpty()) {
            out.add(Component.translatable("tooltip.taintedmagic.disassembler.mode", formatSpeed(modes.speed())).withStyle(ChatFormatting.GRAY));
        }
        out.add(Component.translatable("tooltip.taintedmagic.disassembler").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static String formatSpeed(float speed) {
        return speed == (int) speed ? Integer.toString((int) speed) : Float.toString(speed);
    }
}
