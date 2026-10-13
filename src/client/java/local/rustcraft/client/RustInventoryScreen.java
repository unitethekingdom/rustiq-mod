package local.rustcraft.client;
import java.util.*;
import local.rustcraft.mixin.RustSlotMixin;
import local.rustcraft.raid.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.item.ItemStack;

/** Character/equipment left, storage below centre, quick craft right. */
public final class RustInventoryScreen extends RustFitHandledScreen<PlayerScreenHandler> {
    public static final int WIDTH=720,HEIGHT=400;
    private RustInventoryFrame frame;private int craftPage,storageRow,queueOffset;
    private local.rustcraft.team.TeamStatus renderedTeam=local.rustcraft.team.TeamStatus.EMPTY;
    public float rotation=180;
    public int left(){return x;}public int top(){return y;}
    int quickCraftPage(){return craftPage;}
    int storageRow(){return storageRow;}
    public RustInventoryScreen(PlayerEntity player){super(player.playerScreenHandler,player.getInventory(),RustUi.text("ИНВЕНТАРЬ"));backgroundWidth=WIDTH;backgroundHeight=HEIGHT;}
    private List<Integer> recipes(){var list=new ArrayList<Integer>();for(int i=0;i<RustCrafting.RECIPES.size();i++)if(RustCrafting.available(i))list.add(i);return list;}
    private void page(int step){craftPage=Math.clamp(craftPage+step,0,Math.max(0,(recipes().size()-1)/15));}
    @Override protected void init(){
        super.init();client.player.currentScreenHandler=handler;RustUiAudio.play("open");
        layoutSlots();
        frame=new RustInventoryFrame();
        renderedTeam=TeamClient.status;
        if(!TeamClient.grouped()){
            if(renderedTeam.invitation().equals(local.rustcraft.team.TeamModel.NONE)){
                addDrawableChild(new RustButton(x+14,y+361,184,22,"СОЗДАТЬ КОМАНДУ",true,b->TeamClient.send(local.rustcraft.team.TeamAction.CREATE,local.rustcraft.team.TeamModel.NONE)));
            }else{
                addDrawableChild(new RustButton(x+14,y+361,88,22,"ПРИНЯТЬ",true,b->TeamClient.send(local.rustcraft.team.TeamAction.ACCEPT,renderedTeam.invitation())));
                addDrawableChild(new RustButton(x+110,y+361,88,22,"ОТКЛОНИТЬ",true,b->TeamClient.send(local.rustcraft.team.TeamAction.DECLINE,renderedTeam.invitation())));
            }
        }else{
            if(TeamClient.leader()){
                int r=0;for(var m:renderedTeam.members()){if(!m.id().equals(renderedTeam.leader())){int ry=y+24+r*17;addDrawableChild(new RustButton(x+150,ry,22,15,"★",true,b->TeamClient.send(local.rustcraft.team.TeamAction.PROMOTE,m.id())));addDrawableChild(new RustButton(x+174,ry,22,15,"×",true,b->TeamClient.send(local.rustcraft.team.TeamAction.KICK,m.id())));}r++;}
            }
            addDrawableChild(new RustButton(x+14,y+361,184,22,"ВЫЙТИ ИЗ КОМАНДЫ",true,b->TeamClient.send(local.rustcraft.team.TeamAction.LEAVE,local.rustcraft.team.TeamModel.NONE)));
        }
        addDrawableChild(new RustButton(x+430,y+6,170,22,"КРАФТ",true,b->client.setScreen(new RustCraftScreen(this))));
        addDrawableChild(new RustButton(x+607,y+6,24,22,"×",true,b->close()));
        if(client.player.isCreative())addDrawableChild(new RustButton(x+54,y+330,144,22,"ВАНИЛЬНЫЙ ИНВЕНТАРЬ",true,b->RustInventoryMode.openVanilla()));
        addDrawableChild(new RustButton(x+432,y+299,22,18,"‹",false,b->page(-1)));
        addDrawableChild(new RustButton(x+576,y+299,22,18,"›",false,b->page(1)));
    }
    private void layoutSlots(){
        for(var slot:handler.slots){int sx=-1000,sy=-1000,i=slot.id,n=-1;
            if(i>=9&&i<=35)n=i-9;else if(i>=42&&i<=44)n=27+i-42;
            if(n>=0&&n/6>=storageRow&&n/6<storageRow+5){sx=215+n%6*32;sy=177+(n/6-storageRow)*32;}
            else if(i>=36&&i<=41){sx=215+(i-36)*32;sy=361;}
            else if(i>=5&&i<=8){sx=21+(i-5)*32;sy=297;}
            
            var access=(RustSlotMixin)(Object)slot;access.rustcraft$x(sx);access.rustcraft$y(sy);
        }
    }
    @Override protected void drawBackground(DrawContext ctx,float delta,int mx,int my){
        ctx.fill(0,0,width,height,0x99343b37);
        for(var slot:handler.slots)if(slot.x>=0)RustUi.slot(ctx,x+slot.x-6,y+slot.y-5,28,itemSelected(slot.id));
        frame.draw(ctx,x,y,rotation,0);
        if(!TeamClient.grouped()&&!TeamClient.status.invitation().equals(local.rustcraft.team.TeamModel.NONE)){
            RustUi.labelFit(ctx,TeamClient.status.inviter()+" приглашает",x+14,y+342,184,TeamClient.GREEN);
        }else if(TeamClient.grouped()){
            var members=TeamClient.status.members();
            int panelH=20+members.size()*17;
            ctx.fill(x+14,y+8,x+198,y+8+panelH,0xaa282e27);
            RustIcons.label(ctx,"КОМАНДА · "+members.size()+"/8",x+18,y+10,170,TeamClient.GREEN);
            int row=0;
            for(var m:members){
                int ry=y+24+row++*17;
                int color=!m.alive()?0xffd7644b:m.online()?TeamClient.GREEN:RustUi.GRAY;
                ctx.fill(x+18,ry+5,x+23,ry+10,color);
                boolean lead=m.id().equals(TeamClient.status.leader());
                if(lead)TeamClient.crown(ctx,x+26,ry+3,0xffdfc355);
                int nx=lead?x+38:x+27;
                int nw=TeamClient.leader()&&!lead?108:120;
                RustUi.labelFit(ctx,m.name(),nx,ry+3,nw,color);
                if(!TeamClient.leader()||lead){
                    RustUi.labelFit(ctx,!m.alive()?"МЁРТВ":m.wounded()?"НОК":m.online()?"В ИГРЕ":"СПИТ",x+150,ry+3,44,color);
                }
            }
        }
        queueOffset=Math.clamp(queueOffset,0,Math.max(0,RaidClient.crafts.size()-4));RustIcons.label(ctx,"ОЧЕРЕДЬ",x+432,y+320,180,RustUi.WHITE);RustUi.queue(ctx,x+432,y+333,4,queueOffset);
        RustIcons.label(ctx,"БЫСТРЫЙ КРАФТ",x+432,y+184,180,RustUi.WHITE);
        var ids=recipes();craftPage=Math.clamp(craftPage,0,Math.max(0,(ids.size()-1)/15));
        for(int i=0;i<15&&craftPage*15+i<ids.size();i++){
            var r=RustCrafting.RECIPES.get(ids.get(craftPage*15+i));int sx=x+432+i%5*32,sy=y+201+i/5*32;
            RustUi.slot(ctx,sx,sy,29,false);RustUi.item(ctx,new ItemStack(r.output()),sx+2,sy+2,25);
            if(r.count()>1)RustUi.labelFit(ctx,""+r.count(),sx+14,sy+20,14,RustUi.WHITE);
        }
        RustUi.centerFit(ctx,(craftPage+1)+" / "+Math.max(1,(ids.size()+14)/15),x+514,y+304,110,RustUi.WHITE);
    }
    @Override protected void handledScreenTick(){
        super.handledScreenTick();
        var s=TeamClient.status;
        if(!s.team().equals(renderedTeam.team())||!s.leader().equals(renderedTeam.leader())||!s.invitation().equals(renderedTeam.invitation())||s.members().size()!=renderedTeam.members().size()||!s.members().stream().map(local.rustcraft.team.TeamStatus.Member::id).toList().equals(renderedTeam.members().stream().map(local.rustcraft.team.TeamStatus.Member::id).toList())){
            renderedTeam=s;clearAndInit();
        }
    }
    @Override protected void drawForeground(DrawContext ctx,int mx,int my){}
    @Override protected void drawSlot(DrawContext ctx,net.minecraft.screen.slot.Slot slot){if((slot.id>=5&&slot.id<=8)&&!slot.hasStack()){RustUi.icon(ctx,"clothing",slot.x+3,slot.y+3,10);return;}super.drawSlot(ctx,slot);}
    @Override public boolean mouseClicked(double mx,double my,int button){
        double px=mx/uiScale()-x,py=my/uiScale()-y;
        if(button==0&&px>=432&&px<592&&py>=201&&py<297){if((int)(px-432)%32>=29||(int)(py-201)%32>=29)return false;int col=(int)(px-432)/32,row=(int)(py-201)/32;int n=craftPage*15+row*5+col;var ids=recipes();if(n<ids.size()){RaidClient.send(RaidPayload.CRAFT,ids.get(n));RustUiAudio.play("select");}return true;}
        if(py>=333&&py<353&&px>=432&&px<590&&(button==0||button==1)){int n=queueOffset+(int)(px-432)/40;if((int)(px-432)%40<38&&n<RaidClient.crafts.size())RaidClient.queueAction(n,button==0);return true;}
        return super.mouseClicked(mx,my,button);
    }
    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){double px=mx/uiScale()-x,py=my/uiScale()-y;if(px>=432&&px<600&&py>=320&&py<355){queueOffset=Math.clamp(queueOffset-(int)Math.signum(vertical),0,Math.max(0,RaidClient.crafts.size()-4));return true;}if(px>=432&&px<600&&py>=184&&py<318){page(-(int)Math.signum(vertical));return true;}return super.mouseScrolled(mx,my,horizontal,vertical);}
    @Override protected boolean dragContent(double mx,double my,int button,double dx,double dy){if(button==0&&mx>=x+14&&mx<x+141&&my>=y+90&&my<y+274){rotation+=(float)dx*2;return true;}return super.dragContent(mx,my,button,dx,dy);}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(RustBindings.craft.matchesKey(key,scan)){client.setScreen(new RustCraftScreen(this));return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public void removed(){RustUiAudio.play("close");super.removed();}
    @Override public boolean shouldPause(){return false;}
}
