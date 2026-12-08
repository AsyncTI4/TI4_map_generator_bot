package ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom;

import java.util.List;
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
import ti4.message.MessageHelper;
import ti4.service.transaction.SendPromissoryService;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class BloomPromissoryHandler {
    private static final String STARTER_CULTURE = "bepnbloom";
    private static final String SELECT_PARTNER = "selectStarterCulturePartner_";
    private static final String SELECT_HOLDER_PLANET = "selectStarterCultureHolderPlanet_";
    private static final String SELECT_FINAL_HOLDER_PLANET = "selectStarterCultureFinalHolderPlanet_";

    public static void offerStarterCulture(Game game, Player holder) {
        List<Button> buttons = getPartnerButtons(game, holder);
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
                () -> getPartnerButtons(game, holder),
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                getPartnerPrefix(holder))) {
            return;
        }
        Player partner = game.getPlayerFromColorOrFaction(buttonID.substring(SELECT_PARTNER.length()));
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
                partner.getRepresentationNoPing() + ", choose a planet controlled by "
                        + (game.isFowMode() ? "another player" : holder.getRepresentationNoPing())
                        + " that contains their ground forces for _Starter Culture_.",
                holderPlanetButtons,
                List.of(Buttons.DECLINE_DELETE_BUTTONS),
                partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET + holder.getFaction() + "|");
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
                        partner.getRepresentationNoPing() + ", choose a planet controlled by "
                                + (game.isFowMode() ? "another player" : holder.getRepresentationNoPing())
                                + " that contains their ground forces for _Starter Culture_.",
                        () -> getFinalHolderPlanetButtons(game, holder, partner),
                        List.of(Buttons.DECLINE_DELETE_BUTTONS),
                        partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET + holder.getFaction() + "|")) {
            return;
        }
        if (holder == null || !isEligiblePlanet(game, holder, partner, holderPlanet)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        addInfantryIntoCoexistence(event, game, partner, holderPlanet);
        ButtonHelperAbilities.oceanBoundCheck(game);
        ThurvialiAbilityHandler.checkRadiantGrafting(game);
        BloomAbilityHandler.syncCoexistingAbilities(game, holder);
        BloomAbilityHandler.syncCoexistingAbilities(game, partner);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                partner.getRepresentationNoPing() + " and "
                        + (game.isFowMode() ? "another player" : holder.getRepresentationNoPing())
                        + " placed 1 infantry each into coexistence with _Starter Culture_.");
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    holder.getCorrectChannel(),
                    holder.getRepresentation() + ", " + partner.getRepresentationNoPing() + " placed 1 infantry into"
                            + " coexistence on " + Helper.getPlanetRepresentation(holderPlanet, game)
                            + " with _Starter Culture_.");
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
                        holder.factionButtonChecker() + SELECT_PARTNER + partner.getFaction(),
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
                        holder.factionButtonChecker() + SELECT_HOLDER_PLANET + partner.getFaction() + "|" + planetName,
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
                        partner.factionButtonChecker() + SELECT_FINAL_HOLDER_PLANET + holder.getFaction() + "|"
                                + planetName,
                        Helper.getPlanetRepresentation(planetName, game)))
                .toList();
    }

    private static boolean isEligiblePlanet(Game game, Player controller, Player infantryOwner, String planetName) {
        if (controller == null
                || infantryOwner == null
                || controller == infantryOwner
                || !controller.getPlanets().contains(planetName)) {
            return false;
        }
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        Tile tile = game.getTileFromPlanet(planetName);
        return planet != null
                && tile != null
                && !tile.isHomeSystem(game)
                && planet.hasGroundForces(controller)
                && canSeeInFog(game, controller, infantryOwner, tile);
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
        return holder.getRepresentationNoPing() + ", choose another player for _Starter Culture_.";
    }

    private static String getPartnerPlanetPrompt(Game game, Player holder, Player partner) {
        return holder.getRepresentationNoPing() + ", choose a planet controlled by "
                + (game.isFowMode() ? "another player" : partner.getRepresentationNoPing())
                + " that contains their ground forces for _Starter Culture_.";
    }

    private static String getPartnerPrefix(Player holder) {
        return holder.factionButtonChecker() + SELECT_PARTNER;
    }

    private static String getPartnerPlanetPrefix(Player holder, Player partner) {
        return holder.factionButtonChecker() + SELECT_HOLDER_PLANET + partner.getFaction() + "|";
    }
}
