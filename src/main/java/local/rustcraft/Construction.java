package local.rustcraft;

import local.rustcraft.build.*;
import net.minecraft.block.Block;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.sound.*;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import java.util.*;

public final class Construction {
    public record Selection(PieceKind kind,int rotation,Grade grade) {}
    public record Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports,boolean socketValid,boolean nativeAim) {
        public Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports){this(kind,pose,supports,true,false);}
        public Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports,boolean valid){this(kind,pose,supports,valid,false);}
        public Placement { supports=List.copyOf(supports); }
    }
    private static final Map<UUID,Selection> SELECTIONS=new HashMap<>();
    private static final Map<UUID,Long> buildTicks=new HashMap<>();
    public static Selection selection(PlayerEntity player) { return SELECTIONS.getOrDefault(player.getUuid(),new Selection(PieceKind.FOUNDATION,0,Grade.WOOD)); }
    public static void select(PlayerEntity player,SelectionPayload payload) {
        if(payload.kind()<0||payload.kind()>=PieceKind.values().length||payload.grade()<0||payload.grade()>=Grade.values().length)return;
        SELECTIONS.put(player.getUuid(),new Selection(PieceKind.values()[payload.kind()],Math.floorMod(payload.rotation(),4),Grade.values()[payload.grade()]));
    }
    public static void forget(UUID id) { SELECTIONS.remove(id);buildTicks.remove(id); }
    public static BlockPos block(Geometry.Cell cell) { return new BlockPos(cell.x(),cell.y(),cell.z()); }
    public static BuildPiece resolve(World world,BuildPiece.Link link) { return world.getBlockEntity(link.root()) instanceof BuildPieceEntity be?be.get(link.id()):null; }
    public static List<BuildPiece> at(World world,BlockPos pos) {
        if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity be))return List.of();
        return be.pieces.stream().map(p -> { var root=resolve(world,p.link());return root!=null?root:p; }).toList();
    }
    public static BuildPiece anchor(World world,BlockPos pos) { var list=at(world,pos);return list.isEmpty()?null:list.getFirst(); }
    public static BuildPiece pick(World world,BlockPos pos,Vec3d hit) {
        var cell=new Geometry.Cell(pos.getX(),pos.getY(),pos.getZ());
        return at(world,pos).stream().min(Comparator.comparingDouble(piece -> piece.cells().getOrDefault(cell,List.of()).stream().mapToDouble(b -> distanceToBox(hit,b)).min().orElse(Double.MAX_VALUE))).orElse(null);
    }
    /** Hammer selection includes the empty frame aperture, using the same server ray as doors. */
    public static BuildPiece hammerTarget(World world,PlayerEntity player){
        var frame=local.rustcraft.door.Doors.target(world,player);if(frame!=null)return frame;
        var ray=player.raycast(player.getBlockInteractionRange(),1,false);
        return ray instanceof BlockHitResult h&&ray.getType()==net.minecraft.util.hit.HitResult.Type.BLOCK?pick(world,h.getBlockPos(),h.getPos()):null;
    }
    private static double distanceToBox(Vec3d v,Geometry.Bounds b) {
        double dx=Math.max(Math.max(b.x0()-v.x,v.x-b.x1()),0),dy=Math.max(Math.max(b.y0()-v.y,v.y-b.y1()),0),dz=Math.max(Math.max(b.z0()-v.z,v.z-b.z1()),0);
        return dx*dx+dy*dy+dz*dz;
    }
    public static Placement target(World world,BlockHitResult hit,PieceKind kind,int rotation) {
        var parent=pick(world,hit.getBlockPos(),hit.getPos());
        var point=new Geometry.Point(hit.getPos().x,hit.getPos().z);
        // Only compatible native male/female sockets can create a snapped piece.
        var sources=new ArrayList<BuildPiece>();if(parent!=null)sources.add(parent);
        // A ray may hit a ceiling beside its wall. Consider both native sockets at
        // the wall edge rather than limiting placement to the collision piece hit.
        var near=nearby(world,new Geometry.Pose(hit.getPos().x,hit.getPos().y,hit.getPos().z,0),5);
        for(var source:near)if(!sources.contains(source)&&!NativeSockets.targets(kind,source.kind).isEmpty()){
            double distance=source.kind.isWall()?new Geometry.Edge(source.pose.transform(new Geometry.Point(-1.5,0)),source.pose.transform(new Geometry.Point(1.5,0))).distance(point):Geometry.edges(source.kind,source.pose).stream().mapToDouble(e->e.distance(point)).min().orElseThrow();
            if(distance<1.6||!source.kind.isWall()&&Geometry.contains(Geometry.polygon(source.kind,source.pose),point))sources.add(source);
        }
        record Candidate(Placement placement,double score){}
        var candidates=new ArrayList<Candidate>();
        for(var source:sources)for(var pose:NativeSockets.candidates(kind,source.kind,source.pose,rotation)){
            if(kind.isFoundation()&&Math.abs(pose.y()-source.pose.y())>.025)continue;
            var centre=pose.transform(new Geometry.Point(0,kind.isTriangle()?Geometry.TRIANGLE_HEIGHT/3:0));
            double height=kind.isFoundation()||kind.isWall()?pose.y():Geometry.top(kind,pose),aimHeight=hit.getPos().y;
            if(kind.isFoundation())aimHeight=parent!=null&&parent.kind.isFoundation()?parent.pose.y():source.pose.y();
            double d=centre.distance(point)+Math.abs(height-aimHeight)*.55;
            if(d<5)candidates.add(new Candidate(new Placement(kind,pose,List.of(source.link())),d));
        }
        candidates.sort(Comparator.comparingDouble(Candidate::score));
        // Occupied/overlapping sockets do not mask the free edge on the other side.
        // Keep a red preview only if every nearby socket is unavailable.
        for(var candidate:candidates)if(structuralRejection(world,candidate.placement,null,near)==null&&terrainClear(world,candidate.placement))return candidate.placement;
        if(!candidates.isEmpty())return candidates.getFirst().placement;
        BlockPos cell=hit.getBlockPos().offset(hit.getSide());
        double x=hit.getPos().x,z=hit.getPos().z,y=hit.getPos().y,yaw=rotation*90;
        if(kind.isTriangle()) {
            double angle=Math.toRadians(yaw);x+=Math.sin(angle)*Geometry.TRIANGLE_HEIGHT/3;z-=Math.cos(angle)*Geometry.TRIANGLE_HEIGHT/3;
        }
        return new Placement(kind,new Geometry.Pose(x,y,z,yaw),List.of());
    }
    public static Map<Geometry.Cell,List<Geometry.Bounds>> cells(Placement p) { return Geometry.cells(p.kind,p.pose); }
    public static String rejection(World world,PlayerEntity player,Placement p) {
        return rejection(world,player,p,null);
    }
    private static String rejection(World world,PlayerEntity player,Placement p,UUID ignore) {
        if(!local.rustcraft.raid.Cupboards.canBuild(world,player,new Vec3d(p.pose.x(),p.pose.y(),p.pose.z()))&&p.kind!=PieceKind.FLOOR&&p.kind!=PieceKind.TRIANGLE_FLOOR)return "Строительство запрещено шкафом";
        if(ignore==null){String nativeReason=local.rustcraft.donor.building.DonorConstruction.rejection(world,player,p);if(nativeReason!=null)return nativeReason;}
        String structural=structuralRejection(world,p,ignore,nearby(world,p.pose,6));if(structural!=null)return structural;
        var checked=new HashSet<UUID>();var cells=cells(p);if(cells.isEmpty())return "Пустая геометрия";
        for(var entry:cells.entrySet()) {
            BlockPos pos=block(entry.getKey());var state=world.getBlockState(pos);
            if(!world.isInBuildLimit(pos)||!world.getWorldBorder().contains(pos))return "За пределами мира";
            if(!world.canPlayerModifyAt(player,pos))return "Строительство здесь запрещено";
            if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity)) {
                if(!state.isReplaceable()||!state.getFluidState().isEmpty())return "Место занято";
            } else for(var existing:at(world,pos)) {
                if(existing.id.equals(ignore)||!checked.add(existing.id))continue;
                if(samePose(p,existing))return "Такая деталь уже установлена";
                boolean joint=Geometry.cornerJoint(p.kind,p.pose,existing.kind,existing.pose)||Geometry.floorWallJoint(p.kind,p.pose,existing.kind,existing.pose);
                if(!p.kind.donorGeometry()&&!existing.kind.donorGeometry()&&!joint&&Geometry.intersects(p.kind,p.pose,existing.kind,existing.pose))return "Детали пересекаются";
            }
            for(var b:entry.getValue())if(!world.getOtherEntities(null,box(b).contract(.001),e -> !e.isSpectator()&&(e instanceof net.minecraft.entity.LivingEntity||e.isCollidable())).isEmpty())return "Здесь находится игрок или существо";
        }
        if(p.kind.isFoundation())return grounded(world,p.kind,p.pose)?null:"Фундаменту нужна опора на землю";
        return p.supports.stream().map(link -> resolve(world,link)).anyMatch(support -> support!=null&&NativeSockets.matches(p.kind,p.pose,support.kind,support.pose)&&(p.kind.donorGeometry()||support.kind.donorGeometry()||Geometry.supportedBy(p.kind,p.pose,support.kind,support.pose))&&groundedPath(world,support,new HashSet<>(),0))?null:"Для этой детали нет подходящей точки крепления";
    }
    /** Cheap polygon/socket checks shared by client selection and authoritative placement. */
    private static String structuralRejection(World world,Placement p,UUID ignore,List<BuildPiece> near){
        boolean snapped=p.supports.stream().map(l->resolve(world,l)).anyMatch(s->s!=null&&(!p.kind.isFoundation()||s.kind.isFoundation())&&NativeSockets.matches(p.kind,p.pose,s.kind,s.pose));
        if(!p.supports.isEmpty()&&!snapped||!p.kind.isFoundation()&&!snapped)return "Неверная точка крепления";
        for(var existing:near){
            if(existing.id.equals(ignore))continue;
            if(samePose(p,existing))return "Такая деталь уже установлена";
            boolean joint=Geometry.cornerJoint(p.kind,p.pose,existing.kind,existing.pose)||Geometry.floorWallJoint(p.kind,p.pose,existing.kind,existing.pose);
            if(!p.kind.donorGeometry()&&!existing.kind.donorGeometry()&&!joint&&Geometry.intersects(p.kind,p.pose,existing.kind,existing.pose))return "Детали пересекаются";
            if(p.kind.isFoundation()&&existing.kind.isFoundation()&&Math.abs(p.pose.y()-existing.pose.y())<1.51){
                double gap=footprintDistance(p.kind,p.pose,existing.kind,existing.pose);
                // Native neighbours meet exactly. A narrow arbitrary gap between independent
                // grids is not another building socket, even if one selected parent matches.
                if(gap<.75&&(!snapped||gap>.025))return "Рядом с фундаментом нужна точка крепления";
                if(gap<.025&&Geometry.partialEdgeContact(p.kind,p.pose,existing.kind,existing.pose))return "Фундаменты должны соединяться полным ребром";
            }
        }
        return null;
    }
    private static boolean terrainClear(World world,Placement p){
        if(p.kind.isFoundation()&&!grounded(world,p.kind,p.pose))return false;
        for(var cell:cells(p).keySet()){
            var pos=block(cell);if(!world.isInBuildLimit(pos)||!world.getWorldBorder().contains(pos))return false;
            if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity)&&(!world.getBlockState(pos).isReplaceable()||!world.getFluidState(pos).isEmpty()))return false;
        }return true;
    }
    private static double footprintDistance(PieceKind a,Geometry.Pose ap,PieceKind b,Geometry.Pose bp){
        var av=Geometry.polygon(a,ap);var bv=Geometry.polygon(b,bp);
        if(av.stream().anyMatch(v->Geometry.contains(bv,v))||bv.stream().anyMatch(v->Geometry.contains(av,v)))return 0;
        return Math.min(av.stream().flatMapToDouble(v->Geometry.edges(b,bp).stream().mapToDouble(e->e.distance(v))).min().orElseThrow(),bv.stream().flatMapToDouble(v->Geometry.edges(a,ap).stream().mapToDouble(e->e.distance(v))).min().orElseThrow());
    }
    private static boolean samePose(Placement p,BuildPiece existing) {
        if(p.kind!=existing.kind || Math.abs(p.pose.y()-existing.pose.y())>Geometry.EPS)return false;
        if(Math.hypot(p.pose.x()-existing.pose.x(),p.pose.z()-existing.pose.z())>Geometry.EPS)return false;
        double difference=Math.abs(Math.IEEEremainder(p.pose.yaw()-existing.pose.yaw(),360));
        return !p.kind.isTriangle()&&!p.kind.isWall()?difference%90<Geometry.EPS:difference<Geometry.EPS||p.kind.isWall()&&Math.abs(difference-180)<Geometry.EPS;
    }
    public static boolean grounded(World world,PieceKind kind,Geometry.Pose pose) {
        var polygon=Geometry.polygon(kind,pose);
        var samples=new ArrayList<>(polygon);samples.add(new Geometry.Point(pose.x(),pose.z()));
        for(var point:samples) {
            BlockPos below=BlockPos.ofFloored(point.x(),pose.y()-.02,point.z());
            if(world.getBlockEntity(below) instanceof BuildPieceEntity)continue;
            var shape=world.getBlockState(below).getCollisionShape(world,below);
            if(!shape.isEmpty() && below.getY()+shape.getMax(Direction.Axis.Y)>=pose.y()-.05)return true;
        }
        return false;
    }
    private static boolean groundedPath(World world,BuildPiece piece,Set<UUID> visited,int depth) {
        if(piece==null||depth>32||!visited.add(piece.id))return false;
        if(piece.kind.isFoundation())return grounded(world,piece.kind,piece.pose);
        if(piece.legacy&&piece.supports.isEmpty())return true; // migrated on the next server tick
        return physicalSupports(world,piece).stream().anyMatch(candidate -> groundedPath(world,candidate,new HashSet<>(visited),depth+1));
    }
    public static List<BuildPiece> physicalSupports(World world,BuildPiece piece) {
        return nearby(world,piece.pose,4).stream().filter(p->!p.id.equals(piece.id)&&NativeSockets.matches(piece.kind,piece.pose,p.kind,p.pose)).toList();
    }
    public static void refresh(World world,BuildPiece piece) { install(world,piece); }
    /** Restore missing saved snapshots without replacing player terrain. */
    public static boolean repairCells(World world,BuildPiece piece){
        for(var cell:piece.cells().keySet())if(!world.isChunkLoaded(block(cell)))return false;
        for(var cell:piece.cells().keySet()){
            var pos=block(cell);var existing=world.getBlockEntity(pos);
            if(!(existing instanceof BuildPieceEntity)&&!world.getBlockState(pos).isReplaceable())continue;
            if(!(existing instanceof BuildPieceEntity))world.setBlockState(pos,Rustcraft.PIECE.getDefaultState(),Block.NOTIFY_ALL);
            if(world.getBlockEntity(pos) instanceof BuildPieceEntity be){var snapshot=be.get(piece.id);
                if(snapshot==null||!snapshot.pose.equals(piece.pose)||!snapshot.root.equals(piece.root)){
                    be.pieces.removeIf(p->p.id.equals(piece.id));be.pieces.add(piece.isAnchor(pos)?piece:piece.copy());sync(world,be);
                }
            }
        }return true;
    }
    public static ActionResult place(World world,PlayerEntity player,BlockHitResult hit) {
        var s=selection(player);var target=local.rustcraft.donor.building.DonorConstruction.target(player,s.kind,s.rotation,1);return target==null?ActionResult.FAIL:placeAt(world,player,target);
    }
    public static ActionResult placeAt(World world,PlayerEntity player,Placement p) {
        if(!player.isAlive()||player.isSpectator()||local.rustcraft.combat.Combat.down(player))return ActionResult.FAIL;
        if(world.isClient)return ActionResult.SUCCESS;
        String reason=rejection(world,player,p);if(reason!=null)return fail(player,reason);
        if(!pay(player,Rustcraft.WOOD,p.kind.woodCost))return fail(player,"Нужно дерево: "+p.kind.woodCost);
        var first=cells(p).keySet().iterator().next();
        var piece=new BuildPiece(UUID.randomUUID(),block(first),p.pose,p.kind,player.getUuid());piece.supports.addAll(p.supports);
        for(var support:physicalSupports(world,piece))if(piece.supports.stream().noneMatch(l->l.id().equals(support.id)))piece.supports.add(support.link());
        install(world,piece);
        RustSounds.play(world,piece.root,"build.place");return ActionResult.SUCCESS;
    }
    public static void install(World world,BuildPiece piece) {
        local.rustcraft.raid.BuildingIndex.remember(world,piece);
        for(var cell:piece.cells().keySet()) {
            BlockPos pos=block(cell);
            if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity))world.setBlockState(pos,Rustcraft.PIECE.getDefaultState(),Block.NOTIFY_ALL);
            if(world.getBlockEntity(pos) instanceof BuildPieceEntity be) { be.pieces.removeIf(old -> old.id.equals(piece.id));be.pieces.add(piece.isAnchor(pos)?piece:piece.copy());sync(world,be); }
        }
    }
    /** Rebuild saved door cells after a socket-size change, including old open-leaf cells. */
    public static void reindex(World world,BuildPiece piece){
        var center=BlockPos.ofFloored(piece.pose.x(),piece.pose.y(),piece.pose.z());
        for(var pos:BlockPos.iterate(center.add(-4,-1,-4),center.add(4,4,4))){
            if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity be))continue;
            if(be.pieces.removeIf(p->p.id.equals(piece.id))){if(be.pieces.isEmpty())world.removeBlock(pos,false);else sync(world,be);}
        }
        piece.move(piece.pose);if(!piece.cells().containsKey(new Geometry.Cell(piece.root.getX(),piece.root.getY(),piece.root.getZ())))piece.root=block(piece.cells().keySet().iterator().next());install(world,piece);
    }
    public static ActionResult hammer(World world,PlayerEntity player,BlockPos clicked,Vec3d hit) {
        if(!player.isAlive()||player.isSpectator()||local.rustcraft.combat.Combat.down(player))return ActionResult.FAIL;
        if(world.isClient)return ActionResult.SUCCESS;
        var piece=pick(world,clicked,hit);if(piece==null)return ActionResult.PASS;
        if(!world.canPlayerModifyAt(player,clicked))return fail(player,"Изменение постройки здесь запрещено");
        if(!Objects.equals(piece.owner,player.getUuid())&&!player.isCreative())return fail(player,"Постройка другого игрока");
        if(player.isSneaking()) { destroy(world,piece);return ActionResult.SUCCESS; }
        var grade=selection(player).grade;
        if(grade.ordinal()<=piece.grade.ordinal()) {
            if(piece.health>=piece.grade.maxHealth)return fail(player,"Прочность полная. Выбери улучшение клавишей G");
            if(!pay(player,resource(piece.grade),10))return fail(player,"Не хватает материала для ремонта");
            update(world,piece,piece.grade,Math.min(piece.grade.maxHealth,piece.health+50));
        } else {
            int cost=Math.max(1,Math.round(grade.upgradeCost*piece.kind.woodCost/50f));
            if(!pay(player,resource(grade),cost))return fail(player,"Нужно "+grade.label+": "+cost);
            update(world,piece,grade,grade.maxHealth);upgradeEffect(world,piece);RustSounds.play(world,clicked,"build.upgrade."+grade.id);
        }
        return ActionResult.SUCCESS;
    }
    private static void upgradeEffect(World world,BuildPiece p){if(world instanceof net.minecraft.server.world.ServerWorld w)for(var viewer:w.getPlayers())if(viewer.squaredDistanceTo(p.pose.x(),p.pose.y(),p.pose.z())<128*128&&net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(viewer,BuildEffect.ID))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(viewer,new BuildEffect(p.kind.ordinal(),p.pose.x(),p.pose.y(),p.pose.z(),(float)p.pose.yaw()));}
    public static int upgradeCost(BuildPiece piece,Grade grade) { return Math.max(1,Math.round(grade.upgradeCost*piece.kind.woodCost/50f)); }
    public static Item material(Grade grade) { return resource(grade); }
    public static void action(net.minecraft.server.network.ServerPlayerEntity player,ActionPayload payload) { action(player,payload,false); }
    private static void action(net.minecraft.server.network.ServerPlayerEntity player,ActionPayload payload,boolean contact) {
        if(!player.isAlive()||player.isSpectator()||local.rustcraft.combat.Combat.down(player))return;
        var world=player.getServerWorld();var ray=player.raycast(player.getBlockInteractionRange(),1,false);
        if(payload.action()==ActionPayload.BUILD) {
            long tick=world.getTime();if(player.getMainHandStack().isOf(Rustcraft.PLAN)&&tick>buildTicks.getOrDefault(player.getUuid(),Long.MIN_VALUE)){buildTicks.put(player.getUuid(),tick);var s=selection(player);var at=local.rustcraft.donor.building.DonorConstruction.target(player,s.kind,s.rotation,1);if(at!=null)placeAt(world,player,at);}return;
        }
        if(!player.getMainHandStack().isOf(Rustcraft.HAMMER))return;
        // Management actions are available during draw; actual repair strikes still wait.
        if(payload.action()!=ActionPayload.UPGRADE&&payload.action()!=ActionPayload.DEMOLISH&&!local.rustcraft.weapon.HeldActionGate.ready(player))return;
        var piece=hammerTarget(world,player);if(piece==null||!piece.id.equals(payload.target()))return;
        if(!world.canPlayerModifyAt(player,piece.root)||(!player.isCreative()&&!Objects.equals(piece.owner,player.getUuid()))) { fail(player,"Постройка другого игрока");return; }
        if(!local.rustcraft.raid.Cupboards.canBuild(world,player,new Vec3d(piece.pose.x(),piece.pose.y(),piece.pose.z()))){fail(player,"Нет авторизации в шкафу");return;}
        switch(payload.action()) {
            case ActionPayload.UPGRADE -> {
                if(payload.grade()<0||payload.grade()>=Grade.values().length)return;
                var grade=Grade.values()[payload.grade()];if(grade.ordinal()<=piece.grade.ordinal()) { fail(player,"Этот материал уже установлен");return; }
                int cost=upgradeCost(piece,grade);if(!pay(player,resource(grade),cost)) { fail(player,"Не хватает материала: "+cost);return; }
                update(world,piece,grade,grade.maxHealth);upgradeEffect(world,piece);
            }
            case ActionPayload.REPAIR -> {
                if(piece.health>=piece.grade.maxHealth)return;
                if(!contact){local.rustcraft.weapon.ToolActions.defer(player,p->action(p,payload,true));return;}
                if(!pay(player,resource(piece.grade),10)) { fail(player,"Не хватает материала для ремонта");return; }
                update(world,piece,piece.grade,Math.min(piece.grade.maxHealth,piece.health+50));

            }
            case ActionPayload.DEMOLISH -> { destroy(world,piece);return; }
            case ActionPayload.ROTATE -> { rotate(world,player,piece);return; }
            default -> { return; }
        }
        if(payload.action()==ActionPayload.UPGRADE)RustSounds.play(world,piece.root,"build.upgrade."+piece.grade.id);
    }
    public static ActionResult rotate(World world,PlayerEntity player,BuildPiece piece) {
        if(!local.rustcraft.donor.building.BuildingDefs.piece(local.rustcraft.donor.building.DonorConstruction.index(piece.kind)).canRotate)return fail(player,"Эту деталь нельзя повернуть после установки");
        var old=piece.pose;double yaw=old.yaw()+(piece.kind.isWall()?180:piece.kind.isTriangle()?120:90);
        double x=old.x(),z=old.z();
        if(piece.kind.isTriangle()) { var center=old.transform(new Geometry.Point(0,Geometry.TRIANGLE_HEIGHT/3));double angle=Math.toRadians(yaw);x=center.x()+Math.sin(angle)*Geometry.TRIANGLE_HEIGHT/3;z=center.z()-Math.cos(angle)*Geometry.TRIANGLE_HEIGHT/3; }
        var next=new Geometry.Pose(x,old.y(),z,yaw);var placement=new Placement(piece.kind,next,piece.supports);
        if(!local.rustcraft.door.Doors.canMove(world,piece,next))return fail(player,"Двери мешает препятствие");
        String reason=rejection(world,player,placement,piece.id);if(reason!=null)return fail(player,reason);
        var children=nearby(world,old,6);remove(world,piece,false);piece.move(next);piece.root=block(piece.cells().keySet().iterator().next());install(world,piece);
        for(var child:children)if(!child.id.equals(piece.id)&&child.supports.stream().anyMatch(s -> s.id().equals(piece.id))) {
            child.supports.replaceAll(s -> s.id().equals(piece.id)?piece.link():s);
            for(var cell:child.cells().keySet())if(world.getBlockEntity(block(cell)) instanceof BuildPieceEntity be) { var snapshot=be.get(child.id);if(snapshot!=null) { snapshot.supports=new ArrayList<>(child.supports);sync(world,be); } }
        }
        RustSounds.play(world,piece.root,"build.rotate");return ActionResult.SUCCESS;
    }
    public static void update(World world,BuildPiece root,Grade grade,int health) {
        boolean reshape=root.grade!=grade&&root.kind.donorGeometry();root.grade=grade;root.health=health;
        if(reshape){root.sectionMask=Long.MIN_VALUE;reindex(world,root);Stability.dirty(world);}
        for(var cell:root.cells().keySet())if(world.getBlockEntity(block(cell)) instanceof BuildPieceEntity be) {
            var snapshot=be.get(root.id);if(snapshot!=null) { snapshot.grade=grade;snapshot.health=health;snapshot.stability=root.stability;snapshot.distanceFromGround=root.distanceFromGround;be.markDirty(); }
        }
        if(world instanceof net.minecraft.server.world.ServerWorld server)for(var viewer:server.getPlayers())if(viewer.squaredDistanceTo(root.pose.x(),root.pose.y(),root.pose.z())<128*128&&net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(viewer,BuildStatus.ID))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(viewer,new BuildStatus(root.id,root.root,grade.ordinal(),health,root.stability));
    }
    public static void stabilityStatus(World world,BuildPiece piece){update(world,piece,piece.grade,piece.health);}
    public static void damage(World world,BuildPiece piece,int damage) { if(piece.health<=damage)destroy(world,piece);else update(world,piece,piece.grade,piece.health-damage); }
    public static void destroy(World world,BuildPiece piece) {
        remove(world,piece);RustSounds.play(world,piece.root,"build.demolish."+piece.grade.id);
        Stability.dirty(world);
    }

    public static void remove(World world,BuildPiece piece) {
        remove(world,piece,true);
    }
    private static void remove(World world,BuildPiece piece,boolean permanent) {
        local.rustcraft.raid.BuildingIndex.forget(world,piece.id);Stability.dirty(world);
        for(var cell:piece.cells().keySet())if(world.getBlockEntity(block(cell)) instanceof BuildPieceEntity be) {
            be.pieces.removeIf(p -> p.id.equals(piece.id));sync(world,be);
            if(be.pieces.isEmpty())world.setBlockState(be.getPos(),net.minecraft.block.Blocks.AIR.getDefaultState(),Block.NOTIFY_ALL);
        }
        if(permanent&&world instanceof net.minecraft.server.world.ServerWorld sw){
            local.rustcraft.raid.DeployableSupport.removed(sw,piece);
            var center=BlockPos.ofFloored(piece.pose.x(),piece.pose.y(),piece.pose.z());
            for(var player:sw.getPlayers())if(player.squaredDistanceTo(center.toCenterPos())<256*256&&net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player,RemovalPayload.ID))
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player,new RemovalPayload(piece.id,center));
        }
    }
    public static List<BuildPiece> nearby(World world,Geometry.Pose pose,int radius) {
        return local.rustcraft.raid.BuildingIndex.nearby(world,pose,radius);
    }
    public static void migrate(World world,BuildPiece piece) {
        var originalPose=piece.pose;var originalSupports=new ArrayList<>(piece.supports);
        var near=nearby(world,piece.pose,5);
        if(piece.kind.isWall()) {
            Geometry.Pose closest=null;BuildPiece support=null;double best=.4;
            for(var candidate:near)if(!candidate.id.equals(piece.id)&&!candidate.kind.isWall())for(var edge:Geometry.edges(candidate.kind,candidate.pose)) {
                var mid=edge.middle();double d=Math.hypot(mid.x()-piece.pose.x(),mid.z()-piece.pose.z())+Math.abs(Geometry.top(candidate.kind,candidate.pose)-piece.pose.y());
                if(d<best) { best=d;closest=new Geometry.Pose(mid.x(),Geometry.top(candidate.kind,candidate.pose),mid.z(),Math.toDegrees(Math.atan2(edge.b().z()-edge.a().z(),edge.b().x()-edge.a().x())));support=candidate; }
            }
            if(closest!=null) { piece.move(closest);piece.supports.add(support.link()); }
        } else if(!piece.kind.isFoundation())for(var candidate:near)if(!candidate.id.equals(piece.id)) {
            double top=Geometry.top(candidate.kind,candidate.pose);
            if(Math.abs(top-piece.pose.y())<.3) { piece.move(new Geometry.Pose(piece.pose.x(),top,piece.pose.z(),piece.pose.yaw()));piece.supports.add(candidate.link()); }
        }
        // Never replace terrain while adapting old cell ownership. Retry after an obstruction is removed.
        for(var cell:piece.cells().keySet()) { var pos=block(cell);if(!(world.getBlockEntity(pos) instanceof BuildPieceEntity)&&!world.getBlockState(pos).isReplaceable()) { piece.move(originalPose);piece.supports=originalSupports;return; } }
        for(var pos:BlockPos.iterate(piece.root.add(-4,-1,-4),piece.root.add(4,4,4)))if(world.getBlockEntity(pos) instanceof BuildPieceEntity be) {
            be.pieces.removeIf(p -> p.id.equals(piece.id));if(be.pieces.isEmpty())world.removeBlock(pos,false);else sync(world,be);
        }
        var first=piece.cells().keySet().iterator().next();piece.root=block(first);piece.legacy=false;
        install(world,piece);
        for(var child:near)if(!child.id.equals(piece.id)&&child.supports.stream().anyMatch(link -> link.id().equals(piece.id))) {
            child.supports.replaceAll(link -> link.id().equals(piece.id)?piece.link():link);
            for(var cell:child.cells().keySet())if(world.getBlockEntity(block(cell)) instanceof BuildPieceEntity be) {
                var snapshot=be.get(child.id);if(snapshot!=null) { snapshot.supports=new ArrayList<>(child.supports);sync(world,be); }
            }
        }
    }
    public static Box box(Geometry.Bounds b) { return new Box(b.x0(),b.y0(),b.z0(),b.x1(),b.y1(),b.z1()); }
    public static boolean canAfford(PlayerEntity player,Item item,int amount) {
        if(player.isCreative())return true;int count=0;var inv=player.getInventory();
        for(int i=0;i<inv.size();i++)if(inv.getStack(i).isOf(item))count+=inv.getStack(i).getCount();return count>=amount;
    }
    public static boolean pay(PlayerEntity player,Item item,int amount) {
        if(!canAfford(player,item,amount))return false;if(player.isCreative())return true;
        var inv=player.getInventory();int remaining=amount;
        for(int i=0;i<inv.size()&&remaining>0;i++) { ItemStack stack=inv.getStack(i);if(stack.isOf(item)) { int take=Math.min(stack.getCount(),remaining);stack.decrement(take);remaining-=take; } }
        inv.markDirty();return true;
    }
    private static void sync(World world,BuildPieceEntity be) { be.invalidateShape();be.markDirty();world.updateListeners(be.getPos(),be.getCachedState(),be.getCachedState(),Block.NOTIFY_LISTENERS); }
    /** Keep shared frame cells in place; only remove cells vacated by an opening leaf. */
    public static void replace(World world,BuildPiece piece,Set<Geometry.Cell> before){
        var after=piece.cells().keySet();
        for(var cell:before)if(!after.contains(cell)&&world.getBlockEntity(block(cell)) instanceof BuildPieceEntity be){
            be.pieces.removeIf(p->p.id.equals(piece.id));if(be.pieces.isEmpty())world.removeBlock(be.getPos(),false);else sync(world,be);
        }
        install(world,piece);
    }
    private static Item resource(Grade grade) { return switch(grade) { case TWIG,WOOD -> Rustcraft.WOOD;case STONE -> Rustcraft.STONES;case METAL -> Rustcraft.METAL;case ARMORED -> Rustcraft.HQM; }; }
    private static ActionResult fail(PlayerEntity player,String reason) { player.sendMessage(Text.literal(reason),true);return ActionResult.FAIL; }
}
