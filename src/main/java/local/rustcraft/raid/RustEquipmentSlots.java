package local.rustcraft.raid;
import java.util.function.Consumer;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
/** Equipment slots retain the same validation and curse rules as the live player handler. */
final class RustEquipmentSlots {
    static void add(PlayerInventory inventory,Consumer<Slot> add){for(int i=0;i<4;i++){final var original=inventory.player.playerScreenHandler.getSlot(5+i);add.accept(new Slot(inventory,39-i,0,0){
        @Override public int getMaxItemCount(){return 1;}
        @Override public boolean canInsert(ItemStack stack){return original.canInsert(stack);}
        @Override public boolean canTakeItems(PlayerEntity player){return original.canTakeItems(player);}
    });}}
}
