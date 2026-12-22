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
 * A network member that lights up while it's working.
 */
public abstract class TileLitNetworkMember extends TileNetworkMember implements ITickingTile {

    // Long enough for the light to be seen after a short pulse.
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
     * Tracks the redstone signal of the block.
     *
     * @return true if this is the start of a pulse.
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