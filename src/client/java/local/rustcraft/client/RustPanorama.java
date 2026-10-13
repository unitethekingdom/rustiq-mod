package local.rustcraft.client;

import com.google.gson.JsonParser;
import java.util.concurrent.*;
import local.rustcraft.Rustcraft;
import local.rustcraft.mixin.RustNativeImageAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.*;
import net.minecraft.util.Identifier;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.*;

/** Two small CPU frames and one reusable GPU texture, independent of video duration. */
public final class RustPanorama implements AutoCloseable {
    private static final ExecutorService DECODER=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"Rust menu video");t.setDaemon(true);return t;});
    private static final Identifier TEXTURE=Rustcraft.id("dynamic/menu_video");
    private NativeImageBackedTexture texture;
    private final long started=System.nanoTime();
    private int frames=717,fps=15,current=-1;
    private volatile NativeImage ready;
    private volatile int readyFrame=-1;
    private volatile boolean closed,loading;
    public RustPanorama(){
        var c=MinecraftClient.getInstance();
        try(var reader=c.getResourceManager().getResource(Rustcraft.id("menu/outpost.json")).orElseThrow().getReader()){
            var meta=JsonParser.parseReader(reader).getAsJsonObject();frames=meta.get("frames").getAsInt();fps=meta.get("fps").getAsInt();
        }catch(Exception e){org.slf4j.LoggerFactory.getLogger("Rustcraft").warn("Rust menu metadata unavailable",e);}
    }
    public int currentFrame(){return current;}
    private void request(int frame){
        if(loading||closed)return;loading=true;var resources=MinecraftClient.getInstance().getResourceManager();
        DECODER.execute(()->{
            NativeImage image=null;
            try(var stream=resources.getResource(Rustcraft.id(String.format(java.util.Locale.ROOT,"menu/outpost/%04d.jpg",frame+1))).orElseThrow().getInputStream();var stack=MemoryStack.stackPush()){
                byte[] bytes=stream.readAllBytes();var encoded=MemoryUtil.memAlloc(bytes.length);encoded.put(bytes).flip();
                try{
                    var x=stack.mallocInt(1);var y=stack.mallocInt(1);var channels=stack.mallocInt(1);
                    var decoded=STBImage.stbi_load_from_memory(encoded,x,y,channels,4);
                    if(decoded==null)throw new java.io.IOException(STBImage.stbi_failure_reason());
                    try{image=new NativeImage(NativeImage.Format.RGBA,x.get(0),y.get(0),false);MemoryUtil.memCopy(MemoryUtil.memAddress(decoded),((RustNativeImageAccessor)(Object)image).rustcraft$pixels(),(long)x.get(0)*y.get(0)*4);}
                    finally{STBImage.stbi_image_free(decoded);}
                }finally{MemoryUtil.memFree(encoded);}
                synchronized(this){if(closed)image.close();else{if(ready!=null)ready.close();ready=image;readyFrame=frame;}}
            }catch(Exception e){if(image!=null)image.close();org.slf4j.LoggerFactory.getLogger("Rustcraft").warn("Rust menu frame unavailable",e);closed=true;}
            finally{loading=false;}
        });
    }
    public void render(DrawContext ctx,int width,int height){
        synchronized(this){if(ready!=null){if(texture==null){texture=new NativeImageBackedTexture(ready);MinecraftClient.getInstance().getTextureManager().registerTexture(TEXTURE,texture);texture.setFilter(true,false);}else{texture.setImage(ready);texture.upload();}ready=null;current=readyFrame;}}
        int next=(int)((System.nanoTime()-started)/1e9*fps)%frames;if(texture==null||next!=current)request(next);
        if(texture==null){ctx.fill(0,0,width,height,0xff272a24);return;}
        // Cover, rather than stretch: the original panorama retains its aspect ratio.
        float ratio=960f/540;int drawWidth=Math.max(width,Math.round(height*ratio)),drawHeight=Math.max(height,Math.round(width/ratio));
        ctx.drawTexture(TEXTURE,(width-drawWidth)/2,(height-drawHeight)/2,0,0,drawWidth,drawHeight,drawWidth,drawHeight);
    }
    @Override public synchronized void close(){closed=true;if(ready!=null){ready.close();ready=null;}if(texture!=null){MinecraftClient.getInstance().getTextureManager().destroyTexture(TEXTURE);texture=null;}}
}
