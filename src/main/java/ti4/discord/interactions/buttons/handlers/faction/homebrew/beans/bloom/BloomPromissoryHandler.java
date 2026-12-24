package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom;

import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiAbilityHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.fow.PlanetTargetService.ResolvedTarget;
import ti4.service.transaction.SendPromissoryService;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class BloomPromissoryHandler {
    private static final String STARTER_CULTURE = "bepnbloom";
    private static final String SELECT_PARTNER = "selectStarterCulturePartner_";
    private static final String SELECT_HOLDER_PLANET = "selectStarterCultureHolderPlanet_";
    private static final String SELECT_FINAL_HOLDER_PLANET = "selectStarterCultureFinalHolderPlanet_";
    private static final String HOLDER_TARGET = "scHolderTgt_";
    private static final String FINAL_TARGET = "scFinalTgt_";

    public static void offerStarterCulture(Game game, Player holder) {
        List<Button> buttons = game.isFowMode() ? getFogPartnerButtons(game, holder) : getPartnerButtons(game, holder);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    holder.getCorrectChannel(),
                    holder.getRepresentationNoPing()
                            + " cannot resolve _Starter Culture_ because there is no eligible planet for both players.");
            return;
        }

        NewStuffHelper.sendPaginated(
                holder.getCorrectChannel(),
                getPartnerPrompt(holder),
                buttons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                getPartnerPrefix(holder));
    }

    public static void returnStarterCultureAtStatusStart(GenericInteractionCreateEvent event, Game game) {
        Player owner = game.getPNOwner(STARTER_CULTURE);
        if (owner == null) return;
        for (Player holder : game.getRealPlayers()) {
            if (holder != owner && holder.getPromissoryNotesInPlayArea().contains(STARTER_CULTURE)) {
                SendPromissoryService.returnPromissoryFromPlayAreaToOwner(event, game, holder, owner, STARTER_CULTURE);
            }
        }
    }

    @ButtonHandler(SELECT_PARTNER)
    public static void selectPartner(ButtonInteractionEvent event, Game game, Player holder, String buttonID) {
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                getPartnerPrompt(holder),
                () -> game.isFowMode() ? getFogPartnerButtons(game, holder) : getPartnerButtons(game, holder),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                getPartnerPrefix(holder))) {
            return;
        }
        Player partner = game.getPlayerFromColorOrFaction(buttonID.substring(SELECT_PARTNER.length()));
        if (game.isFowMode()) {
            offerFogPartnerPlanets(event, game, holder, partner);
            return;
        }
        if (partner == null
                || partner == holder
                || getPartnerPlanetButtons(game, holder, partner).isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        NewStuffHelper.sendPaginated(
                holder.getCorrectChannel(),
                getPartnerPlanetPrompt(game, holder, partner),
                getPartnerPlanetButtons(game, holder, partner),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                getPartnerPlanetPrefix(holder, partner));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(SELECT_HOLDER_PLANET)
    public static void selectPartnerPlanet(ButtonInteractionEvent event, Game game, Player holder, String buttonID) {
        String[] payload = buttonID.substring(SELECT_HOLDER_PLANET.length()).split("\\|", 2);
        Player partner = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        String partnerPlanet = payload.length == 2 ? payload[1] : null;
        if (partner != null
                && NewStuffHelper.turnPage(
                        event,
                        buttonID,
                        getPartnerPlanetPrompt(game, holder, partner),
                        () -> getPartnerPlanetButtons(game, holder, partner),
                        List.of(Buttons.DECLINE_DELETE_BUTTONS),
                        getPartnerPlanetPrefix(holder, partner))) {
            return;
        }
        if (partner == null || !isEligiblePlanet(game, partner, holder, partnerPlanet)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> holderPlanetButtons = getFinalHolderPlanetButtons(game, holder, partner);
        if (holderPlanetButtons.isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        addInfantryIntoCoexistence(event, game, holder, partnerPlanet);
        NewStuffHelper.sendPaginated(
                partner.getCorrectChannel(),
                partner.getRepresentationUnfogged() + ", choose a planet controlled by "
                        + (game.isFowMode() ? "another player" : holder.getRepresentationNoPing())
                        + " that contains their ground forces for _Starter Culture_.",
                holderPlanetButtons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET
                        + FoWHelper.factionOrColorForButtonId(holder) + "|");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(SELECT_FINAL_HOLDER_PLANET)
    public static void selectHolderPlanet(ButtonInteractionEvent event, Game game, Player partner, String buttonID) {
        String[] payload =
                buttonID.substring(SELECT_FINAL_HOLDER_PLANET.length()).split("\\|", 2);
        Player holder = payload.length == 2 ? game.getPlayerFromColorOrFaction(payload[0]) : null;
        String holderPlanet = payload.length == 2 ? payload[1] : null;
        if (holder != null
                && NewStuffHelper.turnPage(
                        event,
                        buttonID,
                        partner.getRepresentationUnfogged() + ", choose a planet controlled by "
                                + (game.isFowMode() ? "another player" : holder.getRepresentationNoPing())
                                + " that contains their ground forces for _Starter Culture_.",
                        () -> getFinalHolderPlanetButtons(game, holder, partner),
                        List.of(Buttons.DECLINE_DELETE_BUTTONS),
                        partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET
                                + FoWHelper.factionOrColorForButtonId(holder) + "|")) {
            return;
        }
        if (holder == null || !isEligiblePlanet(game, holder, partner, holderPlanet)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        completeStarterCulture(event, game, holder, partner, holderPlanet);
    }

    @ButtonHandler(HOLDER_TARGET)
    public static void selectFogPartnerPlanet(ButtonInteractionEvent event, Game game, Player holder, String buttonID) {
        Player partner = PlanetTargetService.ownerFromSegment(game, buttonID, HOLDER_TARGET);
        PlanetTargetSpec spec = partner == null ? null : targetSpec(game, holder, partner, HOLDER_TARGET);
        if (spec != null && PlanetTargetService.handlePlanetPage(event, game, holder, buttonID, spec)) {
            return;
        }
        ResolvedTarget target = spec == null || !hasOwnHostPlanet(game, holder)
                ? null
                : PlanetTargetService.resolve(
                        game,
                        holder,
                        buttonID,
                        spec,
                        resolved -> isEligibleIgnoringVision(game, partner, holder, resolved.planetId()));
        if (target == null) {
            PlanetTargetService.fizzle(event, holder);
            return;
        }
        addInfantryIntoCoexistence(event, game, holder, target.planetId());
        MessageHelper.sendMessageToChannelWithButtons(
                partner.getCorrectChannel(),
                Msg.of("homebrew.bloomPromissory.anotherPlayerPlaced1InfantryInto")
                        .withPlayer(partner, PlayerForm.UNFOGGED)
                        .with("planet", Helper.getPlanetRepresentation(target.planetId(), game))
                        .build(game),
                PlanetTargetService.targetButtons(
                        game, partner, targetSpec(game, partner, holder, FINAL_TARGET), List.of()));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(FINAL_TARGET)
    public static void selectFogHolderPlanet(ButtonInteractionEvent event, Game game, Player partner, String buttonID) {
        Player holder = PlanetTargetService.ownerFromSegment(game, buttonID, FINAL_TARGET);
        PlanetTargetSpec spec = holder == null ? null : targetSpec(game, partner, holder, FINAL_TARGET);
        if (spec != null && PlanetTargetService.handlePlanetPage(event, game, partner, buttonID, spec)) {
            return;
        }
        ResolvedTarget target = spec == null
                ? null
                : PlanetTargetService.resolve(
                        game,
                        partner,
                        buttonID,
                        spec,
                        resolved -> isEligibleIgnoringVision(game, holder, partner, resolved.planetId()));
        if (target == null) {
            PlanetTargetService.fizzle(event, partner);
            return;
        }
        completeStarterCulture(event, game, holder, partner, target.planetId());
    }

    private static void offerFogPartnerPlanets(ButtonInteractionEvent event, Game game, Player holder, Player partner) {
        if (partner == null || partner == holder) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                holder.getCorrectChannel(),
                getPartnerPlanetPrompt(game, holder, partner),
                PlanetTargetService.targetButtons(
                        game, holder, targetSpec(game, holder, partner, HOLDER_TARGET), List.of()));
        ButtonHelper.deleteMessage(event);
    }

    private static void completeStarterCulture(
            ButtonInteractionEvent event, Game game, Player holder, Player partner, String holderPlanet) {
        addInfantryIntoCoexistence(event, game, partner, holderPlanet);
        ButtonHelperAbilities.oceanBoundCheck(game);
        ThurvialiAbilityHandler.checkRadiantGrafting(game);
        BloomAbilityHandler.syncCoexistingAbilities(game, holder);
        BloomAbilityHandler.syncCoexistingAbilities(game, partner);

        MessageHelper.sendMessageToChannel(
                partner.getCorrectChannel(),
                partner.getRepresentationUnfogged() + " and "
                        + (game.isFowMode() ? "another player" : holder.getRepresentation())
                        + " placed 1 infantry each into coexistence with _Starter Culture_.");
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    holder.getCorrectChannel(),
                    Msg.of("homebrew.bloomPromissory.placed1InfantryIntoCoexistenceOn")
                            .withPlayer(holder, PlayerForm.UNFOGGED)
                            .with("player2", Arg.player(partner, PlayerForm.REPRESENTATION_NO_PING))
                            .with("planet", Helper.getPlanetRepresentation(holderPlanet, game))
                            .build(game));
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getPartnerButtons(Game game, Player holder) {
        return game.getRealPlayers().stream()
                .filter(partner -> partner != holder)
                .filter(partner ->
                        !getPartnerPlanetButtons(game, holder, partner).isEmpty())
                .filter(partner ->
                        !getHolderPlanetButtons(game, holder, partner, "").isEmpty())
                .map(partner -> FoWHelper.fogSafeTargetButton(
                        holder.factionButtonChecker() + SELECT_PARTNER + FoWHelper.factionOrColorForButtonId(partner),
                        "green",
                        partner,
                        holder))
                .toList();
    }

    private static List<Button> getPartnerPlanetButtons(Game game, Player holder, Player partner) {
        if (holder == null || partner == null) {
            return List.of();
        }
        return partner.getPlanets().stream()
                .filter(planetName -> isEligiblePlanet(game, partner, holder, planetName))
                .sorted()
                .map(planetName -> Buttons.green(
                        holder.factionButtonChecker() + SELECT_HOLDER_PLANET
                                + FoWHelper.factionOrColorForButtonId(partner) + "|" + planetName,
                        Helper.getPlanetRepresentation(planetName, game)))
                .toList();
    }

    private static List<Button> getHolderPlanetButtons(Game game, Player holder, Player partner, String ignored) {
        return getFinalHolderPlanetButtons(game, holder, partner);
    }

    private static List<Button> getFinalHolderPlanetButtons(Game game, Player holder, Player partner) {
        return holder.getPlanets().stream()
                .filter(planetName -> isEligiblePlanet(game, holder, partner, planetName))
                .sorted()
                .map(planetName -> Buttons.green(
                        partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET
                                + FoWHelper.factionOrColorForButtonId(holder) + "|" + planetName,
                        Helper.getPlanetRepresentation(planetName, game)))
                .toList();
    }

    private static List<Button> getFogPartnerButtons(Game game, Player holder) {
        if (!hasOwnHostPlanet(game, holder)) {
            return List.of();
        }
        return game.getRealPlayersExcludingThis(holder).stream()
                .map(partner -> FoWHelper.fogSafeTargetButton(
                        holder.factionButtonChecker() + SELECT_PARTNER + FoWHelper.factionOrColorForButtonId(partner),
                        "green",
                        partner))
                .toList();
    }

    private static PlanetTargetSpec targetSpec(Game game, Player chooser, Player controller, String token) {
        Set<String> visibleNow = FoWHelper.getTilePositionsToShow(game, chooser);
        boolean controlKnownEverywhere = FoWHelper.canSeeStatsOfPlayer(game, controller, chooser);
        return PlanetTargetSpec.of(chooser.factionButtonChecker() + token + controller.getColor())
                .excludingSelf()
                .where(planet -> {
                    Tile tile = game.getTileFromPlanet(planet.getName());
                    if (tile == null || tile.isHomeSystem(game)) return false;
                    if (visibleNow.contains(tile.getPosition())) {
                        return isHostPlanet(game, controller, planet.getName());
                    }
                    return !controlKnownEverywhere || controller.getPlanets().contains(planet.getName());
                });
    }

    private static boolean hasOwnHostPlanet(Game game, Player controller) {
        return controller.getPlanets().stream().anyMatch(planetName -> isHostPlanet(game, controller, planetName));
    }

    private static boolean isEligiblePlanet(Game game, Player controller, Player infantryOwner, String planetName) {
        return isEligibleIgnoringVision(game, controller, infantryOwner, planetName)
                && canSeeInFog(game, controller, infantryOwner, game.getTileFromPlanet(planetName));
    }

    private static boolean isEligibleIgnoringVision(
            Game game, Player controller, Player infantryOwner, String planetName) {
        return controller != null
                && infantryOwner != null
                && controller != infantryOwner
                && isHostPlanet(game, controller, planetName);
    }

    private static boolean isHostPlanet(Game game, Player controller, String planetName) {
        if (!controller.getPlanets().contains(planetName)) {
            return false;
        }
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        return planet != null && tile != null && !tile.isHomeSystem(game) && planet.hasGroundForces(controller);
    }

    private static boolean canSeeInFog(Game game, Player controller, Player viewer, Tile tile) {
        return !game.isFowMode()
                || FoWHelper.canSeeStatsOfPlayer(game, controller, viewer)
                || FoWHelper.getTilePositionsToShow(game, viewer).contains(tile.getPosition());
    }

    private static void addInfantryIntoCoexistence(
            ButtonInteractionEvent event, Game game, Player infantryOwner, String planetName) {
        Tile tile = game.getTileFromPlanet(planetName);
        String coexistenceFlag = game.getStoredValue("coexistFlag");
        game.setStoredValue("coexistFlag", "yes");
        try {
            AddUnitService.addUnits(event, tile, game, infantryOwner.getColor(), "1 infantry " + planetName);
        } finally {
            if (coexistenceFlag.isEmpty()) {
                game.removeStoredValue("coexistFlag");
            } else {
                game.setStoredValue("coexistFlag", coexistenceFlag);
            }
        }
    }

    private static String getPartnerPrompt(Player holder) {
        return holder.getRepresentationUnfogged() + ", choose another player for _Starter Culture_.";
    }

    private static String getPartnerPlanetPrompt(Game game, Player holder, Player partner) {
        return holder.getRepresentationUnfogged() + ", choose a planet controlled by "
                + (game.isFowMode() ? "another player" : partner.getRepresentationNoPing())
                + " that contains their ground forces for _Starter Culture_.";
    }

    private static String getPartnerPrefix(Player holder) {
        return holder.factionButtonChecker() + SELECT_PARTNER;
    }

    private static String getPartnerPlanetPrefix(Player holder, Player partner) {
        return holder.factionButtonChecker() + SELECT_HOLDER_PLANET + FoWHelper.factionOrColorForButtonId(partner)
                + "|";
    }
}
