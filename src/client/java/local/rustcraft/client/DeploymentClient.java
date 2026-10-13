package local.rustcraft.client;
import local.rustcraft.door.*;
import local.rustcraft.raid.*;
import net.minecraft.client.MinecraftClient;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import java.util.UUID;

public final class DeploymentClient {
    private static long last=-1;
    public static boolean holding(MinecraftClient c){return c.player!=null&&(c.player.getMainHandStack().isOf(Raids.CUPBOARD)||Storage.item(c.player.getMainHandStack())||Furnaces.kind(c.player.getMainHandStack())!=null||Doors.preview(c.player.getMainHandStack(),c.player)!=null||c.player.getMainHandStack().isOf(Doors.KEY_LOCK)||c.player.getMainHandStack().isOf(Doors.CODE_LOCK));}
    public static boolean snapping(MinecraftClient c){return net.minecraft.client.gui.screen.Screen.hasShiftDown()||c.options.sprintKey.isPressed();}
    public static void press(){var c=MinecraftClient.getInstance();if(c.world==null||last==c.world.getTime())return;last=c.world.getTime();
        if(Furnaces.kind(c.player.getMainHandStack())!=null){if(ClientPlayNetworking.canSend(DeployablePayload.ID))ClientPlayNetworking.send(new DeployablePayload(snapping(c)));}
        else if(c.player.getMainHandStack().isOf(Raids.CUPBOARD))RaidClient.send(RaidPayload.PLACE_CUPBOARD,snapping(c)?1:0);
        else if(Storage.item(c.player.getMainHandStack()))RaidClient.send(RaidPayload.PLACE_STORAGE,snapping(c)?1:0);
        else if(ClientPlayNetworking.canSend(DoorPayload.ID))ClientPlayNetworking.send(new DoorPayload(new UUID(0,0),c.player.getMainHandStack().isOf(Doors.KEY_LOCK)||c.player.getMainHandStack().isOf(Doors.CODE_LOCK)?DoorPayload.INSTALL_LOCK:DoorPayload.PLACE,""));
    }
    public static boolean buildingTarget(MinecraftClient c){return c.player!=null&&c.world!=null&&c.crosshairTarget instanceof net.minecraft.util.hit.BlockHitResult hit&&local.rustcraft.Construction.pick(c.world,hit.getBlockPos(),hit.getPos())!=null;}
}
