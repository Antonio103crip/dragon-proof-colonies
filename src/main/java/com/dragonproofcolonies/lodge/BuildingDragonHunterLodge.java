package com.dragonproofcolonies.lodge;

import com.ldtteam.blockui.views.BOWindow;
import com.minecolonies.api.colony.IColony;
import com.minecolonies.api.colony.IColonyView;
import com.minecolonies.core.client.gui.WindowHutMinPlaceholder;
import com.minecolonies.core.colony.buildings.AbstractBuilding;
import com.minecolonies.core.colony.buildings.views.AbstractBuildingView;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.NotNull;

/**
 * Dragon hunter's lodge. Has no worker; while it stands (level 1+), wild dragons
 * that come near the colony lose interest and fly off. See {@link com.dragonproofcolonies.DragonRepeller}.
 */
public class BuildingDragonHunterLodge extends AbstractBuilding {
    public static final String SCHEMATIC_NAME = "dragonhunterlodge";
    public static final int MAX_LEVEL = 5;

    public BuildingDragonHunterLodge(@NotNull final IColony colony, final BlockPos pos) {
        super(colony, pos);
    }

    @NotNull
    @Override
    public String getSchematicName() {
        return SCHEMATIC_NAME;
    }

    @Override
    public int getMaxBuildingLevel() {
        return MAX_LEVEL;
    }

    public static class View extends AbstractBuildingView {
        public View(final IColonyView colony, final BlockPos pos) {
            super(colony, pos);
        }

        @NotNull
        @Override
        public BOWindow getWindow() {
            return new WindowHutMinPlaceholder<>(this);
        }
    }
}
