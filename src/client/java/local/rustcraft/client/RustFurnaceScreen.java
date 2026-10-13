package local.rustcraft.client;
import local.rustcraft.raid.*;
import local.rustcraft.mixin.RustSlotMixin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
public final class RustFurnaceScreen extends RustContainerScreen<FurnaceScreenHandler> {
    private RustButton power;
    public RustFurnaceScreen(FurnaceScreenHandler h,PlayerInventory p,Text title){super(h,p,title,h.capacity);}
    protected int lootY(){return 145;}
    protected void init(){super.init();power=addDrawableChild(new RustButton(x+432,y+324,191,24,"ЗАЖЕЧЬ",true,b->{
        var c=net.minecraft.client.MinecraftClient.getInstance();if(c.player==null)return;
        if(ClientPlayNetworking.canSend(FurnaceSwitchPayload.ID))ClientPlayNetworking.send(new FurnaceSwitchPayload(handler.syncId,!handler.lit()));
    }));}
    protected void layoutSlots(){super.layoutSlots();for(int i=0;i<capacity;i++){int group=i<handler.fuelCount?0:i<handler.fuelCount+handler.inputCount?1:2,n=i-(group==0?0:group==1?handler.fuelCount:handler.fuelCount+handler.inputCount);var slot=(RustSlotMixin)(Object)handler.slots.get(i);slot.rustcraft$x(437+n%6*32);slot.rustcraft$y(group==0?155:group==1?211:267+n/6*32);}}
    protected void drawContainer(DrawContext ctx){RustUi.item(ctx,new net.minecraft.item.ItemStack(handler.large?Furnaces.LARGE:Furnaces.SMALL),x+432,y+122,14);RustUi.labelFit(ctx,title.getString(),x+452,y+125,170,RustUi.WHITE);RustUi.label(ctx,"ТОПЛИВО",x+432,y+139,RustUi.GRAY);RustUi.label(ctx,"СЫРЬЁ",x+432,y+195,RustUi.GRAY);RustUi.label(ctx,"РЕЗУЛЬТАТ",x+432,y+251,RustUi.GRAY);if(power!=null){power.setMessage(RustUi.text(handler.lit()?"ПОТУШИТЬ":"ЗАЖЕЧЬ"));power.selected(handler.lit());}}
}
