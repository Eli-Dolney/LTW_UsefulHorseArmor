package com.elid3.usefulhorsearmor;

import java.util.function.Supplier;

import com.elid3.usefulhorsearmor.data.HorseUtilityData;
import com.elid3.usefulhorsearmor.event.HorseEvents;
import com.elid3.usefulhorsearmor.menu.HorseUtilityMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(UsefulHorseArmor.MOD_ID)
public final class UsefulHorseArmor {
    public static final String MOD_ID = "useful_horse_armor";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MOD_ID);

    public static final Supplier<AttachmentType<HorseUtilityData>> HORSE_DATA = ATTACHMENTS.register(
            "horse_utility",
            () -> AttachmentType.serializable(HorseUtilityData::new).build()
    );

    public static final Supplier<MenuType<HorseUtilityMenu>> HORSE_UTILITY_MENU = MENUS.register(
            "horse_utility",
            () -> IMenuTypeExtension.create(HorseUtilityMenu::fromNetwork)
    );

    public UsefulHorseArmor(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        MENUS.register(modBus);

        NeoForge.EVENT_BUS.addListener(HorseEvents::onHorseInteractSpecific);
        NeoForge.EVENT_BUS.addListener(HorseEvents::onHorseInteract);
        NeoForge.EVENT_BUS.addListener(HorseEvents::onHorseTick);
        NeoForge.EVENT_BUS.addListener(HorseEvents::onEntityLeaveLevel);
    }
}
