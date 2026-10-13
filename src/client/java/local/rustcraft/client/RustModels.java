package local.rustcraft.client;

import com.google.gson.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.build.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import java.io.*;
import java.util.*;
import org.slf4j.LoggerFactory;

public final class RustModels {
    private static final int[] CORNERS={0,1,2,2};
    public record Part(Identifier texture,float[] vertices,float sx,float sy,float ox,float oy,int tint) {
        public Part(Identifier texture,float[] vertices,float sx,float sy,float ox,float oy){this(texture,vertices,sx,sy,ox,oy,0xffffffff);}
    }
    public record Model(List<Part> parts) {}
    private static final Map<String,Model> CACHE=new HashMap<>();
    private static JsonObject materials;
    public static void clear() { CACHE.clear();materials=null;DonorBuildingModels.clear();DonorViewPlacement.clear(); }
    public static void warm(){var textures=new HashSet<Identifier>();for(var grade:Grade.values())for(var kind:PieceKind.values()){var m=model(kind,grade);if(m!=null)m.parts.forEach(p->textures.add(p.texture));}textures.addAll(DonorBuildingModels.warm());MinecraftClient.getInstance().execute(()->{var manager=MinecraftClient.getInstance().getTextureManager();for(var id:textures)if(manager.getTexture(id)==null)manager.registerTexture(id,new net.minecraft.client.texture.ResourceTexture(id));});}
    private static JsonObject json(String path) throws IOException {
        var resource=MinecraftClient.getInstance().getResourceManager().getResource(Rustcraft.id(path)).orElseThrow(() -> new FileNotFoundException(path));
        try(var reader=resource.getReader()) { return JsonParser.parseReader(reader).getAsJsonObject(); }
    }
    public static Model model(PieceKind kind,Grade grade) {
        if(kind.donorGeometry())return null;
        String key=grade.id+"_"+kind.id;
        if(CACHE.containsKey(key))return CACHE.get(key);
        try {
            if(materials==null)materials=json("rust/materials.json");
            var root=json("rust/models/"+key+".json");
            if(!root.has("coordinateSpace")||!root.get("coordinateSpace").getAsString().equals("rustcraft_socket_v2"))throw new IOException("Mesh has no socket transform");
            var parts=new ArrayList<Part>();
            for(var element:root.getAsJsonArray("parts")) {
                var part=element.getAsJsonObject();var material=materials.getAsJsonObject(part.get("material").getAsString());
                JsonObject albedo=null;
                for(var tex:material.getAsJsonArray("textures")) { var ref=tex.getAsJsonObject();if(ref.get("property").getAsString().equals("_MainTex"))albedo=ref; }
                if(albedo==null||albedo.get("texture").isJsonNull())throw new IOException("Missing source albedo: "+material);
                var texture=Identifier.of(albedo.get("texture").getAsString());
                float sx=albedo.getAsJsonArray("scale").get(0).getAsFloat(),sy=albedo.getAsJsonArray("scale").get(1).getAsFloat();
                float ox=albedo.getAsJsonArray("offset").get(0).getAsFloat(),oy=albedo.getAsJsonArray("offset").get(1).getAsFloat();
                var array=part.getAsJsonArray("vertices");float[] vertices=new float[array.size()*8];int cursor=0;
                for(var v:array) { var row=v.getAsJsonArray();for(int i=0;i<8;i++)vertices[cursor++]=row.get(i).getAsFloat(); }
                parts.add(new Part(texture,vertices,sx,sy,ox,oy));
            }
            var model=new Model(List.copyOf(parts));CACHE.put(key,model);return model;
        } catch(Exception ex) { LoggerFactory.getLogger("Rustcraft").error("Original model unavailable: {} ({})",key,ex.toString());CACHE.put(key,null);return null; }
    }
    /** The caller translates to the exact same pose as Geometry.cells. */
    public static void render(PieceKind kind,Grade grade,double yaw,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay,int color) {
        if(kind.donorGeometry()){DonorBuildingModels.render(kind,grade,new Geometry.Pose(0,0,0,yaw),null,null,matrices,consumers,light,overlay,color);return;}
        Model model=model(kind,grade);if(model==null)return;
        matrices.push();matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)-yaw));var entry=matrices.peek();
        boolean preview=(color>>>24)!=255;
        for(var part:model.parts) {
            var layer=RenderLayer.getEntityCutoutNoCull(part.texture);
            var consumer=consumers.getBuffer(layer);var v=part.vertices;
            for(int triangle=0;triangle<v.length;triangle+=24)for(int corner:CORNERS) {
                int i=triangle+corner*8;
                consumer.vertex(entry,v[i],v[i+1],v[i+2]).color(preview?color|0xff000000:color).texture(v[i+3]*part.sx+part.ox,1-(v[i+4]*part.sy+part.oy)).overlay(overlay).light(light).normal(entry,v[i+5],v[i+6],v[i+7]);
            }
        }
        matrices.pop();
    }
}
