package local.rustcraft.donor;
import java.util.*;
import com.google.gson.*;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.particle.SimpleParticleType;
import net.minecraft.registry.*;
import local.rustcraft.Rustcraft;
public final class FxSprites {
    public static final Map<String,SimpleParticleType> TYPES=new LinkedHashMap<>();
    public static void register(){try(var r=new java.io.InputStreamReader(Objects.requireNonNull(FxSprites.class.getResourceAsStream("/assets/rustcraft/donor/fx/sprites.json")),java.nio.charset.StandardCharsets.UTF_8)){
        for(var v:JsonParser.parseReader(r).getAsJsonArray()){var key=v.getAsString();TYPES.put(key,Registry.register(Registries.PARTICLE_TYPE,Rustcraft.id(key),FabricParticleTypes.simple(true)));}
    }catch(Exception e){throw new IllegalStateException("Donor FX sprites unavailable",e);}}
}
