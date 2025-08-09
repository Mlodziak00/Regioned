package net.lightglow.regioned.region;

import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.lightglow.regioned.Regioned;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.List;
import java.util.UUID;

public class RegionProtection {
    public static void init(){
        PlayerBlockBreakEvents.BEFORE.register((world, playerEntity, blockPos, blockState, blockEntity) ->
                canPlayerModify(playerEntity, blockPos, world));

        UseBlockCallback.EVENT.register((playerEntity, world, hand, blockHitResult) -> {
            if (world.isClient()) return ActionResult.PASS;

            BlockPos pos = blockHitResult.getBlockPos().offset(blockHitResult.getSide());

            if (!playerEntity.getStackInHand(hand).isEmpty()){
                return canPlayerModify(playerEntity, pos, world) ? ActionResult.PASS : ActionResult.FAIL;
            }
            return ActionResult.PASS;
        });
    }

    public static boolean canPlayerModify(PlayerEntity player, BlockPos pos, World world){
        if (player.isCreative()) return true;

        RegionData regionData = RegionManager.getRegionAt(pos, world.getRegistryKey());
        if (regionData == null){
            return false;
        }

        UUID playerId = player.getUuid();

        if (playerId.equals(regionData.owner)) return true;
        for (UUID member : regionData.members) {
            if (member.equals(playerId)) return true;
        }

        return false;
    }

}
