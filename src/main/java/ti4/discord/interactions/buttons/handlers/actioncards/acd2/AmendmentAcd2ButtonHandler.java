package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.RevealPublicObjectiveService;

@UtilityClass
class AmendmentAcd2ButtonHandler {

    @ButtonHandler("resolveAmendmentStep1")
    public static void resolveAmendmentStep1(Player player, Game game, ButtonInteractionEvent event) {
        String error = ActionCardHelper.playAC(event, game, player, "amendment", game.getMainGameChannel());
        if (error != null) {
            MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), error);
            return;
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("amendmentPickObjective")
    public static void amendmentPickObjective(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> po : game.getRevealedPublicObjectives().entrySet()) {
            String poID = po.getKey();
            List<String> scorers = game.getScoredPublicObjectives().getOrDefault(poID, List.of());
            if (scorers.contains(player.getUserID())) {
                PublicObjectiveModel poModel = Mapper.getPublicObjective(poID);
                if (poModel != null) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + "amendmentChooseObjective_" + poID,
                            Msg.of("ac.amendmentAcd2.purge.button")
                                    .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, poID)),
                            game));
                }
            }
        }

        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("ac.amendmentAcd2.noObjectives")
                            .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                            .build(game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("ac.amendmentAcd2.chooseObjective")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
    }

    @ButtonHandler("amendmentChooseObjective_")
    public static void amendmentChooseObjective(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String poID = buttonID.replace("amendmentChooseObjective_", "");
        PublicObjectiveModel poModel = Mapper.getPublicObjective(poID);
        Arg.Value objective = poModel != null
                ? Arg.model(ModelType.PUBLIC_OBJECTIVE, poID)
                : Arg.raw(CustomObjective.englishName(poID));
        String poName = poModel != null ? poModel.getName() : CustomObjective.englishName(poID);
        int poPoints =
                poModel != null ? poModel.getPoints() : game.getCustomPublicVP().getOrDefault(poID, 0);

        List<String> scorers = new ArrayList<>(game.getScoredPublicObjectives().getOrDefault(poID, List.of()));
        if (!scorers.isEmpty()) {
            String purgedObjectiveName = poName + " (PURGED)";
            Integer purgedObjectiveId = game.addCustomPO(purgedObjectiveName, poPoints);
            for (String userID : scorers) {
                game.scorePublicObjective(userID, purgedObjectiveId);
            }
        }
        game.removeRevealedObjective(poID);

        String objectivePurgeMessage = game.isFowMode()
                ? Msg.of("ac.amendmentAcd2.purgedInFog").build(game)
                : Msg.of("ac.amendmentAcd2.purged")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("objective", objective)
                        .build(game);
        MessageHelper.sendMessageToChannel(game.getActionsChannel(), objectivePurgeMessage);

        List<Button> stageButtons = new ArrayList<>();
        stageButtons.add(Buttons.green(
                player.factionButtonChecker() + "amendmentRevealStage1",
                Msg.of("ac.amendmentAcd2.revealStage1.button"),
                game));
        stageButtons.add(Buttons.blue(
                player.factionButtonChecker() + "amendmentRevealStage2",
                Msg.of("ac.amendmentAcd2.revealStage2.button"),
                game));

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("ac.amendmentAcd2.chooseStage")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                stageButtons);
    }

    @ButtonHandler("amendmentRevealStage1")
    public static void amendmentRevealStage1(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        RevealPublicObjectiveService.revealS1FromDeck(game, event);
    }

    @ButtonHandler("amendmentRevealStage2")
    public static void amendmentRevealStage2(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        RevealPublicObjectiveService.revealS2FromDeck(game, event);
    }
}
