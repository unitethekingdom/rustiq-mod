package local.rustcraft.weapon;
import net.minecraft.item.Item;
public final class GunItem extends Item {
    public final WeaponType type;
    public GunItem(WeaponType type) { super(new Item.Settings().maxCount(1).maxDamage(type==WeaponType.BOW?500:type.ordinal()<2?1500:1000));this.type=type; }
}
