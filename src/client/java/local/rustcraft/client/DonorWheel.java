package local.rustcraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.*;
import net.minecraft.util.Identifier;

/** VADYM/Rust pie geometry, colours, opening and selection interpolation adapted to 1.21.1. */
public final class DonorWheel {
    public record Option(String title,String icon,String description,boolean enabled){}
    private final long opened=System.nanoTime();private long frame=opened;private float shownAngle;private int oldSelected=-1;
    public static void restoreCursor(){org.lwjgl.glfw.GLFW.glfwSetInputMode(MinecraftClient.getInstance().getWindow().getHandle(),org.lwjgl.glfw.GLFW.GLFW_CURSOR,org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL);}
    public static float radius(int height){return height*250f/720f;}
    public void render(DrawContext ctx,int width,int height,int mouseX,int mouseY,List<Option> options,int selected,String caption){
        var client=MinecraftClient.getInstance();org.lwjgl.glfw.GLFW.glfwSetInputMode(client.getWindow().getHandle(),org.lwjgl.glfw.GLFW.GLFW_CURSOR,org.lwjgl.glfw.GLFW.GLFW_CURSOR_HIDDEN);long now=System.nanoTime();float dt=Math.min(.1f,(now-frame)/1e9f);frame=now;float pop=Math.min(1,.85f+(now-opened)/1e9f*2.5f),r=radius(height)*pop,cx=width/2f,cy=height/2f-5;
        ctx.draw();RenderSystem.enableBlend();RenderSystem.defaultBlendFunc();RenderSystem.disableCull();RenderSystem.setShader(GameRenderer::getPositionColorProgram);var b=Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLES,VertexFormats.POSITION_COLOR);var m=ctx.getMatrices().peek().getPositionMatrix();int n=options.size();float seg=(float)(Math.PI*2/n);
        RadialMenu.arc(b,m,cx,cy,0,r*.33f,0,(float)(Math.PI*2),0x802b2924);
        for(int i=0;i<n;i++){float a=-((float)Math.PI)/2+i*seg;RadialMenu.arc(b,m,cx,cy,r*.637f,r*.973f,a-seg/2,a+seg/2,options.get(i).enabled?0xe6f7ebe1:0xb7cec4bc);}
        if(selected>=0){float target=selected*seg;if(oldSelected<0)shownAngle=target;float diff=(float)Math.IEEEremainder(target-shownAngle,Math.PI*2);shownAngle+=diff*Math.min(1,dt*18);float a=-((float)Math.PI)/2+shownAngle;RadialMenu.arc(b,m,cx,cy,r*.654f,r,a-seg/2,a+seg/2,0xffcd412b);}
        RadialMenu.arc(b,m,cx,cy,0,r*.46f,0,(float)(Math.PI*2),0x64ffffff);BufferRenderer.drawWithGlobalProgram(b.end());RenderSystem.enableCull();RenderSystem.disableBlend();oldSelected=selected;
        int icon=Math.max(10,Math.round(.607f*(.973f-.637f)*r));float mid=(.973f+.637f)/2*r;
        for(int i=0;i<n;i++){double a=-Math.PI/2+i*seg;var o=options.get(i);icon(ctx,o.icon,(int)(cx+Math.cos(a)*mid)-icon/2,(int)(cy+Math.sin(a)*mid)-icon/2,icon,!o.enabled?.322f:i==selected?.969f:.213f);}
        if(selected>=0){var o=options.get(selected);int size=Math.max(15,Math.round(r*.176f));icon(ctx,o.icon,(int)cx-size/2,(int)(cy-r*.30f),size,.804f);int wrap=Math.max(44,(int)(r*.82));var title=client.textRenderer.wrapLines(net.minecraft.text.Text.literal(o.title),wrap);int y=(int)(cy-r*.04f);for(var line:title){ctx.drawCenteredTextWithShadow(client.textRenderer,line,(int)cx,y,0xfff7ebe1);y+=10;}for(var line:client.textRenderer.wrapLines(net.minecraft.text.Text.literal(o.description),wrap)){ctx.drawCenteredTextWithShadow(client.textRenderer,line,(int)cx,y,0xffd0c2b2);y+=9;}}
        else ctx.drawCenteredTextWithShadow(client.textRenderer,caption,(int)cx,(int)(cy+r+9),0xfff7ebe1);
        float dx=mouseX-cx,dy=mouseY-cy,len=(float)Math.hypot(dx,dy),limit=r*.8f;if(len>limit){dx*=limit/len;dy*=limit/len;}int x=(int)(cx+dx),y=(int)(cy+dy);ctx.fill(x-3,y-3,x+4,y+4,0x596fe559);ctx.fill(x-1,y-1,x+2,y+2,0xff73e659);
    }
    private static void icon(DrawContext ctx,String name,int x,int y,int size,float shade){ctx.draw();RenderSystem.setShaderColor(shade,shade,shade,1);var manager=MinecraftClient.getInstance().getResourceManager();var texture=Identifier.of("rustcraft",name.startsWith("item:")?"textures/item/"+name.substring(5)+".png":"textures/ui/"+name+".png");if(manager.getResource(texture).isPresent())ctx.drawTexture(texture,x,y,size,size,0,0,256,256,256,256);else RustIcons.draw(ctx,name,x,y,size);ctx.draw();RenderSystem.setShaderColor(1,1,1,1);}
}
