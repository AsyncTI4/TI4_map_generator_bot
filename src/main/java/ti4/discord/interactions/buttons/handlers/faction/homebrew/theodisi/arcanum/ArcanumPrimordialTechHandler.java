package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.ids.AutoAssignGroundHitsButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FOWPlusService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;

@UtilityClass
public class ArcanumPrimordialTechHandler {
    private static final List<String> PRIMORDIAL_TECHS =
            List.of("tharcanumpmy", "tharcanumpmg", "tharcanumpmr", "tharcanumpmb");
    // Miracle
    private static final String MIRACLE = "tharcanumpmg";
    private static final String DISCARD_AC = "miracleAcDiscard";
    private static final String GAIN_CC = "miracleGainCC";
    private static final String PLACE_INF = "miraclePlaceFourInf";
    private static final String SELECT_AC = "miracleSelectAcToDiscard_";
    private static final String PLACE_INFANTRY = "miraclePlaceInfantry_";
    private static final String FINISH_INFANTRY = "miracleFinishInfantry_";
    private static final String INFANTRY_PLACED = "miracleInfantryPlaced_";
    private static final String PLACE_THREE_INFANTRY = "miraclePlaceThreeInfantry_";
    // Fabricate
    private static final String FABRICATE_STATION = "fabricatestation";
    private static final String FABRICATE_TECH = "tharcanumpmy";
    private static final String FABRICATE_SELECT_SOURCE = "fabricateStationSource_";
    private static final String FABRICATE_SELECT_SYSTEM = "fabricateStationSystem_";
    private static final String FABRICATE_PLACE_UNIT = "fabricateStationPlace_";
    // Disintegrate
    private static final String DISINTEGRATE = "tharcanumpmr";
    private static final String DISINTEGRATE_HIT = "arcanumDisintegrateHit_";
    private static final String DISINTEGRATE_DESTROY = "arcanumDisintegrateDestroy_";
    private static final String DISINTEGRATE_DESTROY_UNIT = "arcanumDisintegrateDestroyUnit_";
    // Plane Shift
    private static final String PLANE_SHIFT = "tharcanumpmb";
    private static final String PLANE_SHIFT_SELECT_SYSTEM = "planeShiftSystem_";
    private static final String PLANE_SHIFT_PENDING = "planeShiftPending";
    private static final String PLANE_SHIFT_PLAYER = "planeShiftPlayer";
    private static final String PLANE_SHIFT_SYSTEM = "planeShiftSystem";

    // Forbidden Knowledge
    public static boolean isPrimordialTechnology(String tech) {
        return tech != null && PRIMORDIAL_TECHS.contains(AliasHandler.resolveTech(tech));
    }

    public static boolean canGainPrimordialTechnology(Player player, String primordialTech) {
        if (player == null || primordialTech == null) {
            return false;
        }

        String resolvedPrimordialTech = AliasHandler.resolveTech(primordialTech);
        if (!PRIMORDIAL_TECHS.contains(resolvedPrimordialTech)) {
            return false;
        }

        TechnologyModel primordialModel = Mapper.getTech(resolvedPrimordialTech);
        TechnologyModel.TechnologyType primordialType = primordialModel == null ? null : primordialModel.getFirstType();
        if (primordialType == null) {
            return false;
        }

        return player.getTechs().stream()
                        .map(AliasHandler::resolveTech)
                        .filter(tech -> !PRIMORDIAL_TECHS.contains(tech))
                        .map(Mapper::getTech)
                        .filter(tech -> tech != null && tech.getTypes().contains(primordialType))
                        .count()
                >= 4;
    }

    // Power Word: Miracle
    public static void resolvePowerWordMiracle(GenericInteractionCreateEvent event, Game game, Player player) {
        if (game == null
                || player == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            return;
        }
        ComponentActionHelper.serveNextComponentActionButtons(event, game, player);

        player.setTacticalCC(player.getTacticalCC() + 1);
        ActionCardHelper.drawActionCards(player, 1);
        List<Button> buttons = getPowerWordMiraclePlanetButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing()
                            + " gained 1 command token in their tactic pool and drew 1 action card with _Power Word: Miracle_, but has no eligible controlled planet for the infantry.");
            return;
        }
        String message = player.getRepresentation()
                + " gained 1 command token in their tactic pool and drew 1 action card with _Power Word: Miracle_. Choose 1 controlled planet to place 3 infantry.";
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                NewStuffHelper.buttonPagination(buttons, player.factionButtonChecker() + PLACE_THREE_INFANTRY, 0));
    }

    private static List<Button> getPowerWordMiraclePlanetButtons(Game game, Player player) {
        return player.getPlanets().stream()
                .map(game::getUnitHolderFromPlanet)
                .filter(planet -> planet != null && !planet.isSpaceStation(game))
                .map(Planet::getName)
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + PLACE_THREE_INFANTRY + planet,
                        Msg.of("homebrew.arcanumPrimordialTech.place3InfantryOn.button")
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game),
                        UnitEmojis.infantry))
                .toList();
    }

    @ButtonHandler(PLACE_THREE_INFANTRY)
    public static void placeThreeMiracleInfantry(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String message = player.getRepresentation()
                + " gained 1 command token in their tactic pool and drew 1 action card with _Power Word: Miracle_. Choose 1 controlled planet to place 3 infantry.";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event,
                event.getMessageChannel(),
                getPowerWordMiraclePlanetButtons(game, player),
                message,
                player.factionButtonChecker() + PLACE_THREE_INFANTRY,
                buttonID)) {
            return;
        }
        String planetName = buttonID.substring(PLACE_THREE_INFANTRY.length());
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (planet == null || !player.getPlanets().contains(planetName) || planet.isSpaceStation(game)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        AddUnitService.addUnits(
                event, game.getTileFromPlanet(planetName), game, player.getColor(), "3 gf " + planetName);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.arcanumPrimordialTech.placed3InfantryOnWithPower")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DISCARD_AC)
    public static void getAcDiscardButtons(ButtonInteractionEvent event, Game game, Player player) {
        if (game == null
                || player == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            return;
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);

        List<Button> discardButtons = new ArrayList<>();
        for (Map.Entry<String, Integer> actionCard : player.getActionCards().entrySet()) {
            discardButtons.add(Buttons.blue(
                    player.factionButtonChecker() + SELECT_AC + actionCard.getValue(),
                    "(" + actionCard.getValue() + ") "
                            + Mapper.getActionCard(actionCard.getKey()).getName(),
                    CardEmojis.getACEmoji(game)));
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentation() + ", please choose an action card to discard.",
                discardButtons);
    }

    @ButtonHandler(SELECT_AC)
    public static void resolveMiracleAcDiscard(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (player == null
                || game == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            return;
        }

        int handIndex;
        try {
            handIndex = Integer.parseInt(buttonID.substring(SELECT_AC.length()));
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        if (!player.getExhaustedTechs().contains(MIRACLE)
                || !player.getActionCards().containsValue(handIndex)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        ActionCardHelper.discardAC(event, game, player, handIndex);
        ActionCardHelper.drawActionCards(player, 2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(GAIN_CC)
    public static void resolveMiracleCCGain(ButtonInteractionEvent event, Game game, Player player) {
        if (player == null
                || game == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            return;
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);

        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation() + ", please choose where to gain 1 command token.",
                ButtonHelper.getGainCCButtons(player));
    }

    @ButtonHandler(PLACE_INF)
    public static void getMiracleInfantryPlacementButtons(ButtonInteractionEvent event, Game game, Player player) {
        if (game == null
                || player == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            return;
        }

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        int round = game.getRound();
        game.setStoredValue(INFANTRY_PLACED + player.getFaction() + "_" + round, "0");
        List<Button> planetButtons = getMiracleInfantryButtons(game, player, round);
        if (planetButtons.isEmpty()) {
            game.removeStoredValue(INFANTRY_PLACED + player.getFaction() + "_" + round);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + " has no eligible planet for the infantry.");
            return;
        }

        String message = player.getRepresentation()
                + ", please choose planets on which to place up to 4 infantry with _Power Word: Miracle_.";
        String buttonPrefix = player.factionButtonChecker() + PLACE_INFANTRY + round + "_";
        Button done = Buttons.red(player.factionButtonChecker() + FINISH_INFANTRY + round, "Done Placing Infantry");
        List<Button> displayedButtons = planetButtons.size() < 25
                ? new ArrayList<>(planetButtons)
                : NewStuffHelper.buttonPagination(planetButtons, List.of(done), buttonPrefix, 25, 0, false);
        if (planetButtons.size() < 25) {
            displayedButtons.add(done);
        }
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, displayedButtons);
    }

    @ButtonHandler(PLACE_INFANTRY)
    public static void placeMiracleInfantry(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null
                || player == null
                || !player.hasTech(MIRACLE)
                || !player.getExhaustedTechs().contains(MIRACLE)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String placementData = buttonID.substring(PLACE_INFANTRY.length());
        int separator = placementData.indexOf('_');
        if (separator < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        int round;
        try {
            round = Integer.parseInt(placementData.substring(0, separator));
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String stateKey = INFANTRY_PLACED + player.getFaction() + "_" + round;
        String placedValue = game.getStoredValue(stateKey);
        if (round != game.getRound() || placedValue.isEmpty()) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> planetButtons = getMiracleInfantryButtons(game, player, round);
        String message = player.getRepresentation()
                + ", please choose planets on which to place up to 4 infantry with _Power Word: Miracle_.";
        String buttonPrefix = player.factionButtonChecker() + PLACE_INFANTRY + round + "_";
        Button done = Buttons.red(player.factionButtonChecker() + FINISH_INFANTRY + round, "Done Placing Infantry");
        String planetName = placementData.substring(separator + 1);
        if (planetName.startsWith("page")) {
            try {
                int page = Integer.parseInt(planetName.substring("page".length()));
                NewStuffHelper.sendOrEditButtons(
                        event,
                        event.getMessageChannel(),
                        message,
                        NewStuffHelper.buttonPagination(planetButtons, List.of(done), buttonPrefix, 25, page, false));
            } catch (NumberFormatException e) {
                ButtonHelper.deleteMessage(event);
            }
            return;
        }

        int placed;
        try {
            placed = Integer.parseInt(placedValue);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        Planet planet = game.getUnitHolderFromPlanet(planetName);
        if (placed >= 4) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + " has already placed all 4 infantry. Press **Done Placing Infantry** when finished.");
            return;
        }
        if (planet == null
                || !player.getPlanetsAllianceMode().contains(planetName)
                || planet.isSpaceStation(game)
                || planet.getTokenList().stream().anyMatch(token -> token.contains("dmz"))) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        AddUnitService.addUnits(
                event, game.getTileFromPlanet(planetName), game, player.getColor(), "1 gf " + planetName);
        game.setStoredValue(stateKey, String.valueOf(placed + 1));
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("homebrew.arcanumPrimordialTech.placed1InfantryOnWithPower")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("planet", Helper.getPlanetRepresentation(planetName, game))
                        .with("placed", (placed + 1))
                        .with(
                                "detail",
                                (placed == 3
                                        ? Msg.of("homebrew.choice.pressDonePlacingInfantryWhenFinished")
                                        : Msg.EMPTY))
                        .build(game));
    }

    @ButtonHandler(FINISH_INFANTRY)
    public static void finishMiracleInfantry(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null || player == null) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        try {
            int round = Integer.parseInt(buttonID.substring(FINISH_INFANTRY.length()));
            game.removeStoredValue(INFANTRY_PLACED + player.getFaction() + "_" + round);
        } catch (NumberFormatException ignored) {
            // The message is still safe to remove if an old or malformed completion button is pressed.
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getMiracleInfantryButtons(Game game, Player player, int round) {
        List<Button> planetButtons = new ArrayList<>();
        for (String planetName : player.getPlanetsAllianceMode()) {
            Planet planet = game.getUnitHolderFromPlanet(planetName);
            if (planet == null
                    || planet.isSpaceStation(game)
                    || planet.getTokenList().stream().anyMatch(token -> token.contains("dmz"))) {
                continue;
            }
            planetButtons.add(Buttons.green(
                    player.factionButtonChecker() + PLACE_INFANTRY + round + "_" + planetName,
                    Msg.of("homebrew.arcanumPrimordialTech.add1InfantryTo.button")
                            .with("planet", Helper.getPlanetRepresentation(planetName, game))
                            .build(game),
                    UnitEmojis.infantry));
        }
        return planetButtons;
    }

    // Power Word: Plane Shift
    public static boolean canUsePowerWordPlaneShift(Game game, Player player) {
        if (game == null || player == null || player != game.getActivePlayer() || !player.hasTechReady(PLANE_SHIFT)) {
            return false;
        }
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : null;
        return game.getTileMap().values().stream()
                .anyMatch(tile ->
                        isPlaneShiftSystem(tile) && canPlaneShiftInto(game, player, tile.getPosition(), visible));
    }

    public static void resolvePowerWordPlaneShift(GenericInteractionCreateEvent event, Game game, Player player) {
        if (game == null
                || player == null
                || player != game.getActivePlayer()
                || !player.hasTech(PLANE_SHIFT)
                || !player.getExhaustedTechs().contains(PLANE_SHIFT)) {
            return;
        }

        List<Button> buttons = getPlaneShiftSystemButtons(game, player);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.noSystemWithoutPlanetsAvailable").build(game));
            return;
        }

        String prefix = player.factionButtonChecker() + PLANE_SHIFT_SELECT_SYSTEM;
        game.setStoredValue(PLANE_SHIFT_PENDING, player.getFaction());
        List<Button> displayedButtons =
                buttons.size() <= 25 ? buttons : NewStuffHelper.buttonPagination(buttons, null, prefix, 25, 0, false);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentation()
                        + ", choose the planetless system to activate with _Power Word: Plane Shift_.\n"
                        + "-# This tactical action does not spend or place a command token, and you ignore anomaly effects.",
                displayedButtons);
    }

    @ButtonHandler(PLANE_SHIFT_SELECT_SYSTEM)
    public static void selectPlaneShiftSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (game == null
                || player == null
                || player != game.getActivePlayer()
                || !player.hasTech(PLANE_SHIFT)
                || !player.getExhaustedTechs().contains(PLANE_SHIFT)
                || !player.getFaction().equalsIgnoreCase(game.getStoredValue(PLANE_SHIFT_PENDING))) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> buttons = getPlaneShiftSystemButtons(game, player);
        String prefix = player.factionButtonChecker() + PLANE_SHIFT_SELECT_SYSTEM;
        String message = player.getRepresentation()
                + ", choose the planetless system to activate with _Power Word: Plane Shift_.\n"
                + "-# This tactical action does not spend or place a command token, and you ignore anomaly effects.";
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, event.getMessageChannel(), buttons, message, prefix, buttonID)) {
            return;
        }

        String position = buttonID.substring(PLANE_SHIFT_SELECT_SYSTEM.length());
        Tile tile = game.getTileByPosition(position);
        if (!isPlaneShiftSystem(tile) || !canPlaneShiftInto(game, player, position, null)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        // The normal tactical-action handler handles every subsequent step; its activation-cost hook recognizes
        // this scoped state and skips only Plane Shift's command-token placement.
        game.removeStoredValue(PLANE_SHIFT_PENDING);
        game.setStoredValue(PLANE_SHIFT_PLAYER, player.getFaction());
        game.setStoredValue(PLANE_SHIFT_SYSTEM, position);
        ButtonHelperTacticalAction.selectActiveSystem(player, game, event, "ringTile_" + position);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("homebrew.arcanumPrimordialTech.activatedWithPowerWordPlaneShift")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static boolean planeShiftIgnoresAnomalies(Game game, Player player) {
        String activeSystem = game == null ? null : game.getActiveSystem();
        return game != null
                && player != null
                && player.getFaction().equalsIgnoreCase(game.getStoredValue(PLANE_SHIFT_PLAYER))
                && activeSystem != null
                && activeSystem.equalsIgnoreCase(game.getStoredValue(PLANE_SHIFT_SYSTEM));
    }

    public static void clearPowerWordPlaneShift(Game game) {
        if (game != null) {
            game.removeStoredValue(PLANE_SHIFT_PENDING);
            game.removeStoredValue(PLANE_SHIFT_PLAYER);
            game.removeStoredValue(PLANE_SHIFT_SYSTEM);
        }
    }

    private static List<Button> getPlaneShiftSystemButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<String> visible = game.isFowMode() ? FoWHelper.getTilePositionsToShow(game, player) : null;
        for (Tile tile : game.getTileMap().values()) {
            if (isPlaneShiftSystem(tile) && canPlaneShiftInto(game, player, tile.getPosition(), visible)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + PLANE_SHIFT_SELECT_SYSTEM + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player),
                        tile.getTileEmoji(player)));
            }
        }
        return buttons;
    }

    private static String disintegrateNameShownTo(Game game) {
        return game.isFowMode() ? "a technology" : "_Power Word: Disintegrate_";
    }

    private static boolean canPlaneShiftInto(Game game, Player player, String position, Set<String> visible) {
        if (!game.isFowMode()) return true;
        return FoWHelper.knowsTile(game, player, position)
                && FOWPlusService.canActivatePosition(position, player, game, visible);
    }

    private static boolean isPlaneShiftSystem(Tile tile) {
        return tile != null
                && tile.getTileModel() != null
                && !tile.getTileModel().isHyperlane()
                && !"silver_flame".equalsIgnoreCase(tile.getTileID())
                && tile.getPlanetUnitHolders().isEmpty();
    }

    // Power Word: Disintegrate
    public static List<Button> getDisintegrateCombatButtons(
            Player player, Player opponent, Tile tile, UnitHolder combatHolder) {
        if (player == null
                || opponent == null
                || tile == null
                || combatHolder == null
                || !player.hasTech(DISINTEGRATE)) {
            return List.of();
        }

        String payload =
                tile.getPosition() + "|" + combatHolder.getName() + "|" + FoWHelper.factionOrColorForButtonId(opponent);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                player.factionButtonChecker() + DISINTEGRATE_HIT + payload, "Produce 1 Hit", TechEmojis.WarfareTech));
        if (player.hasTechReady(DISINTEGRATE)) {
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + DISINTEGRATE_DESTROY + payload,
                    "Exhaust Power Word: Disintegrate",
                    TechEmojis.WarfareTech));
        }
        return buttons;
    }

    @ButtonHandler(DISINTEGRATE_HIT)
    public static void produceDisintegrateHit(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        DisintegrateCombat combat = getDisintegrateCombat(game, player, buttonID, DISINTEGRATE_HIT);
        if (combat == null || !player.hasTech(DISINTEGRATE)) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        boolean spaceCombat = "space".equals(combat.holder().getName());
        List<Button> buttons = new ArrayList<>();
        if (spaceCombat) {
            buttons.add(Buttons.green(
                    combat.opponent().factionButtonChecker()
                            + "autoAssignSpaceHits_"
                            + combat.tile().getPosition()
                            + "_1",
                    "Auto-assign 1 Hit"));
            buttons.add(Buttons.red(
                    combat.opponent().factionButtonChecker()
                            + "getDamageButtons_"
                            + combat.tile().getPosition()
                            + "deleteThis_spacecombat",
                    "Manually Assign 1 Hit"));
        } else {
            buttons.add(Buttons.green(
                    combat.opponent().factionButtonChecker()
                            + AutoAssignGroundHitsButtonIds.format(
                                    combat.holder().getName(), 1),
                    "Auto-assign 1 Hit"));
            buttons.add(Buttons.red(
                    combat.opponent().factionButtonChecker()
                            + "getDamageButtons_"
                            + combat.tile().getPosition()
                            + "deleteThis_groundcombat",
                    "Manually Assign 1 Hit"));
        }
        FoWHelper.sendButtonsToAffected(
                game,
                event.getMessageChannel(),
                combat.opponent(),
                combat.opponent().getRepresentationNoPing() + ", assign 1 hit from " + disintegrateNameShownTo(game)
                        + ".",
                buttons);
    }

    @ButtonHandler(DISINTEGRATE_DESTROY)
    public static void exhaustDisintegrateToDestroyUnit(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        DisintegrateCombat combat = getDisintegrateCombat(game, player, buttonID, DISINTEGRATE_DESTROY);
        if (combat == null || !player.hasTechReady(DISINTEGRATE)) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (UnitKey unitKey : combat.holder().getUnitKeysForPlayer(combat.opponent())) {
            UnitModel unit = combat.opponent().getUnitFromUnitKey(unitKey);
            if (!isDisintegrateCombatUnit(combat.holder(), unit)) {
                continue;
            }
            for (UnitState state : UnitState.values()) {
                if (combat.holder().getUnitCountForState(unitKey, state) < 1) {
                    continue;
                }
                String stateLabel = state == UnitState.none ? "" : state.humanDescr() + " ";
                buttons.add(Buttons.red(
                        combat.opponent().factionButtonChecker()
                                + DISINTEGRATE_DESTROY_UNIT
                                + combat.tile().getPosition()
                                + "|"
                                + combat.holder().getName()
                                + "|"
                                + FoWHelper.factionOrColorForButtonId(player)
                                + "|"
                                + unitKey.unitType().value
                                + "|"
                                + state.name(),
                        "Destroy " + stateLabel + unitKey.humanReadableName()));
            }
        }
        if (buttons.isEmpty()) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        player.exhaustTech(DISINTEGRATE);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        FoWHelper.sendButtonsToAffected(
                game,
                event.getMessageChannel(),
                combat.opponent(),
                combat.opponent().getRepresentationNoPing() + ", choose 1 participating unit to destroy due to "
                        + disintegrateNameShownTo(game) + ".",
                buttons);
    }

    @ButtonHandler(DISINTEGRATE_DESTROY_UNIT)
    public static void destroyDisintegrateUnit(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String[] payload =
                buttonID.substring(DISINTEGRATE_DESTROY_UNIT.length()).split("\\|", 5);
        Tile tile = payload.length == 5 ? game.getTileByPosition(payload[0]) : null;
        UnitHolder holder = tile == null || payload.length != 5
                ? null
                : tile.getUnitHolders().get(payload[1]);
        Player techOwner = payload.length == 5 ? game.getPlayerFromColorOrFaction(payload[2]) : null;
        UnitType unitType = payload.length == 5 ? Units.findUnitType(payload[3]) : null;
        UnitState state = payload.length == 5 ? Units.findUnitState(payload[4]) : null;
        if (tile == null
                || holder == null
                || techOwner == null
                || !techOwner.hasTech(DISINTEGRATE)
                || unitType == null
                || state == null
                || !isDisintegrateCombat(game, techOwner, player, tile, holder)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        UnitKey unitKey = holder.getUnitKeysForPlayer(player).stream()
                .filter(key -> key.unitType() == unitType)
                .findFirst()
                .orElse(null);
        UnitModel unit = unitKey == null ? null : player.getUnitFromUnitKey(unitKey);
        if (unitKey == null
                || !isDisintegrateCombatUnit(holder, unit)
                || holder.getUnitCountForState(unitKey, state) < 1) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        DestroyUnitService.destroyUnit(event, tile, game, new ParsedUnit(unitKey, 1, holder.getName()), true, state);
        ButtonHelper.deleteMessage(event);
        String destroyed = player.getRepresentationNoPing() + " destroyed 1 "
                + unitKey.humanReadableName().toLowerCase() + " due to ";
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), destroyed + disintegrateNameShownTo(game) + ".");
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    techOwner.getCorrectChannel(), destroyed + "_Power Word: Disintegrate_.");
        }
    }

    private static DisintegrateCombat getDisintegrateCombat(
            Game game, Player player, String buttonID, String buttonPrefix) {
        String[] payload = buttonID.substring(buttonPrefix.length()).split("\\|", 3);
        Tile tile = payload.length == 3 ? game.getTileByPosition(payload[0]) : null;
        UnitHolder holder = tile == null || payload.length != 3
                ? null
                : tile.getUnitHolders().get(payload[1]);
        Player opponent = payload.length == 3 ? game.getPlayerFromColorOrFaction(payload[2]) : null;
        return isDisintegrateCombat(game, player, opponent, tile, holder)
                ? new DisintegrateCombat(tile, holder, opponent)
                : null;
    }

    private static boolean isDisintegrateCombat(
            Game game, Player player, Player opponent, Tile tile, UnitHolder holder) {
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        return combat != null
                && player != null
                && opponent != null
                && player != opponent
                && tile != null
                && holder != null
                && combat.factions().contains(player.getFaction())
                && combat.factions().contains(opponent.getFaction())
                && (combat.tilePosition() == null || combat.tilePosition().equals(tile.getPosition()))
                && (combat.unitHolderName() == null || combat.unitHolderName().equals(holder.getName()))
                && holder.getUnitKeysForPlayer(player).stream()
                        .map(player::getUnitFromUnitKey)
                        .anyMatch(unit -> isDisintegrateCombatUnit(holder, unit))
                && holder.getUnitKeysForPlayer(opponent).stream()
                        .map(opponent::getUnitFromUnitKey)
                        .anyMatch(unit -> isDisintegrateCombatUnit(holder, unit));
    }

    private static boolean isDisintegrateCombatUnit(UnitHolder holder, UnitModel unit) {
        return unit != null && ("space".equals(holder.getName()) ? unit.getIsShip() : unit.getIsGroundForce());
    }

    private record DisintegrateCombat(Tile tile, UnitHolder holder, Player opponent) {}

    // Power Word: Fabricate station ability
    public static void offerFabricateStationProduction(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!canUseFabricateStation(game, player)) {
            return;
        }
        if (!game.getStoredValue("producedUnitCostFor" + player.getFaction()).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + " must finish paying for their existing production before using **Mass Production**.");
            return;
        }
        // Completed productions intentionally retain this list for their summary; Fabricate starts a new build.
        player.resetProducedUnits();

        List<Button> sourceButtons = getFabricateSourceButtons(game, player);
        if (sourceButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + " has no system with PRODUCTION available for **Mass Production**.");
            return;
        }

        String message = player.getRepresentation()
                + ", please choose the system whose PRODUCTION you will use for **Mass Production**.";
        String buttonPrefix = player.factionButtonChecker() + FABRICATE_SELECT_SOURCE;
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                sourceButtons.size() < 25
                        ? sourceButtons
                        : NewStuffHelper.buttonPagination(sourceButtons, null, buttonPrefix, 25, 0, false));
    }

    @ButtonHandler(FABRICATE_SELECT_SOURCE)
    public static void selectFabricateStationSource(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!canUseFabricateStation(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> sourceButtons = getFabricateSourceButtons(game, player);
        String message = player.getRepresentation()
                + ", please choose the system whose PRODUCTION you will use for **Mass Production**.";
        String buttonPrefix = player.factionButtonChecker() + FABRICATE_SELECT_SOURCE;
        String payload = buttonID.substring(FABRICATE_SELECT_SOURCE.length());
        if (payload.startsWith("page")) {
            sendFabricatePage(event, message, sourceButtons, buttonPrefix, payload.substring("page".length()), null);
            return;
        }

        Tile source = game.getTileByPosition(payload);
        if (!isFabricateSource(game, player, source)
                || getFabricateSystemButtons(game, player, source).isEmpty()) {
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation()
                            + " no longer has an eligible **Mass Production** source or destination.");
            return;
        }

        ButtonHelper.deleteMessage(event);
        sendFabricateSystemButtons(event, game, player, source);
    }

    @ButtonHandler(FABRICATE_SELECT_SYSTEM)
    public static void selectFabricateStationSystem(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!canUseFabricateStation(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String payload = buttonID.substring(FABRICATE_SELECT_SYSTEM.length());
        String[] systems = payload.split("\\|", 2);
        Tile source = systems.length == 2 ? game.getTileByPosition(systems[0]) : null;
        if (!isFabricateSource(game, player, source)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        List<Button> systemButtons = getFabricateSystemButtons(game, player, source);
        String message = getFabricateSystemMessage(game, player, source);
        String buttonPrefix = player.factionButtonChecker() + FABRICATE_SELECT_SYSTEM + source.getPosition() + "|";
        String selection = systems[1];
        if (selection.startsWith("page")) {
            sendFabricatePage(event, message, systemButtons, buttonPrefix, selection.substring("page".length()), null);
            return;
        }
        if ("choose".equals(selection)) {
            ButtonHelper.deleteMessage(event);
            sendFabricateSystemButtons(event, game, player, source);
            return;
        }

        Tile destination = game.getTileByPosition(selection);
        if (!isFabricateDestination(game, player, destination)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        ButtonHelper.deleteMessage(event);
        sendFabricateProductionButtons(event, game, player, source, destination, 0);
    }

    @ButtonHandler(FABRICATE_PLACE_UNIT)
    public static void placeFabricateStationUnit(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (!canUseFabricateStation(game, player)) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String[] placement = buttonID.substring(FABRICATE_PLACE_UNIT.length()).split("\\|", 3);
        Tile source = placement.length == 3 ? game.getTileByPosition(placement[0]) : null;
        Tile destination = placement.length == 3 ? game.getTileByPosition(placement[1]) : null;
        if (!isFabricateSource(game, player, source) || !isFabricateDestination(game, player, destination)) {
            ButtonHelper.deleteMessage(event);
            return;
        }
        if (placement[2].startsWith("page")) {
            try {
                sendFabricateProductionButtons(
                        event,
                        game,
                        player,
                        source,
                        destination,
                        Integer.parseInt(placement[2].substring("page".length())));
            } catch (NumberFormatException e) {
                ButtonHelper.deleteMessage(event);
            }
            return;
        }

        String standardPayload = placement[2].startsWith("_") ? placement[2].substring(1) : placement[2];
        int amount = getFabricateProducedUnitAmount(standardPayload);
        if (!isFabricatePlacementForDestination(game, destination, standardPayload)
                || amount < 1
                || getFabricateProducedUnitCount(player) + amount > getFabricateProductionLimit(game, player, source)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentation() + " cannot exceed the source system's PRODUCTION value of "
                            + getFabricateProductionLimit(game, player, source) + ".");
            return;
        }

        ButtonHelperModifyUnits.genericPlaceUnit("place_" + standardPayload, event, game, player);
    }

    private static void sendFabricateSystemButtons(
            GenericInteractionCreateEvent event, Game game, Player player, Tile source) {
        List<Button> buttons = getFabricateSystemButtons(game, player, source);
        String message = getFabricateSystemMessage(game, player, source);
        String buttonPrefix = player.factionButtonChecker() + FABRICATE_SELECT_SYSTEM + source.getPosition() + "|";
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                message,
                buttons.size() < 25
                        ? buttons
                        : NewStuffHelper.buttonPagination(buttons, null, buttonPrefix, 25, 0, false));
    }

    private static void sendFabricateProductionButtons(
            GenericInteractionCreateEvent event, Game game, Player player, Tile source, Tile destination, int page) {
        Map<String, Integer> producedUnits = new HashMap<>(player.getCurrentProducedUnits());
        String placePrefix = FABRICATE_PLACE_UNIT + source.getPosition() + "|" + destination.getPosition() + "|";
        List<Button> productionButtons =
                Helper.getPlaceUnitButtons(event, player, game, destination, "fabricateStation", placePrefix);
        player.resetProducedUnits();
        producedUnits.forEach(player::setProducedUnit);

        List<Button> extraButtons = List.of(
                Buttons.blue(
                        player.factionButtonChecker() + FABRICATE_SELECT_SYSTEM + source.getPosition() + "|choose",
                        "Choose Another System"),
                DoneButtonKind.PRODUCING.red(player.factionButtonChecker(), source.getPosition()),
                Buttons.gray(player.factionButtonChecker() + "resetProducedThings", "Reset Build"));
        String message = Msg.of("homebrew.arcanumPrimordialTech.useTheNormalProductionButtonsTo")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("system", destination.getRepresentationForButtons(game, player))
                .with("getFabricateProductionLimit", getFabricateProductionLimit(game, player, source))
                .with("system2", source.getRepresentationForButtons(game, player))
                .build(game);
        String buttonPrefix = player.factionButtonChecker() + placePrefix;
        List<Button> buttons = productionButtons.size() + extraButtons.size() <= 25
                ? appendFabricateButtons(productionButtons, extraButtons)
                : NewStuffHelper.buttonPagination(productionButtons, extraButtons, buttonPrefix, 25, page, false);
        NewStuffHelper.sendOrEditButtons(event, event.getMessageChannel(), message, buttons);
    }

    private static List<Button> getFabricateSystemButtons(Game game, Player player, Tile source) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (isFabricateDestination(game, player, tile)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + FABRICATE_SELECT_SYSTEM + source.getPosition() + "|"
                                + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        return buttons;
    }

    private static String getFabricateSystemMessage(Game game, Player player, Tile source) {
        return Msg.of("homebrew.arcanumPrimordialTech.chooseASystemInWhichTo")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("system", source.getRepresentationForButtons(game, player))
                .build(game);
    }

    private static boolean isFabricateSource(Game game, Player player, Tile tile) {
        return tile != null && getFabricateProductionLimit(game, player, tile) > 0;
    }

    private static int getFabricateProductionLimit(Game game, Player player, Tile source) {
        int production = Helper.getProductionValue(player, game, source, false);
        if (player.getSpentThingsThisWindow().contains("warmachine")) {
            production += 4;
        }
        for (String spent : player.getSpentThingsThisWindow()) {
            if (spent.startsWith("liquidation")
                    && !spent.replace("liquidation", "").isEmpty()) {
                production -= Integer.parseInt(spent.replace("liquidation", ""));
            }
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
            production += 2;
        }
        return Math.max(0, production);
    }

    private static int getFabricateProducedUnitCount(Player player) {
        return player.getCurrentProducedUnits().values().stream()
                .mapToInt(Integer::intValue)
                .sum();
    }

    private static int getFabricateProducedUnitAmount(String payload) {
        int separator = payload.indexOf('_');
        if (separator < 1) {
            return 0;
        }
        String unit = payload.substring(0, separator);
        return "2ff".equals(unit) || "2destroyer".equals(unit) || "2gf".equals(unit) ? 2 : 1;
    }

    private static boolean isFabricatePlacementForDestination(Game game, Tile destination, String payload) {
        int separator = payload.indexOf('_');
        if (separator < 1) {
            return false;
        }
        String location = payload.substring(separator + 1);
        if (location.startsWith("space")) {
            return destination.getPosition().equals(location.substring("space".length()));
        }
        if (destination.getPosition().equals(location)) {
            return true;
        }
        Tile planetTile = game.getTileFromPlanet(location);
        return planetTile == destination;
    }

    private static List<Button> appendFabricateButtons(List<Button> buttons, List<Button> extraButtons) {
        List<Button> allButtons = new ArrayList<>(buttons);
        allButtons.addAll(extraButtons);
        return allButtons;
    }

    private static boolean canUseFabricateStation(Game game, Player player) {
        return game != null
                && player != null
                && player.hasTech(FABRICATE_TECH)
                && player.getPlanets().contains(FABRICATE_STATION)
                && player.getExhaustedPlanetsAbilities().contains(FABRICATE_STATION);
    }

    private static List<Button> getFabricateSourceButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            int production = getFabricateProductionLimit(game, player, tile);
            if (production > 0) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + FABRICATE_SELECT_SOURCE + tile.getPosition(),
                        Msg.of("homebrew.arcanumPrimordialTech.production.button")
                                .with("system", tile.getRepresentationForButtons(game, player))
                                .with("production", production)
                                .build(game)));
            }
        }
        return buttons;
    }

    private static boolean isFabricateDestination(Game game, Player player, Tile tile) {
        return tile != null
                && FoWHelper.playerHasShipsInSystem(player, tile)
                && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game);
    }

    private static void sendFabricatePage(
            ButtonInteractionEvent event,
            String message,
            List<Button> buttons,
            String buttonPrefix,
            String pageValue,
            Button extraButton) {
        try {
            int page = Integer.parseInt(pageValue);
            List<Button> extraButtons = extraButton == null ? null : List.of(extraButton);
            NewStuffHelper.sendOrEditButtons(
                    event,
                    event.getMessageChannel(),
                    message,
                    NewStuffHelper.buttonPagination(buttons, extraButtons, buttonPrefix, 25, page, false));
        } catch (NumberFormatException e) {
            ButtonHelper.deleteMessage(event);
        }
    }
}
