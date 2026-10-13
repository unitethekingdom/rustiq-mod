package local.rustcraft.client;

import local.rustcraft.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;

public final class RaidClient {
    public static java.util.List<CraftStatus.Entry> crafts=java.util.List.of();
    public static HouseStatus house=new HouseStatus(-1,false,0,0,0,0,0);
    public static String animation="idle";public static double animationStart;
    public static float ads,oldAds;public static boolean reloading;
    private static net.minecraft.world.World rememberedWorld;
    private static final java.util.Map<Integer,net.minecraft.client.network.OtherClientPlayerEntity> corpseModels=new java.util.HashMap<>();
    private static ItemStack selected=ItemStack.EMPTY;private static long lastShot;
    private static final java.util.Map<Integer,SatchelFuseSound> fuses=new java.util.HashMap<>();
    private static final java.util.Map<Integer,FurnaceLoopSound> ovens=new java.util.HashMap<>();
    public static boolean holding(MinecraftClient c){return c.player!=null&&(c.player.getMainHandStack().isOf(Raids.LAUNCHER)||c.player.getMainHandStack().isOf(Raids.C4)||(c.player.getMainHandStack().isOf(Raids.SATCHEL)||c.player.getMainHandStack().isOf(RustResources.BEANCAN)));}
    public static boolean launcher(MinecraftClient c){return c.player!=null&&c.player.getMainHandStack().isOf(Raids.LAUNCHER);}
    public static float aim(float delta){return RustFreelook.held()?0:MathHelper.lerp(delta,oldAds,ads);}
    public static void play(String event){if(event.equals("deploy"))EquipClient.deployed();animation=event;animationStart=WeaponClient.now();}
    public static void send(int action,int target){if(ClientPlayNetworking.canSend(RaidPayload.ID))ClientPlayNetworking.send(new RaidPayload(action,target,action==RaidPayload.FIRE&&ads>.5));}
    public static void press(){var c=MinecraftClient.getInstance();if(c.world!=null&&c.currentScreen==null&&EquipClient.ready()&&(!launcher(c)||c.player.isOnGround())&&c.world.getTime()!=lastShot){lastShot=c.world.getTime();send(RaidPayload.FIRE,0);}}
    public static void queueAction(int index,boolean cancel){if(index>=0&&index<crafts.size()&&ClientPlayNetworking.canSend(CraftQueuePayload.ID)){ClientPlayNetworking.send(new CraftQueuePayload(crafts.get(index).id(),cancel));RustUiAudio.play("select");}}
    public static void reload(){send(RaidPayload.RELOAD,0);}
    public static void register(){
        RaidEffects.register();
        WorldRenderEvents.START.register(ctx->DonorViewMotion.recoilFrame(MinecraftClient.getInstance()));
        ClientPlayNetworking.registerGlobalReceiver(CraftStatus.ID,(payload,context)->context.client().execute(()->crafts=payload.jobs()));
        ClientPlayNetworking.registerGlobalReceiver(HouseStatus.ID,(payload,context)->context.client().execute(()->house=payload));
        ClientPlayNetworking.registerGlobalReceiver(RaidFeedback.ID,(payload,context)->context.client().execute(()->{
            if(launcher(context.client()))Raids.rounds(context.client().player.getMainHandStack(),payload.rounds());
            switch(payload.event()){
                case RaidFeedback.SHOT->{play(ads>.5?"fire_ads":"fire");if(launcher(context.client())){var p=context.client().player;local.rustcraft.client.donor.FxManager.play("rocket_launch",p.getEyePos().add(p.getRotationVec(1).multiply(.8)).add(p.getRotationVec(1).crossProduct(new Vec3d(0,1,0)).normalize().multiply(.12)).add(0,-.12,0),p.getRotationVec(1));}if(launcher(context.client())){DonorViewMotion.recoil(payload.yaw(),payload.pitch());}}
                case RaidFeedback.RELOAD->{reloading=true;play("reload");}
                case RaidFeedback.LOADED,RaidFeedback.CANCEL->{reloading=false;play("idle");}
                case RaidFeedback.ATTACHED->play("attach");
                case RaidFeedback.EMPTY->play("dry");
            }
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler,c)->{for(var sound:ovens.values())c.getSoundManager().stop(sound);ovens.clear();corpseModels.clear();DonorViewMotion.clear();if(rememberedWorld!=null){Cupboards.clear(rememberedWorld);BuildingIndex.clear(rememberedWorld);rememberedWorld=null;}for(var sound:fuses.values())c.getSoundManager().stop(sound);fuses.clear();house=new HouseStatus(-1,false,0,0,0,0,0);crafts=java.util.List.of();reloading=false;ads=oldAds=0;selected=ItemStack.EMPTY;});
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.world==null)corpseModels.clear();else corpseModels.keySet().removeIf(id->!(c.world.getEntityById(id) instanceof RaidEntity e)||e.kind()!=RaidKind.CORPSE&&e.kind()!=RaidKind.SLEEPER);
            fuses.entrySet().removeIf(entry->{if(c.world==null||!(c.world.getEntityById(entry.getKey()) instanceof RaidEntity e)||e.isRemoved()||e.dud()||e.fuse()<=0){c.getSoundManager().stop(entry.getValue());return true;}return false;});
            if(c.world!=null)for(var entity:c.world.getEntities())if(entity instanceof RaidEntity e&&e.kind().wick()&&!e.dud()&&e.fuse()>0&&!fuses.containsKey(e.getId())){var sound=new SatchelFuseSound(e);fuses.put(e.getId(),sound);c.getSoundManager().play(sound);}
            ovens.entrySet().removeIf(entry->{if(c.world==null||!(c.world.getEntityById(entry.getKey()) instanceof RaidEntity e)||e.isRemoved()||!e.lit()){c.getSoundManager().stop(entry.getValue());return true;}return false;});
            if(c.world!=null)for(var entity:c.world.getEntities())if(entity instanceof RaidEntity e&&Furnaces.oven(e.kind())&&e.lit()&&!ovens.containsKey(e.getId())){var sound=new FurnaceLoopSound(e);ovens.put(e.getId(),sound);c.getSoundManager().play(sound);}
            rememberedWorld=c.world;oldAds=ads;boolean aim=launcher(c)&&c.currentScreen==null&&c.options.useKey.isPressed()&&!reloading&&!RustFreelook.held()&&EquipClient.ready();ads=MathHelper.clamp(ads+(aim?.25f:-.15f),0,1);
            if(c.player==null)return;var stack=c.player.getMainHandStack();if(stack.getItem()!=selected.getItem()){if(stack.isOf(Raids.LAUNCHER)||stack.isOf(RustResources.BEANCAN))play("deploy");else animation="idle";reloading=false;selected=stack;}
        });
        EntityRendererRegistry.register(Raids.ENTITY,Renderer::new);
        BuiltinItemRendererRegistry.INSTANCE.register(Raids.LAUNCHER,WeaponModels::item);
        for(var item:new net.minecraft.item.Item[]{Raids.ROCKET,Raids.C4,Raids.SATCHEL,Raids.CUPBOARD,Storage.SMALL,Storage.LARGE,Furnaces.SMALL,Furnaces.LARGE,Furnaces.LADDER})BuiltinItemRendererRegistry.INSTANCE.register(item,RaidClient::item);
        BuiltinItemRendererRegistry.INSTANCE.register(RustResources.BEANCAN,WeaponModels::item);
        WorldRenderEvents.AFTER_ENTITIES.register(context->{var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null||Furnaces.kind(c.player.getMainHandStack())==null||!(c.crosshairTarget instanceof BlockHitResult hit)||context.matrixStack()==null||context.consumers()==null)return;var k=Furnaces.kind(c.player.getMainHandStack());var at=RustDeployables.placement(c.world,c.player,hit,k,DeploymentClient.snapping(c));if(at==null)return;boolean valid=RustDeployables.rejection(c.world,c.player,k,at)==null;var m=context.matrixStack();var camera=context.camera().getPos();m.push();m.translate(at.position().x-camera.x,at.position().y-camera.y,at.position().z-camera.z);m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-at.yaw()));AddonModels.draw(k.id,m,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,valid?0x6600ffaa:0x66ff3344);m.pop();});
        WorldRenderEvents.AFTER_ENTITIES.register(context->{
            var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null||!(c.player.getMainHandStack().isOf(Raids.C4)||(c.player.getMainHandStack().isOf(Raids.SATCHEL)||c.player.getMainHandStack().isOf(RustResources.BEANCAN))) )return;
            var target=Raids.chargeTarget(c.world,c.player,c.player.getEyePos(),c.player.getEyePos().add(c.player.getRotationVec(1).multiply(c.player.getEntityInteractionRange())),c.player);
            BlockHitResult hit=c.crosshairTarget instanceof BlockHitResult block&&block.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK?block:null;if(target==null&&hit==null)return;
            Direction side=target!=null?target.side():hit.getSide();
            if(context.matrixStack()==null||context.consumers()==null)return;
            String key=Raids.model(c.player.getMainHandStack());var point=target!=null?target.point():hit.getPos().add(Vec3d.of(side.getVector()).multiply(.03));var camera=context.camera().getPos();var m=context.matrixStack();m.push();m.translate(point.x-camera.x,point.y-camera.y,point.z-camera.z);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side.asRotation()));m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(side==Direction.UP?0:side==Direction.DOWN?180:90));
            AddonModels.draw(key,m,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,0x6600ff88);
            double x0=Double.POSITIVE_INFINITY,y0=x0,z0=x0,x1=-x0,y1=-x0,z1=-x0;
            for(var part:AddonModels.model(key).parts()){var v=part.vertices();for(int i=0;i<v.length;i+=8){x0=Math.min(x0,v[i]);x1=Math.max(x1,v[i]);y0=Math.min(y0,v[i+1]);y1=Math.max(y1,v[i+1]);z0=Math.min(z0,v[i+2]);z1=Math.max(z1,v[i+2]);}}
            WorldRenderer.drawBox(m,context.consumers().getBuffer(RenderLayer.getLines()),x0-.005,y0-.005,z0-.005,x1+.005,y1+.005,z1+.005,0,1,.3f,1);m.pop();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context->{
            var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null||!c.player.getMainHandStack().isOf(Raids.CUPBOARD)||!(c.crosshairTarget instanceof BlockHitResult hit))return;
            var placement=Raids.cupboardPlacement(c.world,c.player,hit,DeploymentClient.snapping(c));if(placement==null)return;var p=placement.support();var point=placement.position();
            boolean valid=Raids.cupboardRejection(c.world,c.player,point,p,placement.yaw())==null&&(house.cupboard()<0||house.authorized());
            var m=context.matrixStack();if(m==null||context.consumers()==null)return;var camera=context.camera().getPos();m.push();m.translate(point.x-camera.x,point.y-camera.y,point.z-camera.z);m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-placement.yaw()));AddonModels.draw("cupboard",m,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,valid?0x6600ffaa:0x66ff3344);m.pop();
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context->{var c=MinecraftClient.getInstance();if(c.player==null||c.world==null||c.currentScreen!=null||!Storage.item(c.player.getMainHandStack())||!(c.crosshairTarget instanceof BlockHitResult hit)||hit.getType()!=net.minecraft.util.hit.HitResult.Type.BLOCK)return;var placement=Storage.placement(c.world,c.player,hit,DeploymentClient.snapping(c));if(placement==null||context.matrixStack()==null||context.consumers()==null)return;var kind=c.player.getMainHandStack().isOf(Storage.SMALL)?RaidKind.BOX_SMALL:RaidKind.BOX_LARGE;boolean valid=Storage.rejection(c.world,c.player,kind,placement)==null;var m=context.matrixStack();var camera=context.camera().getPos();m.push();var p=placement.position();m.translate(p.x-camera.x,p.y-camera.y,p.z-camera.z);m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-placement.yaw()));AddonModels.draw(kind.id,m,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,valid?0x6600ffaa:0x66ff3344);m.pop();});
    }
    private static void icon(ItemStack stack,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        String key=stack.isOf(RustResources.BEANCAN)?"beancan_component":Raids.model(stack);var c=consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(Rustcraft.id("textures/item/"+key+".png")));var entry=matrices.peek();float[][] corners={{0,0,0,1},{1,0,1,1},{1,1,1,0},{0,1,0,0}};
        for(var v:corners)c.vertex(entry,v[0],v[1],.05f).color(0xffffffff).texture(v[2],v[3]).overlay(overlay).light(light).normal(entry,0,0,1);
    }
    public static void item(ItemStack stack,ModelTransformationMode mode,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        if(mode==ModelTransformationMode.GUI||mode==ModelTransformationMode.GROUND||mode==ModelTransformationMode.FIXED||stack.isOf(local.rustcraft.weapon.AmmoType.RIFLE_EXPLOSIVE.item())){icon(stack,matrices,consumers,light,overlay);return;}
        matrices.push();matrices.translate(.5,stack.isOf(Raids.CUPBOARD)?0:.5,.5);if(stack.isOf(Raids.CUPBOARD)||Storage.item(stack)||Furnaces.kind(stack)!=null)matrices.scale(.4f,.4f,.4f);AddonModels.draw(Raids.model(stack),matrices,consumers,light,overlay);matrices.pop();
    }
    private static final class Renderer extends EntityRenderer<RaidEntity>{
        Renderer(EntityRendererFactory.Context context){super(context);shadowRadius=.25f;}
        @Override protected boolean hasLabel(RaidEntity e){return false;}
        public Identifier getTexture(RaidEntity e){return Rustcraft.id("textures/item/"+e.kind().id+".png");}
        @Override public void render(RaidEntity e,float yaw,float delta,MatrixStack m,VertexConsumerProvider c,int light){
            shadowRadius=e.kind().container()?.25f:0;
            m.push();m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-yaw));
            if(e.kind()==RaidKind.ROCKET){m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(e.getPitch()));}
            else if(!e.kind().container())m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90-e.getPitch()));
            if(e.kind()==RaidKind.CORPSE||e.kind()==RaidKind.SLEEPER){var steve=corpseModels.computeIfAbsent(e.getId(),id->new net.minecraft.client.network.OtherClientPlayerEntity(MinecraftClient.getInstance().world,new com.mojang.authlib.GameProfile(new java.util.UUID(0,0),"Steve")));steve.setCustomNameVisible(false);steve.setYaw(0);steve.bodyYaw=0;steve.headYaw=0;steve.setPose(net.minecraft.entity.EntityPose.SLEEPING);for(int i=0;i<4;i++)steve.equipStack(new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.FEET,net.minecraft.entity.EquipmentSlot.LEGS,net.minecraft.entity.EquipmentSlot.CHEST,net.minecraft.entity.EquipmentSlot.HEAD}[i],e.getStack(36+i));m.translate(.8,.15,0);MinecraftClient.getInstance().getEntityRenderDispatcher().render(steve,0,0,0,0,delta,m,c,light);}else AddonModels.draw(e.kind().id,m,c,light,OverlayTexture.DEFAULT_UV);m.pop();if(e.kind()!=RaidKind.CORPSE&&e.kind()!=RaidKind.SLEEPER&&e.kind()!=RaidKind.SLEEPING_BAG)super.render(e,yaw,delta,m,c,light);
        }
    }
}
