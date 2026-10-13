package local.rustcraft.mixin;

import java.io.*;
import java.util.function.IntSupplier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.SplashOverlay;
import net.minecraft.client.texture.*;
import net.minecraft.client.resource.metadata.TextureResourceMetadata;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Changes drawing only: resource completion, exception reporting and fades remain intact. */
@Mixin(SplashOverlay.class)
public abstract class RustiqSplashMixin {
    @Shadow @Final @Mutable private static IntSupplier BRAND_ARGB;
    @Shadow private float progress;
    @Unique private static final Identifier RUSTIQ=Identifier.of("rustcraft","textures/ui/rustiq_wordmark.png");
    @Inject(method="<clinit>",at=@At("TAIL"))
    private static void rustiq$color(CallbackInfo ci){BRAND_ARGB=()->0xff232b25;}
    @Inject(method="init",at=@At("TAIL"))
    private static void rustiq$texture(MinecraftClient c,CallbackInfo ci){
        // Startup precedes resource-pack application. Read the bundled wordmark directly.
        c.getTextureManager().registerTexture(RUSTIQ,new ResourceTexture(RUSTIQ){
            @Override protected TextureData loadTextureData(ResourceManager resources){try(var stream=MinecraftClient.class.getResourceAsStream("/assets/rustcraft/textures/ui/rustiq_wordmark.png")){if(stream==null)throw new FileNotFoundException(RUSTIQ.toString());return new TextureData(new TextureResourceMetadata(true,true),NativeImage.read(stream));}catch(IOException e){return new TextureData(e);}}
        });
    }
    @Redirect(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIIIFFIIII)V"))
    private void rustiq$logo(DrawContext ctx,Identifier logo,int x,int y,int w,int h,float u,float v,int rw,int rh,int tw,int th){
        if(u<0){int width=Math.min(400,Math.round(ctx.getScaledWindowWidth()*.4f)),height=Math.round(width*182f/523);com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();ctx.drawTexture(RUSTIQ,(ctx.getScaledWindowWidth()-width)/2,(ctx.getScaledWindowHeight()-height)/2,0,0,width,height,width,height);}
    }
    @Inject(method="renderProgressBar",at=@At("HEAD"),cancellable=true)
    private void rustiq$progress(DrawContext ctx,int x,int y,int right,int bottom,float opacity,CallbackInfo ci){int alpha=Math.clamp(Math.round(opacity*255),0,255)<<24;ctx.fill(x,y+3,right,bottom-3,alpha|0x4c5548);ctx.fill(x,y+3,x+Math.round((right-x)*progress),bottom-3,alpha|0x8ca747);ci.cancel();}
    @Inject(method="render",at=@At("TAIL"))
    private void rustiq$qa(DrawContext ctx,int mx,int my,float delta,CallbackInfo ci){if(Boolean.getBoolean("rustcraft.menu0815Smoke"))local.rustcraft.client.Menu0815ClientQA.splashFrame(ctx);}
}
