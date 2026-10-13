package local.rustcraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import local.rustcraft.BuildPiece;
import local.rustcraft.door.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

/** Rust-style context wheel, with a separate four-digit lock keypad. */
public final class DoorMenu extends Screen {
    private record Entry(String title,String icon,String detail,int action,boolean enabled){}
    private final BuildPiece piece;
    private final boolean owner,held;
    private final int holdKey;
    private final List<Entry> entries=new ArrayList<>();
    private int selected=-1;
    private int sounded=-1;
    private float radius;
    private boolean committed;private final DonorWheel wheel=new DonorWheel();
    public DoorMenu(BuildPiece p,boolean owner,boolean held,int key){super(Text.literal("Дверь и замок"));piece=p;this.owner=owner;this.held=held;holdKey=key;}
    public DoorMenu(BuildPiece p,boolean owner){this(p,owner,false,GLFW.GLFW_KEY_E);}
    @Override protected void init(){
        RustUiAudio.play("open");
        radius=DonorWheel.radius(height);entries.clear();var d=piece.door;
        boolean access=owner||!d.locked||d.lock==DoorState.Lock.NONE||d.authorized.contains(client.player.getUuid());
        if(d.lock==DoorState.Lock.CODE&&!access)entries.add(new Entry("Ввести код","key","Четыре цифры",DoorPayload.AUTHORIZE,true));
        else entries.add(new Entry(d.open?"Закрыть дверь":"Открыть дверь",d.open?"close_door":"open_door",access?"":"Нужен ключ",DoorPayload.TOGGLE,access||d.lock==DoorState.Lock.KEY));
        if(d.lock==DoorState.Lock.CODE&&owner)entries.add(new Entry(d.hasCode?"Сменить код":"Установить код","change_code","Четыре цифры",DoorPayload.SET_CODE,true));
        if(owner&&d.lock!=DoorState.Lock.NONE){
            entries.add(new Entry(d.locked?"Отпереть замок":"Запереть замок",d.locked?"unlock":"lock",d.lock==DoorState.Lock.CODE&&!d.hasCode?"Сначала установи код":"",DoorPayload.LOCK,d.lock!=DoorState.Lock.CODE||d.hasCode));
            if(d.lock==DoorState.Lock.KEY)entries.add(new Entry("Создать ключ","key","25 дерева",DoorPayload.CREATE_KEY,true));
            if(!d.locked)entries.add(new Entry("Снять замок","pickup","Замок вернётся в инвентарь",DoorPayload.REMOVE_LOCK,true));
        }
        if(owner&&d.open&&d.lock==DoorState.Lock.NONE)entries.add(new Entry("Забрать дверь","pickup","Дверь вернётся в инвентарь",DoorPayload.PICKUP,true));
        GLFW.glfwSetCursorPos(client.getWindow().getHandle(),width/2d*client.getWindow().getScaleFactor(),(height/2d-5)*client.getWindow().getScaleFactor());
    }
    boolean hasAction(int action){return entries.stream().anyMatch(e->e.action==action&&e.enabled);}
    void qaClick(int action){for(int i=0;i<entries.size();i++)if(entries.get(i).action==action){double a=-Math.PI/2+i*Math.PI*2/entries.size();double x=width/2d+Math.cos(a)*radius*.74,y=height/2d-5+Math.sin(a)*radius*.74;mouseClicked(x,y,0);return;}throw new IllegalStateException("Missing door action "+action);}
    private void hover(double x,double y){
        double dx=x-width/2d,dy=y-(height/2d-5);if(Math.hypot(dx,dy)<radius*.1){selected=-1;return;}
        double angle=Math.atan2(dy,dx)+Math.PI/2+Math.PI/entries.size();selected=Math.floorMod((int)Math.floor(angle/(Math.PI*2)*entries.size()),entries.size());
    }
    @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        hover(mouseX,mouseY);wheel.render(ctx,width,height,mouseX,mouseY,entries.stream().map(e->new DonorWheel.Option(e.title,e.icon,e.detail,e.enabled)).toList(),selected,"ВЫБЕРИ ДЕЙСТВИЕ");
    }

    private static void icon(DrawContext ctx,String name,int x,int y,int size,float shade){ctx.draw();RenderSystem.setShaderColor(shade,shade,shade,1);RustIcons.draw(ctx,name,x,y,size);ctx.draw();RenderSystem.setShaderColor(1,1,1,1);}
    private void commit(double x,double y){
        if(committed)return;committed=true;hover(x,y);var e=selected<0?null:entries.get(selected);close();if(e==null||!e.enabled)return;
        RustUiAudio.play("select");
        if(e.action==DoorPayload.SET_CODE||e.action==DoorPayload.AUTHORIZE)client.setScreen(new Pin(piece,e.action));else if(e.action==DoorPayload.PICKUP||e.action==DoorPayload.REMOVE_LOCK)DoorClient.timed(piece,e.action);else DoorClient.send(piece,e.action,"");
    }
    @Override public void tick(){if(held&&(holdKey==GLFW.GLFW_MOUSE_BUTTON_RIGHT?GLFW.glfwGetMouseButton(client.getWindow().getHandle(),holdKey)==GLFW.GLFW_RELEASE:!RustInteraction.action.isPressed())){double scale=client.getWindow().getScaleFactor();close();}}
    @Override public boolean mouseReleased(double x,double y,int button){if(held&&holdKey==GLFW.GLFW_MOUSE_BUTTON_RIGHT&&button==1){close();return true;}return super.mouseReleased(x,y,button);}
    @Override public boolean keyReleased(int key,int scan,int modifiers){if(held&&holdKey!=GLFW.GLFW_MOUSE_BUTTON_RIGHT&&RustInteraction.action.matchesKey(key,scan)){double s=client.getWindow().getScaleFactor();close();return true;}return super.keyReleased(key,scan,modifiers);}
    @Override public boolean mouseClicked(double x,double y,int button){if(button==0){commit(x,y);return true;}return super.mouseClicked(x,y,button);}
    @Override public boolean shouldPause(){return false;}
    @Override public void close(){super.close();if(client!=null){client.options.useKey.setPressed(false);client.options.attackKey.setPressed(false);if(held&&holdKey!=GLFW.GLFW_MOUSE_BUTTON_RIGHT)RustInteraction.action.setPressed(false);}}
    @Override public void removed(){DonorWheel.restoreCursor();RustUiAudio.play("close");}

    public static final class Pin extends Screen {
        private final BuildPiece piece;private final int action;private String digits="";private ButtonWidget submit;
        private int left,top,panelHeight;
        public Pin(BuildPiece p,int action){super(Text.literal(action==DoorPayload.SET_CODE?"УСТАНОВИТЬ КОД":"ВВЕСТИ КОД"));piece=p;this.action=action;}
        private final class FlatButton extends ButtonWidget {
            FlatButton(int x,int y,int w,int h,String label,PressAction action){super(x,y,w,h,Text.literal(label),action,DEFAULT_NARRATION_SUPPLIER);}
            @Override protected void renderWidget(DrawContext ctx,int mx,int my,float delta){int color=!active?0xff353934:isHovered()||isFocused()?0xff66745a:0xff464b41;ctx.fill(getX(),getY(),getX()+width,getY()+height,color);ctx.drawCenteredTextWithShadow(textRenderer,getMessage(),getX()+width/2,getY()+(height-8)/2,active?0xffeeeeee:0xff969a92);}
            @Override public void playDownSound(net.minecraft.client.sound.SoundManager sounds){RustUiAudio.play("select");}
        }
        @Override protected void init(){
            panelHeight=Math.min(266,height-16);left=width/2-112;top=(height-panelHeight)/2;int start=top+(panelHeight<218?69:92),rowHeight=Math.max(9,(top+panelHeight-44-start-17)/4);
            for(int i=0;i<9;i++){final String digit=""+(i+1);addDrawableChild(new FlatButton(left+16+i%3*65,start+i/3*(rowHeight+3),62,rowHeight,digit,b->append(digit)));}
            addDrawableChild(new FlatButton(left+16,start+3*(rowHeight+3),62,rowHeight,"←",b->backspace()));
            addDrawableChild(new FlatButton(left+81,start+3*(rowHeight+3),62,rowHeight,"0",b->append("0")));
            addDrawableChild(new FlatButton(left+146,start+3*(rowHeight+3),62,rowHeight,"C",b->digits=""));
            submit=addDrawableChild(new FlatButton(left+16,top+panelHeight-44,192,24,"ПОДТВЕРДИТЬ",b->confirm()));submit.active=false;
            addDrawableChild(new FlatButton(left+192,top+7,22,20,"×",b->close()));
        }
        public void append(String digit){if(digits.length()<4)digits+=digit;}
        private void backspace(){if(!digits.isEmpty())digits=digits.substring(0,digits.length()-1);}
        public void confirm(){if(digits.length()==4){DoorClient.send(piece,action,digits);close();}}
        @Override public void tick(){submit.active=digits.length()==4;}
        @Override public boolean charTyped(char c,int modifiers){if(c>='0'&&c<='9'){append(String.valueOf(c));return true;}return super.charTyped(c,modifiers);}
        @Override public boolean keyPressed(int key,int scan,int modifiers){if(key==GLFW.GLFW_KEY_BACKSPACE){backspace();return true;}if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_KP_ENTER){confirm();return true;}return super.keyPressed(key,scan,modifiers);}
        @Override public void renderBackground(DrawContext ctx,int x,int y,float delta){}
        @Override public void render(DrawContext ctx,int x,int y,float delta){
            ctx.fill(0,0,width,height,0x88110f0e);ctx.fill(left,top,left+224,top+panelHeight,0xf0222420);ctx.fill(left,top,left+224,top+35,0xffa43c2c);
            ctx.drawTextWithShadow(textRenderer,title,left+16,top+14,0xffeeeeee);
            for(int i=0;i<4;i++){int bx=left+27+i*44,by=top+(panelHeight<218?36:45);ctx.fill(bx,by,bx+38,by+(panelHeight<218?26:33),0xff141713);ctx.drawCenteredTextWithShadow(textRenderer,i<digits.length()?"●":"—",bx+19,by+11,0xffe5e2d9);}
            ctx.drawCenteredTextWithShadow(textRenderer,"4 цифры · Enter — подтвердить",width/2,top+panelHeight-14,0xffb7b8af);super.render(ctx,x,y,delta);
        }
        @Override public boolean shouldPause(){return false;}
    }
}
