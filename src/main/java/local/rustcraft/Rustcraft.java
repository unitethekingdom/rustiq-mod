package local.rustcraft;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.player.AttackBlockCallback;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.item.*;
import net.minecraft.registry.*;
import net.minecraft.server.command.CommandManager;
import net.minecraft.text.Text;
import net.minecraft.util.*;
import local.rustcraft.weapon.Weapons;

public final class Rustcraft implements ModInitializer {
    public static final BuildPieceBlock PIECE = Registry.register(Registries.BLOCK,id("piece"),new BuildPieceBlock(AbstractBlock.Settings.create().strength(-1,3600000).nonOpaque().dynamicBounds().suffocates((s,w,p) -> false).blockVision((s,w,p) -> false)));
    public static final BlockEntityType<BuildPieceEntity> PIECE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,id("piece"),FabricBlockEntityTypeBuilder.create(BuildPieceEntity::new,PIECE).build());
    public static final Item PLAN = item("building_plan",new Item(new Item.Settings().maxCount(1)) {
        @Override public ActionResult useOnBlock(ItemUsageContext ctx) { return ActionResult.PASS; }
    });
    public static final Item HAMMER = item("hammer",new Item(new Item.Settings().maxCount(1)) {
        @Override public ActionResult useOnBlock(ItemUsageContext ctx) { return ActionResult.PASS; }
    });
    public static final Item WOOD = item("wood",new Item(new Item.Settings().maxCount(1000)));
    public static final Item STONES = item("stones",new Item(new Item.Settings().maxCount(1000)));
    public static final Item METAL = item("metal_fragments",new Item(new Item.Settings().maxCount(1000)));
    public static final Item HQM = item("high_quality_metal",new Item(new Item.Settings().maxCount(100)));
    public static Identifier id(String path) { return Identifier.of("rustcraft",path); }
    private static Item item(String name,Item item) { return Registry.register(Registries.ITEM,id(name),item); }
    @Override public void onInitialize() {
        local.rustcraft.team.Teams.register();
        local.rustcraft.team.TeamChat.register();
        local.rustcraft.server.LocalServer.register();
        local.rustcraft.server.MultiplayerServerQA.register();
        local.rustcraft.raid.RustResources.register();
        local.rustcraft.loot.GroundLoot.register();Sandbox.register();local.rustcraft.combat.Combat.register();local.rustcraft.input.InventoryTransfer.register();
        Weapons.register();local.rustcraft.medical.Medical.register();
        local.rustcraft.mining.Mining.register();
        local.rustcraft.build.Stability.register();local.rustcraft.raid.Furnaces.register();local.rustcraft.raid.Raids.register();local.rustcraft.survival.Survival.register();local.rustcraft.raid.LootWorld.register();
        local.rustcraft.donor.FxSprites.register();RustSounds.register();local.rustcraft.door.Doors.register();local.rustcraft.raid.DeployablePickup.register();local.rustcraft.weapon.HeldActionGate.register();local.rustcraft.weapon.ToolActions.register();
        Registry.register(Registries.ITEM_GROUP,id("rustcraft"),FabricItemGroup.builder().displayName(Text.literal("Rustcraft")).icon(() -> new ItemStack(PLAN)).entries((ctx,entries) -> {
            for(var item:new Item[]{local.rustcraft.raid.Furnaces.SMALL,local.rustcraft.raid.Furnaces.LARGE,local.rustcraft.raid.Furnaces.LADDER})entries.add(item);entries.add(PLAN); entries.add(HAMMER); entries.add(WOOD); entries.add(STONES); entries.add(METAL); entries.add(HQM);
            local.rustcraft.raid.RustResources.ALL.forEach(entries::add);
            for(var item:new Item[]{local.rustcraft.door.Doors.WOOD,local.rustcraft.door.Doors.METAL,local.rustcraft.door.Doors.ARMORED,local.rustcraft.door.Doors.DOUBLE_WOOD,local.rustcraft.door.Doors.DOUBLE_METAL,local.rustcraft.door.Doors.DOUBLE_ARMORED,local.rustcraft.door.Doors.KEY_LOCK,local.rustcraft.door.Doors.CODE_LOCK,local.rustcraft.door.Doors.KEY})entries.add(item);
            entries.add(local.rustcraft.medical.Medical.SYRINGE);entries.add(local.rustcraft.medical.Medical.BANDAGE);Weapons.ALL.forEach(entries::add);for(var ammo:local.rustcraft.weapon.AmmoType.values())entries.add(ammo.item());
            local.rustcraft.mining.Mining.TOOLS.values().forEach(entries::add);local.rustcraft.mining.Mining.RESOURCES.forEach(entries::add);
            for(var item:new Item[]{local.rustcraft.raid.Raids.LAUNCHER,local.rustcraft.raid.Raids.ROCKET,local.rustcraft.raid.Raids.C4,local.rustcraft.raid.Raids.SATCHEL,local.rustcraft.raid.Raids.CUPBOARD,local.rustcraft.raid.Storage.SMALL,local.rustcraft.raid.Storage.LARGE,local.rustcraft.survival.Survival.BAG,local.rustcraft.survival.Survival.BARRICADE})entries.add(item);
        }).build());
        PayloadTypeRegistry.playC2S().register(SelectionPayload.ID,SelectionPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(ActionPayload.ID,ActionPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(RemovalPayload.ID,RemovalPayload.CODEC);PayloadTypeRegistry.playS2C().register(BuildStatus.ID,BuildStatus.CODEC);PayloadTypeRegistry.playS2C().register(BuildEffect.ID,BuildEffect.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ActionPayload.ID,(payload,ctx) -> ctx.server().execute(() -> Construction.action(ctx.player(),payload)));
        ServerPlayNetworking.registerGlobalReceiver(SelectionPayload.ID,(payload,ctx) -> ctx.server().execute(() -> Construction.select(ctx.player(),payload)));
        ServerPlayConnectionEvents.DISCONNECT.register((handler,server) -> Construction.forget(handler.player.getUuid()));
        AttackBlockCallback.EVENT.register((player,world,hand,pos,direction) -> {
            if(local.rustcraft.mining.Mining.type(player.getMainHandStack())!=null||Weapons.type(player.getMainHandStack())!=null||player.getMainHandStack().isOf(PLAN)||player.getMainHandStack().isOf(HAMMER))return ActionResult.SUCCESS;
            var hit=player.raycast(player.getBlockInteractionRange(),0,false);
            var root=Construction.pick(world,pos,hit.getPos());
            if (root == null) return ActionResult.PASS;
            // Building damage is handled by Rust tools, weapons and explosives.
            // Never let vanilla creative mining or arbitrary held items demolish it.
            return ActionResult.SUCCESS;
        });
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment) -> dispatcher.register(CommandManager.literal("rustkit").requires(source -> source.hasPermissionLevel(2)).executes(ctx -> {
            var player=ctx.getSource().getPlayerOrThrow();
            player.getInventory().offerOrDrop(new ItemStack(PLAN)); player.getInventory().offerOrDrop(new ItemStack(HAMMER));
            for (Item resource : new Item[]{WOOD,STONES,METAL,HQM}) for(int i=0;i<8;i++) player.getInventory().offerOrDrop(new ItemStack(resource,64));
            player.sendMessage(Text.literal("План: ЛКМ — строить, удерживай ПКМ — детали. Молоток: удерживай ПКМ — улучшить/снести/повернуть, ЛКМ — ремонт."),false);
            return 1;
        })));
        CommandRegistrationCallback.EVENT.register((dispatcher,access,environment) -> dispatcher.register(CommandManager.literal("rustguns").requires(source -> source.hasPermissionLevel(2)).executes(ctx -> {
            var player=ctx.getSource().getPlayerOrThrow();
            for(var gun:Weapons.ALL)player.getInventory().offerOrDrop(new ItemStack(gun));
            for(var ammo:local.rustcraft.weapon.AmmoType.values())player.getInventory().offerOrDrop(new ItemStack(ammo.item(),64));
            player.sendMessage(Text.literal("ЛКМ: огонь; лук: удерживать и отпустить · ПКМ: прицел · R: зарядить · удерживай R: выбор боеприпаса"),false);return 1;
        })));
    }
}
