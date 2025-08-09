package net.lightglow.regioned.region;

import net.minecraft.registry.RegistryKey;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;

public class ChunkPosWithDim {
    public int x;
    public int z;
    public String dimension;

    public ChunkPosWithDim(int x, int z, String dimension){
        this.x = x;
        this.z = z;
        this.dimension = dimension;
    }

    public static ChunkPosWithDim from(ChunkPos pos, RegistryKey<World> dimKey){
        return new ChunkPosWithDim(pos.x, pos.z, dimKey.getValue().toString());
    }
}
