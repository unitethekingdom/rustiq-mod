package local.rustcraft.mining;

import java.util.*;
import local.rustcraft.*;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.*;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.RaycastContext;
import com.mojang.brigadier.arguments.IntegerArgumentType;

/** Server-authoritative Rust tools and manually spawned ore nodes. */
public final class Mining {
    public static final class ToolItem extends Item {public final ToolType type;ToolItem(ToolType type){super(new Settings().maxCount(1).maxDamage(type.condition));this.type=type;}}
    private static Item item(String id){return item(id,local.rustcraft.NativeItemLimits.of(id));}
    private static Item item(String id,int maxCount){return Registry.register(Registries.ITEM,Rustcraft.id(id),new Item(new Item.Settings().maxCount(maxCount)));}
    public static final Map<ToolType,ToolItem> TOOLS=new EnumMap<>(ToolType.class);
    public static final Item METAL_ORE=item("metal_ore",1000),SULFUR_ORE=item("sulfur_ore",1000),HQM_ORE=item("hqm_ore",1000),SCRAP=item("scrap"),SMG_BODY=item("smg_body"),METAL_BLADE=item("metal_blade"),SEWING_KIT=item("sewing_kit"),BONE_FRAGMENTS=item("bone_fragments");
    public static final List<Item> RESOURCES=List.of(METAL_ORE,SULFUR_ORE,HQM_ORE,SCRAP,SMG_BODY,METAL_BLADE,SEWING_KIT,BONE_FRAGMENTS);
    public static final EntityType<OreNodeEntity> ORE=Registry.register(Registries.ENTITY_TYPE,Rustcraft.id("ore_node"),FabricEntityTypeBuilder.create(SpawnGroup.MISC,OreNodeEntity::new).dimensions(EntityDimensions.fixed((float)(2.9*OreShapes.SCALE/.65),(float)(2.38*OreShapes.SCALE/.65))).trackRangeBlocks(96).trackedUpdateRate(1).build());
    private static final Map<String,SoundEvent> SOUNDS=new HashMap<>();
    private static final Map<UUID,State> STATES=new HashMap<>();private static final Map<ServerWorld,Map<UUID,BlockPos>> LIGHTS=new IdentityHashMap<>();
    private static final class State {long next,impact;ItemStack stack;ToolType tool;int variant,slot;}
    public static ToolType type(ItemStack s){return s.getItem() instanceof ToolItem t?t.type:null;}
    public static Item tool(ToolType t){return TOOLS.get(t);}
    public static boolean lit(ItemStack s){return s.isOf(tool(ToolType.TORCH))&&s.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt().getBoolean("lit");}
    public static void sound(ServerWorld w,Vec3d at,String key,float volume){var s=SOUNDS.get(key);if(s!=null)w.playSound(null,at.x,at.y,at.z,s,SoundCategory.PLAYERS,volume,1);}
    public static void register(){
        for(var t:ToolType.values()){TOOLS.put(t,Registry.register(Registries.ITEM,Rustcraft.id(t.id),new ToolItem(t)));for(String event:t==ToolType.TORCH?new String[]{"attack","hit","deploy","ignite","extinguish","lit_attack","burn"}:new String[]{"attack","hit","deploy"})registerSound(t.id+"."+event);}
        for(var e:new String[]{"hit","bonus","break","fail"})registerSound("ore."+e);
        PayloadTypeRegistry.playC2S().register(MiningPayload.ID,MiningPayload.CODEC);PayloadTypeRegistry.playS2C().register(MiningFeedback.ID,MiningFeedback.CODEC);PayloadTypeRegistry.playS2C().register(GatherFeedback.ID,GatherFeedback.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(MiningPayload.ID,(p,ctx)->ctx.server().execute(()->input(ctx.player(),p.action())));
        ServerTickEvents.END_SERVER_TICK.register(server->{for(var p:server.getPlayerManager().getPlayerList()){var s=STATES.get(p.getUuid());if(s!=null&&s.stack!=null){if(p.getMainHandStack()!=s.stack||p.getInventory().selectedSlot!=s.slot||!p.isAlive()||local.rustcraft.combat.Combat.down(p))s.stack=null;else if(p.getWorld().getTime()>=s.impact)finish(p,s);}updateTorch(p);} });
        ServerPlayConnectionEvents.DISCONNECT.register((h,s)->{STATES.remove(h.player.getUuid());removeLight(h.player.getServerWorld(),h.player.getUuid());});
        ServerLifecycleEvents.SERVER_STOPPING.register(server->{for(var w:server.getWorlds()){var lights=LIGHTS.get(w);if(lights!=null)for(var id:List.copyOf(lights.keySet()))removeLight(w,id);}STATES.clear();LIGHTS.clear();});
        CommandRegistrationCallback.EVENT.register((d,a,e)->{
            d.register(CommandManager.literal("rusttools").requires(s->s.hasPermissionLevel(2)).executes(ctx->{var p=ctx.getSource().getPlayerOrThrow();for(var tool:TOOLS.values())p.getInventory().offerOrDrop(new ItemStack(tool));p.sendMessage(Text.literal("ЛКМ: удар / добыча · ПКМ с факелом: зажечь / потушить · N: осмотр"),false);return 1;}));
            var command=CommandManager.literal("rustores").requires(s->s.hasPermissionLevel(2));
            for(var kind:OreNodeEntity.Kind.values())command.then(CommandManager.literal(kind.id).executes(ctx->spawn(ctx.getSource().getPlayerOrThrow(),kind,1)).then(CommandManager.argument("count",IntegerArgumentType.integer(1,32)).executes(ctx->spawn(ctx.getSource().getPlayerOrThrow(),kind,IntegerArgumentType.getInteger(ctx,"count")))));d.register(command);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(server->{for(var w:server.getWorlds())TorchLights.get(w).cleanup(w);});
        ExpansionQA.register();
    }
    private static void registerSound(String key){SOUNDS.put(key,Registry.register(Registries.SOUND_EVENT,Rustcraft.id(key),SoundEvent.of(Rustcraft.id(key))));}
    public static int spawn(ServerPlayerEntity p,OreNodeEntity.Kind kind,int count){int made=0;var w=p.getServerWorld();var forward=new Vec3d(p.getRotationVector(p.getPitch(),p.getYaw()).x,0,p.getRotationVector(p.getPitch(),p.getYaw()).z).normalize();if(forward.lengthSquared()<.1)forward=new Vec3d(0,0,1);var right=new Vec3d(forward.z,0,-forward.x);for(int i=0;i<count;i++){var center=p.getPos().add(forward.multiply(4+(i/4)*4)).add(right.multiply((i%4)*4));var start=center.add(0,4,0);var ground=w.raycast(new RaycastContext(start,center.add(0,-12,0),RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(ground.getType()==HitResult.Type.MISS)continue;var node=new OreNodeEntity(ORE,w);node.kind(kind);node.setPosition(ground.getPos());if(!w.isSpaceEmpty(node,node.getBoundingBox().contract(.025))||!w.getOtherEntities(node,node.getBoundingBox(),Entity::isCollidable).isEmpty())continue;node.newHotspot(p.getEyePos());if(w.spawnEntity(node))made++;}p.sendMessage(Text.literal("Руда: "+kind.label+" · создано "+made+" / "+count),false);return made;}
    public static void input(ServerPlayerEntity p,int action){if(!p.isAlive()||p.isSpectator()||local.rustcraft.combat.Combat.down(p))return;var stack=p.getMainHandStack();var t=type(stack);if(t==null)return;var s=STATES.computeIfAbsent(p.getUuid(),id->new State());long now=p.getWorld().getTime();if(s.stack!=null&&now>=s.impact)finish(p,s);
        if(action==MiningPayload.TOGGLE_TORCH&&t==ToolType.TORCH){if(!local.rustcraft.weapon.HeldActionGate.ready(p)||now<s.next)return;s.next=now+8;var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();n.putBoolean("lit",!lit(stack));stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));sound(p.getServerWorld(),p.getPos(),t.id+(lit(stack)?".ignite":".extinguish"),.8f);p.getInventory().markDirty();return;}
        if(action==MiningPayload.EQUIP){local.rustcraft.weapon.HeldActionGate.ready(p);return;}
        if(action!=MiningPayload.ATTACK||!local.rustcraft.weapon.HeldActionGate.ready(p)||now<s.next)return;s.variant=(s.variant+1)%2;String event=lit(stack)?"lit_fire":s.variant==1?"fire2":"fire";int swing=local.rustcraft.weapon.AnimationPace.ticks(t.id,event);s.next=now+Math.max((long)Math.ceil(t.interval*20),swing);local.rustcraft.weapon.HeldActionGate.lock(p,swing);s.stack=stack;s.slot=p.getInventory().selectedSlot;s.tool=t;s.impact=now+local.rustcraft.weapon.AnimationPace.contactTicks(t.id,event);feedback(p,t,s.variant,false,false);sound(p.getServerWorld(),p.getPos(),t.id+(lit(stack)?".lit_attack":".attack"),.75f);
    }
    private static void finish(ServerPlayerEntity p,State s){var stack=s.stack;s.stack=null;if(p.getMainHandStack()==stack&&p.getInventory().selectedSlot==s.slot&&p.isAlive()&&!local.rustcraft.combat.Combat.down(p))strike(p,s.tool,s.variant);}
    private static void feedback(ServerPlayerEntity p,ToolType t,int variant,boolean hit,boolean bonus){if(ServerPlayNetworking.canSend(p,MiningFeedback.ID))ServerPlayNetworking.send(p,new MiningFeedback(t.ordinal(),variant,hit,bonus));}
    public static void strike(ServerPlayerEntity p,ToolType t,int variant){
        var start=p.getEyePos();var end=start.add(p.getRotationVector(p.getPitch(),p.getYaw()).multiply(t.range+.25));var w=p.getServerWorld();var block=w.raycast(new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,p));if(block.getType()!=HitResult.Type.MISS)end=block.getPos();double near=start.squaredDistanceTo(end)+1e-6;Entity victim=null;Vec3d point=end;
        for(var e:w.getOtherEntities(p,new Box(start,end).expand(.35),e->e.canHit()&&e.isAlive()&&!e.isSpectator())){var hit=e instanceof OreNodeEntity ore?OreShapes.ray(ore.stage(),start.subtract(ore.getPos()),end.subtract(ore.getPos())).map(v->v.add(ore.getPos())):local.rustcraft.survival.Survival.ray(e,start,end);if(hit.isPresent()&&start.squaredDistanceTo(hit.get())<near){near=start.squaredDistanceTo(hit.get());victim=e;point=hit.get();}}
        boolean success=false,bonus=false;if(victim instanceof OreNodeEntity ore){if(t.ore>0){bonus=ore.mine(p,t,point);success=true;}else sound(w,point,"ore.fail",.7f);}
        else if(victim instanceof local.rustcraft.raid.RaidEntity container){success=container.damageRust(container.kind()==local.rustcraft.raid.RaidKind.SLEEPER||container.kind().worldLoot()?t.damage:local.rustcraft.raid.RaidDamage.containerMelee(container.kind(),t));if(success)local.rustcraft.combat.Combat.hit(w,victim,point,false);}
        else if(victim!=null){victim.timeUntilRegen=0;success=victim.damage(p.getDamageSources().playerAttack(p),t.damage/5f);if(success)local.rustcraft.combat.Combat.hit(w,victim,point,point.y>victim.getBoundingBox().maxY-victim.getHeight()*.22);if(lit(p.getMainHandStack()))victim.setOnFireFor(3);}
        else if(block.getType()!=HitResult.Type.MISS){var piece=Construction.pick(w,block.getBlockPos(),point);if(piece!=null&&w.canPlayerModifyAt(p,block.getBlockPos())){if(piece.door!=null&&piece.door.hit(piece.pose,point))local.rustcraft.door.Doors.damage(w,piece,local.rustcraft.raid.RaidDamage.doorMelee(piece.door.material,t));else local.rustcraft.raid.BuildingDamage.hit(w,piece,local.rustcraft.raid.BuildingDamage.melee(piece,start,t.damage));success=true;}}
        if(success){if(!(victim instanceof OreNodeEntity))sound(w,point,t.id+".hit",.85f);if(!p.isCreative())p.getMainHandStack().damage(t.wear,p,EquipmentSlot.MAINHAND);feedback(p,t,variant,true,bonus);}
    }
    private static void removeLight(ServerWorld w,UUID id){var map=LIGHTS.get(w);if(map==null)return;var pos=map.remove(id);if(pos!=null&&!map.containsValue(pos)){if(w.getBlockState(pos).isOf(Blocks.LIGHT)&&w.getBlockState(pos).get(LightBlock.LEVEL_15)==14)w.setBlockState(pos,Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);TorchLights.get(w).remove(pos);}}
    static void updateTorch(ServerPlayerEntity p){var w=p.getServerWorld();for(var other:List.copyOf(LIGHTS.keySet()))if(other!=w)removeLight(other,p.getUuid());var stack=p.getMainHandStack();if(!p.isAlive()||!lit(stack)||p.isSubmergedInWater()){removeLight(w,p.getUuid());if(lit(stack)&&p.isSubmergedInWater()){var n=stack.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();n.putBoolean("lit",false);stack.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));sound(w,p.getPos(),"rust_torch.extinguish",1);}return;}
        var pos=BlockPos.ofFloored(p.getEyePos());var map=LIGHTS.computeIfAbsent(w,k->new HashMap<>());if(!pos.equals(map.get(p.getUuid()))){removeLight(w,p.getUuid());if(w.getBlockState(pos).isAir()||w.getBlockState(pos).isOf(Blocks.LIGHT)&&map.containsValue(pos)){map.put(p.getUuid(),pos);TorchLights.get(w).add(pos);w.setBlockState(pos,Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15,14),Block.NOTIFY_ALL);}}
        if(p.age%20==0&&!p.isCreative())stack.damage(2,p,EquipmentSlot.MAINHAND);
    }
}
