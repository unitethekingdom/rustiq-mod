package local.rustcraft.raid;
import java.util.List;
import local.rustcraft.Rustcraft;
import net.minecraft.item.Item;
import net.minecraft.registry.*;

/** Rust recipe ingredients. Component objects do not pretend to be Minecraft ingredients. */
public final class RustResources {
    private static Item item(String id){return Registry.register(Registries.ITEM,Rustcraft.id(id),new Item(new Item.Settings().maxCount(local.rustcraft.NativeItemLimits.of(id))));}
    public static final Item GUNPOWDER=item("gunpowder"),PIPE=item("metal_pipe"),SPRING=item("metal_spring"),
        RIFLE_BODY=item("rifle_body"),SEMI_BODY=item("semi_body"),CLOTH=item("cloth"),ROPE=item("rope"),
        STASH=item("small_stash"),BEANCAN=Registry.register(Registries.ITEM,Rustcraft.id("beancan_component"),new Item(new Item.Settings().maxCount(4))),EXPLOSIVES=item("explosives"),
        TECH_TRASH=item("tech_trash"),FUEL=item("low_grade_fuel"),SULFUR=item("sulfur"),CHARCOAL=item("charcoal"),CRUDE_OIL=item("crude_oil");
    public static final List<Item> ALL=List.of(GUNPOWDER,PIPE,SPRING,RIFLE_BODY,SEMI_BODY,CLOTH,ROPE,STASH,BEANCAN,EXPLOSIVES,TECH_TRASH,FUEL,SULFUR,CHARCOAL,CRUDE_OIL);
    public static void register(){}
}
