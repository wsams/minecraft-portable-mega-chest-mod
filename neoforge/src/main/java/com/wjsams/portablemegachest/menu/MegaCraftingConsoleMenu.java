package com.wjsams.portablemegachest.menu;

import java.util.Arrays;
import java.util.List;

import com.wjsams.portablemegachest.ModRegistries;
import com.wjsams.portablemegachest.network.ConsoleStockPacket;
import com.wjsams.portablemegachest.network.ConsoleStorage;
import com.wjsams.portablemegachest.network.HandlerConsoleStorage;
import com.wjsams.portablemegachest.network.MegaChestNetwork;
import com.wjsams.portablemegachest.network.NetworkInventory;
import com.wjsams.portablemegachest.storage.MegaEnderInventories;
import com.wjsams.portablemegachest.util.ItemSearch;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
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

/**
 * Crafting-table console: virtualized sorted network inventory + vanilla-style 3x3 craft.
 * Craft/recipe pull uses player inventory first, then the Mega Chest network.
 * Slot order matches vanilla crafting for result sync: result, craft grid, then network, then player.
 */
public class MegaCraftingConsoleMenu extends AbstractCraftingMenu {
    public static final int COLUMNS = 18;
    public static final int VISIBLE_ROWS = 6;
    public static final int VISIBLE_SLOTS = COLUMNS * VISIBLE_ROWS;
    public static final int COUNT_ROW_HEIGHT = 14;
    /** First network slot row (vanilla chest slots start at 18, plus count strip). */
    public static final int NETWORK_SLOT_Y = 18 + COUNT_ROW_HEIGHT;
    /** Vanilla container side border, plus a few pixels for the scrollbar. */
    public static final int BORDER = 7;
    public static final int GUI_WIDTH = BORDER + COLUMNS * 18 + BORDER + 6;
    public static final int CRAFT_GUI_WIDTH = 176;
    /** Crafting table + player inventory stay 176 wide, centered under the wide storage. */
    public static final int CRAFT_OFFSET_X = (GUI_WIDTH - CRAFT_GUI_WIDTH) / 2;
    /** Gray cap under the last storage row, same idea as the large-chest texture. */
    public static final int STORAGE_BOTTOM_CAP = 7;
    public static final int SECTION_GAP = 8;
    /** Top of the crafting-table texture panel under the network rows. */
    public static final int CRAFT_PANEL_Y = NETWORK_SLOT_Y + VISIBLE_ROWS * 18 + STORAGE_BOTTOM_CAP + SECTION_GAP;
    /** Craft grid Y — vanilla crafting_table.png places the 3×3 at +17. */
    public static final int CRAFT_SLOT_Y = CRAFT_PANEL_Y + 17;
    /** Result slot Y — vanilla crafting_table.png places it at +35. */
    public static final int RESULT_SLOT_Y = CRAFT_PANEL_Y + 35;
    /** Player inventory Y — immediately under the 84px craft panel (vanilla player starts at 84). */
    public static final int PLAYER_INV_Y = CRAFT_PANEL_Y + 84;
    /** Bottom padding matches vanilla container (player block is 82px tall). */
    public static final int IMAGE_HEIGHT = PLAYER_INV_Y + 82;

    public static final int RESULT_SLOT = 0;
    public static final int CRAFT_SLOT_START = 1;
    public static final int CRAFT_SLOT_END = 10;
    public static final int NETWORK_SLOT_START = CRAFT_SLOT_END;
    public static final int NETWORK_SLOT_END = NETWORK_SLOT_START + VISIBLE_SLOTS;

    private final ConsoleStorage network;
    private final ContainerLevelAccess access;
    private final Player player;
    private final boolean enderConsole;
    private int scrollRow;
    private String searchQuery = "";
    /** Server-only filtered absolute indices; client uses {@link #viewSize}. */
    private int[] viewIndices = new int[0];
    /**
     * Filtered view length synced to the client. Prevents search from zeroing slots when the
     * client network snapshot has empty block-entity inventories.
     */
    private int viewSize;
    private final ItemStack[] clientView = new ItemStack[VISIBLE_SLOTS];
    /** Item totals for the whole network, used by the client recipe book. Counts may exceed 64. */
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

    public MegaCraftingConsoleMenu(int containerId, Inventory playerInv, ConsoleStorage storage, ContainerLevelAccess access, boolean enderConsole) {
        super(ModRegistries.MEGA_CRAFTING_CONSOLE.get(), containerId, 3, 3);
        this.player = playerInv.player;
        this.network = storage;
        this.access = access;
        this.enderConsole = enderConsole;
        Arrays.fill(clientView, ItemStack.EMPTY);

        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return scrollRow;
            }

            @Override
            public void set(int value) {
                scrollRow = Math.max(0, Math.min(value, maxScrollRow()));
                clearScrollingCaches();
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return filledSlots;
            }

            @Override
            public void set(int value) {
                filledSlots = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return totalCapacity;
            }

            @Override
            public void set(int value) {
                totalCapacity = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return chestCount;
            }

            @Override
            public void set(int value) {
                chestCount = Math.max(0, value);
            }
        });
        addDataSlot(new DataSlot() {
            @Override
            public int get() {
                return viewSize;
            }

            @Override
            public void set(int value) {
                viewSize = Math.max(0, value);
                clearScrollingCaches();
            }
        });

        // Result + explicit 3×3 craft first so result sync can use slot 0.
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

    public static MegaCraftingConsoleMenu fromNetwork(int containerId, Inventory playerInv, RegistryFriendlyByteBuf buf) {
        BlockPos tablePos = buf.readBlockPos();
        boolean ender = buf.readBoolean();
        if (ender) {
            int slots = buf.readVarInt();
            if (slots <= 0) {
                slots = MegaEnderInventories.slotCount();
            }
            // Client uses an empty handler; slot contents sync through the visible window.
            HandlerConsoleStorage storage = new HandlerConsoleStorage(
                    new net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler(slots),
                    () -> 0,
                    1);
            MegaCraftingConsoleMenu menu = new MegaCraftingConsoleMenu(
                    containerId,
                    playerInv,
                    storage,
                    ContainerLevelAccess.create(playerInv.player.level(), tablePos),
                    true);
            // Open payload carries initial recipe-book stock (avoids ConsoleStockPacket race).
            if (buf.readableBytes() > 0) {
                menu.setClientCraftingStock(ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf));
            }
            return menu;
        }
        // Prefer the server's membership list so client capacity matches face-adjacent discovery.
        int members = buf.readVarInt();
        if (members < 0 || members > 64) {
            members = 0;
        }
        java.util.ArrayList<BlockPos> chests = new java.util.ArrayList<>(members);
        for (int i = 0; i < members; i++) {
            chests.add(buf.readBlockPos());
        }
        MegaChestNetwork net = members == 0
                ? MegaChestNetwork.discoverFrom(playerInv.player.level(), tablePos)
                : MegaChestNetwork.fromMembers(playerInv.player.level(), tablePos, chests);
        MegaCraftingConsoleMenu menu = new MegaCraftingConsoleMenu(containerId, playerInv, net);
        if (buf.readableBytes() > 0) {
            menu.setClientCraftingStock(ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf));
        }
        return menu;
    }

    public boolean isClientSide() {
        return player.level().isClientSide();
    }

    public int networkSize() {
        return network.size();
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getFilledSlots() {
        return filledSlots;
    }

    public int getSlotCapacity() {
        return totalCapacity;
    }

    public int getChestCount() {
        return chestCount;
    }

    public String getSearchQuery() {
        return searchQuery;
    }

    public ItemStack getClientView(int localIndex) {
        ItemStack stack = clientView[localIndex];
        return stack == null ? ItemStack.EMPTY : stack;
    }

    public void setClientView(int localIndex, ItemStack stack) {
        clientView[localIndex] = stack.isEmpty() ? ItemStack.EMPTY : stack;
    }

    public void setClientCraftingStock(List<ItemStack> stacks) {
        this.clientCraftingStock = List.copyOf(stacks);
    }

    public int absoluteSlot(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        if (viewIndices.length == 0) {
            return -1;
        }
        return viewIndex < viewIndices.length ? viewIndices[viewIndex] : -1;
    }

    public boolean isLocalSlotActive(int localIndex) {
        int viewIndex = scrollRow * COLUMNS + localIndex;
        return viewIndex >= 0 && viewIndex < getViewSize();
    }

    public int getViewSize() {
        if (isClientSide()) {
            return viewSize;
        }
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
                && !stack.is(ModRegistries.MEGA_CHEST_ITEM.get())
                && !stack.is(ModRegistries.MEGA_ENDER_CHEST_ITEM.get())
                && !stack.is(ModRegistries.MEGA_SHULKER_BOX_ITEM.get())
                && !stack.is(ModRegistries.MEGA_WRENCH_ITEM.get());
    }

    public int maxScrollRow() {
        int total = getViewSize();
        int rows = (int) Math.ceil(total / (double) COLUMNS);
        return Math.max(0, rows - VISIBLE_ROWS);
    }

    public void setScrollRow(int row) {
        int clamped = Math.max(0, Math.min(row, maxScrollRow()));
        if (clamped == scrollRow) {
            return;
        }
        this.scrollRow = clamped;
        clearScrollingCaches();
        broadcastChanges();
    }

    public void setSearchQuery(String query) {
        this.searchQuery = ItemSearch.normalizeQuery(query);
        this.scrollRow = 0;
        clearScrollingCaches();
        // Server owns the filtered map; client network BEs are often empty so a local rebuild
        // would hide every match after SearchPacket sync.
        if (!isClientSide()) {
            rebuildView();
            broadcastChanges();
        }
    }

    private void clearScrollingCaches() {
        for (Slot slot : slots) {
            if (slot instanceof ConsoleScrollingSlot scrolling) {
                scrolling.clearCache();
            }
        }
    }

    private void recountTotals() {
        this.filledSlots = network.filledSlots();
        // Same source as a single-chest GUI: each member's inventory handler size.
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
            if (revision != lastStockRevision && player instanceof ServerPlayer serverPlayer) {
                lastStockRevision = revision;
                PacketDistributor.sendToPlayer(serverPlayer, new ConsoleStockPacket(network.craftingStock()));
            }
        }
        super.broadcastChanges();
    }

    /** Same logic as CraftingMenu.slotChangedCraftingGrid (protected there; result is always slot 0). */
    private static void slotChangedCraftingGrid(
            MegaCraftingConsoleMenu menu,
            ServerLevel level,
            Player player,
            CraftingContainer container,
            ResultContainer resultSlots,
            @Nullable RecipeHolder<CraftingRecipe> recipeHint) {
        CraftingInput input = container.asCraftInput();
        ServerPlayer serverPlayer = (ServerPlayer) player;
        ItemStack result = ItemStack.EMPTY;
        var maybeRecipe = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level, recipeHint);
        if (maybeRecipe.isPresent()) {
            RecipeHolder<CraftingRecipe> recipeHolder = maybeRecipe.get();
            CraftingRecipe craftingRecipe = recipeHolder.value();
            if (resultSlots.setRecipeUsed(serverPlayer, recipeHolder)) {
                ItemStack recipeResult = craftingRecipe.assemble(input);
                if (recipeResult.isItemEnabled(level.enabledFeatures())) {
                    result = recipeResult;
                }
            }
        }
        resultSlots.setItem(0, result);
        menu.setRemoteSlot(RESULT_SLOT, result);
        serverPlayer.connection.send(new ClientboundContainerSetSlotPacket(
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
    protected void beginPlacingRecipe() {
        this.placingRecipe = true;
    }

    @Override
    protected void finishPlacingRecipe(ServerLevel level, RecipeHolder<CraftingRecipe> recipe) {
        this.placingRecipe = false;
        slotChangedCraftingGrid(this, level, this.player, this.craftSlots, this.resultSlots, recipe);
    }

    @Override
    public void fillCraftSlotsStackedContents(StackedItemContents stackedContents) {
        super.fillCraftSlotsStackedContents(stackedContents);
        // Server placement already moved network items into the player inventory first.
        // Counting them again here would make shift-click think the network is still full.
        // The client recipe book only has this synced stock, so it has to count it here.
        if (!isClientSide()) {
            return;
        }
        for (ItemStack stack : clientCraftingStock) {
            if (!stack.isEmpty() && Inventory.isUsableForCrafting(stack)) {
                stackedContents.accountStack(stack, stack.getCount());
            }
        }
    }

    @Override
    public RecipeBookMenu.PostPlaceAction handlePlacement(
            boolean useMaxItems, boolean allowDroppingItemsToClear, RecipeHolder<?> recipe, ServerLevel level, Inventory inventory) {
        @SuppressWarnings("unchecked")
        RecipeHolder<CraftingRecipe> typed = (RecipeHolder<CraftingRecipe>) recipe;
        // Free player-inv space first so top-up from storage can land, then place.
        returnCraftGridToStorage(inventory);
        topUpPlayerFromNetwork(typed, useMaxItems);
        RecipeBookMenu.PostPlaceAction action =
                super.handlePlacement(useMaxItems, allowDroppingItemsToClear, recipe, level, inventory);
        // If vanilla placement still only ghosted (full inv / race), pull storage straight into the grid.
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
        for (ItemStack stack : inv.getNonEquipmentItems()) {
            if (!stack.isEmpty() && ingredient.test(stack)) {
                have += stack.getCount();
            }
        }
        return have;
    }

    /** Move craft-grid items back into player inventory, then console storage. */
    private void returnCraftGridToStorage(Inventory inventory) {
        for (int i = 0; i < this.craftSlots.getContainerSize(); i++) {
            ItemStack stack = this.craftSlots.removeItemNoUpdate(i);
            if (stack.isEmpty()) {
                continue;
            }
            inventory.placeItemBackInInventory(stack, false, Prediction.SERVER_ONLY);
            if (!stack.isEmpty()) {
                ItemStack leftover = network.insert(stack);
                if (!leftover.isEmpty()) {
                    player.drop(leftover, false, Prediction.SERVER_ONLY);
                }
            }
        }
        this.resultSlots.clearContent();
    }

    private void topUpPlayerFromNetwork(RecipeHolder<CraftingRecipe> recipe, boolean useMaxItems) {
        PlacementInfo info = recipe.value().placementInfo();
        if (info.isImpossibleToPlace()) {
            return;
        }
        List<Ingredient> ingredients = info.ingredients();
        if (ingredients.isEmpty()) {
            return;
        }

        int crafts = 1;
        if (useMaxItems) {
            crafts = Integer.MAX_VALUE;
            for (Ingredient ingredient : ingredients) {
                int total = countInPlayer(ingredient) + network.countMatching(ingredient);
                crafts = Math.min(crafts, Math.max(0, total));
            }
            if (crafts == Integer.MAX_VALUE) {
                crafts = 0;
            }
        }
        if (crafts <= 0) {
            return;
        }

        Inventory inv = player.getInventory();
        for (Ingredient ingredient : ingredients) {
            int have = countInPlayer(ingredient);
            int need = crafts - have;
            while (need > 0) {
                ItemStack extracted = network.extractMatching(ingredient, Math.min(need, 64));
                if (extracted.isEmpty()) {
                    break;
                }
                int before = extracted.getCount();
                // Drops leftover at the player's feet if the inventory is completely full.
                inv.placeItemBackInInventory(extracted, false, Prediction.SERVER_ONLY);
                int placed = before - extracted.getCount();
                if (!extracted.isEmpty()) {
                    network.insert(extracted);
                }
                if (placed <= 0) {
                    break;
                }
                need -= placed;
            }
        }
    }

    /**
     * Last-resort placement: put ingredients into the 3×3 directly from player inv, then console storage.
     * Used when {@link #topUpPlayerFromNetwork} could not free enough player-inventory space.
     */
    private boolean placeRecipeFromNetwork(RecipeHolder<CraftingRecipe> recipe, boolean useMaxItems) {
        PlacementInfo info = recipe.value().placementInfo();
        if (info.isImpossibleToPlace()) {
            return false;
        }
        List<Ingredient> ingredients = info.ingredients();
        if (ingredients.isEmpty()) {
            return false;
        }

        StackedItemContents available = new StackedItemContents();
        for (ItemStack stack : player.getInventory().getNonEquipmentItems()) {
            if (!stack.isEmpty() && Inventory.isUsableForCrafting(stack)) {
                available.accountStack(stack, stack.getCount());
            }
        }
        for (ItemStack stack : network.craftingStock()) {
            if (!stack.isEmpty() && Inventory.isUsableForCrafting(stack)) {
                available.accountStack(stack, stack.getCount());
            }
        }
        if (!available.canCraft(recipe.value(), null)) {
            return false;
        }

        final int amount;
        if (useMaxItems) {
            amount = Math.max(1, available.getBiggestCraftableStack(recipe.value(), null));
        } else {
            amount = 1;
        }

        beginPlacingRecipe();
        try {
            returnCraftGridToStorage(player.getInventory());
            List<Slot> inputSlots = getInputGridSlots();
            PlaceRecipeHelper.placeRecipe(
                    getGridWidth(),
                    getGridHeight(),
                    recipe.value(),
                    info.slotsToIngredientIndex(),
                    (ingredientIndex, gridIndex, gridXPos, gridYPos) -> {
                        if (ingredientIndex == null || ingredientIndex == PlacementInfo.EMPTY_SLOT) {
                            return;
                        }
                        if (ingredientIndex < 0 || ingredientIndex >= ingredients.size()) {
                            return;
                        }
                        Ingredient ingredient = ingredients.get(ingredientIndex);
                        Slot target = inputSlots.get(gridIndex);
                        int need = amount;
                        while (need > 0) {
                            ItemStack taken = takeOneIngredient(ingredient);
                            if (taken.isEmpty()) {
                                break;
                            }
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
            // Outside AbstractCraftingMenu's place path — update the result ourselves.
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
            ItemStack stack = items.get(i);
            if (!stack.isEmpty() && ingredient.test(stack) && Inventory.isUsableForCrafting(stack)) {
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
        if (!stillValid(this.access, player, Blocks.CRAFTING_TABLE)) {
            return false;
        }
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
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        result = stack.copy();

        int playerStart = NETWORK_SLOT_END;
        int playerEnd = slots.size();

        if (index == RESULT_SLOT) {
            stack.getItem().onCraftedBy(stack, player);
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                ItemStack leftover = network.insert(stack.copy());
                stack.setCount(leftover.getCount());
                if (stack.getCount() == result.getCount()) {
                    return ItemStack.EMPTY;
                }
            }
            slot.onQuickCraft(stack, result);
        } else if (index >= CRAFT_SLOT_START && index < CRAFT_SLOT_END) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, false)) {
                ItemStack leftover = network.insert(stack.copy());
                stack.setCount(leftover.getCount());
                if (stack.getCount() == result.getCount()) {
                    return ItemStack.EMPTY;
                }
            }
        } else if (index >= NETWORK_SLOT_START && index < NETWORK_SLOT_END) {
            if (!moveItemStackTo(stack, playerStart, playerEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (index >= playerStart) {
            if (!moveItemStackTo(stack, CRAFT_SLOT_START, CRAFT_SLOT_END, false)) {
                ItemStack leftover = network.insert(stack.copy());
                int moved = stack.getCount() - leftover.getCount();
                stack.shrink(moved);
                if (moved <= 0) {
                    return ItemStack.EMPTY;
                }
            }
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == result.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        if (index == RESULT_SLOT) {
            player.drop(stack, false, Prediction.PREDICTED);
        }
        return result;
    }

    @Override
    public Slot getResultSlot() {
        return this.slots.get(RESULT_SLOT);
    }

    @Override
    public List<Slot> getInputGridSlots() {
        return this.slots.subList(CRAFT_SLOT_START, CRAFT_SLOT_END);
    }

    @Override
    public RecipeBookType getRecipeBookType() {
        return RecipeBookType.CRAFTING;
    }

    @Override
    protected Player owner() {
        return this.player;
    }
}
