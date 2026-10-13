package local.rustcraft.client;

import java.nio.file.*;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

/** Rust defaults replace conflicting vanilla actions, including reset-to-default. */
public final class RustBindings {
    public static KeyBinding craft,light;
    private static boolean migrated;
    public static int defaultCode(String name,int original){return switch(name){
        case "key.inventory"->GLFW.GLFW_KEY_TAB;
        case "key.sneak"->GLFW.GLFW_KEY_LEFT_CONTROL;
        case "key.sprint"->GLFW.GLFW_KEY_LEFT_SHIFT;
        case "key.drop","key.playerlist","key.swapOffhand","key.advancements"->GLFW.GLFW_KEY_UNKNOWN;
        case "key.hotbar.7","key.hotbar.8","key.hotbar.9"->GLFW.GLFW_KEY_UNKNOWN;
        default->original;
    };}
    public static void register(){
        craft=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.craft",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_Q,"category.rustcraft"));
        light=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.light",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_F,"category.rustcraft"));
        ClientTickEvents.END_CLIENT_TICK.register(c->{
            if(!migrated&&c.options!=null){migrated=true;migrate(c);}
            while(craft.wasPressed())if(c.player!=null&&c.currentScreen==null)c.setScreen(new RustCraftScreen(null));
            while(light.wasPressed())if(c.player!=null&&c.currentScreen==null)MiningClient.use();
        });
    }
    private static void migrate(MinecraftClient c){
        Path path=c.runDirectory.toPath().resolve("config/rustcraft-controls.json");
        if(Files.exists(path))return;
        for(var key:c.options.allKeys){
            String name=key.getTranslationKey();String old=key.getBoundKeyTranslationKey();int next=-2;
            if(name.equals("key.inventory")&&old.equals("key.keyboard.e"))next=GLFW.GLFW_KEY_TAB;
            if(name.equals("key.sneak")&&old.equals("key.keyboard.left.shift"))next=GLFW.GLFW_KEY_LEFT_CONTROL;
            if(name.equals("key.sprint")&&old.equals("key.keyboard.left.control"))next=GLFW.GLFW_KEY_LEFT_SHIFT;
            if(name.equals("key.playerlist")&&old.equals("key.keyboard.tab")||name.equals("key.drop")&&old.equals("key.keyboard.q")||name.equals("key.swapOffhand")&&old.equals("key.keyboard.f")||name.equals("key.advancements")&&old.equals("key.keyboard.l"))next=GLFW.GLFW_KEY_UNKNOWN;
            if(name.equals("key.rustcraft.door")&&old.equals("key.keyboard.v"))next=GLFW.GLFW_KEY_E;
            if(name.equals("key.rustcraft.menu")&&old.equals("key.keyboard.b")||name.equals("key.rustcraft.grade")&&old.equals("key.keyboard.g"))next=GLFW.GLFW_KEY_UNKNOWN;
            if(name.matches("key.hotbar.[789]")&&old.equals("key.keyboard."+name.charAt(name.length()-1)))next=GLFW.GLFW_KEY_UNKNOWN;
            if(next!=-2)key.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(next));
        }
        KeyBinding.updateKeysByCode();c.options.write();
        try{Files.createDirectories(path.getParent());Files.writeString(path,"{\"defaultsVersion\":1}");}catch(Exception e){org.slf4j.LoggerFactory.getLogger("Rustcraft").warn("Could not save Rust control migration",e);}
    }
    public static String actionName(){String name=RustInteraction.action.getBoundKeyTranslationKey();return name.startsWith("key.keyboard.")?name.substring(13).replace('.',' ').toUpperCase(java.util.Locale.ROOT):RustInteraction.action.getBoundKeyLocalizedText().getString();}
}
