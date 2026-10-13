package local.rustcraft.door;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import net.minecraft.util.hit.*;
import net.minecraft.world.World;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
public final class Doors {
    public static final Item WOOD=item("door_wood",new DoorItem(DoorState.Material.WOOD,false)),METAL=item("door_metal",new DoorItem(DoorState.Material.METAL,false)),ARMORED=item("door_armored",new DoorItem(DoorState.Material.ARMORED,false));
    public static final Item DOUBLE_WOOD=item("double_door_wood",new DoorItem(DoorState.Material.WOOD,true)),DOUBLE_METAL=item("double_door_metal",new DoorItem(DoorState.Material.METAL,true)),DOUBLE_ARMORED=item("double_door_armored",new DoorItem(DoorState.Material.ARMORED,true));
    public static final Item KEY_LOCK=item("key_lock",new LockItem(DoorState.Lock.KEY)),CODE_LOCK=item("code_lock",new LockItem(DoorState.Lock.CODE)),KEY=item("door_key",new Item(new Item.Settings().maxCount(1)));
    private static final Map<UUID,Long> attempts=new HashMap<>();
    private static Item item(String id,Item item){return Registry.register(Registries.ITEM,Rustcraft.id(id),item);}
    public static void register() {
        PayloadTypeRegistry.playC2S().register(DoorPayload.ID,DoorPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DoorPayload.ID,(payload,ctx)->ctx.server().execute(()->action(ctx.player(),payload)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server)->attempts.remove(handler.player.getUuid()));
        UseBlockCallback.EVENT.register((player,world,hand,hit)->{
            var stack=player.getStackInHand(hand);if(!stack.isEmpty()&&!stack.isOf(KEY))return ActionResult.PASS;
            var piece=Construction.pick(world,hit.getBlockPos(),hit.getPos());if(piece==null||piece.door==null)return ActionResult.PASS;
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment)->dispatcher.register(CommandManager.literal("rustdoors").requires(s->s.hasPermissionLevel(2)).executes(ctx->{
            var p=ctx.getSource().getPlayerOrThrow();for(var i:new Item[]{WOOD,METAL,ARMORED,DOUBLE_WOOD,DOUBLE_METAL,DOUBLE_ARMORED,KEY_LOCK,CODE_LOCK})p.getInventory().offerOrDrop(new ItemStack(i,8));
            p.sendMessage(Text.literal("Дверь — ЛКМ по дверному проёму; замок — ЛКМ по двери. E — открыть; удерживай E — управление."),false);return 1;
        })));
    }
    public static Item doorItem(DoorState.Material m){return switch(m){case WOOD->WOOD;case METAL->METAL;case ARMORED->ARMORED;};}
    public static Item doorItem(DoorState.Material m,boolean doubled){return doubled?switch(m){case WOOD->DOUBLE_WOOD;case METAL->DOUBLE_METAL;case ARMORED->DOUBLE_ARMORED;}:doorItem(m);}
    public static DoorState preview(ItemStack stack,PlayerEntity player){
        if(!(stack.getItem() instanceof DoorItem item))return null;
        var d=new DoorState();d.doubleDoor=item.doubled;d.material=item.material;d.health=Math.round(local.rustcraft.raid.DeployablePickup.condition(stack,item.material.health));d.owner=player.getUuid();return d;
    }
    /** Find the frame plane even when the crosshair passes through its empty aperture. */
    public static BuildPiece target(World world,PlayerEntity player){
        var eye=player.getCameraPosVec(1);var direction=player.getRotationVec(1);double nearest=player.getBlockInteractionRange();
        var block=player.raycast(nearest,1,false);if(block.getType()==HitResult.Type.BLOCK)nearest=Math.min(nearest,eye.distanceTo(block.getPos())+.18);
        BuildPiece found=null;
        var end=eye.add(direction.multiply(nearest));var candidates=new HashMap<UUID,BuildPiece>();
        var lo=net.minecraft.util.math.BlockPos.ofFloored(Math.min(eye.x,end.x)-1.65,Math.min(eye.y,end.y)-3.1,Math.min(eye.z,end.z)-1.65);
        var hi=net.minecraft.util.math.BlockPos.ofFloored(Math.max(eye.x,end.x)+1.65,Math.max(eye.y,end.y)+.1,Math.max(eye.z,end.z)+1.65);
        for(var pos:net.minecraft.util.math.BlockPos.iterate(lo,hi))if(world.getBlockEntity(pos) instanceof BuildPieceEntity be)for(var p:be.pieces)if(p.kind==PieceKind.DOORWAY||p.kind==PieceKind.WALL_FRAME)candidates.putIfAbsent(p.id,p);
        for(var snapshot:candidates.values()){
            var root=Construction.resolve(world,snapshot.link());var p=root==null?snapshot:root;
            if(p.kind!=PieceKind.DOORWAY&&p.kind!=PieceKind.WALL_FRAME)continue;
            if(p.door!=null)for(var bounds:p.door.boxes(p.pose)){var box=Construction.box(bounds).expand(.025);if(box.contains(eye)){nearest=0;found=p;break;}var leaf=box.raycast(eye,end);if(leaf.isPresent()){double distance=eye.distanceTo(leaf.get());if(distance<=nearest){nearest=distance;found=p;}}}
            double a=Math.toRadians(p.pose.yaw()),c=Math.cos(a),s=Math.sin(a),den=direction.z*c-direction.x*s;if(Math.abs(den)<1e-6)continue;
            double t=-((eye.z-p.pose.z())*c-(eye.x-p.pose.x())*s)/den;if(t<0||t>nearest)continue;
            Vec3d hit=eye.add(direction.multiply(t));double x=(hit.x-p.pose.x())*c+(hit.z-p.pose.z())*s,y=hit.y-p.pose.y();
            if(Math.abs(x)>1.52||y<-.02||y>3.02)continue;nearest=t;found=p;
        }return found;
    }
    public static String rejection(World world,PlayerEntity player,BuildPiece piece,DoorState door){
        if(piece==null||piece.kind!=(door.doubleDoor?PieceKind.WALL_FRAME:PieceKind.DOORWAY))return door.doubleDoor?"Нужна дверная рама":"Нужен одиночный дверной проём";
        if(piece.door!=null)return "Дверь уже установлена";
        if(!player.isCreative()&&!player.getUuid().equals(piece.owner))return "Постройка другого игрока";
        for(var cell:Geometry.cells(door.boxes(piece.pose)).keySet())if(!world.canPlayerModifyAt(player,Construction.block(cell)))return "Строительство здесь запрещено";
        return clear(world,piece,door,true)?null:"Двери мешает препятствие";
    }
    public static boolean owner(ServerPlayerEntity p,DoorState d){return p.isCreative()||p.getUuid().equals(d.owner);}
    public static boolean access(ServerPlayerEntity p,DoorState d) {
        if(!d.locked||d.lock==DoorState.Lock.NONE||owner(p,d))return true;
        if(d.lock==DoorState.Lock.CODE)return d.authorized.contains(p.getUuid());
        for(int i=0;i<p.getInventory().size();i++) { var s=p.getInventory().getStack(i);var n=s.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();if(s.isOf(KEY)&&n.containsUuid("lock")&&n.getUuid("lock").equals(d.lockId))return true; }return false;
    }
    private static void message(ServerPlayerEntity p,String text){p.sendMessage(Text.literal(text),true);}
    /** Replace snapshots and collision cells together, leaving the frame anchor unchanged. */
    public static void change(World world,BuildPiece piece,Runnable change) {var before=new HashSet<>(piece.cells().keySet());change.run();piece.move(piece.pose);Construction.replace(world,piece,before);}
    private static boolean clear(World world,BuildPiece p,DoorState d,boolean entities) {
        for(var entry:Geometry.cells(d.boxes(p.pose)).entrySet()) {
            var pos=Construction.block(entry.getKey());if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity)&&!world.getBlockState(pos).isReplaceable())return false;
            if(!world.isInBuildLimit(pos)||!world.getWorldBorder().contains(pos))return false;
            for(var other:Construction.at(world,pos))if(!other.id.equals(p.id)){
                // The original double-door header shares the full-height ceiling socket.
                // A low ceiling or any door leaf at this socket still blocks placement.
                boolean ceilingJoint=!other.kind.isWall()&&!other.kind.isFoundation()&&Math.abs(other.pose.y()-Geometry.top(p.kind,p.pose))<.03&&Geometry.floorWallJoint(other.kind,other.pose,p.kind,p.pose);
                boolean frameCorner=!d.open&&Geometry.cornerJoint(p.kind,p.pose,other.kind,other.pose);
                var otherBoxes=frameCorner?(other.door==null?java.util.Map.<Geometry.Cell,java.util.List<Geometry.Bounds>>of():Geometry.cells(other.door.boxes(other.pose))):other.cells();
                if(!ceilingJoint)for(var box:otherBoxes.getOrDefault(entry.getKey(),List.of()))for(var b:entry.getValue())if(b.overlaps(box))return false;
            }
            // A player beside the hinge must not prevent either opening or closing.
            if(entities)for(var b:entry.getValue())if(!world.getOtherEntities(null,Construction.box(b).contract(.02),e->!e.isSpectator()&&!(e instanceof PlayerEntity)).isEmpty())return false;
        }return true;
    }
    public static boolean canMove(World world,BuildPiece piece,Geometry.Pose next) {
        if(piece.door==null)return true;var candidate=piece.copy();candidate.move(next);return clear(world,candidate,candidate.door,true);
    }
    public static void action(ServerPlayerEntity player,DoorPayload payload) {
        if(!player.isAlive()||player.isSpectator()||local.rustcraft.combat.Combat.down(player))return;
        var world=player.getServerWorld();var piece=target(world,player);
        if(payload.action()==DoorPayload.PLACE){
            if(player.isAlive()&&!player.isSpectator()&&piece!=null&&world.canPlayerModifyAt(player,piece.root)&&player.getMainHandStack().getItem() instanceof DoorItem item)item.place(world,player,player.getMainHandStack(),piece);
            return;
        }
        if(payload.action()==DoorPayload.INSTALL_LOCK){
            if(piece==null&&player.raycast(player.getBlockInteractionRange(),1,false) instanceof BlockHitResult hit)piece=Construction.pick(world,hit.getBlockPos(),hit.getPos());
            if(player.isAlive()&&!player.isSpectator()&&player.getMainHandStack().getItem() instanceof LockItem item)item.install(world,player,player.getMainHandStack(),piece);
            return;
        }
        if(Boolean.getBoolean("rustcraft.smoke"))org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOOR_PACKET: action {} target {} found {}",payload.action(),payload.target(),piece==null?null:piece.id);
        if(piece==null){var ray=player.raycast(player.getBlockInteractionRange(),1,false);if(ray.getType()==HitResult.Type.BLOCK&&ray instanceof BlockHitResult hit)piece=Construction.pick(world,hit.getBlockPos(),hit.getPos());}
        if(piece==null||piece.door==null||!piece.id.equals(payload.target())||!world.canPlayerModifyAt(player,piece.root))return;
        operate(player,piece,payload.action(),payload.code());
    }
    public static void operate(ServerPlayerEntity player,BuildPiece piece,int action,String code) {
        var world=player.getServerWorld();var d=piece.door;if(d==null)return;
        switch(action) {
            case DoorPayload.TOGGLE -> {
                if(!access(player,d)){message(player,d.lock==DoorState.Lock.CODE?"Дверь заперта. E — ввести код":"Дверь заперта: нужен ключ");RustSounds.play(world,piece.root,"lock.denied");return;}
                d.open=!d.open;boolean valid=clear(world,piece,d,false);d.open=!d.open;
                if(!valid){message(player,"Двери мешает препятствие");return;}
                change(world,piece,()->{d.open=!d.open;d.changedAt=world.getTime();});RustSounds.play(world,piece.root,"door."+(d.open?"open":"close")+"."+(d.material==DoorState.Material.WOOD?"wood":"metal"));
            }
            case DoorPayload.SET_CODE -> {if(d.lock!=DoorState.Lock.CODE||!owner(player,d)||!code.matches("[0-9]{4}"))return;change(world,piece,()->d.code(code));RustSounds.play(world,piece.root,"lock.lock");message(player,"Код установлен, замок закрыт");}
            case DoorPayload.AUTHORIZE -> {
                if(d.lock!=DoorState.Lock.CODE||!code.matches("[0-9]{4}"))return;
                long now=world.getTime();if(now<attempts.getOrDefault(player.getUuid(),0L))return;attempts.put(player.getUuid(),now+20);
                if(!d.accepts(code)){message(player,"Неверный код");RustSounds.play(world,piece.root,"lock.denied");if(!player.isCreative())player.damage(world.getDamageSources().generic(),1);return;}
                change(world,piece,()->d.authorized.add(player.getUuid()));RustSounds.play(world,piece.root,"lock.unlock");message(player,"Доступ разрешён. E — открыть дверь");
            }
            case DoorPayload.LOCK -> {if(!owner(player,d)||d.lock==DoorState.Lock.NONE||d.lock==DoorState.Lock.CODE&&!d.hasCode)return;change(world,piece,()->d.locked=!d.locked);RustSounds.play(world,piece.root,d.locked?"lock.lock":"lock.unlock");}
            case DoorPayload.REMOVE_LOCK -> {if(!owner(player,d)||d.lock==DoorState.Lock.NONE||d.locked||!local.rustcraft.raid.DeployablePickup.consume(player,piece.id,local.rustcraft.raid.PickupPayload.DOOR))return;var item=d.lock==DoorState.Lock.KEY?KEY_LOCK:CODE_LOCK;change(world,piece,()->{d.lock=DoorState.Lock.NONE;d.hasCode=false;d.hash="";d.salt="";d.authorized.clear();d.lockId=UUID.randomUUID();});player.getInventory().offerOrDrop(new ItemStack(item));}
            case DoorPayload.CREATE_KEY -> {
                if(!owner(player,d)||d.lock!=DoorState.Lock.KEY)return;
                if(!Construction.pay(player,Rustcraft.WOOD,25)){message(player,"Для ключа нужно 25 дерева");return;}
                var key=new ItemStack(KEY);var n=new net.minecraft.nbt.NbtCompound();n.putUuid("lock",d.lockId);key.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));player.getInventory().offerOrDrop(key);RustSounds.play(world,piece.root,"lock.unlock");
                if(Boolean.getBoolean("rustcraft.smoke"))org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_CREATED_KEY: count {}",player.getInventory().count(KEY));
            }
            case DoorPayload.PICKUP -> {if(!owner(player,d)||!d.open||d.lock!=DoorState.Lock.NONE||!local.rustcraft.raid.DeployablePickup.consume(player,piece.id,local.rustcraft.raid.PickupPayload.DOOR))return;var item=doorItem(d.material,d.doubleDoor);var returned=local.rustcraft.raid.DeployablePickup.withCondition(new ItemStack(item),d.health);change(world,piece,()->piece.door=null);player.getInventory().offerOrDrop(returned);}
        }
    }
    public static void damage(ServerWorld world,BuildPiece piece,double amount) {
        if(piece.door==null)return;var d=piece.door;if(amount<=0)return;change(world,piece,()->{d.damageFraction+=amount;int whole=(int)d.damageFraction;d.damageFraction-=whole;d.health-=whole;if(d.health<=0)piece.door=null;});
        if(piece.door==null)RustSounds.play(world,piece.root,"build.demolish."+(d.material==DoorState.Material.WOOD?"wood":"metal"));
    }
    private static final class DoorItem extends Item {
        final DoorState.Material material;final boolean doubled;DoorItem(DoorState.Material m,boolean doubled){super(new Settings().maxCount(16));material=m;this.doubled=doubled;}
        private ActionResult place(World world,PlayerEntity player,ItemStack stack,BuildPiece piece){
            var d=preview(stack,player);String reason=rejection(world,player,piece,d);
            if(reason!=null){if(!world.isClient)player.sendMessage(Text.literal(reason),true);return ActionResult.FAIL;}
            if(!world.isClient){change(world,piece,()->piece.door=d);if(!player.isCreative())stack.decrement(1);RustSounds.play(world,piece.root,"build.place");}
            return ActionResult.SUCCESS;
        }
        @Override public ActionResult useOnBlock(ItemUsageContext ctx) {
            return ActionResult.PASS;
        }
        @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity player,Hand hand){
            return TypedActionResult.pass(player.getStackInHand(hand));
        }
    }
    private static final class LockItem extends Item {
        final DoorState.Lock lock;LockItem(DoorState.Lock l){super(new Settings().maxCount(16));lock=l;}
        private ActionResult install(World world,PlayerEntity player,ItemStack stack,BuildPiece piece){
            if(piece==null||piece.door==null)return ActionResult.PASS;
            if(!(player instanceof ServerPlayerEntity p))return world.isClient?ActionResult.SUCCESS:ActionResult.PASS;
            var d=piece.door;if(!owner(p,d)||d.lock!=DoorState.Lock.NONE||!world.canPlayerModifyAt(p,piece.root))return ActionResult.FAIL;
            var leaf=d.leaf(piece.pose);double angle=Math.toRadians(leaf.yaw());int side=((p.getX()-leaf.x())*-Math.sin(angle)+(p.getZ()-leaf.z())*Math.cos(angle))<0?-1:1;
            change(world,piece,()->{d.lock=lock;d.lockSide=side;d.lockId=UUID.randomUUID();d.locked=lock==DoorState.Lock.KEY;});if(!p.isCreative())stack.decrement(1);RustSounds.play(world,piece.root,"lock.deploy");message(p,lock==DoorState.Lock.CODE?"Удерживай E — установить код":"Замок закрыт. Удерживай E — управление");return ActionResult.SUCCESS;
        }
        @Override public ActionResult useOnBlock(ItemUsageContext ctx) {
            return ActionResult.PASS;
        }
        @Override public TypedActionResult<ItemStack> use(World world,PlayerEntity player,Hand hand){
            return TypedActionResult.pass(player.getStackInHand(hand));
        }
    }
}
