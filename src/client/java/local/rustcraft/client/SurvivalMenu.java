package local.rustcraft.client;
import local.rustcraft.raid.*;
import local.rustcraft.survival.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
public final class SurvivalMenu extends Screen {
    private final RaidEntity entity;
    private TextFieldWidget name;
    public SurvivalMenu(RaidEntity e){super(RustUi.text("СПАЛЬНЫЙ МЕШОК"));entity=e;}
    private void action(int code){SurvivalClient.send(code,entity.getUuid());close();}
    protected void init(){int x=width/2-110,y=height/2-70;boolean owner=client.player.getUuid().equals(entity.owner);if(owner){name=new TextFieldWidget(textRenderer,x,y,220,24,RustUi.text("Название"));name.setMaxLength(48);name.setText(entity.getCustomName()==null?"Спальный мешок":entity.getCustomName().getString());addDrawableChild(name);addDrawableChild(new RustButton(x,y+34,220,24,"ПЕРЕИМЕНОВАТЬ",true,b->{SurvivalClient.send(SurvivalAction.RENAME,entity.getUuid(),0,0,0,name.getText());close();}));addDrawableChild(new RustButton(x,y+64,220,24,"ОТКАЗАТЬСЯ ОТ МЕШКА",true,b->action(SurvivalAction.UNCLAIM)));}addDrawableChild(new RustButton(x,y+126,220,24,"ЗАКРЫТЬ МЕНЮ",true,b->close()));}
    public void render(DrawContext ctx,int x,int y,float delta){ctx.fill(0,0,width,height,0xbb29302c);RustUi.centerFit(ctx,getTitle().getString(),width/2,height/2-100,260,RustUi.WHITE);super.render(ctx,x,y,delta);}
    public void renderBackground(DrawContext ctx,int x,int y,float delta){}
    public boolean shouldPause(){return false;}
}
