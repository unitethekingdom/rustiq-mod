package local.rustcraft.client;
import java.util.*;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.client.util.InputUtil;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
/** Hold reload, point at an available ammunition type, release to select and reload. */
public final class AmmoMenu extends Screen {
    private final List<AmmoType> choices;private final net.minecraft.client.option.KeyBinding reload;private int selected=-1;private final DonorWheel wheel=new DonorWheel();
    private final java.util.function.BooleanSupplier held;
    public AmmoMenu(List<AmmoType> choices,net.minecraft.client.option.KeyBinding reload){this(choices,reload,()->{var c=net.minecraft.client.MinecraftClient.getInstance();var key=KeyBindingHelper.getBoundKeyOf(reload);return InputUtil.isKeyPressed(c.getWindow().getHandle(),key.getCode());});}
    public AmmoMenu(List<AmmoType> choices,net.minecraft.client.option.KeyBinding reload,java.util.function.BooleanSupplier held){super(Text.literal("БОЕПРИПАСЫ"));this.choices=List.copyOf(choices);this.reload=reload;this.held=held;}
    @Override protected void init(){RustUiAudio.play("open");}
    @Override public boolean shouldPause(){return false;}
    @Override public void render(DrawContext ctx,int mx,int my,float delta){
        double dx=mx-width/2d,dy=my-(height/2d-5);float r=DonorWheel.radius(height);selected=Math.hypot(dx,dy)>r*.1?Math.floorMod((int)Math.floor((Math.atan2(dy,dx)+Math.PI/2+Math.PI/choices.size())/(Math.PI*2)*choices.size()),choices.size()):-1;
        wheel.render(ctx,width,height,mx,my,choices.stream().map(a->new DonorWheel.Option(a.label,"item:"+a.id,"Выбрать боеприпас",true)).toList(),selected,"БОЕПРИПАСЫ");
    }
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0){choose(selected);return true;}return super.mouseClicked(x,y,button);}
    public void choose(int index){if(index>=0&&index<choices.size()&&ClientPlayNetworking.canSend(GunPayload.ID))ClientPlayNetworking.send(new GunPayload(GunPayload.SELECT_AMMO,false,choices.get(index).ordinal()));close();}
    @Override public void tick(){if(!held.getAsBoolean())close();}
    @Override public void removed(){DonorWheel.restoreCursor();RustUiAudio.play("close");}
}
