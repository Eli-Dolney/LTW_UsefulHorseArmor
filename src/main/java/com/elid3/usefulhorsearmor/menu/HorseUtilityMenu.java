package com.elid3.usefulhorsearmor.menu;

import java.util.Optional;

import com.elid3.usefulhorsearmor.HorseArmorTier;
import com.elid3.usefulhorsearmor.UsefulHorseArmor;
import com.elid3.usefulhorsearmor.data.HorseUtilityData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

public final class HorseUtilityMenu extends AbstractContainerMenu {
    public static final int WIDTH = 380;
    public static final int HEIGHT = 204;
    private static final int CRAFT_RESULT = 0;
    public static final int CRAFT_START = 1;
    public static final int FURNACE_START = 10;
    public static final int MODULE_START = 13;
    public static final int CARGO_START = 21;
    private static final int PLAYER_START = 57;

    private final Player player;
    private final Horse horse;
    private final HorseUtilityData data;
    private final CraftingContainer crafting = new TransientCraftingContainer(this, 3, 3);
    private final ResultContainer craftResult = new ResultContainer();

    public static HorseUtilityMenu fromNetwork(int containerId, Inventory inventory, RegistryFriendlyByteBuf buffer) {
        Entity entity = inventory.player.level().getEntity(buffer.readVarInt());
        return new HorseUtilityMenu(containerId, inventory, entity instanceof Horse found ? found : null);
    }

    public HorseUtilityMenu(int containerId, Inventory inventory, Horse horse) {
        super(UsefulHorseArmor.HORSE_UTILITY_MENU.get(), containerId);
        this.player = inventory.player;
        this.horse = horse;
        this.data = horse == null ? new HorseUtilityData() : horse.getData(UsefulHorseArmor.HORSE_DATA);

        addSlot(new UtilityResultSlot(player, crafting, craftResult, 0, 146, 52));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 3; column++) {
                addSlot(new CraftSlot(crafting, column + row * 3, 78 + column * 18, 34 + row * 18));
            }
        }

        addSlot(new FurnaceSlot(data.smelter(), 0, 204, 34));
        addSlot(new FuelSlot(data.smelter(), 1, 204, 70));
        addSlot(new FurnaceOutputSlot(data.smelter(), 2, 246, 52));

        for (int slot = 0; slot < HorseUtilityData.MODULE_SLOTS; slot++) {
            boolean right = slot >= 4;
            int sideIndex = slot % 4;
            addSlot(new ModuleSlot(slot, right ? 352 : 10, 34 + sideIndex * 18));
        }

        for (int row = 0; row < 4; row++) {
            for (int column = 0; column < 9; column++) {
                int slot = column + row * 9;
                addSlot(new CargoSlot(slot, 28 + column * 18, 126 + row * 18));
            }
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 210 + column * 18, 126 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 210 + column * 18, 184));
        }

        addDataSlot(new FieldDataSlot(data::burnTime, data::setBurnTime));
        addDataSlot(new FieldDataSlot(data::burnTimeTotal, data::setBurnTimeTotal));
        addDataSlot(new FieldDataSlot(data::cookTime, data::setCookTime));
        addDataSlot(new FieldDataSlot(data::cookTimeTotal, data::setCookTimeTotal));
        addDataSlot(new FieldDataSlot(() -> data.lightMode().ordinal(), data::setLightModeOrdinal));
    }

    public Horse horse() { return horse; }
    public HorseUtilityData data() { return data; }

    public int burnPixels() {
        return data.burnTimeTotal() <= 0 ? 0 : data.burnTime() * 13 / data.burnTimeTotal();
    }

    public int cookPixels() {
        return data.cookTimeTotal() <= 0 ? 0 : data.cookTime() * 24 / data.cookTimeTotal();
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        if (container != crafting || player.level().isClientSide || !data.hasCrafting()) return;

        CraftingInput input = crafting.asCraftInput();
        Optional<RecipeHolder<CraftingRecipe>> match = player.level().getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, input, player.level());
        ItemStack result = ItemStack.EMPTY;
        if (match.isPresent() && player instanceof ServerPlayer serverPlayer) {
            RecipeHolder<CraftingRecipe> recipe = match.get();
            if (craftResult.setRecipeUsed(player.level(), serverPlayer, recipe)) {
                result = recipe.value().assemble(input, player.level().registryAccess());
            }
        }
        craftResult.setItem(0, result);
        broadcastChanges();
    }

    @Override
    public boolean stillValid(Player player) {
        if (horse == null) return true;
        return horse.isAlive()
                && HorseArmorTier.of(horse) != HorseArmorTier.NONE
                && player.canInteractWithEntity(horse, 4.0);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack original = slot.getItem();
        ItemStack copy = original.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(original, PLAYER_START, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean moved = moveItemStackTo(original, MODULE_START, MODULE_START + 8, false)
                    || moveItemStackTo(original, FURNACE_START, FURNACE_START + 2, false)
                    || moveItemStackTo(original, CARGO_START, CARGO_START + 36, false)
                    || moveItemStackTo(original, CRAFT_START, CRAFT_START + 9, false);
            if (!moved) return ItemStack.EMPTY;
        }

        if (original.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (original.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, original);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        clearContainer(player, crafting);
    }

    private boolean moduleCanBeRemoved(int slot) {
        ItemStack module = data.modules().getStackInSlot(slot);
        if (!data.canRemoveStorageModule(slot)) return false;
        if (module.is(Blocks.CRAFTING_TABLE.asItem()) && !crafting.isEmpty()) return false;
        if ((module.is(Blocks.FURNACE.asItem()) || module.is(Blocks.BLAST_FURNACE.asItem()) || module.is(Blocks.SMOKER.asItem()))
                && onlyOneFurnaceModule() && !data.smelterIsEmpty()) return false;
        return true;
    }

    private boolean onlyOneFurnaceModule() {
        int count = 0;
        for (int slot = 0; slot < data.modules().getSlots(); slot++) {
            ItemStack stack = data.modules().getStackInSlot(slot);
            if (stack.is(Blocks.FURNACE.asItem()) || stack.is(Blocks.BLAST_FURNACE.asItem()) || stack.is(Blocks.SMOKER.asItem())) count++;
        }
        return count <= 1;
    }

    private final class UtilityResultSlot extends ResultSlot {
        private UtilityResultSlot(Player player, CraftingContainer crafting, ResultContainer result, int slot, int x, int y) {
            super(player, crafting, result, slot, x, y);
        }
        @Override public boolean isActive() { return data.hasCrafting(); }
        @Override public boolean mayPickup(Player player) { return isActive() && super.mayPickup(player); }
    }

    private final class CraftSlot extends Slot {
        private CraftSlot(Container container, int slot, int x, int y) { super(container, slot, x, y); }
        @Override public boolean isActive() { return data.hasCrafting(); }
        @Override public boolean mayPlace(ItemStack stack) { return isActive(); }
        @Override public boolean mayPickup(Player player) { return isActive(); }
    }

    private class FurnaceSlot extends SlotItemHandler {
        private FurnaceSlot(net.neoforged.neoforge.items.IItemHandler handler, int slot, int x, int y) { super(handler, slot, x, y); }
        @Override public boolean isActive() { return data.hasFurnace(); }
        @Override public boolean mayPlace(ItemStack stack) { return isActive() && super.mayPlace(stack); }
        @Override public boolean mayPickup(Player player) { return isActive(); }
    }

    private final class FuelSlot extends FurnaceSlot {
        private FuelSlot(net.neoforged.neoforge.items.IItemHandler handler, int slot, int x, int y) { super(handler, slot, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return isActive() && AbstractFurnaceBlockEntity.isFuel(stack); }
    }

    private final class FurnaceOutputSlot extends FurnaceSlot {
        private FurnaceOutputSlot(net.neoforged.neoforge.items.IItemHandler handler, int slot, int x, int y) { super(handler, slot, x, y); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
    }

    private final class ModuleSlot extends SlotItemHandler {
        private final int moduleSlot;
        private ModuleSlot(int moduleSlot, int x, int y) {
            super(data.modules(), moduleSlot, x, y);
            this.moduleSlot = moduleSlot;
        }
        @Override public boolean isActive() {
            int sideIndex = moduleSlot % 4;
            return horse == null || sideIndex < HorseArmorTier.of(horse).slotsPerSide();
        }
        @Override public boolean mayPlace(ItemStack stack) {
            return isActive() && HorseUtilityData.isModule(stack) && super.mayPlace(stack);
        }
        @Override public boolean mayPickup(Player player) { return isActive() && moduleCanBeRemoved(moduleSlot); }
    }

    private final class CargoSlot extends SlotItemHandler {
        private final int cargoSlot;
        private CargoSlot(int cargoSlot, int x, int y) {
            super(data.cargo(), cargoSlot, x, y);
            this.cargoSlot = cargoSlot;
        }
        @Override public boolean isActive() { return cargoSlot < data.availableCargoSlots(); }
        @Override public boolean mayPlace(ItemStack stack) { return isActive() && super.mayPlace(stack); }
        @Override public boolean mayPickup(Player player) { return isActive(); }
    }

    @FunctionalInterface
    private interface IntSetter { void set(int value); }
    @FunctionalInterface
    private interface IntGetter { int get(); }

    private static final class FieldDataSlot extends DataSlot {
        private final IntGetter getter;
        private final IntSetter setter;
        private FieldDataSlot(IntGetter getter, IntSetter setter) {
            this.getter = getter;
            this.setter = setter;
        }
        @Override public int get() { return getter.get(); }
        @Override public void set(int value) { setter.set(value); }
    }
}
