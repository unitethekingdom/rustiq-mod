package local.rustcraft;
import java.util.*;
import net.minecraft.registry.*;
import net.minecraft.sound.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
public final class RustSounds {
    private static final Map<String,SoundEvent> events=new HashMap<>();
    public static void register() {
        var ids=new ArrayList<>(List.of("build.place","build.repair","build.rotate","lock.deploy","lock.lock","lock.unlock","lock.denied","door.open.wood","door.close.wood","door.open.metal","door.close.metal"));
        for(var grade:local.rustcraft.build.Grade.values()) { ids.add("build.upgrade."+grade.id);ids.add("build.demolish."+grade.id); }
        for(var id:ids)events.put(id,Registry.register(Registries.SOUND_EVENT,Rustcraft.id(id),SoundEvent.of(Rustcraft.id(id))));
    }
    public static void play(World world,BlockPos pos,String id) { if(!world.isClient&&events.containsKey(id))world.playSound(null,pos,events.get(id),SoundCategory.BLOCKS,1,1); }
}
