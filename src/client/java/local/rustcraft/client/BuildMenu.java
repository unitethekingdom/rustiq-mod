package local.rustcraft.client;

import local.rustcraft.build.PieceKind;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public final class BuildMenu extends Screen {
    public BuildMenu() { super(Text.literal("Строительство")); }
    @Override protected void init() {
        var kinds=PieceKind.values();
        for(int i=0;i<kinds.length;i++) {
            var kind=kinds[i]; double angle=-Math.PI/2+i*Math.PI*2/kinds.length;
            int x=width/2+(int)(Math.cos(angle)*155)-75, y=height/2+(int)(Math.sin(angle)*100)-12;
            addDrawableChild(ButtonWidget.builder(Text.literal(kind.label),button -> { RustcraftClient.kind=kind; RustcraftClient.sendSelection(); close(); }).dimensions(x,y,150,24).build());
        }
    }
    @Override public void render(DrawContext ctx,int mouseX,int mouseY,float delta) {
        ctx.fill(0,0,width,height,0xbb111820);
        ctx.drawCenteredTextWithShadow(textRenderer,"СТРОИТЕЛЬСТВО",width/2,height/2-20,0xffeeeeee);
        ctx.drawCenteredTextWithShadow(textRenderer,"Ветки · " + RustcraftClient.kind.woodCost + " дерева",width/2,height/2,0xffe2c08c);
        ctx.drawCenteredTextWithShadow(textRenderer,"R — поворот · G — материал",width/2,height/2+20,0xffaaaaaa);
        super.render(ctx,mouseX,mouseY,delta);
    }
    @Override public boolean shouldPause() { return false; }
}
