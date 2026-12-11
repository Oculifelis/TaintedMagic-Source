package com.taintedmagic.golem;

import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealArea;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.taintedmagic.TMGolems;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Taint Breaker seal: scans its area for blocks in {@code taintedmagic:golem_clears_taint} and lets a Shadowmetal golem
 * chip each one away, dropping its normal loot. Work per block scales with hardness; stronger golems chip faster.
 */
public final class TaintBreakBehavior implements ISealBehavior {
    private static final int SCAN_STAGGER = 17;
    private static final float WORK_PER_HARDNESS = 30.0F;
    private static final int XP = 1;

    private final Map<Integer, BlockPos> claims = new HashMap<>();
    private int clock;

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        int step = clock++;
        if (step % 100 == 0) {
            claims.values().removeIf(pos -> !isWorkable(level, pos));
        }
        BlockPos cell = SealArea.cell(seal, step + SCAN_STAGGER);
        if (!level.hasChunkAt(cell) || claims.containsValue(cell) || !isWorkable(level, cell)) {
            return;
        }
        Task task = Task.atBlock(seal.pos(), cell);
        task.setPriority(seal.priority());
        task.setData((int) (level.getBlockState(cell).getDestroySpeed(level, cell) * WORK_PER_HARDNESS) + 1);
        GolemHelper.addGolemTask(level, task);
        claims.put(task.id(), cell.immutable());
    }

    private static boolean isWorkable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(TMGolems.CLEARS_TAINT) && state.getDestroySpeed(level, pos) >= 0.0F;
    }

    private static boolean isShadowmetal(IGolemAPI golem) {
        return golem.properties().material() == TMGolems.SHADOWMETAL.get();
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        if (!claims.containsKey(task.id()) || !isWorkable(golem.level(), task.pos())) {
            task.end();
            return false;
        }
        return isShadowmetal(golem);
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        BlockPos pos = task.pos();
        if (!claims.containsKey(task.id()) || !isWorkable(level, pos) || !isShadowmetal(golem)) {
            finish(task);
            return true;
        }
        BlockState state = level.getBlockState(pos);
        if (task.life() < 10) {
            task.setLife(10);
        }
        int strength = Math.max(1, golem.properties().material().damage());
        int chip = Math.max(1, Mth.floor((1 + Math.min(6, strength)) * 1.5F));
        int left = task.data() - chip;
        golem.swingArm();
        int breaker = golem.asEntity().getId();
        if (left > 0) {
            task.setData(left);
            SoundType sound = state.getSoundType(level, pos, golem.asEntity());
            level.playSound(null, pos, sound.getHitSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 8.0F, sound.getPitch() * 0.5F);
            float total = state.getDestroySpeed(level, pos) * WORK_PER_HARDNESS + 1;
            level.destroyBlockProgress(breaker, pos, Mth.clamp(Mth.floor(9 * (1.0F - left / total)), 0, 9));
            return false;
        }
        level.destroyBlockProgress(breaker, pos, -1);
        Block.dropResources(state, level, pos, level.getBlockEntity(pos), golem.asEntity(), ItemStack.EMPTY);
        level.destroyBlock(pos, false, golem.asEntity());
        golem.addRankXp(XP);
        finish(task);
        return true;
    }

    private void finish(Task task) {
        claims.remove(task.id());
        task.end();
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        claims.remove(task.id());
    }
}
