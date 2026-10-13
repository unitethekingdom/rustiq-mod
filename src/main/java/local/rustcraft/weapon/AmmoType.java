package local.rustcraft.weapon;
import local.rustcraft.Rustcraft;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Ammo selection and the loaded magazine type are saved on the weapon, never inferred after firing. */
public enum AmmoType {
    RIFLE("rifle_ammo","5.56",0,1,1,false,false),
    PISTOL("pistol_ammo","9 мм",1,1,1,false,false),
    PISTOL_HV("pistol_hv_ammo","9 мм HV",1,1,4f/3,false,false),
    PISTOL_FIRE("pistol_fire_ammo","Зажигательные 9 мм",1,1.12f,.75f,true,false),
    WOODEN_ARROW("wooden_arrow","Деревянная стрела",2,1,1,false,false),
    BONE_ARROW("bone_arrow","Костяная стрела",2,.8f,.9f,false,true),
    FIRE_ARROW("fire_arrow","Огненная стрела",2,.8f,.8f,true,false),
    HV_ARROW("hv_arrow","Скоростная стрела",2,.8f,1.6f,false,false),
    NAILS("nails","Гвозди",3,1,1,false,false),
    RIFLE_EXPLOSIVE("rifle_explosive","Разрывные 5.56",0,1,.6f,false,false);
    public final String id,label;public final int family;public final float damage,speed;public final boolean fire,wide;
    private Item item;
    AmmoType(String id,String label,int family,float damage,float speed,boolean fire,boolean wide){this.id=id;this.label=label;this.family=family;this.damage=damage;this.speed=speed;this.fire=fire;this.wide=wide;}
    public Item item(){return this==RIFLE?Weapons.AMMO:item;}
    public boolean fits(WeaponType type){return type!=null&&family==type.ammoFamily;}
    public static AmmoType initial(WeaponType t){return switch(t.ammoFamily){case 1->PISTOL;case 2->WOODEN_ARROW;case 3->NAILS;default->RIFLE;};}
    public static AmmoType selected(ItemStack weapon){var t=Weapons.type(weapon);if(t==null)return RIFLE;var n=weapon.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();if(n.contains("ammoType")){int i=n.getInt("ammoType");if(i>=0&&i<values().length&&values()[i].fits(t))return values()[i];}return initial(t);}
    public static void selected(ItemStack weapon,AmmoType type){var n=weapon.getOrDefault(DataComponentTypes.CUSTOM_DATA,NbtComponent.DEFAULT).copyNbt();n.putInt("ammoType",type.ordinal());weapon.set(DataComponentTypes.CUSTOM_DATA,NbtComponent.of(n));}
    public int count(ServerPlayerEntity p){return p.getInventory().count(item());}
    public int take(ServerPlayerEntity p,int requested){int taken=0;for(int i=0;i<p.getInventory().size()&&taken<requested;i++){var s=p.getInventory().getStack(i);if(s.isOf(item())){int n=Math.min(requested-taken,s.getCount());s.decrement(n);taken+=n;}}return taken;}
    public static void register(){for(var a:values())if(a!=RIFLE)a.item=Registry.register(Registries.ITEM,Rustcraft.id(a.id),new Item(new Item.Settings().maxCount(local.rustcraft.NativeItemLimits.of(a.id))));}
}
