package com.tridevmc.teckle.common.tile;

import com.mojang.authlib.GameProfile;
import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.container.ContainerPlacer;
import com.tridevmc.teckle.common.helper.ItemHandlers;
import com.tridevmc.teckle.common.tile.inv.AdvancedItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;

public class TilePlacer extends BlockEntity implements MenuProvider {

    private static final GameProfile PROFILE = new GameProfile(UUIDUtil.createOfflinePlayerUUID("[Teckle]"), "[Teckle]");

    private final AdvancedItemStackHandler stackHandler = new AdvancedItemStackHandler(9)
            .withChangeListener(slot -> setChanged());

    public TilePlacer(BlockPos pos, BlockState state) {
        super(TeckleObjects.tilePlacer.get(), pos, state);
    }

    public AdvancedItemStackHandler getStackHandler() {
        return stackHandler;
    }

    public Direction getFront() {
        return getBlockState().getValue(BlockStateProperties.FACING).getOpposite();
    }

    public void useItems() {
        var player = createPlayer((ServerLevel) level);
        for (var slot = 0; slot < stackHandler.getSlots() && !isRemoved(); slot++) {
            if (!stackHandler.getStackInSlot(slot).isEmpty() && useSlot(player, slot))
                return;
        }
    }

    private FakePlayer createPlayer(ServerLevel level) {
        var player = new FakePlayer(level, PROFILE);
        // Stops it from reaching past the block in front.
        player.getAttribute(Attributes.BLOCK_INTERACTION_RANGE).setBaseValue(0.98D);
        return player;
    }

    private boolean useSlot(FakePlayer player, int slot) {
        // Take the item out while it's in use, using it could change what's in here.
        player.setItemInHand(InteractionHand.MAIN_HAND, stackHandler.getStackInSlot(slot).copy());
        stackHandler.setStackInSlot(slot, ItemStack.EMPTY);

        var target = worldPosition.relative(getFront());
        var used = useOnBlocks(player, target) || useInAir(player, target) || useOnEntities(player, target);
        player.stopUsingItem();
        player.stopRiding();
        returnItems(player, slot);
        return used;
    }

    private boolean useOnBlocks(FakePlayer player, BlockPos target) {
        look(player, Vec3.atCenterOf(worldPosition).relative(getFront(), 0.51D), getFront());
        return useOnBlock(player, target, getFront().getOpposite())
                || !(player.getMainHandItem().getItem() instanceof BlockItem) && useOnBlock(player, target.below(), Direction.UP);
    }

    private boolean useOnBlock(FakePlayer player, BlockPos pos, Direction face) {
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).relative(face, 0.5D), face, pos, false);
        if (CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit).isCanceled())
            return false;

        return level.getBlockState(pos).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND, hit).consumesAction()
                || player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction();
    }

    private boolean useInAir(FakePlayer player, BlockPos target) {
        if (useHeldItem(player))
            return true;
        if (!level.isEmptyBlock(target))
            return false;

        // Nothing in front, try the block underneath.
        look(player, Vec3.atCenterOf(target), Direction.DOWN);
        return useHeldItem(player);
    }

    private boolean useHeldItem(FakePlayer player) {
        var before = player.getMainHandItem().copy();
        player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND);
        return !ItemStack.matches(before, player.getMainHandItem());
    }

    private boolean useOnEntities(FakePlayer player, BlockPos target) {
        return level.getEntities(player, new AABB(target), Entity::isPickable).stream()
                .anyMatch(entity -> player.interactOn(entity, InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction());
    }

    private static void look(FakePlayer player, Vec3 eyes, Direction direction) {
        var pitch = -90F * direction.getStepY();
        player.snapTo(eyes.x, eyes.y - player.getEyeHeight(), eyes.z, direction.getAxis().isVertical() ? 0 : direction.toYRot(), pitch);
        player.setYHeadRot(player.getYRot());
    }

    private void returnItems(FakePlayer player, int slot) {
        if (!isRemoved())
            player.setItemInHand(InteractionHand.MAIN_HAND, stackHandler.insertItem(slot, player.getMainHandItem(), false));

        var inventory = player.getInventory();
        for (var i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.removeItemNoUpdate(i);
            if (!isRemoved())
                stack = ItemHandlers.insert(stackHandler, stack, false);
            if (!stack.isEmpty())
                Block.popResource(level, worldPosition, stack);
        }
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
        return new ContainerPlacer(containerId, inventory, this);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        stackHandler.stream().filter(stack -> !stack.isEmpty()).forEach(stack -> Block.popResource(level, pos, stack.copy()));
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        stackHandler.deserialize(input.childOrEmpty("stacks"));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        stackHandler.serialize(output.child("stacks"));
    }
}
