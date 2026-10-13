package local.rustcraft.raid;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.Slot;
import local.rustcraft.Rustcraft;
public final class FurnaceScreenHandler extends ScreenHandler {
    public final Inventory storage;public final int capacity,fuelCount,inputCount;public final boolean large;
    private final PropertyDelegate properties;
    public FurnaceScreenHandler(int id,PlayerInventory player,Inventory inventory,boolean large){
        super(large?Furnaces.LARGE_SCREEN:Furnaces.SMALL_SCREEN,id);storage=inventory;this.large=large;capacity=inventory.size();fuelCount=large?2:1;inputCount=large?5:2;
        properties=inventory instanceof RaidEntity e?new PropertyDelegate(){public int size(){return 1;}public int get(int i){return e.lit()?1:0;}public void set(int i,int v){e.lit(v!=0);}}:new ArrayPropertyDelegate(1);addProperties(properties);inventory.onOpen(player.player);
        for(int i=0;i<capacity;i++){final int index=i;addSlot(new Slot(inventory,i,0,0){public boolean canInsert(ItemStack s){return index<fuelCount?s.isOf(Rustcraft.WOOD):index<fuelCount+inputCount&&Furnaces.cookSeconds(s)>0;}});}
        for(int i=0;i<27;i++)addSlot(new Slot(player,i+9,0,0));for(int i=0;i<9;i++)addSlot(new Slot(player,i,0,0));RustEquipmentSlots.add(player,this::addSlot);
    }
    public boolean lit(){return properties.get(0)!=0;}
    public boolean canUse(PlayerEntity p){return storage.canPlayerUse(p)&&(!(storage instanceof RaidEntity e)||p.isAlive()&&!local.rustcraft.combat.Combat.down(p)&&Furnaces.access(p,e));}
    public void onClosed(PlayerEntity p){super.onClosed(p);storage.onClose(p);}
    public ItemStack quickMove(PlayerEntity p,int index){if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasStack())return ItemStack.EMPTY;var s=slot.getStack();var copy=s.copy();
        if(index<capacity){if(!insertItem(s,capacity,capacity+36,true))return ItemStack.EMPTY;}
        else {int start=s.isOf(Rustcraft.WOOD)?0:fuelCount,end=s.isOf(Rustcraft.WOOD)?fuelCount:Furnaces.cookSeconds(s)>0?fuelCount+inputCount:fuelCount;if(start==end||!insertItem(s,start,end,false))return ItemStack.EMPTY;}
        if(s.isEmpty())slot.setStack(ItemStack.EMPTY);else slot.markDirty();return copy;
    }
}
