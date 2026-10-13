package local.rustcraft.client;

import local.rustcraft.*;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import java.util.UUID;

public final class ClientActions {
    public static boolean tool(MinecraftClient c) { return c.player!=null&&(c.player.getMainHandStack().isOf(Rustcraft.PLAN)||c.player.getMainHandStack().isOf(Rustcraft.HAMMER)); }
    public static void open(boolean held) {
        var c=MinecraftClient.getInstance();if(c.player==null||c.currentScreen!=null)return;
        if(c.player.getMainHandStack().isOf(Rustcraft.HAMMER)) {
            var piece=Construction.hammerTarget(c.world,c.player);if(piece!=null)c.setScreen(new RadialMenu(piece,held));
        } else if(c.player.getMainHandStack().isOf(Rustcraft.PLAN))c.setScreen(new RadialMenu(null,held));
    }
    public static void send(int action,int grade,UUID target) {
        var c=MinecraftClient.getInstance();
        if(c.player!=null&&ClientPlayNetworking.canSend(ActionPayload.ID)){
            // A wheel click can occur in the same tick as a hotbar switch. Deliver the
            // selected slot first so the server validates the actual tool in that slot.
            c.getNetworkHandler().sendPacket(new net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket(c.player.getInventory().selectedSlot));
            ClientPlayNetworking.send(new ActionPayload(action,grade,target));
            if(action==ActionPayload.BUILD||action==ActionPayload.REPAIR)ToolClient.play("fire");
        }
    }
    public static void primary() {
        var c=MinecraftClient.getInstance();if(c.player==null||!c.player.getMainHandStack().isOf(Rustcraft.PLAN)&&!ToolClient.ready())return;
        if(c.player.getMainHandStack().isOf(Rustcraft.PLAN)) { RustcraftClient.sendSelection();send(ActionPayload.BUILD,0,new UUID(0,0)); }
        else if(c.crosshairTarget instanceof net.minecraft.util.hit.EntityHitResult hit&&hit.getEntity() instanceof local.rustcraft.raid.RaidEntity e&&e.kind()==local.rustcraft.raid.RaidKind.BARRICADE){SurvivalClient.send(local.rustcraft.survival.SurvivalAction.REPAIR,e.getUuid());ToolClient.play("fire");}
        else {var p=Construction.hammerTarget(c.world,c.player);if(p!=null)send(ActionPayload.REPAIR,p.grade.ordinal(),p.id);}
    }
}
