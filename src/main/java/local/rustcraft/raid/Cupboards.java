package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

/** Twenty-four hours means real server hours, independent of the Minecraft day. */
public final class Cupboards {
    public static final long DAY=24*60*60*20L;
    private static final Map<RaidEntity,List<BuildPiece>> cached=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World,Set<RaidEntity>> loaded=Collections.synchronizedMap(new WeakHashMap<>());
    public static void invalidate(World world){synchronized(cached){cached.keySet().removeIf(tc->tc.getWorld()==world);}}
    public static void clear(World world){loaded.remove(world);synchronized(cached){cached.keySet().removeIf(tc->tc.getWorld()==world);}}
    public static void remember(RaidEntity tc){loaded.computeIfAbsent(tc.getWorld(),w->new HashSet<>()).add(tc);}
    public static void forget(RaidEntity tc){var list=loaded.get(tc.getWorld());if(list!=null)list.remove(tc);cached.remove(tc);}
    public static int resourceIndex(Item item){return item==Rustcraft.WOOD?0:item==Rustcraft.STONES?1:item==Rustcraft.METAL?2:item==Rustcraft.HQM?3:-1;}
    public static Item resource(int i){return new Item[]{Rustcraft.WOOD,Rustcraft.STONES,Rustcraft.METAL,Rustcraft.HQM}[i];}
    public static List<RaidEntity> list(World world){return loaded.getOrDefault(world,Set.of()).stream().filter(Entity->Entity.kind()==RaidKind.CUPBOARD&&Entity.isAlive()).toList();}
    public static List<BuildPiece> pieces(RaidEntity tc){return cached.computeIfAbsent(tc,c->{
        var connected=c.building==null?List.<BuildPiece>of():BuildingIndex.component(c.getWorld(),c.building);
        if(!connected.isEmpty())return connected;
        // Saved cupboards can retain the id of a replaced support. Recover from the floor beneath them.
        for(var p:Construction.at(c.getWorld(),BlockPos.ofFloored(c.getX(),c.getY()-.05,c.getZ())))if(!p.kind.isWall()&&Math.abs(Geometry.top(p.kind,p.pose)-c.getY())<.15){c.building=p.id;return BuildingIndex.component(c.getWorld(),p.id);}
        return connected;
    });}
    public static RaidEntity privilege(World world,Vec3d pos){
        RaidEntity closest=null;double distance=Double.MAX_VALUE;
        for(var tc:list(world))for(var p:pieces(tc)){
            double dx=Math.max(0,Math.abs(p.pose.x()-pos.x)-1.5),dz=Math.max(0,Math.abs(p.pose.z()-pos.z)-1.5),d=dx*dx+dz*dz;
            if(d<16*16&&Math.abs(pos.y-p.pose.y())<18&&d<distance){closest=tc;distance=d;}
        }return closest;
    }
    public static boolean canBuild(World world,PlayerEntity p,Vec3d position){var tc=privilege(world,position);return (tc==null||tc.authorized.contains(p.getUuid())||p.isCreative());}
    public static int count(RaidEntity tc,int type){int count=0;for(int i=0;i<tc.size();i++)if(resourceIndex(tc.getStack(i).getItem())==type)count+=tc.getStack(i).getCount();return count;}
    public static void consume(RaidEntity tc,int type,int amount){for(int i=0;i<tc.size()&&amount>0;i++){var s=tc.getStack(i);if(resourceIndex(s.getItem())==type){int n=Math.min(amount,s.getCount());s.decrement(n);amount-=n;}}tc.markDirty();}
    public static double tax(int size){
        int left=size;double tax=0;int[] brackets={15,50,125,Integer.MAX_VALUE};double[] rates={.1,.15,.2,.333333};
        for(int i=0;i<4;i++){int n=Math.min(left,brackets[i]);tax+=n*rates[i];left-=n;if(left==0)break;}
        return size==0?0:tax/size;
    }
    public static int[] costs(List<BuildPiece> pieces){
        var raw=new double[4];double tax=tax(pieces.size());
        for(var p:pieces){if(p.grade!=Grade.TWIG){int type=resourceIndex(Construction.material(p.grade));raw[type]+=Construction.upgradeCost(p,p.grade)*tax;}
            if(p.door!=null){int type=switch(p.door.material){case WOOD->0;case METAL->2;case ARMORED->3;};int cost=switch(p.door.material){case WOOD->p.door.doubleDoor?600:300;case METAL->p.door.doubleDoor?200:150;case ARMORED->p.door.doubleDoor?30:20;};raw[type]+=cost*tax;}}
        var costs=new int[4];for(int i=0;i<4;i++)costs[i]=(int)Math.ceil(raw[i]);return costs;
    }
    public static long remaining(RaidEntity tc){
        double seconds=Double.POSITIVE_INFINITY;boolean needs=false;
        for(int i=0;i<4;i++)if(tc.dailyCost[i]>0){needs=true;seconds=Math.min(seconds,Math.max(0,count(tc,i)-tc.consumption[i])*86400/tc.dailyCost[i]);}
        return needs?(long)Math.max(0,seconds):count(tc,0)>0?86400:0;
    }
    public static void update(RaidEntity tc){
        // Construction changes already invalidate the component cache. Health and
        // upkeep ticks do not change connectivity and should not rebuild its graph.
        long now=tc.getWorld().getTime();
        long elapsed=tc.lastUpkeepTick==0?0:Math.max(0,now-tc.lastUpkeepTick);tc.lastUpkeepTick=now;
        for(int i=0;i<4;i++)if(tc.dailyCost[i]>0&&count(tc,i)>0){tc.consumption[i]+=tc.dailyCost[i]*elapsed/(double)DAY;int whole=(int)tc.consumption[i];tc.consumption[i]-=whole;if(whole>0)consume(tc,i,Math.min(whole,count(tc,i)));}
        // Added/upgraded pieces affect future upkeep, never the interval before they existed.
        tc.dailyCost=costs(pieces(tc));
        tc.protectedSeconds=remaining(tc);
    }
    public static void tick(ServerWorld world){
        var tcs=list(world);var protectedBy=new HashMap<UUID,RaidEntity>();var paidTicks=new HashMap<RaidEntity,long[]>();
        for(var tc:tcs){var paid=new long[4];for(int i=0;i<4;i++)paid[i]=tc.dailyCost[i]==0?(count(tc,i)>0?Long.MAX_VALUE:0):(long)(Math.max(0,count(tc,i)-tc.consumption[i])*DAY/tc.dailyCost[i]);paidTicks.put(tc,paid);update(tc);for(var p:pieces(tc))protectedBy.putIfAbsent(p.id,tc);}
        long now=world.getTime();
        for(var p:BuildingIndex.all(world)){
            long elapsed=p.decayLastTick==0?0:Math.max(0,now-p.decayLastTick);p.decayLastTick=now;
            var tc=protectedBy.get(p.id);int type=resourceIndex(Construction.material(p.grade));
            boolean protectedPiece=p.griefProtectedUntil>now||tc!=null&&count(tc,type)>0;
            long rawElapsed=elapsed;if(p.griefProtectedUntil>0)elapsed=Math.min(elapsed,Math.max(0,now-p.griefProtectedUntil));if(tc!=null&&!protectedPiece)elapsed=Math.max(0,elapsed-paidTicks.get(tc)[type]);
            if(!protectedPiece&&elapsed>0){double hours=switch(p.grade){case TWIG->1;case WOOD->3;case STONE->5;case METAL->8;case ARMORED->12;};
                double exposed=exposed(world,p)?1:.2;p.decayFraction+=p.grade.maxHealth*elapsed/(hours*3600*20)*exposed;int damage=(int)p.decayFraction;p.decayFraction-=damage;
                if(damage>0)Construction.damage(world,p,damage);
            }
            if(p.door!=null&&rawElapsed>0){int doorType=switch(p.door.material){case WOOD->0;case METAL->2;case ARMORED->3;};boolean safe=p.griefProtectedUntil>now||tc!=null&&count(tc,doorType)>0;if(!safe){double hours=switch(p.door.material){case WOOD->3;case METAL->8;case ARMORED->12;};long doorElapsed=p.griefProtectedUntil>0?Math.min(rawElapsed,Math.max(0,now-p.griefProtectedUntil)):rawElapsed;if(tc!=null)doorElapsed=Math.max(0,doorElapsed-paidTicks.get(tc)[doorType]);p.door.decayFraction+=p.door.material.health*doorElapsed/(hours*3600*20)*(exposed(world,p)?1:.2);int damage=(int)p.door.decayFraction;p.door.decayFraction-=damage;if(damage>0)local.rustcraft.door.Doors.damage(world,p,damage);}}
            if(world.getBlockEntity(p.root) instanceof BuildPieceEntity be)be.markDirty();
        }
    }
    private static boolean exposed(World world,BuildPiece p){
        var center=BlockPos.ofFloored(p.pose.x(),Geometry.top(p.kind,p.pose)+.1,p.pose.z());return world.isSkyVisible(center);
    }
    public static void destroy(RaidEntity tc){
        update(tc);long grace=Math.min(86400,remaining(tc))*20;
        for(var p:pieces(tc)){p.griefProtectedUntil=Math.max(p.griefProtectedUntil,tc.getWorld().getTime()+grace);if(tc.getWorld().getBlockEntity(p.root) instanceof BuildPieceEntity be)be.markDirty();}
        for(int i=0;i<4;i++)consume(tc,i,Math.min(count(tc,i),(int)Math.ceil(tc.dailyCost[i]*grace/(double)DAY)));
        Storage.dropBag(tc);
        tc.clear();cached.remove(tc);
    }
    public static void status(ServerPlayerEntity p){
        var tc=privilege(p.getWorld(),p.getPos());HouseStatus status=tc==null?new HouseStatus(-1,false,0,0,0,0,0):new HouseStatus(tc.getId(),tc.authorized.contains(p.getUuid()),remaining(tc),tc.dailyCost[0],tc.dailyCost[1],tc.dailyCost[2],tc.dailyCost[3]);
        if(net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p,HouseStatus.ID))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,status);
    }
}
