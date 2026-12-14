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
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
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
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.hunterNone").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game));
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.hunterPlanet").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game),
                    exploreButtons);
        }

        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.hunterOffer")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("cost", RELIC_TG_COST),
                                Lang.of(game),
                                game),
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
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.hunterPoor")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("cost", RELIC_TG_COST),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
            return;
        }
        if (player.getFragments().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("ac.effect.hunterEmpty").with("player", player.getRepresentationUnfogged()),
                                    Lang.of(player.getGame()),
                                    player.getGame()));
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
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.hunterPick")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("cost", RELIC_TG_COST),
                                Lang.of(player.getGame()),
                                player.getGame()),
                buttons);
    }

    @ButtonHandler("artifactHuntersPurge_")
    public static void artifactHuntersPurge(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String fragId = buttonID.replace("artifactHuntersPurge_", "");
        if (player.getTg() < RELIC_TG_COST || !player.getFragments().contains(fragId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), Msg.of("ac.effect.cost").with("card", "_Artifact Hunters_"), game);
            ButtonHelper.deleteMessage(event);
            return;
        }

        player.setTg(player.getTg() - RELIC_TG_COST);
        player.removeFragment(fragId);
        game.setNumberOfPurgedFragments(game.getNumberOfPurgedFragments() + 1);

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.hunterPaid")
                                        .with("player", player.getRepresentationUnfogged())
                                        .with("cost", RELIC_TG_COST)
                                        .with("emoji", fragmentEmoji(fragId))
                                        .with("fragment", fragmentLabel(player.getGame(), fragId)),
                                Lang.of(game),
                                game));
        MessageHelper.sendMessageToChannelWithButton(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("ac.effect.drawRelic").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                Buttons.green(
                        player.factionButtonChecker() + "drawRelic",
                        Msg.of("scs.actions.relic.button"),
                        Lang.of(game)));
    }

    private static String fragmentLabel(Game game, String fragId) {
        return switch (Mapper.getExplore(fragId).getType().toLowerCase()) {
            case "cultural" -> Texts.getBean().render(Msg.of("ac.effect.cultural"), Lang.of(game), game);
            case "industrial" -> Texts.getBean().render(Msg.of("ac.effect.industrial"), Lang.of(game), game);
            case "hazardous" -> Texts.getBean().render(Msg.of("ac.effect.hazardous"), Lang.of(game), game);
            default -> Texts.getBean().render(Msg.of("ac.effect.unknown"), Lang.of(game), game);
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
