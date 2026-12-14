package ti4.discord.interactions.buttons.handlers.unit;

import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.handlers.actioncards.theodisi.MirrorShieldingLLButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ashen.AshenUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.ponthous.*;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.vanguard.VanguardUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.helpers.thirtyk.ThirtyKActionCardHooks;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.helpers.thirtyk.ThirtyKSecretHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.UnitModel;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.objectives.fog.FogSecretHooks;
import ti4.service.regex.RegexService;
import ti4.service.tactical.TacticalMessages;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParseUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
class AssignHitsButtonHandlers {

    private static final Msg REFRESHED_AFTER_ERROR = Msg.of("combat.assignHits.refreshedAfterError");

    @ButtonHandler("assignHits_")
    // assignHits_101_2_dd
    public static void assignHits(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String assignHitsType = getAssignHitsType(game, player);
        boolean combat = assignHitsType.contains("combat");
        boolean remove = "remove".equals(assignHitsType);

        // Assign hits to single unit
        String regexSingleUnit = UnitPickerHandlerHelper.singleUnitRegex(game, "assignHits");
        boolean success = RegexService.runMatcher(
                regexSingleUnit,
                buttonID,
                matcher -> {
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    int amt = Integer.parseInt(matcher.group("amt"));
                    boolean prefersState =
                            matcher.group("state") != null && StringUtils.isNotBlank(matcher.group("state"));
                    UnitState state = prefersState ? Units.findUnitState(matcher.group("state")) : UnitState.none;
                    UnitType type = Units.findUnitType(matcher.group("unittype"));
                    String planetName = matcher.group("planet");
                    UnitHolder holder =
                            planetName != null ? tile.getUnitHolderFromPlanet(planetName) : tile.getSpaceUnitHolder();
                    ParsedUnit unit = UnitPickerHandlerHelper.parsedUnitFromMatcher(player, matcher);
                    if (remove) {
                        RemoveUnitService.removeUnit(event, tile, game, unit, state);
                        if (unit.unitKey().unitType() == UnitType.Infantry) {
                            ButtonHelper.resolveInfantryRemoval(player, amt, tile);
                        }
                    } else {
                        if (PonthousAbilityHandler.offerLastStand(
                                event, game, player, tile, holder, unit.unitKey(), state, assignHitsType)) {
                            return;
                        }
                        DestroyUnitService.destroyUnit(event, tile, game, unit, combat, state);
                        if ("spacecombat".equals(assignHitsType)) {
                            VanguardUnitHandler.recordSpaceCombatHitAssignment(game, player, tile, amt);
                        }
                        ThirtyKSecretHooks.afterCombatHits(game, player, tile, holder, assignHitsType);
                        FogSecretHooks.afterCombatHits(game, player, tile, holder, assignHitsType);
                        ThirtyKExploreHooks.afterSpaceCombatHits(event, game, player, tile, assignHitsType);
                        ThirtyKActionCardHooks.afterCombatHitsAssigned(game, tile, assignHitsType);
                    }

                    String units = amt + " " + (prefersState ? state.humanDescr() + " " : "") + lowerUnits(type, amt);
                    Msg msg = remove
                            ? unitResult(
                                    Msg.of("combat.assignHits.removedOn"),
                                    Msg.of("combat.assignHits.removedIn"),
                                    player,
                                    units,
                                    planetName,
                                    holder,
                                    tile,
                                    game)
                            : unitResult(
                                    Msg.of("combat.assignHits.destroyedOn"),
                                    Msg.of("combat.assignHits.destroyedIn"),
                                    player,
                                    units,
                                    planetName,
                                    holder,
                                    tile,
                                    game);

                    List<Button> systemButtons =
                            ButtonHelper.getButtonsForRemovingAllUnitsInSystem(player, game, tile, assignHitsType);
                    MessageHelper.editMessageButtons(event, systemButtons);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), text(msg, player, game));
                    FOWCombatThreadMirroring.mirrorMessage(event, game, msg);
                },
                x -> {});
        if (success) return;

        // Assign hits to "all units"
        String regexAllCmd = "assignHits";
        regexAllCmd += "_" + RegexHelper.posRegex(game);
        regexAllCmd += "_" + "(?<cmd>(All|AllShips))";
        success = RegexService.runMatcher(
                regexAllCmd,
                buttonID,
                matcher -> {
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    String system = tile.getRepresentationForButtons(game, player);
                    Msg msg = noPing(Msg.of("combat.assignHits.destroyedAll"), player)
                            .with("system", Arg.raw(system));
                    switch (matcher.group("cmd")) {
                        case "All" -> {
                            DestroyUnitService.destroyAllPlayerUnitsInSystem(event, game, player, tile, combat);
                            ThirtyKSecretHooks.afterCombatHits(game, player, tile, null, assignHitsType);
                            FogSecretHooks.afterCombatHits(game, player, tile, null, assignHitsType);
                            ThirtyKExploreHooks.afterSpaceCombatHits(event, game, player, tile, assignHitsType);
                            ThirtyKActionCardHooks.afterCombatHitsAssigned(game, tile, assignHitsType);
                        }
                        case "AllShips" -> {
                            UnitHolder space = tile.getSpaceUnitHolder();
                            for (UnitKey key : space.getUnitKeys()) {
                                if (!player.unitBelongsToPlayer(key)) continue;
                                UnitModel model = player.getUnitFromUnitKey(key);
                                ParsedUnit unit = ParseUnitService.simpleParsedUnit(
                                        player, key.unitType(), space, space.getUnitCount(key));
                                if (model.getIsShip()) {
                                    DestroyUnitService.destroyUnit(event, tile, game, unit, combat);
                                } else {
                                    RemoveUnitService.removeUnit(event, tile, game, unit);
                                }
                            }
                            ThirtyKSecretHooks.afterCombatHits(game, player, tile, space, assignHitsType);
                            FogSecretHooks.afterCombatHits(game, player, tile, space, assignHitsType);
                            ThirtyKExploreHooks.afterSpaceCombatHits(event, game, player, tile, assignHitsType);
                            ThirtyKActionCardHooks.afterCombatHitsAssigned(game, tile, assignHitsType);
                            msg = noPing(Msg.of("combat.assignHits.destroyedAllShips"), player)
                                    .with("system", Arg.raw(system));
                        }
                    }
                    List<Button> systemButtons =
                            ButtonHelper.getButtonsForRemovingAllUnitsInSystem(player, game, tile, assignHitsType);
                    MessageHelper.editMessageButtons(event, systemButtons);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), text(msg, player, game));
                    FOWCombatThreadMirroring.mirrorMessage(event, game, msg);
                },
                x -> {});
        if (success) return;

        // Refresh buttons if there was an error
        String pos = buttonID.split("_")[1];
        Tile system = game.getTileByPosition(pos);
        List<Button> systemButtons =
                ButtonHelper.getButtonsForRemovingAllUnitsInSystem(player, game, system, assignHitsType);
        MessageHelper.editMessageButtons(event, systemButtons);
        MessageHelper.sendEphemeralMessageToEventChannel(event, REFRESHED_AFTER_ERROR, game);
    }

    @ButtonHandler("repairDamage_")
    public static void repairDamage(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String regex = UnitPickerHandlerHelper.singleUnitRegex(game, "repairDamage");
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    int amt = Integer.parseInt(matcher.group("amt"));
                    UnitType type = Units.findUnitType(matcher.group("unittype"));
                    boolean prefersState =
                            matcher.group("state") != null && StringUtils.isNotBlank(matcher.group("state"));
                    UnitState state = prefersState ? Units.findUnitState(matcher.group("state")) : UnitState.none;
                    String planetName = matcher.group("planet");
                    UnitHolder holder =
                            planetName != null ? tile.getUnitHolderFromPlanet(planetName) : tile.getSpaceUnitHolder();
                    UnitKey key = Units.getUnitKey(type, player.getColorID());
                    if (holder != null) {
                        holder.removeDamagedUnit(key, amt);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, key);
                    }

                    String units = amt + (prefersState ? " " + state.humanDescr() : "") + type.humanReadableName();
                    Msg msg = unitResult(
                            Msg.of("combat.assignHits.repairedOn"),
                            Msg.of("combat.assignHits.repairedIn"),
                            player,
                            units,
                            planetName,
                            holder,
                            tile,
                            game);

                    List<Button> repairButtons = ButtonHelper.getButtonsForRepairingUnitsInASystem(player, tile);
                    MessageHelper.editMessageButtons(event, repairButtons);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), text(msg, player, game));
                    FOWCombatThreadMirroring.mirrorMessage(event, game, msg);
                },
                x -> {
                    // Refresh buttons if there was an error
                    Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
                    List<Button> repairButtons =
                            ButtonHelper.getButtonsForRepairingUnitsInASystem(player, activeSystem);
                    MessageHelper.editMessageButtons(event, repairButtons);
                    BotLogger.error(
                            new LogOrigin(event, game), "Error matching regex for sustaining hits: " + buttonID);
                    MessageHelper.sendEphemeralMessageToEventChannel(event, REFRESHED_AFTER_ERROR, game);
                });
    }

    @ButtonHandler("assignDamage_")
    public static void assignDamage(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String regex = UnitPickerHandlerHelper.singleUnitRegex(game, "assignDamage");
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    Tile tile = game.getTileByPosition(matcher.group("pos"));
                    int amt = Integer.parseInt(matcher.group("amt"));
                    UnitType type = Units.findUnitType(matcher.group("unittype"));
                    boolean prefersState =
                            matcher.group("state") != null && StringUtils.isNotBlank(matcher.group("state"));
                    UnitState state = prefersState ? Units.findUnitState(matcher.group("state")) : UnitState.none;
                    String planetName = matcher.group("planet");
                    UnitHolder holder =
                            planetName != null ? tile.getUnitHolderFromPlanet(planetName) : tile.getSpaceUnitHolder();
                    UnitKey sustainedKey = Units.getUnitKey(type, player.getColorID());
                    if (holder != null) {
                        holder.addDamagedUnit(sustainedKey, amt);
                        StonebornUnitHandler.syncMobileMountainDamage(game, player, sustainedKey);
                    }
                    UnitModel sustainedUnit = player.getUnitFromUnitKey(sustainedKey);
                    boolean flagbearerSustained = holder == tile.getSpaceUnitHolder()
                            && sustainedUnit != null
                            && "vanguard_flagship".equals(sustainedUnit.getId());
                    VanguardTechHandler.resolveEnhancedPlating(event, game, player, tile, holder, type);
                    if (holder == tile.getSpaceUnitHolder() && type == UnitType.Fighter) {
                        PonthousUnitHandler.consumeTemporaryFighterSustain(game, player, tile, amt);
                    }
                    CommanderUnlockCheckService.checkPlayer(player, "ponthous");

                    String units = amt + " " + (prefersState ? state.humanDescr() : "") + lowerUnits(type, amt);
                    Msg sustained = unitResult(
                            Msg.of("combat.assignHits.sustainedOn"),
                            Msg.of("combat.assignHits.sustainedIn"),
                            player,
                            units,
                            planetName,
                            holder,
                            tile,
                            game);
                    boolean cancelsTwoHits = ButtonHelper.doesSustainCancelTwoHits(player, sustainedUnit);
                    if ("spacecombat".equals(getAssignHitsType(game, player))) {
                        VanguardUnitHandler.recordSpaceCombatHitAssignment(
                                game, player, tile, cancelsTwoHits ? amt * 2 : amt);
                    }
                    Msg cancelsTwo = cancelsTwoHits ? cancelsTwoHitsNote(player) : null;
                    String msg = sustainedText(sustained, cancelsTwo, player, game);
                    Function<Player, String> mirrored =
                            recipient -> sustainedText(sustained, cancelsTwo, recipient, game);
                    String assignHitsType = getAssignHitsType(game, player);
                    if ("spacecombat".equals(assignHitsType) || "groundcombat".equals(assignHitsType)) {
                        MirrorShieldingLLButtonHandler.recordCancelledHits(
                                game, player, tile, cancelsTwoHits ? amt * 2 : amt);
                    }
                    if (assignHitsType.contains("combat")) {
                        AshenUnitHandler.offerAshfallEngineOnSustain(event, game, player, tile, holder, type);
                    }
                    if (flagbearerSustained
                            && VanguardUnitHandler.offerFlagbearerAfterManualSustain(event, game, player, tile)) {
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                        FOWCombatThreadMirroring.mirrorMessage(event, game, mirrored);
                        for (int x = 0; x < amt; x++) {
                            ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
                        }
                        return;
                    }
                    List<Button> systemButtons =
                            ButtonHelper.getButtonsForRemovingAllUnitsInSystem(player, game, tile, assignHitsType);
                    MessageHelper.editMessageButtons(event, systemButtons);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), msg);
                    FOWCombatThreadMirroring.mirrorMessage(event, game, mirrored);

                    for (int x = 0; x < amt; x++) {
                        ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
                    }
                },
                x -> {
                    // Refresh buttons if there was an error
                    String assignHitsType = getAssignHitsType(game, player);
                    Tile activeSystem = game.getTileByPosition(game.getActiveSystem());
                    List<Button> systemButtons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(
                            player, game, activeSystem, assignHitsType);
                    MessageHelper.editMessageButtons(event, systemButtons);
                    BotLogger.error(
                            new LogOrigin(event, game), "Error matching regex for sustaining hits: " + buttonID);
                    MessageHelper.sendEphemeralMessageToEventChannel(event, REFRESHED_AFTER_ERROR, game);
                });
    }

    @ButtonHandler("getDamageButtons_")
    public static void getDamageButtons(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        if (buttonID.contains("deleteThis")) {
            buttonID = buttonID.replace("deleteThis", "");
            ButtonHelper.deleteMessage(event);
        }
        String pos = buttonID.split("_")[1];
        String assignType = "combat";
        if (buttonID.split("_").length > 2) {
            assignType = buttonID.split("_")[2];
        }
        List<Button> buttons = ButtonHelper.getButtonsForRemovingAllUnitsInSystem(
                player, game, game.getTileByPosition(pos), assignType);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                text(
                        Msg.of("combat.hits.useButtons").with("player", Arg.player(player, PlayerForm.UNFOGGED)),
                        player,
                        game),
                buttons);
    }

    private static Msg unitResult(
            Msg onKey,
            Msg inKey,
            Player player,
            String units,
            String planetName,
            UnitHolder holder,
            Tile tile,
            Game game) {
        Msg msg = planetName != null && holder != null
                ? noPing(onKey, player).with("holder", Arg.raw(holder.getRepresentation(game)))
                : noPing(inKey, player).with("system", Arg.raw(tile.getRepresentationForButtons(game, player)));
        return msg.with("units", Arg.raw(units));
    }

    private static String lowerUnits(UnitType type, int amount) {
        String name = type.humanReadableName();
        boolean plural = amount != 1 && !"infantry".equalsIgnoreCase(name);
        return name.toLowerCase(Locale.ROOT) + (plural ? "s" : "");
    }

    private static Msg cancelsTwoHitsNote(Player player) {
        if (player.hasTech("nes")) {
            return Msg.of("combat.assignHits.sustainCancelsTwoNes");
        }
        return Msg.of("combat.assignHits.sustainCancelsTwo")
                .with("source", Arg.raw("the Ultimate Evolution III (the Kryxos flagship)"));
    }

    private static String sustainedText(Msg sustained, Msg cancelsTwo, Player reader, Game game) {
        String text = text(sustained, reader, game);
        return cancelsTwo == null ? text : text + "\n" + text(cancelsTwo, reader, game);
    }

    private static Msg noPing(Msg key, Player player) {
        return key.with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING));
    }

    private static String text(Msg msg, Player reader, Game game) {
        return TacticalMessages.render(msg, reader, game);
    }

    private String getAssignHitsType(Game game, Player player) {
        String key = player.getFaction() + "latestAssignHits";
        if (game.getStoredValue(key).isBlank()) return "combat";
        return game.getStoredValue(key).toLowerCase();
    }
}
