package com.tridevmc.teckle.common.container;

import com.tridevmc.teckle.common.TeckleObjects;
import com.tridevmc.teckle.common.tile.retriever.TileRetriever;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;

import javax.annotation.Nullable;
import java.util.function.IntSupplier;

public class ContainerRetriever extends TeckleMenu<TileRetriever> {

    private final IntSupplier colour, selectorPosition, useSelector, matchCount;

    public ContainerRetriever(int containerId, Inventory inventory, TileRetriever tile) {
        super(TeckleObjects.menuRetriever.get(), containerId, inventory, tile);

        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 3; ++j) {
                addHandlerSlot(tile.getFilterData().getHandler(), j + i * 3, 62 + j * 18, 17 + i * 18);
            }
        }

        addPlayerSlots(inventory, 84);

        this.colour = sync(() -> tile.getColour() == null ? -1 : tile.getColour().getId());
        this.selectorPosition = sync(tile::getSelectorPosition);
        this.useSelector = sync(() -> tile.useSelector() ? 1 : 0);
        this.matchCount = sync(() -> tile.matchCount() ? 1 : 0);
    }

    @Nullable
    public DyeColor getColour() {
        return colour.getAsInt() < 0 ? null : DyeColor.byId(colour.getAsInt());
    }

    public int getSelectorPosition() {
        return selectorPosition.getAsInt();
    }

    public boolean useSelector() {
        return useSelector.getAsInt() == 1;
    }

    public boolean matchCount() {
        return matchCount.getAsInt() == 1;
    }

    @Override
    public boolean stillValid(Player player) {
        return tile.isUsableByPlayer(player);
    }
}