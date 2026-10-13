package local.rustcraft.client;

import java.util.*;
import local.rustcraft.raid.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

public final class RustCraftScreen extends RustFitScreen {
    private final Screen parent;
    private int x,y,selected,scrollRow,queueOffset;
    private static final int COLUMNS=4,ROWS=6,CELL=25;
    private String category="Общее";
    private TextFieldWidget search;
    public RustCraftScreen(Screen parent){super(RustUi.text("КРАФТ"));this.parent=parent;}
    @Override protected void init(){
        super.init();
        x=(width-360)/2;y=(height-230)/2;
        addDrawableChild(new RustButton(x+125,y+4,130,19,"ИНВЕНТАРЬ",true,b->RustInventoryMode.openRust()));
        var categories=List.of("Общее","Конструкции","Ресурсы","Инструменты","Оружие","Боеприпасы","Взрывчатка","Медицина");
        for(int i=0;i<categories.size();i++){String name=categories.get(i);addDrawableChild(new RustButton(x,y+34+i*22,72,20,name,false,b->{category=name;scrollRow=0;}));}
        search=new TextFieldWidget(textRenderer,x+77,y+197,104,17,RustUi.text("Поиск"));search.setPlaceholder(RustUi.text("Поиск…"));search.setChangedListener(value->scrollRow=0);addDrawableChild(search);
        addDrawableChild(new RustButton(x+246,y+196,107,20,"СОЗДАТЬ",true,b->RaidClient.send(RaidPayload.CRAFT,selected)));
    }
    private List<Integer> visible(){var ids=new ArrayList<Integer>();for(int i=0;i<RustCrafting.RECIPES.size();i++){var r=RustCrafting.RECIPES.get(i);if(RustCrafting.available(i)&&(category.equals("Общее")||category.equals(r.category()))&&r.name().toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT)))ids.add(i);}return ids;}
    @Override protected void renderContent(DrawContext ctx,int mx,int my,float delta){
        ctx.fill(0,0,width,height,0xdd292c23);RustUi.panel(ctx,x+76,y+30,106,163);RustUi.panel(ctx,x+186,y+30,168,163);
        var ids=visible();scrollRow=Math.clamp(scrollRow,0,maxScroll(ids));for(int n=scrollRow*COLUMNS;n<Math.min(ids.size(),(scrollRow+ROWS)*COLUMNS);n++){int id=ids.get(n),sx=x+79+n%COLUMNS*CELL,sy=y+34+(n/COLUMNS-scrollRow)*CELL;RustUi.slot(ctx,sx,sy,23,id==selected);RustUi.item(ctx,new ItemStack(RustCrafting.RECIPES.get(id).output()),sx+1,sy+1,21);}
        if(maxScroll(ids)>0){int top=y+34,track=ROWS*CELL-2,thumb=Math.max(16,track*ROWS/((ids.size()+COLUMNS-1)/COLUMNS)),offset=(track-thumb)*scrollRow/maxScroll(ids);ctx.fill(x+179,top,x+181,top+track,0x55404039);ctx.fill(x+179,top+offset,x+181,top+offset+thumb,0xffaaa99e);}
        var r=RustCrafting.RECIPES.get(selected);RustUi.item(ctx,new ItemStack(r.output()),x+190,y+37,18);RustUi.labelFit(ctx,r.name(),x+211,y+40,139,RustUi.WHITE);RustUi.label(ctx,"Выход: "+r.count(),x+190,y+60,RustUi.GRAY);RustUi.label(ctx,"Время: "+RustCrafting.seconds(selected)+"с",x+190,y+74,RustUi.GRAY);
        RustUi.labelFit(ctx,"МАТЕРИАЛЫ",x+190,y+94,91,RustUi.GRAY);RustUi.labelFit(ctx,"ЦЕНА",x+288,y+94,30,RustUi.GRAY);RustUi.labelFit(ctx,"ЕСТЬ",x+325,y+94,27,RustUi.GRAY);
        for(int i=0;i<r.ingredients().size();i++){var ingredient=r.ingredients().get(i);int line=y+108+i*20;RustUi.item(ctx,new ItemStack(ingredient.item()),x+190,line,18);var name=new ItemStack(ingredient.item()).getName().getString();RustUi.labelFit(ctx,name,x+211,line+4,73,RustUi.WHITE);RustUi.labelFit(ctx,""+ingredient.count(),x+288,line+4,30,RustUi.WHITE);
            int amount=0;if(client.player!=null)for(var stack:client.player.getInventory().main)if(stack.isOf(ingredient.item()))amount+=stack.getCount();RustUi.labelFit(ctx,""+amount,x+325,line+4,27,client.player.isCreative()||amount>=ingredient.count()?RustUi.GREEN:0xffde7656);}
        RustIcons.label(ctx,"ОЧЕРЕДЬ",x+5,y+222,64,RustUi.GRAY);queueOffset=Math.clamp(queueOffset,0,Math.max(0,RaidClient.crafts.size()-7));RustUi.queue(ctx,x+77,y+218,7,queueOffset);
        super.renderContent(ctx,mx,my,delta);
    }
    @Override public void renderBackground(DrawContext ctx,int mx,int my,float delta){}
    private int maxScroll(List<Integer> ids){return Math.max(0,(ids.size()+COLUMNS-1)/COLUMNS-ROWS);}
    int selectedRecipe(){return selected;}
    void verifyLayout(){var ids=visible();if(scrollRow<0||scrollRow>maxScroll(ids)||y+34+(ROWS-1)*CELL+23>=search.getY())throw new IllegalStateException("Rustcraft QA: craft grid bounds");}
    @Override protected boolean scrollContent(double mx,double my,double horizontal,double vertical){if(mx>=x+77&&mx<x+357&&my>=y+218&&my<y+238){queueOffset=Math.clamp(queueOffset-(int)Math.signum(vertical),0,Math.max(0,RaidClient.crafts.size()-7));return true;}if(mx>=x+76&&mx<x+182&&my>=y+30&&my<y+193){scrollRow=Math.clamp(scrollRow-(int)Math.signum(vertical),0,maxScroll(visible()));RustUiAudio.play("select");return true;}return super.scrollContent(mx,my,horizontal,vertical);}
    @Override protected boolean clickContent(double mx,double my,int button){if(button==0||button==1){if(my>=y+218&&my<y+238&&mx>=x+77&&mx<x+77+Math.min(7,RaidClient.crafts.size())*40){RaidClient.queueAction(queueOffset+(int)(mx-x-77)/40,button==0);RustUiAudio.play("select");return true;}if(button!=0)return super.clickContent(mx,my,button);var ids=visible();for(int n=scrollRow*COLUMNS;n<Math.min(ids.size(),(scrollRow+ROWS)*COLUMNS);n++){int sx=x+79+n%COLUMNS*CELL,sy=y+34+(n/COLUMNS-scrollRow)*CELL;if(mx>=sx&&mx<sx+23&&my>=sy&&my<sy+23){selected=ids.get(n);RustUiAudio.play("select");return true;}}}return super.clickContent(mx,my,button);}
    @Override public void close(){client.setScreen(parent);}
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(client.options.inventoryKey.matchesKey(key,scan)){RustInventoryMode.openRust();return true;}if(RustBindings.craft.matchesKey(key,scan)&&!search.isFocused()){close();return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public boolean shouldPause(){return false;}
}
