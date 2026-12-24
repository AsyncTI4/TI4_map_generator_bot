package ti4.discord.interactions.buttons.handlers.unit;

import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.valhavn.ValhavnPromissoryHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumTechHandler;
import ti4.discord.interactions.buttons.ids.DifferentDestinationIds;
import ti4.discord.interactions.buttons.ids.DoneLandingIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTacticalAction;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.RemoveCommandCounterService;
import ti4.service.combat.CombatEventRecorder;
import ti4.service.fow.FOWPlusService;
import ti4.service.game.MonumentsService;
import ti4.service.regex.RegexService;
import ti4.service.tactical.TacticalActionOutputService;
import ti4.service.tactical.TacticalActionService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.tactical.planet.KyroFlagshipLandingButton;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

@UtilityClass
class TacticalActionButtonHandlers {

    @ButtonHandler("unitTacticalMove")
    @ButtonHandler("unitTacticalRemove")
    public static void newTacticalMoveUnits(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (StringUtils.isBlank(game.getActiveSystem())) {
            MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("tactical.move.noActiveAction"), game);
            return;
        }

        String regexSingleUnit = "unitTactical(?<type>Move|Remove)";
        regexSingleUnit += "_" + RegexHelper.posRegex(game);
        regexSingleUnit += "_" + RegexHelper.intRegex("amt");
        regexSingleUnit += "_" + RegexHelper.unitTypeRegex();
        regexSingleUnit += RegexHelper.optional("_" + RegexHelper.unitStateRegex());
        regexSingleUnit += RegexHelper.optional("_" + RegexHelper.planetNameRegex(game, "planet"));
        regexSingleUnit += RegexHelper.optional("_" + RegexHelper.colorRegex(game));
        regexSingleUnit += RegexHelper.optional("_" + "(?<reverse>reverse)");
        if (RegexService.runMatcher(
                regexSingleUnit,
                buttonID,
                matcher -> {
                    String moveOrRemove = matcher.group("type");
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    int amt = Integer.parseInt(matcher.group("amt"));
                    UnitType typeToMove = Units.findUnitType(matcher.group("unittype"));
                    boolean prefersState =
                            matcher.group("state") != null && StringUtils.isNotBlank(matcher.group("state"));
                    UnitState state = prefersState ? Units.findUnitState(matcher.group("state")) : UnitState.none;
                    String planetName = matcher.group("planet");
                    boolean reverse = StringUtils.isNotBlank(matcher.group("reverse"));
                    String color = matcher.group("color");

                    if (!reverse)
                        TacticalActionService.moveSingleUnit(
                                event, game, player, tile, planetName, typeToMove, amt, state, moveOrRemove, color);
                    if (reverse)
                        TacticalActionService.reverseSingleUnit(
                                event, game, player, tile, planetName, typeToMove, amt, state, moveOrRemove, color);
                },
                x -> {})) {
            return;
        }

        String regexAllCmd = "unitTactical(?<type>Move|Remove)";
        regexAllCmd += "_" + RegexHelper.posRegex(game);
        regexAllCmd += "_" + "(?<cmd>(moveAll|reverseAll|removeAllShips|removeAll))";
        if (RegexService.runMatcher(
                regexAllCmd,
                buttonID,
                matcher -> {
                    String moveOrRemove = matcher.group("type");
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    switch (matcher.group("cmd")) {
                        case "moveAll", "removeAll" ->
                            TacticalActionService.moveAllFromTile(event, game, player, tile, moveOrRemove);
                        case "reverseAll" ->
                            TacticalActionService.reverseTileUnitMovement(event, game, player, tile, moveOrRemove);
                        case "removeAllShips" ->
                            TacticalActionService.moveAllShipsFromTile(event, game, player, tile, moveOrRemove);
                    }
                },
                x -> {})) {
            return;
        }

        // Refresh buttons if there was an error
        String pos = buttonID.split("_")[1];
        Tile t = game.getTileByPosition(pos);
        String moveRemove = buttonID.split("_")[0].replace("unitTactical", "");
        TacticalActionOutputService.refreshButtonsAndMessageForTile(event, game, player, t, moveRemove);
        BotLogger.error(new LogOrigin(event, game), "Error matching regex for tactical action: " + buttonID);
        MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("tactical.move.errorRefreshed"), game);
    }

    @ButtonHandler("doneWithOneSystem_")
    public static void finishMovingFromOneTile(Player player, Game game, ButtonInteractionEvent event) {
        TacticalActionOutputService.refreshButtonsAndMessageForChoosingTile(event, game, player);
    }

    @ButtonHandler("moveFromTilePage_page")
    public static void changeMoveFromTilePage(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String page = StringUtils.substringAfterLast(buttonID, "page");
        TacticalActionOutputService.refreshButtonsAndMessageForChoosingTile(
                event, game, player, Integer.parseInt(page));
    }

    @ButtonHandler("resetTacticalMovement")
    public static void resetTacticsMovement(ButtonInteractionEvent event, Player player, Game game) {
        // start over movement
        if (!game.getTacticalActionDisplacement().isEmpty()) {
            TacticalActionService.reverseAllUnitMovement(event, game, player);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("tactical.move.resetDone"), TacticalMessages.lang(player), game);
        }

        String message = TacticalMessages.build(Msg.of("tactical.move.chooseSystem"), player);
        List<Button> systemButtons = TacticalActionService.getTilesToMoveFrom(player, game, event);
        MessageHelper.sendMessageToEventChannelWithButtons(event, message, systemButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(DifferentDestinationIds.PREFIX)
    public static void chooseDifferentDestination(
            ButtonInteractionEvent event, Player player, Game game, String buttonID) {
        ArcanumTechHandler.resetSigilOfTransmutationForNewDestination(game, player);
        // start over movement
        if (!game.getTacticalActionDisplacement().isEmpty()) {
            TacticalActionService.reverseAllUnitMovement(event, game, player);
        }
        Tile activeTile = game.getTileByPosition(game.getActiveSystem());
        if (activeTile != null
                && CommandCounterHelper.hasCC(event, player.getColor(), activeTile)
                && !TacticalActionService.shouldSkipPlacingAbilities(game, player)
                && !DifferentDestinationIds.pressedBeforeActivation(
                        buttonID, event.getButton().getLabel())) {
            RemoveCommandCounterService.fromTileWithoutMech(player.getColor(), activeTile, game);
            player.setTacticalCC(player.getTacticalCC() + 1);
        }
        // TODO: revert all activation effects consistently, then wire this back up
        String message = TacticalMessages.build(Msg.of("tactical.activate.chooseRing"), player);
        if (!game.isFowMode()) {
            message += " " + TacticalMessages.build(Msg.of("tactical.activate.ringReminder"), player);
        }
        List<Button> ringButtons = ButtonHelper.getPossibleRings(player, game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, ringButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("tacticalMoveFrom_")
    public static void selectTileToMoveFrom(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String pos = buttonID.replace("tacticalMoveFrom_", "");
        Tile tile = game.getTileByPosition(pos);

        String message = TacticalActionOutputService.buildMessageForSingleSystem(game, player, tile);
        List<Button> systemButtons =
                ButtonHelperTacticalAction.getButtonsForAllUnitsInSystem(player, game, tile, "Move");
        MessageHelper.sendMessageToEventChannelWithButtons(event, message, systemButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("concludeMove_")
    public static void concludeTacticalMove(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String rx = "concludeMove_" + RegexHelper.posRegex(game);
        RegexService.runMatcher(rx, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            if (tile == null && FOWPlusService.isVoid(game, matcher.group("pos"))) {
                tile = FOWPlusService.voidTile(matcher.group("pos"));
            }
            TacticalActionService.finishMovement(event, game, player, tile);
        });
    }

    @ButtonHandler("spaceUnits_")
    public static void spaceLandedUnits(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "spaceUnits_" + RegexHelper.posRegex(game) + "_" + RegexHelper.intRegex("num")
                + RegexHelper.unitTypeRegex() + "(?<dmg>(damaged)?)_" + RegexHelper.unitHolderRegex(game, "uh") + "_"
                + RegexHelper.colorRegex(game);
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    String pos = matcher.group("pos");
                    int amount = Integer.parseInt(matcher.group("num"));
                    UnitType type = Units.findUnitType(matcher.group("unittype"));
                    boolean damaged = matcher.group("dmg") != null
                            && !matcher.group("dmg").isBlank();
                    String planet = matcher.group("uh");
                    String color = matcher.group("color");

                    Player owner = player;
                    String colorMsg = "";
                    if (color != null && game.getPlayerFromColorOrFaction(color) != null) {
                        owner = game.getPlayerFromColorOrFaction(color);
                        if (owner != player) {
                            colorMsg = " " + StringUtils.capitalize(owner.getColor()) + " ";
                        }
                    }
                    Tile tile = game.getTileByPosition(pos);
                    UnitHolder removeFromHolder = tile.getUnitHolderFromPlanet(planet);
                    UnitHolder addToHolder = tile.getSpaceUnitHolder();
                    game.setActiveSystem(pos);

                    List<RemovedUnit> removed = RemoveUnitService.removeUnit(
                            event, tile, game, owner, removeFromHolder, type, amount, damaged);
                    List<RemovedUnit> toAdd = removed.stream()
                            .map(r -> r.onUnitHolder(addToHolder))
                            .toList();
                    AddUnitService.addUnits(event, game, toAdd);
                    if (ArcanumBreakthroughHandler.hasPowerWordWish(owner)) {
                        ArcanumBreakthroughHandler.movePowerWordWishUnitsWithinActiveSystem(
                                game,
                                owner,
                                tile,
                                removeFromHolder.getName(),
                                addToHolder.getName(),
                                type,
                                removed.stream()
                                        .mapToInt(RemovedUnit::getTotalRemoved)
                                        .sum());
                    }

                    List<Button> systemButtons = TacticalActionService.getLandingTroopsButtons(
                            game, player, tile, DoneLandingIds.onMovedAllUnitsPrompt(event.getMessage()));

                    String planetName = Mapper.getPlanet(planet).getNameNullSafe();
                    String undidMsg = TacticalMessages.build(
                            TacticalMessages.undidLanding(
                                    player.getFactionEmojiOrColor(),
                                    amount,
                                    colorMsg,
                                    type.humanReadableName(),
                                    planetName),
                            player);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), undidMsg);
                    event.getMessage()
                            .editMessage(event.getMessage().getContentRaw())
                            .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                },
                fail -> {
                    // Regen buttons
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event, Msg.of("tactical.landing.unlandFailed"), game);
                    Tile active = game.getTileByPosition(game.getActiveSystem());
                    MessageHelper.editMessageButtons(
                            event, TacticalActionService.getLandingUnitsButtons(game, player, active));
                });
    }

    @ButtonHandler("landUnits_")
    public static void landingUnits(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String regex = "landUnits_" + RegexHelper.posRegex(game) + "_" + RegexHelper.intRegex("num")
                + RegexHelper.unitTypeRegex() + "(?<dmg>(damaged)?)_" + RegexHelper.unitHolderRegex(game, "uh") + "_"
                + RegexHelper.colorRegex(game);
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    String pos = matcher.group("pos");
                    int amount = Integer.parseInt(matcher.group("num"));
                    UnitType type = Units.findUnitType(matcher.group("unittype"));
                    boolean damaged = matcher.group("dmg") != null
                            && !matcher.group("dmg").isBlank();
                    String planet = matcher.group("uh");
                    String color = matcher.group("color");

                    Player owner = player;
                    String colorMsg = "";
                    if (color != null && game.getPlayerFromColorOrFaction(color) != null) {
                        owner = game.getPlayerFromColorOrFaction(color);
                        if (owner != player) {
                            colorMsg = " " + StringUtils.capitalize(owner.getColor());
                        }
                    }
                    Tile tile = game.getTileByPosition(pos);
                    UnitHolder removeFromHolder = tile.getSpaceUnitHolder();
                    UnitHolder addToHolder = tile.getUnitHolderFromPlanet(planet);
                    // game.setActiveSystem(pos);

                    List<RemovedUnit> removed = RemoveUnitService.removeUnit(
                            event, tile, game, owner, removeFromHolder, type, amount, damaged);
                    List<RemovedUnit> toAdd = removed.stream()
                            .map(r -> r.onUnitHolder(addToHolder))
                            .toList();
                    String planetName = Mapper.getPlanet(planet).getNameNullSafe();
                    String landingMsg = TacticalMessages.build(
                            TacticalMessages.landed(
                                    player.fogSafeEmoji(), amount, colorMsg, type.humanReadableName(), planetName),
                            player);
                    if (!removed.isEmpty()) {
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), landingMsg);
                        AddUnitService.addUnits(event, game, toAdd);
                        KyroFlagshipLandingButton.offer(game, owner, tile, planet);
                        CombatEventRecorder.recordLanding(game, player, tile, planet, type, amount);
                        BloomTechHandler.offerHyphalMigration(game, player, tile, planet);
                        BloomLeadersHandler.offerCommander(game, owner, tile, planet);
                        ThirtyKExploreHooks.afterLanding(game, owner, tile, planet, type, amount);
                        if (type == UnitType.Infantry) {
                            MonumentsService.recordNaaluMonumentInfantryCommit(game, owner, tile, planet);
                            ValhavnPromissoryHandler.offerEinherjarCommit(
                                    event,
                                    game,
                                    owner,
                                    tile,
                                    planet,
                                    removed.stream()
                                            .mapToInt(RemovedUnit::getTotalRemoved)
                                            .sum());
                        }
                        if (ArcanumBreakthroughHandler.hasPowerWordWish(owner)) {
                            ArcanumBreakthroughHandler.movePowerWordWishUnitsWithinActiveSystem(
                                    game,
                                    owner,
                                    tile,
                                    removeFromHolder.getName(),
                                    addToHolder.getName(),
                                    type,
                                    removed.stream()
                                            .mapToInt(RemovedUnit::getTotalRemoved)
                                            .sum());
                        }
                    } else {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("tactical.landing.failedUnknown"),
                                TacticalMessages.lang(player),
                                game);
                    }

                    List<Button> systemButtons = TacticalActionService.getLandingTroopsButtons(
                            game, player, tile, DoneLandingIds.onMovedAllUnitsPrompt(event.getMessage()));
                    event.getMessage()
                            .editMessage(event.getMessage().getContentRaw())
                            .setComponents(ButtonHelper.turnButtonListIntoActionRowList(systemButtons))
                            .queue(Consumers.nop(), BotLogger::catchRestError);
                },
                fail -> {
                    // Regen buttons
                    MessageHelper.sendEphemeralMessageToEventChannel(
                            event, Msg.of("tactical.landing.landFailed"), game);
                    Tile active = game.getTileByPosition(game.getActiveSystem());
                    MessageHelper.editMessageButtons(
                            event, TacticalActionService.getLandingUnitsButtons(game, player, active));
                });
    }
}
