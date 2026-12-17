package dev.raizor.cherryanimrecorder.client.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.raizor.cherryanimrecorder.client.recording.RecordingManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.text.Text;

public final class DisplayRecCommands {
    private DisplayRecCommands() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("displayrec")
                    .then(ClientCommandManager.literal("start")
                            .executes(ctx -> {
                                RecordingManager.start(client(), defaultName(), 6.0);
                                return Command.SINGLE_SUCCESS;
                            })
                            .then(ClientCommandManager.argument("name", StringArgumentType.word())
                                    .executes(ctx -> {
                                        String name = StringArgumentType.getString(ctx, "name");
                                        RecordingManager.start(client(), name, 6.0);
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                            .executes(ctx -> {
                                                String name = StringArgumentType.getString(ctx, "name");
                                                double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                                RecordingManager.start(client(), name, radius);
                                                return Command.SINGLE_SUCCESS;
                                            }))))
                    .then(ClientCommandManager.literal("stop")
                            .executes(ctx -> {
                                RecordingManager.stop(client());
                                return Command.SINGLE_SUCCESS;
                            }))
                    .then(ClientCommandManager.literal("status")
                            .executes(ctx -> {
                                RecordingManager.status(client());
                                return Command.SINGLE_SUCCESS;
                            }))
                    .then(ClientCommandManager.literal("list")
                            .executes(ctx -> {
                                RecordingManager.listNearby(client(), 6.0);
                                return Command.SINGLE_SUCCESS;
                            })
                            .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                    .executes(ctx -> {
                                        double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                        RecordingManager.listNearby(client(), radius);
                                        return Command.SINGLE_SUCCESS;
                                    })))
                    .then(ClientCommandManager.literal("track")
                            .then(ClientCommandManager.literal("nearest")
                                    .executes(ctx -> {
                                        RecordingManager.trackNearest(client(), 6.0);
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                            .executes(ctx -> {
                                                double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                                RecordingManager.trackNearest(client(), radius);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .then(ClientCommandManager.literal("all")
                                    .executes(ctx -> {
                                        RecordingManager.trackAll(client(), 6.0);
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                            .executes(ctx -> {
                                                double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                                RecordingManager.trackAll(client(), radius);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .then(ClientCommandManager.literal("uuid")
                                    .then(ClientCommandManager.argument("uuid", StringArgumentType.word())
                                            .executes(ctx -> {
                                                String uuid = StringArgumentType.getString(ctx, "uuid");
                                                RecordingManager.trackUuid(client(), uuid);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Text.literal("§e[DisplayRec] Usage: /displayrec track nearest [radius] | track all [radius] | track uuid <uuid>"));
                                return Command.SINGLE_SUCCESS;
                            }))
                    .then(ClientCommandManager.literal("cam")
                            .then(ClientCommandManager.literal("nearest")
                                    .executes(ctx -> {
                                        RecordingManager.camNearest(client(), 6.0);
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                            .executes(ctx -> {
                                                double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                                RecordingManager.camNearest(client(), radius);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .then(ClientCommandManager.literal("all")
                                    .executes(ctx -> {
                                        RecordingManager.camAll(client(), 6.0);
                                        return Command.SINGLE_SUCCESS;
                                    })
                                    .then(ClientCommandManager.argument("radius", DoubleArgumentType.doubleArg(0.5, 256.0))
                                            .executes(ctx -> {
                                                double radius = DoubleArgumentType.getDouble(ctx, "radius");
                                                RecordingManager.camAll(client(), radius);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .then(ClientCommandManager.literal("uuid")
                                    .then(ClientCommandManager.argument("uuid", StringArgumentType.word())
                                            .executes(ctx -> {
                                                String uuid = StringArgumentType.getString(ctx, "uuid");
                                                RecordingManager.camUuid(client(), uuid);
                                                return Command.SINGLE_SUCCESS;
                                            })))
                            .then(ClientCommandManager.literal("tracked")
                                    .executes(ctx -> {
                                        RecordingManager.camTracked(client());
                                        return Command.SINGLE_SUCCESS;
                                    }))
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Text.literal("\u00a7e[DisplayRec] Usage: /displayrec cam nearest [radius] | cam all [radius] | cam uuid <uuid> | cam tracked"));
                                return Command.SINGLE_SUCCESS;
                            }))
                    .then(ClientCommandManager.literal("dedupe")
                            .then(ClientCommandManager.literal("on").executes(ctx -> {
                                RecordingManager.setDedupe(true);
                                ctx.getSource().sendFeedback(Text.literal("§a[DisplayRec] Transform deduplication: ON"));
                                return Command.SINGLE_SUCCESS;
                            }))
                            .then(ClientCommandManager.literal("off").executes(ctx -> {
                                RecordingManager.setDedupe(false);
                                ctx.getSource().sendFeedback(Text.literal("§e[DisplayRec] Transform deduplication: OFF"));
                                return Command.SINGLE_SUCCESS;
                            }))
                            .executes(ctx -> {
                                ctx.getSource().sendFeedback(Text.literal("§e[DisplayRec] Dedupe is currently " + (RecordingManager.isDedupe() ? "ON" : "OFF")));
                                return Command.SINGLE_SUCCESS;
                            }))
                    .executes(ctx -> {
                        ctx.getSource().sendFeedback(Text.literal("§e[DisplayRec] Commands: /displayrec start [name] [radius] | stop | status | list [radius] | track nearest|all|uuid ... | cam nearest|all|uuid|tracked ... | dedupe on|off"));
                        return Command.SINGLE_SUCCESS;
                    }));
        });
    }

    private static net.minecraft.client.MinecraftClient client() {
        return net.minecraft.client.MinecraftClient.getInstance();
    }

    private static String defaultName() {
        return "recording";
    }
}
