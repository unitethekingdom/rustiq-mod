package local.rustcraft.client;
import local.rustcraft.Rustcraft;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.text.*;
public final class RustUi {
    public static final int WHITE=0xffdeded5,GRAY=0xffaaa99e,RED=0xffa94332,GREEN=0xff8ca747;
    public static Text text(String text){return Text.literal(text).setStyle(Style.EMPTY.withFont(Rustcraft.id("rust")));}
    public static void label(DrawContext ctx,String text,int x,int y,int color){ctx.drawText(MinecraftClient.getInstance().textRenderer,text(text),x,y,color,false);}
    public static void labelFit(DrawContext ctx,String text,int x,int y,int width,int color){
        int measured=MinecraftClient.getInstance().textRenderer.getWidth(text(text));float scale=Math.min(1,width/(float)Math.max(1,measured));
        ctx.getMatrices().push();ctx.getMatrices().translate(x,y,0);ctx.getMatrices().scale(scale,scale,1);label(ctx,text,0,0,color);ctx.getMatrices().pop();
    }
    public static void centerFit(DrawContext ctx,String text,int center,int y,int width,int color){int measured=MinecraftClient.getInstance().textRenderer.getWidth(text(text));labelFit(ctx,text,center-Math.min(measured,width)/2,y,width,color);}
    public static void icon(DrawContext ctx,String name,int x,int y,int size){ctx.drawTexture(Rustcraft.id("textures/ui/icons/"+name+".png"),x,y,0,0,size,size,size,size);}
    public static void item(DrawContext ctx,net.minecraft.item.ItemStack stack,int x,int y,int size){var id=net.minecraft.registry.Registries.ITEM.getId(stack.getItem());var texture=Rustcraft.id("textures/item/"+id.getPath()+".png");if(id.getNamespace().equals("rustcraft")&&MinecraftClient.getInstance().getResourceManager().getResource(texture).isPresent())ctx.drawTexture(texture,x,y,0,0,size,size,size,size);else {ctx.getMatrices().push();ctx.getMatrices().translate(x,y,0);ctx.getMatrices().scale(size/16f,size/16f,1);ctx.drawItem(stack,0,0);ctx.getMatrices().pop();}}
    public static int hotbarCount(){var c=MinecraftClient.getInstance();return c.player!=null&&c.player.isCreative()&&RustInventoryMode.vanilla()?9:6;}
    public static int hotbarSize(int width){return Math.max(18,Math.min(24,(width-140)/hotbarCount()));}
    public static int hotbarX(int width){return Math.max(4,(width-112-(hotbarCount()*hotbarSize(width)+(hotbarCount()-1)*3))/2);}
    public static void panel(DrawContext ctx,int x,int y,int w,int h){ctx.fill(x,y,x+w,y+h,0x9a55564c);}
    /** Native ItemIcon.progressImage: circle_closed, radial360 from bottom, green native tint. */
    public static void lootProgress(DrawContext ctx,int x,int y,int size,float remaining){lootProgress(ctx,x,y,size,remaining,0xff9bce40);}
    public static void lootProgress(DrawContext ctx,int x,int y,int size,float remaining,int color){radialProgress(ctx,x,y,size,remaining,color,0);}
    public static void holdProgress(DrawContext ctx,int x,int y,int size,float progress){radialProgress(ctx,x,y,size,1,0x66505048,.39f);radialProgress(ctx,x,y,size,progress,WHITE,.39f);}
    private static void radialProgress(DrawContext ctx,int x,int y,int size,float remaining,int color,float inner){
        if(remaining<=0)return;ctx.draw();
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        com.mojang.blaze3d.systems.RenderSystem.disableCull();
        com.mojang.blaze3d.systems.RenderSystem.setShader(net.minecraft.client.render.GameRenderer::getPositionTexColorProgram);
        com.mojang.blaze3d.systems.RenderSystem.setShaderTexture(0,Rustcraft.id("textures/ui/loot_progress.png"));
        var b=net.minecraft.client.render.Tessellator.getInstance().begin(net.minecraft.client.render.VertexFormat.DrawMode.TRIANGLES,net.minecraft.client.render.VertexFormats.POSITION_TEXTURE_COLOR);
        var m=ctx.getMatrices().peek().getPositionMatrix();float cx=x+size*.5f,cy=y+size*.5f;
        int steps=Math.max(1,(int)Math.ceil(remaining*64));
        for(int i=0;i<steps;i++){
            double a=Math.PI/2+i*remaining*Math.PI*2/steps,z=Math.PI/2+(i+1)*remaining*Math.PI*2/steps;
            float ax=(float)Math.cos(a),ay=(float)Math.sin(a),bx=(float)Math.cos(z),by=(float)Math.sin(z);
            // Radial mesh clips the native mask into the circular ItemIcon progress shape.
            float ra=.5f,rb=.5f;
            b.vertex(m,cx+ax*inner*size,cy+ay*inner*size,0).texture(.5f+ax*inner,.5f+ay*inner).color(color);
            b.vertex(m,cx+ax*ra*size,cy+ay*ra*size,0).texture(.5f+ax*ra,.5f+ay*ra).color(color);
            b.vertex(m,cx+bx*rb*size,cy+by*rb*size,0).texture(.5f+bx*rb,.5f+by*rb).color(color);
            if(inner>0){
                b.vertex(m,cx+ax*inner*size,cy+ay*inner*size,0).texture(.5f+ax*inner,.5f+ay*inner).color(color);
                b.vertex(m,cx+bx*rb*size,cy+by*rb*size,0).texture(.5f+bx*rb,.5f+by*rb).color(color);
                b.vertex(m,cx+bx*inner*size,cy+by*inner*size,0).texture(.5f+bx*inner,.5f+by*inner).color(color);
            }
        }
        net.minecraft.client.render.BufferRenderer.drawWithGlobalProgram(b.end());
        com.mojang.blaze3d.systems.RenderSystem.enableCull();com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }
    public static void slot(DrawContext ctx,int x,int y,int size,boolean selected){ctx.fill(x,y,x+size,y+size,selected?0xcc397fa3:0x99545650);if(selected){ctx.fill(x,y+size-2,x+size,y+size,0xff74a4c4);}}
    public static String duration(long seconds){return seconds>=86400?seconds/86400+"д "+seconds%86400/3600+"ч":seconds>=3600?seconds/3600+"ч "+seconds%3600/60+"м":seconds>=60?seconds/60+"м "+seconds%60+"с":seconds+"с";}
    public static void bar(DrawContext ctx,int x,int y,int w,String icon,int value,int max,int color){
        ctx.fill(x,y,x+w,y+12,0xb34e5148);ctx.fill(x,y,x+Math.round(w*Math.clamp(value/(float)max,0,1)),y+12,color);icon(ctx,icon,x+4,y+2,8);label(ctx,""+value,x+17,y+2,WHITE);
    }
    public static void vitals(DrawContext ctx,int x,int y,int w){var p=MinecraftClient.getInstance().player;if(p==null)return;bar(ctx,x,y,w,"health",Math.round(p.getHealth()*5),Math.round(p.getMaxHealth()*5),0xff789238);bar(ctx,x,y+14,w,"water",RustVitalsClient.water,250,0xff347993);bar(ctx,x,y+28,w,"food",p.getHungerManager().getFoodLevel()*25,500,0xffae7a34);}
    public static boolean showStructureHealth(float hp,int max){var c=net.minecraft.client.MinecraftClient.getInstance();return c.player!=null&&(c.player.getMainHandStack().isOf(local.rustcraft.Rustcraft.HAMMER)||hp<=max*local.rustcraft.build.NativeSockets.HEALTH_THRESHOLD);}
    public static void structureHealth(DrawContext ctx,float health,int max){
        int cx=ctx.getScaledWindowWidth()/2,y=ctx.getScaledWindowHeight()/2-42,w=100;
        ctx.fill(cx-w/2,y,cx+w/2,y+3,0x80505048);ctx.fill(cx-w/2,y,cx-w/2+Math.round(w*Math.clamp(health/max,0,1)),y+3,WHITE);
        centerFit(ctx,Math.round(Math.max(0,health))+" / "+max,cx,y-11,w,WHITE);
    }
    public static void actionHint(DrawContext ctx,String title){
        if(RustInteraction.pickingUp())return;
        int cx=ctx.getScaledWindowWidth()/2,y=ctx.getScaledWindowHeight()/2+16;
        centerFit(ctx,"["+RustBindings.actionName()+"] "+title,cx,y,150,WHITE);
        centerFit(ctx,"УДЕРЖИВАЙ ДЛЯ ДЕЙСТВИЙ",cx,y+12,150,GRAY);
    }
    public static void queue(DrawContext ctx,int x,int y,int maximum){
        queue(ctx,x,y,maximum,0);
    }
    public static void queue(DrawContext ctx,int x,int y,int maximum,int offset){
        for(int i=0;i<Math.min(maximum,RaidClient.crafts.size()-offset);i++){var job=RaidClient.crafts.get(i+offset);if(job.recipe()<0||job.recipe()>=RustCrafting.RECIPES.size())continue;panel(ctx,x+i*40,y,38,20);item(ctx,new net.minecraft.item.ItemStack(RustCrafting.RECIPES.get(job.recipe()).output()),x+i*40+1,y+2,17);label(ctx,(job.ticks()+19)/20+"с",x+i*40+19,y+6,WHITE);}
    }
    public static void register(){
        HandledScreens.register(Furnaces.SMALL_SCREEN,RustFurnaceScreen::new);HandledScreens.register(Furnaces.LARGE_SCREEN,RustFurnaceScreen::new);HandledScreens.register(Raids.CUPBOARD_SCREEN,RustCupboardScreen::new);HandledScreens.register(Storage.SMALL_SCREEN,RustStorageScreen::new);HandledScreens.register(Storage.LARGE_SCREEN,RustStorageScreen::new);
        HudRenderCallback.EVENT.register((ctx,tick)->{
            var c=MinecraftClient.getInstance();if(c.player==null||c.options.hudHidden||c.currentScreen!=null)return;
            int w=ctx.getScaledWindowWidth(),h=ctx.getScaledWindowHeight(),size=hotbarSize(w),x=hotbarX(w),y=h-size-5;
            for(int i=0;i<hotbarCount();i++){int sx=x+i*(size+3),inset=(size-16)/2;slot(ctx,sx,y,size,c.player.getInventory().selectedSlot==i&&!c.player.getInventory().getStack(i).isEmpty());item(ctx,c.player.getInventory().getStack(i),sx+2,y+2,size-4);ctx.drawItemInSlot(c.textRenderer,c.player.getInventory().getStack(i),sx+inset,y+inset);}
            var house=RaidClient.house;int bx=w-108,by=h-47;
            vitals(ctx,bx,by,102);
            if(house.cupboard()>=0){int gap=RaidClient.crafts.isEmpty()?0:14;panel(ctx,bx,by-gap-40,102,37);labelFit(ctx,"СТРОИТЕЛЬСТВО",bx+4,by-gap-37,94,GRAY);icon(ctx,house.authorized()?"authorize":"deauthorize",bx+4,by-gap-25,9);labelFit(ctx,house.authorized()?"РАЗРЕШЕНО":"ЗАПРЕЩЕНО",bx+17,by-gap-25,81,house.authorized()?GREEN:0xffe96950);labelFit(ctx,house.seconds()>0?"СОДЕРЖАНИЕ: "+duration(house.seconds()):"ПОСТРОЙКА ГНИЁТ",bx+4,by-gap-13,94,house.seconds()>0?WHITE:0xffe96950);}
            if(!RaidClient.crafts.isEmpty()){
                var first=RaidClient.crafts.getFirst();if(first.recipe()>=0&&first.recipe()<RustCrafting.RECIPES.size()){
                    int cy=by-14;ctx.fill(bx,cy,bx+102,cy+12,0xff648334);
                    labelFit(ctx,RustCrafting.RECIPES.get(first.recipe()).name(),bx+4,cy+2,75,WHITE);
                    String seconds=(first.ticks()+19)/20+"с";centerFit(ctx,seconds,bx+91,cy+2,19,WHITE);
                }
            }
            if(RaidClient.launcher(c)){label(ctx,RaidClient.reloading?"ПЕРЕЗАРЯДКА…":"РАКЕТА  "+Raids.rounds(c.player.getMainHandStack())+" / 1",x,y-13,WHITE);}
            if(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity() instanceof RaidEntity entity){
                if(entity.kind().container()){if(showStructureHealth(entity.health(),entity.kind().maxHealth())&&entity.kind()!=RaidKind.LOOT_BAG&&entity.kind()!=RaidKind.CORPSE&&(!entity.kind().worldLoot()||entity.kind().barrel()))structureHealth(ctx,entity.health(),entity.kind().maxHealth());if(entity.kind().worldLoot()){if(!entity.kind().barrel())centerFit(ctx,"["+RustBindings.actionName()+"] ОТКРЫТЬ",w/2,h/2+16,150,WHITE);}else if(entity.kind()!=RaidKind.BARRICADE&&entity.kind()!=RaidKind.SLEEPING_BAG&&entity.kind()!=RaidKind.LADDER)actionHint(ctx,entity.kind()==RaidKind.SLEEPING_BAG?"ИЗМЕНИТЬ НАЗВАНИЕ":entity.kind()==RaidKind.SLEEPER||entity.kind()==RaidKind.CORPSE?"ОБЫСКАТЬ":"ОТКРЫТЬ");}
                else if(entity.dud())centerFit(ctx,"["+RustBindings.actionName()+"] ПОДЖЕЧЬ",w/2,h/2+18,w-24,WHITE);
            }
        });
    }
}
