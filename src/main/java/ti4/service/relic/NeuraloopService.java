package ti4.service.relic;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.RelicExploreTexts;
import ti4.helpers.RelicHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.objectives.DrawSecretService;
import ti4.service.objectives.RevealPublicObjectiveService;

@UtilityClass
public class NeuraloopService {

    public static void offerInitialNeuraloopChoice(Game game, String poID) {
        for (Player player : game.getRealPlayers()) {
            if (player.hasAbility("incomprehensible")) {
                DrawSecretService.drawSO(null, game, player);
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        "## " + player.getRepresentation()
                                + " draws a secret objective due to their **Incomprehensible** ability.");
            }
            if (player.hasRelic("neuraloop")) {
                String name;
                if (Mapper.getPublicObjective(poID) != null) {
                    name = Mapper.getPublicObjective(poID).getName();
                } else {
                    if (Mapper.getSecretObjective(poID) != null) {
                        name = Mapper.getSecretObjective(poID).getName();
                    } else {
                        name = poID;
                    }
                }
                SupportedLanguage lang = Lang.of(player);
                List<Button> buttons = new ArrayList<>();

                String pre = "neuraloopPart1;" + poID + ";";
                buttons.add(Buttons.gray(
                        pre + "stage1", Msg.of("explore.relic.neuraloop.stage1.button"), lang, CardEmojis.Public1));
                buttons.add(Buttons.gray(
                        pre + "stage2", Msg.of("explore.relic.neuraloop.stage2.button"), lang, CardEmojis.Public2));
                buttons.add(Buttons.gray(
                        pre + "secret",
                        Msg.of("explore.relic.neuraloop.secret.button"),
                        lang,
                        CardEmojis.SecretObjective));
                buttons.add(Buttons.deleteButtons(lang));
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.neuraloop.offer"), player, PlayerForm.UNFOGGED),
                                "objective",
                                name),
                        lang,
                        game,
                        buttons);
            }
        }
    }

    private static List<Button> getNeuraloopButton(Player player, String poID, String type) {
        List<Button> buttons = new ArrayList<>();

        for (String relic : player.getRelics()) {
            if (Mapper.getRelic(relic) == null || Mapper.getRelic(relic).isFakeRelic()) {
                continue;
            }
            buttons.add(Buttons.gray(
                    "neuraloopPart2;" + poID + ";" + type + ";" + relic,
                    Mapper.getRelic(relic).localizedName(Lang.of(player))));
        }
        return buttons;
    }

    @ButtonHandler("neuraloopPart1")
    private void neuraloopPart1(ButtonInteractionEvent event, Player player, String buttonID) {
        String poID = buttonID.split(";")[1];
        String type = buttonID.split(";")[2];
        List<Button> buttons = getNeuraloopButton(player, poID, type);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.neuraloop.choosePurge"), player, PlayerForm.REPRESENTATION)
                        .with("deck", type),
                Lang.of(player),
                player.getGame(),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("neuraloopPart2")
    private void neuraloopPart2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String poID = buttonID.split(";")[1];
        String type = buttonID.split(";")[2];
        String relic = buttonID.split(";")[3];
        player.removeRelic(relic);
        player.removeExhaustedRelic(relic);
        RelicHelper.resolveRelicLossEffects(game, player, relic);
        game.removeRevealedObjective(poID);
        RevealPublicObjectiveService.unpinRevealedObjective(game, poID);
        boolean itself = "neuraloop".equals(relic);
        String gamePing = game.getPing();
        MessageHelper.sendMessageToCorrectChannel(
                player,
                RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.neuraloop.using"), player, PlayerForm.REPRESENTATION),
                                "gamePing",
                                gamePing)
                        .with("purged", itself ? "itself" : "other")
                        .with(
                                "relic",
                                Arg.raw(itself ? "" : Mapper.getRelic(relic).getName()))
                        .with("deck", type));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    RelicExploreTexts.withRaw(Msg.of("explore.relic.neuraloop.replacedFog"), "gamePing", gamePing)
                            .with("objective", Arg.raw(poID)),
                    game);
        }
        if ("stage1".equalsIgnoreCase(type)) {
            RevealPublicObjectiveService.revealS1(game, event, true);
        } else if ("stage2".equalsIgnoreCase(type)) {
            RevealPublicObjectiveService.revealS2(game, event, true);
        } else {
            RevealPublicObjectiveService.revealSO(game, game.getActionsChannel());
        }
        ButtonHelper.deleteMessage(event);
    }
}
