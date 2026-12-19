package shiruu.easycorpse.client;

import de.maxhenkel.corpse.gui.CorpseInventoryContainer;
import de.maxhenkel.corpse.gui.CorpseInventoryScreen;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.registries.EditorMenus;

@EventBusSubscriber(
        modid = EasyCorpse.MOD_ID,
        value = Dist.CLIENT,
        bus = EventBusSubscriber.Bus.MOD)
public final class EditorScreens {
    private EditorScreens() {}

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.<CorpseInventoryContainer, CorpseInventoryScreen>register(
                EditorMenus.MAIN.get(),
                (menu, inventory, title) ->
                        new CorpseInventoryScreen(menu.getCorpse(), inventory, menu, title));
    }
}
