package com.wjsams.portablemegachest.furnace;

import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.CONTAINER_SIZE;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.FUEL_TARGET;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.INPUT_TARGET;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.MAX_LANES;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.OUTPUT_SLOTS;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_FILTER;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_FUEL;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_INPUT_START;
import static com.wjsams.portablemegachest.furnace.MegaFurnaceLayout.SLOT_OUTPUT_START;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import com.mojang.serialization.Codec;
import com.wjsams.portablemegachest.Constants;
import com.wjsams.portablemegachest.block.MegaChestTier;
import com.wjsams.portablemegachest.component.MegaLock;
import com.wjsams.portablemegachest.menu.MegaLockHost;

import it.unimi.dsi.fastutil.objects.Reference2IntMap;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Portable Mega Furnace: one smelting lane per tier step, a shared fuel slot, and a 9-slot output
 * buffer. Standalone it is a multi-lane furnace for hands and hoppers; on a storage network it also
 * pulls tagged fuel and filter-matched input from the network and pushes output back into it.
 *
 * <p>Fuel burns once per active lane per tick, so one coal smelts eight items no matter how many
 * lanes share it. Loaders supply the block entity type, menu type, network discovery, and the
 * item rules that depend on their registries.
 */
public abstract class AbstractMegaFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer, MegaLockHost {
    public static final TagKey<Item> FUEL_TAG =
            TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "mega_furnace_fuel"));

    private static final Codec<Map<ResourceKey<Recipe<?>>, Integer>> RECIPES_USED_CODEC =
            Codec.unboundedMap(Recipe.KEY_CODEC, Codec.INT);
    private static final int[] NO_SLOTS = new int[0];
    private static final int[] FUEL_SLOTS = {SLOT_FUEL};
    private static final int[] DOWN_SLOTS = IntStream.range(SLOT_OUTPUT_START, SLOT_OUTPUT_START + OUTPUT_SLOTS).toArray();

    private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    private final int[] cookTime = new int[MAX_LANES];
    private final int[] cookTotal = new int[MAX_LANES];
    private final List<RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe>> checks = new ArrayList<>(MAX_LANES);
    private final Reference2IntOpenHashMap<ResourceKey<Recipe<?>>> recipesUsed = new Reference2IntOpenHashMap<>();
    private int litTime;
    private int litDuration;
    private float speedMultiplier = 1.0F;
    private String passcode = "";
    private boolean locked;
    private int trimColor = -1;

    private final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == MegaFurnaceLayout.DATA_LANES) {
                return lanes();
            }
            if (index == MegaFurnaceLayout.DATA_LIT_TIME) {
                return litDuration > Short.MAX_VALUE
                        ? Mth.floor((double) litTime / litDuration * Short.MAX_VALUE)
                        : litTime;
            }
            if (index == MegaFurnaceLayout.DATA_LIT_DURATION) {
                return Math.min(litDuration, Short.MAX_VALUE);
            }
            if (index == MegaFurnaceLayout.DATA_HAS_PASSCODE) {
                return hasPasscode() ? 1 : 0;
            }
            if (index >= MegaFurnaceLayout.DATA_PROGRESS_START && index < MegaFurnaceLayout.DATA_TOTAL_START) {
                return cookTime[index - MegaFurnaceLayout.DATA_PROGRESS_START];
            }
            if (index >= MegaFurnaceLayout.DATA_TOTAL_START && index < MegaFurnaceLayout.DATA_COUNT) {
                return cookTotal[index - MegaFurnaceLayout.DATA_TOTAL_START];
            }
            return 0;
        }

        @Override
        public void set(int index, int value) {
            // Server-owned; the client menu uses its own SimpleContainerData.
        }

        @Override
        public int getCount() {
            return MegaFurnaceLayout.DATA_COUNT;
        }
    };

    protected AbstractMegaFurnaceBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        for (int i = 0; i < MAX_LANES; i++) {
            checks.add(RecipeManager.createCheck(RecipeType.SMELTING));
        }
    }

    // --- Loader hooks -------------------------------------------------------

    /** Menu type registered by the loader. */
    protected abstract MenuType<MegaFurnaceMenu> menuType();

    /** Storage network reachable from this furnace, or null when there is none. */
    protected abstract @Nullable FurnaceNetworkStorage findNetwork(ServerLevel level);

    /** Items that may never go into the furnace (wrenches and mega storage). */
    protected abstract boolean isForbiddenItem(ItemStack stack);

    public boolean isFilterItem(ItemStack stack) {
        return stack.getItem() instanceof SmeltingFilterItem;
    }

    /** Items the filter in the filter slot pulls, in ghost-slot order. */
    private List<Item> filterItems(ItemStack filter) {
        return filter.getItem() instanceof SmeltingFilterItem item ? item.filterItems(filter) : List.of();
    }

    // --- State --------------------------------------------------------------

    public MegaChestTier getTier() {
        return getBlockState().getValue(MegaFurnaceStates.TIER);
    }

    public int lanes() {
        return MegaFurnaceStates.lanes(getTier());
    }

    public boolean isLit() {
        return litTime > 0;
    }

    public ContainerData dataAccess() {
        return dataAccess;
    }

    public boolean hasTrimColor() {
        return trimColor >= 0;
    }

    /** Trim tint (metal): dye when present, otherwise the tier color. */
    public int getTrimTintColor() {
        return hasTrimColor() ? ARGB.opaque(trimColor) : getTier().defaultColor();
    }

    // --- Lock ---------------------------------------------------------------

    public boolean isLocked() {
        return locked && hasPasscode();
    }

    @Override
    public boolean hasPasscode() {
        return !passcode.isEmpty();
    }

    public boolean matchesPasscode(String attempt) {
        return hasPasscode() && passcode.equals(MegaLock.normalize(attempt));
    }

    public void unlock() {
        if (locked) {
            locked = false;
            setChangedAndSync();
        }
    }

    @Override
    public boolean lockWith(String newCode) {
        String normalized = MegaLock.normalize(newCode);
        if (!normalized.isEmpty()) {
            passcode = normalized;
        }
        if (!hasPasscode()) {
            return false;
        }
        locked = true;
        setChangedAndSync();
        return true;
    }

    @Override
    public void clearLock() {
        passcode = "";
        locked = false;
        setChangedAndSync();
    }

    @Override
    public void markStorageChanged() {
        setChanged();
    }

    public MegaLock toLock() {
        return new MegaLock(passcode, locked);
    }

    public void applyLock(@Nullable MegaLock lock) {
        MegaLock value = lock == null ? MegaLock.EMPTY : lock;
        passcode = MegaLock.normalize(value.passcode());
        locked = value.locked() && !passcode.isEmpty();
    }

    // --- Ticking ------------------------------------------------------------

    public static void serverTick(ServerLevel level, BlockPos pos, BlockState state, AbstractMegaFurnaceBlockEntity furnace) {
        furnace.tickServer(level, pos, state);
    }

    private void tickServer(ServerLevel level, BlockPos pos, BlockState state) {
        boolean changed = false;
        if (Math.floorMod(level.getGameTime() + pos.asLong(), MegaFurnaceLayout.NETWORK_INTERVAL_TICKS) == 0) {
            changed = exchangeWithNetwork(level);
        }

        boolean wasLit = litTime > 0;
        int lanes = lanes();
        List<Integer> readyLanes = new ArrayList<>(lanes);
        List<RecipeHolder<SmeltingRecipe>> readyRecipes = new ArrayList<>(lanes);
        for (int lane = 0; lane < MAX_LANES; lane++) {
            ItemStack input = items.get(SLOT_INPUT_START + lane);
            if (lane >= lanes || input.isEmpty()) {
                cookTime[lane] = 0;
                continue;
            }
            SingleRecipeInput recipeInput = new SingleRecipeInput(input);
            RecipeHolder<SmeltingRecipe> recipe = checks.get(lane).getRecipeFor(recipeInput, level).orElse(null);
            ItemStack result = recipe == null ? ItemStack.EMPTY : recipe.value().assemble(recipeInput);
            if (result.isEmpty() || !outputFits(result)) {
                cookTime[lane] = 0;
                continue;
            }
            readyLanes.add(lane);
            readyRecipes.add(recipe);
        }

        if (!readyLanes.isEmpty() && litTime <= 0) {
            ItemStack fuel = items.get(SLOT_FUEL);
            int burn = burnDuration(level, fuel);
            if (burn > 0) {
                litTime = burn;
                litDuration = burn;
                speedMultiplier = speedMultiplier(level, fuel);
                consumeFuel(level, pos, fuel);
                changed = true;
            }
        }

        if (litTime > 0) {
            for (int i = 0; i < readyLanes.size(); i++) {
                int lane = readyLanes.get(i);
                RecipeHolder<SmeltingRecipe> recipe = readyRecipes.get(i);
                cookTotal[lane] = totalCookTime(recipe);
                cookTime[lane]++;
                if (cookTime[lane] < cookTotal[lane]) {
                    continue;
                }
                cookTime[lane] = 0;
                ItemStack input = items.get(SLOT_INPUT_START + lane);
                ItemStack result = recipe.value().assemble(new SingleRecipeInput(input));
                if (insertOutput(result)) {
                    input.shrink(1);
                    recipesUsed.addTo(recipe.id(), 1);
                    changed = true;
                }
            }
            litTime = Math.max(0, litTime - Math.max(1, readyLanes.size()));
        } else {
            for (int lane = 0; lane < MAX_LANES; lane++) {
                if (cookTime[lane] > 0) {
                    cookTime[lane] = Math.clamp(cookTime[lane] - 2, 0, Math.max(0, cookTotal[lane]));
                }
            }
        }

        boolean isLit = litTime > 0;
        if (wasLit != isLit) {
            state = state.setValue(MegaFurnaceStates.LIT, isLit);
            level.setBlock(pos, state, Block.UPDATE_ALL);
            changed = true;
        }
        if (changed) {
            setChanged(level, pos, state);
        }
    }

    /** One pull/push pass against the network. Returns true when anything moved. */
    private boolean exchangeWithNetwork(ServerLevel level) {
        if (!needsNetwork(level)) {
            return false;
        }
        FurnaceNetworkStorage network = findNetwork(level);
        if (network == null) {
            return false;
        }
        boolean moved = pushOutput(network);
        if (filterItems(items.get(SLOT_FILTER)).isEmpty()) {
            moved |= pushInputs(network);
        } else {
            moved |= pullFuel(network);
            moved |= pullInputs(level, network);
        }
        return moved;
    }

    private boolean needsNetwork(ServerLevel level) {
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            if (!items.get(SLOT_OUTPUT_START + i).isEmpty()) {
                return true;
            }
        }
        if (filterItems(items.get(SLOT_FILTER)).isEmpty()) {
            for (int lane = 0; lane < lanes(); lane++) {
                if (!items.get(SLOT_INPUT_START + lane).isEmpty()) {
                    return true;
                }
            }
            return false;
        }
        ItemStack fuel = items.get(SLOT_FUEL);
        if (fuel.isEmpty() || (fuel.is(FUEL_TAG) && fuel.getCount() < Math.min(FUEL_TARGET, fuel.getMaxStackSize()))) {
            return true;
        }
        for (int lane = 0; lane < lanes(); lane++) {
            if (items.get(SLOT_INPUT_START + lane).getCount() < INPUT_TARGET) {
                return true;
            }
        }
        return false;
    }

    private boolean pushInputs(FurnaceNetworkStorage network) {
        boolean moved = false;
        for (int lane = 0; lane < lanes(); lane++) {
            int slot = SLOT_INPUT_START + lane;
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = network.insert(stack);
            if (leftover.getCount() != stack.getCount()) {
                items.set(slot, leftover.isEmpty() ? ItemStack.EMPTY : leftover);
                if (leftover.isEmpty()) {
                    cookTime[lane] = 0;
                }
                moved = true;
            }
        }
        return moved;
    }

    private boolean pushOutput(FurnaceNetworkStorage network) {
        boolean moved = false;
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            int slot = SLOT_OUTPUT_START + i;
            ItemStack stack = items.get(slot);
            if (stack.isEmpty()) {
                continue;
            }
            ItemStack leftover = network.insert(stack);
            if (leftover.getCount() != stack.getCount()) {
                items.set(slot, leftover.isEmpty() ? ItemStack.EMPTY : leftover);
                moved = true;
            }
        }
        return moved;
    }

    private boolean pullFuel(FurnaceNetworkStorage network) {
        ItemStack fuel = items.get(SLOT_FUEL);
        Ingredient wanted;
        if (fuel.isEmpty()) {
            Optional<HolderSet.Named<Item>> tag = BuiltInRegistries.ITEM.get(FUEL_TAG);
            if (tag.isEmpty() || tag.get().size() == 0) {
                return false;
            }
            wanted = Ingredient.of(tag.get());
        } else if (fuel.is(FUEL_TAG)) {
            wanted = Ingredient.of(fuel.getItem());
        } else {
            return false;
        }
        int target = Math.min(FUEL_TARGET, fuel.isEmpty() ? FUEL_TARGET : fuel.getMaxStackSize());
        int need = target - fuel.getCount();
        if (need <= 0) {
            return false;
        }
        ItemStack pulled = network.extractMatching(wanted, need);
        if (pulled.isEmpty()) {
            return false;
        }
        if (fuel.isEmpty()) {
            items.set(SLOT_FUEL, pulled);
        } else {
            fuel.grow(pulled.getCount());
        }
        return true;
    }

    private boolean pullInputs(ServerLevel level, FurnaceNetworkStorage network) {
        List<Item> wanted = new ArrayList<>();
        for (Item item : filterItems(items.get(SLOT_FILTER))) {
            if (isSmeltable(level, item)) {
                wanted.add(item);
            }
        }
        if (wanted.isEmpty()) {
            return false;
        }
        boolean moved = false;
        for (int lane = 0; lane < lanes(); lane++) {
            int slot = SLOT_INPUT_START + lane;
            ItemStack input = items.get(slot);
            if (input.isEmpty()) {
                for (Item item : wanted) {
                    ItemStack pulled = network.extractMatching(Ingredient.of(item), Math.min(INPUT_TARGET, item.getDefaultMaxStackSize()));
                    if (!pulled.isEmpty()) {
                        items.set(slot, pulled);
                        cookTime[lane] = 0;
                        moved = true;
                        break;
                    }
                }
            } else if (wanted.contains(input.getItem())) {
                int need = Math.min(INPUT_TARGET, input.getMaxStackSize()) - input.getCount();
                if (need > 0) {
                    ItemStack pulled = network.extractMatching(Ingredient.of(input.getItem()), need);
                    if (!pulled.isEmpty() && ItemStack.isSameItemSameComponents(pulled, input)) {
                        input.grow(pulled.getCount());
                        moved = true;
                    } else if (!pulled.isEmpty()) {
                        // Same item with other components: give it back rather than mixing stacks.
                        network.insert(pulled);
                    }
                }
            }
        }
        return moved;
    }

    private boolean isSmeltable(ServerLevel level, Item item) {
        return level.recipeAccess()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(item)), level)
                .isPresent();
    }

    private boolean outputFits(ItemStack result) {
        int remaining = result.getCount();
        for (int i = 0; i < OUTPUT_SLOTS && remaining > 0; i++) {
            ItemStack existing = items.get(SLOT_OUTPUT_START + i);
            if (existing.isEmpty()) {
                remaining -= result.getMaxStackSize();
            } else if (ItemStack.isSameItemSameComponents(existing, result)) {
                remaining -= existing.getMaxStackSize() - existing.getCount();
            }
        }
        return remaining <= 0;
    }

    private boolean insertOutput(ItemStack result) {
        if (!outputFits(result)) {
            return false;
        }
        ItemStack remaining = result.copy();
        for (int pass = 0; pass < 2 && !remaining.isEmpty(); pass++) {
            for (int i = 0; i < OUTPUT_SLOTS && !remaining.isEmpty(); i++) {
                int slot = SLOT_OUTPUT_START + i;
                ItemStack existing = items.get(slot);
                if (pass == 0 && !existing.isEmpty() && ItemStack.isSameItemSameComponents(existing, remaining)) {
                    int move = Math.min(existing.getMaxStackSize() - existing.getCount(), remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                } else if (pass == 1 && existing.isEmpty()) {
                    items.set(slot, remaining.copy());
                    remaining = ItemStack.EMPTY;
                }
            }
        }
        return true;
    }

    private int burnDuration(ServerLevel level, ItemStack fuel) {
        return ResolvableInt.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(level), 0);
    }

    private float speedMultiplier(ServerLevel level, ItemStack fuel) {
        return ResolvableFloat.getFromItem(fuel, DataComponents.COOKING_FUEL, CookingFuel::speedMultiplier, getLootContext(level), 1.0F);
    }

    private int totalCookTime(RecipeHolder<SmeltingRecipe> recipe) {
        int time = recipe.value().cookingTime();
        return speedMultiplier > 0.0F ? (int) Math.ceil(time / speedMultiplier) : time;
    }

    private void consumeFuel(ServerLevel level, BlockPos pos, ItemStack fuel) {
        ItemStackTemplate remainder = fuel.getItem().getCraftingRemainder();
        ItemStack newFuel = fuel;
        fuel.shrink(1);
        if (remainder != null) {
            if (fuel.isEmpty()) {
                newFuel = remainder.create();
            } else {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), remainder.create());
            }
        }
        items.set(SLOT_FUEL, newFuel);
    }

    // --- Experience ---------------------------------------------------------

    /** Grants banked recipes and experience orbs to {@code player} (on output take and on open). */
    public void awardUsedRecipesAndPopExperience(ServerPlayer player) {
        List<RecipeHolder<?>> recipes = popExperience(player.level(), player.position());
        player.awardRecipes(recipes);
        for (RecipeHolder<?> recipe : recipes) {
            player.triggerRecipeCrafted(recipe, items);
        }
    }

    private List<RecipeHolder<?>> popExperience(ServerLevel level, Vec3 position) {
        List<RecipeHolder<?>> recipes = new ArrayList<>();
        for (Reference2IntMap.Entry<ResourceKey<Recipe<?>>> entry : recipesUsed.reference2IntEntrySet()) {
            level.recipeAccess().byKey(entry.getKey()).ifPresent(recipe -> {
                recipes.add(recipe);
                if (recipe.value() instanceof SmeltingRecipe smelting) {
                    float total = entry.getIntValue() * smelting.experience();
                    int xp = Mth.floor(total);
                    float fraction = Mth.frac(total);
                    if (fraction != 0.0F && level.getRandom().nextFloat() < fraction) {
                        xp++;
                    }
                    ExperienceOrb.award(level, position, xp);
                }
            });
        }
        recipesUsed.clear();
        setChanged();
        return recipes;
    }

    /** Contents always travel on the item (pickup, wrench, drops); only banked experience is released here. */
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level instanceof ServerLevel serverLevel && !recipesUsed.isEmpty()) {
            popExperience(serverLevel, Vec3.atCenterOf(pos));
        }
    }

    // --- Container ----------------------------------------------------------

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        ItemStack old = items.get(slot);
        boolean same = !stack.isEmpty() && ItemStack.isSameItemSameComponents(old, stack);
        super.setItem(slot, stack);
        if (MegaFurnaceLayout.isInputSlot(slot) && !same) {
            cookTime[slot - SLOT_INPUT_START] = 0;
        }
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == SLOT_FILTER) {
            return isFilterItem(stack);
        }
        if (isFilterItem(stack) || isForbiddenItem(stack) || MegaFurnaceLayout.isOutputSlot(slot)) {
            return false;
        }
        if (slot == SLOT_FUEL) {
            return stack.has(DataComponents.COOKING_FUEL) || (stack.is(Items.BUCKET) && !items.get(SLOT_FUEL).is(Items.BUCKET));
        }
        return MegaFurnaceLayout.isInputSlot(slot) && slot - SLOT_INPUT_START < lanes();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        if (isLocked()) {
            return NO_SLOTS;
        }
        if (side == Direction.DOWN) {
            return DOWN_SLOTS;
        }
        if (side == Direction.UP) {
            return IntStream.range(SLOT_INPUT_START, SLOT_INPUT_START + lanes()).toArray();
        }
        return FUEL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return side == Direction.DOWN && MegaFurnaceLayout.isOutputSlot(slot);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable(MegaFurnaceStates.translationKey(getTier()));
    }

    @Override
    protected AbstractContainerMenu createMenu(int containerId, Inventory inventory) {
        return new MegaFurnaceMenu(menuType(), containerId, inventory, this, dataAccess, this::isFilterItem);
    }

    // --- Persistence / item components -------------------------------------

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        int[] times = input.getIntArray("CookTimes").orElse(new int[0]);
        int[] totals = input.getIntArray("CookTotals").orElse(new int[0]);
        for (int i = 0; i < MAX_LANES; i++) {
            cookTime[i] = i < times.length ? times[i] : 0;
            cookTotal[i] = i < totals.length ? totals[i] : 0;
        }
        litTime = input.getIntOr("LitTime", 0);
        litDuration = input.getIntOr("LitDuration", 0);
        speedMultiplier = input.getFloatOr("SpeedMultiplier", 1.0F);
        passcode = MegaLock.normalize(input.getStringOr("Passcode", ""));
        locked = input.getBooleanOr("Locked", false) && !passcode.isEmpty();
        trimColor = input.getIntOr("TrimColor", -1);
        recipesUsed.clear();
        recipesUsed.putAll(input.read("RecipesUsed", RECIPES_USED_CODEC).orElse(Map.of()));
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        output.putIntArray("CookTimes", cookTime.clone());
        output.putIntArray("CookTotals", cookTotal.clone());
        output.putInt("LitTime", litTime);
        output.putInt("LitDuration", litDuration);
        output.putFloat("SpeedMultiplier", speedMultiplier);
        output.putString("Passcode", passcode);
        output.putBoolean("Locked", locked);
        output.putInt("TrimColor", trimColor);
        output.store("RecipesUsed", RECIPES_USED_CODEC, recipesUsed);
    }

    /** Reads contents, name, and dye; loaders add their lock component on top. */
    @Override
    protected void applyImplicitComponents(DataComponentGetter components) {
        super.applyImplicitComponents(components);
        DyedItemColor dyed = components.get(DataComponents.DYED_COLOR);
        trimColor = dyed != null ? dyed.rgb() : -1;
        if (level != null && !level.isClientSide()) {
            setChangedAndSync();
        }
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (hasTrimColor()) {
            components.set(DataComponents.DYED_COLOR, new DyedItemColor(trimColor));
        }
    }

    /** Item for this furnace: tier block state plus contents, name, dye, and lock. */
    public ItemStack toItemStack(Item item) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.BLOCK_STATE, MegaFurnaceStates.stateFor(getTier()));
        stack.applyComponents(collectComponents());
        return stack;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    protected void setChangedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Client-side tint and lock flags only; contents never leave the server outside the menu. */
    @Override
    public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("TrimColor", trimColor);
        tag.putString("Passcode", hasPasscode() ? "?" : "");
        tag.putBoolean("Locked", isLocked());
        return tag;
    }
}
