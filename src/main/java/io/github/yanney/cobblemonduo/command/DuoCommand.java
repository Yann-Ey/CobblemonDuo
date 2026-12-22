package io.github.yanney.cobblemonduo.command;

import com.cobblemon.mod.common.battles.SuccessfulBattleStart;
import com.cobblemon.mod.common.entity.npc.NPCEntity;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.yanney.cobblemonduo.adventure.Adventure;
import io.github.yanney.cobblemonduo.adventure.LevelCap;
import io.github.yanney.cobblemonduo.config.DuoConfig;
import io.github.yanney.cobblemonduo.trainer.TrainerBattles;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;
import java.util.function.Function;

/**
 * Commande {@code /duo}. Pour un opérateur : un menu de réglages cliquable dans le chat, {@code /duo dresseur <id>} pour
 * lancer un combat et {@code /duo badge <id>} pour donner ou retirer un badge. Pour tout le monde : {@code /duo badges}.
 */
public final class DuoCommand {
    /** Distance du dresseur : assez loin pour voir les quatre Pokémon, assez près pour que le combat démarre. */
    private static final double DISTANCE = 6;
    /** Niveau de permission des commandes qui changent la partie. */
    private static final int OPERATOR = 2;
    private static final String KEY = "command.cobblemonduo.";

    /** Un réglage oui/non du menu. Son {@code id} est aussi le nom de la sous-commande et la clé de traduction. */
    private enum Setting {
        DRESSEURS(config -> config.trainerDoubles, config -> config.trainerDoubles = !config.trainerDoubles),
        JOUEURS(config -> config.playerDoubles, config -> config.playerDoubles = !config.playerDoubles),
        CHEATE(config -> config.cheat, config -> config.cheat = !config.cheat),
        DYNAMAX(config -> config.trainerDynamax, config -> config.trainerDynamax = !config.trainerDynamax),
        LIMITE(config -> config.levelCap, config -> config.levelCap = !config.levelCap);

        private final Function<DuoConfig, Boolean> read;
        private final Function<DuoConfig, Boolean> toggle;

        Setting(Function<DuoConfig, Boolean> read, Function<DuoConfig, Boolean> toggle) {
            this.read = read;
            this.toggle = toggle;
        }

        private String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private DuoCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> duo = Commands.literal("duo")
                    .executes(ctx -> ctx.getSource().hasPermission(OPERATOR) ? menu(ctx) : badges(ctx))
                    .then(Commands.literal("badges").executes(DuoCommand::badges))
                    .then(Commands.literal("badge").requires(source -> source.hasPermission(OPERATOR))
                            .then(Commands.argument("id", StringArgumentType.word())
                                    .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                            DuoConfig.get().badges.stream().map(badge -> badge.id), builder))
                                    .executes(DuoCommand::toggleBadge)))
                    .then(Commands.literal("dresseur").requires(source -> source.hasPermission(OPERATOR))
                            .then(Commands.argument("id", StringArgumentType.word())
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                    DuoConfig.get().trainers.stream().map(trainer -> trainer.id), builder))
                            .executes(DuoCommand::trainer)));
            for (Setting setting : Setting.values()) {
                duo.then(Commands.literal(setting.id()).requires(source -> source.hasPermission(OPERATOR)).executes(ctx -> {
                    setting.toggle.apply(DuoConfig.get());
                    DuoConfig.save();
                    return menu(ctx);
                }));
            }
            dispatcher.register(duo);
        });
    }

    private static int menu(CommandContext<CommandSourceStack> ctx) {
        CommandSourceStack source = ctx.getSource();
        source.sendSuccess(() -> Component.translatable(KEY + "title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);
        for (Setting setting : Setting.values()) {
            boolean on = setting.read.apply(DuoConfig.get());
            MutableComponent value = Component.translatable(KEY + (on ? "on" : "off")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED);
            source.sendSuccess(() -> clickable(value.append(" ").append(Component.translatable(KEY + setting.id())
                    .withStyle(ChatFormatting.WHITE)), "/duo " + setting.id()), false);
        }
        source.sendSuccess(() -> clickable(Component.translatable(KEY + "badges").withStyle(ChatFormatting.AQUA), "/duo badges"), false);
        MutableComponent trainers = Component.translatable(KEY + "trainers").withStyle(ChatFormatting.GOLD);
        for (DuoConfig.Trainer trainer : DuoConfig.get().trainers) {
            trainers.append("\n ").append(clickable(Component.literal("» " + trainer.name).withStyle(ChatFormatting.AQUA),
                    "/duo dresseur " + trainer.id));
        }
        source.sendSuccess(() -> trainers, false);
        return 1;
    }

    private static MutableComponent clickable(MutableComponent text, String command) {
        return text.withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, command.contains(" dresseur ") || command.endsWith(" badges")
                        ? Component.literal(command) : Component.translatable(KEY + "hover"))));
    }

    private static int badges(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        Component progress = Adventure.progress(ctx.getSource().getPlayerOrException());
        ctx.getSource().sendSuccess(() -> progress, false);
        return 1;
    }

    /** Donne le badge, ou le retire s'il est déjà gagné. */
    private static int toggleBadge(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        DuoConfig.Badge badge = DuoConfig.get().badge(StringArgumentType.getString(ctx, "id"));
        if (badge == null || !LevelCap.toggle(ctx.getSource().getPlayerOrException(), badge.advancement)) {
            ctx.getSource().sendFailure(Component.translatable(KEY + "unknown_badge"));
            return 0;
        }
        return badges(ctx);
    }

    private static int trainer(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        DuoConfig.Trainer trainer = DuoConfig.get().trainer(StringArgumentType.getString(ctx, "id"));
        if (trainer == null) {
            ctx.getSource().sendFailure(Component.translatable(KEY + "unknown_trainer"));
            return 0;
        }
        Vec3 pos = player.position().add(Vec3.directionFromRotation(0F, player.getYRot()).scale(DISTANCE));
        NPCEntity npc = TrainerBattles.spawn(player.serverLevel(), pos, player.getYRot() + 180F, trainer,
                TrainerBattles.levelFor(player, trainer));
        if (npc == null || !(TrainerBattles.challenge(player, npc) instanceof SuccessfulBattleStart)) {
            if (npc != null) {
                npc.discard();
            }
            ctx.getSource().sendFailure(Component.translatable(KEY + "battle_failed"));
            return 0;
        }
        return 1;
    }
}
