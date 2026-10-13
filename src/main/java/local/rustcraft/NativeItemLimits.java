package local.rustcraft;
import java.util.*;
import com.google.gson.JsonParser;
/** Native Rust ItemDefinition.stackable values, with the three user-approved ore overrides. */
public final class NativeItemLimits {
    private static final Map<String,Integer> limits=new HashMap<>();
    static {try(var r=new java.io.InputStreamReader(Objects.requireNonNull(NativeItemLimits.class.getResourceAsStream("/assets/rustcraft/rust/item-stack-limits.json")),java.nio.charset.StandardCharsets.UTF_8)){JsonParser.parseReader(r).getAsJsonObject().entrySet().forEach(e->limits.put(e.getKey(),e.getValue().getAsInt()));}catch(Exception e){throw new IllegalStateException("Native item limits unavailable",e);}}
    public static int of(String id){return Objects.requireNonNull(limits.get(id),"Missing Rust stack limit: "+id);}
}
