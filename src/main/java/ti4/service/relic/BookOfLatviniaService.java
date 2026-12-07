package ti4.service.relic;

import java.util.HashSet;
import java.util.Set;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Helper;
import ti4.helpers.RelicExploreTexts;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.emoji.MiscEmojis;
import ti4.service.megagame.MegagameGroupService;

public final class BookOfLatviniaService {

    private static final String id = "bookoflatvinia";

    private static RelicModel relic() {
        return Mapper.getRelic(id);
    }

    public static void purgeBookOfLatvinia(ButtonInteractionEvent event, Game game, Player player) {
        Set<String> skips = new HashSet<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            Planet p = game.getUnitHolderFromPlanet(planet);
            if (p != null) {
                skips.addAll(p.getTechSpecialities());
            }
        }
        for (TechnologyType type : TechnologyType.mainFour) {
            if (!skips.contains(type.toString())) {
                stealSpeakerToken(game, player);
                return;
            }
        }
        scoreBookOfLatviniaPoint(event, game, player);
    }

    private static void stealSpeakerToken(Game game, Player player) {
        String group = MegagameGroupService.isActive(game) ? MegagameGroupService.groupOf(game, player) : null;
        if (group != null) {
            stealGroupSpeakerToken(game, player, group);
            return;
        }
        Player prevSpeaker = game.getSpeaker();
        game.setSpeaker(player);

        MessageHelper.sendMessageToCorrectChannel(
                prevSpeaker,
                RelicExploreTexts.withRaw(
                        RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.bookOfLatvinia.speakerTaken"),
                                prevSpeaker,
                                PlayerForm.REPRESENTATION),
                        "emoji",
                        String.valueOf(MiscEmojis.SpeakerToken)));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    RelicExploreTexts.withRaw(
                            RelicExploreTexts.withPlayer(
                                    Msg.of("explore.relic.bookOfLatvinia.speakerGained"),
                                    player,
                                    PlayerForm.REPRESENTATION),
                            "emoji",
                            String.valueOf(MiscEmojis.SpeakerToken)));
        }
    }

    private static void stealGroupSpeakerToken(Game game, Player player, String group) {
        Player prevSpeaker = MegagameGroupService.groupSpeaker(game, group);
        MegagameGroupService.setGroupSpeaker(game, group, player);
        MessageHelper.sendMessageToCorrectChannel(
                player,
                RelicExploreTexts.withRaw(
                                RelicExploreTexts.withPlayer(
                                        Msg.of("explore.relic.bookOfLatvinia.groupSpeakerTaken"),
                                        player,
                                        PlayerForm.REPRESENTATION),
                                "group",
                                MegagameGroupService.label(group))
                        .with("from", prevSpeaker == null ? "no" : "yes")
                        .with("previous", Arg.raw(prevSpeaker == null ? "" : prevSpeaker.getRepresentation()))
                        .with("emoji", Arg.raw(String.valueOf(MiscEmojis.SpeakerToken))));
    }

    private static void scoreBookOfLatviniaPoint(ButtonInteractionEvent event, Game game, Player player) {
        String book = relic().getName();
        Integer id = game.getRevealedPublicObjectives().getOrDefault(book, null);

        boolean added = id == null;
        if (added) {
            id = game.addCustomPO(book, 1);
        }
        game.scorePublicObjective(player.getUserID(), id);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                RelicExploreTexts.withPlayer(
                                Msg.of("explore.relic.bookOfLatvinia.scored"), player, PlayerForm.REPRESENTATION)
                        .with("added", added ? "yes" : "no"),
                RelicExploreTexts.lang(player),
                game);
        Helper.checkEndGame(game, player);
    }
}
