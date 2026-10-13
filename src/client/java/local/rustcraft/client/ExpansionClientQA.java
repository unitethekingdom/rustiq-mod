package local.rustcraft.client;
import local.rustcraft.mining.*;
import local.rustcraft.weapon.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import java.util.*;
import org.slf4j.LoggerFactory;

public final class ExpansionClientQA {
    private static final List<Item> items=new ArrayList<>();private static int frame;private static boolean rendering,started;private static int wait;
    public static void register(){}
    public static void tick(MinecraftClient c,int ticks){if(ExpansionQA.failed)throw new IllegalStateException("Rustcraft QA: "+ExpansionQA.error);if(ticks==15&&!started){started=true;c.getServer().execute(()->ExpansionQA.start(c.getServer().getPlayerManager().getPlayer(c.player.getUuid())));}
        for(var key:new net.minecraft.client.option.KeyBinding[]{c.options.forwardKey,c.options.backKey,c.options.leftKey,c.options.rightKey,c.options.jumpKey,c.options.sprintKey})key.setPressed(false);
        if(!ExpansionQA.complete){c.options.attackKey.setPressed(false);c.options.useKey.setPressed(false);while(c.options.attackKey.wasPressed()){}while(c.options.useKey.wasPressed()){}while(c.options.dropKey.wasPressed()){}for(var key:c.options.hotbarKeys)while(key.wasPressed()){}c.player.getInventory().selectedSlot=0;if(c.currentScreen!=null)c.setScreen(null);}
        if(!ExpansionQA.complete){if(++wait>2400)throw new IllegalStateException("Rustcraft QA: expansion server timeout");return;}
        if(!rendering){rendering=true;Weapons.ALL.forEach(items::add);Mining.TOOLS.values().forEach(items::add);frame=0;c.options.getFov().setValue(70);}
        int index=frame/55,local=frame++%55;if(index>=items.size()){LoggerFactory.getLogger("Rustcraft").info("RUSTCRAFT_EXPANSION_CLIENT_QA_OK: all {} native item models rendered",items.size());c.scheduleStop();return;}
        if(local==0){var item=items.get(index);c.getServer().execute(()->{var p=c.getServer().getPlayerManager().getPlayer(c.player.getUuid());p.getInventory().clear();p.getInventory().setStack(0,new ItemStack(item));p.getInventory().selectedSlot=0;p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();});c.player.getInventory().clear();c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);}
        if(local==25){String key=WeaponModels.key(c.player.getMainHandStack());ScreenshotRecorder.saveScreenshot(c.runDirectory,"expansion-"+key+".png",c.getFramebuffer(),m->{});}
        if(local==28&&Weapons.type(c.player.getMainHandStack())!=null&&Weapons.type(c.player.getMainHandStack())!=WeaponType.BOW)c.options.useKey.setPressed(true);
        if(local==32&&MiningClient.holding(c))ToolClient.play("fire");
        if(local==28&&Weapons.type(c.player.getMainHandStack())==WeaponType.BOW)c.options.attackKey.setPressed(true);
        if(local==28&&Mining.type(c.player.getMainHandStack())==ToolType.TORCH)MiningClient.use();
        if(local==50){String key=WeaponModels.key(c.player.getMainHandStack());ScreenshotRecorder.saveScreenshot(c.runDirectory,"expansion-"+key+"-action.png",c.getFramebuffer(),m->{});c.options.useKey.setPressed(false);c.options.attackKey.setPressed(false);}
    }
}
