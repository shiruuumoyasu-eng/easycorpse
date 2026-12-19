package shiruu.easycorpse.inventory;

import com.mojang.datafixers.util.Pair;

import de.maxhenkel.corpse.entities.CorpseEntity;
import de.maxhenkel.corpse.gui.CorpseInventoryContainer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import shiruu.easycorpse.corpse.CorpseData;
import shiruu.easycorpse.registries.EditorMenus;

public final class CorpseEditorMenu extends CorpseInventoryContainer {
    private static final int ARMOR_SLOTS = 4;
    private static final int OFFHAND_SLOT = ARMOR_SLOTS;
    private static final int MAIN_INVENTORY_START = OFFHAND_SLOT + 1;
    private static final int CORPSE_SLOT_COUNT = MAIN_INVENTORY_START + 36;

    public CorpseEditorMenu(int id, Inventory inventory, CorpseEntity corpse) {
        super(id, inventory, corpse, true, false);
        for (int i = 0; i < CORPSE_SLOT_COUNT; i++) {
            var original = slots.get(i);
            final int armorIndex = i;
            var replacement =
                    new Slot(
                            original.container,
                            original.getContainerSlot(),
                            original.x,
                            original.y) {
                        @Override
                        public Pair<ResourceLocation, ResourceLocation> getNoItemIcon() {
                            return original.getNoItemIcon();
                        }

                        @Override
                        public boolean mayPlace(ItemStack stack) {
                            return armorIndex >= ARMOR_SLOTS
                                    || stack.canEquip(armorSlot(armorIndex), inventory.player);
                        }

                        @Override
                        public int getMaxStackSize() {
                            return armorIndex < ARMOR_SLOTS ? 1 : super.getMaxStackSize();
                        }

                        @Override
                        public void setChanged() {
                            super.setChanged();
                            if (!getItem().isEmpty())
                                corpse.getPersistentData().putBoolean(CorpseData.STOCKED, true);
                        }
                    };
            replacement.index = i;
            slots.set(i, replacement);
        }
    }

    private static EquipmentSlot armorSlot(int index) {
        return switch (index) {
            case 0 -> EquipmentSlot.HEAD;
            case 1 -> EquipmentSlot.CHEST;
            case 2 -> EquipmentSlot.LEGS;
            default -> EquipmentSlot.FEET;
        };
    }

    @Override
    public MenuType<?> getType() {
        return EditorMenus.MAIN.get();
    }

    @Override
    public boolean stillValid(Player player) {
        return getCorpse().isAlive()
                && player.level() == getCorpse().level()
                && player.hasPermissions(2);
    }

    @Override
    public void transferItems() {
        Player player = playerInventory.player;
        if (player.level().isClientSide || !stillValid(player)) {
            return;
        }
        for (int slot = 0; slot < CORPSE_SLOT_COUNT; slot++) {
            quickMoveStack(player, slot);
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index < CORPSE_SLOT_COUNT) {
            moved = moveItemStackTo(stack, CORPSE_SLOT_COUNT, slots.size(), true);
        } else {
            var equipment = player.getEquipmentSlotForItem(stack);
            int equipmentIndex =
                    switch (equipment) {
                        case HEAD -> 0;
                        case CHEST -> 1;
                        case LEGS -> 2;
                        case FEET -> 3;
                        case OFFHAND -> OFFHAND_SLOT;
                        default -> -1;
                    };
            moved =
                    equipmentIndex >= 0
                            && slots.get(equipmentIndex).getItem().isEmpty()
                            && moveItemStackTo(stack, equipmentIndex, equipmentIndex + 1, false);
            if (!stack.isEmpty())
                moved =
                        moveItemStackTo(stack, MAIN_INVENTORY_START, CORPSE_SLOT_COUNT, false)
                                || moved;
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
