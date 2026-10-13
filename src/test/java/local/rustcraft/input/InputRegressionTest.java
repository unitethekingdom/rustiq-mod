package local.rustcraft.input;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class InputRegressionTest {
    @Test void closingHeldMenuBlocksOnlyUntilRelease(){
        var gate=new MouseReleaseGate();gate.requireRelease();gate.sample(false,true);
        assertTrue(gate.blocked(false));gate.sample(false,false);gate.sample(true,false);
        assertFalse(gate.blocked(false));assertTrue(gate.blocked(true));
    }
    @Test void closingMenuWithReleasedMouseDoesNotLoseNextPlacement(){
        var gate=new MouseReleaseGate();gate.requireRelease();gate.sample(false,false);gate.sample(false,true);
        assertFalse(gate.blocked(false));
    }
    @Test void sweepQueuesStacksAndUsesOneTimerPerTransfer(){
        var q=new HoverLootQueue();var moved=new ArrayList<Integer>();
        q.hover(5,1,0);q.hover(6,1,.03);q.hover(7,0,.04);q.hover(5,1,.05);
        q.tick(.199,moved::add);assertTrue(moved.isEmpty());assertEquals(.5,q.remaining(5,.1),1e-5);assertEquals(1,q.remaining(6,.1));
        q.tick(.2,moved::add);assertEquals(List.of(5),moved);q.tick(.399,moved::add);assertEquals(List.of(5),moved);
        q.tick(.401,moved::add);assertEquals(List.of(5,6),moved);q.tick(5,moved::add);assertEquals(List.of(5,6),moved);
    }
    @Test void closingCancelsPendingAndNewHoldCanUseOtherContainer(){
        var q=new HoverLootQueue();var moved=new ArrayList<Integer>();q.hover(3,0,0);q.clear();q.tick(2,moved::add);assertTrue(moved.isEmpty());
        q.hover(8,1,2);q.tick(2.21,moved::add);assertEquals(List.of(8),moved);
    }
    @Test void singleShiftRightClickFinishesItsTimerAfterRelease(){
        var q=new HoverLootQueue();var moved=new ArrayList<Integer>();q.hover(3,0,0);q.endHold();q.hover(3,0,.1);
        q.tick(.21,moved::add);assertEquals(List.of(3),moved);q.tick(1,moved::add);assertEquals(List.of(3),moved);
    }
}
