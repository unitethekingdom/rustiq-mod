package local.rustcraft.server;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.world.GameRules;
import net.minecraft.util.math.BlockPos;
/** Only the explicitly launched local test server receives these sandbox defaults. */
public final class LocalServer {
    public static void register(){if(!Boolean.getBoolean("rustiq.localServer"))return;
        ServerLifecycleEvents.SERVER_STARTED.register(s->{var w=s.getOverworld();w.setSpawnPos(new BlockPos(0,0,0),0);w.setTimeOfDay(6000);w.setWeather(0,0,false,false);var rules=w.getGameRules();rules.get(GameRules.DO_DAYLIGHT_CYCLE).set(false,s);rules.get(GameRules.DO_WEATHER_CYCLE).set(false,s);rules.get(GameRules.DO_MOB_SPAWNING).set(false,s);rules.get(GameRules.NATURAL_REGENERATION).set(false,s);org.slf4j.LoggerFactory.getLogger("Rustcraft").info("RUSTIQ_LOCAL_SERVER_READY: flat shared world, server-owned team/loot/combat, 127.0.0.1:{}",s.getServerPort());});
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{if(h.player.getGameProfile().getName().equals("RustiqPlayer1")&&!s.getPlayerManager().isOperator(h.player.getGameProfile()))s.getPlayerManager().addToOperators(h.player.getGameProfile());});
        ServerPlayConnectionEvents.JOIN.register((h,sender,s)->{if(h.player.getStatHandler().getStat(net.minecraft.stat.Stats.CUSTOM.getOrCreateStat(net.minecraft.stat.Stats.PLAY_TIME))==0&&h.player.getInventory().isEmpty())starter(h.player);});
        net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents.AFTER_RESPAWN.register((old,p,alive)->{if(!alive)starter(p);});
    }
    private static void starter(net.minecraft.server.network.ServerPlayerEntity p){for(var type:new local.rustcraft.mining.ToolType[]{local.rustcraft.mining.ToolType.ROCK,local.rustcraft.mining.ToolType.TORCH})p.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(local.rustcraft.mining.Mining.TOOLS.get(type)));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();}
}
