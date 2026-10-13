package local.rustcraft.client;
import java.util.*;
import local.rustcraft.Rustcraft;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;
/** Donor entity lighting: skinned normals, engine directional light and world lightmap. */
public abstract class ItemLighting extends RenderLayer {
    private static net.minecraft.client.gl.ShaderProgram shader;
    private static final Map<Identifier,RenderLayer> layers=new HashMap<>();
    private ItemLighting(){super("rust_item",VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,VertexFormat.DrawMode.QUADS,1536,true,false,()->{},()->{});}
    public static void register(){CoreShaderRegistrationCallback.EVENT.register(ctx->ctx.register(Rustcraft.id("rust_item"),VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,s->shader=s));}
    public static RenderLayer layer(Identifier tex){return layers.computeIfAbsent(tex,t->RenderLayer.of("rust_item",VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL,VertexFormat.DrawMode.QUADS,1536,true,false,MultiPhaseParameters.builder().program(new RenderPhase.ShaderProgram(()->shader)).texture(new RenderPhase.Texture(t,false,false)).transparency(NO_TRANSPARENCY).cull(DISABLE_CULLING).lightmap(ENABLE_LIGHTMAP).overlay(ENABLE_OVERLAY_COLOR).build(false)));}
}
