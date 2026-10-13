package local.rustcraft.raid;
import local.rustcraft.build.Grade;

public enum RaidKind {
    ROCKET("rocket",3.8,350,new double[]{1000,247.6,137.6,137.6,137.6}),
    C4("c4",4,550,new double[]{1000,495,275,275,275}),
    SATCHEL("satchel",4,475,new double[]{1000,91.5,51.5,43.5,43.5}),
    CUPBOARD("cupboard",0,0,new double[5]),
    BOX_SMALL("box_small",0,0,new double[5]),BOX_LARGE("box_large",0,0,new double[5]),LOOT_BAG("loot_bag",0,0,new double[5]),CORPSE("corpse",0,0,new double[5]),SLEEPING_BAG("sleeping_bag",0,0,new double[5]),BARRICADE("wood_barricade",0,0,new double[5]),SLEEPER("sleeper",0,0,new double[5]),
    BARREL_FUEL("loot_barrel_fuel",0,0,new double[5]),BARREL_BLUE("loot_barrel_blue",0,0,new double[5]),BARREL_YELLOW("loot_barrel_yellow",0,0,new double[5]),CRATE_TOOLS("loot_tools",0,0,new double[5]),CRATE_WOOD("loot_wood",0,0,new double[5]),CRATE_MILITARY("loot_military",0,0,new double[5]),CRATE_ELITE("loot_elite",0,0,new double[5]),BEANCAN("beancan",4.5,115,new double[]{115,19.5,11,9,9}),FURNACE("furnace",0,0,new double[5]),FURNACE_LARGE("furnace_large",0,0,new double[5]),LADDER("wood_ladder",0,0,new double[5]);
    public boolean worldLoot(){return ordinal()>=BARREL_FUEL.ordinal()&&ordinal()<=CRATE_ELITE.ordinal();}
    public boolean barrel(){return this==BARREL_FUEL||this==BARREL_BLUE||this==BARREL_YELLOW;}
    public boolean container(){return ordinal()>=CUPBOARD.ordinal()&&this!=BEANCAN;}
    public boolean storage(){return Furnaces.oven(this)||worldLoot()&&!barrel()|| this==BOX_SMALL||this==BOX_LARGE||this==LOOT_BAG||this==CORPSE||this==SLEEPER;}
    public boolean wick(){return this==SATCHEL||this==BEANCAN;}
    public int fuseTicks(net.minecraft.util.math.random.Random random){return this==ROCKET?160+random.nextInt(41):this==C4?200:this==BEANCAN?70+random.nextInt(11):120+random.nextInt(160);}
    public int slots(){return this==FURNACE?6:this==FURNACE_LARGE?17:this==LADDER?0:this==CUPBOARD?24:this==BOX_SMALL||worldLoot()?18:48;}
    public int maxHealth(){return this==FURNACE?500:this==FURNACE_LARGE?1500:barrel()?50:this==BOX_LARGE?300:this==BARRICADE?100:this==SLEEPING_BAG?200:100;}
    public final String id;
    public final double radius,playerDamage;
    private final double[] buildingDamage;
    RaidKind(String id,double radius,double playerDamage,double[] buildingDamage){this.id=id;this.radius=radius;this.playerDamage=playerDamage;this.buildingDamage=buildingDamage;}
    public double buildingDamage(Grade grade){return buildingDamage[grade.ordinal()];}
    public double falloff(double distance){return this==ROCKET?Math.clamp(1-(distance-1)/(radius-1),0,1):this==BEANCAN?Math.clamp(1-(distance-1.5)/3,0,1):Math.clamp(1-distance/radius,0,1);}
}
