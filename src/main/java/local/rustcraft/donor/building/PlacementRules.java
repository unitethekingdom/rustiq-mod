// Adapted from VADYM-RUST-MC (misterbobrust), PolyForm Noncommercial 1.0.0.
package local.rustcraft.donor.building;

import java.util.function.BiPredicate;
import java.util.function.Predicate;
import net.minecraft.util.math.BlockPos;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.RaycastContext;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.util.hit.HitResult;
import net.minecraft.block.ShapeContext;
import net.minecraft.util.math.Vec3d;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.joml.Vector3d;

/** Placement clearance, nearby attachment points and visibility, shared by the planner and server. */
public final class PlacementRules {
	private static final double GROUND_TOLERANCE = 0.05;
	private static Vec3d world(Vector3f p, Vec3d pos, float yaw) {
		Vector3f v = new Quaternionf().rotationY(yaw).transform(new Vector3f(p));
		return pos.add(v.x, v.y, v.z);
	}

	/** The selected attachment can have its own aiming and ground requirements. */
	public static boolean socketAllowed(BlockView level, BuildingDefs.Socket socket, Vec3d pos, float yaw, Quaternionf attachmentRotation, Vec3d look) {
		return angleAllowed(socket, attachmentRotation, look) && terrainMatches(socket, pos, yaw, point ->
			terrainRay(level,point.add(0, 3, 0),point).getType() == HitResult.Type.BLOCK);
	}

	/** Rust terrain checks exclude the separate construction collision layer. */
	public static net.minecraft.util.hit.BlockHitResult terrainRay(BlockView level,Vec3d start,Vec3d end){
		var context=new RaycastContext(start,end,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,ShapeContext.absent());
		return BlockView.raycast(start,end,context,(ray,at)->{
			if(level.getBlockEntity(at) instanceof local.rustcraft.BuildPieceEntity)return null;
			var state=level.getBlockState(at);return level.raycastBlock(start,end,at,ray.getBlockShape(state,level,at),state);
		},ray->net.minecraft.util.hit.BlockHitResult.createMissed(end,net.minecraft.util.math.Direction.getFacing(start.x-end.x,start.y-end.y,start.z-end.z),BlockPos.ofFloored(end)));
	}

	static boolean angleAllowed(BuildingDefs.Socket socket, Quaternionf attachmentRotation, Vec3d look) {
		if (!socket.restrictAngle) return true;
		// Aim restrictions use the attachment frame, before the piece's own attachment offset is applied.
		Vector3f forward = new Quaternionf().rotationY(-(float) Math.toRadians(socket.faceAngle)).mul(attachmentRotation).transform(new Vector3f(0, 0, -1));
		double length = Math.hypot(look.x, look.z);
		if (length < 1e-8) return true;
		double dot = (look.x * forward.x + look.z * forward.z) / length;
		return Math.acos(Math.clamp(dot, -1, 1)) <= Math.toRadians(socket.angleAllowed * 0.5) + 1e-6;
	}

	static boolean terrainMatches(BuildingDefs.Socket socket, Vec3d pos, float yaw, Predicate<Vec3d> ground) {
		for (var check : socket.terrainChecks) {
			Vec3d point = world(check.pos(), pos, yaw);
			if (ground.test(point) == check.wantsGround()) continue;
			if (!check.wantsGround() || socket.type != 7 || !ground.test(point.add(0, -GROUND_TOLERANCE, 0))) return false;
		}
		return true;
	}

	static boolean naturalGround(BlockState state) {
		return state.isOf(Blocks.SAND) || state.isOf(Blocks.RED_SAND) || state.isOf(Blocks.GRAVEL)
			|| state.isIn(BlockTags.DIRT) || state.isIn(BlockTags.BASE_STONE_OVERWORLD)
			|| state.isIn(BlockTags.BASE_STONE_NETHER) || state.isIn(BlockTags.TERRACOTTA) || state.isIn(BlockTags.SNOW);
	}

	/** Ground-supported slopes can enter natural terrain below their sampled support surface. */
	static double supportingGround(BlockView level, BuildingDefs.Piece def, Vec3d pos, float yaw) {
		for (var socket : def.sockets) {
			if (!socket.male || socket.maleDummy || socket.type != 7 || socket.terrainChecks.isEmpty()) continue;
			double top = Double.NEGATIVE_INFINITY;
			for (var check : socket.terrainChecks) if (check.wantsGround()) {
				Vec3d point = world(check.pos(), pos, yaw);
				var hit = terrainRay(level,point.add(0, 3, 0),point.add(0, -GROUND_TOLERANCE, 0));
				if (hit.getType() != HitResult.Type.BLOCK || !naturalGround(level.getBlockState(hit.getBlockPos()))) return Double.NaN;
				top = Math.max(top, hit.getPos().y);
			}
			return top;
		}
		return Double.NaN;
	}

	static boolean worldBlocked(BuildingDefs.PlacementCheck check, Vec3d pos, float yaw, Obb obstacle, boolean terrain, double groundTop) {
		return !(terrain && obstacle.bounds().maxY <= groundTop + 1e-6) && check.overlaps(pos, yaw, obstacle);
	}

	public static boolean spatial(World level, BuildingDefs.Piece def, Vec3d pos, float yaw) {
		var nearby = BuildingCollision.blocksNear(level, BuildingEntity.obbAt(def, pos, yaw).bounds().expand(2));
		var proposed = new RoofShape.Candidate(def, pos, yaw, 0);
        for (var b : nearby) if (tooClose(proposed, new RoofShape.Candidate(b.def(), b.position(), b.yawRad(), b.grade()))) return false;
		double groundTop = supportingGround(level, def, pos, yaw);
        for (var check : def.placementChecks) {
            if(check.blocksPlayers || check.blocksDeployed)for(var entity:level.getOtherEntities(null,check.bounds(pos,yaw),e->!e.isSpectator()&&e.isAlive())){
                if(entity instanceof net.minecraft.entity.player.PlayerEntity && check.blocksPlayers){var box=entity.getBoundingBox();if(check.overlaps(pos,yaw,new Obb(box.getCenter(),box.getLengthX()/2,box.getLengthY()/2,box.getLengthZ()/2,0)))return false;}
                if(entity instanceof local.rustcraft.raid.RaidEntity deployed && check.blocksDeployed && deployed.kind().container()&&deployed.kind()!=local.rustcraft.raid.RaidKind.CORPSE&&deployed.kind()!=local.rustcraft.raid.RaidKind.SLEEPER&&deployed.kind()!=local.rustcraft.raid.RaidKind.LOOT_BAG)for(var box:local.rustcraft.raid.NativeDeployableCollision.boxes(deployed.kind(),deployed.getPos(),deployed.getYaw()))if(check.overlaps(pos,yaw,new Obb(box.getCenter(),box.getLengthX()/2,box.getLengthY()/2,box.getLengthZ()/2,0)))return false;
            }
			if (check.blocksWorld) for (var shape : level.getBlockCollisions(null, check.bounds(pos, yaw))) for (var box : shape.getBoundingBoxes()) {
				Vec3d c = box.getCenter();
				// Building anchors are on Rust's construction layer, not the terrain layer.
				// Check them below with the volume's piece filter, once only.
				if (level.getBlockEntity(BlockPos.ofFloored(c)) instanceof local.rustcraft.BuildPieceEntity) continue;
				boolean terrain = !Double.isNaN(groundTop) && naturalGround(level.getBlockState(BlockPos.ofFloored(c)));
				if (worldBlocked(check, pos, yaw, new Obb(c, (box.maxX - box.minX) / 2, (box.maxY - box.minY) / 2, (box.maxZ - box.minZ) / 2, 0), terrain, groundTop)) return false;
			}
			// The prospective neighbour removes exterior roof fillers before testing
			// clearance. Testing the old mask rejects the space the neighbour will fill.
			for (var b : nearby) if (check.blocks(b.def().name)) for (var box : b.placementSolids(proposed)) if (check.overlaps(pos, yaw, box)) return false;
		}
		return true;
	}

	static boolean tooClose(RoofShape.Candidate a, RoofShape.Candidate b) {
		if (RoofShape.connected(a, b)) return false;
		Vec3d first = nearest(a, b), second = nearest(b, a);
		Vec3d delta = first == null ? second : second == null || first.lengthSquared() <= second.lengthSquared() ? first : second;
		return delta != null && Math.abs(delta.y) <= 1.49 && Math.hypot(delta.x, delta.z) <= 1.49;
	}

	private static Vec3d nearest(RoofShape.Candidate a, RoofShape.Candidate b) {
		if (a.def().proximityPoints.isEmpty()) return null;
		Vec3d nearest = null;
		for (var socket : a.def().sockets) {
			if (socket.type != 5 || !socket.cls.equals("ConstructionSocket")) continue;
			Vec3d at = world(socket.pos, a.pos(), a.yaw());
			for (var point : b.def().proximityPoints) {
				Vec3d d = world(point, b.pos(), b.yaw()).subtract(at);
				if (nearest == null || d.lengthSquared() < nearest.lengthSquared()) nearest = d;
			}
		}
		return nearest;
	}

	public static boolean visible(World level, Vec3d eye, BuildingDefs.Piece def, Vec3d pos, float yaw, BuildingEntity target, Vec3d socket) {
		return sightPaths(def, pos, yaw, socket, (point, padding) -> clear(level, eye, point, padding,
			def.alternateSight && !def.sightPoints.isEmpty() || def.checkParentSight ? null : target));
	}

	static boolean sightPaths(BuildingDefs.Piece def, Vec3d pos, float yaw, Vec3d socket, BiPredicate<Vec3d, Double> clear) {
		if (def.alternateSight && !def.sightPoints.isEmpty()) {
			if (clear.test(socket, 0.5)) return true;
			for (var p : def.sightPoints) if (clear.test(world(p, pos, yaw), 0.0)) return true;
			return false;
		}
		return clear.test(pos, 0.2);
	}

	public static boolean visibleAttachment(World level, Vec3d eye, Vec3d look, BuildingDefs.Piece def, Vec3d pos, float yaw, BuildingEntity target) {
		if (target == null || target.isRemoved()) return false;
		Quaternionf rot = new Quaternionf().rotationY(yaw);
		for (var male : def.sockets) {
			if (!male.male || male.maleDummy || male.terrain || male.neighbour || male.type <= 0) continue;
			Vec3d at = world(male.pos, pos, yaw);
			for (var female : target.def().sockets) {
				if (!female.female || female.femaleDummy || female.neighbour) continue;
				Vector3d point = RoofPlacement.position(target, female);
				Quaternionf attachmentRotation = new Quaternionf().rotationY(target.yawRad()).mul(female.rot);
				if (RoofPlacement.connects(male, new Vector3d(at.x, at.y, at.z), new Quaternionf(rot).mul(male.rot),
					female, point, attachmentRotation) && !RoofPlacement.occupiedSocket(target, female)) {
					if (female.male && female.female) attachmentRotation.rotateX((float) Math.PI).rotateZ((float) Math.PI);
					if (socketAllowed(level, male, pos, yaw, attachmentRotation, look)
						&& visible(level, eye, def, pos, yaw, target, new Vec3d(point.x, point.y, point.z))) return true;
				}
			}
		}
		return false;
	}

    private static boolean clear(World level, Vec3d from, Vec3d to, double padding, BuildingEntity ignored) {
		var hit = BuildingCollision.raycast(level, from, to);
        double len = from.distanceTo(to);
        var terrain=level.raycast(new RaycastContext(from,to,RaycastContext.ShapeType.COLLIDER,RaycastContext.FluidHandling.NONE,ShapeContext.absent()));
        if(terrain.getType()!=HitResult.Type.MISS&&from.distanceTo(terrain.getPos())<len-padding-1e-6){
            var piece=local.rustcraft.Construction.pick(level,terrain.getBlockPos(),terrain.getPos());
            if(piece==null || ignored==null || !piece.id.equals(ignored.piece.id))return false;
        }
		if (hit != null && hit.block() != ignored && hit.distance() < len - padding - 1e-6) return false;
		var door = BuildingCollision.raycastDoors(level, from, to);
		return door == null || door.distance() >= len - padding - 1e-6;
	}
}

