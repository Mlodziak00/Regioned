package net.lightglow.regioned.commands;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.lightglow.regioned.region.ChunkPosWithDim;
import net.lightglow.regioned.region.RegionData;
import net.lightglow.regioned.region.RegionManager;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.UUID;

public class RegionAdminCommand {
    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    CommandManager.literal("region-admin")
                            .requires(source -> source.hasPermissionLevel(4))
                            // creates a region
                            .then(CommandManager.literal("create")
                                    .then(CommandManager.argument("name", StringArgumentType.word())
                                            .executes(ctx -> {
                                                String name = StringArgumentType.getString(ctx, "name");
                                                if (RegionManager.getRegion(name) != null) {
                                                    ctx.getSource().sendFeedback(() -> Text.literal("Region '" + name + "' already exists."), false);

                                                    return 0;
                                                }
                                                RegionData newRegion = new RegionData(name);
                                                RegionManager.addRegion(newRegion);
                                                ctx.getSource().sendFeedback(() -> Text.literal("Region '" + name + "' created."), true);
                                                return 1;
                                            })
                                    )
                            )
                            // adds a chunk to a region
                            .then(CommandManager.literal("add")
                                    .then(CommandManager.argument("region", StringArgumentType.word())
                                            .executes(ctx -> {
                                                return addChunkToRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"), null);
                                            })
                                            .then(CommandManager.argument("chunkX", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("chunkZ", IntegerArgumentType.integer())
                                                            .executes(ctx -> {
                                                                return addChunkToRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        new ChunkPosWithDim(
                                                                                IntegerArgumentType.getInteger(ctx, "chunkX"),
                                                                                IntegerArgumentType.getInteger(ctx, "chunkZ"),
                                                                                ctx.getSource().getWorld().getRegistryKey().getValue().toString()
                                                                        ));
                                                            })
                                                            .then(CommandManager.argument("dimension", IdentifierArgumentType.identifier())
                                                                    .executes(ctx -> {
                                                                        String dim = IdentifierArgumentType.getIdentifier(ctx, "dimension").toString();
                                                                        return addChunkToRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                                new ChunkPosWithDim(
                                                                                        IntegerArgumentType.getInteger(ctx, "chunkX"),
                                                                                        IntegerArgumentType.getInteger(ctx, "chunkZ"),
                                                                                        dim
                                                                                ));
                                                                    })
                                                            )
                                                    )
                                            )
                                    )
                            )
                            // removes a chunk from a region
                            .then(CommandManager.literal("remove")
                                    .then(CommandManager.argument("region", StringArgumentType.word())
                                            .executes(ctx -> {
                                                return removeChunkFromRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"), null);
                                            })
                                            .then(CommandManager.argument("chunkX", IntegerArgumentType.integer())
                                                    .then(CommandManager.argument("chunkZ", IntegerArgumentType.integer())
                                                            .executes(ctx -> {
                                                                return removeChunkFromRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        new ChunkPosWithDim(
                                                                                IntegerArgumentType.getInteger(ctx, "chunkX"),
                                                                                IntegerArgumentType.getInteger(ctx, "chunkZ"),
                                                                                ctx.getSource().getWorld().getRegistryKey().getValue().toString()
                                                                        ));
                                                            })
                                                            .then(CommandManager.argument("dimension", IdentifierArgumentType.identifier())
                                                                    .executes(ctx -> {
                                                                        String dim = IdentifierArgumentType.getIdentifier(ctx, "dimension").toString();
                                                                        return removeChunkFromRegion(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                                new ChunkPosWithDim(
                                                                                        IntegerArgumentType.getInteger(ctx, "chunkX"),
                                                                                        IntegerArgumentType.getInteger(ctx, "chunkZ"),
                                                                                        dim
                                                                                ));
                                                                    })
                                                            )
                                                    )
                                            )
                                    )
                            )
                            // delete a region
                            .then(CommandManager.literal("delete")
                                    .then(CommandManager.argument("region", StringArgumentType.word())
                                            .executes(ctx -> {
                                                String name = StringArgumentType.getString(ctx, "region");
                                                if (RegionManager.getRegion(name) == null) {
                                                    ctx.getSource().sendFeedback(() -> Text.literal("Region '" + name + "' does not exist."), false);
                                                    return 0;
                                                }
                                                RegionManager.removeRegion(name);
                                                ctx.getSource().sendFeedback(() -> Text.literal("Region '" + name + "' deleted."), true);
                                                return 1;
                                            })
                                    )
                            )
                            // edits a region
                            .then(CommandManager.literal("edit")
                                    .then(CommandManager.argument("region", StringArgumentType.word())
                                            .then(CommandManager.literal("buyable")
                                                    .then(CommandManager.argument("value", BoolArgumentType.bool())
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "buyable", BoolArgumentType.getBool(ctx, "value"), null);
                                                            })
                                                    )
                                            )
                                            .then(CommandManager.literal("price")
                                                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0))
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "price", IntegerArgumentType.getInteger(ctx, "value"), null);
                                                            })
                                                    )
                                            )
                                            .then(CommandManager.literal("max-members")
                                                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0))
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "max-members", IntegerArgumentType.getInteger(ctx, "value"), null);
                                                            })
                                                    )
                                            )
                                            .then(CommandManager.literal("min-height")
                                                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0))
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "min-height", IntegerArgumentType.getInteger(ctx, "value"), null);
                                                            })
                                                    )
                                            )
                                            .then(CommandManager.literal("max-height")
                                                    .then(CommandManager.argument("value", IntegerArgumentType.integer(0))
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "max-height", IntegerArgumentType.getInteger(ctx, "value"), null);
                                                            })
                                                    )
                                            )
                                            .then(CommandManager.literal("override-owner")
                                                    .then(CommandManager.argument("player", EntityArgumentType.player())
                                                            .executes(ctx -> {
                                                                return editRegionProperty(ctx.getSource(), StringArgumentType.getString(ctx, "region"),
                                                                        "override-owner", null, EntityArgumentType.getPlayer(ctx, "player").getUuid());
                                                            })
                                                    )
                                            )
                                    )
                            )
            );
        });
    }

    private static int addChunkToRegion(ServerCommandSource source, String regionName, ChunkPosWithDim chunkPos) throws CommandSyntaxException {
        RegionData region = RegionManager.getRegion(regionName);
        if (region == null) {
            source.sendFeedback(() ->Text.literal("Region '" + regionName + "' does not exist."), false);
            return 0;
        }

        if (chunkPos == null) {
            BlockPos playerPos = source.getPlayer().getBlockPos();
            ChunkPos currentChunk = new ChunkPos(playerPos);
            String dim = source.getWorld().getRegistryKey().getValue().toString();
            chunkPos = new ChunkPosWithDim(currentChunk.x, currentChunk.z, dim);
        }

        ChunkPosWithDim finalChunkPos = chunkPos;
        boolean added = region.chunks.stream().noneMatch(c ->
                c.x == finalChunkPos.x && c.z == finalChunkPos.z && c.dimension.equals(finalChunkPos.dimension));
        if (!added) {
            source.sendFeedback(() ->Text.literal("Chunk already in region."), false);
            return 0;
        }

        region.chunks.add(chunkPos);
        RegionManager.saveRegions();
        source.sendFeedback(() ->Text.literal("Chunk added to region."), true);
        return 1;
    }

    private static int removeChunkFromRegion(ServerCommandSource source, String regionName, ChunkPosWithDim chunkPos) throws CommandSyntaxException {
        RegionData region = RegionManager.getRegion(regionName);
        if (region == null) {
            source.sendFeedback(() -> Text.literal("Region '" + regionName + "' does not exist."), false);
            return 0;
        }

        if (chunkPos == null) {
            BlockPos playerPos = source.getPlayer().getBlockPos();
            ChunkPos currentChunk = new ChunkPos(playerPos);
            String dim = source.getWorld().getRegistryKey().getValue().toString();
            chunkPos = new ChunkPosWithDim(currentChunk.x, currentChunk.z, dim);
        }

        ChunkPosWithDim finalChunkPos = chunkPos;
        boolean removed = region.chunks.removeIf(c ->
                c.x == finalChunkPos.x && c.z == finalChunkPos.z && c.dimension.equals(finalChunkPos.dimension));

        if (removed) {
            RegionManager.saveRegions();
            source.sendFeedback(() ->Text.literal("Chunk removed from region."), true);
            return 1;
        } else {
            source.sendFeedback(() ->Text.literal("Chunk not found in region."), false);
            return 0;
        }
    }

    private static int editRegionProperty(ServerCommandSource source, String regionName, String property, Object value, UUID uuidValue) {
        RegionData region = RegionManager.getRegion(regionName);
        if (region == null) {
            source.sendFeedback(() ->Text.literal("Region '" + regionName + "' does not exist."), false);
            return 0;
        }

        switch (property) {
            case "buyable" -> {
                region.buyable = (Boolean) value;
                source.sendFeedback(() ->Text.literal("Set buyable to " + region.buyable), true);
            }
            case "price" -> {
                region.price = (Integer) value;
                source.sendFeedback(() ->Text.literal("Set price to " + region.price), true);
            }
            case "max-members" -> {
                region.maxMembers = (Integer) value;
                source.sendFeedback(() ->Text.literal("Set max-members to " + region.maxMembers), true);
            }
            case "min-height" -> {
                region.minHeight = (Integer) value;
                source.sendFeedback(() ->Text.literal("Set min-height to " + region.minHeight), true);
            }
            case "max-height" -> {
                region.maxHeight = (Integer) value;
                source.sendFeedback(() ->Text.literal("Set max-height to " + region.maxHeight), true);
            }
            case "override-owner" -> {
                region.owner = uuidValue;
                source.sendFeedback(() ->Text.literal("Owner overridden to " + uuidValue), true);
            }
            default -> {
                source.sendFeedback(() ->Text.literal("Unknown property."), false);
                return 0;
            }
        }
        RegionManager.saveRegions();
        return 1;
    }
}
