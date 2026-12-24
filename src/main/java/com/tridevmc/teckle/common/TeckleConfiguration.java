package com.tridevmc.teckle.common;

import com.tridevmc.compound.config.ConfigType;
import com.tridevmc.compound.config.ConfigValue;
import net.neoforged.fml.config.ModConfig;

@ConfigType(ModConfig.Type.LOCAL)
public class TeckleConfiguration {

    @ConfigValue(comment = "Ticks between pushes of the transposer.")
    public int transposerCooldown = 3;

    @ConfigValue(comment = "Ticks between pushes of the filter.")
    public int filterCooldown = 5;

    @ConfigValue(comment = "Ticks between pulls of the sorting machine.")
    public int sortingMachineCooldown = 5;

    @ConfigValue(comment = "Ticks between pulls of the retriever.")
    public int retrieverCooldown = 5;

    @ConfigValue(comment = "Ticks between crafts of the fabricator.")
    public int fabricatorCooldown = 5;

    @ConfigValue(comment = "Ticks between breaks of the breaker.")
    public int breakerCooldown = 6;

    @ConfigValue(comment = "Determines if the alloy furnace will import all available furnace recipes.")
    public boolean importFurnaceRecipes = true;

    @ConfigValue(comment = "Determines the amount of ticks that pass between cleaning a network database.")
    public int databaseCleaningCooldown = 160;

    @ConfigValue(comment = "Determines if tubes can load the chunks of the inventories they send to and pull from.")
    public boolean loadTargetChunks = true;

    @ConfigValue(comment = "Disables the warning about missing tin, silver or copper ingots.")
    public boolean skipOreChecks = false;
}