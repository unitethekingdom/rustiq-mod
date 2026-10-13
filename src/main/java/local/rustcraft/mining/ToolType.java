package local.rustcraft.mining;

/** Facepunch melee intervals, resource gather and condition loss (tenths). */
public enum ToolType {
    ROCK("rock","Камень",.8,1.2,10,5,10,1000,3),
    STONE_HATCHET("stone_hatchet","Каменный топор",1.1,1.5,15,0,20,1000,3),
    STONE_PICKAXE("stone_pickaxe","Каменная кирка",1.1,1.5,17,16,0,1000,3),
    METAL_HATCHET("metal_hatchet","Металлический топор",1.1,1.5,25,0,30,4000,3),
    METAL_PICKAXE("metal_pickaxe","Металлическая кирка",.7,1.5,30,30,0,4000,10),
    SALVAGED_ICEPICK("salvaged_icepick","Ледоруб",.8,1.5,40,50,0,5000,3),
    SALVAGED_AXE("salvaged_axe","МВК топор",.8,1.5,40,0,50,5000,3),
    TORCH("rust_torch","Факел",.8,1.5,5,0,0,500,3);
    public final String id,label;public final double interval,range;public final int damage,ore,wood,condition,wear;
    ToolType(String id,String label,double interval,double range,int damage,int ore,int wood,int condition,int wear){this.id=id;this.label=label;this.interval=local.rustcraft.weapon.AnimationPace.repeatInterval(id,interval);this.range=range;this.damage=damage;this.ore=ore;this.wood=wood;this.condition=condition;this.wear=wear;}
}
