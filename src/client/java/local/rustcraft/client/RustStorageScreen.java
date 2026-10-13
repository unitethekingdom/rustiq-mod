package local.rustcraft.client;
import local.rustcraft.raid.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
public final class RustStorageScreen extends RustContainerScreen<StorageScreenHandler> {
    public RustStorageScreen(StorageScreenHandler handler,PlayerInventory inventory,Text title){super(handler,inventory,title,handler.capacity);}
    @Override protected int lootY(){return 145;}
    @Override protected void drawContainer(DrawContext ctx){RustIcons.draw(ctx,"crate",x+432,y+122,14);RustUi.labelFit(ctx,title.getString(),x+452,y+125,231,RustUi.WHITE);}
}
