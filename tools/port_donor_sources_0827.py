"""Preserve and adapt the requested local VADYM source; donor remains read-only."""
from pathlib import Path
import hashlib,json,zipfile
R=Path(__file__).resolve().parents[1];D=Path('D:/VADYM-RUST-MC')
backup=R/'backups/source-before-vadym-0827.zip'
if not backup.exists():
    with zipfile.ZipFile(backup,'w',zipfile.ZIP_DEFLATED) as z:
        for f in (R/'src').rglob('*'):
            if f.is_file() and (f.suffix=='.java' or not '/assets/' in f.as_posix()):z.write(f,f.relative_to(R))
        z.write(R/'build.gradle','build.gradle')
notice=R/'src/main/resources/META-INF/licenses';notice.mkdir(parents=True,exist_ok=True)
(notice/'VADYM-RUST-MC-LICENSE.txt').write_bytes((D/'LICENSE.txt').read_bytes())
(notice/'VADYM-RUST-MC-NOTICE.txt').write_text('Adapted portions of Rust in Minecraft, Copyright 2026 misterbobrust.\nSource: D:/VADYM-RUST-MC, version 0.1.2.\nPolyForm Noncommercial License 1.0.0. See VADYM-RUST-MC-LICENSE.txt.\n',encoding='utf8')
mapping={'local.rustak.building':'local.rustcraft.donor.building','net.minecraft.world.phys.AABB':'net.minecraft.util.math.Box','net.minecraft.world.phys.Vec3':'net.minecraft.util.math.Vec3d','net.minecraft.util.Mth':'net.minecraft.util.math.MathHelper','net.minecraft.world.level.Level':'net.minecraft.world.World','net.minecraft.world.level.BlockGetter':'net.minecraft.world.BlockView','net.minecraft.core.BlockPos':'net.minecraft.util.math.BlockPos','net.minecraft.tags.BlockTags':'net.minecraft.registry.tag.BlockTags','net.minecraft.world.level.block.Blocks':'net.minecraft.block.Blocks','net.minecraft.world.level.block.state.BlockState':'net.minecraft.block.BlockState','net.minecraft.world.level.ClipContext':'net.minecraft.world.RaycastContext','net.minecraft.world.phys.HitResult':'net.minecraft.util.hit.HitResult','net.minecraft.world.phys.shapes.CollisionContext':'net.minecraft.block.ShapeContext'}
import re
words={'AABB':'Box','Vec3':'Vec3d','Mth':'MathHelper','Level':'World','BlockGetter':'BlockView','ClipContext':'RaycastContext','CollisionContext':'ShapeContext','LocalPlayer':'PlayerEntity'}
methods={'distanceToSqr':'squaredDistanceTo','distanceTo':'distanceTo','lengthSqr':'lengthSquared','scale':'multiply','dot':'dotProduct','reverse':'negate','inflate':'expand','getCenter':'getCenter','expandTowards':'stretch','toAabbs':'getBoundingBoxes','getGameTime':'getTime','getEyePosition':'getCameraPosVec','getViewVector':'getRotationVec','getLocation':'getPos','getId':'getId','level':'getWorld','clip':'raycast'}
rows=[]
for name in ['BuildingDefs','Obb','RoofShape','RoofPlacement','PlacementRules']:
    src=D/f'mod/src/main/java/local/rustak/building/{name}.java';txt=src.read_text(encoding='utf8')
    for a,b in mapping.items():txt=txt.replace(a,b)
    for a,b in words.items():txt=re.sub(r'\b'+a+r'\b',b,txt)
    # JOML also has dot/scale methods: only Vec3 calls are adapted below as compiler diagnoses identify them.
    for a,b in methods.items():
        if a not in ('dot','scale'):txt=txt.replace('.'+a+'(','.'+b+'(')
    txt=txt.replace('RaycastContext.Block.COLLIDER','RaycastContext.ShapeType.COLLIDER').replace('RaycastContext.Fluid.NONE','RaycastContext.FluidHandling.NONE').replace('ShapeContext.empty()','ShapeContext.absent()')
    txt=txt.replace('BlockPos.containing(','BlockPos.ofFloored(').replace('state.is(','state.isOf(').replace('state.isOf(BlockTags.','state.isIn(BlockTags.')
    txt=txt.replace('.getBlockCollisions(','.getBlockCollisions(')
    txt=txt.replace('/assets/rustak/building/','/assets/rustcraft/donor/building/')
    txt='// Adapted from VADYM-RUST-MC (misterbobrust), PolyForm Noncommercial 1.0.0.\n'+txt
    out=R/f'src/main/java/local/rustcraft/donor/building/{name}.java';out.parent.mkdir(parents=True,exist_ok=True);out.write_text(txt,encoding='utf8')
    rows.append(dict(source=str(src),sha256=hashlib.sha256(src.read_bytes()).hexdigest(),output=str(out.relative_to(R))))
(R/'asset-import/donor-source-port-0827.json').write_text(json.dumps(rows,indent=2),encoding='utf8')
print('DONOR_COMMON_SOURCE_PORT_OK',len(rows))
