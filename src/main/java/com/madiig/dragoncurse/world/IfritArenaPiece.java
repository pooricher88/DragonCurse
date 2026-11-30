package com.madiig.dragoncurse.world;

import com.madiig.dragoncurse.entity.MegaIfrit;
import com.madiig.dragoncurse.entity.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/**
 * Нова кімната Пекельної фортеці: прихована зала Мега Іфрита під центральним перехрестям.
 * Вхід — драбина в центрі стартового мосту фортеці.
 */
public class IfritArenaPiece extends StructurePiece {
    private static final int HALF = 10;
    private static final int HEIGHT = 11;
    private final int sx, sz, floorTop, fy;

    public IfritArenaPiece(int sx, int sz, int floorTop, int fy) {
        super(ModStructures.IFRIT_ARENA, 0, makeBox(sx, sz, floorTop, fy));
        this.sx = sx;
        this.sz = sz;
        this.floorTop = floorTop;
        this.fy = fy;
    }

    public IfritArenaPiece(CompoundTag tag) {
        super(ModStructures.IFRIT_ARENA, tag);
        this.sx = tag.getInt("sx");
        this.sz = tag.getInt("sz");
        this.floorTop = tag.getInt("ft");
        this.fy = tag.getInt("fy");
    }

    private static BoundingBox makeBox(int sx, int sz, int floorTop, int fy) {
        int cz = sz + 7;
        return new BoundingBox(sx - HALF, fy, cz - HALF, sx + HALF, Math.max(floorTop, fy + HEIGHT), cz + HALF);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putInt("sx", sx);
        tag.putInt("sz", sz);
        tag.putInt("ft", floorTop);
        tag.putInt("fy", fy);
    }

    private void put(WorldGenLevel level, BoundingBox chunkBox, int x, int y, int z, BlockState state) {
        BlockPos p = new BlockPos(x, y, z);
        if (chunkBox.isInside(p)) level.setBlock(p, state, 2);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunkPos, BlockPos pivot) {
        int cx = sx, cz = sz + 7;
        int minX = cx - HALF, maxX = cx + HALF, minZ = cz - HALF, maxZ = cz + HALF;
        int top = fy + HEIGHT;
        BlockState bricks = Blocks.NETHER_BRICKS.defaultBlockState();
        BlockState red = Blocks.RED_NETHER_BRICKS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        // кімната
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (x < box.minX() || x > box.maxX() || z < box.minZ() || z > box.maxZ()) continue;
                int dx = x - cx, dz = z - cz;
                double dist = Math.sqrt(dx * dx + dz * dz);
                boolean edge = x == minX || x == maxX || z == minZ || z == maxZ;
                for (int y = fy; y <= top; y++) {
                    BlockState s;
                    if (y == fy) {
                        s = (dist >= 5.5 && dist < 7) ? red : (dist < 2.5 ? Blocks.CHISELED_NETHER_BRICKS.defaultBlockState() : bricks);
                    } else if (y == top) {
                        s = (!edge && Math.floorMod(dx, 4) == 0 && Math.floorMod(dz, 4) == 0) ? Blocks.GLOWSTONE.defaultBlockState() : bricks;
                    } else if (edge) {
                        s = (y == fy + 3 && (Math.floorMod(dx, 5) == 0 || Math.floorMod(dz, 5) == 0))
                                ? Blocks.CRACKED_NETHER_BRICKS.defaultBlockState() : bricks;
                    } else {
                        s = air;
                    }
                    put(level, box, x, y, z, s);
                }
            }
        }

        // колони з лампами душ
        int[][] pillars = {{-6, -6}, {6, -6}, {-6, 6}, {6, 6}};
        for (int[] pl : pillars) {
            int px = cx + pl[0], pz = cz + pl[1];
            for (int y = fy + 1; y < top; y++) put(level, box, px, y, pz, Blocks.RED_NETHER_BRICKS.defaultBlockState());
            put(level, box, px + Integer.signum(pl[0]) * -1, fy + 1, pz, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        // вогонь душ у кутах
        int[][] corners = {{minX + 1, minZ + 1}, {maxX - 1, minZ + 1}, {minX + 1, maxZ - 1}, {maxX - 1, maxZ - 1}};
        for (int[] c : corners) {
            put(level, box, c[0], fy, c[1], Blocks.SOUL_SOIL.defaultBlockState());
            put(level, box, c[0], fy + 1, c[1], Blocks.SOUL_FIRE.defaultBlockState());
        }

        // шахта з драбиною від мосту фортеці вниз до зали
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
        for (int y = fy + 1; y <= floorTop; y++) {
            if (y > top) {
                for (int ox = -1; ox <= 1; ox++)
                    for (int oz = -1; oz <= 1; oz++)
                        if (ox != 0 || oz != 0) put(level, box, sx + ox, y, sz + oz, bricks);
            } else {
                put(level, box, sx, y, sz - 1, bricks);
            }
            put(level, box, sx, y, sz, ladder);
        }
        // лампи біля входу нагорі
        put(level, box, sx + 2, floorTop + 1, sz, Blocks.SOUL_LANTERN.defaultBlockState());
        put(level, box, sx - 2, floorTop + 1, sz, Blocks.SOUL_LANTERN.defaultBlockState());

        // бос
        BlockPos center = new BlockPos(cx, fy + 1, cz);
        if (box.isInside(center)) {
            MegaIfrit ifrit = ModEntities.MEGA_IFRIT.create(level.getLevel());
            if (ifrit != null) {
                ifrit.moveTo(cx + 0.5, fy + 2, cz + 0.5, 0f, 0f);
                ifrit.setHome(center);
                ifrit.setPersistenceRequired();
                ifrit.finalizeSpawn(level, level.getCurrentDifficultyAt(center), MobSpawnType.STRUCTURE, null, null);
                level.addFreshEntity(ifrit);
            }
        }
    }
}
