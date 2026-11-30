package com.madiig.dragoncurse.test;

import com.madiig.dragoncurse.DragonCurse;
import com.madiig.dragoncurse.entity.MegaIfrit;
import com.madiig.dragoncurse.recipe.RecipeRandomizer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.phys.AABB;

/** Автоматична перевірка в CI (змінна оточення DC_SMOKETEST). У звичайній грі не запускається. */
public final class SmokeTest {
    private SmokeTest() {}

    public static boolean enabled() {
        return System.getenv("DC_SMOKETEST") != null;
    }

    public static void runServer(MinecraftServer server) {
        try {
            DragonCurse.LOGGER.info("DC_SMOKE recipes: " + RecipeRandomizer.lastSummary);
            craftingTest(server);
            ServerLevel nether = server.getLevel(Level.NETHER);
            ResourceKey<Structure> key = BuiltinStructures.FORTRESS;
            Structure fortress = server.registryAccess().registryOrThrow(Registries.STRUCTURE).get(key);
            var pair = nether.getChunkSource().getGenerator().findNearestMapStructure(nether,
                    net.minecraft.core.HolderSet.direct(server.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolderOrThrow(key)),
                    BlockPos.ZERO, 50, false);
            if (pair == null) {
                DragonCurse.LOGGER.error("DC_SMOKE_FAIL no fortress found");
            } else {
                BlockPos p = pair.getFirst();
                DragonCurse.LOGGER.info("DC_SMOKE fortress near " + p);
                // примусово генеруємо чанки навколо
                for (int dx = -4; dx <= 4; dx++)
                    for (int dz = -4; dz <= 4; dz++)
                        nether.getChunk((p.getX() >> 4) + dx, (p.getZ() >> 4) + dz, ChunkStatus.FULL, true);
                StructureStart start = nether.getChunk(p).getStartForStructure(fortress);
                if (start == null) { DragonCurse.LOGGER.error("DC_SMOKE_FAIL no start in chunk"); return; }
                boolean arena = false;
                BoundingBox arenaBox = null;
                for (StructurePiece piece : start.getPieces()) {
                    if (piece.getClass().getSimpleName().equals("IfritArenaPiece")) {
                        arena = true;
                        arenaBox = piece.getBoundingBox();
                    }
                }
                DragonCurse.LOGGER.info("DC_SMOKE arena piece present: " + arena + " box=" + arenaBox);
                if (arenaBox != null) {
                    for (int cx = arenaBox.minX() >> 4; cx <= arenaBox.maxX() >> 4; cx++)
                        for (int cz = arenaBox.minZ() >> 4; cz <= arenaBox.maxZ() >> 4; cz++)
                            nether.getChunk(cx, cz, ChunkStatus.FULL, true);
                    BlockPos c = arenaBox.getCenter();
                    nether.setChunkForced(c.getX() >> 4, c.getZ() >> 4, true);
                    arenaCheck = arenaBox;
                    DragonCurse.LOGGER.info("DC_SMOKE arena floor block: " + nether.getBlockState(new BlockPos(c.getX(), arenaBox.minY(), c.getZ())));
                }
            }
            DragonCurse.LOGGER.info("DC_SMOKE_SERVER_OK");
        } catch (Throwable t) {
            DragonCurse.LOGGER.error("DC_SMOKE_FAIL", t);
        }
    }

    private static BoundingBox arenaCheck = null;

    /** Крафт реальним (фейковим) гравцем через верстат і через інвентар 2x2. */
    private static void craftingTest(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        var fp = net.fabricmc.fabric.api.entity.FakePlayer.get(ow);
        var rm = server.getRecipeManager();
        String[] ids = {"minecraft:crafting_table", "minecraft:oak_planks", "minecraft:stick", "minecraft:wooden_pickaxe", "minecraft:stone_pickaxe", "minecraft:furnace", "minecraft:iron_pickaxe", "minecraft:torch", "minecraft:book", "minecraft:ender_eye"};
        for (String id : ids) {
            var opt = rm.byKey(new net.minecraft.resources.ResourceLocation(id));
            if (opt.isEmpty()) { DragonCurse.LOGGER.error("DC_SMOKE_FAIL no recipe " + id); continue; }
            var r = opt.get();
            int w = 3, h = 3;
            var ings = r.getIngredients();
            if (r instanceof net.minecraft.world.item.crafting.ShapedRecipe sr) { w = sr.getWidth(); h = sr.getHeight(); }
            StringBuilder desc = new StringBuilder();
            // 3x3 верстат
            var menu = new net.minecraft.world.inventory.CraftingMenu(1, fp.getInventory(),
                    net.minecraft.world.inventory.ContainerLevelAccess.create(ow, BlockPos.ZERO));
            for (int i = 0; i < ings.size(); i++) {
                var ing = ings.get(i);
                if (ing.isEmpty()) continue;
                int slot;
                if (r instanceof net.minecraft.world.item.crafting.ShapedRecipe) slot = 1 + (i / w) * 3 + (i % w);
                else slot = 1 + i;
                var st = ing.getItems()[0].copy();
                desc.append(st.getItem()).append(' ');
                menu.getSlot(slot).set(st);
            }
            var res = menu.getSlot(0).getItem();
            DragonCurse.LOGGER.info("DC_SMOKE craft table " + id + " [" + desc.toString().trim() + "] -> " + res);
            // 2x2 інвентар
            if (w <= 2 && h <= 2 && ings.size() <= 4) {
                var inv = fp.inventoryMenu;
                for (int i = 1; i <= 4; i++) inv.getSlot(i).set(net.minecraft.world.item.ItemStack.EMPTY);
                for (int i = 0; i < ings.size(); i++) {
                    var ing = ings.get(i);
                    if (ing.isEmpty()) continue;
                    int slot = (r instanceof net.minecraft.world.item.crafting.ShapedRecipe) ? 1 + (i / w) * 2 + (i % w) : 1 + i;
                    inv.getSlot(slot).set(ing.getItems()[0].copy());
                }
                DragonCurse.LOGGER.info("DC_SMOKE craft inv2x2 " + id + " -> " + inv.getSlot(0).getItem());
                for (int i = 1; i <= 4; i++) inv.getSlot(i).set(net.minecraft.world.item.ItemStack.EMPTY);
            }
        }
    }

    public static void countIfrits(MinecraftServer server) {
        ServerLevel nether = server.getLevel(Level.NETHER);
        int n = 0;
        for (var e : nether.getAllEntities()) if (e instanceof MegaIfrit) n++;
        DragonCurse.LOGGER.info("DC_SMOKE mega ifrits loaded: " + n + (arenaCheck != null ? " arena=" + arenaCheck : ""));
        if (arenaCheck != null) {
            var list = nether.getEntitiesOfClass(MegaIfrit.class, AABB.of(arenaCheck).inflate(2));
            DragonCurse.LOGGER.info("DC_SMOKE ifrits in arena: " + list.size());
        }
        server.halt(false);
    }

    @SuppressWarnings("unused")
    private static AABB unused(Blaze b) { return b.getBoundingBox(); }
}
