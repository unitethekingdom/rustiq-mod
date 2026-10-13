package local.rustcraft.input;

import java.util.*;
import java.util.function.IntConsumer;

/** One source inventory per hold; a queued stack keeps its timer while the cursor moves on. */
public final class HoverLootQueue {
    public static final double DELAY=.2;
    private final ArrayDeque<Integer> pending=new ArrayDeque<>();
    private final Set<Integer> visited=new HashSet<>();
    private int source=-1;
    private double due;
    public void hover(int slot,int inventory,double now){
        if(slot<0||source>=0&&source!=inventory||pending.contains(slot)||!visited.add(slot))return;
        source=inventory;if(pending.isEmpty())due=now+DELAY;pending.add(slot);
    }
    public void tick(double now,IntConsumer move){
        if(!pending.isEmpty()&&now>=due){move.accept(pending.remove());due=now+DELAY;}
    }
    public float remaining(int slot,double now){return !pending.contains(slot)?0:pending.peek()==slot?(float)Math.clamp((due-now)/DELAY,0,1):1;}
    public boolean queued(int slot){return pending.contains(slot);}
    public int head(){return pending.isEmpty()?-1:pending.peek();}
    public void endHold(){visited.clear();source=-1;}
    public void clear(){pending.clear();visited.clear();source=-1;due=0;}
}
