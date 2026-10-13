package local.rustcraft.survival;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.combat.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.block.*;
import net.minecraft.component.*;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.player.*;
import net.minecraft.item.*;
import net.minecraft.nbt.*;
import net.minecraft.registry.*;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

/** All ownership, cooldown, offline loot and respawn decisions live on the server. */
public final class Survival {
    public static final int COOLDOWN=600,MAX_BAGS=15;
    public static final double SHARED_RADIUS=100;
    public static final float BAG_SCALE=.90f;
    public static final Item BAG=Registry.register(Registries.ITEM,Rustcraft.id("sleeping_bag"),new Item(new Item.Settings().maxCount(1)));
    public static final Item BARRICADE=Registry.register(Registries.ITEM,Rustcraft.id("wood_barricade"),new Item(new Item.Settings().maxCount(3)));
    private static final Map<UUID,Long> mapRequests=new HashMap<>();
    private static final Set<UUID> offlineDeaths=new HashSet<>();
    public static boolean item(ItemStack s){return s.isOf(BAG)||s.isOf(BARRICADE);}
    public static boolean managed(RaidKind k){return k==RaidKind.SLEEPING_BAG||k==RaidKind.BARRICADE||k==RaidKind.SLEEPER;}
    private static long now(World w){return w.getTime();}
    private static String dimension(World w){return w.getRegistryKey().getValue().toString();}
    public static void register(){
        PayloadTypeRegistry.playC2S().register(SurvivalAction.ID,SurvivalAction.CODEC);
        PayloadTypeRegistry.playS2C().register(MapStatus.ID,MapStatus.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(SurvivalAction.ID,(a,c)->c.server().execute(()->input(c.player(),a)));
        ServerEntityEvents.ENTITY_LOAD.register((entity,w)->{if(entity instanceof RaidEntity e){var state=SurvivalState.get(w.getServer());if(state.consumed.remove(e.getUuid())){e.discard();state.markDirty();return;}if(managed(e.kind())){var saved=state.entries.get(e.getUuid());if(saved!=null&&e.kind()==RaidKind.SLEEPER)e.readNbt(saved);if(saved!=null&&e.kind()==RaidKind.SLEEPING_BAG){e.readyAt=saved.getLong("readyAt");e.owner=saved.containsUuid("owner")?saved.getUuid("owner"):null;}remember(e);}}});
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,w)->{if(entity instanceof RaidEntity e&&managed(e.kind()))remember(e);});
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->logout(h.player));
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{wake(h.player);sendMap(h.player,(int)h.player.getX(),(int)h.player.getZ(),1024,true);});
        ServerLifecycleEvents.SERVER_STOPPED.register(s->{mapRequests.clear();offlineDeaths.clear();});
        ServerChunkEvents.CHUNK_LOAD.register((w,chunk)->{if(w.getRegistryKey()==World.OVERWORLD)sampleTerrain(w,chunk);});
        CommandRegistrationCallback.EVENT.register((d,a,e)->d.register(CommandManager.literal("rustsurvival").requires(s->s.hasPermissionLevel(2)).executes(c->{var p=c.getSource().getPlayerOrThrow();p.getInventory().offerOrDrop(new ItemStack(BAG,3));p.getInventory().offerOrDrop(new ItemStack(BARRICADE));return 1;})));
    }
    public static void remember(RaidEntity e){if(e.getWorld().isClient||!e.isAlive()||!managed(e.kind()))return;var state=SurvivalState.get(e.getWorld().getServer());if(state.consumed.contains(e.getUuid()))return;var n=e.writeNbt(new NbtCompound());n.putString("dimension",dimension(e.getWorld()));state.entries.put(e.getUuid(),n);state.markDirty();}
    public static void forget(RaidEntity e){if(e.getWorld().isClient)return;var state=SurvivalState.get(e.getWorld().getServer());state.entries.remove(e.getUuid());state.markDirty();}
    public static List<NbtCompound> owned(ServerPlayerEntity p,RaidKind kind){return SurvivalState.get(p.getServer()).entries.values().stream().filter(n->n.getInt("kind")==kind.ordinal()&&n.containsUuid("owner")&&n.getUuid("owner").equals(p.getUuid())).toList();}
    private static Vec3d position(NbtCompound n){var pos=n.getList("Pos",6);return pos.size()==3?new Vec3d(pos.getDouble(0),pos.getDouble(1),pos.getDouble(2)):Vec3d.ZERO;}
    public static boolean shared(ServerPlayerEntity p,Vec3d at){return owned(p,RaidKind.SLEEPING_BAG).stream().anyMatch(n->n.getString("dimension").equals(dimension(p.getWorld()))&&position(n).squaredDistanceTo(at)<SHARED_RADIUS*SHARED_RADIUS);}
    public record Placement(Vec3d position,float yaw){}
    public static Placement placement(PlayerEntity p){return placement(p,0);}
    public static Placement placement(PlayerEntity p,int rotation){return placement(p,rotation,p.isSneaking());}
    public static Placement placement(PlayerEntity p,int rotation,boolean snap){
        var hit=p.raycast(p.getBlockInteractionRange(),1,false);if(!(hit instanceof BlockHitResult block)||hit.getType()!=HitResult.Type.BLOCK)return null;
        var result=DeployablePlacement.target(p.getWorld(),p,block,p.getMainHandStack().isOf(BARRICADE)?RaidKind.BARRICADE:RaidKind.SLEEPING_BAG,snap,rotation);
        return result==null?null:new Placement(result.position(),result.yaw());
    }
    public static Box bounds(RaidKind kind,Vec3d at,float yaw){return DeployablePlacement.bounds(kind,at,yaw);}
    public static String rejection(PlayerEntity p,RaidKind kind,Placement place){if(place==null)return "Нужна ровная поверхность";var w=p.getWorld();if(!Cupboards.canBuild(w,p,place.position))return "Строительство запрещено";var box=bounds(kind,place.position,place.yaw).contract(.02);if(DeployablePlacement.blocked(w,p,kind,place.position,place.yaw))return "Мешает препятствие";if(!DeployablePlacement.supported(w,p,kind,place.position,place.yaw))return "Нужна опора под всем предметом";return null;}
    public static RaidEntity place(ServerPlayerEntity p){return place(p,0);}
    public static RaidEntity place(ServerPlayerEntity p,int rotation){return place(p,rotation,p.isSneaking());}
    public static RaidEntity place(ServerPlayerEntity p,int rotation,boolean snap){if(!p.isAlive()||p.isSpectator()||Combat.down(p)||!item(p.getMainHandStack()))return null;var kind=p.getMainHandStack().isOf(BAG)?RaidKind.SLEEPING_BAG:RaidKind.BARRICADE;var place=placement(p,rotation,snap);String reason=rejection(p,kind,place);if(kind==RaidKind.SLEEPING_BAG&&owned(p,kind).size()>=MAX_BAGS)reason="Лимит: 15 спальных мешков";if(reason!=null){p.sendMessage(Text.literal(reason),true);return null;}var w=p.getServerWorld();if(!w.canPlayerModifyAt(p,BlockPos.ofFloored(place.position)))return null;var e=new RaidEntity(Raids.ENTITY,w);e.kind(kind);e.owner=p.getUuid();e.health(DeployablePickup.condition(p.getMainHandStack(),kind.maxHealth()));e.setPosition(place.position);e.setYaw(place.yaw);e.lastUsed=now(w);e.readyAt=now(w)+COOLDOWN*20L;e.setCustomName(p.getMainHandStack().contains(DataComponentTypes.CUSTOM_NAME)?p.getMainHandStack().get(DataComponentTypes.CUSTOM_NAME):Text.literal(kind==RaidKind.SLEEPING_BAG?"Спальный мешок":"Деревянная баррикада"));DeployableSupport.bind(e);w.spawnEntity(e);remember(e);if(kind==RaidKind.SLEEPING_BAG)cooldown(p,e);if(!p.isCreative())p.getMainHandStack().decrement(1);Raids.sound(w,e.getPos(),kind==RaidKind.BARRICADE?"survival.barricade.deploy":"survival.bag.deploy",1);sendMap(p,(int)p.getX(),(int)p.getZ(),1024,true);return e;}
    public static void cooldown(ServerPlayerEntity p,RaidEntity chosen){long until=now(p.getWorld())+COOLDOWN*20L;var state=SurvivalState.get(p.getServer());for(var n:owned(p,RaidKind.SLEEPING_BAG)){if(!n.getString("dimension").equals(dimension(chosen.getWorld()))||position(n).squaredDistanceTo(chosen.getPos())>=SHARED_RADIUS*SHARED_RADIUS)continue;n.putLong("readyAt",Math.max(n.getLong("readyAt"),until));var entity=chosen.getWorld() instanceof ServerWorld w?w.getEntity(n.getUuid("UUID")):null;if(entity instanceof RaidEntity e){e.readyAt=n.getLong("readyAt");remember(e);}}state.markDirty();}
    public static void input(ServerPlayerEntity p,SurvivalAction a){if(a.action()==SurvivalAction.MAP){long tick=p.getServer().getTicks();if(tick-mapRequests.getOrDefault(p.getUuid(),-100L)<10)return;mapRequests.put(p.getUuid(),tick);sendMap(p,a.x(),a.z(),a.span(),true);return;}if(a.action()==SurvivalAction.RESPAWN){respawn(p,a.id());return;}if(!p.isAlive()||p.isSpectator()||Combat.down(p))return;if(a.action()==SurvivalAction.UNCLAIM){var state=SurvivalState.get(p.getServer());var n=state.entries.get(a.id());if(n!=null&&n.getInt("kind")==RaidKind.SLEEPING_BAG.ordinal()&&n.containsUuid("owner")&&n.getUuid("owner").equals(p.getUuid())){n.remove("owner");for(var w:p.getServer().getWorlds())if(w.getEntity(a.id()) instanceof RaidEntity bag)bag.owner=null;state.markDirty();sendMap(p,(int)p.getX(),(int)p.getZ(),1024,true);}return;}if(a.action()==SurvivalAction.PLACE){place(p,a.x(),a.z()==1);return;}var entity=p.getServerWorld().getEntity(a.id());if(!(entity instanceof RaidEntity e)||!managed(e.kind())||!Raids.reachable(p,e))return;
        if(e.kind()==RaidKind.BARRICADE){if(a.action()==SurvivalAction.REPAIR&&p.getMainHandStack().isOf(Rustcraft.HAMMER)&&local.rustcraft.weapon.HeldActionGate.ready(p)&&e.health()<100&&Cupboards.canBuild(p.getWorld(),p,e.getPos())){local.rustcraft.weapon.ToolActions.defer(p,player->{if(!e.isAlive()||!Raids.reachable(player,e)||!Cupboards.canBuild(player.getWorld(),player,e.getPos()))return;int repair=(int)Math.min(50,100-e.health());if(repair>0&&Construction.pay(player,Rustcraft.WOOD,(int)Math.ceil(repair*1.25))){e.health(e.health()+repair);remember(e);local.rustcraft.RustSounds.play(player.getWorld(),e.getBlockPos(),"build.repair");}});}return;}
        if(e.kind()==RaidKind.SLEEPING_BAG&&p.getUuid().equals(e.owner)){if(a.action()==SurvivalAction.RENAME){String name=a.text().strip().replaceAll("[\\p{Cntrl}]","");if(!name.isEmpty())e.setCustomName(Text.literal(name));remember(e);}else if(a.action()==SurvivalAction.UNCLAIM){e.owner=null;forget(e);}}
    }
    public static void tick(RaidEntity e){if(!managed(e.kind()))return;e.setBoundingBox(e.kind()==RaidKind.SLEEPER?e.getDimensions(e.getPose()).getBoxAt(e.getPos()):bounds(e.kind(),e.getPos(),e.getYaw()));if(e.getWorld().isClient)return;var w=(ServerWorld)e.getWorld();if(e.kind()!=RaidKind.SLEEPER&&!DeployableSupport.tick(e))return;if(e.kind()==RaidKind.BARRICADE&&e.age%20==0){var tc=Cupboards.privilege(w,e.getPos());boolean protectedBarricade=tc!=null&&Cupboards.count(tc,0)>0;long last=e.decayChecked==0?e.lastUsed:e.decayChecked;long elapsed=Math.max(0,now(w)-last);if(!protectedBarricade&&elapsed>0)e.damageRust(100*elapsed/(15.0*60*20));e.decayChecked=now(w);}if(e.kind()==RaidKind.SLEEPER){e.setVelocity(e.getVelocity().add(0,-.04,0));e.move(MovementType.SELF,e.getVelocity());e.setVelocity(e.getVelocity().multiply(.7));}if(e.dirty||e.age%100==0){e.dirty=false;remember(e);}}
    public static void logout(ServerPlayerEntity p){if(!p.isAlive()||p.isSpectator())return;var state=SurvivalState.get(p.getServer());if(state.sleepers.containsKey(p.getUuid()))return;var e=new RaidEntity(Raids.ENTITY,p.getServerWorld());e.kind(RaidKind.SLEEPER);e.owner=p.getUuid();e.health(p.getHealth()*5);e.setCustomName(p.getName());e.setPosition(p.getPos());e.setYaw(p.getYaw());var playerNbt=p.writeNbt(new NbtCompound());e.sleepData=playerNbt;e.readyAt=0;for(int i=0;i<p.getInventory().size();i++){e.setStack(i,p.getInventory().getStack(i).copy());p.getInventory().setStack(i,ItemStack.EMPTY);}p.getInventory().markDirty();((RustCraftQueue)p).rustcraft$craftQueue().clear();p.getServerWorld().spawnEntity(e);state.sleepers.put(p.getUuid(),e.getUuid());remember(e);}
    public static boolean consumeOfflineDeath(ServerPlayerEntity p){return offlineDeaths.remove(p.getUuid());}
    public static void wake(ServerPlayerEntity p){
        var state=SurvivalState.get(p.getServer());var id=state.sleepers.remove(p.getUuid());if(id==null)return;
        var n=state.entries.remove(id);state.markDirty();
        if(n==null){offlineDeath(p);return;}
        var world=p.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD,Identifier.of(n.getString("dimension"))));
        if(world==null)world=p.getServer().getOverworld();
        var body=world.getEntity(id);
        if(n.getBoolean("offlineKilled")||n.getInt("kind")!=RaidKind.SLEEPER.ordinal()||body instanceof RaidEntity r&&r.kind()!=RaidKind.SLEEPER){
            // The corpse belongs to the world, and remains lootable after reconnect.
            offlineDeath(p);return;
        }
        if(body instanceof RaidEntity live){n=live.writeNbt(new NbtCompound());live.discard();}
        else state.consumed.add(id); // Suppress the old entity when its chunk loads later.
        var snapshot=new RaidEntity(Raids.ENTITY,world);snapshot.readNbt(n);p.getInventory().clear();
        for(int i=0;i<p.getInventory().size();i++)p.getInventory().setStack(i,snapshot.getStack(i).copy());
        var queue=((RustCraftQueue)p).rustcraft$craftQueue();queue.clear();
        for(var value:snapshot.sleepData.getList("rustCraftQueue",10))queue.add(RustCrafting.Job.read((NbtCompound)value));
        p.setHealth(Math.clamp(snapshot.health()/5,.1f,20));p.teleport(world,snapshot.getX(),snapshot.getY(),snapshot.getZ(),Set.of(),snapshot.getYaw(),0);
        p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();RustCrafting.sync(p);
    }
    private static void offlineDeath(ServerPlayerEntity p){p.getInventory().clear();((RustCraftQueue)p).rustcraft$craftQueue().clear();offlineDeaths.add(p.getUuid());p.setHealth(20);p.damage(p.getDamageSources().genericKill(),1000);}
    public static boolean hitSleeper(RaidEntity e,float rustDamage){if(e.getWorld().isClient||e.kind()!=RaidKind.SLEEPER||rustDamage<=0)return false;e.health(Math.max(0,e.health()-rustDamage));if(e.health()==0){var state=SurvivalState.get(e.getWorld().getServer());e.kind(RaidKind.CORPSE);e.despawnAt=now(e.getWorld())+48000;for(var value:e.sleepData.getList("rustCraftQueue",10)){var j=RustCrafting.Job.read((NbtCompound)value);if(j.paid)for(var i:j.reserved){var refund=new ItemStack(i.item(),i.count());Combat.storeRefund(e,refund);if(!refund.isEmpty()){var bag=new RaidEntity(Raids.ENTITY,e.getWorld());bag.kind(RaidKind.LOOT_BAG);bag.setPosition(e.getPos());bag.despawnAt=e.despawnAt;bag.setStack(0,refund);((ServerWorld)e.getWorld()).spawnEntity(bag);}}}e.sleepData=new NbtCompound();var n=e.writeNbt(new NbtCompound());n.putBoolean("offlineKilled",true);n.putString("dimension",dimension(e.getWorld()));state.entries.put(e.getUuid(),n);state.markDirty();}else remember(e);return true;}
    public static boolean respawn(ServerPlayerEntity p,UUID id){if(p.isAlive()||p.isSpectator())return false;var state=SurvivalState.get(p.getServer());RaidEntity bag=null;ServerWorld target=null;if(!id.equals(SurvivalAction.NONE)){var n=state.entries.get(id);if(n==null||n.getInt("kind")!=RaidKind.SLEEPING_BAG.ordinal()||!n.containsUuid("owner")||!n.getUuid("owner").equals(p.getUuid())||n.getLong("readyAt")>now(p.getWorld()))return false;target=p.getServer().getWorld(RegistryKey.of(RegistryKeys.WORLD,Identifier.of(n.getString("dimension"))));if(target==null)return false;var at=position(n);target.getChunk(BlockPos.ofFloored(at));var live=target.getEntity(id);if(live instanceof RaidEntity r)bag=r;else{bag=new RaidEntity(Raids.ENTITY,target);bag.readNbt(n);}if(bag.kind()!=RaidKind.SLEEPING_BAG)return false;var box=p.getDimensions(EntityPose.STANDING).getBoxAt(bag.getPos().add(0,.4,0));if(target.getBlockCollisions(p,box).iterator().hasNext()||target.getOtherEntities(null,box,e->e instanceof PlayerEntity&&e.isAlive()||e instanceof RaidEntity r&&r.kind()==RaidKind.BARRICADE&&collision(r).stream().anyMatch(b->b.intersects(box))).size()>0){p.sendMessage(Text.literal("Место возрождения занято"),true);return false;}}
        var revived=p.getServer().getPlayerManager().respawnPlayer(p,false,Entity.RemovalReason.KILLED);revived.networkHandler.player=revived;if(bag!=null){cooldown(revived,bag);revived.teleport(target,bag.getX(),bag.getY()+.4,bag.getZ(),Set.of(),bag.getYaw(),0);}else{var w=revived.getServerWorld();var random=w.random;var spawn=w.getSpawnPos();for(int i=0;i<20;i++){int x=spawn.getX()+random.nextInt(513)-256,z=spawn.getZ()+random.nextInt(513)-256;int y=w.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,x,z);var at=new BlockPos(x,y,z);if(!w.getBlockState(at.down()).getFluidState().isEmpty()||!w.getWorldBorder().contains(at)||!w.isSpaceEmpty(revived,revived.getDimensions(EntityPose.STANDING).getBoxAt(Vec3d.ofBottomCenter(at))))continue;revived.teleport(w,x+.5,y,z+.5,Set.of(),random.nextFloat()*360,0);break;}}revived.setHealth(20);((Wounded)revived).rustcraft$wounded(false);sendMap(revived,(int)revived.getX(),(int)revived.getZ(),1024,true);return true;
    }
    private static int[] sampleTerrain(ServerWorld w,net.minecraft.world.chunk.WorldChunk chunk){
        var pixels=new int[4];
        for(int z=0;z<2;z++)for(int x=0;x<2;x++){
            int wx=chunk.getPos().getStartX()+x*8+4,wz=chunk.getPos().getStartZ()+z*8+4,y=chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE,wx&15,wz&15);
            var pos=new BlockPos(wx,y,wz);var block=chunk.getBlockState(pos);int color=block.getMapColor(w,pos).color;
            if(color==0&&y<w.getBottomY())color=0x414940;
            float shade=Math.clamp(.82f+(y-64)*.002f,.6f,1.1f);
            pixels[z*2+x]=0xff000000|Math.min(255,(int)((color>>16&255)*shade))<<16|Math.min(255,(int)((color>>8&255)*shade))<<8|Math.min(255,(int)((color&255)*shade));
        }
        var state=SurvivalState.get(w.getServer());if(!Arrays.equals(state.terrain.get(chunk.getPos().toLong()),pixels)){state.terrain.put(chunk.getPos().toLong(),pixels);state.markDirty();}return pixels;
    }
    public static void sendMap(ServerPlayerEntity p,int x,int z,int span,boolean terrain){if(!ServerPlayNetworking.canSend(p,MapStatus.ID))return;x=Math.clamp(x,-29990000,29990000);z=Math.clamp(z,-29990000,29990000);span=Math.clamp(span,128,131072);var state=SurvivalState.get(p.getServer());var marks=new ArrayList<MapStatus.Marker>();for(var kind:new RaidKind[]{RaidKind.SLEEPING_BAG})for(var n:owned(p,kind).stream().limit(MAX_BAGS).toList()){if(!n.getString("dimension").equals(dimension(p.getWorld())))continue;var at=position(n);String name="Спальный мешок";if(n.contains("CustomName"))try{name=Text.Serialization.fromJson(n.getString("CustomName"),p.getRegistryManager()).getString();}catch(Exception ignored){}marks.add(new MapStatus.Marker(n.getUuid("UUID"),kind==RaidKind.BARRICADE?1:0,at.x,at.y,at.z,name.substring(0,Math.min(48,name.length())),(int)Math.max(0,(n.getLong("readyAt")-now(p.getWorld())+19)/20)));}
        var refreshed=new HashSet<Long>();var pixels=terrain?new int[128*128]:new int[0];if(terrain)for(int py=0;py<128;py++)for(int px=0;px<128;px++){int wx=x-span/2+px*span/128,wz=z-span/3+py*span/192;long key=ChunkPos.toLong(Math.floorDiv(wx,16),Math.floorDiv(wz,16));if(p.getWorld().getRegistryKey()==World.OVERWORLD&&refreshed.add(key)){var chunk=p.getServerWorld().getChunkManager().getWorldChunk(Math.floorDiv(wx,16),Math.floorDiv(wz,16));if(chunk!=null)sampleTerrain(p.getServerWorld(),chunk);}var tile=state.terrain.get(key);pixels[py*128+px]=tile==null?0xff414940:tile[(Math.floorMod(wz,16)/8)*2+Math.floorMod(wx,16)/8];}ServerPlayNetworking.send(p,new MapStatus(x,z,span,pixels,List.copyOf(marks)));}
    public static List<Box> collision(RaidEntity e){return e.kind()==RaidKind.BARRICADE?List.of(bounds(e.kind(),e.getPos(),e.getYaw())):List.of();}
    public static boolean occluded(World w,Vec3d from,Vec3d to,Entity except){return w.getEntitiesByClass(RaidEntity.class,new Box(from,to).expand(.01),e->e!=except&&e.kind()==RaidKind.BARRICADE&&e.isAlive()).stream().anyMatch(e->ray(e,from,to).isPresent());}
    public static Optional<Vec3d> ray(Entity e,Vec3d from,Vec3d to){if(e instanceof RaidEntity r){if(local.rustcraft.raid.Furnaces.oven(r.kind())||r.kind()==RaidKind.LADDER)return local.rustcraft.raid.DeployablePlacement.collision(r.kind(),r.getPos(),r.getYaw()).stream().map(b->b.raycast(from,to)).flatMap(Optional::stream).min(Comparator.comparingDouble(from::squaredDistanceTo));if(r.kind()==RaidKind.BARRICADE)return collision(r).stream().map(b->b.raycast(from,to)).flatMap(Optional::stream).min(Comparator.comparingDouble(from::squaredDistanceTo));if(r.kind()==RaidKind.SLEEPING_BAG)return bounds(r.kind(),r.getPos(),r.getYaw()).raycast(from,to);}return e.getBoundingBox().raycast(from,to);}
}
