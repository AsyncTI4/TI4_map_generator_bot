package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.explore.ExploreService;
import ti4.service.planet.PlanetService;

@UtilityClass
class ReconstructionAcd2ButtonHandler {

    @ButtonHandler("resolveReconstruction")
    public static void resolveReconstruction(Player player, Game game, ButtonInteractionEvent event) {
        Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (activeSystem == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.noActiveSystem")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        List<Button> buttons = getReconstructionPlanetButtons(game, player, activeSystem);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.noPlanets").withPlayer(player).build(game));
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.reconstructionAcd2.chooseAPlanetYouControlIn")
                        .withPlayer(player)
                        .with("system", activeSystem.getRepresentationForButtons(game, player))
                        .build(game),
                buttons);
    }

    @ButtonHandler("reconstructionStep2_")
    public static void resolveReconstructionStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.replace("reconstructionStep2_", "");
        Planet planetHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (planetHolder == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.planetNotFound")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        PlanetService.refreshPlanet(player, planet);
        List<Button> buttons = getReconstructionTraitButtons(game, planetHolder);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.readiedWithReconstructionItHasNo")
                            .withPlayer(player)
                            .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                            .build(game));
            return;
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.reconstructionAcd2.readiedWithReconstructionChooseTheMatching")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                        .build(game),
                buttons);
    }

    @ButtonHandler("reconstructionStep3_")
    public static void resolveReconstructionStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String info = buttonID.replace("reconstructionStep3_", "");
        int splitIndex = info.lastIndexOf('_');
        if (splitIndex < 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.failed").withPlayer(player).build(game));
            return;
        }
        String planet = info.substring(0, splitIndex);
        String trait = info.substring(splitIndex + 1);
        Tile tile = game.getTileFromPlanet(planet);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        if (tile == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.reconstructionAcd2.systemNotFound")
                            .withPlayer(player)
                            .build(game));
            return;
        }

        StringBuilder sb = new StringBuilder(Msg.of("ac.reconstruction.reveal")
                .withPlayer(player)
                .with("trait", Msg.of("homebrew.planet.traitName.button").with("trait", StringUtils.capitalize(trait)))
                .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                .build(game));

        int attachmentsResolved = 0;
        for (int x = 0; x < 3; x++) {
            String cardId = game.drawExplore(trait);
            if (cardId == null) {
                sb.append(Msg.of("ac.reconstruction.empty").build(game));
                break;
            }

            ExploreModel explore = Mapper.getExplore(cardId);
            if (explore == null) {
                continue;
            }

            String cardName = explore.getNameRepresentation(Lang.of(game));
            if (Constants.ATTACH.equalsIgnoreCase(explore.getResolution())) {
                sb.append(Msg.of("ac.reconstruction.attach")
                        .with("card", cardName)
                        .build(game));
                attachmentsResolved++;
                String messageText = Msg.of("ac.reconstructionAcd2.resolvedAnAttachmentWithReconstructionOn")
                        .withPlayer(player)
                        .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game))
                        .build(game);
                ExploreService.resolveExplore(event, cardId, tile, planet, messageText, player, game);
            } else {
                sb.append(Msg.of("ac.reconstruction.discard")
                        .with("card", cardName)
                        .build(game));
            }
        }

        sb.append("\n").append(getReconstructionLoreQuip(attachmentsResolved).build(game));
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), sb.toString());
    }

    private static Msg getReconstructionLoreQuip(int attachmentsResolved) {
        return switch (attachmentsResolved) {
            case 0 -> Msg.of("ac.reconstructionAcd2.quip.rock");
            case 1 -> Msg.of("ac.reconstructionAcd2.quip.buildIt");
            case 2 -> Msg.of("ac.reconstructionAcd2.quip.rebuild");
            default -> Msg.of("ac.reconstructionAcd2.quip.luck");
        };
    }

    private static List<Button> getReconstructionPlanetButtons(Game game, Player player, Tile activeSystem) {
        List<Button> buttons = new ArrayList<>();
        for (Planet planet : activeSystem.getPlanetUnitHolders()) {
            if (player.getPlanets().contains(planet.getName())) {
                buttons.add(Buttons.gray(
                        "reconstructionStep2_" + planet.getName(),
                        Helper.getPlanetRepresentation(planet.getName(), game)));
            }
        }
        return buttons;
    }

    private static List<Button> getReconstructionTraitButtons(Game game, Planet planet) {
        String planetId = planet.getName();
        List<Button> buttons = new ArrayList<>();
        Set<String> explorationTraits = new HashSet<>(planet.getPlanetTypes());
        for (String trait : explorationTraits) {
            if ("cultural".equals(trait)) {
                buttons.add(Buttons.blue(
                        "reconstructionStep3_" + planetId + "_" + trait,
                        Msg.of("common.cultural.button"),
                        game,
                        ExploreEmojis.Cultural));
            }
            if ("industrial".equals(trait)) {
                buttons.add(Buttons.green(
                        "reconstructionStep3_" + planetId + "_" + trait,
                        Msg.of("common.industrial.button"),
                        game,
                        ExploreEmojis.Industrial));
            }
            if ("hazardous".equals(trait)) {
                buttons.add(Buttons.red(
                        "reconstructionStep3_" + planetId + "_" + trait,
                        Msg.of("common.hazardous.button"),
                        game,
                        ExploreEmojis.Hazardous));
            }
        }
        return buttons;
    }
}
