package com.elid3.usefulhorsearmor.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.elid3.usefulhorsearmor.HorseArmorTier;
import com.elid3.usefulhorsearmor.UsefulHorseArmor;
import com.elid3.usefulhorsearmor.data.HorseUtilityData;
import com.elid3.usefulhorsearmor.data.LightMode;
import com.elid3.usefulhorsearmor.menu.HorseUtilityMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

public final class HorseEvents {
    private static final ResourceLocation SPEED_ID = id("tier_speed");
    private static final ResourceLocation STEP_ID = id("tier_step");
    private static final ResourceLocation KNOCKBACK_ID = id("tier_knockback");
    private static final ResourceLocation HEALTH_ID = id("tier_health");
    private static final ResourceLocation JUMP_ID = id("tier_jump");
    private static final ResourceLocation SAFE_FALL_ID = id("tier_safe_fall");
    private static final Map<UUID, List<PlacedLight>> ACTIVE_LIGHTS = new HashMap<>();

    private HorseEvents() {}

    public static void onHorseInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handleHorseInteraction(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getEntity().level().isClientSide));
        }
    }

    public static void onHorseInteract(PlayerInteractEvent.EntityInteract event) {
        if (handleHorseInteraction(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getEntity().level().isClientSide));
        }
    }

    private static boolean handleHorseInteraction(Player player, InteractionHand hand, Entity target) {
        if (!(target instanceof Horse horse) || !player.isShiftKeyDown()) return false;
        boolean owner = horse.getOwnerUUID() != null && horse.getOwnerUUID().equals(player.getUUID());
        if (!horse.isTamed() || (!owner && !player.isCreative())) return false;

        HorseArmorTier tier = HorseArmorTier.of(horse);
        if (tier == HorseArmorTier.NONE) return false;
        if (horse.level().isClientSide) return true;

        HorseUtilityData data = horse.getData(UsefulHorseArmor.HORSE_DATA);
        ItemStack held = player.getItemInHand(hand);
        if (data.hasLantern() && isLantern(held)) {
            LightMode mode = data.cycleLightMode();
            player.displayClientMessage(
                    Component.translatable("message.useful_horse_armor.light_mode", mode.name()), true);
            return true;
        }

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(
                    new SimpleMenuProvider(
                            (containerId, inventory, menuPlayer) -> new HorseUtilityMenu(containerId, inventory, horse),
                            Component.translatable("screen.useful_horse_armor.title")
                    ),
                    buffer -> buffer.writeVarInt(horse.getId())
            );
        }
        return true;
    }
    public static void onHorseTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Horse horse) || horse.level().isClientSide) return;
        HorseArmorTier tier = HorseArmorTier.of(horse);

        if (tier == HorseArmorTier.NONE && !horse.hasData(UsefulHorseArmor.HORSE_DATA)) {
            if (horse.tickCount % 20 == 0) clearBuffs(horse);
            if (horse.tickCount % 5 == 0) clearLights(horse.getUUID());
            return;
        }

        HorseUtilityData data = horse.getData(UsefulHorseArmor.HORSE_DATA);
        if (tier != HorseArmorTier.NONE) data.tickSmelter(horse);

        if (horse.tickCount % 20 == 0) {
            enforceCapacity(horse, tier, data);
            applyBuffs(horse, tier, data);
        }
        if (horse.tickCount % 5 == 0) updateLights(horse, tier, data);
    }

    public static void onEntityLeaveLevel(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof Horse horse && !event.getLevel().isClientSide()) {
            clearLights(horse.getUUID());
        }
    }

    private static void enforceCapacity(Horse horse, HorseArmorTier tier, HorseUtilityData data) {
        for (int slot = 0; slot < data.modules().getSlots(); slot++) {
            if (slot % 4 >= tier.slotsPerSide()) dropSlot(horse, data.modules(), slot);
        }
        int cargoCapacity = data.availableCargoSlots();
        for (int slot = cargoCapacity; slot < data.cargo().getSlots(); slot++) dropSlot(horse, data.cargo(), slot);
        if (!data.hasFurnace()) {
            for (int slot = 0; slot < data.smelter().getSlots(); slot++) dropSlot(horse, data.smelter(), slot);
        }
        if (!data.hasLantern() && data.lightMode() != LightMode.OFF) data.setLightModeOrdinal(LightMode.OFF.ordinal());
    }

    private static void dropSlot(Horse horse, net.neoforged.neoforge.items.ItemStackHandler handler, int slot) {
        ItemStack stack = handler.extractItem(slot, handler.getStackInSlot(slot).getCount(), false);
        if (!stack.isEmpty()) horse.spawnAtLocation(stack);
    }

    private static void applyBuffs(Horse horse, HorseArmorTier tier, HorseUtilityData data) {
        if (tier == HorseArmorTier.NONE) {
            clearBuffs(horse);
            return;
        }
        updateModifier(horse, Attributes.MOVEMENT_SPEED, SPEED_ID, tier.speedBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        updateModifier(horse, Attributes.STEP_HEIGHT, STEP_ID, tier.stepBonus(), AttributeModifier.Operation.ADD_VALUE);
        updateModifier(horse, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID, tier.knockbackBonus(), AttributeModifier.Operation.ADD_VALUE);
        updateModifier(horse, Attributes.MAX_HEALTH, HEALTH_ID, tier.healthBonus(), AttributeModifier.Operation.ADD_VALUE);
        updateModifier(horse, Attributes.JUMP_STRENGTH, JUMP_ID, tier.jumpBonus(), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        updateModifier(horse, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_ID,
                tier == HorseArmorTier.DIAMOND ? 6.0 : tier == HorseArmorTier.GOLD ? 3.0 : 0.0,
                AttributeModifier.Operation.ADD_VALUE);

        if (tier == HorseArmorTier.GOLD || data.hasHayBale()) {
            horse.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, false, false, false));
        }
        if (tier == HorseArmorTier.DIAMOND) {
            horse.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60, 0, false, false, false));
        }
    }

    private static void clearBuffs(Horse horse) {
        removeModifier(horse, Attributes.MOVEMENT_SPEED, SPEED_ID);
        removeModifier(horse, Attributes.STEP_HEIGHT, STEP_ID);
        removeModifier(horse, Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_ID);
        removeModifier(horse, Attributes.MAX_HEALTH, HEALTH_ID);
        removeModifier(horse, Attributes.JUMP_STRENGTH, JUMP_ID);
        removeModifier(horse, Attributes.SAFE_FALL_DISTANCE, SAFE_FALL_ID);
    }

    private static void updateModifier(Horse horse, Holder<Attribute> attribute, ResourceLocation id,
            double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = horse.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (amount != 0.0) instance.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    private static void removeModifier(Horse horse, Holder<Attribute> attribute, ResourceLocation id) {
        AttributeInstance instance = horse.getAttribute(attribute);
        if (instance != null) instance.removeModifier(id);
    }

    private static void updateLights(Horse horse, HorseArmorTier tier, HorseUtilityData data) {
        clearLights(horse.getUUID());
        if (tier == HorseArmorTier.NONE || !data.hasLantern() || data.lightMode() == LightMode.OFF
                || !(horse.level() instanceof ServerLevel level)) return;

        List<BlockPos> positions = data.lightMode() == LightMode.HEADLIGHTS
                ? headlightPositions(horse, tier)
                : haloPositions(horse, tier);
        List<PlacedLight> placed = new ArrayList<>();
        for (BlockPos pos : positions) {
            if (!level.hasChunkAt(pos)) continue;
            BlockState oldState = level.getBlockState(pos);
            boolean water = oldState.getFluidState().is(FluidTags.WATER) && oldState.getFluidState().isSource();
            if (!oldState.isAir() && !water) continue;
            BlockState light = Blocks.LIGHT.defaultBlockState()
                    .setValue(LightBlock.LEVEL, tier.lightLevel())
                    .setValue(LightBlock.WATERLOGGED, water);
            if (level.setBlock(pos, light, Block.UPDATE_CLIENTS)) placed.add(new PlacedLight(level, pos.immutable(), water));
        }
        if (!placed.isEmpty()) ACTIVE_LIGHTS.put(horse.getUUID(), placed);
    }

    private static List<BlockPos> headlightPositions(Horse horse, HorseArmorTier tier) {
        List<BlockPos> positions = new ArrayList<>();
        double yaw = Math.toRadians(horse.getYRot());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = forwardZ;
        double rightZ = -forwardX;
        for (int distance = 1; distance <= tier.beamLength(); distance++) {
            double centerX = horse.getX() + forwardX * distance;
            double centerZ = horse.getZ() + forwardZ * distance;
            double spread = Math.min(2.5, 0.65 + distance * 0.08);
            positions.add(BlockPos.containing(centerX, horse.getY() + 1.0, centerZ));
            positions.add(BlockPos.containing(centerX + rightX * spread, horse.getY() + 1.0, centerZ + rightZ * spread));
            positions.add(BlockPos.containing(centerX - rightX * spread, horse.getY() + 1.0, centerZ - rightZ * spread));
        }
        return positions;
    }

    private static List<BlockPos> haloPositions(Horse horse, HorseArmorTier tier) {
        List<BlockPos> positions = new ArrayList<>();
        double overheadY = horse.getY() + 5.0;
        positions.add(BlockPos.containing(horse.getX(), overheadY, horse.getZ()));
        for (int radius = 3; radius <= tier.haloRadius(); radius += 3) {
            int points = Math.max(8, radius * 2);
            for (int point = 0; point < points; point++) {
                double angle = Math.PI * 2.0 * point / points;
                positions.add(BlockPos.containing(
                        horse.getX() + Math.cos(angle) * radius,
                        overheadY,
                        horse.getZ() + Math.sin(angle) * radius));
            }
        }
        return positions;
    }
    private static void clearLights(UUID horseId) {
        List<PlacedLight> lights = ACTIVE_LIGHTS.remove(horseId);
        if (lights == null) return;
        for (PlacedLight light : lights) {
            if (!light.level().hasChunkAt(light.pos())) continue;
            if (!light.level().getBlockState(light.pos()).is(Blocks.LIGHT)) continue;
            light.level().setBlock(light.pos(),
                    light.waterlogged() ? Fluids.WATER.defaultFluidState().createLegacyBlock() : Blocks.AIR.defaultBlockState(),
                    Block.UPDATE_CLIENTS);
        }
    }

    private static boolean isLantern(ItemStack stack) {
        return stack.is(Blocks.LANTERN.asItem()) || stack.is(Blocks.SOUL_LANTERN.asItem());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(UsefulHorseArmor.MOD_ID, path);
    }

    private record PlacedLight(ServerLevel level, BlockPos pos, boolean waterlogged) {}
}
