from pathlib import Path
root=Path('src')
def edit(f,a,b):
 p=root/f;s=p.read_text(encoding='utf8');assert a in s,(f,a[:60]);p.write_text(s.replace(a,b),encoding='utf8')
edit(Path('main/java/local/rustcraft/BuildPiece.java'),'public boolean legacy;','public boolean legacy;\n    public float stability;public int distanceFromGround=Integer.MAX_VALUE;')
edit(Path('main/java/local/rustcraft/BuildPiece.java'),'n.putDouble("damageFraction",damageFraction);','n.putFloat("stability",stability);n.putInt("distanceFromGround",distanceFromGround);n.putDouble("damageFraction",damageFraction);')
edit(Path('main/java/local/rustcraft/BuildPiece.java'),'piece.damageFraction=n.getDouble','piece.stability=n.getFloat("stability");piece.distanceFromGround=n.contains("distanceFromGround")?n.getInt("distanceFromGround"):Integer.MAX_VALUE;piece.damageFraction=n.getDouble')
edit(Path('main/java/local/rustcraft/BuildStatus.java'),'int grade,int health) implements','int grade,int health,float stability) implements')
edit(Path('main/java/local/rustcraft/BuildStatus.java'),'b.writeVarInt(p.health);','b.writeVarInt(p.health);b.writeFloat(p.stability);')
edit(Path('main/java/local/rustcraft/BuildStatus.java'),'b.readVarInt(),b.readVarInt()));','b.readVarInt(),b.readVarInt(),b.readFloat()));')
edit(Path('main/java/local/rustcraft/BuildStatus.java'),'public Id<? extends','public BuildStatus(UUID id,BlockPos root,int grade,int health){this(id,root,grade,health,0);}\n    public Id<? extends')
edit(Path('client/java/local/rustcraft/client/RustcraftClient.java'),'copy.health=payload.health();','copy.health=payload.health();copy.stability=payload.stability();')
p=root/'main/java/local/rustcraft/Construction.java';s=p.read_text(encoding='utf8');a=s.index('        var queue=new ArrayDeque<BuildPiece>();',s.index('public static void destroy'));b=s.index('\n    public static void remove',a);s=s[:a]+'''        remove(world,piece);RustSounds.play(world,piece.root,"build.demolish."+piece.grade.id);
        Stability.dirty(world);
    }
'''+s[b:];s=s.replace('new BuildStatus(root.id,root.root,grade.ordinal(),health)','new BuildStatus(root.id,root.root,grade.ordinal(),health,root.stability)');s=s.replace('    public static void damage(World','    public static void stabilityStatus(World world,BuildPiece piece){update(world,piece,piece.grade,piece.health);}\n    public static void damage(World');s=s.replace('local.rustcraft.raid.BuildingIndex.forget(world,piece.id);','local.rustcraft.raid.BuildingIndex.forget(world,piece.id);Stability.dirty(world);');p.write_text(s,encoding='utf8')
edit(Path('main/java/local/rustcraft/raid/BuildingIndex.java'),'if(!links.containsKey(p.id))Cupboards.invalidate(world);','if(!links.containsKey(p.id)){Cupboards.invalidate(world);Stability.dirty(world);}')
edit(Path('main/java/local/rustcraft/Rustcraft.java'),'local.rustcraft.raid.Raids.register();','local.rustcraft.build.Stability.register();local.rustcraft.raid.Furnaces.register();local.rustcraft.raid.Raids.register();')
p=root/'main/java/local/rustcraft/build/Stability.java';s=p.read_text(encoding='utf8');s=s.replace('for(var id:List.copyOf(q)){var p=BuildingIndex.all(w).stream().filter(b->b.id.equals(id)).findFirst().orElse(null);','var loaded=new HashMap<UUID,BuildPiece>();for(var p:BuildingIndex.all(w))loaded.put(p.id,p);\n            for(var id:List.copyOf(q)){var p=loaded.get(id);');s=s.replace('var list=new ArrayList<>(BuildingIndex.all(w));','var list=new ArrayList<>(BuildingIndex.all(w).stream().map(BuildPiece::copy).toList());');# spatial bucketing
s=s.replace('var links=new HashMap<UUID,List<Link>>();var frozen=new HashSet<UUID>();','''var links=new HashMap<UUID,List<Link>>();var frozen=new HashSet<UUID>();
        record Cell(int x,int y,int z){}var bins=new HashMap<Cell,List<BuildPiece>>();
        for(var p:pieces)bins.computeIfAbsent(new Cell((int)Math.floor(p.pose.x()/4),(int)Math.floor(p.pose.y()/4),(int)Math.floor(p.pose.z()/4)),k->new ArrayList<>()).add(p);''');s=s.replace('            if(p.kind.isFoundation())continue;','''            if(p.kind.isFoundation())continue;
            var near=new ArrayList<BuildPiece>();int bx=(int)Math.floor(p.pose.x()/4),by=(int)Math.floor(p.pose.y()/4),bz=(int)Math.floor(p.pose.z()/4);
            for(int x=bx-1;x<=bx+1;x++)for(int y=by-1;y<=by+1;y++)for(int z=bz-1;z<=bz+1;z++)near.addAll(bins.getOrDefault(new Cell(x,y,z),List.of()));''');s=s.replace('for(var parent:pieces)','for(var parent:near)');p.write_text(s,encoding='utf8')
# Stability persistence includes snapshots without rebuilding collision shapes.
p=root/'main/java/local/rustcraft/Construction.java';s=p.read_text(encoding='utf8').replace('snapshot.grade=grade;snapshot.health=health;','snapshot.grade=grade;snapshot.health=health;snapshot.stability=root.stability;snapshot.distanceFromGround=root.distanceFromGround;');p.write_text(s,encoding='utf8')
# Placed ladder mesh authored side-on, align to the wall-normal convention without resizing.
p=root/'main/resources/assets/rustcraft/rust/addons/wood_ladder.json';import json;d=json.loads(p.read_text());
for part in d['parts']:
 for v in part['vertices']:v[0],v[2],v[5],v[7]=-v[2],v[0],-v[7],v[5]
p.write_text(json.dumps(d,separators=(',',':')),encoding='utf8')
