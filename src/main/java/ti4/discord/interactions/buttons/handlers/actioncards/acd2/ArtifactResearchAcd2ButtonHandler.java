package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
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
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.tech.ListTechService;

@UtilityClass
class ArtifactResearchAcd2ButtonHandler {

    @ButtonHandler("resolveArtifactResearch")
    public static void resolveArtifactResearch(Player player, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        if (player.getFragments().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.emptyResearch")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player.getGame()));
            return;
        }
        sendDiscardButtons(player, 0);
    }

    @ButtonHandler("artifactResearchDiscard_")
    public static void artifactResearchDiscard(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.replace("artifactResearchDiscard_", "").split("_", 2);
        ButtonHelper.deleteMessage(event);
        if (parts.length < 2) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_research")),
                    game);
            return;
        }
        int discarded;
        try {
            discarded = Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_research")),
                    game);
            return;
        }
        String fragId = parts[1];
        if (!player.getFragments().contains(fragId)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.fragment").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_research")),
                    game);
            return;
        }

        player.removeFragment(fragId);
        game.discardExplore(fragId);
        discarded++;
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.effect.discarded")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("emoji", fragmentEmoji(fragId))
                        .with("fragment", fragmentLabel(player.getGame(), fragId))
                        .build(game));
        if (player.getFragments().isEmpty()) {
            sendTechButtons(player, game, discarded);
        } else {
            sendDiscardButtons(player, discarded);
        }
    }

    @ButtonHandler("artifactResearchDone_")
    public static void artifactResearchDone(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        try {
            sendTechButtons(player, game, Integer.parseInt(buttonID.replace("artifactResearchDone_", "")));
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.failed").with("card", Arg.model(ModelType.ACTION_CARD, "artifact_research")),
                    game);
        }
    }

    private static void sendDiscardButtons(Player player, int discarded) {
        List<Button> buttons = new ArrayList<>();
        for (String fragId : player.getFragments()) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "artifactResearchDiscard_" + discarded + "_" + fragId,
                    Msg.of("ac.effect.discard.button").with("fragment", fragmentLabel(player.getGame(), fragId)),
                    Lang.of(player.getGame()),
                    fragmentEmoji(fragId)));
        }
        if (discarded > 0) {
            buttons.add(Buttons.blue(
                    player.factionButtonChecker() + "artifactResearchDone_" + discarded,
                    Msg.of("ac.effect.doneDiscard.button").with("count", discarded),
                    Lang.of(player.getGame())));
        } else {
            buttons.add(Buttons.cancelDeleteButtons(Lang.of(player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.researchDiscard")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", discarded)
                        .build(player.getGame()),
                buttons);
    }

    private static void sendTechButtons(Player player, Game game, int discarded) {
        if (discarded < 1) return;
        List<TechnologyModel> techs = getEligibleTechs(player, game, discarded);
        if (techs.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.unavailable")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("count", discarded)
                            .build(game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.effect.researchTech")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", discarded)
                        .build(game),
                ListTechService.getTechButtons(techs, player, "free"));
    }

    static List<TechnologyModel> getEligibleTechs(Player player, Game game, int discarded) {
        List<TechnologyModel> techs = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (TechnologyType techType : TechnologyType.mainFive) {
            for (TechnologyModel tech : ListTechService.getAllTechOfAType(game, techType.toString(), player)) {
                if (seen.add(tech.getAlias())
                        && tech.getRequirements().orElse("").length() <= discarded) {
                    techs.add(tech);
                }
            }
        }
        return techs;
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
