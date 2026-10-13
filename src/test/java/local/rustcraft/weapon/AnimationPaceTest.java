package local.rustcraft.weapon;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AnimationPaceTest {
    @Test void tickGatesNeverFinishBeforeTheRenderedClip(){
        for(String key:new String[]{"rock","rust_torch","stone_hatchet","stone_pickaxe","metal_hatchet","metal_pickaxe","salvaged_axe","salvaged_icepick","hammer","building_plan","ak","sar","thompson","revolver","nailgun","bow","crossbow","rocket_launcher"})
            for(String event:new String[]{"deploy","fire","fire2"}){
                double seconds=AnimationPace.duration(key,event);int ticks=AnimationPace.ticks(key,event);
                assertTrue(seconds>0,key+" "+event);assertTrue(ticks/20d+1e-6>=seconds,key+" "+event);assertTrue(ticks/20d-seconds<.050001,key+" "+event);
            }
    }
    @Test void completeNativeToolClipsUseContinuousSpeedAndPrefabCadence(){
        assertEquals(7,AnimationPace.contactTicks("metal_pickaxe","fire"));
        assertEquals(2,AnimationPace.contactTicks("stone_pickaxe","fire2"));
        double contact=AnimationPace.contactDuration("metal_pickaxe","fire");
        assertEquals(.5619481801986694,AnimationPace.clipTime("metal_pickaxe","fire2",contact),1e-6);
        assertEquals(2.625,AnimationPace.clipTime("metal_pickaxe","fire2",1.5),1e-6);
        for(String key:new String[]{"stone_hatchet","stone_pickaxe","metal_hatchet","metal_pickaxe","salvaged_axe","salvaged_icepick"}){
            double end=AnimationPace.duration(key,"fire");
            assertEquals(AnimationPace.repeatInterval(key,0),end,1e-6);
            double previous=0;
            for(int i=1;i<=100;i++){
                double sample=AnimationPace.clipTime(key,"fire",end*i/100);
                assertEquals(AnimationPace.clipTime(key,"fire",end)/100,sample-previous,1e-6,key);
                previous=sample;
            }
        }
        assertTrue(AnimationPace.contactDuration("stone_pickaxe","fire")<AnimationPace.duration("stone_pickaxe","fire"));
        assertEquals(1,AnimationPace.duration("metal_pickaxe","deploy"),1e-6);
        assertEquals(20,AnimationPace.scaledTicks("metal_pickaxe","deploy",45));
    }
    @Test void MedicineUsesRequestedFasterPaceAndAlternateSwingsUseNativeDurations(){
        assertEquals(1.18,AnimationPace.rate("medical_syringe"));assertEquals(1.18,AnimationPace.rate("bandage"));assertEquals(1,AnimationPace.rate(null));
        assertTrue(AnimationPace.duration("rock","fire2")>AnimationPace.duration("rock","fire"));
        assertEquals(30,AnimationPace.ticks("metal_pickaxe","fire"));
        assertEquals(102,AnimationPace.scaledTicks("ak",116));
    }
}
