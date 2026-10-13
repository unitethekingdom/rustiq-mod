package local.rustcraft.raid;
import local.rustcraft.door.DoorState;
import local.rustcraft.mining.ToolType;
/** Protected damage in Rust HP; deployables do not take full player melee damage. */
public final class RaidDamage {
    private RaidDamage(){}
    public static double containerMelee(ToolType tool){return tool.damage*.1;}
    public static double containerMelee(RaidKind kind,ToolType tool){return kind==RaidKind.BARRICADE?tool.damage*.5:kind==RaidKind.SLEEPING_BAG?tool.damage:containerMelee(tool);}
    public static double doorMelee(DoorState.Material material,ToolType tool){
        return tool.damage*switch(material){case WOOD->.15;case METAL->tool.ore>0?.01:.0025;case ARMORED->tool.ore>0?.005:0;};
    }
    public static double doorBullet(DoorState.Material material,double raw){return material==DoorState.Material.WOOD?raw*.1:0;}
}
