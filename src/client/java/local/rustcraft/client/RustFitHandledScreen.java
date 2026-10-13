package local.rustcraft.client;

import net.minecraft.client.gui.DrawContext;

import net.minecraft.client.gui.screen.ingame.HandledScreen;

import net.minecraft.entity.player.PlayerInventory;

import net.minecraft.screen.ScreenHandler;

import net.minecraft.text.Text;



/** Scale the whole container and its input coordinates together on small GUI surfaces. */

public abstract class RustFitHandledScreen<T extends ScreenHandler> extends HandledScreen<T> {

    private float uiScale=1;

    private int selectedItem=-1;private net.minecraft.screen.slot.Slot pendingDrag;private double pressX,pressY;private boolean dragging;

    private boolean hoverLoot;
    private java.util.function.BooleanSupplier shiftHeld=RustFitHandledScreen::hasShiftDown;
    void shiftInput(java.util.function.BooleanSupplier held){shiftHeld=held;}
    private long lootArmTick=-1;
    private void transfer(int slot,int mode){if(net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(local.rustcraft.input.InventoryTransfer.Request.ID))net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new local.rustcraft.input.InventoryTransfer.Request(handler.syncId,slot,mode));}
    private final local.rustcraft.input.HoverLootQueue lootQueue=new local.rustcraft.input.HoverLootQueue();
    private java.util.function.BooleanSupplier lootHeld=()->hasShiftDown()&&org.lwjgl.glfw.GLFW.glfwGetMouseButton(client.getWindow().getHandle(),1)==org.lwjgl.glfw.GLFW.GLFW_PRESS;
    private java.util.function.DoubleSupplier lootClock=WeaponClient::now;
    void lootInput(java.util.function.BooleanSupplier held,java.util.function.DoubleSupplier clock){lootHeld=held;lootClock=clock;}
    private void loot(double mx,double my){var slot=hit(mx,my);if(slot!=null&&slot.hasStack()&&slot.canTakeItems(client.player))lootQueue.hover(slot.id,slot.inventory==client.player.getInventory()?0:1,lootClock.getAsDouble());}
    public void beginHoverLoot(double mx,double my){if(!hoverLoot){hoverLoot=true;lootQueue.endHold();}loot(mx/uiScale,my/uiScale);}
    public void continueHoverLoot(double mx,double my){if(hoverLoot)loot(mx/uiScale,my/uiScale);}
    private void lootFrame(double mx,double my){
        if(client.world==null)return;
        if(!lootHeld.getAsBoolean()){if(hoverLoot)lootQueue.endHold();hoverLoot=false;}
        else if(this instanceof RustContainerScreen<?>)beginHoverLoot(mx,my);
        int head=lootQueue.head();long tick=client.world.getTime();
        if(head>=0&&tick!=lootArmTick){transfer(head,local.rustcraft.input.InventoryTransfer.START);lootArmTick=tick;}
        lootQueue.tick(lootClock.getAsDouble(),id->{var slot=handler.getSlot(id);if(slot.hasStack()&&slot.canTakeItems(client.player))transfer(id,local.rustcraft.input.InventoryTransfer.FINISH);});
    }
    private void lootProgress(DrawContext ctx){
        for(var slot:handler.slots)if(slot.x>=0&&slot.hasStack()&&lootQueue.queued(slot.id))RustUi.lootProgress(ctx,x+slot.x-2,y+slot.y-1,20,lootQueue.remaining(slot.id,lootClock.getAsDouble()));
    }
    public boolean itemSelected(int id){return selectedItem==id;}

    private net.minecraft.screen.slot.Slot hit(double mx,double my){for(var slot:handler.slots)if(slot.x>=0&&slot.isEnabled()&&mx>=x+slot.x-6&&mx<x+slot.x+22&&my>=y+slot.y-5&&my<y+slot.y+23)return slot;return null;}

    @Override protected void drawSlot(DrawContext ctx,net.minecraft.screen.slot.Slot slot){if(!slot.hasStack())return;RustUi.item(ctx,slot.getStack(),slot.x-4,slot.y-3,24);ctx.drawItemInSlot(textRenderer,slot.getStack(),slot.x+6,slot.y+7);}

    private void details(DrawContext ctx){if(selectedItem<0||selectedItem>=handler.slots.size())return;var slot=handler.getSlot(selectedItem);if(!slot.hasStack()){selectedItem=-1;return;}var stack=slot.getStack();int px=x+209,py=y+35;RustUi.panel(ctx,px,py,194,108);RustUi.item(ctx,stack,px+7,py+8,28);RustUi.labelFit(ctx,stack.getName().getString(),px+41,py+8,146,RustUi.WHITE);var type=local.rustcraft.weapon.Weapons.type(stack);String info=type!=null?"Урон: "+(int)(type.damage*5)+" · Магазин: "+local.rustcraft.weapon.Weapons.rounds(stack)+" / "+type.capacity:stack.isDamageable()?"Прочность: "+(stack.getMaxDamage()-stack.getDamage())+" / "+stack.getMaxDamage():"Количество: "+stack.getCount();RustUi.labelFit(ctx,info,px+7,py+44,180,RustUi.WHITE);if(local.rustcraft.medical.Medical.key(stack)!=null){RustUi.labelFit(ctx,stack.isOf(local.rustcraft.medical.Medical.SYRINGE)?"+15 HP сразу, +20 HP постепенно":"Восстанавливает 3 HP",px+7,py+58,180,RustUi.GRAY);RustUi.labelFit(ctx,"ЛКМ: себе · ПКМ: другому",px+7,py+69,180,RustUi.GRAY);}else RustUi.labelFit(ctx,type!=null?"Оружие. Патроны заряжаются из инвентаря.":stack.isDamageable()?"Инструмент для добычи и ближнего боя.":"Материал, компонент или размещаемый предмет.",px+7,py+59,180,RustUi.GRAY);RustUi.panel(ctx,px+7,py+82,84,19);RustIcons.button(ctx,"ВЫБРОСИТЬ",px+7,py+82,84,19,RustUi.WHITE);if(type!=null){RustUi.panel(ctx,px+99,py+82,87,19);RustIcons.button(ctx,"ВЫГРУЗИТЬ",px+99,py+82,87,19,RustUi.WHITE);}}



    protected RustFitHandledScreen(T handler,PlayerInventory inventory,Text title){super(handler,inventory,title);}

    @Override public boolean shouldPause(){return false;}
    public float uiScale(){return uiScale;}

    public int left(){return x;}public int top(){return y;}

    @Override protected void init(){
        hoverLoot=false;lootQueue.clear();

        uiScale=Math.min(1,Math.min(width/(float)(backgroundWidth+8),height/(float)(backgroundHeight+8)));

        width=(int)Math.ceil(width/uiScale);height=(int)Math.ceil(height/uiScale);super.init();

    }

    @Override public final void render(DrawContext ctx,int mx,int my,float delta){

        lootFrame(mx,my);
        ctx.getMatrices().push();ctx.getMatrices().scale(uiScale,uiScale,1);renderContent(ctx,(int)(mx/uiScale),(int)(my/uiScale),delta);lootProgress(ctx);ctx.getMatrices().pop();

        if(selectedItem<0&&!hoverLoot)drawMouseoverTooltip(ctx,mx,my);

    }

    protected void renderContent(DrawContext ctx,int mx,int my,float delta){super.render(ctx,mx,my,delta);details(ctx);}

    @Override public boolean mouseClicked(double mx,double my,int button){double ax=mx/uiScale,ay=my/uiScale;
        if(button==0&&shiftHeld.getAsBoolean())return true;

        if(button==0&&selectedItem>=0&&ax>=x+216&&ax<x+395&&ay>=y+117&&ay<y+136){if(ax<x+300)onMouseClick(handler.getSlot(selectedItem),selectedItem,1,net.minecraft.screen.slot.SlotActionType.THROW);else local.rustcraft.client.CombatClient.unload(selectedItem);return true;}

        if(button==1&&lootHeld.getAsBoolean()&&this instanceof RustContainerScreen<?>){beginHoverLoot(mx,my);return true;}
        if(button==1){var slot=hit(ax,ay);if(slot!=null&&slot.hasStack()&&handler.getCursorStack().isEmpty()){lootQueue.endHold();loot(ax,ay);lootQueue.endHold();transfer(slot.id,local.rustcraft.input.InventoryTransfer.START);lootArmTick=client.world.getTime();}return true;}
        var slot=hit(ax,ay);if(button==0&&!shiftHeld.getAsBoolean()&&handler.getCursorStack().isEmpty()&&slot!=null&&slot.hasStack()){selectedItem=slot.id;pendingDrag=slot;pressX=ax;pressY=ay;dragging=false;RustUiAudio.play("select");return true;}if(slot==null)selectedItem=-1;return super.mouseClicked(ax,ay,button);}

    @Override public boolean mouseReleased(double mx,double my,int button){if(button==1){if(hoverLoot){hoverLoot=false;lootQueue.endHold();}return true;}if(button==0&&pendingDrag!=null){if(dragging){var target=hit(mx/uiScale,my/uiScale);if(target!=null&&!shiftHeld.getAsBoolean())onMouseClick(target,target.id,0,net.minecraft.screen.slot.SlotActionType.PICKUP);}pendingDrag=null;dragging=false;return true;}if(button==0&&shiftHeld.getAsBoolean())return true;return super.mouseReleased(mx/uiScale,my/uiScale,button);}

    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy){if(button==1){if(hoverLoot&&lootHeld.getAsBoolean())continueHoverLoot(mx,my);return true;}if(button==0&&shiftHeld.getAsBoolean())return true;if(button==0&&pendingDrag!=null){if(!dragging&&Math.hypot(mx/uiScale-pressX,my/uiScale-pressY)>3){onMouseClick(pendingDrag,pendingDrag.id,0,net.minecraft.screen.slot.SlotActionType.PICKUP);dragging=true;selectedItem=-1;}return true;}return dragContent(mx/uiScale,my/uiScale,button,dx/uiScale,dy/uiScale);}

    @Override public void mouseMoved(double mx,double my){if(hoverLoot&&lootHeld.getAsBoolean())continueHoverLoot(mx,my);super.mouseMoved(mx/uiScale,my/uiScale);}

    protected boolean dragContent(double mx,double my,int button,double dx,double dy){return super.mouseDragged(mx,my,button,dx,dy);}

    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){return super.mouseScrolled(mx/uiScale,my/uiScale,horizontal,vertical);}
    @Override public void removed(){lootQueue.clear();hoverLoot=false;super.removed();}

}

