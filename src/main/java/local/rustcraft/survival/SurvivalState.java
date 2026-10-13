package local.rustcraft.survival;
import java.util.*;
import net.minecraft.nbt.*;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;
/** Canonical deployment index and offline-player journal survive unloaded chunks and restarts. */
public final class SurvivalState extends PersistentState {
    public final Map<UUID,NbtCompound> entries=new HashMap<>();
    public final Map<UUID,UUID> sleepers=new HashMap<>();
    public final Set<UUID> consumed=new HashSet<>();
    public final Map<Long,int[]> terrain=new HashMap<>();
    public static final Type<SurvivalState> TYPE=new Type<>(SurvivalState::new,SurvivalState::read,null);
    public static SurvivalState get(MinecraftServer s){return s.getOverworld().getPersistentStateManager().getOrCreate(TYPE,"rustcraft_survival");}
    public static SurvivalState read(NbtCompound n,RegistryWrapper.WrapperLookup lookup){var s=new SurvivalState();for(var value:n.getList("entries",10)){var e=(NbtCompound)value;if(e.containsUuid("UUID"))s.entries.put(e.getUuid("UUID"),e);}for(var value:n.getList("sleepers",10)){var e=(NbtCompound)value;if(e.containsUuid("owner")&&e.containsUuid("entity"))s.sleepers.put(e.getUuid("owner"),e.getUuid("entity"));}for(var value:n.getList("consumed",8))try{s.consumed.add(UUID.fromString(value.asString()));}catch(Exception ignored){}for(var value:n.getList("terrain",10)){var e=(NbtCompound)value;s.terrain.put(e.getLong("key"),e.getIntArray("pixels"));}return s;}
    public NbtCompound writeNbt(NbtCompound n,RegistryWrapper.WrapperLookup lookup){var entries=new NbtList();this.entries.values().forEach(entries::add);n.put("entries",entries);var sleepers=new NbtList();this.sleepers.forEach((owner,entity)->{var e=new NbtCompound();e.putUuid("owner",owner);e.putUuid("entity",entity);sleepers.add(e);});n.put("sleepers",sleepers);var consumed=new NbtList();this.consumed.forEach(id->consumed.add(NbtString.of(id.toString())));n.put("consumed",consumed);var terrain=new NbtList();this.terrain.forEach((key,pixels)->{var e=new NbtCompound();e.putLong("key",key);e.putIntArray("pixels",pixels);terrain.add(e);});n.put("terrain",terrain);return n;}
}
