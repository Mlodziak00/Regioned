package net.lightglow.regioned.region;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.lightglow.regioned.Regioned;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.WorldSavePath;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RegionManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, RegionData> REGIONS = new HashMap<>();
    private static Path regionsFilePath;

    public static void init(){
        ServerLifecycleEvents.SERVER_STARTING.register(server ->{
            regionsFilePath = server.getSavePath(WorldSavePath.ROOT).resolve("regions.json");
            loadRegions();
        });

        ServerLifecycleEvents.SERVER_STOPPING.register(server ->{
            saveRegions();
        });
    }

    public static Map<String, RegionData> getRegions(){
        return REGIONS;
    }
    public static RegionData getRegion(String name){
        return REGIONS.get(name.toLowerCase());
    }

    public static void addRegion(RegionData region){
        REGIONS.put(region.name.toLowerCase(), region);
        saveRegions();
    }

    public static void removeRegion(String name){
        REGIONS.remove(name.toLowerCase());
        saveRegions();
    }

    public static RegionData getRegionAt(BlockPos pos, RegistryKey<World> dimension){
        for (RegionData region : RegionManager.getRegions().values()){
            Regioned.LOGGER.info(region.name);
            for (ChunkPosWithDim chunkPosWithDim : region.chunks){
                if (chunkPosWithDim.dimension.equals(dimension)) continue;
                int chunkStartX = chunkPosWithDim.x << 4;
                int chunkStartZ = chunkPosWithDim.z << 4;
                int chunkEndX = chunkStartX + 15;
                int chunkEndZ = chunkStartZ + 15;

                boolean insideX = pos.getX() >= chunkStartX && pos.getX() <= chunkEndX;
                boolean insideZ = pos.getZ() >= chunkStartZ && pos.getZ() <= chunkEndZ;
                boolean insideY = pos.getY() >= region.minHeight && pos.getY() <= region.maxHeight;
                if (insideX && insideZ && insideY) {
                    return region;
                }
            }
        }
        return null;
    }

    public static boolean isPlayerOwner(UUID playerId) {
        for (RegionData region : REGIONS.values()) {
            if (playerId.equals(region.owner)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isPlayerMember(UUID playerId) {
        for (RegionData region : REGIONS.values()) {
            if (region.members.contains(playerId)) {
                return true;
            }
        }
        return false;
    }

    public static void saveRegions(){
        try {
            File file = regionsFilePath.toFile();
            if (!file.exists()){
                file.createNewFile();
            }
            try (FileWriter writer = new FileWriter(file)){
                GSON.toJson(REGIONS, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void loadRegions(){
        try {
            File file = regionsFilePath.toFile();
            if (!file.exists()){
                saveRegions();
                return;
            }
            try (FileReader reader = new FileReader(file)){
                Map<String, RegionData> loaded = GSON.fromJson(reader, new TypeToken<Map<String, RegionData>>() {}.getType());
                if (loaded != null){
                    REGIONS.clear();
                    REGIONS.putAll(loaded);
                }
            }
        }catch (Exception e){
            e.printStackTrace();
        }
    }
}
