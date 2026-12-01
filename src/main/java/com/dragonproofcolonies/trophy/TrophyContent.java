package com.dragonproofcolonies.trophy;

import com.dragonproofcolonies.DragonProofColonies;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TrophyContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DragonProofColonies.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DragonProofColonies.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DragonProofColonies.MOD_ID);

    public static final DeferredBlock<TrophyBlock> TROPHY_MOUNT = BLOCKS.register("trophy_mount",
            () -> new TrophyBlock(TrophyBlock.Kind.MOUNT, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).sound(SoundType.WOOD)));
    public static final DeferredBlock<TrophyBlock> TROPHY_PEDESTAL = BLOCKS.register("trophy_pedestal",
            () -> new TrophyBlock(TrophyBlock.Kind.PEDESTAL, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE).strength(3.0F, 6.0F).sound(SoundType.POLISHED_DEEPSLATE)
                    .requiresCorrectToolForDrops().noOcclusion()));

    public static final DeferredItem<BlockItem> TROPHY_MOUNT_ITEM = ITEMS.registerSimpleBlockItem(TROPHY_MOUNT);
    public static final DeferredItem<BlockItem> TROPHY_PEDESTAL_ITEM = ITEMS.registerSimpleBlockItem(TROPHY_PEDESTAL);

    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TrophyBlockEntity>> TROPHY_BE =
            BLOCK_ENTITIES.register("trophy", () -> BlockEntityType.Builder
                    .of(TrophyBlockEntity::new, TROPHY_MOUNT.get(), TROPHY_PEDESTAL.get()).build(null));

    private TrophyContent() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener(TrophyContent::onCreativeTab);
        Trophies.register();
    }

    private static void onCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.FUNCTIONAL_BLOCKS)) {
            event.accept(TROPHY_MOUNT_ITEM.get());
            event.accept(TROPHY_PEDESTAL_ITEM.get());
        }
    }
}
