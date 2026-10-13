package local.rustcraft.client;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.weapon.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.joml.Matrix4f;
import org.joml.Matrix3f;
import org.joml.Vector3f;
import org.joml.Quaternionf;

/** Skinning with source bone weights, bind poses and sampled Unity animation curves. */
public final class WeaponModels {
    private record Node(int parent,String name,Vector3f t,Quaternionf q,Vector3f s){}
    private record Track(int bone,String property,float[] values){}
    private record Clip(float duration,float fps,List<Track> tracks){}
    private record Part(String name,Identifier texture,float sx,float sy,float ox,float oy,float[] vertices,float[] weights,int[] indices,int[] triangles,int[] bones,Matrix4f[] binds){}
    private record Model(List<Node> nodes,List<Part> parts,Map<String,Clip> clips){}
    private static final Map<String,Model> cache=new HashMap<>();private static JsonObject materials;
    public static int coldLoads;public static long maxDrawNanos;
    private static final Map<Part,float[]> posedBuffers=new IdentityHashMap<>();
    private static final int[] CORNERS={0,1,2,2};
    private static final float PLANNER_HAND_SPREAD=.045f;
    public static void clear(){cache.clear();posedBuffers.clear();materials=null;}
    private static JsonObject json(net.minecraft.resource.ResourceManager manager,String path)throws IOException{try(var reader=manager.getResource(Rustcraft.id(path)).orElseThrow(()->new FileNotFoundException(path)).getReader()){return JsonParser.parseReader(reader).getAsJsonObject();}}
    private static int length(JsonArray a){int n=0;for(var v:a)n+=v.isJsonArray()?v.getAsJsonArray().size():1;return n;}
    private static float[] floats(JsonArray a){float[] out=new float[length(a)];int i=0;for(var v:a)if(v.isJsonArray())for(var n:v.getAsJsonArray())out[i++]=n.getAsFloat();else out[i++]=v.getAsFloat();return out;}
    private static int[] ints(JsonArray a){int[] out=new int[length(a)];int i=0;for(var v:a)if(v.isJsonArray())for(var n:v.getAsJsonArray())out[i++]=n.getAsInt();else out[i++]=v.getAsInt();return out;}
    private static Vector3f vector(JsonArray a){float[] f=floats(a);return new Vector3f(f[0],f[1],f[2]);}
    public static void load(WeaponType type){model(type.id);}
    private static Model model(String type){
        if(cache.containsKey(type))return cache.get(type);
        coldLoads++;try{if(materials==null)materials=json(MinecraftClient.getInstance().getResourceManager(),"rust/weapon-materials.json");var value=read(type,materials,MinecraftClient.getInstance().getResourceManager());cache.put(type,value);return value;}catch(IOException e){throw new IllegalStateException(e);}
    }
    static Object prepare(net.minecraft.resource.ResourceManager manager){
        try{var mats=json(manager,"rust/weapon-materials.json");var models=new HashMap<String,Model>();for(var id:manager.findResources("rust/weapons",p->p.getPath().endsWith(".json")).keySet()){String key=id.getPath().substring("rust/weapons/".length()).replace(".json","");models.put(key,read(key,mats,manager));}return models;}catch(IOException e){throw new IllegalStateException(e);}
    }
    @SuppressWarnings("unchecked") static void install(Object data){var prepared=(Map<String,Model>)data;cache.clear();posedBuffers.clear();cache.putAll(prepared);var textures=new HashSet<Identifier>();for(var model:cache.values())for(var part:model.parts)textures.add(part.texture);var manager=MinecraftClient.getInstance().getTextureManager();for(var texture:textures)if(manager.getTexture(texture)==null)manager.registerTexture(texture,new net.minecraft.client.texture.ResourceTexture(texture));}
    private static Model read(String type,JsonObject materials,net.minecraft.resource.ResourceManager manager){
        try{
            var root=json(manager,"rust/weapons/"+type+".json");var nodes=new ArrayList<Node>();var parts=new ArrayList<Part>();var clips=new HashMap<String,Clip>();
            for(var value:root.getAsJsonArray("nodes")){var n=value.getAsJsonObject();float[] q=floats(n.getAsJsonArray("q"));nodes.add(new Node(n.get("parent").getAsInt(),n.get("name").getAsString(),vector(n.getAsJsonArray("t")),new Quaternionf(q[0],q[1],q[2],q[3]).normalize(),vector(n.getAsJsonArray("s"))));}
            for(var value:root.getAsJsonArray("parts")){
                var p=value.getAsJsonObject();var mat=materials.getAsJsonObject(p.get("material").getAsString());JsonObject tex=null;for(var tv:mat.getAsJsonArray("textures")){var ref=tv.getAsJsonObject();if((ref.get("property").getAsString().equals("_MainTex")||ref.get("property").getAsString().equals("_BaseColorMap")))tex=ref;}
                if(tex==null||!tex.has("texture"))throw new IOException("Source albedo "+p.get("material"));float[] scale=floats(tex.getAsJsonArray("scale")),offset=floats(tex.getAsJsonArray("offset"));var palette=p.getAsJsonArray("palette");int[] bones=new int[palette.size()];Matrix4f[] binds=new Matrix4f[palette.size()];
                for(int i=0;i<bones.length;i++){var b=palette.get(i).getAsJsonObject();bones[i]=b.get("bone").getAsInt();binds[i]=new Matrix4f().set(floats(b.getAsJsonArray("bind")));}
                parts.add(new Part(p.get("name").getAsString(),Identifier.of(tex.get("texture").getAsString()),scale[0],scale[1],offset[0],offset[1],floats(p.getAsJsonArray("vertices")),floats(p.getAsJsonArray("weights")),ints(p.getAsJsonArray("boneIndices")),ints(p.getAsJsonArray("triangles")),bones,binds));
            }
            for(var entry:root.getAsJsonObject("animations").entrySet()){var c=entry.getValue().getAsJsonObject();var tracks=new ArrayList<Track>();for(var tv:c.getAsJsonArray("tracks")){var t=tv.getAsJsonObject();tracks.add(new Track(t.get("bone").getAsInt(),t.get("property").getAsString(),floats(t.getAsJsonArray("values"))));}clips.put(entry.getKey(),new Clip(c.get("duration").getAsFloat(),c.get("fps").getAsFloat(),tracks));}
            return new Model(nodes,parts,clips);
        }catch(Exception ex){throw new IllegalStateException("Original weapon unavailable: "+type,ex);}
    }
    private static void apply(Clip clip,double time,Vector3f[] t,Quaternionf[] q,Vector3f[] s,float weight){
        float frame=(float)Math.max(0,Math.min(time,clip.duration)*clip.fps);
        for(var track:clip.tracks){int size=track.property.equals("q")?4:3,count=track.values.length/size,lo=Math.min((int)frame,count-1),hi=Math.min(lo+1,count-1);float mix=count==1?0:frame-(int)frame;float[] a=new float[size];for(int i=0;i<size;i++)a[i]=track.values[lo*size+i]+(track.values[hi*size+i]-track.values[lo*size+i])*mix;
            if(size==4){var start=new Quaternionf(track.values[lo*size],track.values[lo*size+1],track.values[lo*size+2],track.values[lo*size+3]).normalize();var end=new Quaternionf(track.values[hi*size],track.values[hi*size+1],track.values[hi*size+2],track.values[hi*size+3]).normalize();q[track.bone].slerp(start.slerp(end,mix),weight);}else(track.property.equals("t")?t[track.bone]:s[track.bone]).lerp(new Vector3f(a),weight);
        }
    }
    private static Matrix4f[] pose(Model m,ItemStack stack,boolean animated,float aim){
        int count=m.nodes.size();Vector3f[] t=new Vector3f[count],s=new Vector3f[count];Quaternionf[] q=new Quaternionf[count];Matrix4f[] world=new Matrix4f[count];
        for(int i=0;i<count;i++){var n=m.nodes.get(i);t[i]=new Vector3f(n.t);s[i]=new Vector3f(n.s);q[i]=new Quaternionf(n.q);}
        double now=WeaponClient.now(),rate=AnimationPace.rate(key(stack));var client=MinecraftClient.getInstance();boolean active=animated&&client.player!=null&&stack.getItem()==client.player.getMainHandStack().getItem();String idleName=animated&&local.rustcraft.mining.Mining.lit(stack)?"lit_idle":animated&&Weapons.type(stack)==WeaponType.CROSSBOW&&Weapons.rounds(stack)==0?"empty_idle":"idle";var idle=m.clips.getOrDefault(idleName,m.clips.get("idle"));if(idle!=null)apply(idle,idle.duration>0?(now*rate)%idle.duration:0,t,q,s,1);if(aim>0&&m.clips.containsKey("ads"))apply(m.clips.get("ads"),stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)?0:m.clips.get("ads").duration,t,q,s,aim);
        boolean launcher=animated&&RaidClient.holding(client);boolean tool=animated&&client.player!=null&&Weapons.type(client.player.getMainHandStack())==null&&!launcher;boolean medical=animated&&MedicalClient.holding(client);String event=medical?MedicalClient.animation:launcher?RaidClient.animation:tool?ToolClient.animation:WeaponClient.animation;double start=medical?MedicalClient.start:launcher?RaidClient.animationStart:tool?ToolClient.start:WeaponClient.animationStart;
        if(active&&Weapons.type(stack)==WeaponType.BOW&&WeaponClient.drawing){double age=(now-WeaponClient.drawStart)*rate;var draw=m.clips.get("draw");if(age<draw.duration)apply(draw,age,t,q,s,1);else {var held=m.clips.get("drawn");apply(held,(age-draw.duration)%held.duration,t,q,s,1);}event="idle";}
        if(active&&!event.equals("idle")){var c=m.clips.get(event);if(c==null&&event.equals("fire_ads"))c=m.clips.get("fire");if(c==null&&event.equals("fire2"))c=m.clips.get("fire");if(c==null&&medical&&event.equals("heal_wounded"))c=m.clips.get("heal_other");double time=AnimationPace.clipTime(key(stack),event,now-start);if(medical&&event.startsWith("heal")&&c!=null&&MedicalClient.duration>0)time*=c.duration/(MedicalClient.duration*rate);if(c!=null&&time<c.duration){float blend=(float)Math.min(1,(c.duration-time)/.12);apply(c,time,t,q,s,blend);}}
        boolean planner=m.nodes.getFirst().name.equals("v_building_planner");
        for(int i=0;i<count;i++){
            var n=m.nodes.get(i);var local=new Matrix4f().translationRotateScale(t[i],q[i],s[i]);world[i]=n.parent<0?local:new Matrix4f(world[n.parent]).mul(local);
            // Shift each complete arm toward its paper roll, retaining the finger pose
            // and letting descendants inherit the offset without tearing the wrist.
            if(planner){
                if(n.name.equals("l_clavicle"))world[i].translateLocal(-PLANNER_HAND_SPREAD,0,0);
                else if(n.name.equals("r_clavicle"))world[i].translateLocal(PLANNER_HAND_SPREAD,0,0);
            }
        }
        return world;
    }
    static float plannerSpan(){
        var stack=MinecraftClient.getInstance().player.getMainHandStack();var m=model("building_plan");var world=pose(m,stack,true,0);var root=new Matrix4f(socket(m,world,"weapon_root")).invert();var part=m.parts.stream().filter(p->p.name.equals("v_Blueprint")).findFirst().orElseThrow();
        var lo=new Vector3f(Float.MAX_VALUE);var hi=new Vector3f(-Float.MAX_VALUE);var v=new Vector3f();var sum=new Vector3f();
        var skin=new Matrix4f[part.bones.length];for(int i=0;i<skin.length;i++)skin[i]=new Matrix4f(root).mul(world[part.bones[i]]).mul(part.binds[i]);
        for(int i=0;i<part.vertices.length/8;i++){sum.zero();for(int k=0;k<4;k++){float w=part.weights[i*4+k];if(w<=0)continue;v.set(part.vertices[i*8],part.vertices[i*8+1],part.vertices[i*8+2]);skin[part.indices[i*4+k]].transformPosition(v);sum.fma(w,v);}lo.min(sum);hi.max(sum);}return hi.sub(lo).length()*.55f*1.953603f;
    }
    public static String key(ItemStack stack){var type=Weapons.type(stack);return local.rustcraft.medical.Medical.key(stack)!=null?local.rustcraft.medical.Medical.key(stack):type!=null?type.id:local.rustcraft.mining.Mining.type(stack)!=null?local.rustcraft.mining.Mining.type(stack).id:stack.isOf(local.rustcraft.raid.RustResources.BEANCAN)?"beancan":stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)?"rocket_launcher":stack.isOf(Rustcraft.PLAN)?"building_plan":stack.isOf(Rustcraft.HAMMER)?"hammer":null;}
    private static Matrix4f socket(Model m,Matrix4f[] posed,String name){for(int i=0;i<m.nodes.size();i++)if(m.nodes.get(i).name.equals(name))return posed[i];throw new IllegalStateException("Missing native socket "+name);}
    private static Matrix4f crossbowArrow(Model m,Matrix4f[] posed){
        // Centre the shaft on the receiver, rather than the yawed insertion socket.
        // Recess the nock four centimetres into the rail.
        return new Matrix4f(socket(m,posed,"crossbow_grip")).translate(0,.0247f,.0081f);
    }
    public static boolean crossbowArrowVisible(ItemStack stack){
        if(WeaponClient.reloading)return (WeaponClient.now()-WeaponClient.animationStart)*AnimationPace.WEAPON>=2.45;
        return Weapons.rounds(stack)>0&&!WeaponClient.firingCrossbow();
    }
    private static void alignedView(WeaponType type,ItemStack stack,float aim,Model m,Matrix4f[] posed,MatrixStack matrices){
        // Reference points are taken from the authored, posed sight/arrow line.
        // Transform the whole viewmodel so hands retain their native weapon grip.
        Vector3f hip,eye,direction;
        if(type==WeaponType.BOW){hip=new Vector3f(-.02f,-.06f,-.12f);eye=new Vector3f(.073f,.025f,.08f);direction=new Vector3f(.079f,-.106f,.444f);}
        else if(type==WeaponType.CROSSBOW){hip=new Vector3f(-.08f,1.49f,-.24f);eye=new Vector3f(.179f,1.44f,-.16f);direction=new Vector3f(.0007f,.0035f,.7406f);}
        else {hip=new Vector3f(-.14f,1.55f,0);eye=new Vector3f(.0324f,1.4359f,-.05f);direction=new Vector3f(-.0002f,.0041f,.503f);}
        var rotation=new Quaternionf().rotationTo(direction.normalize(),new Vector3f(0,0,1));
        if(type==WeaponType.BOW&&WeaponClient.drawing&&(WeaponClient.now()-WeaponClient.drawStart)*AnimationPace.WEAPON>=m.clips.get("draw").duration){
            var socket=socket(m,posed,"bow_arrow");var axis=socket.getUnnormalizedRotation(new Quaternionf()).normalize().transform(new Vector3f(0,0,1));
            var tip=socket.transformPosition(new Vector3f(-.0002792f,.001615f,.5048447f));
            // Keep the shaft directly below its tip, with the drawing hand behind
            // the camera, as in the native first-person bow view.
            eye.x=tip.x-axis.x*(tip.z-eye.z)/axis.z;
            rotation=new Quaternionf().rotationTo(tip.sub(eye).normalize(),new Vector3f(0,0,1));
        }else if(type==WeaponType.CROSSBOW){
            // Keep the camera independent of the disappearing fired arrow and
            // animated receiver. The authored fire/reload rig moves in view.
            var reference=pose(m,stack,false,0);
            for(int i=0;i<m.nodes.size();i++)if(m.nodes.get(i).name.equals("crossbow_grip")){
                var socket=reference[i];var q=socket.getUnnormalizedRotation(new Quaternionf()).normalize();
                var arrow=crossbowArrow(m,reference);var origin=arrow.getTranslation(new Vector3f());
                eye=q.transform(new Vector3f(0,.0594f,-.237f)).add(origin);
                var tipRotation=arrow.getUnnormalizedRotation(new Quaternionf()).normalize();
                var tip=tipRotation.transform(new Vector3f(-.0002792f,.001615f,.5048447f)).add(origin);
                var inverse=new Quaternionf(q).conjugate();var localDirection=inverse.transform(tip.sub(eye)).normalize();
                rotation=new Quaternionf().rotationTo(localDirection,new Vector3f(0,0,1)).mul(inverse);break;
            }
        }
        var camera=hip.lerp(eye,aim);
        matrices.scale(1,1,-1);matrices.multiply(new Quaternionf().slerp(rotation,aim));matrices.translate(-camera.x,-camera.y,-camera.z);
    }
    private static void loadedArrow(Model m,Matrix4f[] posed,String socket,ItemStack stack,MatrixStack matrices,VertexConsumerProvider consumers,int light){
        for(int i=0;i<m.nodes.size();i++)if(m.nodes.get(i).name.equals(socket)){
            boolean crossbow=socket.equals("crossbow_arrow");var transform=crossbow?crossbowArrow(m,posed):posed[i];
            if(crossbow&&WeaponClient.reloading&&(WeaponClient.now()-WeaponClient.animationStart)*AnimationPace.WEAPON<3.25)transform=posed[i];
            var position=transform.getTranslation(new Vector3f());var rotation=transform.getUnnormalizedRotation(new Quaternionf()).normalize();
            matrices.push();matrices.translate(position.x,position.y,position.z);matrices.multiply(rotation);
            var ammo=AmmoType.selected(stack);
            if(ammo==AmmoType.WOODEN_ARROW||ammo==AmmoType.HV_ARROW)AddonModels.draw(socket.equals("bow_arrow")?"equipped_arrow_nofletching":"equipped_wooden_arrow",matrices,consumers,light,OverlayTexture.DEFAULT_UV);
            else {matrices.translate(0,0,.2524);matrices.scale(.5048f,.5048f,.5048f);AddonModels.draw("projectile_"+ammo.id,matrices,consumers,light,OverlayTexture.DEFAULT_UV);}
            matrices.pop();return;
        }
    }
    public static void firstPerson(ItemStack stack,float delta,MatrixStack matrices,VertexConsumerProvider consumers,int light){
        long renderStart=System.nanoTime();
        var type=Weapons.type(stack);boolean launcher=stack.isOf(local.rustcraft.raid.Raids.LAUNCHER);var m=model(key(stack));float aim=launcher?RaidClient.aim(delta):type==null?0:WeaponClient.aim(delta);
        // Unity's viewmodel ADS clips keep the weapon root still; the camera socket
        // supplies the alignment. Centre the authored front/rear iron-sight line.
        double sightX=type==WeaponType.AK?.0313:type==WeaponType.SAR?.0564:type==WeaponType.THOMPSON?.04:type==WeaponType.REVOLVER?.0733:type==WeaponType.NAILGUN?.097:.13;
        boolean high=type==WeaponType.AK||type==WeaponType.SAR||type==WeaponType.THOMPSON||type==WeaponType.CROSSBOW;double base=high?1.5:0,sightY=type==WeaponType.AK?1.453:type==WeaponType.SAR?1.470:type==WeaponType.THOMPSON?1.442:type==WeaponType.CROSSBOW?1.437:type==WeaponType.REVOLVER?-.0044:0;
        var posed=pose(m,stack,true,aim);matrices.push();matrices.translate(0,0,launcher||stack.isOf(Rustcraft.PLAN)?0:type==WeaponType.BOW||type==WeaponType.CROSSBOW?.105:type==WeaponType.THOMPSON?.055:type==WeaponType.REVOLVER?-.015:type!=null?.035:.15);var tool=local.rustcraft.mining.Mining.type(stack);boolean aligned=type==WeaponType.BOW||type==WeaponType.CROSSBOW||type==WeaponType.THOMPSON;
        if(launcher||stack.isOf(Rustcraft.PLAN)){DonorViewMotion.apply(key(stack),aim,matrices,delta);DonorViewPlacement.apply(key(stack),aim,matrices);}else if(aligned)alignedView(type,stack,aim,m,posed,matrices);else {
            if(stack.isOf(Rustcraft.PLAN)){matrices.translate(0,-.18,-.52);matrices.scale(.85f,.85f,.85f);}else if(launcher)matrices.translate(.12*(1-aim)-.0264*aim,-.15*(1-aim)-.0726*aim,-.35+.02*aim);else if(type==null){matrices.translate(0,stack.isOf(local.rustcraft.raid.RustResources.BEANCAN)?-.02:stack.isOf(local.rustcraft.medical.Medical.BANDAGE)?-1.39:local.rustcraft.mining.Mining.type(stack)==local.rustcraft.mining.ToolType.SALVAGED_ICEPICK?-1.5:local.rustcraft.mining.Mining.lit(stack)?-.22:-.02,stack.isOf(local.rustcraft.raid.RustResources.BEANCAN)?-.23:-.16);}else matrices.translate((type==WeaponType.REVOLVER?.10:.14)*(1-aim)-sightX*aim,-(base+.05)*(1-aim)-sightY*aim,.065*aim);matrices.scale(1,1,-1);
        }
        draw(m,posed,matrices,consumers,light,OverlayTexture.DEFAULT_UV,true);
        if(type==WeaponType.BOW&&WeaponClient.drawing)loadedArrow(m,posed,"bow_arrow",stack,matrices,consumers,light);
        if(type==WeaponType.CROSSBOW&&crossbowArrowVisible(stack))loadedArrow(m,posed,"crossbow_arrow",stack,matrices,consumers,light);
        matrices.pop();maxDrawNanos=Math.max(maxDrawNanos,System.nanoTime()-renderStart);
    }
    private static void draw(Model m,Matrix4f[] world,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay,boolean arms){
        var entry=matrices.peek();
        Vector3f source=new Vector3f(),p=new Vector3f(),n=new Vector3f(),sum=new Vector3f(),normal=new Vector3f();
        var client=MinecraftClient.getInstance();var held=client.player==null?ItemStack.EMPTY:client.player.getMainHandStack();var heldType=Weapons.type(held);boolean extendProximal=arms&&(local.rustcraft.mining.Mining.type(held)!=null||heldType!=null&&heldType.ordinal()>=2);
        Vector3f flame=null;boolean torch=arms&&m.nodes.getFirst().name.equals("v_torch")&&local.rustcraft.mining.Mining.lit(held);
        for(var part:m.parts){if(arms&&held.isOf(local.rustcraft.raid.Raids.LAUNCHER)&&part.name.equals("rocket_mesh")&&local.rustcraft.raid.Raids.rounds(held)==0&&!RaidClient.reloading)continue;if(arms&&heldType==WeaponType.NAILGUN&&part.name.startsWith("Ammo_Bolt_")&&!WeaponClient.reloading&&Integer.parseInt(part.name.substring(10))>Weapons.rounds(held))continue;if(!arms&&part.name.startsWith("rust_arms"))continue;Matrix4f[] skin=new Matrix4f[part.bones.length];Matrix4f paper=part.name.equals("v_Blueprint")?new Matrix4f(socket(m,world,"weapon_root")).scale(.55f).translate(0,.032312f,-.014619f).rotateY((float)Math.PI).scale(1.953603f).mul(new Matrix4f(socket(m,world,"weapon_root")).invert()):null;Matrix3f[] normals=new Matrix3f[skin.length];for(int i=0;i<skin.length;i++){skin[i]=new Matrix4f(world[part.bones[i]]).mul(part.binds[i]);if(paper!=null)skin[i]=new Matrix4f(paper).mul(skin[i]);normals[i]=skin[i].normal(new Matrix3f());}
            // Resize the completely skinned planner in weapon-root space so every native fold
            // and roll follows its original bone, while preserving the accepted 55% paper.
            float paperScale=1;
            int count=part.vertices.length/8;float[] posed=posedBuffers.computeIfAbsent(part,p0->new float[p0.vertices.length/8*6]);for(int v=0;v<count;v++){int index=v*8;sum.zero();normal.zero();for(int k=0;k<4;k++){float w=part.weights[v*4+k];if(w<=0)continue;int bone=part.indices[v*4+k];source.set(part.vertices[index]*paperScale,part.vertices[index+1]*paperScale,part.vertices[index+2]*paperScale);skin[bone].transformPosition(source,p);sum.fma(w,p);source.set(part.vertices[index+5],part.vertices[index+6],part.vertices[index+7]);normals[bone].transform(source,n);normal.fma(w,n);}
                // Native arm meshes terminate at the upper arm. Keep that boundary
                // behind the view camera when a new weapon uses a farther camera socket.
                if(extendProximal&&part.name.startsWith("rust_arms")){float proximal=0;for(int k=0;k<4;k++){String bone=m.nodes.get(part.bones[part.indices[v*4+k]]).name;if(bone.endsWith("upperarm")||bone.endsWith("clavicle"))proximal+=part.weights[v*4+k];}sum.z-=.65f*proximal;sum.y-=.35f*proximal;}
                if(torch&&!part.name.startsWith("rust_arms")&&(flame==null||sum.y>flame.y))flame=new Vector3f(sum);normal.normalize();posed[v*6]=sum.x;posed[v*6+1]=sum.y;posed[v*6+2]=sum.z;posed[v*6+3]=normal.x;posed[v*6+4]=normal.y;posed[v*6+5]=normal.z;}
            var consumer=consumers.getBuffer(ItemLighting.layer(part.texture));for(int triangle=0;triangle<part.triangles.length;triangle+=3){
                for(int corner:CORNERS){int v=part.triangles[triangle+corner],i=v*6,j=v*8;consumer.vertex(entry,posed[i],posed[i+1],posed[i+2]).color(1f,part.name.startsWith("rust_arms")?.88f:1f,part.name.startsWith("rust_arms")?.78f:1f,part.name.startsWith("rust_arms")?.04f:part.name.toLowerCase().contains("stock")?.08f:.55f).texture(part.vertices[j+3]*part.sx+part.ox,1-(part.vertices[j+4]*part.sy+part.oy)).overlay(overlay).light(light).normal(entry,posed[i+3],posed[i+4],posed[i+5]);}}
        }
        if(flame!=null){int frame=(int)(WeaponClient.now()*24)%72;float u=(frame%12)/12f,v=(frame/12)/6f;float w=.065f,h=.24f;var consumer=consumers.getBuffer(RenderLayer.getEyes(Rustcraft.id("textures/fx/flame_torch.png")));for(float[] c:new float[][]{{-w,0,u,v+1f/6},{w,0,u+1f/12,v+1f/6},{w,h,u+1f/12,v},{-w,h,u,v}})consumer.vertex(entry,flame.x+c[0],flame.y+c[1]-.025f,flame.z-.02f).color(1f,1f,1f,1f).texture(c[2],c[3]).overlay(overlay).light(LightmapTextureManager.MAX_LIGHT_COORDINATE).normal(entry,0,0,-1);}
    }
    public static void item(ItemStack stack,ModelTransformationMode mode,MatrixStack matrices,VertexConsumerProvider consumers,int light,int overlay){
        var type=key(stack);if(mode==ModelTransformationMode.GUI||mode==ModelTransformationMode.GROUND||mode==ModelTransformationMode.FIXED){
            var consumer=consumers.getBuffer(RenderLayer.getEntityCutoutNoCull(Rustcraft.id("textures/item/"+(type.equals("beancan")?"beancan_component":type)+".png")));var entry=matrices.peek();float[][] corners={{0,0,0,1},{1,0,1,1},{1,1,1,0},{0,1,0,0}};for(var v:corners)consumer.vertex(entry,v[0],v[1],.05f).color(0xffffffff).texture(v[2],v[3]).overlay(overlay).light(light).normal(entry,0,0,1);
        }else if(mode==ModelTransformationMode.THIRD_PERSON_RIGHT_HAND||mode==ModelTransformationMode.THIRD_PERSON_LEFT_HAND){
            if(stack.isOf(local.rustcraft.raid.RustResources.BEANCAN)){matrices.push();matrices.translate(.5,.35,.5);AddonModels.draw("beancan",matrices,consumers,light,overlay);matrices.pop();return;}
            if(stack.isOf(Rustcraft.PLAN)){matrices.push();matrices.translate(.5,.5,.5);matrices.scale(.4f,.4f,.4f);var m=model(type);draw(m,pose(m,stack,false,0),matrices,consumers,light,overlay,false);matrices.pop();return;}
            matrices.push();matrices.translate(.5,.5,.5);matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(Weapons.type(stack)!=null||stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)?180:90));
            // LivingEntityRenderer reverses model X/Y; restore Rust's authored up axis.
            if(Weapons.type(stack)!=null||stack.isOf(local.rustcraft.raid.Raids.LAUNCHER))matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(180));
            if(type.equals("sar"))matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(-90));
            if(type.equals("thompson")){matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(90));matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(90));}
            if(type.equals("crossbow")){matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees(-90));matrices.scale(.55f,.55f,.55f);}
            if((local.rustcraft.mining.Mining.type(stack)!=null&&!type.equals("rock"))||stack.isOf(Rustcraft.HAMMER)){matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_X.rotationDegrees(-40));matrices.scale(1.4f,1.4f,1.4f);}
            if(type.equals("salvaged_axe")||type.equals("salvaged_icepick")||type.equals("rust_torch"))matrices.translate(0,-.14,0);
            AddonModels.draw("held_"+type,matrices,consumers,light,overlay);matrices.pop();
        }else{matrices.push();boolean high=stack.isOf(local.rustcraft.raid.Raids.LAUNCHER)||Weapons.type(stack)==WeaponType.AK||Weapons.type(stack)==WeaponType.SAR||Weapons.type(stack)==WeaponType.THOMPSON||Weapons.type(stack)==WeaponType.CROSSBOW||local.rustcraft.mining.Mining.type(stack)==local.rustcraft.mining.ToolType.SALVAGED_ICEPICK;matrices.translate(.25,high?-.85:.35,.2);matrices.scale(.65f,.65f,-.65f);var m=model(type);draw(m,pose(m,stack,false,0),matrices,consumers,light,overlay,false);matrices.pop();}
    }
}
