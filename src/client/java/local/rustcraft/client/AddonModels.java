package local.rustcraft.client;
import com.google.gson.*;
import java.util.*;
import local.rustcraft.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import local.rustcraft.door.DoorState;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.model.json.ModelTransformationMode;
public final class AddonModels {
    private static final Set<UUID> verifiedLocks=new HashSet<>();
    private static final Map<String,RustModels.Model> cache=new HashMap<>();
    private static JsonObject materials,deployableMaterials;
    private static final int[] CORNERS={0,1,2,2};
    private static final Map<String,Double> mounts=new HashMap<>();
    public static void clear(){cache.clear();mounts.clear();materials=null;deployableMaterials=null;}
    public static RustModels.Model model(String key){return cache.computeIfAbsent(key,k->{try{
        var rm=MinecraftClient.getInstance().getResourceManager();JsonObject root,mats;
        try(var r=rm.getResource(Rustcraft.id("rust/addons/"+k+".json")).orElseThrow().getReader()){root=JsonParser.parseReader(r).getAsJsonObject();}
        if(materials==null)try(var r=rm.getResource(Rustcraft.id("rust/weapon-materials.json")).orElseThrow().getReader()){materials=JsonParser.parseReader(r).getAsJsonObject();}mats=materials;
        if(k.equals("furnace")||k.equals("furnace_large")||k.equals("wood_ladder")){if(deployableMaterials==null)try(var r=rm.getResource(Rustcraft.id("rust/deployable-materials.json")).orElseThrow().getReader()){deployableMaterials=JsonParser.parseReader(r).getAsJsonObject();}mats=deployableMaterials;}
        var parts=new ArrayList<RustModels.Part>();for(var pv:root.getAsJsonArray("parts")) {
            var p=pv.getAsJsonObject();var mat=mats.getAsJsonObject(p.get("material").getAsString());JsonObject tex=null;
            for(var t:mat.getAsJsonArray("textures")){var ref=t.getAsJsonObject();if(ref.get("property").getAsString().equals("_MainTex")||ref.get("property").getAsString().equals("_BaseColorMap"))tex=ref;}
            if(tex==null)throw new IllegalStateException("No albedo "+key);var vs=p.getAsJsonArray("vertices");float[] v=new float[vs.size()*8];for(int i=0;i<vs.size();i++)for(int j=0;j<8;j++)v[i*8+j]=vs.get(i).getAsJsonArray().get(j).getAsFloat();
            int tint=0xffffffff;if(mat.has("tint")){var rgba=mat.getAsJsonArray("tint");tint=0;for(int channel:new int[]{3,0,1,2})tint=tint<<8|Math.clamp(Math.round(rgba.get(channel).getAsFloat()*255),0,255);}
            parts.add(new RustModels.Part(Identifier.of(p.has("texture")?p.get("texture").getAsString():tex.get("texture").getAsString()),v,tex.getAsJsonArray("scale").get(0).getAsFloat(),tex.getAsJsonArray("scale").get(1).getAsFloat(),tex.getAsJsonArray("offset").get(0).getAsFloat(),tex.getAsJsonArray("offset").get(1).getAsFloat(),tint));
        }return new RustModels.Model(parts);
    }catch(Exception e){throw new IllegalStateException("Original addon unavailable: "+key,e);}});}
    public static void draw(String key,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        draw(key,matrices,consumers,light,overlay,0xffffffff);
    }
    public static void draw(String key,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay,int color){
        matrices.push();if(key.equals("sleeping_bag"))matrices.scale(local.rustcraft.survival.Survival.BAG_SCALE,local.rustcraft.survival.Survival.BAG_SCALE,local.rustcraft.survival.Survival.BAG_SCALE);
        var entry=matrices.peek();for(var part:model(key).parts()){int tinted=0;for(int shift:new int[]{24,16,8,0})tinted|=((color>>>shift&255)*(part.tint()>>>shift&255)/255)<<shift;var c=consumers.getBuffer((color>>>24)==255?RenderLayer.getEntityCutoutNoCull(part.texture()):RenderLayer.getEntityTranslucent(part.texture()));var v=part.vertices();for(int triangle=0;triangle<v.length;triangle+=24)for(int corner:CORNERS){int i=triangle+corner*8;c.vertex(entry,v[i],v[i+1],v[i+2]).color(tinted).texture(v[i+3]*part.sx()+part.ox(),1-(v[i+4]*part.sy()+part.oy())).overlay(overlay).light(light).normal(entry,v[i+5],v[i+6],v[i+7]);}}matrices.pop();
    }
    /** Intersect the authored leaf at the mounting point, rather than using handle bounds. */
    public static double lockMount(String leaf,String lock,int side,double x,double y,float scale){
        return mounts.computeIfAbsent(leaf+":"+lock+":"+side+":"+x+":"+y+":"+scale,k->{
            double surface=side>0?Double.NEGATIVE_INFINITY:Double.POSITIVE_INFINITY;
            for(var part:model(leaf).parts()){var v=part.vertices();for(int t=0;t<v.length;t+=24){
                double ax=v[t],ay=v[t+1],bx=v[t+8],by=v[t+9],cx=v[t+16],cy=v[t+17];
                double den=(by-cy)*(ax-cx)+(cx-bx)*(ay-cy);if(Math.abs(den)<1e-9)continue;
                double a=((by-cy)*(x-cx)+(cx-bx)*(y-cy))/den,b=((cy-ay)*(x-cx)+(ax-cx)*(y-cy))/den,c=1-a-b;
                if(a<-.0001||b<-.0001||c<-.0001)continue;double z=a*v[t+2]+b*v[t+10]+c*v[t+18];surface=side>0?Math.max(surface,z):Math.min(surface,z);
            }}
            if(!Double.isFinite(surface))throw new IllegalStateException("Lock socket misses native leaf "+leaf);
            double back=Double.POSITIVE_INFINITY;for(var part:model(lock).parts()){var v=part.vertices();for(int i=2;i<v.length;i+=8)back=Math.min(back,v[i]);}
            return surface-side*back*scale;
        });
    }
    public static double[] lockSocket(DoorState d){
        // Authored pads below the handles, expressed in the native 1 x 2 leaf.
        if(d.doubleDoor)return new double[]{.38,d.material==DoorState.Material.METAL?.76:.78};
        return new double[]{.35,switch(d.material){case WOOD->.88;case METAL->.90;case ARMORED->.86;}};
    }
    public static void door(BuildPiece piece,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        door(piece,piece.door,matrices,consumers,light,overlay,0xffffffff);
    }
    public static void door(BuildPiece piece,DoorState d,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay,int color){
        if(d==null)return;
        // Collision changes immediately; visuals interpolate from the previous angle.
        double elapsed=MinecraftClient.getInstance().world.getTime()-d.changedAt;float blend=(float)Math.clamp(elapsed/6,0,1);float angle=d.open?90*blend:90*(1-blend);
        String material=d.material.name().toLowerCase(Locale.ROOT);
        matrices.push();matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)-piece.pose.yaw()));
        if(d.doubleDoor)draw("double_frame_"+material,matrices,consumers,light,overlay,color);
        for(int index=0;index<(d.doubleDoor?2:1);index++){
            double sign=index==0?1:-1;matrices.push();matrices.translate(-sign*d.width()/2,0,0);matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees((float)(-sign*angle)));matrices.translate(sign*d.leafWidth()/2,0,0);
            String leaf=(d.doubleDoor?"double_door_":"door_")+material+(d.doubleDoor?index==0?"_l":"_r":"");
            double renderWidth=d.leafWidth()+(d.doubleDoor?.012:0);
            matrices.translate(0,d.bottom(),0);matrices.push();matrices.scale((float)renderWidth,(float)(d.height()/2),1);draw(leaf,matrices,consumers,light,overlay,color);matrices.pop();
            if(index==0&&d.lock!=DoorState.Lock.NONE){
                if(Boolean.getBoolean("rustcraft.smoke")&&verifiedLocks.add(d.id))org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_LOCK_RENDER: {} at {} {} {}",d.lock,piece.pose.x(),piece.pose.y(),piece.pose.z());
                String lock=d.lock==DoorState.Lock.KEY?"key_lock":"code_lock";float scale=d.lock==DoorState.Lock.CODE?1.35f:1;
                var socket=lockSocket(d);double x=socket[0]*renderWidth;
                for(int side:new int[]{1,-1}){
                    double z=lockMount(leaf,lock,side,socket[0],socket[1],scale);
                    matrices.push();matrices.translate(x,d.height()*socket[1]/2,z+side*.002);if(side<0)matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180));matrices.scale(scale,scale,scale);draw(lock,matrices,consumers,light,overlay,color);matrices.pop();
                }
            }
            matrices.pop();
        }
        matrices.pop();
    }
    public static void item(ItemStack stack,ModelTransformationMode mode,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        String key=stack.isOf(local.rustcraft.door.Doors.KEY_LOCK)?"key_lock":"code_lock";
        matrices.push();matrices.translate(.5,.5,.5);float scale=mode==ModelTransformationMode.GUI?3:2;matrices.scale(scale,scale,scale);draw(key,matrices,consumers,light,overlay);matrices.pop();
    }
}
