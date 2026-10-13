package local.rustcraft.client;
import java.util.*;
import local.rustcraft.*;
import local.rustcraft.build.*;
import local.rustcraft.door.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;
import org.slf4j.LoggerFactory;

/** Actual client item use, wheel clicks, PIN typing, C2S actions and warmed-up raycasts. */
final class DoorClientQA {
    private static BuildPiece frame;
    private static final List<Long> closedRays=new ArrayList<>(),openRays=new ArrayList<>();
    private static final List<Integer> closedFps=new ArrayList<>(),openFps=new ArrayList<>();
    private static void check(boolean ok,String label){if(!ok)throw new IllegalStateException("Rustcraft QA: "+label);}
    private static void shot(MinecraftClient c,String name){ScreenshotRecorder.saveScreenshot(c.runDirectory,"rustcraft-"+name+".png",c.getFramebuffer(),m->{});}
    private static BuildPiece target(MinecraftClient c){var p=Doors.target(c.world,c.player);check(p!=null,"Enclosed frame target");return p;}
    private static void look(MinecraftClient c){var eye=c.player.getEyePos();double dx=66.5-eye.x,dy=2.1-eye.y,dz=4-eye.z;c.player.setYaw((float)Math.toDegrees(Math.atan2(-dx,dz)));c.player.setPitch((float)-Math.toDegrees(Math.atan2(dy,Math.hypot(dx,dz))));}
    private static double[] sector(MinecraftClient c,int i,int count){double r=Math.min(105,c.getWindow().getScaledHeight()/2d-35)*.74,a=-Math.PI/2+i*Math.PI*2/count;return new double[]{c.getWindow().getScaledWidth()/2d+Math.cos(a)*r,c.getWindow().getScaledHeight()/2d-5+Math.sin(a)*r};}
    private static void cursor(MinecraftClient c,int i,int count){var v=sector(c,i,count);double s=c.getWindow().getScaleFactor();GLFW.glfwSetCursorPos(c.getWindow().getHandle(),v[0]*s,v[1]*s);}
    private static void choose(MinecraftClient c,int i,int count){var v=sector(c,i,count);check(c.currentScreen instanceof DoorMenu,"Door wheel present");c.currentScreen.mouseClicked(v[0],v[1],0);}
    static void tick(MinecraftClient c,int tick){
        if(tick<1)return;
        if(tick<430&&c.currentScreen==null)look(c);
        switch(tick){
            case 1 -> c.getServer().execute(()->{var p=c.getServer().getPlayerManager().getPlayer(c.player.getUuid());p.getInventory().setStack(0,new ItemStack(Rustcraft.PLAN));p.getInventory().setStack(4,new ItemStack(Doors.DOUBLE_METAL,8));p.getInventory().setStack(5,new ItemStack(Doors.KEY_LOCK,8));p.getInventory().setStack(6,new ItemStack(Doors.CODE_LOCK,8));p.getInventory().selectedSlot=0;p.getAbilities().flying=false;p.sendAbilitiesUpdate();p.teleport(p.getServerWorld(),66.5,1,6.5,Set.of(),180,10);});
            case 10 -> c.player.getInventory().selectedSlot=0;
            case 20 -> shot(c,"blueprint-size");
            case 30 -> {c.setScreen(new RadialMenu(null,false));cursor(c,8,9);}
            case 40 -> shot(c,"correct-frame-wheel");
            case 45 -> c.setScreen(null);
            case 50 -> c.player.getInventory().selectedSlot=4;
            case 70 -> {check(DoorClient.previewFrame!=null&&DoorClient.previewValid,"Green double-door preview inside room");shot(c,"indoor-green");}
            case 75 -> DeploymentClient.press();
            case 100 -> {frame=target(c);check(frame.door!=null&&frame.door.doubleDoor,"Actual indoor double-door placement");c.player.getInventory().selectedSlot=6;}
            case 110 -> DeploymentClient.press();
            case 130 -> {frame=target(c);check(frame.door.lock==DoorState.Lock.CODE&&frame.door.lockSide==1,"Lock attaches on clicked side");shot(c,"indoor-lock");verifyMounts();}
            case 140 -> {c.setScreen(new DoorMenu(target(c),true));cursor(c,1,4);}
            case 145 -> shot(c,"code-lock-wheel");
            case 150 -> choose(c,1,4);
            case 160 -> {check(c.currentScreen instanceof DoorMenu.Pin,"Wheel opens PIN keypad");var pin=(DoorMenu.Pin)c.currentScreen;pin.charTyped('a',0);for(char ch:"2468".toCharArray())pin.charTyped(ch,0);pin.keyPressed(GLFW.GLFW_KEY_BACKSPACE,0,0);pin.charTyped('8',0);pin.charTyped('9',0);}
            case 165 -> shot(c,"rust-code-keypad");
            case 170 -> c.currentScreen.keyPressed(GLFW.GLFW_KEY_ENTER,0,0);
            case 185 -> {frame=target(c);check(frame.door.hasCode&&frame.door.locked,"PIN confirmed through client screen");c.getServer().execute(()->{var d=Construction.resolve(c.getServer().getOverworld(),frame.link()).door;check(d.accepts("2468")&&!d.accepts("2469"),"Keypad sends exactly four digits and respects backspace");});c.setScreen(new DoorMenu(frame,true));}
            case 190 -> choose(c,2,3);
            case 220 -> {frame=target(c);check(!frame.door.locked,"Wheel unlock packet");c.setScreen(new DoorMenu(frame,true));}
            case 230 -> choose(c,3,4);
            case 250 -> {frame=target(c);check(frame.door.lock==DoorState.Lock.NONE,"Wheel removes unlocked code lock");c.player.getInventory().selectedSlot=5;}
            case 260 -> DeploymentClient.press();
            case 280 -> {frame=target(c);check(frame.door.lock==DoorState.Lock.KEY,"Actual key lock item installation");c.setScreen(new DoorMenu(frame,true));cursor(c,2,3);}
            case 290 -> shot(c,"key-lock-wheel");
            case 300 -> choose(c,2,3);
            case 325 -> {frame=target(c);check(c.player.getInventory().main.stream().anyMatch(s->{if(!s.isOf(Doors.KEY))return false;var n=s.getOrDefault(net.minecraft.component.DataComponentTypes.CUSTOM_DATA,net.minecraft.component.type.NbtComponent.DEFAULT).copyNbt();return n.containsUuid("lock")&&n.getUuid("lock").equals(frame.door.lockId);}),"Wheel creates correctly bound key");}
            case 330 -> DoorClient.send(target(c),DoorPayload.TOGGLE,"");
            case 355 -> {frame=target(c);check(frame.door.open&&!frame.door.hit(frame.pose,new Vec3d(66.5,2,4)),"Both indoor leaves open and free passage");shot(c,"indoor-open-lock");}
            case 365 -> DoorClient.send(target(c),DoorPayload.TOGGLE,"");
            case 390 -> {frame=target(c);check(!frame.door.open,"Indoor leaves close");c.player.getInventory().selectedSlot=8;LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOOR_UI_QA_OK: real inside-room placement, side-mounted lock, code and key wheels, masked 4-digit keypad, backspace, submit, unlock/remove/create-key C2S actions, open/close");}
            case 430 -> DoorClient.send(frame,DoorPayload.TOGGLE,"");
            case 480 -> {
                check(Construction.resolve(c.world,frame.link()).door.open,"Open FPS fixture");Collections.sort(closedRays);Collections.sort(openRays);
                LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_DOOR_CLIENT_PERF_QA_OK: median closed/open raycast {} / {} ns, FPS closed {}..{}, open {}..{} ({} cap)",closedRays.get(closedRays.size()/2),openRays.get(openRays.size()/2),Collections.min(closedFps),Collections.max(closedFps),Collections.min(openFps),Collections.max(openFps),c.options.getMaxFps().getValue());c.scheduleStop();
            }
        }
        if(tick>=400&&tick<420||tick>=450&&tick<475){var samples=tick<430?closedRays:openRays;var fps=tick<430?closedFps:openFps;for(int i=0;i<20;i++){long start=System.nanoTime();c.player.raycast(5,1,false);samples.add(System.nanoTime()-start);}fps.add(c.getCurrentFps());}
    }
    private static void verifyMounts(){
        for(String grade:List.of("wood","metal","armored"))for(boolean doubled:new boolean[]{false,true})for(String lock:List.of("key_lock","code_lock"))for(int side:new int[]{-1,1}){
            var d=new local.rustcraft.door.DoorState();d.doubleDoor=doubled;d.material=local.rustcraft.door.DoorState.Material.valueOf(grade.toUpperCase(java.util.Locale.ROOT));var socket=AddonModels.lockSocket(d);
            String leaf=(doubled?"double_door_":"door_")+grade+(doubled?"_l":"");double z=AddonModels.lockMount(leaf,lock,side,socket[0],socket[1],lock.equals("code_lock")?1.35f:1);check(Math.abs(z)<.15&&socket[1]<1,"Lock is below handle and flush with native pad "+leaf+" "+lock+" "+side);
        }
        LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_LOCK_MOUNTS_QA_OK: both mounting sides, all six door variants, native triangle surface and rear lock plane");
    }
}
