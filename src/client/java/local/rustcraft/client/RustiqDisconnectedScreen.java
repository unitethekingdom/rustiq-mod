package local.rustcraft.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.*;
import net.minecraft.network.DisconnectionInfo;
import net.minecraft.util.Util;
public final class RustiqDisconnectedScreen extends RustiqScreen {
    private final Screen parent;private final DisconnectionInfo info;private int offset;
    public RustiqDisconnectedScreen(Screen parent,DisconnectionInfo info){super("Отключено");this.parent=parent;this.info=info;}
    @Override protected void init(){super.init();int y=height-54;addDrawableChild(new RustButton(width-188,y,160,28,"НАЗАД",true,b->close()));
        info.bugReportLink().ifPresent(uri->addDrawableChild(new RustButton(28,y,170,28,"ОТПРАВИТЬ ОТЧЁТ",true,b->client.setScreen(new ConfirmLinkScreen(ok->{if(ok)Util.getOperatingSystem().open(uri);client.setScreen(this);},uri.toString(),false)))));
        info.report().ifPresent(path->addDrawableChild(new RustButton(205,y,170,28,"ОТКРЫТЬ ОТЧЁТ",true,b->Util.getOperatingSystem().open(path.getParent()))));}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){RustiqTheme.background(ctx,width,height);RustiqTheme.brand(ctx,28,25,2.5f);ctx.fill(28,90,width-28,height-70,0xda343c33);RustIcons.label(ctx,"СОЕДИНЕНИЕ ПРЕРВАНО",44,106,180,RustUi.RED);
        var lines=textRenderer.wrapLines(RustUi.text(info.reason().getString()),width-88);int capacity=Math.max(1,(height-227)/14);offset=Math.clamp(offset,0,Math.max(0,lines.size()-capacity));for(int i=offset;i<Math.min(lines.size(),offset+capacity);i++)ctx.drawText(textRenderer,lines.get(i),44,137+(i-offset)*14,RustUi.WHITE,false);
        if(lines.size()>capacity){int track=capacity*14,thumb=Math.max(12,track*capacity/lines.size()),p=(track-thumb)*offset/Math.max(1,lines.size()-capacity);ctx.fill(width-36,137,width-34,137+track,0x805b6554);ctx.fill(width-36,137+p,width-34,137+p+thumb,RustUi.WHITE);}widgets(ctx,mx,my,delta);}
    @Override protected boolean scroll(double x,double y,double h,double v){if(x>=28&&x<width-28&&y>=90&&y<height-70){int count=textRenderer.wrapLines(RustUi.text(info.reason().getString()),width-88).size(),capacity=Math.max(1,(height-227)/14);offset=Math.clamp(offset-(int)Math.signum(v)*3,0,Math.max(0,count-capacity));return true;}return false;}
    @Override public void close(){client.setScreen(parent);}
}
