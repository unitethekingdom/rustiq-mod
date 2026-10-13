package local.rustcraft.client;

import local.rustcraft.*;
import local.rustcraft.build.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.fabricmc.fabric.api.resource.*;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.render.*;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.util.InputUtil;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import org.lwjgl.glfw.GLFW;

public final class RustcraftClient implements ClientModInitializer {
    public static PieceKind kind=PieceKind.FOUNDATION;
    public static Grade grade=Grade.WOOD;
    public static int rotation;private static boolean tutorialDisabled;
    public static void sendSelection() { if(ClientPlayNetworking.canSend(SelectionPayload.ID))ClientPlayNetworking.send(new SelectionPayload(kind.ordinal(),rotation,grade.ordinal())); }
    @Override public void onInitializeClient() {
        TeamClient.register();
        MultiplayerClientQA.register();
        local.rustcraft.donor.FxSprites.TYPES.forEach((key,type)->net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry.getInstance().register(type,sprites->{local.rustcraft.client.donor.FxManager.SPRITES.put(key,sprites);return (p,w,x,y,z,vx,vy,vz)->null;}));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(c->{if(c.world!=null)for(var e:c.world.getEntities())if(e instanceof local.rustcraft.raid.RaidEntity r&&r.kind()==local.rustcraft.raid.RaidKind.ROCKET)local.rustcraft.client.donor.FxManager.rocketTick(r);local.rustcraft.client.donor.FxManager.tick(c);});
        Fixes0819ClientQA.register();Menu0815ClientQA.register();Menu0816ClientQA.register();Icons0817ClientQA.register();
        BuildEffects.register();MedicalClient.register();GroundLootClient.register();RustInputGuard.register();DemoWorld.register();EquipClient.register();CombatClient.register();SurvivalClient.register();
        WeaponClient.register();MiningClient.register();ExpansionClientQA.register();FixesClientQA.register();DoorClient.register();ItemLighting.register();ToolClient.register();RaidClient.register();
        RustUi.register();RustVitalsClient.register();RustUiAudio.register();RustInventoryMode.register();RustInteraction.register();RustBindings.register();RustFreelook.register();
        net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Rustcraft.PLAN,WeaponModels::item);
        net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry.INSTANCE.register(Rustcraft.HAMMER,WeaponModels::item);
        BuiltinItemRendererRegistry.INSTANCE.register(local.rustcraft.weapon.AmmoType.RIFLE_EXPLOSIVE.item(),RaidClient::item);
        for(var medicine:new net.minecraft.item.Item[]{local.rustcraft.medical.Medical.SYRINGE,local.rustcraft.medical.Medical.BANDAGE})BuiltinItemRendererRegistry.INSTANCE.register(medicine,WeaponModels::item);
        for(var gun:local.rustcraft.weapon.Weapons.ALL)BuiltinItemRendererRegistry.INSTANCE.register(gun,WeaponModels::item);
        for(var tool:local.rustcraft.mining.Mining.TOOLS.values())BuiltinItemRendererRegistry.INSTANCE.register(tool,WeaponModels::item);
        EntityRendererRegistry.register(local.rustcraft.mining.Mining.ORE,ExpansionRenderers.Ore::new);
        EntityRendererRegistry.register(local.rustcraft.weapon.RustProjectileEntity.TYPE,ExpansionRenderers.Projectile::new);EntityRendererRegistry.register(local.rustcraft.weapon.BulletEntity.TYPE,ExpansionRenderers.Bullet::new);
        BlockEntityRendererFactories.register(Rustcraft.PIECE_ENTITY,PieceRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(BuildStatus.ID,(payload,context)->context.client().execute(()->{
            var world=context.client().world;if(world==null)return;var piece=Construction.resolve(world,new BuildPiece.Link(payload.id(),payload.root()));if(piece==null)return;
            for(var cell:piece.cells().keySet())if(world.getBlockEntity(Construction.block(cell)) instanceof BuildPieceEntity be){var copy=be.get(payload.id());if(copy!=null){copy.grade=Grade.values()[Math.clamp(payload.grade(),0,Grade.values().length-1)];copy.health=payload.health();copy.stability=payload.stability();}}
        }));
        ClientPlayNetworking.registerGlobalReceiver(RemovalPayload.ID,(payload,context)->context.client().execute(()->{
            var world=context.client().world;if(world==null)return;var pos=payload.center();
            for(var cell:net.minecraft.util.math.BlockPos.iterate(pos.add(-6,-4,-6),pos.add(6,6,6)))
                if(world.getBlockEntity(cell) instanceof BuildPieceEntity be&&be.pieces.removeIf(p->p.id.equals(payload.piece()))){
                    be.invalidateShape();
                    if(be.pieces.isEmpty())world.setBlockState(cell,net.minecraft.block.Blocks.AIR.getDefaultState(),net.minecraft.block.Block.NOTIFY_LISTENERS);
                    else world.updateListeners(cell,be.getCachedState(),be.getCachedState(),net.minecraft.block.Block.NOTIFY_LISTENERS);
                }
        }));
        var menu=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.menu",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,"category.rustcraft"));
        var rotate=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.rotate",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_R,"category.rustcraft"));
        var material=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.grade",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_UNKNOWN,"category.rustcraft"));
        var inspect=KeyBindingHelper.registerKeyBinding(new KeyBinding("key.rustcraft.inspect",InputUtil.Type.KEYSYM,GLFW.GLFW_KEY_N,"category.rustcraft"));
        ClientPlayConnectionEvents.JOIN.register((handler,sender,client) -> { kind=PieceKind.FOUNDATION; rotation=0; grade=Grade.WOOD; sendSelection(); });
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override public Identifier getFabricId() { return Rustcraft.id("models"); }
            @Override public void reload(ResourceManager manager) { RustiqTheme.clear();RustModels.clear();RustModels.warm(); AddonModels.clear();DonorViewPlacement.clear();local.rustcraft.client.donor.FxManager.clear(); }
        });
        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleResourceReloadListener<Object>(){
            public Identifier getFabricId(){return Rustcraft.id("prepared_weapons");}
            public java.util.concurrent.CompletableFuture<Object> load(ResourceManager manager,net.minecraft.util.profiler.Profiler profiler,java.util.concurrent.Executor executor){return java.util.concurrent.CompletableFuture.supplyAsync(()->WeaponModels.prepare(manager),executor);}
            public java.util.concurrent.CompletableFuture<Void> apply(Object data,ResourceManager manager,net.minecraft.util.profiler.Profiler profiler,java.util.concurrent.Executor executor){return java.util.concurrent.CompletableFuture.runAsync(()->WeaponModels.install(data),executor);}
        });
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            RustCameraPolicy.tick(client);
            if(client.player==null)return;
            if(!tutorialDisabled){client.getTutorialManager().setStep(net.minecraft.client.tutorial.TutorialStep.NONE);tutorialDisabled=true;}
            while(inspect.wasPressed())if(WeaponClient.holding(client)&&!WeaponClient.reloading)WeaponClient.play("inspect");else if(RaidClient.launcher(client)&&!RaidClient.reloading)RaidClient.play("inspect");else if(MiningClient.holding(client)&&ToolClient.ready())ToolClient.play("inspect");
            boolean held=client.player.getMainHandStack().isOf(Rustcraft.PLAN)||client.player.getMainHandStack().isOf(Rustcraft.HAMMER);
            while(menu.wasPressed())if(held)ClientActions.open(false);
            ReloadInput.tick(client,rotate);
            while(rotate.wasPressed())if(client.currentScreen==null){if(SurvivalClient.holding(client))SurvivalClient.rotation=(SurvivalClient.rotation+1)%4;}
            while(material.wasPressed())if(held) { grade=Grade.values()[(grade.ordinal()+1)%Grade.values().length]; sendSelection(); client.player.sendMessage(Text.literal("Улучшение: "+grade.label),true); }
        });
        HudRenderCallback.EVENT.register((ctx,tick) -> {
            var client=MinecraftClient.getInstance(); if(client.player==null || client.options.hudHidden||client.currentScreen!=null)return;
            if(client.player.getMainHandStack().isOf(Rustcraft.PLAN)||client.player.getMainHandStack().isOf(Rustcraft.HAMMER)) {
                int y=ctx.getScaledWindowHeight()-66,w=ctx.getScaledWindowWidth();
                boolean plan=client.player.getMainHandStack().isOf(Rustcraft.PLAN);
                RustUi.centerFit(ctx,plan?kind.label+" В· "+kind.woodCost+" дерева":"Молоток",w/2,y,Math.max(100,w-224),0xffe8cf9c);
                RustUi.centerFit(ctx,plan?"ЛКМ: построить · удерживай ПКМ: детали":"ПКМ: улучшить / повернуть / снести · ЛКМ: ремонт",w/2,y+12,Math.max(100,w-224),0xffeeeeee);
            }
            if(client.world!=null) {
                var piece=client.player.getMainHandStack().isOf(Rustcraft.HAMMER)?Construction.hammerTarget(client.world,client.player):client.crosshairTarget instanceof BlockHitResult hit?Construction.pick(client.world,hit.getBlockPos(),hit.getPos()):null;
                if(piece!=null){if(RustUi.showStructureHealth(piece.door!=null?piece.door.health:piece.health,piece.door!=null?piece.door.material.health:piece.grade.maxHealth))RustUi.structureHealth(ctx,piece.door!=null?piece.door.health:piece.health,piece.door!=null?piece.door.material.health:piece.grade.maxHealth);if(piece.door==null&&client.player.getMainHandStack().isOf(Rustcraft.HAMMER))RustUi.centerFit(ctx,"СТАБИЛЬНОСТЬ · "+Math.round(piece.stability*100)+"%",ctx.getScaledWindowWidth()/2,ctx.getScaledWindowHeight()/2-23,160,RustUi.WHITE);if(piece.door!=null)RustUi.actionHint(ctx,piece.door.open?"ЗАКРЫТЬ":"ОТКРЫТЬ");}
            }
        });
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context,hit) -> !(hit instanceof BlockHitResult block && context.world().getBlockEntity(block.getBlockPos()) instanceof BuildPieceEntity));
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            var client=MinecraftClient.getInstance();
            if(client.player==null || client.world==null || !client.player.getMainHandStack().isOf(Rustcraft.PLAN) || client.currentScreen!=null)return;
            var placement=local.rustcraft.donor.building.DonorConstruction.target(client.player,kind,rotation,context.tickCounter().getTickDelta(false));if(placement==null)return;
            boolean valid=Construction.rejection(client.world,client.player,placement)==null && Construction.canAfford(client.player,Rustcraft.WOOD,kind.woodCost);
            var matrices=context.matrixStack(); if(matrices==null || context.consumers()==null)return;
            var camera=context.camera().getPos(); matrices.push(); matrices.translate(placement.pose().x()-camera.x,placement.pose().y()-camera.y,placement.pose().z()-camera.z);
            if(kind.donorGeometry())DonorBuildingModels.render(kind,Grade.TWIG,placement.pose(),client.world,null,matrices,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,valid?0x6600ffaa:0x66ff3344);
            else RustModels.render(kind,Grade.TWIG,placement.pose().yaw(),matrices,context.consumers(),LightmapTextureManager.MAX_LIGHT_COORDINATE,OverlayTexture.DEFAULT_UV,valid?0x6600ffaa:0x66ff3344);
            matrices.pop();
        });
    }
}
