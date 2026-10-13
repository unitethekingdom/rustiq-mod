from pathlib import Path
R=Path(__file__).resolve().parents[1]
def edit(path,old,new):
 p=R/path;s=p.read_text(encoding='utf8');assert old in s,(path,old[:80]);p.write_text(s.replace(old,new),encoding='utf8')
edit('src/main/java/local/rustcraft/donor/building/BuildingEntity.java','def.collisionBoundsCenter,def.collisionBoundsExtents','def.boundsCenter,def.boundsExtents')
edit('src/main/java/local/rustcraft/donor/building/RoofShape.java','static long layoutMask(','public static long layoutMask(')
edit('src/main/java/local/rustcraft/donor/building/DonorConstruction.java','double step=.035','double step=.10')
p=R/'src/main/java/local/rustcraft/build/NativeSockets.java';s=p.read_text(encoding='utf8');start=s.index('    static {');end=s.index('    public static List<Socket> all',start)
s=s[:start]+'''    static {
        for(var kind:PieceKind.values()){
            var def=local.rustcraft.donor.building.BuildingDefs.piece(local.rustcraft.donor.building.DonorConstruction.index(kind));
            var pose=new Geometry.Pose(0,0,0,0);var q=new org.joml.Quaternionf().rotationY(local.rustcraft.donor.building.DonorConstruction.yaw(kind,pose));
            var list=new ArrayList<Socket>();
            for(var socket:def.sockets){if(socket.terrain||socket.neighbour||socket.type<=0)continue;
                var v=q.transform(new org.joml.Vector3f(socket.pos));var n=new org.joml.Quaternionf(q).mul(socket.rot).transform(new org.joml.Vector3f(0,0,1));
                var value=new Socket(socket.type,socket.male,socket.female,socket.maleDummy,socket.femaleDummy,socket.femaleNoStability,v.x,v.y+(kind.isFoundation()?1:0),v.z,n.x,n.y,n.z,socket.support);
                if(!list.contains(value))list.add(value);
            }sockets.put(kind,List.copyOf(list));
        }
    }
'''+s[end:]
start=s.index('    public static List<Geometry.Pose> candidates(');end=s.index('    public static boolean supportHeight',start)
s=s[:start]+'''    public static List<Geometry.Pose> candidates(PieceKind child,PieceKind parent,Geometry.Pose pose,int rotation){
        return local.rustcraft.donor.building.DonorConstruction.candidates(child,parent,pose,rotation);
    }
'''+s[end:]
start=s.index('        return candidates(child,parent,p,0).stream()');end=s.index('\n    }',start)
s=s[:start]+'''        return all(child).stream().anyMatch(m->m.male&&!m.maleDummy&&all(parent).stream().anyMatch(f->!f.femaleDummy&&connected(m,c,f,p)));'''+s[end:]
p.write_text(s,encoding='utf8')
p=R/'src/main/java/local/rustcraft/donor/building/DonorConstruction.java';s=p.read_text(encoding='utf8');at=s.index('    public static int index(')
s=s[:at]+'''    public static java.util.List<Geometry.Pose> candidates(PieceKind child,PieceKind parent,Geometry.Pose pose,int rotation){
        var cd=BuildingDefs.piece(index(child));var pd=BuildingDefs.piece(index(parent));var q=new org.joml.Quaternionf().rotationY(yaw(parent,pose));var at=position(parent,pose);var out=new java.util.ArrayList<Geometry.Pose>();
        for(var female:pd.sockets)if(female.female&&!female.femaleDummy&&!female.neighbour){
            var point=q.transform(new org.joml.Vector3f(female.pos)).add((float)at.x,(float)at.y,(float)at.z);var turn=new org.joml.Quaternionf(q).mul(female.rot);
            if(female.male)turn.rotateX((float)Math.PI).rotateZ((float)Math.PI);
            for(var male:cd.sockets)if(male.male&&!male.maleDummy&&male.compatible(female))for(var ray:new org.joml.Vector3f[]{new org.joml.Vector3f(1,0,0),new org.joml.Vector3f(-1,0,0),new org.joml.Vector3f(0,0,1),new org.joml.Vector3f(0,0,-1)}){
                var placed=SocketPlacement.doPlacement(male,female,point,turn,ray,rotation*90);var result=pose(child,placed.pos(),placed.yaw());
                if(out.stream().noneMatch(p->p.position().squaredDistanceTo(result.position())<.0001&&Math.abs(Math.IEEEremainder(p.yaw()-result.yaw(),360))<.01))out.add(result);
            }
        }return out;
    }
    public static local.rustcraft.Construction.Placement target(net.minecraft.entity.player.PlayerEntity player,PieceKind kind,int rotation,float partialTick){
        var nativePlacement=SocketPlacement.compute(player,index(kind),rotation*90,partialTick);if(nativePlacement==null)return null;
        var result=pose(kind,nativePlacement.pos(),nativePlacement.yaw());var supports=new java.util.ArrayList<local.rustcraft.BuildPiece.Link>();
        for(var parent:local.rustcraft.raid.BuildingIndex.nearby(player.getWorld(),result,6))if(NativeSockets.matches(kind,result,parent.kind,parent.pose))supports.add(parent.link());
        return new local.rustcraft.Construction.Placement(kind,result,supports,nativePlacement.valid());
    }
    public static String rejection(net.minecraft.world.World world,net.minecraft.entity.player.PlayerEntity player,local.rustcraft.Construction.Placement p){
        if(!p.socketValid())return "Неверная точка крепления или место занято";
        var def=BuildingDefs.piece(index(p.kind()));var pos=position(p.kind(),p.pose());var angle=yaw(p.kind(),p.pose());var proposed=new SocketPlacement.Placement(pos,angle,true);
        if(SocketPlacement.occupied(player,def,proposed)||!PlacementRules.spatial(world,def,pos,angle))return "Место занято";
        if(p.kind().isFoundation())return SocketPlacement.terrainOk(player,def,proposed)&&!SocketPlacement.overlapsBlocks(player,def,proposed)?null:"Фундаменту нужна свободная опора на землю";
        if(p.supports().stream().map(l->local.rustcraft.Construction.resolve(world,l)).filter(java.util.Objects::nonNull).map(b->BuildingEntity.of(world,b)).noneMatch(b->PlacementRules.visibleAttachment(world,player.getEyePos(),player.getRotationVec(1),def,pos,angle,b)))return "Нет доступной точки крепления";
        return null;
    }
'''+s[at:];s=s.replace('p.position().squaredDistanceTo(result.position())','new Vec3d(p.x(),p.y(),p.z()).squaredDistanceTo(new Vec3d(result.x(),result.y(),result.z()))');p.write_text(s,encoding='utf8')
edit('src/main/java/local/rustcraft/Construction.java','public record Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports) {','''public record Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports,boolean socketValid) {
        public Placement(PieceKind kind,Geometry.Pose pose,List<BuildPiece.Link> supports){this(kind,pose,supports,true);}''')
edit('src/main/java/local/rustcraft/Construction.java','        var s=selection(player);return placeAt(world,player,target(world,hit,s.kind,s.rotation));','''        var s=selection(player);var target=local.rustcraft.donor.building.DonorConstruction.target(player,s.kind,s.rotation,1);return target==null?ActionResult.FAIL:placeAt(world,player,target);''')
edit('src/main/java/local/rustcraft/Construction.java','            if(!(ray instanceof BlockHitResult hit)||ray.getType()!=net.minecraft.util.hit.HitResult.Type.BLOCK)return;\n            long tick=world.getTime();if(player.getMainHandStack().isOf(Rustcraft.PLAN)&&tick>buildTicks.getOrDefault(player.getUuid(),Long.MIN_VALUE)){buildTicks.put(player.getUuid(),tick);place(world,player,hit);}return;','''            long tick=world.getTime();if(player.getMainHandStack().isOf(Rustcraft.PLAN)&&tick>buildTicks.getOrDefault(player.getUuid(),Long.MIN_VALUE)){buildTicks.put(player.getUuid(),tick);var s=selection(player);var at=local.rustcraft.donor.building.DonorConstruction.target(player,s.kind,s.rotation,1);if(at!=null)placeAt(world,player,at);}return;''')
edit('src/main/java/local/rustcraft/Construction.java','        String structural=structuralRejection(world,p,ignore,nearby(world,p.pose,6));if(structural!=null)return structural;','''        if(ignore==null){String nativeReason=local.rustcraft.donor.building.DonorConstruction.rejection(world,player,p);if(nativeReason!=null)return nativeReason;}
        String structural=structuralRejection(world,p,ignore,nearby(world,p.pose,6));if(structural!=null)return structural;''')
edit('src/main/java/local/rustcraft/Construction.java','Geometry.supportedBy(p.kind,p.pose,support.kind,support.pose)&&groundedPath','(p.kind.donorGeometry()||support.kind.donorGeometry()||Geometry.supportedBy(p.kind,p.pose,support.kind,support.pose))&&groundedPath')
edit('src/main/java/local/rustcraft/Construction.java','!joint&&Geometry.intersects(p.kind,p.pose,existing.kind,existing.pose)','!p.kind.donorGeometry()&&!existing.kind.donorGeometry()&&!joint&&Geometry.intersects(p.kind,p.pose,existing.kind,existing.pose)')
edit('src/main/java/local/rustcraft/Construction.java','Geometry.supportedBy(piece.kind,piece.pose,p.kind,p.pose)','NativeSockets.matches(piece.kind,piece.pose,p.kind,p.pose)')
edit('src/main/java/local/rustcraft/build/Geometry.java','        if(child.isFoundation())return false;','''        if(child.isFoundation())return false;
        if(child.donorGeometry()||support.donorGeometry())return NativeSockets.matches(child,c,support,s);''')
edit('src/client/java/local/rustcraft/client/RustcraftClient.java','            if(!(client.crosshairTarget instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)return;\n            var placement=Construction.target(client.world,hit,kind,rotation);','''            var placement=local.rustcraft.donor.building.DonorConstruction.target(client.player,kind,rotation,context.tickCounter().getTickDelta(false));if(placement==null)return;''')
# Terrain foundations retain the project's persisted one-metre top offset, so terrain is never replaced by anchor cells.
edit('src/main/java/local/rustcraft/donor/building/SocketPlacement.java','Vec3d pos = at.subtract(off.x, off.y, off.z);','Vec3d pos = at.add(0,1,0).subtract(off.x, off.y, off.z);')
print('DONOR_CONSTRUCTION_INTEGRATED')
