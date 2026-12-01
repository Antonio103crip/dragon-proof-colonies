package com.dragonproofcolonies.trophy;

import java.util.UUID;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Holds the real trophy item and the id of the display entity showing it. */
public class TrophyBlockEntity extends BlockEntity {
    private ItemStack trophy = ItemStack.EMPTY;
    private UUID display;

    public TrophyBlockEntity(BlockPos pos, BlockState state) {
        super(TrophyContent.TROPHY_BE.get(), pos, state);
    }

    public boolean hasTrophy() {
        return !trophy.isEmpty();
    }

    public ItemStack trophy() {
        return trophy;
    }

    /** The side the trophy appears on: the plaque's front for a skull, the top for an egg. */
    Direction displayFace() {
        TrophyBlock block = (TrophyBlock) getBlockState().getBlock();
        return block.kind() == TrophyBlock.Kind.MOUNT ? getBlockState().getValue(TrophyBlock.FACING) : Direction.UP;
    }

    /**
     * Puts up the trophy the player holds. Ice and Fire's own item logic places the
     * skull or egg entity (with the right type, colour, size), and takes the item.
     */
    public void putUp(Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server) || hasTrophy()) {
            return;
        }
        ItemStack held = player.getItemInHand(hand);
        ItemStack stored = held.copyWithCount(1);
        int countBefore = held.getCount();
        Direction face = displayFace();
        BlockPos spot = worldPosition.relative(face);
        Vec3 hitVec = Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(face.getNormal()).scale(0.5));
        BlockHitResult hit = new BlockHitResult(hitVec, face, worldPosition, false);

        AABB area = new AABB(spot).inflate(0.5);
        java.util.Set<UUID> before = new java.util.HashSet<>();
        server.getEntities((Entity) null, area, Trophies::isDisplayType).forEach(e -> before.add(e.getUUID()));

        held.getItem().useOn(new UseOnContext(player, hand, hit));

        Entity shown = server.getEntities((Entity) null, area, e -> Trophies.isDisplayType(e) && !before.contains(e.getUUID()))
                .stream().findFirst().orElse(null);
        if (shown == null) {
            // Nothing appeared (e.g. a skull item without its size data). If the item was
            // still taken, give it back so nothing is lost.
            ItemStack now = player.getItemInHand(hand);
            boolean taken = now.isEmpty() || !ItemStack.isSameItemSameComponents(now, stored) || now.getCount() < countBefore;
            if (taken) {
                if (!player.getInventory().add(stored.copy())) {
                    player.drop(stored.copy(), false);
                }
            }
            return;
        }
        Trophies.markAsDisplay(shown, worldPosition);
        trophy = stored;
        display = shown.getUUID();
        setChanged();
    }

    /** Takes the trophy down and hands the real item back. */
    public void takeDown(Player player) {
        if (!hasTrophy()) {
            return;
        }
        removeDisplay();
        ItemStack back = trophy;
        trophy = ItemStack.EMPTY;
        display = null;
        setChanged();
        if (!player.getInventory().add(back)) {
            player.drop(back, false);
        }
    }

    /** Block is being removed: drop the trophy item, remove the display. */
    void dropTrophy() {
        if (!hasTrophy() || level == null) {
            return;
        }
        removeDisplay();
        Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5, trophy);
        trophy = ItemStack.EMPTY;
        display = null;
    }

    private void removeDisplay() {
        if (display != null && level instanceof ServerLevel server) {
            Entity e = server.getEntity(display);
            if (e != null) {
                e.discard();
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (hasTrophy()) {
            tag.put("Trophy", trophy.save(registries));
        }
        if (display != null) {
            tag.putUUID("Display", display);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        trophy = tag.contains("Trophy") ? ItemStack.parseOptional(registries, tag.getCompound("Trophy")) : ItemStack.EMPTY;
        display = tag.hasUUID("Display") ? tag.getUUID("Display") : null;
    }
}
