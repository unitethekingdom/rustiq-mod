package local.rustcraft.raid;
import local.rustcraft.Rustcraft;
import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.*;
import net.minecraft.screen.slot.Slot;
public final class CupboardScreenHandler extends ScreenHandler {
    public final Inventory cupboard;
    public CupboardScreenHandler(int syncId,PlayerInventory player){this(syncId,player,new RustContainerInventory(24));}
    public CupboardScreenHandler(int syncId,PlayerInventory player,Inventory cupboard){
        super(Raids.CUPBOARD_SCREEN,syncId);this.cupboard=cupboard;
        for(int row=0;row<4;row++)for(int col=0;col<6;col++)addSlot(new Slot(cupboard,col+row*6,212+col*22,101+row*22){
            @Override public boolean canInsert(ItemStack stack){return Cupboards.resourceIndex(stack.getItem())>=0;}
        });
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,col+row*9+9,7+col*22,117+row*22));
        for(int col=0;col<9;col++)addSlot(new Slot(player,col,7+col*22,188));
        RustEquipmentSlots.add(player,this::addSlot);
    }
    public boolean canUse(PlayerEntity player){return cupboard.canPlayerUse(player);}
    @Override public ItemStack quickMove(PlayerEntity player,int index){
        var slot=slots.get(index);if(!slot.hasStack())return ItemStack.EMPTY;var stack=slot.getStack();var copy=stack.copy();
        if(index<24){if(!insertItem(stack,24,60,true))return ItemStack.EMPTY;}
        else if(Cupboards.resourceIndex(stack.getItem())<0||!insertItem(stack,0,24,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setStack(ItemStack.EMPTY);else slot.markDirty();return copy;
    }
}
