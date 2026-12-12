package ti4.discord.interactions.buttons.handlers.objective;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.objectives.SecretsOnlyService;

@UtilityClass
class SecretsOnlyButtonHandler {

    @ButtonHandler(SecretsOnlyService.KEEP_BUTTON_PREFIX)
    public static void keepOfferedSecret(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] tagAndSecret = buttonID.substring(SecretsOnlyService.KEEP_BUTTON_PREFIX.length())
                .split("_", 2);
        if (tagAndSecret.length != 2 || !SecretsOnlyService.keep(game, player, tagAndSecret[0], tagAndSecret[1])) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(), Msg.of("status.secretsOnly.offerGone"), Lang.of(player), game);
            ButtonHelper.deleteMessage(event);
            return;
        }
        int picksLeft = SecretsOnlyService.picksLeft(player, tagAndSecret[0]);
        if (picksLeft > 0) {
            ButtonHelper.deleteTheOneButton(event);
            SupportedLanguage lang = Lang.of(player);
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Texts.getBean().render(Msg.of("status.secretsOnly.kept"), lang, game)
                            + " "
                            + Texts.getBean()
                                    .render(
                                            Msg.of("status.secretsOnly.chooseMore")
                                                    .with("count", Arg.count(picksLeft)),
                                            lang,
                                            game));
        } else {
            ButtonHelper.deleteMessage(event);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("status.secretsOnly.keptOne").with("player", Arg.raw(player.getRepresentationNoPing())),
                Lang.forCorrectChannel(player),
                game);
        Game.checkSOLimit(player);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        if (SecretsOnlyService.STARTING_OFFER_TAG.equals(tagAndSecret[0]) && !game.isFowMode()) {
            long stillChoosing = game.getRealPlayers().stream()
                    .filter(SecretsOnlyService::hasPendingOffer)
                    .count();
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    stillChoosing == 0
                            ? Msg.of("status.secretsOnly.allChosen")
                            : Msg.of("status.secretsOnly.stillChoosing").with("count", Arg.count(stillChoosing)),
                    game);
        }
    }
}
