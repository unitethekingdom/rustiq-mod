from pathlib import Path
root=Path('src/main/java/local/rustcraft/donor/building')
def edit(name,replacements):
 p=root/name;s=p.read_text(encoding='utf8');s=s.replace('import org.joml.Vector3f;','import org.joml.Vector3f;\nimport org.joml.Vector3d;')
 for a,b in replacements:
  assert a in s,(name,a);s=s.replace(a,b)
 p.write_text(s,encoding='utf8')
edit('DonorConstruction.java',[
 ('q.transform(new org.joml.Vector3f(female.pos)).add((float)at.x,(float)at.y,(float)at.z)','q.transform(new org.joml.Vector3d(female.pos)).add(at.x,at.y,at.z)')])
edit('SocketPlacement.java',[
 ('Vector3f fPos','Vector3d fPos'),('Vector3f centre','Vector3d centre'),('Vector3f point)','Vector3d point)'),
 ('transform(new Vector3f(f.pos)).add((float) b.getX(), (float) b.getY(), (float) b.getZ())','transform(new Vector3d(f.pos)).add(b.getX(), b.getY(), b.getZ())'),
 ('transform(new Vector3f(female.pos)).add((float) target.getX(), (float) target.getY(), (float) target.getZ())','transform(new Vector3d(female.pos)).add(target.getX(), target.getY(), target.getZ())'),
 ('transform(new Vector3f(f.selectCenter)).add(fPos)','transform(new Vector3d(f.selectCenter)).add(fPos)'),
 ('new Vector3f((float) from.x - centre.x, (float) from.y - centre.y, (float) from.z - centre.z)','new Vector3f((float)(from.x - centre.x), (float)(from.y - centre.y), (float)(from.z - centre.z))')])
edit('RoofPlacement.java',[
 ('static Vector3f position','static Vector3d position'),('transform(new Vector3f(s.pos)).add((float) b.getX(), (float) b.getY(), (float) b.getZ())','transform(new Vector3d(s.pos)).add(b.getX(), b.getY(), b.getZ())'),
 ('Vector3f at','Vector3d at'),('Vector3f bt','Vector3d bt'),('Vector3f point','Vector3d point'),
 ('new Vector3f(side).add((float) owner.pos().x, (float) owner.pos().y, (float) owner.pos().z)','new Vector3d(side).add(owner.pos().x, owner.pos().y, owner.pos().z)'),
 ('transform(new Vector3f(peer.pos)).add((float) other.pos().x, (float) other.pos().y, (float) other.pos().z)','transform(new Vector3d(peer.pos)).add(other.pos().x, other.pos().y, other.pos().z)'),
 ('transform(new Vector3f(male.pos)).add((float) pos.x, (float) pos.y, (float) pos.z)','transform(new Vector3d(male.pos)).add(pos.x, pos.y, pos.z)')])
edit('RoofShape.java',[
 ('Vector3f at','Vector3d at'),('Vector3f bt','Vector3d bt'),('Vector3f sc','Vector3d sc'),('Vector3f tc','Vector3d tc'),
 ('transform(new Vector3f(s.selectCenter)).add(','transform(new Vector3d(s.selectCenter)).add('),('transform(new Vector3f(t.selectCenter)).add(','transform(new Vector3d(t.selectCenter)).add('),
 ('private static Vector3f world','private static Vector3d world'),('rot.transform(new Vector3f(local)).add((float) pos.x, (float) pos.y, (float) pos.z)','rot.transform(new Vector3d(local)).add(pos.x, pos.y, pos.z)'),
 ('boxesOverlap(Vector3f a, Quaternionf ar, Vector3f as, Vector3f b,','boxesOverlap(Vector3d a, Quaternionf ar, Vector3f as, Vector3d b,'),
 ('Vector3f d = new Vector3f(b).sub(a);','Vector3d delta = new Vector3d(b).sub(a);Vector3f d = new Vector3f((float)delta.x,(float)delta.y,(float)delta.z);')])
edit('BuildingDefs.java',[
 ('private Vector3f worldCenter','private Vector3d worldCenter'),
 ('transform(new Vector3f(center)).add((float) pos.x, (float) pos.y, (float) pos.z)','transform(new Vector3d(center)).add(pos.x, pos.y, pos.z)'),
 ('Vector3f c = worldCenter','Vector3d c = worldCenter'),
 ('new Vector3f((float) other.center().x, (float) other.center().y, (float) other.center().z)','new Vector3d(other.center().x, other.center().y, other.center().z)')])
edit('PlacementRules.java',[
 ('Vector3f point = RoofPlacement.position','Vector3d point = RoofPlacement.position'),
 ('new Vector3f((float) at.x, (float) at.y, (float) at.z)','new Vector3d(at.x, at.y, at.z)')])
print('DOUBLE_SOCKET_COORDINATES_OK')
