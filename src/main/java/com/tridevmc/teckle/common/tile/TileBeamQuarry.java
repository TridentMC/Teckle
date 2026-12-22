package com.tridevmc.teckle.common.tile;

import com.tridevmc.teckle.common.tile.base.ITickingTile;
import com.tridevmc.teckle.api.capabilities.IWorldNetworkAssistant;
import com.tridevmc.teckle.api.capabilities.WorldNetworkTile;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.block.BlockBeamQuarry;
import com.tridevmc.teckle.common.container.ContainerBeamQuarry;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.base.TileNetworkMember;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import com.tridevmc.teckle.common.tile.inv.pool.AdvancedStackHandlerEntry;
import com.tridevmc.teckle.common.tile.networktiles.NetworkTileBeamQuarry;
import com.tridevmc.teckle.common.worldnetwork.common.node.WorldNetworkEntryPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nullable;
import java.util.*;

public class TileBeamQuarry extends TileNetworkMember implements MenuProvider, ITickingTile {

    public static final int ENERGY_CAPACITY = 256000;
    public static final int ENERGY_PER_BLOCK = 100;

    public static final TicketController TICKETS = new TicketController(Identifier.fromNamespaceAndPath("teckle", "beamquarry"));

    private BlockPos min, max, cursor;

    public int left, right, forward;

    // Positions of the stairs to build down into the quarry, the boolean is true once placed.
    private final List<StairPosition> stairPositions = new ArrayList<>();

    private AdvancedStackHandlerEntry bufferData, junkSupply;
    private UUID bufferID, junkSupplyID;

    private NetworkTileBeamQuarry leftNetworkTile, rightNetworkTile, topNetworkTile;

    public final AdvancedItemStackHandler junkTypes = new AdvancedItemStackHandler(6)
            .withInsertCheck((slot, stack) -> stack.getItem() instanceof BlockItem)
            .withSlotLimit(slot -> 1)
            .withChangeListener(slot -> setChanged());

    private final SimpleEnergyHandler energyStorage = new SimpleEnergyHandler(ENERGY_CAPACITY, Integer.MAX_VALUE, 0) {
        @Override
        protected void onEnergyChanged(int previousAmount) {
            setChanged();
        }
    };

    public TileBeamQuarry(BlockPos pos, BlockState state) {
        super(TeckleObjects.tileBeamQuarry.get(), pos, state);
        this.min = pos;
        this.max = pos;
        this.cursor = pos;
    }

    public AdvancedStackHandlerEntry getBufferData() {
        if (bufferData == null) {
            bufferData = getPoolEntry(bufferID, 25);
            bufferID = bufferData.getId();
        }
        return bufferData;
    }

    public AdvancedStackHandlerEntry getJunkSupply() {
        if (junkSupply == null) {
            junkSupply = getPoolEntry(junkSupplyID, 12);
            junkSupplyID = junkSupply.getId();
        }
        return junkSupply;
    }

    public EnergyHandler getEnergyStorage() {
        return energyStorage;
    }

    public int getEnergyStored() {
        return energyStorage.getAmountAsInt();
    }

    public Direction getFacing() {
        return getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
    }

    private Direction getLeftFace() {
        return getFacing().getOpposite().getCounterClockWise();
    }

    private Direction getRightFace() {
        return getFacing().getOpposite().getClockWise();
    }

    public NetworkTileBeamQuarry getLeftNetworkTile() {
        if (leftNetworkTile == null && level != null)
            leftNetworkTile = fill(new NetworkTileBeamQuarry(level, worldPosition, getLeftFace()));
        return leftNetworkTile;
    }

    public NetworkTileBeamQuarry getRightNetworkTile() {
        if (rightNetworkTile == null && level != null)
            rightNetworkTile = fill(new NetworkTileBeamQuarry(level, worldPosition, getRightFace()));
        return rightNetworkTile;
    }

    public NetworkTileBeamQuarry getTopNetworkTile() {
        if (topNetworkTile == null && level != null)
            topNetworkTile = fill(new NetworkTileBeamQuarry(level, worldPosition, Direction.UP));
        return topNetworkTile;
    }

    private NetworkTileBeamQuarry fill(NetworkTileBeamQuarry tile) {
        tile.bufferData = getBufferData();
        tile.junkSupply = getJunkSupply();
        return tile;
    }

    @Override
    protected List<WorldNetworkTile> getNetworkTiles() {
        return List.of(getLeftNetworkTile(), getRightNetworkTile(), getTopNetworkTile());
    }

    @Override
    protected boolean adoptNetworkTile(WorldNetworkTile tile) {
        if (!(tile instanceof NetworkTileBeamQuarry quarryTile))
            return false;

        if (tile.getCapabilityFace() == Direction.UP) {
            topNetworkTile = fill(quarryTile);
        } else if (tile.getCapabilityFace() == getRightFace()) {
            rightNetworkTile = fill(quarryTile);
        } else if (tile.getCapabilityFace() == getLeftFace()) {
            leftNetworkTile = fill(quarryTile);
        } else {
            return false;
        }
        return true;
    }

    @Override
    @Nullable
    public WorldNetworkTile getNetworkTile(@Nullable Direction side) {
        if (side == null)
            return null;
        if (side == Direction.UP)
            return getTopNetworkTile();
        if (side == getRightFace())
            return getRightNetworkTile();
        if (side == getLeftFace())
            return getLeftNetworkTile();
        return null;
    }

    @Nullable
    public ResourceHandler<ItemResource> getItemHandler(@Nullable Direction side) {
        if (side == Direction.UP)
            return getJunkSupply().getHandler();
        if (side != null && side.getAxis() == getFacing().getClockWise().getAxis())
            return getBufferData().getHandler();
        return null;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel) {
            generateStairPositions();
            if (isActive())
                setChunksForced(true);
        }
    }

    @Override
    public void tick() {
        if (!(level instanceof ServerLevel serverLevel)) {
            showBounds();
            return;
        }

        if (!isActive() || min.equals(max))
            return;

        if (cursor.equals(worldPosition)) {
            cursor = min;
        }

        // Check the current cursor position for validity.
        if (!isStateValid(cursor, serverLevel.getBlockState(cursor))) {
            adjustCursor(serverLevel);
        }

        // Mine the current cursor position.
        BlockState cursorState = serverLevel.getBlockState(cursor);
        if (isStateValid(cursor, cursorState) && getEnergyStored() >= ENERGY_PER_BLOCK) {
            energyStorage.set(getEnergyStored() - ENERGY_PER_BLOCK);

            if (cursorState.getBlock() instanceof LiquidBlock) {
                placeJunk(serverLevel, cursor);
                return;
            }

            serverLevel.destroyBlock(cursor, true);
            collectDrops(serverLevel);
        }
    }

    private void collectDrops(ServerLevel level) {
        AABB dropBox = new AABB(cursor).inflate(0.75D);
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, dropBox)) {
            ItemStack stack = entity.getItem().copy();
            entity.discard();

            ItemStack finalStack = stack;
            if (junkTypes.stream().anyMatch(junk -> ItemStack.isSameItemSameComponents(junk, finalStack))) {
                stack = getJunkSupply().getHandler().insertItem(stack, false);
            }
            stack = tryPush(stack);
            stack = ItemHandlers.insert(getBufferData().getHandler(), stack, false);
            if (!stack.isEmpty())
                Block.popResource(level, worldPosition.above(), stack);
        }
    }

    /**
     * Replaces the block at the given position with a block from the junk supply.
     *
     * @return true if there was anything to place.
     */
    private boolean placeJunk(ServerLevel level, BlockPos pos) {
        AdvancedItemStackHandler supply = getJunkSupply().getHandler();
        for (int slot = 0; slot < supply.getSlots(); slot++) {
            if (supply.getStackInSlot(slot).getItem() instanceof BlockItem blockItem) {
                level.setBlockAndUpdate(pos, blockItem.getBlock().defaultBlockState());
                supply.extractItem(slot, 1, false);
                return true;
            }
        }
        return false;
    }

    private void adjustCursor(ServerLevel level) {
        int startX = Math.abs(cursor.getX() - min.getX());
        int startZ = Math.abs(cursor.getZ() - min.getZ());
        BlockPos difference = max.subtract(min);
        boolean negativeX = difference.getX() < 0;
        boolean negativeZ = difference.getZ() < 0;

        for (int y = cursor.getY(); y > level.getMinY(); y--) {
            for (int x = startX; x <= Math.abs(difference.getX()); x++) {
                for (int z = startZ; z <= Math.abs(difference.getZ()); z++) {
                    cursor = new BlockPos(min.getX() + (negativeX ? -x : x), y, min.getZ() + (negativeZ ? -z : z));
                    if (isStateValid(cursor, level.getBlockState(cursor)))
                        return;
                }
                startZ = 0;
            }
            startX = 0;

            if (!getJunkSupply().getHandler().stream().allMatch(ItemStack::isEmpty)) {
                buildWalls(level, y);
            }
        }

        // Recheck to confirm everything is clear, then deactivate the quarry if it is.
        Set<BlockPos> stairs = new HashSet<>();
        stairPositions.forEach(stair -> stairs.add(stair.pos));
        for (BlockPos p : BlockPos.betweenClosed(min, new BlockPos(max.getX(), worldPosition.getY() + 32, max.getZ()))) {
            if (!stairs.contains(p) && isStateValid(p, level.getBlockState(p))) {
                cursor = p.immutable();
                return;
            }
        }
        setActive(false);
    }

    private void buildWalls(ServerLevel level, int y) {
        // Place stairs
        for (StairPosition stair : stairPositions) {
            if (stair.pos.getY() >= y && !stair.placed) {
                stair.placed = placeJunk(level, stair.pos);
            }
        }

        // Fill any fluids in the walls
        if (y - 1 > level.getMinY()) {
            for (BlockPos borderPos : getBorderPositions(y - 1)) {
                if (level.getBlockState(borderPos).getBlock() instanceof LiquidBlock) {
                    placeJunk(level, borderPos);
                }
            }
        }
    }

    public ItemStack tryPush(ItemStack stack) {
        IWorldNetworkAssistant<ItemStack> networkAssistant = getNetworkAssistant(ItemStack.class);
        for (NetworkTileBeamQuarry tile : new NetworkTileBeamQuarry[]{getLeftNetworkTile(), getRightNetworkTile()}) {
            if (!stack.isEmpty() && tile.getNode() != null) {
                stack = networkAssistant.insertData((WorldNetworkEntryPoint) tile.getNode(),
                        worldPosition.relative(tile.getCapabilityFace()), stack, Map.of(), false, false);
            }
        }
        return stack;
    }

    /**
     * Check if the state given is valid for mining or if the cursor needs to move.
     *
     * @param state the state to check.
     * @return true if the state can be mined, false otherwise.
     */
    public boolean isStateValid(BlockPos pos, BlockState state) {
        return !state.isAir() && state.getDestroySpeed(level, pos) > 0;
    }

    /**
     * @return true if the quarry has been started.
     */
    public boolean isActive() {
        return getBlockState().getValue(BlockBeamQuarry.ACTIVE);
    }

    public void setActive(boolean active) {
        level.setBlockAndUpdate(worldPosition, getBlockState().setValue(BlockBeamQuarry.ACTIVE, active));
        setChunksForced(active);
    }

    private void setChunksForced(boolean forced) {
        if (level instanceof ServerLevel serverLevel && !min.equals(max)) {
            for (ChunkPos chunkPos : chunksInBounds()) {
                TICKETS.forceChunk(serverLevel, worldPosition, chunkPos.x(), chunkPos.z(), forced, false);
            }
        }
    }

    /**
     * Set the bounds to mine within, also updates the cursor.
     *
     * @param min the minimum position mining will be restricted in.
     * @param max the maximum position mining will be restricted in.
     */
    private void setBounds(BlockPos min, BlockPos max) {
        setChunksForced(false);
        this.min = min;
        this.max = max;
        this.cursor = min.above(32);
        setChunksForced(isActive());
        generateStairPositions();
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    /**
     * Checks if the given position is within the bounds of the quarry.
     *
     * @param pos the position to check.
     * @return true if the position is within the bounds, false otherwise.
     */
    public boolean isPosWithinBounds(BlockPos pos) {
        return pos.getX() >= min.getX() && pos.getX() <= max.getX()
                && pos.getY() >= min.getY() && pos.getY() <= max.getY()
                && pos.getZ() >= min.getZ() && pos.getZ() <= max.getZ();
    }

    private void generateStairPositions() {
        stairPositions.clear();
        BlockPos currentPos = worldPosition.relative(getFacing().getOpposite()).below();
        Direction offsetFace = getFacing().getClockWise();
        int xMin = Math.min(min.getX(), max.getX()), xMax = Math.max(min.getX(), max.getX());
        int zMin = Math.min(min.getZ(), max.getZ()), zMax = Math.max(min.getZ(), max.getZ());

        for (int y = worldPosition.getY() - 1; y > level.getMinY(); y--) {
            stairPositions.add(0, new StairPosition(currentPos));
            offsetFace = turnAtEdge(currentPos, offsetFace, xMin, xMax, zMin, zMax);
            currentPos = currentPos.relative(offsetFace).atY(y);
        }
    }

    private static Direction turnAtEdge(BlockPos pos, Direction face, int xMin, int xMax, int zMin, int zMax) {
        BlockPos offsetPos = pos.relative(face);
        boolean outside = face.getAxis() == Direction.Axis.X
                ? offsetPos.getX() > xMax || offsetPos.getX() < xMin
                : offsetPos.getZ() > zMax || offsetPos.getZ() < zMin;
        return outside ? face.getClockWise() : face;
    }

    private Set<BlockPos> getBorderPositions(int yLevel) {
        int xMin = Math.min(min.getX(), max.getX()) - 1, xMax = Math.max(min.getX(), max.getX()) + 1;
        int zMin = Math.min(min.getZ(), max.getZ()) - 1, zMax = Math.max(min.getZ(), max.getZ()) + 1;

        Set<BlockPos> positions = new HashSet<>();
        for (int x = xMin; x <= xMax; x++) {
            positions.add(new BlockPos(x, yLevel, zMin));
            positions.add(new BlockPos(x, yLevel, zMax));
        }
        for (int z = zMin; z <= zMax; z++) {
            positions.add(new BlockPos(xMin, yLevel, z));
            positions.add(new BlockPos(xMax, yLevel, z));
        }
        return positions;
    }

    public void setDimensions(int left, int right, int forward) {
        Direction direction = getFacing().getOpposite();
        BlockPos basePos = worldPosition.relative(direction);
        BlockPos min = basePos.relative(direction.getCounterClockWise(), left);
        BlockPos max = basePos.relative(direction.getClockWise(), right).relative(direction, forward);

        this.left = left;
        this.right = right;
        this.forward = forward;
        this.setBounds(min, max);
    }

    public List<ChunkPos> chunksInBounds() {
        ChunkPos first = ChunkPos.containing(new BlockPos(Math.min(min.getX(), max.getX()) - 1, 0, Math.min(min.getZ(), max.getZ()) - 1));
        ChunkPos last = ChunkPos.containing(new BlockPos(Math.max(min.getX(), max.getX()) + 1, 0, Math.max(min.getZ(), max.getZ()) + 1));

        List<ChunkPos> chunkPositions = new ArrayList<>();
        for (int x = first.x(); x <= last.x(); x++) {
            for (int z = first.z(); z <= last.z(); z++) {
                chunkPositions.add(new ChunkPos(x, z));
            }
        }
        return chunkPositions;
    }

    /**
     * Shows the border of the quarry area while it's stopped.
     */
    private void showBounds() {
        if (isActive() || min.equals(max) || level.getGameTime() % 3 != 0)
            return;

        for (BlockPos inBox : BlockPos.betweenClosed(min, max)) {
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, inBox);
            level.addAlwaysVisibleParticle(DustParticleOptions.REDSTONE, true,
                    surface.getX() + 0.5, surface.getY(), surface.getZ() + 0.5, 0, 0, 0);
        }
    }

    public BlockPos getCursor() {
        return cursor;
    }

    public BlockPos getMin() {
        return min;
    }

    public BlockPos getMax() {
        return max;
    }

    public boolean isUsableByPlayer(Player player) {
        return level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ContainerBeamQuarry(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        setChunksForced(false);
        junkTypes.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> Block.popResource(level, pos, stack.copy()));
        removePoolEntry(getBufferData());
        removePoolEntry(getJunkSupply());
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.min = input.read("min", BlockPos.CODEC).orElse(worldPosition);
        this.max = input.read("max", BlockPos.CODEC).orElse(worldPosition);
        this.cursor = input.read("cursor", BlockPos.CODEC).orElse(worldPosition);
        this.left = input.getIntOr("left", 0);
        this.right = input.getIntOr("right", 0);
        this.forward = input.getIntOr("forward", 0);
        this.energyStorage.deserialize(input.childOrEmpty("energyStorage"));
        this.junkTypes.deserialize(input.childOrEmpty("junkTypes"));
        this.bufferID = input.read("buffer", UUIDUtil.CODEC).orElse(this.bufferID);
        this.junkSupplyID = input.read("junkSupply", UUIDUtil.CODEC).orElse(this.junkSupplyID);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.store("min", BlockPos.CODEC, min);
        output.store("max", BlockPos.CODEC, max);
        output.store("cursor", BlockPos.CODEC, cursor);
        output.putInt("left", left);
        output.putInt("right", right);
        output.putInt("forward", forward);
        energyStorage.serialize(output.child("energyStorage"));
        junkTypes.serialize(output.child("junkTypes"));
        if (bufferID != null)
            output.store("buffer", UUIDUtil.CODEC, bufferID);
        if (junkSupplyID != null)
            output.store("junkSupply", UUIDUtil.CODEC, junkSupplyID);
    }

    private static final class StairPosition {
        private final BlockPos pos;
        private boolean placed;

        private StairPosition(BlockPos pos) {
            this.pos = pos;
        }
    }
}