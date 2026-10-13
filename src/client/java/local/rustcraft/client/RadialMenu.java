package local.rustcraft.client;

import com.mojang.blaze3d.systems.RenderSystem;
import local.rustcraft.*;
import local.rustcraft.build.*;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.*;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;
import java.util.*;

/** Hold RMB, steer into a sector and choose with LMB; release/Escape cancels. */
public final class RadialMenu extends Screen {
    private record Entry(String title,String icon,String detail,int action,int value,boolean enabled) {}
    private final BuildPiece piece;
    private final boolean held;
    private final List<Entry> entries=new ArrayList<>();
    private int selected=-1;
    private int sounded=-1;
    private float radius;
    private boolean committed;private final DonorWheel wheel=new DonorWheel();
    public RadialMenu(BuildPiece piece,boolean held) { super(Text.literal(piece==null?"Строительство":"Молоток"));this.piece=piece;this.held=held; }
    @Override protected void init() {
        RustUiAudio.play("open");
        radius=DonorWheel.radius(height);entries.clear();
        if(piece==null)for(var kind:new PieceKind[]{PieceKind.FOUNDATION,PieceKind.TRIANGLE_FOUNDATION,PieceKind.FOUNDATION_STEPS,PieceKind.STAIRS_L,PieceKind.STAIRS_U,PieceKind.FLOOR,PieceKind.TRIANGLE_FLOOR,PieceKind.WALL,PieceKind.DOORWAY,PieceKind.WINDOW,PieceKind.WALL_FRAME,PieceKind.HALF_WALL,PieceKind.LOW_WALL,PieceKind.FLOOR_FRAME,PieceKind.TRIANGLE_FLOOR_FRAME,PieceKind.ROOF,PieceKind.TRIANGLE_ROOF})entries.add(new Entry(kind.label,kind.id,kind.woodCost+" дерева",ActionPayload.BUILD,kind.ordinal(),true));
        else {
            for(var grade:new Grade[]{Grade.WOOD,Grade.STONE,Grade.METAL,Grade.ARMORED}) {
                int cost=Construction.upgradeCost(piece,grade);
                boolean allowed=grade.ordinal()>piece.grade.ordinal()&&Construction.canAfford(client.player,Construction.material(grade),cost);
                entries.add(new Entry(grade.label,switch(grade) { case WOOD -> "level_wood";case STONE -> "level_stone";case METAL -> "level_metal";default -> "level_armored"; },cost+" · "+grade.label,ActionPayload.UPGRADE,grade.ordinal(),allowed));
            }
            entries.add(new Entry("Повернуть","rotate","Поменять сторону детали",ActionPayload.ROTATE,0,local.rustcraft.donor.building.BuildingDefs.piece(local.rustcraft.donor.building.DonorConstruction.index(piece.kind)).canRotate));
            entries.add(new Entry("Снести","demolish","Удалить эту деталь и её зависимые опоры",ActionPayload.DEMOLISH,0,true));
            entries.add(new Entry("Починить","repair","10 материала · +50 прочности",ActionPayload.REPAIR,0,piece.health<piece.grade.maxHealth));
        }
        GLFW.glfwSetCursorPos(client.getWindow().getHandle(),client.getWindow().getWidth()/2.0,(height/2.0-5)*client.getWindow().getScaleFactor());
    }
    private void hover(double x,double y) {
        double dx=x-width/2.0,dy=y-(height/2.0-5);
        if(Math.hypot(dx,dy)<radius*.1) { selected=-1;return; }
        double angle=Math.atan2(dy,dx)+Math.PI/2+Math.PI/entries.size();
        selected=Math.floorMod((int)Math.floor(angle/(Math.PI*2)*entries.size()),entries.size());
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta){
        hover(mouseX,mouseY);if(selected!=sounded){sounded=selected;if(selected>=0)RustUiAudio.play("hover");}
        wheel.render(ctx,width,height,mouseX,mouseY,entries.stream().map(e->new DonorWheel.Option(e.title,e.icon,e.detail,e.enabled)).toList(),selected,"ВЫБЕРИ ДЕТАЛЬ");
    }
    static void arc(BufferBuilder b,org.joml.Matrix4f m,float x,float y,float inner,float outer,float start,float end,int color) {
        int steps=Math.max(3,(int)((end-start)*30));
        for(int i=0;i<steps;i++) {
            double a=start+(end-start)*i/steps,z=start+(end-start)*(i+1)/steps;
            float ax=x+(float)Math.cos(a)*outer,ay=y+(float)Math.sin(a)*outer,bx=x+(float)Math.cos(z)*outer,by=y+(float)Math.sin(z)*outer;
            float cx=x+(float)Math.cos(a)*inner,cy=y+(float)Math.sin(a)*inner,dx=x+(float)Math.cos(z)*inner,dy=y+(float)Math.sin(z)*inner;
            b.vertex(m,ax,ay,0).color(color);b.vertex(m,bx,by,0).color(color);b.vertex(m,cx,cy,0).color(color);
            b.vertex(m,cx,cy,0).color(color);b.vertex(m,bx,by,0).color(color);b.vertex(m,dx,dy,0).color(color);
        }
    }
    private void icon(DrawContext ctx,String name,int x,int y,int size,float shade) {
        ctx.draw();RenderSystem.setShaderColor(shade,shade,shade,1);
        ctx.drawTexture(Identifier.of("rustcraft","textures/ui/"+name+".png"),x,y,size,size,0,0,256,256,256,256);
        ctx.draw();RenderSystem.setShaderColor(1,1,1,1);
    }
    private void commit(double x,double y) {
        if(committed)return;committed=true;
        hover(x,y);
        var chosen=selected<0?null:entries.get(selected);close();if(chosen==null||!chosen.enabled)return;
        RustUiAudio.play("select");
        if(piece==null) { RustcraftClient.kind=PieceKind.values()[chosen.value];RustcraftClient.sendSelection(); }
        else ClientActions.send(chosen.action,chosen.value,piece.id);
    }
    void qaClick(int action,int grade){for(int i=0;i<entries.size();i++)if(entries.get(i).action==action&&entries.get(i).value==grade){double a=-Math.PI/2+i*Math.PI*2/entries.size();mouseClicked(width/2d+Math.cos(a)*radius*.74,height/2d-5+Math.sin(a)*radius*.74,0);return;}throw new IllegalStateException("Missing hammer action "+action);}
    @Override public void tick() { if(held&&GLFW.glfwGetMouseButton(client.getWindow().getHandle(),GLFW.GLFW_MOUSE_BUTTON_RIGHT)==GLFW.GLFW_RELEASE){double scale=client.getWindow().getScaleFactor();close();} }
    @Override public boolean mouseReleased(double x,double y,int button) { if(held&&button==1) { close();return true; }return super.mouseReleased(x,y,button); }
    @Override public boolean mouseClicked(double x,double y,int button) { if(button==0) { commit(x,y);return true; }return super.mouseClicked(x,y,button); }
    @Override public boolean keyPressed(int key,int scan,int modifiers){if(piece==null&&key==GLFW.GLFW_KEY_R){RustcraftClient.rotation=(RustcraftClient.rotation+1)%4;RustcraftClient.sendSelection();RustUiAudio.play("select");return true;}return super.keyPressed(key,scan,modifiers);}
    @Override public void close() { super.close();if(client!=null) { client.options.useKey.setPressed(false);client.options.attackKey.setPressed(false); } }
    @Override public boolean shouldPause() { return false; }
    @Override public void removed(){DonorWheel.restoreCursor();RustUiAudio.play("close");}
}
