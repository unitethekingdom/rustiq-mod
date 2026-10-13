package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.door.Doors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.component.*;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.*;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.*;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;

public final class Raids {
    public static final EntityType<RaidEntity> ENTITY=Registry.register(Registries.ENTITY_TYPE,Rustcraft.id("raid"),EntityType.Builder.<RaidEntity>create(RaidEntity::new,SpawnGroup.MISC).dimensions(.24f,.24f).maxTrackingRange(128).trackingTickInterval(1).build("rustcraft:raid"));
    public static final ScreenHandlerType<CupboardScreenHandler> CUPBOARD_SCREEN=Registry.register(Registries.SCREEN_HANDLER,Rustcraft.id("cupboard"),new ScreenHandlerType<>(CupboardScreenHandler::new,FeatureFlags.VANILLA_FEATURES));
    public static final Item LAUNCHER=item("rocket_launcher",new Item(new Item.Settings().maxCount(1)));
    public static final Item ROCKET=item("rocket",new Item(new Item.Settings().maxCount(3)));
    public static final Item C4=charge("c4",RaidKind.C4),SATCHEL=charge("satchel",RaidKind.SATCHEL);
    public static final Item CUPBOARD=item("cupboard",new Item(new Item.Settings().maxCount(1)));
    private static final Map<String,SoundEvent> sounds=new HashMap<>();
    private static final double[] RELOAD_EVENTS={0,1.7643431425094604,4.008414268493652,6.322832107543945,7.420277118682861};
    private static final String[] RELOAD_SOUNDS={"start","open","insert","close","finish"};
    private static final class Reload {final ItemStack stack;final long start,end;final int slot;int stage=1;Reload(ServerPlayerEntity p,long now){stack=p.getMainHandStack();slot=p.getInventory().selectedSlot;start=now;end=now+local.rustcraft.weapon.AnimationPace.ticks("rocket_launcher","reload");}}
    private static final Map<UUID,Reload> reloads=new HashMap<>();
    private static final Map<UUID,Long> nextShot=new HashMap<>();
    private static Item item(String id,Item item){return Registry.register(Registries.ITEM,Rustcraft.id(id),item);}
    private static Item charge(String id,RaidKind kind){return item(id,new Item(new Item.Settings().maxCount(10)){
        @Override public ActionResult useOnBlock(ItemUsageContext context){
            var p=context.getPlayer();if(p==null)return ActionResult.PASS;if(context.getWorld().isClient)return ActionResult.SUCCESS;
            if(p instanceof ServerPlayerEntity player)attach(player);return ActionResult.SUCCESS;
        }
    });}
    public static String model(ItemStack stack){return Furnaces.kind(stack)!=null?Furnaces.kind(stack).id:stack.isOf(LAUNCHER)?"rocket_launcher":stack.isOf(ROCKET)?"rocket":stack.isOf(C4)?"c4":stack.isOf(SATCHEL)?"satchel":stack.isOf(RustResources.BEANCAN)?"beancan":stack.isOf(CUPBOARD)?"cupboard":stack.isOf(Storage.SMALL)?"box_small":stack.isOf(Storage.LARGE)?"box_large":stack.isOf(local.rustcraft.weapon.AmmoType.RIFLE_EXPLOSIVE.item())?"rifle_explosive":null;}
    public static int rounds(ItemStack stack){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();return n.contains("rocketLoaded")?(n.getBoolean("rocketLoaded")?1:0):1;}
    public static void rounds(ItemStack stack,int n){var data=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();data.putBoolean("rocketLoaded",n>0);stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(data));}
    public static boolean reloading(ServerPlayerEntity p){return reloads.containsKey(p.getUuid());}
    public static void register(){
        Storage.register();
        for(var prefix:List.of("furnace","furnace_large"))for(var event:List.of("ignite","extinguish","open","close","deploy","loop")){var id=prefix+"."+event;sounds.put(id,Registry.register(Registries.SOUND_EVENT,Rustcraft.id(id),SoundEvent.of(Rustcraft.id(id))));}
        for(var id:List.of("loot.barrel.hit","raid.deploy","raid.beancan.explode","raid.beancan.bounce","raid.beancan.deploy","raid.beancan.light","raid.beancan.fuse","loot.barrel.break","survival.bag.deploy","survival.barricade.deploy","storage.small.open","storage.small.close","storage.small.deploy","storage.large.open","storage.large.close","storage.large.deploy","raid.explosive.impact","raid.rocket.explode","raid.c4.explode","raid.satchel.explode","raid.c4.beep","raid.satchel.fuse","raid.c4.place","raid.launch","raid.reload","raid.reload.start","raid.reload.open","raid.reload.insert","raid.reload.close","raid.reload.finish"))sounds.put(id,Registry.register(Registries.SOUND_EVENT,Rustcraft.id(id),SoundEvent.of(Rustcraft.id(id))));
        PayloadTypeRegistry.playC2S().register(CraftQueuePayload.ID,CraftQueuePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CraftQueuePayload.ID,(payload,ctx)->ctx.server().execute(()->{if(ctx.player().isAlive()&&!ctx.player().isSpectator()&&!local.rustcraft.combat.Combat.down(ctx.player()))RustCrafting.move(ctx.player(),payload.job(),payload.cancel());}));
        PayloadTypeRegistry.playC2S().register(RaidPayload.ID,RaidPayload.CODEC);PayloadTypeRegistry.playS2C().register(HouseStatus.ID,HouseStatus.CODEC);
        PayloadTypeRegistry.playS2C().register(RaidFeedback.ID,RaidFeedback.CODEC);PayloadTypeRegistry.playS2C().register(CraftStatus.ID,CraftStatus.CODEC);PayloadTypeRegistry.playS2C().register(BlastVisual.ID,BlastVisual.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(RaidPayload.ID,(payload,ctx)->ctx.server().execute(()->input(ctx.player(),payload)));
        ServerEntityEvents.ENTITY_LOAD.register((entity,world)->{if(entity instanceof RaidEntity e&&e.kind()==RaidKind.CUPBOARD)Cupboards.remember(e);});
        ServerEntityEvents.ENTITY_UNLOAD.register((entity,world)->{if(entity instanceof RaidEntity e)Cupboards.forget(e);});
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->{reloads.remove(handler.player.getUuid());nextShot.remove(handler.player.getUuid());});
        ServerLifecycleEvents.SERVER_STOPPED.register(server->{reloads.clear();nextShot.clear();for(var world:server.getWorlds()){Cupboards.clear(world);BuildingIndex.clear(world);}});
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register((world,chunk)->Cupboards.invalidate(world));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_UNLOAD.register((world,chunk)->Cupboards.invalidate(world));
        ServerTickEvents.END_SERVER_TICK.register(server->{
            for(var p:server.getPlayerManager().getPlayerList()){
                RustCrafting.tick(p);var reload=reloads.get(p.getUuid());if(reload!=null){if(p.getMainHandStack()!=reload.stack||p.getInventory().selectedSlot!=reload.slot||!p.isAlive()||local.rustcraft.combat.Combat.down(p)){reloads.remove(p.getUuid());feedback(p,RaidFeedback.CANCEL,0);}else {while(reload.stage<RELOAD_EVENTS.length&&p.getWorld().getTime()-reload.start>=Math.ceil(RELOAD_EVENTS[reload.stage]*20/local.rustcraft.weapon.AnimationPace.playbackRate("rocket_launcher","reload"))){sound(p.getServerWorld(),p.getPos(),"raid.reload."+RELOAD_SOUNDS[reload.stage++],1);}if(p.getWorld().getTime()>=reload.end){if(Construction.pay(p,ROCKET,1))rounds(reload.stack,1);reloads.remove(p.getUuid());feedback(p,RaidFeedback.LOADED,0);}}}
                if(server.getTicks()%20==0)Cupboards.status(p);
            }
            if(server.getTicks()%200==0)for(var world:server.getWorlds())Cupboards.tick(world);
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,access,env)->dispatcher.register(CommandManager.literal("rustraid").requires(s->s.hasPermissionLevel(2)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrThrow();for(var item:new Item[]{LAUNCHER,ROCKET,C4,SATCHEL,CUPBOARD,Storage.SMALL,Storage.LARGE})p.getInventory().offerOrDrop(new ItemStack(item,item==LAUNCHER||item==CUPBOARD||item==Storage.SMALL||item==Storage.LARGE?1:item==ROCKET?3:10));return 1;
        })));
    }
    public static void input(ServerPlayerEntity p,RaidPayload payload){if(local.rustcraft.combat.Combat.down(p)||!p.isAlive())return;
        if(!p.isAlive()||p.isSpectator())return;
        if(payload.action()==RaidPayload.ATTACH){attach(p);return;}
        if(payload.action()==RaidPayload.PLACE_STORAGE){Storage.place(p,payload.target()==1);return;}
        if(payload.action()==RaidPayload.OPEN_STORAGE){if(p.getServerWorld().getEntityById(payload.target()) instanceof RaidEntity e&&e.kind().storage()&&reachable(p,e))p.openHandledScreen(e);return;}
        if(payload.action()==RaidPayload.CRAFT){RustCrafting.craft(p,payload.target());return;}
        if(payload.action()==RaidPayload.CANCEL_CRAFT){RustCrafting.cancel(p,payload.target());return;}
        if(payload.action()==RaidPayload.PLACE_CUPBOARD){
            if(p.getMainHandStack().isOf(CUPBOARD)&&p.raycast(p.getBlockInteractionRange(),1,false) instanceof BlockHitResult hit&&hit.getType()==HitResult.Type.BLOCK)placeCupboard(new ItemUsageContext(p,Hand.MAIN_HAND,hit),payload.target()==1);
            return;
        }
        if(payload.action()==RaidPayload.RELIGHT){
            if(p.getServerWorld().getEntityById(payload.target()) instanceof RaidEntity e&&e.kind().wick()&&e.dud()&&reachable(p,e)){e.relight();}
            return;
        }
        if(payload.action()>=RaidPayload.AUTHORIZE){
            if(!(p.getServerWorld().getEntityById(payload.target()) instanceof RaidEntity tc)||tc.kind()!=RaidKind.CUPBOARD||!reachable(p,tc))return;
            if(payload.action()==RaidPayload.OPEN_CUPBOARD){p.openHandledScreen(tc);return;}
            if(payload.action()==RaidPayload.AUTHORIZE)tc.authorized.add(p.getUuid());
            else if(payload.action()==RaidPayload.DEAUTHORIZE)tc.authorized.remove(p.getUuid());
            else if(payload.action()==RaidPayload.CLEAR_AUTH&&tc.authorized.contains(p.getUuid()))tc.authorized.clear();
            Cupboards.status(p);return;
        }
        var stack=p.getMainHandStack();long now=p.getWorld().getTime();if(stack.isOf(LAUNCHER)&&(!local.rustcraft.weapon.HeldActionGate.ready(p)||payload.action()==RaidPayload.FIRE&&!local.rustcraft.weapon.Weapons.grounded(p)))return;
        if(payload.action()==RaidPayload.RELOAD&&stack.isOf(LAUNCHER)&&rounds(stack)==0&&!reloads.containsKey(p.getUuid())&&Construction.canAfford(p,ROCKET,1)){
            reloads.put(p.getUuid(),new Reload(p,now));feedback(p,RaidFeedback.RELOAD,local.rustcraft.weapon.AnimationPace.ticks("rocket_launcher","reload"));sound(p.getServerWorld(),p.getPos(),"raid.reload.start",1);return;
        }
        if(!local.rustcraft.weapon.HeldActionGate.ready(p))return;
        if(payload.action()!=RaidPayload.FIRE||now<nextShot.getOrDefault(p.getUuid(),0L)||reloads.containsKey(p.getUuid()))return;
        RaidKind kind=stack.isOf(LAUNCHER)?RaidKind.ROCKET:stack.isOf(C4)?RaidKind.C4:stack.isOf(SATCHEL)?RaidKind.SATCHEL:stack.isOf(RustResources.BEANCAN)?RaidKind.BEANCAN:null;if(kind==null)return;
        if(kind==RaidKind.ROCKET&&rounds(stack)==0){feedback(p,RaidFeedback.EMPTY,0);return;}
        var dir=p.getRotationVector(p.getPitch(),p.getYaw());if(kind==RaidKind.ROCKET)dir=local.rustcraft.donor.DonorRocket.cone(dir,2.25+(payload.aimed()?0:1.8),p.getRandom());var e=new RaidEntity(ENTITY,p.getServerWorld());e.kind(kind);e.owner=p.getUuid();e.setPosition(p.getEyePos().add(dir.multiply(.5)));e.setYaw(p.getYaw());e.setPitch(p.getPitch());e.setVelocity(dir.multiply(kind==RaidKind.ROCKET?local.rustcraft.donor.DonorRocket.SPEED/20:.65));e.fuse(kind.fuseTicks(p.getRandom()));
        p.getServerWorld().spawnEntity(e);if(kind==RaidKind.BEANCAN)sound(p.getServerWorld(),e.getPos(),"raid.beancan.light",.8f);if(kind==RaidKind.ROCKET){rounds(stack,0);sound(p.getServerWorld(),p.getPos(),"raid.launch",2.5f);}else if(!p.isCreative())stack.decrement(1);
        nextShot.put(p.getUuid(),now+(kind==RaidKind.ROCKET?40:10));p.getInventory().markDirty();
        feedback(p,RaidFeedback.SHOT,0,payload.aimed());
    }
    private static void feedback(ServerPlayerEntity p,int event,int ticks){feedback(p,event,ticks,false);}
    private static void feedback(ServerPlayerEntity p,int event,int ticks,boolean aimed){
        float stance=(p.isSneaking()?.6f:1)*(aimed?.75f:1), yaw=0,pitch=0;
        if(event==RaidFeedback.SHOT&&p.getMainHandStack().isOf(LAUNCHER)){yaw=(5+p.getRandom().nextFloat()*5)*(p.getRandom().nextBoolean()?1:-1)*stance;pitch=(15+p.getRandom().nextFloat()*5)*stance;}
        if(ServerPlayNetworking.canSend(p,RaidFeedback.ID))ServerPlayNetworking.send(p,new RaidFeedback(event,ticks,rounds(p.getMainHandStack()),yaw,pitch));
    }
    public static void sound(ServerWorld world,Vec3d pos,String id,float volume){var sound=sounds.get(id);if(sound!=null)world.playSound(null,pos.x,pos.y,pos.z,sound,SoundCategory.PLAYERS,volume,(float)(id.startsWith("raid.reload.")||id.equals("raid.deploy")?(float)local.rustcraft.weapon.AnimationPace.playbackRate("rocket_launcher",id.equals("raid.deploy")?"deploy":"reload"):1));}
    public static Vec3d nearest(BuildPiece p,Vec3d center,boolean door){
        var boxes=door&&p.door!=null?p.door.boxes(p.pose):Geometry.boxes(p.kind,p.pose);Vec3d result=new Vec3d(p.pose.x(),p.pose.y(),p.pose.z());double distance=Double.MAX_VALUE;
        for(var b:boxes){var point=new Vec3d(Math.clamp(center.x,b.x0(),b.x1()),Math.clamp(center.y,b.y0(),b.y1()),Math.clamp(center.z,b.z0(),b.z1()));double d=center.squaredDistanceTo(point);if(d<distance){distance=d;result=point;}}
        return result;
    }
    private static boolean exposed(ServerWorld world,Vec3d from,Vec3d to,BuildPiece target){
        if(from.squaredDistanceTo(to)<.015)return true;
        if(local.rustcraft.survival.Survival.occluded(world,from,to,null))return false;
        var hit=world.raycast(new RaycastContext(from,to.add(to.subtract(from).normalize().multiply(.02)),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,net.minecraft.block.ShapeContext.absent()));
        if(hit.getType()==HitResult.Type.MISS)return true;
        var block=Construction.pick(world,hit.getBlockPos(),hit.getPos());return block!=null&&block.id.equals(target.id);
    }
    public static void explode(ServerWorld world,RaidKind kind,Vec3d center,UUID owner,UUID attached){explode(world,kind,center,owner,attached,new Vec3d(0,1,0));}
    public static void explode(ServerWorld world,RaidKind kind,Vec3d center,UUID owner,UUID attached,Vec3d normal){
        // Calculate the whole blast before deleting anything, so a shattered first wall
        // does not let the same explosion pass through the wall into the next room.
        record Hit(BuildPiece p,boolean door,double damage){}
        var hits=new ArrayList<Hit>();
        for(var p:BuildingIndex.all(world)){
            if(kind!=RaidKind.ROCKET&&kind!=RaidKind.BEANCAN&&(attached==null||!p.id.equals(attached)))continue;
            for(boolean door:p.door==null?new boolean[]{false}:new boolean[]{false,true}){
                var point=nearest(p,center,door);double distance=center.distanceTo(point);if(distance>kind.radius||!exposed(world,center,point,p))continue;
                if(kind!=RaidKind.ROCKET&&kind!=RaidKind.BEANCAN){boolean hitDoor=p.door!=null&&center.distanceTo(nearest(p,center,true))<.15;if(door!=hitDoor)continue;}
                double damage=door?(kind==RaidKind.C4?440:kind==RaidKind.SATCHEL?70:kind==RaidKind.BEANCAN?(p.door.material==local.rustcraft.door.DoorState.Material.WOOD?35:14.5):220):kind.buildingDamage(p.grade);
                if(kind==RaidKind.ROCKET&&!door){var grade=local.rustcraft.donor.building.BuildingDefs.piece(local.rustcraft.donor.building.DonorConstruction.index(p.kind)).grades[p.grade.ordinal()];damage=275*(1-grade.protection(local.rustcraft.donor.building.BuildingDefs.EXPLOSION))+75*(1-grade.protection(local.rustcraft.donor.building.BuildingDefs.BLUNT));}
                double falloff=kind==RaidKind.ROCKET||kind==RaidKind.BEANCAN?kind.falloff(distance):1;hits.add(new Hit(p,door,damage*falloff));
            }
        }
        var shooter=owner==null?null:world.getPlayerByUuid(owner);var source=world.getDamageSources().explosion(shooter,shooter);
        var victims=world.getEntitiesByClass(LivingEntity.class,new Box(center,center).expand(kind.radius),LivingEntity::isAlive);
        for(var e:victims){double distance=center.distanceTo(e.getBoundingBox().getCenter());if(distance>=kind.radius)continue;
            var ray=world.raycast(new RaycastContext(center,e.getBoundingBox().getCenter(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,e));if(ray.getType()!=HitResult.Type.MISS||local.rustcraft.survival.Survival.occluded(world,center,e.getBoundingBox().getCenter(),e))continue;
            e.timeUntilRegen=0;e.damage(source,(float)(kind.playerDamage*.2*kind.falloff(distance)));var knock=e.getPos().subtract(center).normalize().multiply(kind.falloff(distance)*.8);e.addVelocity(knock.x,.2+knock.y,knock.z);e.velocityModified=true;
        }
        record DeployableHit(RaidEntity entity,double damage){}
        var deployableHits=new ArrayList<DeployableHit>();
        for(var tc:world.getEntitiesByClass(RaidEntity.class,new Box(center,center).expand(kind.radius),e->e.kind().container()&&e.kind()!=RaidKind.LOOT_BAG&&e.isAlive())){
            double distance=center.distanceTo(new Vec3d(Math.clamp(center.x,tc.getBoundingBox().minX,tc.getBoundingBox().maxX),Math.clamp(center.y,tc.getBoundingBox().minY,tc.getBoundingBox().maxY),Math.clamp(center.z,tc.getBoundingBox().minZ,tc.getBoundingBox().maxZ)));if(kind!=RaidKind.ROCKET&&kind!=RaidKind.BEANCAN&&!tc.getUuid().equals(attached))continue;
            if(distance<kind.radius&&world.raycast(new RaycastContext(center,tc.getBoundingBox().getCenter(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,tc)).getType()==HitResult.Type.MISS&&!local.rustcraft.survival.Survival.occluded(world,center,tc.getBoundingBox().getCenter(),tc))deployableHits.add(new DeployableHit(tc,kind==RaidKind.ROCKET?350*kind.falloff(distance):kind==RaidKind.C4?550:kind==RaidKind.BEANCAN?65*kind.falloff(distance):475));
        }
        for(var hit:deployableHits)hit.entity.damageRust(hit.damage);
        for(var hit:hits)if(Construction.resolve(world,hit.p.link())!=null){if(hit.door)Doors.damage(world,hit.p,(int)Math.ceil(hit.damage));else BuildingDamage.hit(world,hit.p,hit.damage);}
        sound(world,center,"raid."+kind.id+".explode",8);
        for(var player:world.getPlayers())if(player.squaredDistanceTo(center)<128*128&&ServerPlayNetworking.canSend(player,BlastVisual.ID))ServerPlayNetworking.send(player,new BlastVisual(kind.ordinal(),center.x,center.y,center.z,normal.x,normal.y,normal.z));
    }
    public record ChargeTarget(RaidEntity entity,Vec3d point,Direction side){}
    public static ChargeTarget chargeTarget(World w,Entity except,Vec3d start,Vec3d end,Entity shooter){
        var block=w.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,except));double nearest=start.squaredDistanceTo(block.getType()==HitResult.Type.MISS?end:block.getPos());ChargeTarget found=null;
        for(var e:w.getEntitiesByClass(RaidEntity.class,new Box(start,end).expand(.05),e->e!=shooter&&e!=except&&e.isAlive()&&e.kind().container()&&e.kind()!=RaidKind.LOOT_BAG)){
            var ray=local.rustcraft.survival.Survival.ray(e,start,end);if(ray.isEmpty()||start.squaredDistanceTo(ray.get())>nearest)continue;var q=ray.get();var b=e.getBoundingBox();Direction side=Direction.WEST;double d=Math.abs(q.x-b.minX);double[] ds={Math.abs(q.x-b.maxX),Math.abs(q.y-b.minY),Math.abs(q.y-b.maxY),Math.abs(q.z-b.minZ),Math.abs(q.z-b.maxZ)};Direction[] sides={Direction.EAST,Direction.DOWN,Direction.UP,Direction.NORTH,Direction.SOUTH};for(int i=0;i<5;i++)if(ds[i]<d){d=ds[i];side=sides[i];}nearest=start.squaredDistanceTo(q);found=new ChargeTarget(e,q.add(Vec3d.of(side.getVector()).multiply(.03)),side);
        }return found;
    }
    public static void attach(ServerPlayerEntity p){
        var stack=p.getMainHandStack();RaidKind kind=stack.isOf(C4)?RaidKind.C4:stack.isOf(SATCHEL)?RaidKind.SATCHEL:stack.isOf(RustResources.BEANCAN)?RaidKind.BEANCAN:null;if(kind==null||!local.rustcraft.weapon.HeldActionGate.ready(p))return;
        long now=p.getWorld().getTime();if(now<nextShot.getOrDefault(p.getUuid(),0L))return;
        var w=p.getServerWorld();var eye=p.getEyePos();var end=eye.add(p.getRotationVector(p.getPitch(),p.getYaw()).multiply(p.getEntityInteractionRange()));var target=chargeTarget(w,p,eye,end,p);
        var hit=p.raycast(p.getBlockInteractionRange(),1,false);if(target==null&&hit.getType()!=HitResult.Type.BLOCK)return;
        Vec3d point;Direction side;UUID piece=null;
        if(target!=null){point=target.point();side=target.side();}else{var block=(BlockHitResult)hit;point=block.getPos().add(Vec3d.of(block.getSide().getVector()).multiply(.03));side=block.getSide();var part=Construction.pick(w,block.getBlockPos(),block.getPos());piece=part==null?null:part.id;}
        if(!w.canPlayerModifyAt(p,BlockPos.ofFloored(point)))return;
        var e=new RaidEntity(ENTITY,w);e.kind(kind);e.owner=p.getUuid();e.attached=true;e.attachedPiece=piece;if(target!=null){e.attachedEntity=target.entity().getUuid();e.attachmentOffset=point.subtract(target.entity().getPos());}e.setPosition(point);e.setYaw(side.asRotation());e.setPitch(side==Direction.UP?90:side==Direction.DOWN?-90:0);e.fuse(kind.fuseTicks(w.random));w.spawnEntity(e);if(kind==RaidKind.BEANCAN)sound(w,point,"raid.beancan.light",.8f);if(!p.isCreative())stack.decrement(1);nextShot.put(p.getUuid(),now+(kind==RaidKind.BEANCAN?10:6));p.getInventory().markDirty();if(kind==RaidKind.C4)sound(w,point,"raid.c4.place",1);if(kind==RaidKind.BEANCAN)feedback(p,RaidFeedback.ATTACHED,0);
    }
    public static void explosiveBullet(ServerWorld w,Vec3d point,ServerPlayerEntity p,BuildPiece direct,RaidEntity container){
        if(direct!=null&&p!=null&&w.canPlayerModifyAt(p,direct.root)){if(direct.door!=null&&direct.door.hit(direct.pose,point))Doors.damage(w,direct,switch(direct.door.material){case WOOD->11;case METAL->4;case ARMORED->2;});else BuildingDamage.hit(w,direct,switch(direct.grade){case TWIG->20;case WOOD->6;default->1.5;});}
        if(container!=null)container.damageRust(5);
        var center=p==null?point:point.subtract(p.getRotationVector(p.getPitch(),p.getYaw()).multiply(.025));
        for(var e:w.getEntitiesByClass(LivingEntity.class,new Box(center,center).expand(.75),LivingEntity::isAlive)){
            double distance=e.getBoundingBox().getCenter().distanceTo(center);if(distance>.75)continue;if(w.raycast(new RaycastContext(center,e.getBoundingBox().getCenter(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p)).getType()!=HitResult.Type.MISS)continue;e.timeUntilRegen=0;e.damage(w.getDamageSources().explosion(p,p),(float)Math.max(0,1-distance/.75));
        }
        sound(w,point,"raid.explosive.impact",2);for(var viewer:w.getPlayers())if(viewer.squaredDistanceTo(point)<96*96&&ServerPlayNetworking.canSend(viewer,BlastVisual.ID))ServerPlayNetworking.send(viewer,new BlastVisual(3,point.x,point.y,point.z));
    }
    public static ActionResult placeCupboard(ItemUsageContext ctx){
        return placeCupboard(ctx,ctx.getPlayer()!=null&&ctx.getPlayer().isSneaking());
    }
    public static ActionResult placeCupboard(ItemUsageContext ctx,boolean snap){
        var p=ctx.getPlayer();if(p==null)return ActionResult.PASS;if(ctx.getWorld().isClient)return ActionResult.SUCCESS;
        var world=(ServerWorld)ctx.getWorld();var placement=cupboardPlacement(world,p,new BlockHitResult(ctx.getHitPos(),ctx.getSide(),ctx.getBlockPos(),false),snap);
        if(placement==null){p.sendMessage(Text.literal("Поставь шкаф на фундамент или перекрытие"),true);return ActionResult.FAIL;}
        var support=placement.support();var position=placement.position();
        if(!world.canPlayerModifyAt(p,support.root))return ActionResult.FAIL;
        String reason=cupboardRejection(world,p,position,support,placement.yaw());if(reason!=null){p.sendMessage(Text.literal(reason),true);return ActionResult.FAIL;}
        var tc=new RaidEntity(ENTITY,world);tc.kind(RaidKind.CUPBOARD);tc.owner=p.getUuid();tc.authorized.add(p.getUuid());tc.building=support.id;tc.setPosition(position);tc.setYaw(placement.yaw());tc.lastUpkeepTick=world.getTime();world.spawnEntity(tc);Cupboards.remember(tc);Cupboards.update(tc);if(!p.isCreative())ctx.getStack().decrement(1);RustSounds.play(world,BlockPos.ofFloored(position),"build.place");return ActionResult.SUCCESS;
    }
    public record CupboardPlacement(BuildPiece support,Vec3d position,float yaw){}
    public static CupboardPlacement cupboardPlacement(World world,PlayerEntity player,BlockHitResult hit){
        return cupboardPlacement(world,player,hit,player.isSneaking());
    }
    public static CupboardPlacement cupboardPlacement(World world,PlayerEntity player,BlockHitResult hit,boolean snap){
        return DeployablePlacement.target(world,player,hit,RaidKind.CUPBOARD,snap,0);
    }
    public static boolean reachable(PlayerEntity p,RaidEntity e){
        if(!e.isAlive()||!p.getWorld().canPlayerModifyAt(p,e.getBlockPos()))return false;
        var eye=p.getEyePos();var end=eye.add(p.getRotationVector(p.getPitch(),p.getYaw()).multiply(p.getEntityInteractionRange()));var point=local.rustcraft.survival.Survival.ray(e,eye,end);
        if(point.isEmpty())return false;
        var hit=p.getWorld().raycast(new RaycastContext(eye,point.get(),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));
        return hit.getType()==HitResult.Type.MISS||eye.squaredDistanceTo(hit.getPos())+.01>=eye.squaredDistanceTo(point.get());
    }
    public static String cupboardRejection(World world,PlayerEntity p,Vec3d position,BuildPiece support){return cupboardRejection(world,p,position,support,0);}
    public static String cupboardRejection(World world,PlayerEntity p,Vec3d position,BuildPiece support,float yaw){
        if(!Cupboards.canBuild(world,p,position))return "Строительство запрещено шкафом";
        var component=BuildingIndex.component(world,support.id);for(var tc:Cupboards.list(world))if(component.stream().anyMatch(part->part.id.equals(tc.building)))return "У этой постройки уже есть шкаф";
        var box=DeployablePlacement.bounds(RaidKind.CUPBOARD,position,yaw).contract(.02);
        if(DeployablePlacement.blocked(world,p,RaidKind.CUPBOARD,position,yaw))return "Шкафу мешает препятствие";
        if(!DeployablePlacement.supported(world,p,RaidKind.CUPBOARD,position,yaw))return "Нужна опора под всем шкафом";
        return null;
    }
}
