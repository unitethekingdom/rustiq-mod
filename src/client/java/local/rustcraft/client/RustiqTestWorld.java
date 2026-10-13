package local.rustcraft.client;

import java.nio.file.Files;
import net.minecraft.client.MinecraftClient;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.world.*;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;

/** Persistent flat sandbox, independent of the player's previous saves. */
public final class RustiqTestWorld {
    public static final String NAME=(Boolean.getBoolean("rustcraft.menu0816Smoke")||Boolean.getBoolean("rustcraft.icons0817Smoke"))?"Rustiq QA0816-"+Long.toString(System.currentTimeMillis(),36):"Rustiq Test World";
    private RustiqTestWorld(){}
    public static void open(MinecraftClient client){
        var loader=client.createIntegratedServerLoader();
        if(Files.exists(client.runDirectory.toPath().resolve("saves").resolve(NAME).resolve("level.dat"))){loader.start(NAME,()->client.setScreen(new RustiqServersScreen(new RustTitleScreen())));return;}
        var rules=new GameRules();rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false,null);rules.get(GameRules.DO_MOB_SPAWNING).set(false,null);
        var info=new LevelInfo(NAME,GameMode.CREATIVE,false,Difficulty.PEACEFUL,true,rules,DataConfiguration.SAFE_MODE);
        loader.createAndStart(NAME,info,new GeneratorOptions(420L,false,false),registries->registries.get(RegistryKeys.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createDimensionsRegistryHolder(),new RustiqServersScreen(new RustTitleScreen()));
    }
}
