package com.wjsams.portablemegachest.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.block.MegaShulkerBoxBlock;
import com.wjsams.portablemegachest.component.MegaContents;
import com.wjsams.portablemegachest.inventory.NeoForgeInventories;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.component.MegaShulkerMods;
import com.wjsams.portablemegachest.config.ModConfig;
import com.wjsams.portablemegachest.menu.HeldMegaShulkerHost;
import com.wjsams.portablemegachest.menu.MegaChestMenu;
import com.wjsams.portablemegachest.util.InventoryBookOrder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import org.jspecify.annotations.Nullable;

/**
 * Portable Mega Shulker Box: contents on the item, open from hotbar, optional vacuum/nesting.
 */
public class MegaShulkerBoxItem extends BlockItem {
    public static final float VACUUM_RADIUS = 5.0F;
    public static final int VACUUM_MAX_PER_TICK = 8;

    public MegaShulkerBoxItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean canBeHurtBy(ItemStack stack, DamageSource source) {
        return false;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return modsFrom(stack).hasAny() || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(
            ItemStack stack, Item.TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        MegaShulkerMods mods = modsFrom(stack);
        if (mods.vacuum()) {
            String key = mods.vacuumEnabled()
                    ? "item.portablemegachest.mega_shulker_box.tooltip.vacuum"
                    : "item.portablemegachest.mega_shulker_box.tooltip.vacuum.disabled";
            tooltip.accept(Component.translatable(key)
                    .withStyle(mods.vacuumEnabled() ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
        if (mods.nesting()) {
            String key = mods.nestingEnabled()
                    ? "item.portablemegachest.mega_shulker_box.tooltip.nesting"
                    : "item.portablemegachest.mega_shulker_box.tooltip.nesting.disabled";
            tooltip.accept(Component.translatable(key)
                    .withStyle(mods.nestingEnabled() ? ChatFormatting.GRAY : ChatFormatting.DARK_GRAY));
        }
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable(translationKey(tierFromStack(stack)));
    }

    public static String translationKey(MegaChestTier tier) {
        return "block.portablemegachest.mega_shulker_box." + tier.getSerializedName();
    }

    public static MegaChestTier tierFromStack(ItemStack stack) {
        BlockItemStateProperties props = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY);
        MegaChestTier tier = props.get(MegaShulkerBoxBlock.TIER);
        return tier != null ? tier : MegaChestTier.GOLD;
    }

    public static BlockItemStateProperties stateFor(MegaChestTier tier) {
        return BlockItemStateProperties.EMPTY.with(MegaShulkerBoxBlock.TIER, tier);
    }

    public static MegaShulkerMods modsFrom(ItemStack stack) {
        return stack.getOrDefault(ModRegistries.MEGA_SHULKER_MODS.get(), MegaShulkerMods.NONE);
    }

    /** Place only while sneaking; otherwise open held inventory. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player != null && !player.isShiftKeyDown()) {
            return openHeld(player, context.getHand());
        }
        return super.useOn(context);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return openHeld(player, hand);
    }

    private static InteractionResult openHeld(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(stack.getItem() instanceof MegaShulkerBoxItem)) {
            return InteractionResult.PASS;
        }
        MegaLock lock = stack.getOrDefault(ModRegistries.MEGA_LOCK.get(), MegaLock.EMPTY);
        if (lock.locked() && lock.hasPasscode()) {
            if (player instanceof ServerPlayer serverPlayer) {
                serverPlayer.sendOverlayMessage(Component.translatable("message.portablemegachest.lock.locked"));
            }
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        int slot = hand == InteractionHand.MAIN_HAND
                ? player.getInventory().getSelectedSlot()
                : Inventory.SLOT_OFFHAND;
        HeldMegaShulkerHost host = new HeldMegaShulkerHost(serverPlayer, slot);
        ItemStacksResourceHandler handler = host.createHandler();
        int slots = handler.size();
        boolean hasPasscode = host.hasPasscode();
        MegaShulkerMods mods = modsFrom(stack);

        serverPlayer.level().playSound(
                null,
                serverPlayer.blockPosition(),
                SoundEvents.SHULKER_BOX_OPEN,
                SoundSource.PLAYERS,
                0.5F,
                serverPlayer.getRandom().nextFloat() * 0.1F + 0.9F);
        serverPlayer.openMenu(new MenuProvider() {
            @Override
            public Component getDisplayName() {
                return stack.getHoverName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inv, Player p) {
                return MegaChestMenu.forHeldShulker(containerId, inv, handler, host);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
                buf.writeBlockPos(serverPlayer.blockPosition());
                buf.writeVarInt(slots);
                buf.writeBoolean(hasPasscode);
                buf.writeBoolean(true); // held
                buf.writeVarInt(slot);
                buf.writeBoolean(mods.vacuum());
                buf.writeBoolean(mods.nesting());
                buf.writeBoolean(mods.vacuumEnabled());
                buf.writeBoolean(mods.nestingEnabled());
            }
        });
        return InteractionResult.SUCCESS;
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (!(owner instanceof ServerPlayer player)) {
            return;
        }
        if (!modsFrom(stack).vacuumActive()) {
            return;
        }
        if (player.containerMenu != player.inventoryMenu) {
            return; // skip while any GUI is open
        }
        // One vacuum pass per tick, driven by the first active vacuum PMSB in book order.
        if (!isLeadingVacuumDriver(player.getInventory(), stack)) {
            return;
        }
        vacuumNearby(player);
    }

    /**
     * True when {@code stack} is the earliest active vacuum PMSB in main inventory → hotbar
     * book order (top-left reading order through the end of the hotbar).
     */
    private static boolean isLeadingVacuumDriver(Inventory inventory, ItemStack stack) {
        for (int slot : InventoryBookOrder.mainThenHotbarShared()) {
            ItemStack candidate = inventory.getItem(slot);
            if (!(candidate.getItem() instanceof MegaShulkerBoxItem)) {
                continue;
            }
            if (!modsFrom(candidate).vacuumActive()) {
                continue;
            }
            return candidate == stack;
        }
        return false;
    }

    /**
     * Pull nearby item entities into vacuum PMSBs in inventory book order: fill the first that
     * can accept each leftover, then the next, and so on. Shared max entities/tick.
     */
    private static void vacuumNearby(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        List<VacuumTarget> targets = new ArrayList<>();
        for (int slot : InventoryBookOrder.mainThenHotbarShared()) {
            ItemStack shulker = inventory.getItem(slot);
            if (!(shulker.getItem() instanceof MegaShulkerBoxItem)) {
                continue;
            }
            if (!modsFrom(shulker).vacuumActive()) {
                continue;
            }
            targets.add(new VacuumTarget(shulker, createVacuumHandler(shulker)));
        }
        if (targets.isEmpty()) {
            return;
        }

        AABB box = player.getBoundingBox().inflate(VACUUM_RADIUS);
        List<ItemEntity> entities = player.level().getEntitiesOfClass(
                ItemEntity.class, box, e -> e.isAlive() && !e.hasPickUpDelay());
        int absorbed = 0;
        for (ItemEntity entity : entities) {
            if (absorbed >= VACUUM_MAX_PER_TICK) {
                break;
            }
            ItemStack dropped = entity.getItem();
            if (dropped.isEmpty()) {
                continue;
            }
            ItemStack remaining = dropped;
            boolean tookAny = false;
            for (VacuumTarget target : targets) {
                if (remaining.isEmpty()) {
                    break;
                }
                ItemStack leftover = insert(target.handler, remaining);
                if (leftover.getCount() < remaining.getCount()) {
                    target.changed = true;
                    tookAny = true;
                    remaining = leftover;
                }
            }
            if (!tookAny) {
                continue;
            }
            absorbed++;
            if (remaining.isEmpty()) {
                entity.discard();
            } else {
                entity.setItem(remaining);
            }
        }
        for (VacuumTarget target : targets) {
            if (target.changed) {
                target.shulker.set(ModRegistries.MEGA_CONTENTS.get(), NeoForgeInventories.fromHandler(target.handler));
            }
        }
    }

    private static ItemStacksResourceHandler createVacuumHandler(ItemStack shulker) {
        MegaContents contents = shulker.getOrDefault(ModRegistries.MEGA_CONTENTS.get(), MegaContents.EMPTY);
        MegaChestTier tier = tierFromStack(shulker);
        int slots = contents.size() > 0 ? contents.size() : ModConfig.slotsFor(tier);
        ItemStacksResourceHandler handler = new ItemStacksResourceHandler(slots) {
            @Override
            public boolean isValid(int index, ItemResource resource) {
                if (resource.isEmpty()) {
                    return true;
                }
                if (resource.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                        || resource.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                        || resource.is(ModRegistries.MEGA_WRENCH_ITEM.get())) {
                    return false;
                }
                if (resource.is(ModRegistries.MEGA_CHEST_ITEM.get())) {
                    return modsFrom(shulker).nestingActive();
                }
                return true;
            }
        };
        if (contents.size() > 0) {
            NeoForgeInventories.applyTo(contents, handler);
        }
        return handler;
    }

    private static final class VacuumTarget {
        final ItemStack shulker;
        final ItemStacksResourceHandler handler;
        boolean changed;

        VacuumTarget(ItemStack shulker, ItemStacksResourceHandler handler) {
            this.shulker = shulker;
            this.handler = handler;
        }
    }

    private static ItemStack insert(ItemStacksResourceHandler handler, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < handler.size() && !remaining.isEmpty(); i++) {
                ItemStack existing = ItemUtil.getStack(handler, i);
                if (pass == 0) {
                    if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, remaining)) {
                        continue;
                    }
                } else if (!existing.isEmpty()) {
                    continue;
                }
                if (!handler.isValid(i, ItemResource.of(remaining))) {
                    continue;
                }
                int max = Math.min(remaining.getMaxStackSize(),
                        (int) handler.getCapacityAsLong(i, ItemResource.of(remaining)));
                int canPlace = max - existing.getCount();
                if (canPlace <= 0) {
                    continue;
                }
                int move = Math.min(canPlace, remaining.getCount());
                ItemStack placed = existing.isEmpty()
                        ? remaining.copyWithCount(move)
                        : existing.copyWithCount(existing.getCount() + move);
                handler.set(i, ItemResource.of(placed), placed.getCount());
                remaining.shrink(move);
            }
        }
        return remaining;
    }
}
