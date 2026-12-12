package ti4.discord.interactions.buttons.handlers.objective;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.SecretObjectiveModel;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.map.FractureService;
import ti4.service.milty.MiltyDraftManager;
import ti4.service.objectives.DiscardSecretService;
import ti4.service.objectives.DrawSecretService;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
class SecretObjectiveButtonHandler {

    @ButtonHandler("SODISCARD_")
    @ButtonHandler("discardSecret_")
    private static void discardSecretButton(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String soID = buttonID.replace("SODISCARD_", "");
        soID = soID.replace("discardSecret_", "");

        boolean drawReplacement = false;
        if (soID.endsWith("redraw")) {
            soID = soID.replace("redraw", "");
            drawReplacement = true;
        }

        try {
            int soIndex = Integer.parseInt(soID);
            SecretObjectiveModel secretObjective = player.getSecret(soIndex);
            if (secretObjective == null) {
                MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("status.secret.discard.notFound"));
                return;
            }

            Msg discarded = Msg.of("status.secret.discarded");
            if (game.getRound() == 1 && !game.isFowMode() && !game.isSecretsOnlyMode() && player.getSo() > 1) {
                int amountLeftToDiscard = -1;
                for (Player p2 : game.getRealPlayers()) {
                    if (p2.getSo() > 1 && (!game.isErwansGambitMode() || !"mentak".equalsIgnoreCase(p2.getFaction()))) {
                        amountLeftToDiscard++;
                    }
                }
                if (amountLeftToDiscard > -1) {
                    discarded =
                            Msg.of("status.secret.discarded.remaining").with("count", Arg.count(amountLeftToDiscard));
                }
            }
            MessageHelper.sendMessageToCorrectChannel(
                    player, discarded.with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING)));
            if (!DiscardSecretService.discardSO(player, soIndex, game)) {
                return;
            }
            if (drawReplacement) {
                String oldSO = secretObjective.getAlias();
                DrawSecretService.drawSO(event, game, player);

                if (player.getSecrets().containsKey(oldSO)
                        && event.getUser().getId().equals(player.getUserID())) {
                    event.getHook()
                            .setEphemeral(true)
                            .sendMessage(
                                    Texts.getBean().render(Msg.of("status.secret.sameDrawn"), Lang.of(player), game))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                }
                MessageHelper.sendMessageToCorrectChannel(
                        player,
                        Msg.of("status.secret.replacementDrawn")
                                .with("player", Arg.player(player, PlayerForm.REPRESENTATION)));
            }
            if (game.getRound() == 1 && !game.isFowMode() && !game.isCommunityMode()) {
                var userSettings = UserSettingsManager.get(player.getUserID());
                if (!userSettings.isHasAnsweredSurvey()) {
                    SupportedLanguage lang = Lang.of(player);
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.green("answerSurvey_yes_1", Msg.of("common.yes.button"), lang));
                    buttons.add(Buttons.red("deleteButtons", Msg.of("common.no.button"), lang));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCardsInfoThread(),
                            Msg.of("status.secret.survey.prompt")
                                    .with("player", Arg.player(player, PlayerForm.REPRESENTATION)),
                            lang,
                            game,
                            buttons);
                }
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, player), "Could not parse SO ID: " + soID, e);
            event.getChannel()
                    .sendMessage(Texts.getBean()
                            .render(
                                    Msg.of("status.secret.discard.parseFailed").with("id", Arg.raw(soID)),
                                    Lang.of(event, game),
                                    game))
                    .queue(Consumers.nop(), BotLogger::catchRestError);
            return;
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("drawSpecificSO_")
    public static void drawSpecificSO(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String soID = buttonID.split("_")[1];
        Map<String, Integer> secrets = game.drawSpecificSecretObjective(soID, player.getUserID());
        if (secrets == null) {
            MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("status.secret.retrieve.failed"));
            return;
        }
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("status.secret.retrieve.notice")
                        .with("ping", Arg.raw(game.getPing()))
                        .with("player", Arg.raw(player.getFactionEmojiOrColor())),
                game);
        ButtonHelper.deleteMessage(event);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
    }

    @ButtonHandler(value = "get_so_discard_buttons", save = false)
    public static void getSODiscardButtons(ButtonInteractionEvent event, Player player, Game game) {
        SupportedLanguage lang = Lang.of(event, game);
        List<Button> soButtons = SecretObjectiveHelper.getUnscoredSecretObjectiveDiscardButtons(player);
        if (!soButtons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(), Msg.of("status.secret.discard.prompt"), lang, game, soButtons);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("status.secret.discard.noButtons"), lang, game);
        }
    }

    @ButtonHandler("deal2SOToAll")
    public static void deal2SOToAll(ButtonInteractionEvent event, Game game) {
        SupportedLanguage lang = Lang.of(event, game);
        Player unsetKeleres = findUnsetKeleres(game);
        List<String> waitingOn = new ArrayList<>();
        if (unsetKeleres != null) {
            waitingOn.add(waitingOnLine(
                    "status.deal.waitingOn.keleres", unsetKeleres, PlayerForm.REPRESENTATION_NO_PING, lang, game));
        }
        for (Player p : game.getRealPlayers()) {
            if (p.getTechs().size() < p.getFactionModel().finalStartingTechAmount()) {
                waitingOn.add(
                        waitingOnLine("status.deal.waitingOn.startingTech", p, PlayerForm.REPRESENTATION, lang, game));
            }
        }
        for (Player p : FractureService.playersWithPendingRoll(game)) {
            waitingOn.add(waitingOnLine("status.deal.waitingOn.fracture", p, PlayerForm.REPRESENTATION, lang, game));
        }

        if (!waitingOn.isEmpty()) {
            String message = Texts.getBean().render(Msg.of("status.deal.notReady"), lang, game) + "\n> "
                    + String.join("\n> ", waitingOn);
            if (unsetKeleres != null) {
                MessageHelper.sendMessageToChannel(event.getMessageChannel(), message);
                return;
            }
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getMessageChannel(),
                    message,
                    List.of(Buttons.red(
                            "forceDealSecretsToAll_" + event.getMessageId(),
                            Msg.of("status.deal.anyway.button"),
                            lang)));
            return;
        }

        DrawSecretService.dealStartingSecretObjectives(event, game);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("forceDealSecretsToAll_")
    public static void deal2SOToAllAnyway(ButtonInteractionEvent event, Game game, String buttonID) {
        if (findUnsetKeleres(game) != null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("status.deal.keleresBlocked"), Lang.of(event, game), game);
            return;
        }
        String dealButtonMessageId = buttonID.replace("forceDealSecretsToAll_", "");
        event.getMessageChannel()
                .deleteMessageById(dealButtonMessageId)
                .queue(Consumers.nop(), BotLogger::catchRestError);
        DrawSecretService.dealStartingSecretObjectives(event, game);
        ButtonHelper.deleteMessage(event);
    }

    private static String waitingOnLine(String key, Player player, PlayerForm form, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(Msg.of(key).with("player", Arg.player(player, form)), lang, game);
    }

    private static Player findUnsetKeleres(Game game) {
        MiltyDraftManager manager = game.getMiltyDraftManager();
        if (!manager.isFinished()
                || !manager.isFactionTaken("keleresm")
                || game.getPlayerFromColorOrFaction("keleres") != null) {
            return null;
        }
        for (String playerID : manager.getPlayers()) {
            if ("keleresm".equals(manager.getPlayerDraft(playerID).getFaction())) {
                return game.getPlayer(playerID);
            }
        }
        return null;
    }
}
