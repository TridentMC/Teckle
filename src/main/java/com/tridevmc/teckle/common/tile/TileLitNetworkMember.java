package com.tridevmc.teckle.common.tile;

import com.tridevmc.teckle.common.tile.base.ITickingTile;
import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Network member that lights up when it does something.
 */
public abstract class TileLitNetworkMember extends TileNetworkMember implements ITickingTile {

    // Stay lit long enough to notice.
    private static final int LIT_TICKS = 4;

    private boolean powered;
    private int litTicks;

    protected TileLitNetworkMember(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        if (isLit() && !level.hasNeighborSignal(worldPosition) && --litTicks <= 0) {
            setLit(false);
        }
    }

    /**
     * Update the redstone state of this tile.
     *
     * @return true if it just got powered, false otherwise.
     */
    public boolean updatePower(boolean hasSignal) {
        boolean pulsed = hasSignal && !powered;
        powered = hasSignal;
        setChanged();
        if (hasSignal)
            setTriggered();
        return pulsed;
    }

    public void setTriggered() {
        litTicks = LIT_TICKS;
        setLit(true);
    }

    public boolean isLit() {
        return getBlockState().getValue(BlockStateProperties.LIT);
    }

    public void setLit(boolean lit) {
        BlockState state = level.getBlockState(worldPosition);
        if (state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(BlockStateProperties.LIT, lit), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        powered = input.getBooleanOr("powered", false);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putBoolean("powered", powered);
    }
}