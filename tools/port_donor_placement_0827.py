from pathlib import Path
import re
R=Path(__file__).resolve().parents[1];D=Path('D:/VADYM-RUST-MC')
txt=(D/'mod/src/client/java/local/rustak/client/building/BuildingPlacement.java').read_text(encoding='utf8')
txt=txt.replace('package local.rustak.client.building;','package local.rustcraft.donor.building;').replace('local.rustak.building.','local.rustcraft.donor.building.')
replacements={'net.minecraft.client.player.LocalPlayer':'net.minecraft.entity.player.PlayerEntity','net.minecraft.world.level.ClipContext':'net.minecraft.world.RaycastContext','net.minecraft.world.phys.AABB':'net.minecraft.util.math.Box','net.minecraft.world.phys.Vec3':'net.minecraft.util.math.Vec3d','net.minecraft.world.phys.HitResult':'net.minecraft.util.hit.HitResult'}
for a,b in replacements.items():txt=txt.replace(a,b)
for a,b in {'LocalPlayer':'PlayerEntity','BuildingPlacement':'SocketPlacement','AABB':'Box','Vec3':'Vec3d','ClipContext':'RaycastContext'}.items():txt=re.sub(r'\b'+a+r'\b',b,txt)
for a,b in {'level':'getWorld','getEyePosition':'getCameraPosVec','getViewVector':'getRotationVec','clip':'raycast','scale':'multiply','dot':'dotProduct','inflate':'expand','getLocation':'getPos'}.items():txt=txt.replace('.'+a+'(','.'+b+'(')
txt=txt.replace('RaycastContext.Block.COLLIDER','RaycastContext.ShapeType.COLLIDER').replace('RaycastContext.Fluid.NONE','RaycastContext.FluidHandling.NONE').replace('p.getCameraPosVec()','p.getEyePos()')
txt=txt.replace('static boolean terrainOk','public static boolean terrainOk').replace('static boolean occupied','public static boolean occupied').replace('static boolean overlapsBlocks','public static boolean overlapsBlocks').replace('static Placement doPlacement','public static Placement doPlacement')
out=R/'src/main/java/local/rustcraft/donor/building/SocketPlacement.java';out.write_text('// Adapted from VADYM-RUST-MC, misterbobrust, PolyForm Noncommercial 1.0.0.\n'+txt,encoding='utf8')
