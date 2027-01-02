package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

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
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;

@UtilityClass
class ArtifactHuntersAcd2ButtonHandler {

    private static final int RELIC_TG_COST = 4;

    @ButtonHandler("resolveArtifactHunters")
    public static void resolveArtifactHunters(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);

        List<Button> exploreButtons = ButtonHelper.getButtonsToExploreAllPlanets(player, game);
        if (exploreButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.hunterNone")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.hunterPlanet")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(game),
                    exploreButtons);
        }

        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Msg.of("ac.effect.hunterOffer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("cost", RELIC_TG_COST)
                        .build(game),
                Buttons.green(
                        player.factionButtonChecker() + "artifactHuntersRelic",
                        Msg.of("ac.effect.purge.button"),
                        Lang.of(game)));
    }

    @ButtonHandler("artifactHuntersRelic")
    public static void artifactHuntersRelic(Player player, ButtonInteractionEvent event) {
        if (player.getTg() < RELIC_TG_COST) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.hunterPoor")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("cost", RELIC_TG_COST)
                            .build(player.getGame()));
            return;
        }
        if (player.getFragments().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.hunterEmpty")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player.getGame()));
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (String fragId : player.getFragments()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "artifactHuntersPurge_" + fragId,
                    Msg.of("ac.effect.purgeFragment.button").with("fragment", fragmentLabel(player.getGame(), fragId)),
                    Lang.of(player.getGame()),
                    fragmentEmoji(fragId)));
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(player)));

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.hunterPick")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("cost", RELIC_TG_COST)
                        .build(player.getGame()),
                buttons);
    }

    @ButtonHandler("artifactHuntersPurge_")
    public static void artifactHuntersPurge(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String fragId = buttonID.replace("artifactHuntersPurge_", "");
        if (player.getTg() < RELIC_TG_COST || !player.getFragments().contains(fragId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.cost").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_hunters")),
                    game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.setTg(player.getTg() - RELIC_TG_COST);
        player.removeFragment(fragId);
        game.setNumberOfPurgedFragments(game.getNumberOfPurgedFragments() + 1);

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.hunterPaid")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("cost", RELIC_TG_COST)
                        .with("emoji", fragmentEmoji(fragId))
                        .with("fragment", fragmentLabel(player.getGame(), fragId))
                        .build(game));
        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Msg.of("ac.effect.drawRelic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(game),
                Buttons.green(
                        player.factionButtonChecker() + "drawRelic", Msg.of("common.drawRelic.button"), Lang.of(game)));
    }

    private static String fragmentLabel(Game game, String fragId) {
        return switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
            case "cultural" -> Msg.of("ac.effect.cultural").build(game);
            case "industrial" -> Msg.of("ac.effect.industrial").build(game);
            case "hazardous" -> Msg.of("ac.effect.hazardous").build(game);
            default -> Msg.of("ac.effect.unknown").build(game);
        };
    }

    private static String fragmentEmoji(String fragId) {
        return switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
            case "cultural" -> ExploreEmojis.CFrag.toString();
            case "industrial" -> ExploreEmojis.IFrag.toString();
            case "hazardous" -> ExploreEmojis.HFrag.toString();
            default -> ExploreEmojis.UFrag.toString();
        };
    }
}
