package local.rustcraft.client;

import local.rustcraft.*;
import local.rustcraft.door.*;
import local.rustcraft.raid.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.hit.EntityHitResult;
import org.lwjgl.glfw.GLFW;

/** Held E picks up directly with a hammer; other hands open the context wheel. */
public final class RustInteraction {
    public static KeyBinding action;
    private static BuildPiece pendingDoor;
    private static int pendingEntity=-1,ticks;
    private static boolean pendingHammer;
    private static final int PICKUP_TICKS=DeployablePickup.HOLD_TICKS+2;
    public static boolean pickingUp(){var c=MinecraftClient.getInstance();return pendingHammer&&ticks>0&&(pendingDoor!=null||pendingEntity>=0&&c.world!=null&&c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&DeployablePickup.eligible(e.kind()));}
    public static float pickupProgress(float delta){return pickingUp()?Math.clamp((ticks+delta)/PICKUP_TICKS,0,1):0;}
    public static void register(){
        action=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.door",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_E,"category.rustcraft"));
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(c.player==null||c.world==null||c.currentScreen!=null){reset();while(action.wasPressed()){}return;}
            if(action.wasPressed()){
                reset();ticks=0;pendingHammer=DeployablePickup.holding(c.player);if(GroundLootClient.take())return;
                if(TeamClient.invite())return;
                if(c.crosshairTarget instanceof EntityHitResult hit){
                    if(hit.getEntity() instanceof net.minecraft.entity.player.PlayerEntity p&&local.rustcraft.combat.Combat.down(p))return;
                    if(hit.getEntity() instanceof local.rustcraft.weapon.RustProjectileEntity arrow&&arrow.stuck()){c.interactionManager.interactEntity(c.player,arrow,net.minecraft.util.Hand.MAIN_HAND);return;}
                    if(hit.getEntity() instanceof RaidEntity e&&(DeployablePickup.eligible(e.kind())||e.kind()==RaidKind.CUPBOARD||e.kind()==RaidKind.SLEEPING_BAG||e.kind().storage()||e.kind().wick()&&e.dud()))pendingEntity=e.getId();
                }
                if(pendingEntity<0){var p=Doors.target(c.world,c.player);if(p!=null&&p.door!=null)pendingDoor=p;}
                if(DeployablePickup.holding(c.player)){
                    if(pendingEntity>=0&&c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&DeployablePickup.eligible(e.kind()))PickupMenu.send(e,PickupPayload.BEGIN);
                    else if(pendingDoor!=null&&net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.canSend(PickupPayload.ID))net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new PickupPayload(pendingDoor.id,PickupPayload.DOOR,PickupPayload.BEGIN));
                }
            }
            while(action.wasPressed()){}
            if(pendingDoor==null&&pendingEntity<0)return;
            // Validate the current simulation ray, as the server does. The previous rendered
            // frame's crosshair can miss briefly when walking or when the item animates.
            if(pendingHammer&&(!DeployablePickup.holding(c.player)||pendingDoor!=null&&(Doors.target(c.world,c.player)==null||!Doors.target(c.world,c.player).id.equals(pendingDoor.id))||pendingEntity>=0&&(!(c.world.getEntityById(pendingEntity) instanceof RaidEntity e)||!Raids.reachable(c.player,e)))){reset();return;}
            if(!action.isPressed()){primary(c);reset();}
            else if(++ticks>=PICKUP_TICKS){
                if(pendingHammer){
                    if(DeployablePickup.holding(c.player)){
                        if(pendingDoor!=null){var d=pendingDoor.door;if(d.lock!=DoorState.Lock.NONE){if(!d.locked)DoorClient.send(pendingDoor,DoorPayload.REMOVE_LOCK,"");else c.player.sendMessage(net.minecraft.text.Text.literal("Сначала отопри замок"),true);}else if(d.open)DoorClient.send(pendingDoor,DoorPayload.PICKUP,"");else c.player.sendMessage(net.minecraft.text.Text.literal("Сначала открой дверь"),true);}
                        else if(c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&DeployablePickup.eligible(e.kind()))PickupMenu.send(e,PickupPayload.FINISH);
                    }
                    action.setPressed(false);
                }
                else if(pendingDoor!=null)c.setScreen(new DoorMenu(pendingDoor,c.player.isCreative()||c.player.getUuid().equals(pendingDoor.door.owner),true,InputUtil.fromTranslationKey(action.getBoundKeyTranslationKey()).getCode()));
                else if(c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&(e.kind()==RaidKind.SLEEPING_BAG||e.kind().storage()))c.setScreen(new PickupMenu(e));
                else if(c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&e.kind()==RaidKind.CUPBOARD)c.setScreen(new CupboardMenu(e,true));
                if(c.currentScreen instanceof PickupMenu||c.currentScreen instanceof DoorMenu||c.currentScreen instanceof CupboardMenu)action.setPressed(true);
                reset();
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((ctx,clock)->{
            var c=MinecraftClient.getInstance();if(c.options.hudHidden||c.currentScreen!=null||!pickingUp())return;
            float progress=pickupProgress(clock.getTickDelta(false));int x=ctx.getScaledWindowWidth()/2,y=ctx.getScaledWindowHeight()/2;
            RustUi.holdProgress(ctx,x-14,y-14,28,progress);
            RustUi.centerFit(ctx,"ПОДНЯТИЕ · "+String.format(java.util.Locale.ROOT,"%.1f",(1-progress)*PICKUP_TICKS/20f)+" с",x,y+20,160,RustUi.WHITE);
        });
    }
    private static void reset(){pendingDoor=null;pendingEntity=-1;ticks=0;pendingHammer=false;}
    private static void primary(MinecraftClient c){
        if(pendingDoor!=null){var d=pendingDoor.door;boolean owner=c.player.isCreative()||c.player.getUuid().equals(d.owner);
            if(d.lock==DoorState.Lock.CODE&&(!d.hasCode||d.locked&&!owner&&!d.authorized.contains(c.player.getUuid())))c.setScreen(new DoorMenu.Pin(pendingDoor,owner?DoorPayload.SET_CODE:DoorPayload.AUTHORIZE));
            else DoorClient.send(pendingDoor,DoorPayload.TOGGLE,"");
        }
        else if(c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&e.kind()==RaidKind.SLEEPING_BAG)c.setScreen(new SurvivalMenu(e));
        else if(c.world.getEntityById(pendingEntity) instanceof RaidEntity e&&e.kind()!=RaidKind.BARRICADE)RaidClient.send(e.kind()==RaidKind.CUPBOARD?RaidPayload.OPEN_CUPBOARD:e.kind().storage()?RaidPayload.OPEN_STORAGE:RaidPayload.RELIGHT,pendingEntity);
    }
}
