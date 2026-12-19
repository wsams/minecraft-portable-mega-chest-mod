package com.wjsams.portablemegachest.fabric.menu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.wjsams.portablemegachest.fabric.ModRegistries;
import com.wjsams.portablemegachest.fabric.inventory.ContainerMegaInventory;
import com.wjsams.portablemegachest.fabric.network.ConsoleStockPacket;
import com.wjsams.portablemegachest.fabric.network.HandlerConsoleStorage;
import com.wjsams.portablemegachest.fabric.network.MegaChestNetwork;
import com.wjsams.portablemegachest.fabric.network.NetworkInventory;
import com.wjsams.portablemegachest.fabric.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.inventory.MegaInventory;
import com.wjsams.portablemegachest.network.ConsoleStorage;
import com.wjsams.portablemegachest.util.ItemSearch;

import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

public class MegaCraftingConsoleMenu extends AbstractCraftingMenu {
    public static final int COLUMNS = 18;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
    public static final int COUNT_ROW_HEIGHT = 14;
    public static final int NETWORK_SLOT_Y = 18 + COUNT_ROW_HEIGHT;
    public static final int BORDER = 7;
    public static final int GUI_WIDTH = BORDER + COLUMNS * 18 + BORDER + 6;
    public static final int CRAFT_GUI_WIDTH = 176;
    public static final int CRAFT_OFFSET_X = (GUI_WIDTH - CRAFT_GUI_WIDTH) / 2;
    public static final int STORAGE_BOTTOM_CAP = 7;
    public static final int SECTION_GAP = 8;
    public static final int CRAFT_PANEL_Y = NETWORK_SLOT_Y + VISIBLE_ROWS * 18 + STORAGE_BOTTOM_CAP + SECTION_GAP;
    public static final int CRAFT_SLOT_Y = CRAFT_PANEL_Y + 17;
    public static final int RESULT_SLOT_Y = CRAFT_PANEL_Y + 35;
    public static final int PLAYER_INV_Y = CRAFT_PANEL_Y + 84;
    public static final int IMAGE_HEIGHT = PLAYER_INV_Y + 82;

    public static final int RESULT_SLOT = 0;
    public static final int CRAFT_SLOT_START = 1;
    public static final int CRAFT_SLOT_END = 10;
    public static final int NETWORK_SLOT_START = CRAFT_SLOT_END;
    public static final int NETWORK_SLOT_END = NETWORK_SLOT_START + VISIBLE_SLOTS;

    public record OpenData(BlockPos tablePos, boolean isEnder, int memberCount,
                           List<BlockPos> members, List<ItemStack> stock) {
        public static final StreamCodec<ByteBuf, OpenData> STREAM_CODEC = new StreamCodec<>() {
            @Override
            public OpenData decode(ByteBuf buf) {
                BlockPos table = BlockPos.STREAM_CODEC.decode(buf);
                boolean ender = ByteBufCodecs.BOOL.decode(buf);
                if (ender) {
                    int slots = ByteBufCodecs.VAR_INT.decode(buf);
                    return new OpenData(table, true, slots, List.of(), List.of());
                }
                int count = ByteBufCodecs.VAR_INT.decode(buf);
                List<BlockPos> members = new ArrayList<>(count);
                for (int i = 0; i < count; i++) members.add(BlockPos.STREAM_CODEC.decode(buf));
                return new OpenData(table, false, count, members, List.of());
            }

            @Override
            public void encode(ByteBuf buf, OpenData data) {
                BlockPos.STREAM_CODEC.encode(buf, data.tablePos);
                ByteBufCodecs.BOOL.encode(buf, data.isEnder);
                if (data.isEnder) {
                    ByteBufCodecs.VAR_INT.encode(buf, data.memberCount);
                } else {
                    ByteBufCodecs.VAR_INT.encode(buf, data.memberCount);
                    for (BlockPos p : data.members) BlockPos.STREAM_CODEC.encode(buf, p);
                }
            }
        };
    }

    private final ConsoleStorage network;
    private final ContainerLevelAccess access;
    private final Player player;
    private final boolean enderConsole;
    private int scrollRow;
    private String searchQuery = "";
    private int[] viewIndices = new int[0];
    private int viewSize;
    private final ItemStack[] clientView = new ItemStack[VISIBLE_SLOTS];
    private List<ItemStack> clientCraftingStock = List.of();
    private int lastStockRevision = Integer.MIN_VALUE;
    private int filledSlots;
    private int totalCapacity;
    private int chestCount;
    private boolean placingRecipe;

    public MegaCraftingConsoleMenu(int containerId, Inventory playerInv, MegaChestNetwork net) {
        this(containerId, playerInv, new NetworkInventory(net),
                ContainerLevelAccess.create(net.level(), net.openedFrom()), false);
    }

    public MegaCraftingConsoleMenu(int containerId, Inventory playerInv, ConsoleStorage storage,
                                    ContainerLevelAccess access, boolean enderConsole) {
        super(ModRegistries.MEGA_CRAFTING_CONSOLE, containerId, 3, 3);
        this.player = playerInv.player;
        this.network = storage;
        this.access = access;
        this.enderConsole = enderConsole;
        Arrays.fill(clientView, ItemStack.EMPTY);

        addDataSlot(new DataSlot() {
            @Override public int get() { return scrollRow; }
            @Override public void set(int v) { scrollRow = Math.max(0, Math.min(v, maxScrollRow())); clearScrollingCaches(); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return filledSlots; }
            @Override public void set(int v) { filledSlots = Math.max(0, v); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return totalCapacity; }
            @Override public void set(int v) { totalCapacity = Math.max(0, v); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return chestCount; }
            @Override public void set(int v) { chestCount = Math.max(0, v); }
        });
        addDataSlot(new DataSlot() {
            @Override public int get() { return viewSize; }
            @Override public void set(int v) { viewSize = Math.max(0, v); clearScrollingCaches(); }
        });

        addResultSlot(this.player, CRAFT_OFFSET_X + 124, RESULT_SLOT_Y);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                addSlot(new Slot(this.craftSlots, col + row * 3, CRAFT_OFFSET_X + 30 + col * 18, CRAFT_SLOT_Y + row * 18, Slot.Section.INPUT));
            }
        }
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            for (int col = 0; col < COLUMNS; col++) {
                int local = row * COLUMNS + col;
                addSlot(new ConsoleScrollingSlot(this, local, BORDER + 1 + col * 18, NETWORK_SLOT_Y + row * 18));
            }
        }
        addStandardInventorySlots(playerInv, CRAFT_OFFSET_X + 8, PLAYER_INV_Y);
        rebuildView();
        recountTotals();
    }

    public static MegaCraftingConsoleMenu fromNetwork(int containerId, Inventory playerInv, OpenData data) {
        BlockPos tablePos = data.tablePos();
        if (data.isEnder()) {
            int slots = data.memberCount() > 0 ? data.memberCount() : MegaEnderInventories.slotCount();
            net.minecraft.world.SimpleContainer clientContainer = new net.minecraft.world.SimpleContainer(slots);
            MegaInventory inv = new ContainerMegaInventory(clientContainer);
            HandlerConsoleStorage storage = new HandlerConsoleStorage(inv, () -> 0, 1);
            return new MegaCraftingConsoleMenu(containerId, playerInv, storage,
                    ContainerLevelAccess.create(playerInv.player.level(), tablePos), true);
        }
        int members = data.memberCount();
        List<BlockPos> chests = data.members();
        MegaChestNetwork net = members == 0
                ? MegaChestNetwork.discoverFrom(playerInv.player.level(), tablePos)
                : MegaChestNetwork.fromMembers(playerInv.player.level(), tablePos, chests);
        return new MegaCraftingConsoleMenu(containerId, playerInv, net);
    }

    public boolean isClientSide() { return player.level().isClientSide(); }
    public int networkSize() { return network.size(); }
    public int getScrollRow() { return scrollRow; }
    public int getFilledSlots() { return filledSlots; }
    public int getSlotCapacity() { return totalCapacity; }
    public int getChestCount() { return chestCount; }
    public String getSearchQuery() { return searchQuery; }

    public ItemStack getClientView(int localIndex) {
        ItemStack s = clientView[localIndex];
        return s == null ? ItemStack.EMPTY : s;
    }

    public void setClientView(int localIndex, ItemStack stack) {
        clientView[localIndex] = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public void setClientCraftingStock(List<ItemStack> stacks) {
        this.clientCraftingStock = List.copyOf(stacks);
    }

    public int absoluteSlot(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        if (viewIndices.length == 0) return -1;
        return viewIndex < viewIndices.length ? viewIndices[viewIndex] : -1;
    }

    public boolean isLocalSlotActive(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        return viewIndex >= 0 && viewIndex < getViewSize();
    }

    public int getViewSize() {
        if (isClientSide()) return viewSize;
        return viewIndices.length;
    }

    public ItemStack getAbsoluteStack(int absoluteIndex) {
        return network.getStack(absoluteIndex);
    }

    public void setAbsoluteStack(int absoluteIndex, ItemStack stack) {
        network.setStack(absoluteIndex, stack);
    }

    public boolean mayPlaceAbsolute(int absoluteIndex, ItemStack stack) {
        return network.mayPlace(absoluteIndex, stack)
                && !stack.is(ModRegistries.MEGA_CHEST_ITEM)
                && !stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM)
                && !stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM)
                && !stack.is(ModRegistries.MEGA_WRENCH_ITEM);
    }

    public int maxScrollRow() {
        int total = getViewSize();
        int rows = (int) Math.ceil(total / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(row, maxScrollRow()));
        if (clamped == scrollRow) return;
        this.scrollRow = clamped;
        clearScrollingCaches();
        broadcastChanges();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = ItemSearch.normalizeQuery(query);
        this.scrollRow = 0;
        clearScrollingCaches();
        if (!isClientSide()) {
            rebuildView();
            broadcastChanges();
        }
    }

    private void clearScrollingCaches() {
        for (Slot slot : slots) {
            if (slot instanceof ConsoleScrollingSlot s) s.clearCache();
        }
    }

    private void recountTotals() {
        this.filledSlots = network.filledSlots();
        this.totalCapacity = network.size();
        this.chestCount = network.terminalCount();
    }

    private void rebuildView() {
        network.rebuildSlotMap();
        this.viewIndices = network.buildSortedView(searchQuery);
        this.viewSize = viewIndices.length;
        scrollRow = Math.min(scrollRow, maxScrollRow());
    }

    @Override
    public void broadcastChanges() {
        if (!isClientSide()) {
            rebuildView();
            recountTotals();
            int revision = network.contentRevision();
            if (revision != lastStockRevision && player instanceof ServerPlayer sp) {
                lastStockRevision = revision;
                ServerPlayNetworking.send(sp, new ConsoleStockPacket(network.craftingStock()));
            }
        }
        super.broadcastChanges();
    }

    private static void slotChangedCraftingGrid(
            MegaCraftingConsoleMenu menu, ServerLevel level, Player player,
            CraftingContainer container, ResultContainer resultSlots,
            @Nullable RecipeHolder<CraftingRecipe> recipeHint) {
        CraftingInput input = container.asCraftInput();
        ServerPlayer sp = (ServerPlayer) player;
        ItemStack result = ItemStack.EMPTY;
        var maybeRecipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, recipeHint);
        if (maybeRecipe.isPresent()) {
            RecipeHolder<CraftingRecipe> recipeHolder = maybeRecipe.get();
            CraftingRecipe craftingRecipe = recipeHolder.value();
            if (resultSlots.setRecipeUsed(sp, recipeHolder)) {
                ItemStack recipeResult = craftingRecipe.assemble(input);
                if (recipeResult.isItemEnabled(level.enabledFeatures())) {
                    result = recipeResult;
                }
            }
        }
        resultSlots.setItem(0, result);
        menu.setRemoteSlot(RESULT_SLOT, result);
        sp.connection.send(new ClientboundContainerSetSlotPacket(
                menu.containerId, menu.incrementStateId(), RESULT_SLOT, result));
    }

    @Override
    public void slotsChanged(net.minecraft.world.Container container) {
        if (!this.placingRecipe) {
            this.access.execute((level, pos) -> {
                if (level instanceof ServerLevel serverLevel) {
                    slotChangedCraftingGrid(this, serverLevel, this.player, this.craftSlots, this.resultSlots, null);
                }
            });
        }
    }

    @Override
    protected void beginPlacingRecipe() { this.placingRecipe = true; }

    @Override
    protected void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe) {
        this.placingRecipe = false;
        slotChangedCraftingGrid(this, level, this.player, this.craftSlots, this.resultSlots, recipe);
    }

    @Override
    public void fillCraftSlotsStackedContents(StackedItemContents stackedContents) {
        super.fillCraftSlotsStackedContents(stackedContents);
        if (!isClientSide()) return;
        for (ItemStack s : clientCraftingStock) {
            if (!s.isEmpty() && Inventory.isUsableForCrafting(s)) {
                stackedContents.accountStack(s, s.getCount());
            }
        }
    }

    @Override
    public RecipeBookMenu.PostPlaceAction handlePlacement(
            boolean useMaxItems, boolean allowDroppingItemsToClear, RecipeHolder<?> recipe, ServerLevel level, Inventory inventory) {
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> typed = (RecipeHolder<CraftingRecipe>) recipe;
        returnCraftGridToStorage(inventory);
        topUpPlayerFromNetwork(typed, useMaxItems);
        RecipeBookMenu.PostPlaceAction action =
                super.handlePlacement(useMaxItems, allowDroppingItemsToClear, recipe, level, inventory);
        if (action == RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE) {
            if (placeRecipeFromNetwork(typed, useMaxItems)) {
                return RecipeBookMenu.PostPlaceAction.NOTHING;
            }
        }
        return action;
    }

    private int countInPlayer(Ingredient ingredient) {
        Inventory inv = player.getInventory();
        int have = 0;
        for (ItemStack s : inv.getNonEquipmentItems()) {
            if (!s.isEmpty() && ingredient.test(s)) have += s.getCount();
        }
        return have;
    }

    private void returnCraftGridToStorage(Inventory inventory) {
        for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
            ItemStack s = this.craftSlots.removeItemNoUpdate(i);
            if (s.isEmpty()) continue;
            inventory.placeItemBackInInventory(s, false, Prediction.SERVER_ONLY);
            if (!s.isEmpty()) {
                ItemStack leftover = network.insert(s);
                if (!leftover.isEmpty()) player.drop(leftover, false, Prediction.SERVER_ONLY);
            }
        }
        this.resultSlots.clearContent();
    }

    private void topUpPlayerFromNetwork(RecipeHolder<CraftingRecipe> recipe, boolean useMaxItems) {
        PlacementInfo info = recipe.value().placementInfo();
        if (info.isImpossibleToPlace()) return;
        List<Ingredient> ingredients = info.ingredients();
        if (ingredients.isEmpty()) return;
        int crafts = 1;
        if (useMaxItems) {
            crafts = Integer.MAX_VALUE;
            for (Ingredient ingredient : ingredients) {
                int total = countInPlayer(ingredient) + network.countMatching(ingredient);
                crafts = Math.min(crafts, Math.max(0, total));
            }
            if (crafts == Integer.MAX_VALUE) crafts = 0;
        }
        if (crafts <= 0) return;
        Inventory inv = player.getInventory();
        for (Ingredient ingredient : ingredients) {
            int have = countInPlayer(ingredient);
            int need = crafts - have;
            while (need > 0) {
                ItemStack extracted = network.extractMatching(ingredient, Math.min(need, 64));
                if (extracted.isEmpty()) break;
                int before = extracted.getCount();
                inv.placeItemBackInInventory(extracted, false, Prediction.SERVER_ONLY);
                int placed = before - extracted.getCount();
                if (!extracted.isEmpty()) network.insert(extracted);
                if (placed <= 0) break;
                need -= placed;
            }
        }
    }

    private boolean placeRecipeFromNetwork(RecipeHolder<CraftingRecipe> recipe, boolean useMaxItems) {
        PlacementInfo info = recipe.value().placementInfo();
        if (info.isImpossibleToPlace()) return false;
        List<Ingredient> ingredients = info.ingredients();
        if (ingredients.isEmpty()) return false;
        StackedItemContents available = new StackedItemContents();
        for (ItemStack s : player.getInventory().getNonEquipmentItems()) {
            if (!s.isEmpty() && Inventory.isUsableForCrafting(s)) available.accountStack(s, s.getCount());
        }
        for (ItemStack s : network.craftingStock()) {
            if (!s.isEmpty() && Inventory.isUsableForCrafting(s)) available.accountStack(s, s.getCount());
        }
        if (!available.canCraft(recipe.value(), null)) return false;
        final int amount = useMaxItems ? Math.max(1, available.getBiggestCraftableStack(recipe.value(), null)) : 1;
        beginPlacingRecipe();
        try {
            returnCraftGridToStorage(player.getInventory());
            List<Slot> inputSlots = getInputGridSlots();
            PlaceRecipeHelper.placeRecipe(
                    getGridWidth(), getGridHeight(), recipe.value(), info.slotsToIngredientIndex(),
                    (ingredientIndex, gridIndex, gridXPos, gridYPos) -> {
                        if (ingredientIndex == null || ingredientIndex == PlacementInfo.EMPTY_SLOT) return;
                        if (ingredientIndex < 0 || ingredientIndex >= ingredients.size()) return;
                        Ingredient ingredient = ingredients.get(ingredientIndex);
                        Slot target = inputSlots.get(gridIndex);
                        int need = amount;
                        while (need > 0) {
                            ItemStack taken = takeOneIngredient(ingredient);
                            if (taken.isEmpty()) break;
                            ItemStack existing = target.getItem();
                            if (existing.isEmpty()) {
                                target.set(taken);
                            } else if (ItemStack.isSameItemSameComponents(existing, taken)) {
                                existing.grow(taken.getCount());
                                target.setChanged();
                            } else {
                                network.insert(taken);
                                break;
                            }
                            need -= taken.getCount();
                        }
                    });
            return !this.craftSlots.isEmpty();
        } finally {
            if (player.level() instanceof ServerLevel serverLevel) {
                finishPlacingRecipe(serverLevel, recipe);
            } else {
                this.placingRecipe = false;
            }
        }
    }

    private ItemStack takeOneIngredient(Ingredient ingredient) {
        Inventory inv = player.getInventory();
        var items = inv.getNonEquipmentItems();
        for (int i = 0; i < items.size(); i++) {
            ItemStack s = items.get(i);
            if (!s.isEmpty() && ingredient.test(s) && Inventory.isUsableForCrafting(s)) {
                return inv.removeItem(i, 1);
            }
        }
        ItemStack fromNetwork = network.extractMatching(ingredient, 1);
        if (!fromNetwork.isEmpty() && !Inventory.isUsableForCrafting(fromNetwork)) {
            network.insert(fromNetwork);
            return ItemStack.EMPTY;
        }
        return fromNetwork;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.access.execute((level, pos) -> this.clearContainer(player, this.craftSlots));
    }

    @Override
    public boolean stillValid(Player player) {
        if (!stillValid(this.access, player, Blocks.CRAFTING_TABLE)) return false;
        return enderConsole || network.terminalCount() > 0;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, Slot target) {
        return target.container != this.resultSlots && super.canTakeItemForPickAll(carried, target);
    }

    /**
     * Placing into any visible network slot inserts like shift-click (via {@link ConsoleStorage#insert})
     * instead of swapping/replacing the scrolled-to cell. Pickup with an empty cursor is unchanged.
     */
    @Override
    public void clicked(int slotIndex, int buttonNum, ContainerInput containerInput, Player player) {
        if (tryInsertCarriedIntoNetwork(slotIndex, buttonNum, containerInput)) {
            return;
        }
        super.clicked(slotIndex, buttonNum, containerInput, player);
    }

    private boolean tryInsertCarriedIntoNetwork(int slotIndex, int buttonNum, ContainerInput containerInput) {
        if (containerInput != ContainerInput.PICKUP || (buttonNum != 0 && buttonNum != 1)) {
            return false;
        }
        if (slotIndex < NETWORK_SLOT_START || slotIndex >= NETWORK_SLOT_END) {
            return false;
        }
        if (!(slots.get(slotIndex) instanceof ConsoleScrollingSlot scrolling) || !scrolling.isActive()) {
            return false;
        }
        if (!scrolling.hasItem()) {
            return false;
        }
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            return false;
        }
        ClickAction action = buttonNum == 0 ? ClickAction.PRIMARY : ClickAction.SECONDARY;
        if (action == ClickAction.PRIMARY) {
            ItemStack leftover = network.insert(carried.copy());
            if (leftover.getCount() >= carried.getCount()) {
                return false;
            }
            setCarried(leftover.isEmpty() ? ItemStack.EMPTY : leftover);
        } else {
            ItemStack one = carried.copyWithCount(1);
            ItemStack leftover = network.insert(one);
            if (!leftover.isEmpty()) {
                return false;
            }
            carried.shrink(1);
            setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
        }
        broadcastChanges();
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        result = stack.copy();
        int playerStart = NETWORK_SLOT_END;
        int playerEnd = slots.size();
        if (index == RESULT_SLOT) {
            stack.getItem().onCraftedBy(stack, player);
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                ItemStack leftover = network.insert(stack.copy());
                stack.setCount(leftover.getCount());
                if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
            }
            slot.onQuickCraft(stack, result);
        } else if (index >= CRAFT_SLOT_START && index < CRAFT_SLOT_END) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, false)) {
                ItemStack leftover = network.insert(stack.copy());
                stack.setCount(leftover.getCount());
                if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
            }
        } else if (index >= NETWORK_SLOT_START && index < NETWORK_SLOT_END) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) return ItemStack.EMPTY;
        } else if (index >= playerStart) {
            if (!moveItemStackTo(stack, CRAFT_SLOT_START, CRAFT_SLOT_END, false)) {
                ItemStack leftover = network.insert(stack.copy());
                int moved = stack.getCount() - leftover.getCount();
                stack.shrink(moved);
                if (moved <= 0) return ItemStack.EMPTY;
            }
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        if (stack.getCount() == result.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        if (index == RESULT_SLOT) player.drop(stack, false, Prediction.PREDICTED);
        return result;
    }

    @Override
    public Slot getResultSlot() { return this.slots.get(RESULT_SLOT); }

    @Override
    public List<Slot> getInputGridSlots() { return this.slots.subList(CRAFT_SLOT_START, CRAFT_SLOT_END); }

    @Override
    public RecipeBookType getRecipeBookType() { return RecipeBookType.CRAFTING; }

    @Override
    protected Player owner() { return this.player; }
}
