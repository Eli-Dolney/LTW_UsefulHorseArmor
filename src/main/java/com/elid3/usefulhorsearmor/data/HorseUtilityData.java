package com.elid3.usefulhorsearmor.data;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.neoforged.neoforge.common.util.INBTSerializable;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class HorseUtilityData implements INBTSerializable<CompoundTag> {
    public static final int MODULE_SLOTS = 8;
    public static final int CARGO_SLOTS = 36;

    private final ItemStackHandler modules = new ModuleHandler();
    private final ItemStackHandler cargo = new ItemStackHandler(CARGO_SLOTS);
    private final ItemStackHandler smelter = new ItemStackHandler(3);
    private LightMode lightMode = LightMode.OFF;
    private int burnTime;
    private int burnTimeTotal;
    private int cookTime;
    private int cookTimeTotal = 200;

    public ItemStackHandler modules() { return modules; }
    public ItemStackHandler cargo() { return cargo; }
    public ItemStackHandler smelter() { return smelter; }
    public LightMode lightMode() { return lightMode; }
    public int burnTime() { return burnTime; }
    public int burnTimeTotal() { return burnTimeTotal; }
    public int cookTime() { return cookTime; }
    public int cookTimeTotal() { return cookTimeTotal; }

    public void setBurnTime(int value) { burnTime = value; }
    public void setBurnTimeTotal(int value) { burnTimeTotal = value; }
    public void setCookTime(int value) { cookTime = value; }
    public void setCookTimeTotal(int value) { cookTimeTotal = value; }
    public void setLightModeOrdinal(int ordinal) {
        lightMode = LightMode.values()[Math.floorMod(ordinal, LightMode.values().length)];
    }

    public LightMode cycleLightMode() {
        lightMode = lightMode.next();
        return lightMode;
    }

    public boolean hasBlock(Block block) {
        for (int slot = 0; slot < modules.getSlots(); slot++) {
            if (modules.getStackInSlot(slot).is(block.asItem())) return true;
        }
        return false;
    }

    public boolean hasCrafting() { return hasBlock(Blocks.CRAFTING_TABLE); }
    public boolean hasFurnace() {
        return hasBlock(Blocks.FURNACE) || hasBlock(Blocks.BLAST_FURNACE) || hasBlock(Blocks.SMOKER);
    }
    public boolean hasLantern() { return hasBlock(Blocks.LANTERN) || hasBlock(Blocks.SOUL_LANTERN); }
    public boolean hasHayBale() { return hasBlock(Blocks.HAY_BLOCK); }

    public int availableCargoSlots() {
        int containers = 0;
        for (int slot = 0; slot < modules.getSlots(); slot++) {
            if (isStorageModule(modules.getStackInSlot(slot))) containers++;
        }
        return Math.min(CARGO_SLOTS, containers * 9);
    }

    public boolean canRemoveStorageModule(int moduleSlot) {
        ItemStack module = modules.getStackInSlot(moduleSlot);
        if (!isStorageModule(module)) return true;
        int remainingCapacity = Math.max(0, availableCargoSlots() - 9);
        for (int slot = remainingCapacity; slot < cargo.getSlots(); slot++) {
            if (!cargo.getStackInSlot(slot).isEmpty()) return false;
        }
        return true;
    }

    public boolean smelterIsEmpty() {
        for (int slot = 0; slot < smelter.getSlots(); slot++) {
            if (!smelter.getStackInSlot(slot).isEmpty()) return false;
        }
        return true;
    }

    public static boolean isModule(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return isStorageModule(stack)
                || stack.is(Blocks.CRAFTING_TABLE.asItem())
                || stack.is(Blocks.FURNACE.asItem())
                || stack.is(Blocks.BLAST_FURNACE.asItem())
                || stack.is(Blocks.SMOKER.asItem())
                || stack.is(Blocks.LANTERN.asItem())
                || stack.is(Blocks.SOUL_LANTERN.asItem())
                || stack.is(Blocks.HAY_BLOCK.asItem());
    }

    public static boolean isStorageModule(ItemStack stack) {
        if (stack.is(Blocks.CHEST.asItem()) || stack.is(Blocks.TRAPPED_CHEST.asItem()) || stack.is(Blocks.BARREL.asItem())) {
            return true;
        }
        return stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof ShulkerBoxBlock;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.put("Modules", modules.serializeNBT(provider));
        tag.put("Cargo", cargo.serializeNBT(provider));
        tag.put("Smelter", smelter.serializeNBT(provider));
        tag.putString("LightMode", lightMode.name());
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnTimeTotal", burnTimeTotal);
        tag.putInt("CookTime", cookTime);
        tag.putInt("CookTimeTotal", cookTimeTotal);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        modules.deserializeNBT(provider, tag.getCompound("Modules"));
        cargo.deserializeNBT(provider, tag.getCompound("Cargo"));
        smelter.deserializeNBT(provider, tag.getCompound("Smelter"));
        try {
            lightMode = LightMode.valueOf(tag.getString("LightMode"));
        } catch (IllegalArgumentException ignored) {
            lightMode = LightMode.OFF;
        }
        burnTime = tag.getInt("BurnTime");
        burnTimeTotal = tag.getInt("BurnTimeTotal");
        cookTime = tag.getInt("CookTime");
        cookTimeTotal = Math.max(1, tag.getInt("CookTimeTotal"));
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private RecipeHolder<? extends AbstractCookingRecipe> findRecipe(Horse horse, ItemStack input) {
        List<RecipeType<? extends AbstractCookingRecipe>> types = new ArrayList<>();
        if (hasBlock(Blocks.BLAST_FURNACE)) types.add(RecipeType.BLASTING);
        if (hasBlock(Blocks.SMOKER)) types.add(RecipeType.SMOKING);
        if (hasBlock(Blocks.FURNACE)) types.add(RecipeType.SMELTING);

        SingleRecipeInput recipeInput = new SingleRecipeInput(input);
        for (RecipeType type : types) {
            Optional<RecipeHolder<? extends AbstractCookingRecipe>> recipe =
                    (Optional) horse.level().getRecipeManager().getRecipeFor(type, recipeInput, horse.level());
            if (recipe.isPresent()) return recipe.get();
        }
        return null;
    }

    public void tickSmelter(Horse horse) {
        if (!hasFurnace()) return;
        if (burnTime > 0) burnTime--;

        ItemStack input = smelter.getStackInSlot(0);
        ItemStack fuel = smelter.getStackInSlot(1);
        RecipeHolder<? extends AbstractCookingRecipe> recipe = input.isEmpty() ? null : findRecipe(horse, input);
        ItemStack result = recipe == null ? ItemStack.EMPTY
                : recipe.value().assemble(new SingleRecipeInput(input), horse.level().registryAccess());
        ItemStack output = smelter.getStackInSlot(2);
        boolean canCook = !result.isEmpty()
                && (output.isEmpty() || ItemStack.isSameItemSameComponents(output, result))
                && output.getCount() + result.getCount() <= result.getMaxStackSize();

        if (burnTime == 0 && canCook && !fuel.isEmpty()) {
            int fuelTime = fuel.getBurnTime(recipe.value().getType());
            if (fuelTime > 0) {
                burnTime = fuelTime;
                burnTimeTotal = fuelTime;
                ItemStack remainder = fuel.getCraftingRemainingItem();
                fuel.shrink(1);
                if (fuel.isEmpty() && !remainder.isEmpty()) smelter.setStackInSlot(1, remainder);
            }
        }

        if (burnTime > 0 && canCook) {
            cookTimeTotal = Math.max(1, recipe.value().getCookingTime());
            cookTime++;
            if (cookTime >= cookTimeTotal) {
                if (output.isEmpty()) {
                    smelter.setStackInSlot(2, result.copy());
                } else {
                    output.grow(result.getCount());
                    smelter.setStackInSlot(2, output);
                }
                input.shrink(1);
                cookTime = 0;
            }
        } else if (cookTime > 0) {
            cookTime = Math.max(0, cookTime - 2);
        }
    }

    private static final class ModuleHandler extends ItemStackHandler {
        private ModuleHandler() { super(MODULE_SLOTS); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) { return isModule(stack); }

        @Override
        public int getSlotLimit(int slot) { return 1; }
    }
}
