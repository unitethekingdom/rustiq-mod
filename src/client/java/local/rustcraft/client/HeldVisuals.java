package local.rustcraft.client;

import local.rustcraft.raid.*;
import local.rustcraft.door.Doors;
import local.rustcraft.survival.Survival;
import local.rustcraft.weapon.AmmoType;
import net.minecraft.item.ItemStack;

/** Only authored three-dimensional held models are visible; inventory icons stay unaffected. */
public final class HeldVisuals {
    public static boolean nativeModel(ItemStack stack){
        if(stack.isEmpty())return false;
        if(WeaponModels.key(stack)!=null)return true;
        // Explosive rifle ammo uses a special GUI renderer, but has no native held mesh.
        for(var ammo:AmmoType.values())if(stack.isOf(ammo.item()))return stack.isOf(Raids.ROCKET);
        return Raids.model(stack)!=null||stack.isOf(Doors.KEY_LOCK)||stack.isOf(Doors.CODE_LOCK)||stack.isOf(Survival.BAG)||stack.isOf(Survival.BARRICADE);
    }
    private HeldVisuals(){}
}
