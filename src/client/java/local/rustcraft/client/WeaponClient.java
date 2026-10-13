package local.rustcraft.client;
import local.rustcraft.weapon.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.math.MathHelper;

public final class WeaponClient {
    private static WeaponType selected;private static int slot=-1;
    private static boolean previousAttack;private static long lastRequest=-1;
    public static float ads;private static float oldAds;
    public static String animation="idle";public static double animationStart;
    public static boolean reloading;private static double reloadEnd;private static double hitUntil;private static boolean head;
    public static boolean drawing;public static double drawStart;private static boolean drawFromAttack;private static double bowRedrawAt;
    public static boolean firingCrossbow(){return (animation.equals("fire")||animation.equals("fire_ads"))&&now()-animationStart<.3/AnimationPace.WEAPON;}
    public static double now(){return System.nanoTime()/1e9;}
    public static boolean holding(MinecraftClient c){return c.player!=null&&Weapons.type(c.player.getMainHandStack())!=null;}
    public static boolean aimed(){var c=MinecraftClient.getInstance();return holding(c)&&c.currentScreen==null&&c.options.useKey.isPressed()&&!reloading&&!RustFreelook.held()&&EquipClient.ready();}
    private static void send(int action){if(ClientPlayNetworking.canSend(GunPayload.ID))ClientPlayNetworking.send(new GunPayload(action,aimed()));}
    public static void press(){var c=MinecraftClient.getInstance();if(c.world==null||RustInputGuard.blocked()||!EquipClient.ready()||!c.player.isOnGround())return;long tick=c.world.getTime();if(Weapons.type(c.player.getMainHandStack())==WeaponType.BOW){if(lastRequest==tick)return;if(drawing&&c.options.useKey.isPressed()&&now()-drawStart>=AnimationPace.bowDraw()){fireBow();lastRequest=tick;}else if(!drawing&&!c.options.useKey.isPressed()&&now()>=bowRedrawAt)beginDraw(true);return;}if(lastRequest!=tick){send(GunPayload.FIRE);lastRequest=tick;}previousAttack=true;}
    private static void fireBow(){send(GunPayload.FIRE);drawing=false;bowRedrawAt=now()+.3/AnimationPace.WEAPON;}
    private static void beginDraw(boolean attack){var c=MinecraftClient.getInstance();if(!c.player.isCreative()&&c.player.getInventory().count(AmmoType.selected(c.player.getMainHandStack()).item())==0)return;send(GunPayload.DRAW);drawing=true;drawStart=now();drawFromAttack=attack;play("draw");}
    public static void cancelDraw(){if(drawing){send(GunPayload.CANCEL_DRAW);drawing=false;play("cancel");}}
    public static void cycleAmmo(){cancelDraw();send(GunPayload.CYCLE_AMMO);}
    public static void reload(){send(GunPayload.RELOAD);}
    public static void play(String name){if(name.equals("deploy"))EquipClient.deployed();animation=name;animationStart=now();}
    public static float aim(float delta){return RustFreelook.held()?0:MathHelper.lerp(delta,oldAds,ads);}
    public static void register(){
        ClientPlayNetworking.registerGlobalReceiver(GunFeedback.ID,(p,ctx)->ctx.client().execute(()->{
            var c=ctx.client();if(!holding(c)||Weapons.type(c.player.getMainHandStack()).ordinal()!=p.weapon())return;
            // Magazine state is authoritative in the feedback packet; waiting for
            // a later inventory sync leaves a ghost arrow after firing/loading.
            if(p.event()!=GunFeedback.HIT)Weapons.rounds(c.player.getMainHandStack(),p.rounds());
            switch(p.event()){
                case GunFeedback.SHOT -> {drawing=false;if(Weapons.type(c.player.getMainHandStack())==WeaponType.BOW)bowRedrawAt=Math.max(bowRedrawAt,now()+.18);c.player.setYaw(c.player.getYaw()+p.yaw());c.player.setPitch(MathHelper.clamp(c.player.getPitch()-p.pitch(),-90,90));play(aimed()?"fire_ads":"fire");if(Boolean.getBoolean("rustcraft.fixesSmoke")&&Weapons.type(c.player.getMainHandStack())==WeaponType.CROSSBOW)FixesClientQA.captureCrossbowFire();}
                case GunFeedback.RELOAD -> {reloading=true;reloadEnd=now()+p.ticks()/20d;play("reload");}
                case GunFeedback.LOADED,GunFeedback.CANCEL -> {reloading=false;play("idle");if(p.event()==GunFeedback.CANCEL)c.getSoundManager().stopSounds(local.rustcraft.Rustcraft.id(Weapons.type(c.player.getMainHandStack()).id+".reload"),SoundCategory.PLAYERS);}
                case GunFeedback.EMPTY -> play("dry");
                case GunFeedback.EQUIP -> play("deploy");
                case GunFeedback.HIT -> {hitUntil=now()+.18;head=p.ticks()==1;}
            }
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,c)->{selected=null;reloading=false;ads=oldAds=0;previousAttack=false;lastRequest=-1;drawing=false;bowRedrawAt=0;});
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.player==null||c.world==null)return;var t=Weapons.type(c.player.getMainHandStack());
            if(t!=selected||slot!=c.player.getInventory().selectedSlot){
                if(selected!=null)c.getSoundManager().stopSounds(local.rustcraft.Rustcraft.id(selected.id+".reload"),SoundCategory.PLAYERS);
                drawing=false;bowRedrawAt=0;selected=t;slot=c.player.getInventory().selectedSlot;reloading=false;previousAttack=false;lastRequest=-1;ads=oldAds=0;if(t!=null){play("deploy");send(GunPayload.EQUIP);}
            }
            oldAds=ads;ads+=(aimed()?1-ads:-ads)*.4f;
            if(t==WeaponType.CROSSBOW&&(animation.equals("fire")||animation.equals("fire_ads")||animation.equals("dry"))&&now()-animationStart>=.3/AnimationPace.WEAPON)play("idle");
            boolean attack=t!=null&&!RustInputGuard.blocked()&&c.options.attackKey.isPressed();
            if(t==WeaponType.BOW){boolean use=!RustInputGuard.blocked()&&c.options.useKey.isPressed();if(c.currentScreen!=null)cancelDraw();if(drawing&&drawFromAttack&&!attack){if(now()-drawStart>=AnimationPace.bowDraw())fireBow();else if(use)drawFromAttack=false;else cancelDraw();}else if(drawing&&!drawFromAttack&&!use)cancelDraw();if(use&&EquipClient.ready()&&!drawing&&now()>=bowRedrawAt)beginDraw(false);if(attack&&!previousAttack)press();}else if(attack&&(t.automatic||!previousAttack))press();previousAttack=attack;
        });
        HudRenderCallback.EVENT.register((ctx,tick)->{
            var c=MinecraftClient.getInstance();if(!holding(c)||c.options.hudHidden||c.currentScreen!=null)return;var stack=c.player.getMainHandStack();var t=Weapons.type(stack);int x=RustUi.hotbarX(ctx.getScaledWindowWidth()),y=ctx.getScaledWindowHeight()-57;
            String text=t.label+"   "+Weapons.rounds(stack)+" / "+t.capacity;RustUi.labelFit(ctx,text,x,y,180,RustUi.WHITE);
            var ammo=AmmoType.selected(stack);int stock=c.player.getInventory().count(ammo.item());String hint=reloading?"Перезарядка…":drawing?"Натяжение: "+(int)(Math.min(1,(now()-drawStart)/AnimationPace.bowDraw())*100)+"%":stock+" × "+ammo.label+"   R";RustUi.labelFit(ctx,hint,x,y+11,180,RustUi.GRAY);
            if(reloading){float progress=1-(float)((reloadEnd-now())/(AnimationPace.scaledTicks(t.id,t.reloadTicks)/20d));ctx.fill(x,y+22,x+100,y+24,0x88444444);ctx.fill(x,y+22,x+(int)(100*MathHelper.clamp(progress,0,1)),y+24,0xffad4232);}
            if(now()<hitUntil){int cx=ctx.getScaledWindowWidth()/2,cy=ctx.getScaledWindowHeight()/2,color=head?0xffe75745:0xffeeeeee;for(int sx:new int[]{-1,1})for(int sy:new int[]{-1,1})for(int i=4;i<9;i++)ctx.fill(cx+sx*i,cy+sy*i,cx+sx*i+1,cy+sy*i+1,color);}
        });
    }
}
