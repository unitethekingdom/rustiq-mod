package local.rustcraft.raid;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
/** Rust item limits govern insertion; loading/transferring an existing stack never trims it. */
public final class RustContainerInventory extends SimpleInventory {
    public RustContainerInventory(int size){super(size);}
    @Override public int getMaxCountPerStack(){return 10000;}
    @Override public void setStack(int slot,ItemStack stack){heldStacks.set(slot,stack);markDirty();}
}
