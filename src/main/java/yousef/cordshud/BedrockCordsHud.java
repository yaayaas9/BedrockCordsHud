package yousef.cordshud;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.LevelResource;
import org.geysermc.cumulus.form.CustomForm;
import org.geysermc.geyser.GeyserImpl;
import org.geysermc.geyser.session.GeyserSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import yousef.hudshare.TurnAll;

/**
 * Shows Bedrock players their coordinates with two decimals, like Java. /cordshud turns them on or off per player, and
 * /cordshud custom picks where they go.
 */
public final class BedrockCordsHud implements ModInitializer {
    private static final Logger LOG = LoggerFactory.getLogger("Bedrock Cords HUD");
    private final Map<UUID, Channel> channels = new HashMap<>();
    private final Map<UUID, Choice> choices = new HashMap<>();
    /** Players waiting for the menu, with the ticks left. The chat screen has to close first. */
    private final Map<UUID, Integer> opening = new HashMap<>();
    private Path file;
    private boolean broken;

    @Override
    public void onInitialize() {
        BedrockPack.register(LOG);
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> dispatcher.register(
            Commands.literal("cordshud")
                .executes(context -> set(context, !choice(context.getSource().getPlayerOrException().getUUID()).on()))
                .then(Commands.literal("custom").executes(this::customize))
                .then(Commands.literal("cus").executes(this::customize))
                .then(Commands.literal("on").executes(context -> set(context, true)))
                .then(Commands.literal("off").executes(context -> set(context, false)))));
        TurnAll.add("coordinates", id -> choice(id).on(), (id, on) -> change(id, choice(id).withOn(on)));
        ServerLifecycleEvents.SERVER_STARTING.register(this::load);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> server.execute(() -> {
            opening.remove(handler.player.getUUID());
            channels.remove(handler.player.getUUID());
        }));
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void tick(MinecraftServer server) {
        if (broken) {
            return;
        }
        try {
            GeyserImpl geyser = GeyserImpl.getInstance();
            if (geyser == null) {
                return;
            }
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                UUID id = player.getUUID();
                GeyserSession session = geyser.connectionByUuid(id);
                if (session == null) {
                    continue; // Java player
                }
                Channel channel = channels.get(id);
                if (channel == null || channel.session != session) {
                    channel = new Channel(session);
                    channels.put(id, channel);
                }
                Channel target = channel;
                Choice choice = choice(id);
                double x = player.getX();
                double y = player.getY();
                double z = player.getZ();
                session.ensureInEventLoop(() -> {
                    target.tick(CordsText.build(choice, target.fpsLine(), target.minimapSide(), x, y, z));
                    boolean bedrocks = target.bedrocks(choice.bedrocks());
                    if (bedrocks != choice.bedrocks()) {
                        server.execute(() -> change(id, choice(id).withBedrocks(bedrocks)));
                    }
                });
                Integer left = opening.computeIfPresent(id, (k, ticks) -> ticks - 1);
                if (left != null && left <= 0) {
                    opening.remove(id);
                    menu(server, target, id);
                }
            }
        } catch (LinkageError e) {
            broken = true;
            LOG.error("This Geyser version changed something the coordinates need, so it is off", e);
        }
    }

    private int set(CommandContext<CommandSourceStack> context, boolean on) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!channels.containsKey(player.getUUID())) {
            context.getSource().sendFailure(Component.literal("These coordinates are for Bedrock players."));
            return 0;
        }
        change(player.getUUID(), choice(player.getUUID()).withOn(on));
        context.getSource().sendSuccess(() -> Component.literal(on ? "Coordinates on. /cordshud custom changes where they are." : "Coordinates off."), false);
        return 1;
    }

    private int customize(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!channels.containsKey(player.getUUID())) {
            context.getSource().sendFailure(Component.literal("These coordinates are for Bedrock players."));
            return 0;
        }
        opening.put(player.getUUID(), 5);
        return 1;
    }

    private void menu(MinecraftServer server, Channel channel, UUID id) {
        channel.session.sendForm(CustomForm.builder().title("Coordinates")
            .dropdown("Where to show them", choice(id).place().ordinal(), Place.LEFT.words, Place.RIGHT.words, Place.BESIDE_FPS.words)
            .toggle("Also show Bedrock's own coordinates", choice(id).bedrocks())
            .validResultHandler(response -> {
                Choice picked = new Choice(true, Place.values()[response.asDropdown(0)], response.asToggle(1));
                // Answers arrive on Geyser's thread
                channel.session.ensureInEventLoop(() -> {
                    channel.showBedrocks(picked.bedrocks());
                    server.execute(() -> change(id, picked));
                });
            }).build());
    }

    private Choice choice(UUID id) {
        return choices.getOrDefault(id, Choice.DEFAULT);
    }

    private void change(UUID id, Choice choice) {
        if (!choice.equals(choices.put(id, choice))) {
            save();
        }
    }

    private void load(MinecraftServer server) {
        choices.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("bedrock-cordshud.txt");
        if (!Files.exists(file)) {
            return;
        }
        try {
            for (String line : Files.readAllLines(file)) {
                String[] parts = line.trim().split(" ");
                try {
                    if (parts.length == 3 || parts.length == 4 && parts[3].equals("bedrock")) {
                        choices.put(UUID.fromString(parts[0]), Choice.read(parts[1], parts[2], parts.length == 4));
                    } else if (!line.isBlank()) {
                        throw new IllegalArgumentException(line);
                    }
                } catch (IllegalArgumentException e) {
                    LOG.warn("Skipping a line I can't read: {}", line);
                }
            }
        } catch (IOException e) {
            LOG.error("Could not read {}", file, e);
        }
    }

    private void save() {
        try {
            Path temp = file.resolveSibling("bedrock-cordshud.txt.tmp");
            Files.write(temp, choices.entrySet().stream().map(e -> e.getKey() + " " + e.getValue()).sorted().toList());
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOG.error("Could not save {}", file, e);
        }
    }
}
