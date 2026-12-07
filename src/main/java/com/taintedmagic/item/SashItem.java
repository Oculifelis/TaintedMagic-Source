package com.taintedmagic.item;

import com.taintedmagic.TMDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Voidwalker's Sash: a Curios belt. Sneak-use flips its speed mode, which only matters with Voidwalker boots on. */
public class SashItem extends GearItem {
    public SashItem(Properties props) {
        super(props);
    }

    public static boolean speedMode(ItemStack stack) {
        return stack.getOrDefault(TMDataComponents.SASH_SPEED.get(), true);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide()) {
            boolean on = !speedMode(stack);
            stack.set(TMDataComponents.SASH_SPEED.get(), on);
            player.displayClientMessage(Component.translatable(on ? "tooltip.taintedmagic.sash.on" : "tooltip.taintedmagic.sash.off"), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> out, TooltipFlag flag) {
        boolean on = speedMode(stack);
        out.add(Component.translatable("tooltip.taintedmagic.sash.mode").withStyle(ChatFormatting.GRAY)
                .append(" ").append(Component.translatable(on ? "tooltip.taintedmagic.sash.on" : "tooltip.taintedmagic.sash.off")
                        .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED)));
        super.appendHoverText(stack, context, out, flag);
    }
}
