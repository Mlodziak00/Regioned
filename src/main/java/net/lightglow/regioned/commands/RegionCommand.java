package net.lightglow.regioned.commands;

import com.mojang.authlib.minecraft.MinecraftSessionService;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.lightglow.regioned.region.RegionData;
import net.lightglow.regioned.region.RegionManager;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RegionCommand {
    public static void init(){
        CommandRegistrationCallback.EVENT.register((commandDispatcher, commandRegistryAccess, registrationEnvironment) -> register(commandDispatcher));
    }
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(CommandManager.literal("region")
                // Show information about a Region
                .then(CommandManager.literal("info")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            RegionData region = RegionManager.getRegionAt(player.getBlockPos(), player.getWorld().getRegistryKey());
                            if (region == null) {
                                player.sendMessage(Text.literal("§cYou are not standing in a region."), false);
                                return 0;
                            }
                            player.sendMessage(Text.literal("§aRegion Name: " + region.name), false);
                            player.sendMessage(Text.literal("§aOwner: " + (region.owner != null ? ctx.getSource().getServer().getSessionService().fetchProfile(region.owner, true).profile().getName() : "None")), false);
                            player.sendMessage(Text.literal("§aMembers: " + String.join(", ", getMembers(ctx.getSource().getServer().getSessionService(), region.members))), false);
                            player.sendMessage(Text.literal("§aBuyable: " + region.buyable), false);
                            player.sendMessage(Text.literal("§aPrice: " + region.price), false);
                            player.sendMessage(Text.literal("§aHeight Range: " + region.minHeight + " - " + region.maxHeight), false);
                            return 1;
                        })
                )

                // Buy a region
                .then(CommandManager.literal("buy")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            if (RegionManager.isPlayerOwner(player.getUuid())) {
                                player.sendMessage(Text.literal("§cYou already own a region!"), false);
                                return 0;
                            }

                            if (RegionManager.isPlayerMember(player.getUuid())) {
                                player.sendMessage(Text.literal("§cYou are already a member of a region!"), false);
                                return 0;
                            }

                            RegionData region = RegionManager.getRegionAt(player.getBlockPos(), player.getWorld().getRegistryKey());
                            if (region == null || !region.buyable) {
                                player.sendMessage(Text.literal("§cYou cannot buy this region."), false);
                                return 0;
                            }
                            if (region.owner != null) {
                                player.sendMessage(Text.literal("§cThis region is already owned."), false);
                                return 0;
                            }
                            region.owner = player.getUuid();
                            RegionManager.saveRegions();
                            player.sendMessage(Text.literal("§aYou are now the owner of " + region.name + "!"), false);
                            return 1;
                        })
                )

                // Abandon a Region
                .then(CommandManager.literal("abandon")
                        .executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayer();
                            RegionData region = RegionManager.getRegionAt(player.getBlockPos(), player.getWorld().getRegistryKey());
                            if (region == null || !player.getUuidAsString().equals(region.owner)) {
                                player.sendMessage(Text.literal("§cYou do not own this region."), false);
                                return 0;
                            }
                            region.owner = null;
                            region.members.clear();
                            RegionManager.saveRegions();
                            player.sendMessage(Text.literal("§aYou have abandoned " + region.name + "."), false);
                            return 1;
                        })
                )
                // Add a member to a region
                .then(CommandManager.literal("add-member")
                        .then(CommandManager.argument("player", EntityArgumentType.player())
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    PlayerEntity target = EntityArgumentType.getPlayer(ctx, "player");
                                    RegionData region = RegionManager.getRegionAt(player.getBlockPos(), player.getWorld().getRegistryKey());
                                    if (region == null) {
                                        player.sendMessage(Text.literal("§cThis isn't a region."), false);
                                        return 0;
                                    }
                                    if (RegionManager.isPlayerOwner(target.getUuid())) {
                                        player.sendMessage(Text.literal("§c"+target.getName().getLiteralString() + " already owns a region!"), false);
                                        return 0;
                                    }

                                    if (RegionManager.isPlayerMember(target.getUuid())) {
                                        player.sendMessage(Text.literal("§c"+target.getName().getLiteralString() + " is already a member of a region!"), false);
                                        return 0;
                                    }

                                    region.members.add(target.getUuid());
                                    RegionManager.saveRegions();
                                    player.sendMessage(Text.literal("§aAdded " + target.getName().getLiteralString() + " as a member."), false);
                                    return 1;
                                })
                        )
                )

                // Remove a member from a Region
                .then(CommandManager.literal("remove-member")
                        .then(CommandManager.argument("player", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayerEntity player = ctx.getSource().getPlayer();
                                    String targetName = StringArgumentType.getString(ctx, "player");
                                    RegionData region = RegionManager.getRegionAt(player.getBlockPos(), player.getWorld().getRegistryKey());
                                    if (region == null || !player.getUuidAsString().equals(region.owner)) {
                                        player.sendMessage(Text.literal("§cYou do not own this region."), false);
                                        return 0;
                                    }
                                    region.members.remove(targetName);
                                    RegionManager.saveRegions();
                                    player.sendMessage(Text.literal("§aRemoved " + targetName + " from members."), false);
                                    return 1;
                                })
                        )
                )
        );
    }
    public static List<String> getMembers(MinecraftSessionService sessionService, List<UUID> members){
        List<String> memberList = new ArrayList<>();
        for (UUID member : members){
            memberList.add(sessionService.fetchProfile(member, true).profile().getName());
        }
        return memberList;
    }
}
