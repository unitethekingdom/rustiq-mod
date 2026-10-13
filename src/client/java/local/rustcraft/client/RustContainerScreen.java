package local.rustcraft.client;
import local.rustcraft.mixin.RustSlotMixin;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
/** Same inventory frame as Tab; only the right-hand panel belongs to the opened container. */
public abstract class RustContainerScreen<T extends ScreenHandler> extends RustFitHandledScreen<T> {
    protected final int capacity;protected int playerRow,lootRow;private RustInventoryFrame frame;private float rotation=180;
    protected RustContainerScreen(T handler,PlayerInventory inventory,Text title,int capacity){super(handler,inventory,title);this.capacity=capacity;backgroundWidth=RustInventoryFrame.WIDTH;backgroundHeight=RustInventoryFrame.HEIGHT;}
    protected abstract int lootY();
    @Override protected void init(){super.init();frame=new RustInventoryFrame();layoutSlots();RustUiAudio.play("open");
        addDrawableChild(new RustButton(x+607,y+6,24,22,"×",true,b->close()));
    }
    protected void layoutSlots(){for(var slot:handler.slots){int i=slot.id,sx=-1000,sy=-1000;
        if(i<capacity){sx=437+i%8*32;sy=lootY()+i/8*32;}
        else {int j=i-capacity,n=j<27?j:j>=33&&j<36?27+j-33:-1;
            if(n>=0&&n/6>=playerRow&&n/6<playerRow+5){sx=215+n%6*32;sy=177+(n/6-playerRow)*32;}
            else if(j>=27&&j<33){sx=215+(j-27)*32;sy=361;}
            else if(j>=36&&j<40){sx=21+(j-36)*32;sy=297;}
            
        }
        var access=(RustSlotMixin)(Object)slot;access.rustcraft$x(sx);access.rustcraft$y(sy);
    }}
    @Override protected void drawBackground(DrawContext ctx,float delta,int mx,int my){ctx.fill(0,0,width,height,0x99343b37);for(var slot:handler.slots)if(slot.x>=0)RustUi.slot(ctx,x+slot.x-6,y+slot.y-5,28,itemSelected(slot.id));frame.draw(ctx,x,y,rotation,playerRow);drawContainer(ctx);
    }
    protected abstract void drawContainer(DrawContext ctx);
    @Override protected void drawForeground(DrawContext ctx,int mx,int my){}
    @Override protected void drawSlot(DrawContext ctx,net.minecraft.screen.slot.Slot slot){if(slot.id>=capacity+36&&slot.id<capacity+40&&!slot.hasStack()){RustUi.icon(ctx,"clothing",slot.x+3,slot.y+3,10);return;}super.drawSlot(ctx,slot);}
    @Override protected boolean dragContent(double mx,double my,int button,double dx,double dy){if(button==0&&mx>=x+14&&mx<x+141&&my>=y+90&&my<y+274){rotation+=(float)dx*2;return true;}return super.dragContent(mx,my,button,dx,dy);}
    @Override public void removed(){RustUiAudio.play("close");super.removed();}
}
