package local.rustcraft.client;

import com.google.gson.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.donor.building.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import java.util.*;

/** Native grade sections selected by the donor's socket conditions. */
public final class DonorBuildingModels {
    private static final Map<String,RustModels.Model> CACHE=new HashMap<>();
    private static JsonObject materials;
    private static final int[] CORNERS={0,1,2,2};
    public static void clear(){CACHE.clear();materials=null;}
    private static JsonObject json(String path){try(var r=MinecraftClient.getInstance().getResourceManager().getResource(Rustcraft.id(path)).orElseThrow().getReader()){return JsonParser.parseReader(r).getAsJsonObject();}catch(Exception e){throw new IllegalStateException("Donor building asset "+path,e);}}
    private static RustModels.Model mesh(String name){return CACHE.computeIfAbsent(name,key->{
        if(materials==null)materials=json("donor/building/materials.json");var parts=new ArrayList<RustModels.Part>();
        for(var value:json("donor/building/meshes/"+key+".json").getAsJsonArray("parts")){
            var p=value.getAsJsonObject();var mat=materials.getAsJsonObject(p.get("material").getAsString());var tex=mat.getAsJsonArray("textures").get(0).getAsJsonObject();var rows=p.getAsJsonArray("vertices");float[] v=new float[rows.size()*8];int j=0;for(var row:rows)for(var f:row.getAsJsonArray())v[j++]=f.getAsFloat();
            var s=tex.getAsJsonArray("scale");var o=tex.getAsJsonArray("offset");parts.add(new RustModels.Part(Identifier.of(tex.get("texture").getAsString()),v,s.get(0).getAsFloat(),s.get(1).getAsFloat(),o.get(0).getAsFloat(),o.get(1).getAsFloat()));
        }return new RustModels.Model(List.copyOf(parts));});}
    public static Set<Identifier> warm(){var textures=new HashSet<Identifier>();for(var d:BuildingDefs.ALL)if(DonorConstruction.kind(d).donorGeometry())for(var g:d.grades)for(var section:g.sections)if(section.visible)for(var p:mesh(section.mesh).parts())textures.add(p.texture());return textures;}
    public static void render(PieceKind kind,Grade grade,Geometry.Pose pose,net.minecraft.world.World world,BuildPiece piece,MatrixStack m,VertexConsumerProvider provider,int light,int overlay,int color){
        var d=BuildingDefs.piece(DonorConstruction.index(kind));var pos=DonorConstruction.position(kind,pose);var yaw=DonorConstruction.yaw(kind,pose);long mask=world==null?RoofShape.layoutMask(d,pos,yaw,grade.ordinal(),List.of()):RoofShape.mask(world,d,pos,yaw,grade.ordinal(),piece==null?null:BuildingEntity.of(world,piece));
        m.push();m.translate(0,kind.isFoundation()?1:0,0);m.multiply(RotationAxis.POSITIVE_Y.rotation(yaw));m.scale(1,1,-1);var entry=m.peek();var sections=d.grades[grade.ordinal()].sections;
        for(int i=0;i<sections.size();i++)if((mask&(1L<<i))!=0&&sections.get(i).visible)for(var p:mesh(sections.get(i).mesh).parts()){
            var v=p.vertices();var c=provider.getBuffer(RenderLayer.getEntityCutoutNoCull(p.texture()));
            for(int t=0;t<v.length;t+=24)for(int corner:CORNERS){int j=t+corner*8;c.vertex(entry,v[j],v[j+1],v[j+2]).color(color|0xff000000).texture(v[j+3]*p.sx()+p.ox(),1-(v[j+4]*p.sy()+p.oy())).overlay(overlay).light(light).normal(entry,v[j+5],v[j+6],v[j+7]);}
        }m.pop();
    }
}
