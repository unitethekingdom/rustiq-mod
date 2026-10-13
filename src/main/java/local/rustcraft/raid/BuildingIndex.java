package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.world.World;

/** Loaded anchors only; never scans cubic areas per HUD or explosion query. */
public final class BuildingIndex {
    private static final Map<World,Map<UUID,BuildPiece.Link>> worlds=Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<World,Map<Long,Set<UUID>>> buckets=Collections.synchronizedMap(new WeakHashMap<>());
    private static long chunk(BuildPiece.Link p){return net.minecraft.util.math.ChunkPos.toLong(p.root().getX()>>4,p.root().getZ()>>4);}
    public static void clear(World world){worlds.remove(world);buckets.remove(world);local.rustcraft.donor.building.BuildingEntity.clear(world);}
    public static void remember(World world,BuildPiece p){var links=worlds.computeIfAbsent(world,w->new LinkedHashMap<>());if(!links.containsKey(p.id)){Cupboards.invalidate(world);Stability.dirty(world);}var old=links.put(p.id,p.link());var grid=buckets.computeIfAbsent(world,w->new HashMap<>());if(old!=null&&chunk(old)!=chunk(p.link())){var set=grid.get(chunk(old));if(set!=null)set.remove(p.id);}grid.computeIfAbsent(chunk(p.link()),k->new LinkedHashSet<>()).add(p.id);}
    public static void forget(World world,UUID id){local.rustcraft.donor.building.BuildingEntity.forget(world,id);var m=worlds.get(world);if(m!=null){var old=m.remove(id);if(old!=null){Cupboards.invalidate(world);var grid=buckets.get(world);var set=grid==null?null:grid.get(chunk(old));if(set!=null)set.remove(id);}}}
    public static List<BuildPiece> all(World world){
        var m=worlds.get(world);if(m==null)return List.of();var out=new ArrayList<BuildPiece>();
        for(var link:List.copyOf(m.values())){if(!world.isChunkLoaded(link.root()))continue;var p=Construction.resolve(world,link);if(p!=null)out.add(p);}
        return out;
    }
    public static List<BuildPiece> nearby(World world,Geometry.Pose pose,int radius){
        var links=worlds.get(world);var grid=buckets.get(world);if(links==null||grid==null)return List.of();var out=new ArrayList<BuildPiece>();int r=radius+4;
        for(int x=((int)Math.floor(pose.x())-r)>>4;x<=(((int)Math.floor(pose.x())+r)>>4);x++)for(int z=((int)Math.floor(pose.z())-r)>>4;z<=(((int)Math.floor(pose.z())+r)>>4);z++){
            var ids=grid.get(net.minecraft.util.math.ChunkPos.toLong(x,z));if(ids==null)continue;for(var id:ids){var link=links.get(id);if(link==null||!world.isChunkLoaded(link.root()))continue;var p=Construction.resolve(world,link);if(p!=null&&Math.abs(p.pose.x()-pose.x())<=r&&Math.abs(p.pose.z()-pose.z())<=r&&p.pose.y()<=pose.y()+6&&Geometry.top(p.kind,p.pose)>=pose.y()-4)out.add(p);}
        }return out;
    }
    /** Unloaded anchors are unknown, not destroyed; these queries must never load a chunk. */
    public static boolean missing(World world,UUID id){
        var m=worlds.get(world);var link=m==null?null:m.get(id);
        return link==null||world.isChunkLoaded(link.root())&&Construction.resolve(world,link)==null;
    }
    public static boolean connected(BuildPiece a,BuildPiece b){
        if(a.id.equals(b.id))return true;
        if(Math.abs(a.pose.x()-b.pose.x())>4||Math.abs(a.pose.z()-b.pose.z())>4||Math.abs(a.pose.y()-b.pose.y())>3.1)return false;
        if(a.supports.stream().anyMatch(l->l.id().equals(b.id))||b.supports.stream().anyMatch(l->l.id().equals(a.id)))return true;
        if(Geometry.supportedBy(a.kind,a.pose,b.kind,b.pose)||Geometry.supportedBy(b.kind,b.pose,a.kind,a.pose))return true;
        if(a.kind.isWall()||b.kind.isWall()||Math.abs(a.pose.y()-b.pose.y())>.03)return false;
        return Geometry.edges(a.kind,a.pose).stream().anyMatch(x->Geometry.edges(b.kind,b.pose).stream().anyMatch(y->x.distance(y.a())<.03&&x.distance(y.b())<.03));
    }
    public static List<BuildPiece> component(World world,UUID id){
        var found=new LinkedHashMap<UUID,BuildPiece>();var q=new ArrayDeque<BuildPiece>();var queued=new HashSet<UUID>();
        var links=worlds.get(world);var link=links==null?null:links.get(id);if(link!=null&&world.isChunkLoaded(link.root())){var root=Construction.resolve(world,link);if(root!=null)q.add(root);}
        // Connections span at most 4 metres. Query spatial buckets rather than
        // comparing every visited part with every building in the world.
        while(!q.isEmpty()&&found.size()<8192){var p=q.removeFirst();if(found.putIfAbsent(p.id,p)!=null)continue;for(var b:nearby(world,p.pose,4))if(!queued.contains(b.id)&&!found.containsKey(b.id)&&connected(p,b)){queued.add(b.id);q.addLast(b);}}
        return List.copyOf(found.values());
    }
}
