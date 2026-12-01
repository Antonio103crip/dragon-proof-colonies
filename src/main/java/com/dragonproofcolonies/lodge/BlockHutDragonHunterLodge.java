package com.dragonproofcolonies.lodge;

import com.dragonproofcolonies.DragonProofColonies;
import com.minecolonies.api.blocks.AbstractBlockHut;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import net.minecraft.resources.ResourceLocation;

public class BlockHutDragonHunterLodge extends AbstractBlockHut<BlockHutDragonHunterLodge> {
    public static final String HUT_NAME = "blockhutdragonhunterlodge";

    @Override
    public String getHutName() {
        return HUT_NAME;
    }

    @Override
    public BuildingEntry getBuildingEntry() {
        return LodgeContent.LODGE_BUILDING.get();
    }

    /** MineColonies puts hut blocks in its own namespace by default; this one lives in ours. */
    @Override
    public ResourceLocation getRegistryName() {
        return ResourceLocation.fromNamespaceAndPath(DragonProofColonies.MOD_ID, HUT_NAME);
    }
}
