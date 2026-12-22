package ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.vyserix;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.TechnologyModel;
import ti4.model.TechnologyModel.TechnologyType;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class VyserixLeaderHandler {

    public static void resolveCommanderOnResearch(Game game, Player player, TechnologyModel tech) {
        if (tech.isUnitUpgrade() || !game.playerHasLeaderUnlockedOrAlliance(player, "vyserixcommander")) {
            return;
        }
        int matchingPlanets = countPlanetsWithSpecialtyOf(game, player, tech);
        if (matchingPlanets == 0) {
            return;
        }
        String tgChange = player.gainTG(matchingPlanets, true);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " gained " + matchingPlanets + " trade good"
                        + (matchingPlanets == 1 ? "" : "s") + " " + tgChange
                        + " from Soluxar, the Vyserix commander, for controlling " + matchingPlanets
                        + " planet" + (matchingPlanets == 1 ? "" : "s")
                        + " with a technology specialty matching " + tech.getNameRepresentation() + ".");
    }

    private static int countPlanetsWithSpecialtyOf(Game game, Player player, TechnologyModel tech) {
        Set<TechnologyType> matchingColors = getMatchingColors(tech);
        int count = 0;
        for (String planetID : player.getPlanets()) {
            Planet planet = ButtonHelper.getUnitHolderFromPlanetName(planetID, game);
            if (planet != null && matchingColors.stream().anyMatch(planet::hasTechSpecialty)) {
                count++;
            }
        }
        return count;
    }

    private static Set<TechnologyType> getMatchingColors(TechnologyModel tech) {
        Set<TechnologyType> colors = EnumSet.noneOf(TechnologyType.class);
        colors.addAll(tech.getTypes());
        colors.retainAll(TechnologyType.mainFour);
        return colors;
    }

    public static void offerHeroAttachmentButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        String message = player.getRepresentation()
                + ", choose a non-home planet without a technology specialty to attach _Triangulation_ to.";
        if (game.isFowMode()) {
            // The card's own text ("1 non-home planet on the game board") is unrestricted by knowledge - but
            // that reach is already there via Blind Target, which accepts any real planet name and isn't
            // gated on fog knowledge at resolution either.
            buttons = PlanetTargetService.targetButtons(
                    game,
                    player,
                    PlanetTargetSpec.of(player.factionButtonChecker() + "vyserixHeroAttach")
                            .where(p -> !p.isHomePlanet()
                                    && !p.isFake()
                                    && p.getTechSpecialities().isEmpty())
                            .withPageNavPrefix(player.factionButtonChecker() + "vyserixHeroAttach_"),
                    buttons);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            return;
        }
        for (String planet : game.getPlanets()) {
            Planet planetInfo = game.getPlanetsInfo().get(planet);
            if (planetInfo == null
                    || planetInfo.isHomePlanet()
                    || planetInfo.isFake()
                    || game.getTileFromPlanet(planet) == null
                    || !planetInfo.getTechSpecialities().isEmpty()) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "vyserixHeroAttach_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    @ButtonHandler("vyserixHeroAttach_")
    public static void resolveHeroAttach(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        var spec = PlanetTargetSpec.of(player.factionButtonChecker() + "vyserixHeroAttach")
                .where(p -> !p.isHomePlanet()
                        && !p.isFake()
                        && p.getTechSpecialities().isEmpty())
                .withPageNavPrefix(player.factionButtonChecker() + "vyserixHeroAttach_");
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, spec)) return;
        String planet = buttonID.replace("vyserixHeroAttach_", "");
        Tile tile = game.getTileFromPlanet(planet);
        Planet unitHolder = game.getPlanetsInfo().get(planet);
        // These were builder-only filters; a blind-typed target never passed through the list, so without
        // re-checking here the hero could attach all four specialties to a home planet or to one that
        // already has a specialty.
        if (tile == null
                || unitHolder == null
                || unitHolder.isHomePlanet()
                || unitHolder.isFake()
                || !unitHolder.getTechSpecialities().isEmpty()) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        tile.addToken("attachment_biotic.png", planet);
        tile.addToken("attachment_cybernetic.png", planet);
        tile.addToken("attachment_propulsion.png", planet);
        tile.addToken("attachment_warfare.png", planet);
        VyserixAbilityHandler.ignoreScatteredLegionsOn(game, planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.vyserixLeader.attachedTriangulationToItNowCounts")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game));
        Player planetOwner = game.getPlayerThatControlsPlanet(planet);
        if (game.isFowMode() && planetOwner != null && planetOwner != player) {
            MessageHelper.sendMessageToChannel(
                    planetOwner.getCorrectChannel(),
                    Msg.of("homebrew.vyserixLeader.attachedAnAttachmentToItNow")
                            .withPlayer(planetOwner, PlayerForm.REPRESENTATION)
                            .with("player2", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
        }
        if (player.getPlanets().contains(planet)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("homebrew.vyserixLeader.placed1PdsOnDueTo")
                            .with("faction", player.getFactionEmoji())
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
            AddUnitService.addUnits(event, tile, game, player.getColor(), "pds " + planet);
        }
        ButtonHelper.deleteMessage(event);
    }
}
