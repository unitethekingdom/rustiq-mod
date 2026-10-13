package local.rustcraft;

import local.rustcraft.build.*;
import net.minecraft.nbt.*;
import net.minecraft.util.math.BlockPos;
import java.util.*;

/** Each collision cell can belong to multiple independent structural pieces. */
public final class BuildPiece {
    public record Link(UUID id,BlockPos root) {}
    public UUID id,owner;
    public BlockPos root;
    public Geometry.Pose pose;
    public PieceKind kind;
    public Grade grade=Grade.TWIG;
    public int health=Grade.TWIG.maxHealth;
    public boolean legacy;
    public float stability;public int distanceFromGround=Integer.MAX_VALUE;
    public double damageFraction,decayFraction;
    public long decayLastTick,griefProtectedUntil;
    public local.rustcraft.door.DoorState door;
    public List<Link> supports=new ArrayList<>();
    public long sectionMask=Long.MIN_VALUE;
    private Map<Geometry.Cell,List<Geometry.Bounds>> cells;
    public BuildPiece(UUID id,BlockPos root,Geometry.Pose pose,PieceKind kind,UUID owner) { this.id=id;this.root=root;this.pose=pose;this.kind=kind;this.owner=owner; }
    public Map<Geometry.Cell,List<Geometry.Bounds>> cells() { if(cells==null){if(kind.donorGeometry()&&sectionMask==Long.MIN_VALUE){var d=local.rustcraft.donor.building.BuildingDefs.piece(local.rustcraft.donor.building.DonorConstruction.index(kind));sectionMask=local.rustcraft.donor.building.RoofShape.layoutMask(d,local.rustcraft.donor.building.DonorConstruction.position(kind,pose),local.rustcraft.donor.building.DonorConstruction.yaw(kind,pose),grade.ordinal(),List.of());}var boxes=new ArrayList<>(kind.donorGeometry()?local.rustcraft.donor.building.DonorConstruction.boxes(kind,pose,grade.ordinal(),sectionMask):Geometry.boxes(kind,pose));if(door!=null)boxes.addAll(door.boxes(pose));cells=Geometry.cells(boxes);}return cells; }
    public void move(Geometry.Pose pose) { this.pose=pose;cells=null; }
    public Link link() { return new Link(id,root); }
    public boolean isAnchor(BlockPos pos) { return root.equals(pos); }
    public NbtCompound nbt() {
        var n=new NbtCompound();n.putUuid("id",id);n.putLong("root",root.asLong());if(owner!=null)n.putUuid("owner",owner);
        n.putDouble("x",pose.x());n.putDouble("y",pose.y());n.putDouble("z",pose.z());n.putDouble("yaw",pose.yaw());
        if(door!=null)n.put("door",door.nbt(true));n.putInt("kind",kind.ordinal());n.putInt("grade",grade.ordinal());n.putInt("health",health);n.putBoolean("legacy",legacy);
        n.putLong("sectionMask",sectionMask);n.putFloat("stability",stability);n.putInt("distanceFromGround",distanceFromGround);n.putDouble("damageFraction",damageFraction);n.putDouble("decayFraction",decayFraction);n.putLong("decayLastTick",decayLastTick);n.putLong("griefProtectedUntil",griefProtectedUntil);
        var links=new NbtList();for(Link link:supports) { var l=new NbtCompound();l.putUuid("id",link.id);l.putLong("root",link.root.asLong());links.add(l); }n.put("supports",links);return n;
    }
    public static BuildPiece read(NbtCompound n) {
        var piece=new BuildPiece(n.getUuid("id"),BlockPos.fromLong(n.getLong("root")),new Geometry.Pose(n.getDouble("x"),n.getDouble("y"),n.getDouble("z"),n.getDouble("yaw")),
            PieceKind.values()[Math.clamp(n.getInt("kind"),0,PieceKind.values().length-1)],n.containsUuid("owner")?n.getUuid("owner"):null);
        if(n.contains("door",NbtElement.COMPOUND_TYPE))piece.door=local.rustcraft.door.DoorState.read(n.getCompound("door"));
        piece.grade=Grade.values()[Math.clamp(n.getInt("grade"),0,Grade.values().length-1)];piece.health=Math.clamp(n.getInt("health"),0,piece.grade.maxHealth);piece.legacy=n.getBoolean("legacy");
        piece.sectionMask=n.contains("sectionMask")?n.getLong("sectionMask"):Long.MIN_VALUE;piece.stability=n.getFloat("stability");piece.distanceFromGround=n.contains("distanceFromGround")?n.getInt("distanceFromGround"):Integer.MAX_VALUE;piece.damageFraction=n.getDouble("damageFraction");piece.decayFraction=n.getDouble("decayFraction");piece.decayLastTick=n.getLong("decayLastTick");piece.griefProtectedUntil=n.getLong("griefProtectedUntil");
        var links=n.getList("supports",NbtElement.COMPOUND_TYPE);for(int i=0;i<links.size();i++) { var l=links.getCompound(i);piece.supports.add(new Link(l.getUuid("id"),BlockPos.fromLong(l.getLong("root")))); }return piece;
    }
    public BuildPiece copy() { var copy=read(nbt());copy.cells=cells;return copy; }
}
