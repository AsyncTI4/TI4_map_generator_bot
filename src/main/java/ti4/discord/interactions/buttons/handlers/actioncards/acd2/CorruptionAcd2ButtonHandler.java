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
import ti4.helpers.ButtonHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.objectives.RevealPublicObjectiveService;

@UtilityClass
class CorruptionAcd2ButtonHandler {

    @ButtonHandler("resolveCorruption")
    public static void resolveCorruption(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Integer> entry :
                game.getRevealedPublicObjectives().entrySet()) {
            String poId = entry.getKey();
            int stage = corruptionStageOf(poId);
            if (stage == 0) {
                continue;
            }
            PublicObjectiveModel po = Mapper.getPublicObjective(poId);
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "resolveCorruptionStep2_" + entry.getValue(),
                    po.localizedName(Lang.of(game)),
                    stage == 1 ? CardEmojis.Public1 : CardEmojis.Public2));
        }

        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.corruptionAcd2.noObjectives").withPlayer(player).build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.corruptionAcd2.chooseObjective")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("resolveCorruptionStep2_")
    public static void resolveCorruptionStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Integer identifier = parseCorruptionInt(buttonID.replace("resolveCorruptionStep2_", ""));
        String revealedId = identifier == null ? null : corruptionRevealedObjectiveById(game, identifier);
        int stage = revealedId == null ? 0 : corruptionStageOf(revealedId);
        if (revealedId == null || stage == 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.corruptionAcd2.objectiveNotFound")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        String topId = corruptionTopOfDeck(game, stage);
        if (topId == null) {
            game.shuffleObjectiveDeck(stage);
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.corruptionAcd2.deckEmpty")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("stage", stage)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        PublicObjectiveModel topCard = Mapper.getPublicObjective(topId);
        PublicObjectiveModel revealed = Mapper.getPublicObjective(revealedId);

        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "resolveCorruptionReplace_" + identifier,
                Msg.of("ac.corruptionAcd2.replace.button").with("card", Arg.model(ModelType.PUBLIC_OBJECTIVE, topId)),
                game,
                stage == 1 ? CardEmojis.Public1 : CardEmojis.Public2));
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "resolveCorruptionKeep_" + stage,
                Msg.of("ac.corruptionAcd2.keep.button").with("card", Arg.model(ModelType.PUBLIC_OBJECTIVE, revealedId)),
                game));

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageEmbedsToCardsInfoThread(
                player,
                Msg.of("ac.corruptionAcd2.topCard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("stage", stage)
                        .with("card", Arg.model(ModelType.PUBLIC_OBJECTIVE, revealedId))
                        .build(game),
                List.of(topCard.getRepresentationEmbed()));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.corruptionAcd2.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                buttons);
    }

    @ButtonHandler("resolveCorruptionReplace_")
    public static void resolveCorruptionReplace(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Integer identifier = parseCorruptionInt(buttonID.replace("resolveCorruptionReplace_", ""));
        String revealedId = identifier == null ? null : corruptionRevealedObjectiveById(game, identifier);
        int stage = revealedId == null ? 0 : corruptionStageOf(revealedId);
        if (revealedId == null || stage == 0 || corruptionTopOfDeck(game, stage) == null) {
            if (stage == 1 || stage == 2) {
                game.shuffleObjectiveDeck(stage);
            }
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.corruptionAcd2.cannotReplace")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }

        PublicObjectiveModel oldPo = Mapper.getPublicObjective(revealedId);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.corruptionAcd2.replaced")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("card", Arg.model(ModelType.PUBLIC_OBJECTIVE, revealedId))
                        .with("stage", stage)
                        .build(game));

        // Reveal the peeked card from the deck (like Incentive Program), then return the replaced objective and
        // shuffle.
        if (stage == 1) {
            RevealPublicObjectiveService.revealS1FromDeck(game, event);
        } else {
            RevealPublicObjectiveService.revealS2FromDeck(game, event);
        }
        game.shuffleObjectiveBackIntoDeck(identifier);
    }

    @ButtonHandler("resolveCorruptionKeep_")
    public static void resolveCorruptionKeep(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Integer stage = parseCorruptionInt(buttonID.replace("resolveCorruptionKeep_", ""));
        if (stage != null && (stage == 1 || stage == 2)) {
            game.shuffleObjectiveDeck(stage);
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                game.getActionsChannel(),
                Msg.of("ac.corruptionAcd2.kept")
                        .withFaction(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(game));
    }

    // The top card of the deck itself (not the peekable upcoming objectives), matching the deck-based reveal below.
    private static String corruptionTopOfDeck(Game game, int stage) {
        List<String> deck = stage == 1 ? game.getPublicObjectives1() : game.getPublicObjectives2();
        return deck == null || deck.isEmpty() ? null : deck.getFirst();
    }

    private static int corruptionStageOf(String poId) {
        if (Mapper.getPublicObjectivesStage1().containsKey(poId)) {
            return 1;
        }
        if (Mapper.getPublicObjectivesStage2().containsKey(poId)) {
            return 2;
        }
        return 0;
    }

    private static String corruptionRevealedObjectiveById(Game game, int identifier) {
        for (Map.Entry<String, Integer> entry :
                game.getRevealedPublicObjectives().entrySet()) {
            if (entry.getValue() != null && entry.getValue() == identifier) {
                return entry.getKey();
            }
        }
        return null;
    }

    private static Integer parseCorruptionInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
