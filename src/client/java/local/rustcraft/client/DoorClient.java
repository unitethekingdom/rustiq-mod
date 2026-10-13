package local.rustcraft.client;
import local.rustcraft.*;
import local.rustcraft.door.*;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.*;
import org.lwjgl.glfw.GLFW;
public final class DoorClient {
    public static BuildPiece previewFrame;
    public static DoorState previewDoor;
    public static boolean previewValid;
    private static BuildPiece pending;
    private static int heldTicks;
    private static BuildPiece timedPiece;private static int timedAction,timedTicks,timedSlot;private static net.minecraft.item.ItemStack timedHand;
    public static void timed(BuildPiece p,int action){
        var c=MinecraftClient.getInstance();if(c.player==null||!ClientPlayNetworking.canSend(local.rustcraft.raid.PickupPayload.ID))return;
        timedPiece=p;timedAction=action;timedTicks=local.rustcraft.raid.DeployablePickup.HOLD_TICKS+2;timedSlot=c.player.getInventory().selectedSlot;timedHand=c.player.getMainHandStack();
        ClientPlayNetworking.send(new local.rustcraft.raid.PickupPayload(p.id,local.rustcraft.raid.PickupPayload.DOOR,local.rustcraft.raid.PickupPayload.BEGIN));
    }
    public static boolean openHeld(MinecraftClient c){
        if(c.player==null||c.world==null||c.currentScreen!=null||RaidClient.holding(c)||DeploymentClient.holding(c)||c.player.getMainHandStack().isOf(Doors.KEY_LOCK)||c.player.getMainHandStack().isOf(Doors.CODE_LOCK))return false;
        var piece=Doors.target(c.world,c.player);if(piece==null||piece.door==null)return false;
        c.setScreen(new DoorMenu(piece,c.player.isCreative()||c.player.getUuid().equals(piece.door.owner),true,GLFW.GLFW_MOUSE_BUTTON_RIGHT));return true;
    }
    public static void register() {
        net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Doors.KEY_LOCK,AddonModels::item);
        net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Doors.CODE_LOCK,AddonModels::item);
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            previewFrame=null;previewDoor=null;previewValid=false;
            if(timedPiece!=null){var aimed=c.player==null||c.world==null?null:Doors.target(c.world,c.player);
                if(aimed==null||!aimed.id.equals(timedPiece.id)||c.player.getInventory().selectedSlot!=timedSlot||c.player.getMainHandStack()!=timedHand){timedPiece=null;}
                else if(--timedTicks<=0){send(timedPiece,timedAction,"");timedPiece=null;}
            }
            if(c.player==null||c.world==null||c.currentScreen!=null)return;
            previewDoor=Doors.preview(c.player.getMainHandStack(),c.player);if(previewDoor==null)return;
            previewFrame=Doors.target(c.world,c.player);if(previewFrame==null)return;
            previewValid=Doors.rejection(c.world,c.player,previewFrame,previewDoor)==null;
        });
        WorldRenderEvents.AFTER_ENTITIES.register(context->{
            if(previewFrame==null||previewDoor==null)return;var matrices=context.matrixStack();var consumers=context.consumers();if(matrices==null||consumers==null)return;
            var camera=context.camera().getPos();matrices.push();matrices.translate(previewFrame.pose.x()-camera.x,previewFrame.pose.y()-camera.y,previewFrame.pose.z()-camera.z);
            if(previewFrame.door==null)AddonModels.door(previewFrame,previewDoor,matrices,consumers,LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,previewValid?0x7700ff88:0x77ff3344);matrices.pop();
            for(int i=0;i<(previewDoor.doubleDoor?2:1);i++){
                var pose=previewDoor.leaf(previewFrame.pose,i);matrices.push();matrices.translate(pose.x()-camera.x,pose.y()-camera.y,pose.z()-camera.z);matrices.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Y.rotationDegrees((float)-pose.yaw()));
                WorldRenderer.drawBox(matrices,consumers.getBuffer(RenderLayer.getLines()),-previewDoor.leafWidth()/2,0,-.07,previewDoor.leafWidth()/2,previewDoor.height(),.07,previewValid?0:1,previewValid?1:.12f,.18f,1);matrices.pop();
            }
        });
    }
    public static void send(BuildPiece p,int action,String code){if(ClientPlayNetworking.canSend(DoorPayload.ID))ClientPlayNetworking.send(new DoorPayload(p.id,action,code));}
}
