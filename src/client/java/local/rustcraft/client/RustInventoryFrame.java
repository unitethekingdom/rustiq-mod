package local.rustcraft.client;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.util.Identifier;
import org.joml.Vector3f;
import org.joml.Quaternionf;
/** Shared character, equipment and player-inventory frame for every Rust container. */
final class RustInventoryFrame {
    static final int WIDTH=720,HEIGHT=400;
    private final OtherClientPlayerEntity steve;
    RustInventoryFrame(){var c=MinecraftClient.getInstance();steve=new OtherClientPlayerEntity(c.world,new GameProfile(new UUID(0,0),"Steve")){
        @Override public SkinTextures getSkinTextures(){return new SkinTextures(Identifier.ofVanilla("textures/entity/player/wide/steve.png"),null,null,null,SkinTextures.Model.WIDE,true);}
    };}
    void draw(DrawContext ctx,int x,int y,float rotation,int row){
        RustIcons.label(ctx,"ИНВЕНТАРЬ",x+209,y+156,180,RustUi.WHITE);RustIcons.label(ctx,"ЭКИПИРОВКА",x+14,y+278,180,RustUi.WHITE);
        var player=MinecraftClient.getInstance().player;for(var slot:new net.minecraft.entity.EquipmentSlot[]{net.minecraft.entity.EquipmentSlot.HEAD,net.minecraft.entity.EquipmentSlot.CHEST,net.minecraft.entity.EquipmentSlot.LEGS,net.minecraft.entity.EquipmentSlot.FEET})steve.equipStack(slot,player.getEquippedStack(slot));
        steve.bodyYaw=rotation;steve.setYaw(rotation);steve.headYaw=rotation;
        InventoryScreen.drawEntity(ctx,x+84f,y+266f,96,new Vector3f(),new Quaternionf().rotationZ((float)Math.PI),null,steve);
        String[] icons={"health","clothing","water","food","authorize"};for(int i=0;i<icons.length;i++){RustUi.label(ctx,"0%",x+147,y+199+i*15,RustUi.GRAY);RustUi.icon(ctx,icons[i],x+178,y+198+i*15,10);}
    }
}
