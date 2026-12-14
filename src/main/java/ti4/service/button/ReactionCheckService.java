package ti4.service.button;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.MessageReaction;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessageManager;
import ti4.message.MessageHelper;
import ti4.service.StatusCleanupService;
import ti4.service.emoji.CardEmojis;
import ti4.service.game.EndGameService;
import ti4.service.game.StartPhaseService;
import ti4.service.objectives.SecretsOnlyService;

@UtilityClass
public class ReactionCheckService {

    public static void clearAllReactions(@NotNull ButtonInteractionEvent event) {
        Message mainMessage = event.getInteraction().getMessage();
        mainMessage.clearReactions().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void checkForAllReactions(@Nullable ButtonInteractionEvent event, Game game) {
        if (event == null) {
            return;
        }
        String buttonID = event.getButton().getCustomId();

        String messageId = event.getInteraction().getMessage().getId();
        var gameMessage = GameMessageManager.getOne(game.getName(), messageId);
        int matchingFactionReactions = 0;
        if (buttonID != null
                && (buttonID.contains("po_scoring")
                        || buttonID.contains("po_no_scoring")
                        || buttonID.contains("so_no_scoring")
                        || buttonID.contains("so_score_hand"))) {
            boolean allReacted = true;
            for (Player player : game.getRealPlayers()) {
                String po = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "PO");
                String so = game.getStoredValue(player.getFaction() + "round" + game.getRound() + "SO");
                if (po.isEmpty()
                        || so.isEmpty()
                        || game.getPhaseOfGame().contains("action")
                        || game.getPhaseOfGame().contains("agenda")) {
                    allReacted = false;
                }
            }
            if (allReacted) {
                respondAllPlayersReacted(event, game);
                GameMessageManager.remove(game.getName(), messageId);
            }
        } else {

            for (Player player : game.getRealPlayers()) {
                boolean factionReacted = false;
                String faction = player.getFaction();
                if (gameMessage.isPresent()
                        && gameMessage.get().factionsThatReacted().contains(faction)) {
                    factionReacted = true;
                } else if (buttonID.contains("no_after")) {
                    if (game.getPlayersWhoHitPersistentNoAfter().contains(faction)) {
                        factionReacted = true;
                    } else {
                        Message mainMessage = event.getMessage();
                        Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, event.getMessageId());
                        MessageReaction reaction = mainMessage.getReaction(reactionEmoji);
                        if (reaction != null) {
                            factionReacted = true;
                        }
                    }
                } else if (buttonID.contains("no_when")) {
                    if (game.getPlayersWhoHitPersistentNoWhen().contains(faction)) {
                        factionReacted = true;
                    } else {
                        Message mainMessage = event.getMessage();
                        Emoji reactionEmoji = Helper.getPlayerReactionEmoji(game, player, event.getMessageId());
                        MessageReaction reaction = mainMessage.getReaction(reactionEmoji);
                        if (reaction != null) {
                            factionReacted = true;
                        }
                    }
                }
                if (factionReacted) {
                    matchingFactionReactions++;
                }
            }
            int numberOfPlayers = game.getRealPlayers().size();
            if (matchingFactionReactions >= numberOfPlayers) {
                respondAllPlayersReacted(event, game);
                GameMessageManager.remove(game.getName(), messageId);
            }
        }
    }

    static String revealLabel(Game game, int stage, int position, boolean peeked) {
        return Texts.getBean()
                .render(
                        Msg.of("status.reactions.position")
                                .with("stage", stage)
                                .with("position", position)
                                .with("peeked", peeked ? "yes" : "no"),
                        Lang.of(game),
                        game);
    }

    public static void respondAllHaveScored(Game game) {
        String message2 = Texts.getBean().render(Msg.of("status.reactions.scored"), Lang.of(game), game);
        Button draw2Stage2 = Buttons.green("reveal_stage_2x2", Msg.of("status.reactions.two.button"), Lang.of(game));
        Button drawStage2 = Buttons.green("reveal_stage_2", Msg.of("status.reactions.second.button"), Lang.of(game));
        Button drawStage1 = Buttons.green("reveal_stage_1", Msg.of("status.reactions.first.button"), Lang.of(game));
        boolean tfWarning = false;
        List<Button> buttons = new ArrayList<>();
        if (game.isSecretsOnlyMode()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    game.getMainGameChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.reactions.secrets")
                                            .with("count", SecretsOnlyService.STATUS_PHASE_OFFER_SIZE),
                                    Lang.of(game),
                                    game),
                    List.of(Buttons.green(
                            "reveal_stage_none", Msg.of("status.reactions.cleanup.button"), Lang.of(game))));
            return;
        }
        if (game.isRedTapeMode() || game.isCivilizedSocietyMode()) {
            message2 = Texts.getBean().render(Msg.of("status.reactions.skip"), Lang.of(game), game);
        }
        if (game.getRound() < 4 || !game.getPublicObjectives1Peekable().isEmpty()) {
            if (!game.isDiscordantStarsMode()
                    && game.getPublicObjectives1Peekable().size() > 1
                    && !game.getPublicObjectives1Peeked().isEmpty()) {
                for (int loc = 1; loc <= game.getPublicObjectives1Peekable().size(); loc++) {
                    String id = game.getSpeaker().factionButtonChecker() + "reveal_stage_1position_" + loc;
                    String label = revealLabel(
                            game,
                            1,
                            loc,
                            game.getPublicObjectives1Peeked()
                                    .containsKey(
                                            game.getPublicObjectives1Peekable().get(loc - 1)));
                    buttons.add(Buttons.blue(id, label, CardEmojis.Public1alt));
                    tfWarning = true;
                }
            } else {
                buttons.add(drawStage1);
            }
        }
        if ((game.getRound() > 3 || game.getPublicObjectives1Peekable().isEmpty()) && !game.isOmegaPhaseMode()) {
            if ("456".equalsIgnoreCase(game.getStoredValue("homebrewMode"))) {
                buttons.add(draw2Stage2);
            } else {
                if (!game.isDiscordantStarsMode()
                        && game.getPublicObjectives1Peekable().isEmpty()
                        && !game.getPublicObjectives2Peeked().isEmpty()) {
                    for (int loc = 1; loc <= game.getPublicObjectives2Peekable().size(); loc++) {
                        String id = game.getSpeaker().factionButtonChecker() + "reveal_stage_2position_" + loc;
                        String label = revealLabel(
                                game,
                                2,
                                loc,
                                game.getPublicObjectives2Peeked()
                                        .containsKey(game.getPublicObjectives2Peekable()
                                                .get(loc - 1)));
                        tfWarning = true;
                        buttons.add(Buttons.blue(id, label, CardEmojis.Public2alt));
                    }
                } else {
                    buttons.add(drawStage2);
                }
            }
        }
        if (EndGameService.objectivesHaveRunOut(game)) {
            if (game.isFowMode()) {
                message2 += Texts.getBean().render(Msg.of("status.reactions.fog"), Lang.of(game), game);
                buttons.add(
                        Buttons.green("reveal_stage_none", Msg.of("status.reactions.continue.button"), Lang.of(game)));
            } else {
                message2 += Texts.getBean().render(Msg.of("status.reactions.last"), Lang.of(game), game);

                buttons.add(Buttons.red(
                        EndGameService.MOST_POINTS_END_GAME_BUTTON_ID,
                        Msg.of("status.reactions.end.button"),
                        Lang.of(game)));
                buttons.add(Buttons.blue("rematch", Msg.of("status.reactions.rematch.button"), Lang.of(game)));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(game.getMainGameChannel(), message2, buttons);
        if (tfWarning) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Texts.getBean().render(Msg.of("status.reactions.positions"), Lang.of(game), game));
            Player speaker = game.getSpeaker();
            if (speaker != null) {
                MessageHelper.sendMessageToChannel(
                        speaker.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("status.reactions.speaker").with("player", speaker.getRepresentation()),
                                        Lang.of(game),
                                        game));
            }
        }
    }

    private static void respondAllPlayersReacted(ButtonInteractionEvent event, Game game) {
        String buttonID = event.getButton().getCustomId();
        if (game == null || buttonID == null) {
            return;
        }
        if (buttonID.startsWith(Constants.PO_SCORING)
                || buttonID.contains(Constants.PO_NO_SCORING)
                || buttonID.contains("so_no_scoring")
                || buttonID.contains("so_score_hand")) {
            buttonID = Constants.PO_SCORING;
        } else if ((buttonID.startsWith(Constants.SC_FOLLOW) || buttonID.startsWith("sc_no_follow"))) {
            buttonID = Constants.SC_FOLLOW;
        } else if (buttonID.startsWith(Constants.GENERIC_BUTTON_ID_PREFIX)) {
            String buttonText = event.getButton().getLabel();
            event.getInteraction()
                    .getMessage()
                    .reply(Texts.getBean()
                            .render(Msg.of("status.reactions.all").with("label", buttonText), Lang.of(game), game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        switch (buttonID) {
            case Constants.SC_FOLLOW,
                    "sc_refresh",
                    "sc_refresh_and_wash",
                    "trade_primary",
                    "sc_ac_draw",
                    "sc_draw_so",
                    "sc_trade_follow" -> {
                String message = Texts.getBean().render(Msg.of("status.reactions.strategy"), Lang.of(game), game);
                if (game.isFowMode()) {
                    event.getInteraction().getMessage().reply(message).queueAfter(1, TimeUnit.SECONDS);
                } else {
                    MessageChannel messageChannel = Helper.getThreadChannelIfExists(event);
                    messageChannel.sendMessage(message).queueAfter(10, TimeUnit.SECONDS);
                }
            }
            case "no_when", "no_when_persistent" ->
                ReactionService.handleAllPlayersReactingNoWhens(
                        event.getInteraction().getMessage(), game);
            case "no_after", "no_after_persistent" ->
                ReactionService.handleAllPlayersReactingNoAfters(
                        event.getInteraction().getMessage(), game);
            case "no_sabotage" ->
                ReactionService.handleAllPlayersReactingNoSabotage(
                        event.getInteraction().getMessage(), game);
            case Constants.PO_SCORING -> respondAllHaveScored(game);
            case "pass_on_abilities" -> {
                if (game.isCustodiansScored() || game.isOmegaPhaseMode()) {
                    if (game.isTwilightsFallMode()) {
                        Button flipAgenda =
                                Buttons.blue("edictPhase", Msg.of("status.reactions.edict.button"), Lang.of(game));
                        List<Button> buttons = List.of(flipAgenda);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Texts.getBean().render(Msg.of("status.reactions.edict"), Lang.of(game), game),
                                buttons);
                    } else {
                        Button flipAgenda =
                                Buttons.blue("flip_agenda", Msg.of("status.transition.flip.button"), Lang.of(game));
                        List<Button> buttons = List.of(flipAgenda);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Texts.getBean().render(Msg.of("status.transition.flip"), Lang.of(game), game),
                                buttons);
                    }
                } else {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.reactions.next").with("player", game.getPing()),
                                            Lang.of(game),
                                            game));
                    StartPhaseService.startPhase(event, game, "strategy");
                }
                if (game.isFowMode()) {
                    game.setStoredValue("fowStatusDone", "");
                    StatusCleanupService.returnEndStatusPNs(game);
                }
            }
            case "redistributeCCButtons" -> {
                StatusCleanupService.returnEndStatusPNs(
                        game); // return any PNs with "end of status phase" return timing
                if (game.isCustodiansScored() || game.isOmegaPhaseMode()) {
                    // new RevealAgenda().revealAgenda(event, false, map, event.getChannel());
                    if (game.isTwilightsFallMode()) {
                        Button flipAgenda =
                                Buttons.blue("edictPhase", Msg.of("status.reactions.edict.button"), Lang.of(game));
                        List<Button> buttons = List.of(flipAgenda);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Texts.getBean().render(Msg.of("status.reactions.waitEdict"), Lang.of(game), game),
                                buttons);
                    } else {
                        Button flipAgenda =
                                Buttons.blue("flip_agenda", Msg.of("status.transition.flip.button"), Lang.of(game));
                        List<Button> buttons = List.of(flipAgenda);
                        MessageHelper.sendMessageToChannelWithButtons(
                                event.getChannel(),
                                Texts.getBean().render(Msg.of("status.reactions.agenda"), Lang.of(game), game),
                                buttons);
                    }

                } else {
                    Button flipAgenda =
                            Buttons.blue("startStrategyPhase", Msg.of("status.reactions.start.button"), Lang.of(game));
                    List<Button> buttons = List.of(flipAgenda);
                    String condition;
                    if (game.isOrdinianC1Mode()) {
                        condition = Texts.getBean().render(Msg.of("status.reactions.coatl"), Lang.of(game), game);
                    } else if (game.isTwilightsFallMode()) {
                        condition = Texts.getBean().render(Msg.of("status.reactions.tyrant"), Lang.of(game), game);
                    } else {
                        condition = Texts.getBean().render(Msg.of("status.reactions.custodians"), Lang.of(game), game);
                    }
                    MessageHelper.sendMessageToChannelWithButtons(
                            event.getChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.reactions.strategyStart")
                                                    .with("reason", condition),
                                            Lang.of(game),
                                            game),
                            buttons);
                }
            }
        }
    }
}
