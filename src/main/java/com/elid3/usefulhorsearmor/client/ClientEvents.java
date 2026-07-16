package com.elid3.usefulhorsearmor.client;

import com.elid3.usefulhorsearmor.UsefulHorseArmor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = UsefulHorseArmor.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ClientEvents {
    private ClientEvents() {}

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(UsefulHorseArmor.HORSE_UTILITY_MENU.get(), HorseUtilityScreen::new);
    }
}
