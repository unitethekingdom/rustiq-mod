package local.rustcraft.weapon;

import java.util.*;
import com.google.gson.JsonParser;

/** Small native-clip timing table shared by server gates and client animation playback. */
public final class AnimationPace {
    public static final double TOOL=.96, WEAPON=1.14, MEDICAL=1.18;
    private static final Set<String> TOOLS=Set.of("rock","rust_torch","stone_hatchet","stone_pickaxe","metal_hatchet","metal_pickaxe","salvaged_axe","salvaged_icepick","hammer","building_plan");
    private static final Set<String> WEAPONS=Set.of("ak","sar","thompson","revolver","nailgun","bow","crossbow","rocket_launcher");
    private static final Map<String,Map<String,Double>> clips=new HashMap<>();
    private static final Map<String,Map<String,Double>> contacts=new HashMap<>();
    private static final Map<String,Map<String,Double>> toolPacing=new HashMap<>();
    static {
        try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(AnimationPace.class.getResourceAsStream("/assets/rustcraft/rust/animation-durations.json")),java.nio.charset.StandardCharsets.UTF_8)){
            for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                var durations=new HashMap<String,Double>();entry.getValue().getAsJsonObject().entrySet().forEach(e->durations.put(e.getKey(),e.getValue().getAsDouble()));clips.put(entry.getKey(),durations);
            }
        }catch(Exception e){throw new IllegalStateException("Native animation durations unavailable",e);}
        try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(AnimationPace.class.getResourceAsStream("/assets/rustcraft/rust/tool-strike-times.json")),java.nio.charset.StandardCharsets.UTF_8)){
            for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                var times=new HashMap<String,Double>();entry.getValue().getAsJsonObject().entrySet().forEach(e->times.put(e.getKey(),e.getValue().getAsDouble()));contacts.put(entry.getKey(),times);
            }
        }catch(Exception e){throw new IllegalStateException("Native tool strike events unavailable",e);}
        try(var reader=new java.io.InputStreamReader(Objects.requireNonNull(AnimationPace.class.getResourceAsStream("/assets/rustcraft/rust/tool-pacing.json")),java.nio.charset.StandardCharsets.UTF_8)){
            for(var entry:JsonParser.parseReader(reader).getAsJsonObject().entrySet()){
                var times=new HashMap<String,Double>();entry.getValue().getAsJsonObject().entrySet().forEach(e->times.put(e.getKey(),e.getValue().getAsDouble()));toolPacing.put(entry.getKey(),times);
            }
        }catch(Exception e){throw new IllegalStateException("Native tool playback cadence unavailable",e);}
    }
    public static double rate(String key){return TOOLS.contains(Objects.toString(key,""))?TOOL:WEAPONS.contains(Objects.toString(key,""))?WEAPON:Set.of("medical_syringe","bandage").contains(Objects.toString(key,""))?MEDICAL:1;}
    private static double nativeDuration(String key,String event){var table=clips.getOrDefault(key,Map.of());return table.getOrDefault(event,table.getOrDefault("fire",0d));}
    public static double repeatInterval(String key,double fallback){return toolPacing.getOrDefault(key,Map.of()).getOrDefault("repeatDelay",fallback);}
    /** Retain every original frame at one continuous speed, including the downward strike and recovery. */
    public static double playbackRate(String key,String event){
        if(key.equals("rocket_launcher")){double target=event.equals("reload")?6.162:event.equals("deploy")?3:event.startsWith("fire")?2:0;if(target>0)return nativeDuration(key,event)/target;}
        var profile=toolPacing.getOrDefault(key,Map.of());Double target=profile.get(event.startsWith("fire")?"attackSeconds":event.endsWith("deploy")?"deploySeconds":"");
        return target==null?rate(key):nativeDuration(key,event)/target;
    }
    public static double contactDuration(String key,String event){var times=contacts.getOrDefault(key,Map.of());return times.getOrDefault(event,times.getOrDefault("fire",nativeDuration(key,event)))/playbackRate(key,event);}
    public static int contactTicks(String key,String event){return (int)Math.ceil(contactDuration(key,event)*20-1e-6);}
    public static double duration(String key,String event){return nativeDuration(key,event)/playbackRate(key,event);}
    public static double clipTime(String key,String event,double elapsed){return elapsed*playbackRate(key,event);}
    public static int ticks(String key,String event){return (int)Math.ceil(duration(key,event)*20-1e-6);}
    public static int scaledTicks(String key,int nativeTicks){return (int)Math.ceil(nativeTicks/rate(key));}
    public static int scaledTicks(String key,String event,int nativeTicks){return (int)Math.ceil(nativeTicks/playbackRate(key,event)-1e-6);}
    public static double bowDraw(){return 1.35/WEAPON;}
    private AnimationPace(){}
}
