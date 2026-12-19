package shiruu.easycorpse.registries;

import de.maxhenkel.corpse.entities.CorpseEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import shiruu.easycorpse.EasyCorpse;
import shiruu.easycorpse.inventory.CorpseEditorMenu;

public final class EditorMenus {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, EasyCorpse.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<CorpseEditorMenu>> MAIN =
            MENUS.register(
                    "editor",
                    () ->
                            IMenuTypeExtension.create(
                                    (id, inventory, data) ->
                                            new CorpseEditorMenu(
                                                    id, inventory, readCorpse(inventory, data))));

    private EditorMenus() {}

    public static void register(IEventBus modBus) {
        MENUS.register(modBus);
    }

    private static CorpseEntity readCorpse(Inventory inventory, RegistryFriendlyByteBuf data) {
        if (inventory.player.level().getEntity(data.readVarInt()) instanceof CorpseEntity corpse) {
            return corpse;
        }
        throw new IllegalStateException("Corpse is no longer available");
    }
}
