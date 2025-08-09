package net.lightglow.regioned.region;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RegionData {
    public String name;
    public boolean buyable = false;
    public int price = 0;
    public int maxMembers = 0;
    public int minHeight = 0;
    public int maxHeight = 256;
    public List<ChunkPosWithDim> chunks = new ArrayList<>();
    public UUID owner = null;
    public List<UUID> members = new ArrayList<>();

    public RegionData(String name){
        this.name = name;
    }
}
