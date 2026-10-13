package local.rustcraft.raid;

import local.rustcraft.*;
import local.rustcraft.mining.Mining;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.*;
import net.minecraft.server.network.ServerPlayerEntity;

/** BaseOven / ItemModCookable rules from the native Rust dedicated server. */
public final class Furnaces {
    public static final Item SMALL=item("furnace"),LARGE=item("furnace_large"),LADDER=item("wood_ladder");
    private static Item item(String id){return Registry.register(Registries.ITEM,Rustcraft.id(id),new Item(new Item.Settings().maxCount(1)));}
    public static final ScreenHandlerType<FurnaceScreenHandler> SMALL_SCREEN=Registry.register(Registries.SCREEN_HANDLER,Rustcraft.id("furnace"),new ScreenHandlerType<>((id,p)->new FurnaceScreenHandler(id,p,new RustContainerInventory(6),false),FeatureFlags.VANILLA_FEATURES));
    public static final ScreenHandlerType<FurnaceScreenHandler> LARGE_SCREEN=Registry.register(Registries.SCREEN_HANDLER,Rustcraft.id("furnace_large"),new ScreenHandlerType<>((id,p)->new FurnaceScreenHandler(id,p,new RustContainerInventory(17),true),FeatureFlags.VANILLA_FEATURES));
    public static boolean oven(RaidKind k){return k==RaidKind.FURNACE||k==RaidKind.FURNACE_LARGE;}
    public static String sound(RaidKind k,String event){return (k==RaidKind.FURNACE_LARGE?"furnace_large":"furnace")+"."+event;}
    public static RaidKind kind(ItemStack s){return s.isOf(SMALL)?RaidKind.FURNACE:s.isOf(LARGE)?RaidKind.FURNACE_LARGE:s.isOf(LADDER)?RaidKind.LADDER:null;}
    public static Item item(RaidKind k){return k==RaidKind.FURNACE?SMALL:k==RaidKind.FURNACE_LARGE?LARGE:LADDER;}
    public static int fuels(RaidKind k){return k==RaidKind.FURNACE_LARGE?2:1;}
    public static int inputs(RaidKind k){return k==RaidKind.FURNACE_LARGE?5:2;}
    public static int cookSeconds(ItemStack s){return s.isOf(Mining.SULFUR_ORE)?5:s.isOf(Mining.METAL_ORE)?10:s.isOf(Mining.HQM_ORE)?20:0;}
    public static Item result(ItemStack s){return s.isOf(Mining.SULFUR_ORE)?RustResources.SULFUR:s.isOf(Mining.METAL_ORE)?Rustcraft.METAL:s.isOf(Mining.HQM_ORE)?Rustcraft.HQM:null;}
    public static void register(){RustDeployables.register();PayloadTypeRegistry.playC2S().register(FurnaceSwitchPayload.ID,FurnaceSwitchPayload.CODEC);ServerPlayNetworking.registerGlobalReceiver(FurnaceSwitchPayload.ID,(a,c)->c.server().execute(()->switchOn(c.player(),a)));}
    public static void switchOn(ServerPlayerEntity p,FurnaceSwitchPayload a){
        if(!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p)||!(p.currentScreenHandler instanceof FurnaceScreenHandler h)||!(h.storage instanceof RaidEntity e)||h.syncId!=a.syncId()||!h.canUse(p))return;
        e.lit(a.on()&&fuel(e)>=0);e.markDirty();
    }
    public static boolean access(net.minecraft.entity.player.PlayerEntity p,RaidEntity e){
        if(!e.isAlive())return false;var eye=p.getEyePos();var b=e.getBoundingBox();var point=new net.minecraft.util.math.Vec3d(Math.clamp(eye.x,b.minX,b.maxX),Math.clamp(eye.y,b.minY,b.maxY),Math.clamp(eye.z,b.minZ,b.maxZ));if(eye.squaredDistanceTo(point)>9)return false;
        var h=p.getWorld().raycast(new net.minecraft.world.RaycastContext(eye,point,net.minecraft.world.RaycastContext.ShapeType.COLLIDER,net.minecraft.world.RaycastContext.FluidHandling.NONE,p));return h.getType()==net.minecraft.util.hit.HitResult.Type.MISS||eye.squaredDistanceTo(h.getPos())+.01>=eye.squaredDistanceTo(point);
    }
    private static int fuel(RaidEntity e){for(int i=0;i<fuels(e.kind());i++)if(e.getStack(i).isOf(Rustcraft.WOOD)&&!e.getStack(i).isEmpty())return i;return -1;}
    private static void output(RaidEntity e,Item item,int amount){
        int start=fuels(e.kind())+inputs(e.kind());var remaining=new ItemStack(item,amount);
        for(int i=start;i<e.size()&&!remaining.isEmpty();i++){var old=e.getStack(i);if(old.isOf(item)){int n=Math.min(remaining.getCount(),old.getMaxCount()-old.getCount());if(n>0){old.increment(n);remaining.decrement(n);}}}
        for(int i=start;i<e.size()&&!remaining.isEmpty();i++)if(e.getStack(i).isEmpty()){e.setStack(i,remaining.copy());remaining.setCount(0);}
        if(!remaining.isEmpty()){e.getWorld().spawnEntity(new ItemEntity(e.getWorld(),e.getX(),e.getY()+.3,e.getZ(),remaining));e.lit(false);}
    }
    public static void cook(RaidEntity e){
        if(!e.lit())return;int fuel=fuel(e);if(fuel<0){e.lit(false);return;}
        int start=fuels(e.kind()),count=0;for(int i=start;i<start+inputs(e.kind());i++)if(cookSeconds(e.getStack(i))>0&&!e.getStack(i).isEmpty())count++;
        double time=.5*(e.kind()==RaidKind.FURNACE_LARGE?15:3)/Math.max(1,count);
        for(int i=start;i<start+inputs(e.kind());i++){var ore=e.getStack(i);int seconds=cookSeconds(ore);if(seconds==0||ore.isEmpty())continue;int index=i-start;if(e.cookItems[index]!=ore||e.cookLeft[index]<=0){e.cookItems[index]=ore;e.cookLeft[index]=seconds;}double left=e.cookLeft[index]-time;
            if(left<=0){output(e,result(ore),1);ore.decrement(1);left+=seconds;}e.cookLeft[index]=left;
        }
        var wood=e.getStack(fuel);if(e.fuelItems[fuel]!=wood){e.fuelItems[fuel]=wood;e.fuelLeft[fuel]=0;}double left=e.fuelLeft[fuel]-2.5;
        if(left<=0){if(e.getRandom().nextFloat()>.25f)output(e,RustResources.CHARCOAL,1);wood.decrement(1);left=10;}
        e.fuelLeft[fuel]=left;e.markDirty();
    }
    public static void tick(RaidEntity e){
        e.setBoundingBox(DeployablePlacement.bounds(e.kind(),e.getPos(),e.getYaw()));if(e.getWorld().isClient)return;
        if(!DeployableSupport.tick(e))return;if(e.age%10==0)cook(e);
    }
}
