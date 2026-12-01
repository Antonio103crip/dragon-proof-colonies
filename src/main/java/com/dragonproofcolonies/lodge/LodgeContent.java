package com.dragonproofcolonies.lodge;

import com.dragonproofcolonies.DragonProofColonies;
import com.minecolonies.api.colony.buildings.registry.BuildingEntry;
import com.minecolonies.apiimp.CommonMinecoloniesAPIImpl;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Registers the dragon hunter's lodge: hut block, its item, and the MineColonies building entry. */
public final class LodgeContent {
    public static final ResourceLocation LODGE_ID =
            ResourceLocation.fromNamespaceAndPath(DragonProofColonies.MOD_ID, BuildingDragonHunterLodge.SCHEMATIC_NAME);

    private static final DeferredRegister<BuildingEntry> BUILDINGS =
            DeferredRegister.create(CommonMinecoloniesAPIImpl.BUILDINGS, DragonProofColonies.MOD_ID);

    public static BlockHutDragonHunterLodge lodgeBlock;

    public static final DeferredHolder<BuildingEntry, BuildingEntry> LODGE_BUILDING =
            BUILDINGS.register(BuildingDragonHunterLodge.SCHEMATIC_NAME, () -> new BuildingEntry.Builder()
                    .setBuildingBlock(lodgeBlock)
                    .setBuildingProducer(BuildingDragonHunterLodge::new)
                    .setBuildingViewProducer(() -> BuildingDragonHunterLodge.View::new)
                    .setRegistryName(LODGE_ID)
                    .createBuildingEntry());

    private static final ResourceKey<net.minecraft.world.level.block.entity.BlockEntityType<?>> COLONY_BUILDING_BE =
            ResourceKey.create(Registries.BLOCK_ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecolonies", "colonybuilding"));

    private LodgeContent() {
    }

    public static void register(IEventBus modBus) {
        BUILDINGS.register(modBus);
        modBus.addListener(LodgeContent::onRegister);
        modBus.addListener(LodgeContent::onBlockEntityValidBlocks);
        modBus.addListener(LodgeContent::onCreativeTab);
    }

    private static void onRegister(RegisterEvent event) {
        // Same pattern MineColonies uses for its own huts.
        if (event.getRegistryKey().equals(Registries.BLOCK)) {
            lodgeBlock = new BlockHutDragonHunterLodge();
            lodgeBlock.registerBlock(event.getRegistry(Registries.BLOCK));
        } else if (event.getRegistryKey().equals(Registries.ITEM)) {
            lodgeBlock.registerBlockItem(event.getRegistry(Registries.ITEM), new Item.Properties());
        }
    }

    /** MineColonies' hut block entity only accepts its own huts; add ours. */
    private static void onBlockEntityValidBlocks(BlockEntityTypeAddBlocksEvent event) {
        event.modify(COLONY_BUILDING_BE, lodgeBlock);
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        ResourceKey<net.minecraft.world.item.CreativeModeTab> key = event.getTabKey();
        if (key.location().equals(ResourceLocation.fromNamespaceAndPath("minecolonies", "mchuts"))
                || key.equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(lodgeBlock);
        }
    }
}
