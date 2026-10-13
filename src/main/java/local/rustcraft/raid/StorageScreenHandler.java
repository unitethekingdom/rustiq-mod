package local.rustcraft.raid;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
public final class StorageScreenHandler extends ScreenHandler {
    public final Inventory storage;public final int capacity;
    public StorageScreenHandler(int id,PlayerInventory player,Inventory inventory){
        super(inventory.size()==18?Storage.SMALL_SCREEN:Storage.LARGE_SCREEN,id);storage=inventory;capacity=inventory.size();inventory.onOpen(player.player);
        for(int i=0;i<capacity;i++)addSlot(new Slot(inventory,i,212+i%6*32,54+i/6*32){@Override public boolean canInsert(ItemStack stack){return !(inventory instanceof RaidEntity e&&(e.kind()==RaidKind.LOOT_BAG||e.kind()==RaidKind.CORPSE||e.kind()==RaidKind.SLEEPER||e.kind().worldLoot()));}});
        for(int i=0;i<27;i++)addSlot(new Slot(player,i+9,7+i%6*32,117+i/6*32));
        for(int i=0;i<9;i++)addSlot(new Slot(player,i,7+i*32,247));
        RustEquipmentSlots.add(player,this::addSlot);
    }
    @Override public boolean canUse(PlayerEntity p){return storage.canPlayerUse(p);}
    @Override public void onClosed(PlayerEntity p){super.onClosed(p);storage.onClose(p);}
    @Override public ItemStack quickMove(PlayerEntity p,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasStack())return ItemStack.EMPTY;var stack=slot.getStack();var copy=stack.copy();
        if(index<capacity){if(!insertItem(stack,capacity,capacity+36,true))return ItemStack.EMPTY;}
        else if(storage instanceof RaidEntity e&&(e.kind()==RaidKind.LOOT_BAG||e.kind()==RaidKind.CORPSE||e.kind()==RaidKind.SLEEPER||e.kind().worldLoot())||!insertItem(stack,0,capacity,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setStack(ItemStack.EMPTY);else slot.markDirty();return copy;
    }
}
