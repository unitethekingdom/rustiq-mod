package local.rustcraft.client;
import local.rustcraft.raid.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
public final class RustCupboardScreen extends RustContainerScreen<CupboardScreenHandler> {
    public RustCupboardScreen(CupboardScreenHandler handler,PlayerInventory inventory,Text title){super(handler,inventory,title,24);}
    @Override protected int lootY(){return 177;}
    @Override protected void drawContainer(DrawContext ctx){
        RustUi.panel(ctx,x+430,y+43,194,101);RustIcons.label(ctx,"СОДЕРЖАНИЕ ПОСТРОЙКИ",x+434,y+47,186,RustUi.WHITE);
        RustUi.labelFit(ctx,"Поддерживай запас ресурсов,",x+434,y+62,186,RustUi.GRAY);RustUi.labelFit(ctx,"чтобы постройка не разрушалась.",x+434,y+73,186,RustUi.GRAY);
        RustUi.centerFit(ctx,"Ресурсы на 24 часа",x+527,y+88,184,0xffcf9055);
        var s=RaidClient.house;int[] cost={s.wood(),s.stone(),s.metal(),s.hqm()};int count=0;for(int n:cost)if(n>0)count++;int column=0;
        for(int i=0;i<4;i++)if(cost[i]>0){int px=x+527-count*20+column++*40;ctx.drawItem(new net.minecraft.item.ItemStack(Cupboards.resource(i)),px+9,y+101);RustUi.centerFit(ctx,""+cost[i],px+17,y+120,36,RustUi.WHITE);}
        RustUi.centerFit(ctx,s.seconds()>0?"Защищено: "+RustUi.duration(s.seconds()):"ПОСТРОЙКА ГНИЁТ",x+527,y+135,184,s.seconds()>0?RustUi.GREEN:0xffe76c50);
        RustIcons.label(ctx,"ШКАФ",x+432,y+156,180,RustUi.WHITE);
    }
}
