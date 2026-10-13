package local.rustcraft.weapon;

public enum WeaponType {
    AK("ak","Калаш",30,10,.133333333,116,true,0,375,2,1.9f),
    SAR("sar","Берданка",16,8,.175,103,false,0,375,2,2.3f),
    BOW("bow","Лук",1,10,1.25,29,false,2,50,1.5f,.15f),
    REVOLVER("revolver","Револьвер",8,7,.175,79,false,1,300,2,2.2f),
    THOMPSON("thompson","Томик",20,7.5f,.13,79,true,1,300,2,1.2f),
    CROSSBOW("crossbow","Арбалет",1,12,1,95,false,2,75,1.5f,.6f),
    NAILGUN("nailgun","Гвоздомёт",16,3.6f,.15,73,true,3,50,1.5f,.75f);
    public final String id,label;
    public final int capacity,reloadTicks;
    public final float damage;
    public final double interval;
    public final boolean automatic;
    public final int ammoFamily;
    public final float velocity,headMultiplier,recoil;
    WeaponType(String id,String label,int capacity,float damage,double interval,int reloadTicks,boolean automatic,int ammoFamily,float velocity,float headMultiplier,float recoil) {
        this.id=id;this.label=label;this.capacity=capacity;this.damage=damage;this.interval=interval;this.reloadTicks=reloadTicks;this.automatic=automatic;this.ammoFamily=ammoFamily;this.velocity=velocity;this.headMultiplier=headMultiplier;this.recoil=recoil;
    }
    public boolean recoverable(){return ammoFamily>=2;}
}
