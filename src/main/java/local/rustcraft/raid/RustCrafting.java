package local.rustcraft.raid;

import java.util.*;
import local.rustcraft.*;
import local.rustcraft.door.Doors;
import local.rustcraft.weapon.Weapons;
import net.minecraft.item.*;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/** Shared recipes; crafting reserves all inputs before issuing an output. */
public final class RustCrafting {
    public record Ingredient(Item item,int count){}
    public record Recipe(String name,String category,Item output,int count,List<Ingredient> ingredients){}
    private static Ingredient need(Item item,int count){return new Ingredient(item,count);}
    private static Recipe recipe(String name,String category,Item output,int count,Ingredient... inputs){return new Recipe(name,category,output,count,List.of(inputs));}
    public static final List<Recipe> RECIPES=List.of(
        recipe("План постройки","Конструкции",Rustcraft.PLAN,1,need(Rustcraft.WOOD,20)),
        recipe("Киянка","Инструменты",Rustcraft.HAMMER,1,need(Rustcraft.WOOD,100)),
        recipe("Шкаф","Конструкции",Raids.CUPBOARD,1,need(Rustcraft.WOOD,1000)),
        recipe("Деревянная дверь","Конструкции",Doors.WOOD,1,need(Rustcraft.WOOD,300)),
        recipe("Металлическая дверь","Конструкции",Doors.METAL,1,need(Rustcraft.METAL,150)),
        recipe("Двойная дверь","Конструкции",Doors.DOUBLE_METAL,1,need(Rustcraft.METAL,200)),
        recipe("Ключевой замок","Конструкции",Doors.KEY_LOCK,1,need(Rustcraft.WOOD,75)),
        recipe("Кодовый замок","Конструкции",Doors.CODE_LOCK,1,need(Rustcraft.METAL,100)),
        recipe("Ракетница","Оружие",Raids.LAUNCHER,1,need(Rustcraft.HQM,40),need(RustResources.PIPE,4)),
        recipe("Ракета","Боеприпасы",Raids.ROCKET,1,need(RustResources.GUNPOWDER,150),need(RustResources.EXPLOSIVES,10),need(RustResources.PIPE,2)),
        recipe("Сачель","Взрывчатка",Raids.SATCHEL,1,need(RustResources.BEANCAN,4),need(RustResources.ROPE,1),need(RustResources.STASH,1)),
        recipe("C4","Взрывчатка",Raids.C4,1,need(RustResources.EXPLOSIVES,20),need(RustResources.CLOTH,5),need(RustResources.TECH_TRASH,2)),
        recipe("Калаш","Оружие",Weapons.AK,1,need(Rustcraft.HQM,50),need(Rustcraft.WOOD,200),need(RustResources.SPRING,4),need(RustResources.RIFLE_BODY,1)),
        recipe("Берданка","Оружие",Weapons.SAR,1,need(Rustcraft.METAL,450),need(Rustcraft.HQM,4),need(RustResources.SPRING,1),need(RustResources.SEMI_BODY,1)),
        recipe("Патроны 5.56","Боеприпасы",Weapons.AMMO,3,need(Rustcraft.METAL,10),need(RustResources.GUNPOWDER,5)),
        // Old IDs stay readable for saved queues, but these conversions cannot be started or shown.
        recipe("Древесина","Ресурсы",Rustcraft.WOOD,100,need(Items.OAK_LOG,1)),
        recipe("Камни","Ресурсы",Rustcraft.STONES,100,need(Items.COBBLESTONE,1)),
        recipe("Металлические фрагменты","Ресурсы",Rustcraft.METAL,100,need(Items.IRON_INGOT,1)),
        recipe("Металл высокого качества","Ресурсы",Rustcraft.HQM,10,need(Items.DIAMOND,1)),
        recipe("Порох","Ресурсы",RustResources.GUNPOWDER,10,need(RustResources.CHARCOAL,30),need(RustResources.SULFUR,20)),
        recipe("Взрывчатые вещества","Взрывчатка",RustResources.EXPLOSIVES,1,need(RustResources.GUNPOWDER,50),need(Rustcraft.METAL,10),need(RustResources.SULFUR,10),need(RustResources.FUEL,3)),
        recipe("Бобовая граната","Взрывчатка",RustResources.BEANCAN,1,need(RustResources.GUNPOWDER,60),need(Rustcraft.METAL,20)),
        recipe("Маленький тайник","Конструкции",RustResources.STASH,1,need(RustResources.CLOTH,10)),
        recipe("Охотничий лук","Оружие",Weapons.BOW,1,need(Rustcraft.WOOD,200),need(RustResources.CLOTH,50)),
        recipe("Револьвер","Оружие",Weapons.REVOLVER,1,need(Rustcraft.METAL,125),need(RustResources.CLOTH,25),need(RustResources.PIPE,1)),
        recipe("Томпсон","Оружие",Weapons.THOMPSON,1,need(Rustcraft.WOOD,100),need(Rustcraft.HQM,10),need(RustResources.SPRING,1),need(local.rustcraft.mining.Mining.SMG_BODY,1)),
        recipe("Арбалет","Оружие",Weapons.CROSSBOW,1,need(Rustcraft.WOOD,200),need(Rustcraft.METAL,75),need(RustResources.ROPE,2)),
        recipe("Гвоздомёт","Оружие",Weapons.NAILGUN,1,need(Rustcraft.METAL,75),need(local.rustcraft.mining.Mining.SCRAP,15)),
        recipe("Деревянная стрела","Боеприпасы",local.rustcraft.weapon.AmmoType.WOODEN_ARROW.item(),2,need(Rustcraft.WOOD,25),need(Rustcraft.STONES,10)),
        recipe("Костяная стрела","Боеприпасы",local.rustcraft.weapon.AmmoType.BONE_ARROW.item(),2,need(Rustcraft.WOOD,25),need(local.rustcraft.mining.Mining.BONE_FRAGMENTS,10)),
        recipe("Огненная стрела","Боеприпасы",local.rustcraft.weapon.AmmoType.FIRE_ARROW.item(),5,need(Rustcraft.WOOD,20),need(RustResources.FUEL,10),need(RustResources.CLOTH,2)),
        recipe("Скоростная стрела","Боеприпасы",local.rustcraft.weapon.AmmoType.HV_ARROW.item(),2,need(Rustcraft.WOOD,20),need(Rustcraft.METAL,5)),
        recipe("Пистолетный патрон","Боеприпасы",local.rustcraft.weapon.AmmoType.PISTOL.item(),4,need(Rustcraft.METAL,10),need(RustResources.GUNPOWDER,5)),
        recipe("Скоростной пистолетный патрон","Боеприпасы",local.rustcraft.weapon.AmmoType.PISTOL_HV.item(),3,need(Rustcraft.METAL,10),need(RustResources.GUNPOWDER,10)),
        recipe("Зажигательный пистолетный патрон","Боеприпасы",local.rustcraft.weapon.AmmoType.PISTOL_FIRE.item(),3,need(Rustcraft.METAL,10),need(RustResources.GUNPOWDER,10),need(RustResources.SULFUR,5)),
        recipe("Гвозди","Боеприпасы",local.rustcraft.weapon.AmmoType.NAILS.item(),5,need(Rustcraft.METAL,8)),
        recipe("Каменный топор","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.STONE_HATCHET),1,need(Rustcraft.WOOD,200),need(Rustcraft.STONES,100)),
        recipe("Каменная кирка","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.STONE_PICKAXE),1,need(Rustcraft.WOOD,200),need(Rustcraft.STONES,100)),
        recipe("Металлический топор","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.METAL_HATCHET),1,need(Rustcraft.WOOD,100),need(Rustcraft.METAL,75)),
        recipe("Металлическая кирка","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.METAL_PICKAXE),1,need(Rustcraft.WOOD,100),need(Rustcraft.METAL,125)),
        recipe("Ледоруб","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.SALVAGED_ICEPICK),1,need(local.rustcraft.mining.Mining.METAL_BLADE,5),need(RustResources.PIPE,1)),
        recipe("МВК топор","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.SALVAGED_AXE),1,need(local.rustcraft.mining.Mining.METAL_BLADE,5),need(RustResources.PIPE,1)),
        recipe("Камень","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.ROCK),1,need(Rustcraft.STONES,10)),
        recipe("Факел","Инструменты",local.rustcraft.mining.Mining.tool(local.rustcraft.mining.ToolType.TORCH),1,need(Rustcraft.WOOD,30),need(RustResources.CLOTH,1),need(RustResources.FUEL,1)),
        recipe("Маленький деревянный ящик","Конструкции",Storage.SMALL,1,need(Rustcraft.WOOD,100)),
        recipe("Большой деревянный ящик","Конструкции",Storage.LARGE,1,need(Rustcraft.WOOD,250),need(Rustcraft.METAL,50)),
        recipe("Разрывные патроны 5.56","Боеприпасы",local.rustcraft.weapon.AmmoType.RIFLE_EXPLOSIVE.item(),2,need(Rustcraft.METAL,10),need(RustResources.GUNPOWDER,20),need(RustResources.SULFUR,10)),
        recipe("Спальный мешок","Конструкции",local.rustcraft.survival.Survival.BAG,1,need(RustResources.CLOTH,30)),
        recipe("Деревянная баррикада","Конструкции",local.rustcraft.survival.Survival.BARRICADE,1,need(Rustcraft.WOOD,250)),
        recipe("Бинт","Медицина",local.rustcraft.medical.Medical.BANDAGE,1,need(RustResources.CLOTH,4)),
        recipe("Медицинский шприц","Медицина",local.rustcraft.medical.Medical.SYRINGE,1,need(RustResources.CLOTH,15),need(Rustcraft.METAL,10),need(RustResources.FUEL,10)),
        recipe("Печь","Конструкции",Furnaces.SMALL,1,need(Rustcraft.STONES,200),need(Rustcraft.WOOD,100),need(RustResources.FUEL,50)),
        recipe("Большая печь","Конструкции",Furnaces.LARGE,1,need(Rustcraft.STONES,500),need(Rustcraft.WOOD,600),need(RustResources.FUEL,75)),
        recipe("Деревянная лестница","Конструкции",Furnaces.LADDER,1,need(Rustcraft.WOOD,300),need(RustResources.ROPE,3))
    );
    public static final class Job {
        public UUID id=UUID.randomUUID();public final int recipe;public int ticks;public final boolean paid;
        public List<Ingredient> reserved;public Item output;public int count;
        public Job(int recipe,int ticks,boolean paid){this.recipe=recipe;this.ticks=ticks;this.paid=paid;var r=RECIPES.get(recipe);reserved=r.ingredients;output=r.output;count=r.count;}
        public net.minecraft.nbt.NbtCompound nbt(){var n=new net.minecraft.nbt.NbtCompound();n.putUuid("id",id);n.putInt("recipe",recipe);n.putInt("ticks",ticks);n.putBoolean("paid",paid);n.putString("output",net.minecraft.registry.Registries.ITEM.getId(output).toString());n.putInt("count",count);var inputs=new net.minecraft.nbt.NbtList();for(var i:reserved){var input=new net.minecraft.nbt.NbtCompound();input.putString("item",net.minecraft.registry.Registries.ITEM.getId(i.item).toString());input.putInt("count",i.count);inputs.add(input);}n.put("reserved",inputs);return n;}
        public static Job read(net.minecraft.nbt.NbtCompound n){
            var job=new Job(n.getInt("recipe"),Math.max(1,n.getInt("ticks")),n.getBoolean("paid"));
            if(n.containsUuid("id"))job.id=n.getUuid("id");
            if(n.contains("reserved")){var inputs=new ArrayList<Ingredient>();for(var input:n.getList("reserved",10)){var data=(net.minecraft.nbt.NbtCompound)input;var id=net.minecraft.util.Identifier.tryParse(data.getString("item"));if(id!=null&&net.minecraft.registry.Registries.ITEM.containsId(id))inputs.add(need(net.minecraft.registry.Registries.ITEM.get(id),Math.clamp(data.getInt("count"),1,5000)));}job.reserved=List.copyOf(inputs);var id=net.minecraft.util.Identifier.tryParse(n.getString("output"));if(id!=null&&net.minecraft.registry.Registries.ITEM.containsId(id)){job.output=net.minecraft.registry.Registries.ITEM.get(id);job.count=Math.clamp(n.getInt("count"),1,100);}}
            else {job.reserved=legacyIngredients(job.recipe);if(job.recipe==14)job.count=4;}
            return job;
        }
    }
    // Only used to refund already-paid 0.7.0 queues faithfully when loading an older save.
    private static List<Ingredient> legacyIngredients(int index){return switch(index){
        case 8->List.of(need(Rustcraft.HQM,40),need(Items.IRON_INGOT,4));
        case 9->List.of(need(Items.GUNPOWDER,150),need(Rustcraft.METAL,100),need(Items.IRON_INGOT,2));
        case 10->List.of(need(Items.GUNPOWDER,240),need(Items.STRING,1),need(Rustcraft.METAL,80));
        case 11->List.of(need(Items.GUNPOWDER,1000),need(Rustcraft.METAL,200),need(Items.STRING,5),need(Items.REDSTONE,2));
        case 12->List.of(need(Rustcraft.HQM,50),need(Rustcraft.WOOD,200),need(Items.IRON_INGOT,4));
        case 13->List.of(need(Rustcraft.METAL,450),need(Rustcraft.WOOD,250),need(Items.IRON_INGOT,4));
        case 14->List.of(need(Rustcraft.METAL,10),need(Items.GUNPOWDER,5));
        default->RECIPES.get(index).ingredients;};}
    public static boolean available(int index){return index>=0&&index<RECIPES.size()&&(index<15||index>18);}
    public static int seconds(int index){return switch(index){case 51,53->30;case 52->40;case 49->5;case 50->10;case 44->15;case 48->25;case 45,47->30;case 46->3;case 0->2;case 1,10,20->5;case 2,11,13->30;case 8->60;case 12->45;case 9->10;case 14,19->2;case 21->10;case 15,16,17,18->1;case 23,25,26,38,39,40,41,43->30;case 24,27->10;case 28,29,30,31,32,33,34->3;case 35->2;case 42->5;default->15;};}
    public static void sync(ServerPlayerEntity p){if(net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p,CraftStatus.ID))net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,new CraftStatus(((RustCraftQueue)p).rustcraft$craftQueue().stream().map(j->new CraftStatus.Entry(j.recipe,j.ticks,j.id)).toList()));}
    public static void tick(ServerPlayerEntity p){
        if(!p.isAlive()||local.rustcraft.combat.Combat.down(p))return;
        var queue=((RustCraftQueue)p).rustcraft$craftQueue();if(!queue.isEmpty()){
            var job=queue.getFirst();if(--job.ticks<=0){var stack=new ItemStack(job.output,job.count);if(stack.isOf(Raids.LAUNCHER))Raids.rounds(stack,0);p.getInventory().offerOrDrop(stack);queue.removeFirst();p.currentScreenHandler.sendContentUpdates();sync(p);}
        }if(p.age%20==0)sync(p);
    }
    public static void cancel(ServerPlayerEntity p,int index){var queue=((RustCraftQueue)p).rustcraft$craftQueue();if(index<0||index>=queue.size())return;var job=queue.remove(index);if(job.paid)for(var ingredient:job.reserved)p.getInventory().offerOrDrop(new ItemStack(ingredient.item,ingredient.count));p.currentScreenHandler.sendContentUpdates();sync(p);}
    public static void move(ServerPlayerEntity p,UUID id,boolean cancel){
        var queue=((RustCraftQueue)p).rustcraft$craftQueue();for(int i=0;i<queue.size();i++)if(queue.get(i).id.equals(id)){if(cancel)cancel(p,i);else if(i>0){var job=queue.remove(i);queue.addFirst(job);sync(p);}return;}
    }
    public static void craft(ServerPlayerEntity p,int index){
        if(!available(index)||((RustCraftQueue)p).rustcraft$craftQueue().size()>=32)return;var recipe=RECIPES.get(index);
        for(var input:recipe.ingredients)if(!Construction.canAfford(p,input.item,input.count)){p.sendMessage(Text.literal("Не хватает материалов для: "+recipe.name),true);return;}
        for(var input:recipe.ingredients)Construction.pay(p,input.item,input.count);
        ((RustCraftQueue)p).rustcraft$craftQueue().add(new Job(index,seconds(index)*20,!p.isCreative()));p.getInventory().markDirty();p.currentScreenHandler.sendContentUpdates();sync(p);
    }
}
