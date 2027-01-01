package com.ordana.spelunkery.neoforge;

import com.ordana.spelunkery.reg.ModBlocks;
import com.ordana.spelunkery.reg.ModFluids;
import com.ordana.spelunkery.reg.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.function.Supplier;

public class SpringWaterBlock extends LiquidBlock {

    public SpringWaterBlock(Supplier<FlowingFluid> flowingFluid, Properties properties) {
        super(flowingFluid.get(), properties);
    }

    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity livingEntity && !livingEntity.hasEffect(MobEffects.REGENERATION)) {
            livingEntity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 0, true, false, true));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        var abovePos = pos.above();
        if (level.isOutsideBuildHeight(abovePos)) {
            return;
        }
        var fluidState = level.getFluidState(pos);
        if (!fluidState.isSource()) {
            return;
        }
        var aboveState = level.getBlockState(abovePos);
        var belowState = level.getBlockState(pos.below());
        boolean directlyAboveSource = belowState.is(ModTags.SPRING_GEYSER_SOURCE);
        boolean canBreakAbove = aboveState.is(ModTags.SPRING_GEYSER_BREAKABLE) && !aboveState.isAir();
        if ((directlyAboveSource && (aboveState.isAir() || canBreakAbove))
                || (canBreakAbove && hasGeyserSourceBelow(level, pos))) {
            level.setBlockAndUpdate(abovePos, ModBlocks.SPRING_WATER.get().defaultBlockState());
            level.setBlockAndUpdate(pos, ModFluids.FLOWING_SPRING_WATER.get().defaultFluidState().createLegacyBlock());
        }
    }

    private static boolean hasGeyserSourceBelow(Level level, BlockPos pos) {
        var checkPos = pos.below().mutable();
        int minY = level.getMinBuildHeight();
        while (checkPos.getY() >= minY) {
            var checkState = level.getBlockState(checkPos);
            if (checkState.is(ModTags.SPRING_GEYSER_SOURCE)) {
                return true;
            }
            if (!checkState.is(ModBlocks.SPRING_WATER.get()) && !checkState.getFluidState().is(ModTags.SPRING_WATER)) {
                return false;
            }
            checkPos.move(Direction.DOWN);
        }
        return false;
    }

    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        level.scheduleTick(pos, this, 2);
        level.scheduleTick(pos.above(), this, 4);
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
    }

    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        level.scheduleTick(pos, this, 2);
        level.scheduleTick(pos.above(), this, 4);
        return state;
    }
}