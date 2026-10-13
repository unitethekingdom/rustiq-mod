package local.rustcraft.client;
import local.rustcraft.mining.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;

public final class MiningClient {
    private static ToolType selected;private static int slot=-1;private static double next;private static long last=-1;
    private static net.minecraft.client.sound.SoundInstance burn;
    private record Gain(int resource,int count,boolean bonus,double start){}
    private static final java.util.List<Gain> gains=new java.util.ArrayList<>();
    public static boolean holding(MinecraftClient c){return c.player!=null&&Mining.type(c.player.getMainHandStack())!=null;}
    private static void send(int action){if(ClientPlayNetworking.canSend(MiningPayload.ID))ClientPlayNetworking.send(new MiningPayload(action));}
    public static void press(){var c=MinecraftClient.getInstance();if(!holding(c)||c.world==null||c.currentScreen!=null||!ToolClient.ready())return;var t=Mining.type(c.player.getMainHandStack());if(WeaponClient.now()<next||last==c.world.getTime())return;next=WeaponClient.now()+Math.max(t.interval,Math.max(local.rustcraft.weapon.AnimationPace.duration(t.id,"fire"),local.rustcraft.weapon.AnimationPace.duration(t.id,Mining.lit(c.player.getMainHandStack())?"lit_fire":"fire2")));last=c.world.getTime();send(MiningPayload.ATTACK);}
    public static void use(){var c=MinecraftClient.getInstance();if(holding(c)&&ToolClient.ready()&&Mining.type(c.player.getMainHandStack())==ToolType.TORCH){send(MiningPayload.TOGGLE_TORCH);ToolClient.play(Mining.lit(c.player.getMainHandStack())?"extinguish":"ignite");}}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(GatherFeedback.ID,(p,ctx)->ctx.client().execute(()->{if(p.resource()<0||p.resource()>3||p.count()<1||p.count()>1000)return;if(gains.size()>=5)gains.removeFirst();gains.add(new Gain(p.resource(),p.count(),p.bonus(),WeaponClient.now()));}));
        ClientPlayNetworking.registerGlobalReceiver(MiningFeedback.ID,(p,ctx)->ctx.client().execute(()->{var c=ctx.client();if(!holding(c)||Mining.type(c.player.getMainHandStack()).ordinal()!=p.tool())return;if(!p.hit()){String event=Mining.lit(c.player.getMainHandStack())?"lit_fire":p.variant()==1?"fire2":"fire";ToolClient.play(event);next=WeaponClient.now()+local.rustcraft.weapon.AnimationPace.duration(Mining.type(c.player.getMainHandStack()).id,event);}}));
        ClientPlayConnectionEvents.DISCONNECT.register((h,c)->{selected=null;slot=-1;next=0;last=-1;gains.clear();});
        ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.player==null)return;var t=Mining.type(c.player.getMainHandStack());int current=c.player.getInventory().selectedSlot;if(t!=selected||slot!=current){selected=t;slot=current;next=0;last=-1;if(t!=null){ToolClient.play(Mining.lit(c.player.getMainHandStack())?"lit_deploy":"deploy");send(MiningPayload.EQUIP);}}if(t!=null&&c.currentScreen==null&&c.options.attackKey.isPressed())press();});
        ClientTickEvents.END_CLIENT_TICK.register(c->{boolean active=c.player!=null&&Mining.lit(c.player.getMainHandStack())&&!c.player.isSubmergedInWater();if(!active){if(burn!=null)c.getSoundManager().stop(burn);burn=null;}else if(burn==null){burn=new net.minecraft.client.sound.PositionedSoundInstance(local.rustcraft.Rustcraft.id("rust_torch.burn"),net.minecraft.sound.SoundCategory.PLAYERS,.2f,1,net.minecraft.client.sound.SoundInstance.createRandom(),true,0,net.minecraft.client.sound.SoundInstance.AttenuationType.NONE,0,0,0,true);c.getSoundManager().play(burn);}});
        HudRenderCallback.EVENT.register((ctx,tick)->{var c=MinecraftClient.getInstance();double now=WeaponClient.now();gains.removeIf(g->now-g.start>3);if(c.player==null||c.currentScreen!=null||c.options.hudHidden)return;int x=ctx.getScaledWindowWidth()-106,y=ctx.getScaledWindowHeight()-180;for(var g:gains){var item=switch(g.resource){case 0->local.rustcraft.Rustcraft.STONES;case 1->Mining.SULFUR_ORE;case 2->Mining.METAL_ORE;default->Mining.HQM_ORE;};ctx.drawItem(new net.minecraft.item.ItemStack(item),x,y);String name=g.resource==0?"Камни":g.resource==1?"Сера":g.resource==2?"Железо":"МВК";RustUi.labelFit(ctx,"+"+g.count+" "+name,x+18,y+4,84,g.bonus?0xffded184:RustUi.WHITE);y-=18;}});
        HudRenderCallback.EVENT.register((ctx,tick)->{var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null||c.options.hudHidden)return;if(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity() instanceof OreNodeEntity ore){RustUi.centerFit(ctx,ore.kind().label+" · "+(int)ore.health()+" / 500",ctx.getScaledWindowWidth()/2,ctx.getScaledWindowHeight()/2+21,220,RustUi.WHITE);if(holding(c))RustUi.centerFit(ctx,"Попадай по жёлтой метке",ctx.getScaledWindowWidth()/2,ctx.getScaledWindowHeight()/2+33,220,0xffe8cf75);}});
    }
}
