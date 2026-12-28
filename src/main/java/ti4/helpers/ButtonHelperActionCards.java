package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.actioncards.ActionCardPingButtonHandler;
import ti4.discord.interactions.buttons.handlers.actioncards.bluereverie.EscapeClauseActionCardHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.discord.interactions.buttons.ids.ActionCardButtonRefs;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.RemoveCommandCounterService;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.combat.CombatDiceLuckService;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.FogTokenRemovalService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.fow.PlanetTargetService.UnitHolderTargetSpec;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.planet.FlipTileService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

public final class ButtonHelperActionCards {

    private static final String CRIPPLE_DEFENSES = "Cripple Defenses";
    private static final String PLAGUE = "Plague";
    private static final String REPARATIONS = "Reparations";
    private static final String UNSTABLE_PLANET = "Unstable Planet";
    private static final String UPRISING = "Uprising";

    private static List<Button> getTilesToScuttle(Player player, Game game, int tgAlready) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasShipsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                Button validTile = Buttons.green(
                        factionChecker + "scuttleIn_" + tileEntry.getKey() + "_" + tgAlready,
                        tile.getRepresentationForButtons(game, player));
                buttons.add(validTile);
            }
        }
        return buttons;
    }

    private static List<Button> getTilesToLuckyShot(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.otherPlayersHaveShipsInSystem(player, tileEntry.getValue(), game)
                    && FoWHelper.playerHasPlanetsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                UnitHolder space = tile.getUnitHolders().get("space");
                boolean rightKindPresent = false;
                for (Player p2 : game.getRealPlayersNDummies()) {
                    if (space.getUnitCount(UnitType.Dreadnought, p2.getColor()) > 0
                            || space.getUnitCount(UnitType.Cruiser, p2.getColor()) > 0
                            || space.getUnitCount(UnitType.Destroyer, p2.getColor()) > 0) {
                        rightKindPresent = true;
                    }
                }
                if (rightKindPresent) {
                    Button validTile = Buttons.green(
                            factionChecker + "luckyShotIn_" + tileEntry.getKey(),
                            tile.getRepresentationForButtons(game, player));
                    buttons.add(validTile);
                }
            }
        }
        return buttons;
    }

    private static List<Button> getUnitsToScuttle(Player player, Tile tile, int tgAlready) {
        String factionChecker = player.factionButtonChecker();
        Set<UnitType> allowedUnits = Set.of(
                UnitType.Destroyer,
                UnitType.Cruiser,
                UnitType.Carrier,
                UnitType.Dreadnought,
                UnitType.Flagship,
                UnitType.Warsun);

        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            if (unitHolder instanceof Planet) continue;

            Map<UnitKey, Integer> tileUnits = new HashMap<>(units);
            for (Map.Entry<UnitKey, Integer> unitEntry : tileUnits.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (!player.unitBelongsToPlayer(unitKey)) continue;

                if (!allowedUnits.contains(unitKey.unitType())) {
                    continue;
                }

                UnitModel unitModel = player.getUnitFromUnitKey(unitKey);
                String prettyName = unitModel == null ? unitKey.unitType().humanReadableName() : unitModel.getName();
                String unitName = unitKey.unitName();
                int totalUnits = unitEntry.getValue();
                int damagedUnits = 0;

                if (unitHolder.getUnitDamage() != null) {
                    damagedUnits = unitHolder.getUnitDamage().getOrDefault(unitKey, 0);
                }

                for (int x = 1; x < damagedUnits + 1 && x < 2; x++) {
                    String buttonID = factionChecker + "scuttleOn_" + tile.getPosition() + "_" + unitName + "damaged"
                            + "_" + tgAlready;
                    Button validTile2 = Buttons.red(
                            buttonID,
                            Msg.of("common.removeDamaged.button")
                                    .with("unit", raw(prettyName))
                                    .build(player),
                            unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
                totalUnits -= damagedUnits;
                for (int x = 1; x < totalUnits + 1 && x < 2; x++) {
                    Button validTile2 = Buttons.red(
                            factionChecker + "scuttleOn_" + tile.getPosition() + "_" + unitName + "_" + tgAlready,
                            Msg.of("common.remove.button")
                                    .with("count", raw(x))
                                    .with("unit", raw(prettyName))
                                    .build(player),
                            unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
            }
        }
        return buttons;
    }

    private static List<Button> getUnitsToLuckyShot(Player player, Game game, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        Set<UnitType> allowedUnits = Set.of(UnitType.Destroyer, UnitType.Cruiser, UnitType.Dreadnought);

        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, UnitHolder> entry : tile.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = unitHolder.getUnits();
            if (unitHolder instanceof Planet) continue;

            Map<UnitKey, Integer> tileUnits = new HashMap<>(units);
            for (Map.Entry<UnitKey, Integer> unitEntry : tileUnits.entrySet()) {
                UnitKey unitKey = unitEntry.getKey();
                if (player.unitBelongsToPlayer(unitKey)) continue;

                if (!allowedUnits.contains(unitKey.unitType())) {
                    continue;
                }
                Player p2 = game.getPlayerFromColorOrFaction(unitKey.getColor());
                if (p2 == null) {
                    continue;
                }

                UnitModel unitModel = p2.getUnitFromUnitKey(unitKey);
                String prettyName = unitModel == null ? unitKey.unitType().humanReadableName() : unitModel.getName();
                String unitName = unitKey.unitName();
                int totalUnits = unitEntry.getValue();
                int damagedUnits = 0;

                if (unitHolder.getUnitDamage() != null) {
                    damagedUnits = unitHolder.getUnitDamage().getOrDefault(unitKey, 0);
                }

                for (int x = 1; x < damagedUnits + 1 && x < 2; x++) {
                    String buttonID = factionChecker + "luckyShotOn_" + tile.getPosition() + "_" + unitName + "damaged"
                            + "_" + unitKey.getColor();
                    Button validTile2 = Buttons.red(
                            buttonID,
                            Msg.of("ac.resolve.luckyShot.destroyDamaged.button")
                                    .with("unit", raw(prettyName))
                                    .build(player),
                            unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
                totalUnits -= damagedUnits;
                for (int x = 1; x < totalUnits + 1 && x < 2; x++) {
                    Button validTile2 = Buttons.red(
                            factionChecker + "luckyShotOn_" + tile.getPosition() + "_" + unitName + "_"
                                    + unitKey.getColor(),
                            Msg.of("ac.resolve.luckyShot.destroy.button")
                                    .with("count", raw(x))
                                    .with("unit", raw(prettyName))
                                    .build(player),
                            unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("startToScuttleAUnit_")
    public static void resolveScuttleStart(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        int tgAlready = Integer.parseInt(buttonID.split("_")[1]);
        List<Button> buttons = getTilesToScuttle(player, game, tgAlready);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.scuttle.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("startToLuckyShotAUnit_")
    public static void resolveLuckyShotStart(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = getTilesToLuckyShot(player, game);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.resolve.luckyShot.noSystems")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.luckyShot.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("luckyShotOn_")
    public static void resolveLuckyShotRemoval(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        String color = buttonID.split("_")[3];
        Tile tile = game.getTileByPosition(pos);
        Player p2 = game.getPlayerFromColorOrFaction(color);
        boolean damaged = false;
        if (unit.contains("damaged")) {
            unit = unit.replace("damaged", "");
            damaged = true;
        }
        ActionCardTargets.record(game, "Lucky Shot", player, p2);
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), p2.getColor());
        var parsedUnit = new ParsedUnit(unitKey);
        DestroyUnitService.destroyUnit(event, tile, game, parsedUnit, damaged);
        String msg = Msg.of("ac.resolve.luckyShot.removed")
                .with("damaged", Arg.yesNo(damaged))
                .with("unit", raw(unitKey.unitEmoji()))
                .with("owner", raw(p2.getFactionEmojiOrColor()))
                .with("tile", raw(tile.getRepresentationForButtons(game, player)))
                .build(player);
        FoWHelper.notifyPlayerAndAffectedInFog(game, player, p2, msg);
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> directHitTargetButtons(Player player, Game game, Tile tile) {
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
        if (space == null) return List.of();
        List<Button> buttons = new ArrayList<>();
        space.getUnits().keySet().stream()
                .sorted(Comparator.comparing(UnitKey::getColor).thenComparing(UnitKey::asyncID))
                .forEach(unitKey -> {
                    Player owner = game.getPlayerFromColorOrFaction(unitKey.getColor());
                    if (owner == null || space.getDamagedUnitCount(unitKey) < 1) return;
                    if (owner == player || player.getAllianceMembers().contains(owner.getFaction())) return;
                    UnitModel model = owner.getUnitFromUnitKey(unitKey);
                    if (model == null || !model.getIsShip() || !model.getCanBeDirectHit()) return;
                    String who = FoWHelper.identityOrColorIfCanSeeStats(
                            game, owner, player, owner.getFactionModel().getShortName());
                    buttons.add(Buttons.red(
                            player.factionButtonChecker() + "directHitOn_" + tile.getPosition() + "_"
                                    + unitKey.unitName() + "_" + unitKey.getColor(),
                            Msg.of("ac.resolve.directHit.destroy.button")
                                    .with("owner", raw(who))
                                    .with("unit", raw(model.localizedName(Lang.of(game))))
                                    .build(player),
                            unitKey.unitEmoji()));
                });
        return buttons;
    }

    @ButtonHandler("resolveDirectHit")
    public static void resolveDirectHit(Player player, Game game, ButtonInteractionEvent event) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        List<Button> buttons = tile == null ? List.of() : directHitTargetButtons(player, game, tile);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.resolve.directHit.noTarget")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.directHit.chooseShip")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("directHitOn_")
    public static void resolveDirectHitDestruction(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.split("_");
        Tile tile = parts.length < 4 ? null : game.getTileByPosition(parts[1]);
        Player owner = parts.length < 4 ? null : game.getPlayerFromColorOrFaction(parts[3]);
        UnitKey unitKey =
                owner == null ? null : Mapper.getUnitKey(AliasHandler.resolveUnit(parts[2]), owner.getColor());
        UnitModel model = unitKey == null ? null : owner.getUnitFromUnitKey(unitKey);
        UnitHolder space = tile == null ? null : tile.getUnitHolders().get(Constants.SPACE);
        boolean valid = space != null
                && model != null
                && owner != player
                && model.getCanBeDirectHit()
                && space.getDamagedUnitCount(unitKey) > 0;
        if (!valid) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.resolve.directHit.noLonger")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player));
            ButtonHelper.deleteMessage(event);
            return;
        }
        ActionCardTargets.record(game, "Direct Hit", player, owner);
        DestroyUnitService.destroyUnit(
                event, tile, game, new ParsedUnit(unitKey, 1, Constants.SPACE), isSpaceCombatUnderway(game, tile));
        ButtonHelper.checkFleetAndCapacity(owner, game, tile);
        String where = tile.getRepresentation(Lang.of(game));
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.directHit.destroyedActor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("unit", raw(unitKey.unitEmoji()))
                        .with("system", raw(where))
                        .build(player),
                owner,
                Msg.of("ac.resolve.directHit.destroyedOwner")
                        .withPlayer(owner, PlayerForm.UNFOGGED)
                        .with("unit", raw(unitKey.unitEmoji()))
                        .with("system", raw(where))
                        .build(owner),
                Msg.of("ac.resolve.directHit.destroyedPublic")
                        .withPlayer(owner, PlayerForm.FACTION_EMOJI)
                        .with("unit", raw(unitKey.unitEmoji()))
                        .with("system", raw(where))
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    private static boolean isSpaceCombatUnderway(Game game, Tile tile) {
        return game.getRealPlayersNDummies().stream().anyMatch(p -> combatRoundsFought(game, p, tile) > 0);
    }

    private static int combatRoundsFought(Game game, Player player, Tile tile) {
        String rounds =
                game.getStoredValue("combatRoundTracker" + player.getFaction() + tile.getPosition() + Constants.SPACE);
        return StringUtils.isNumeric(rounds) ? Integer.parseInt(rounds) : 0;
    }

    @ButtonHandler("endScuttle_")
    public static void resolveScuttleEnd(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        int tgAlready = Integer.parseInt(buttonID.split("_")[1]);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), scuttleTradeGoods(player, game, tgAlready));
        player.setTg(player.getTg() + tgAlready);
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, tgAlready);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("scuttleIn_")
    public static void resolveScuttleTileSelection(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        int tgAlready = Integer.parseInt(buttonID.split("_")[2]);
        List<Button> buttons = getUnitsToScuttle(player, tile, tgAlready);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.scuttle.chooseUnit")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("luckyShotIn_")
    public static void resolveLuckyShotTileSelection(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = getUnitsToLuckyShot(player, game, tile);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.luckyShot.chooseShip")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("scuttleOn_")
    public static void resolveScuttleRemoval(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        int tgAlready = Integer.parseInt(buttonID.split("_")[3]);
        Tile tile = game.getTileByPosition(pos);
        List<Button> buttons = new ArrayList<>();

        boolean damaged = false;
        if (unit.contains("damaged")) {
            unit = unit.replace("damaged", "");
            damaged = true;
        }
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor());
        var parsedUnit = new ParsedUnit(unitKey);
        RemoveUnitService.removeUnit(event, tile, game, parsedUnit, damaged);
        String msg = Msg.of("ac.resolve.scuttle.removed")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("damaged", Arg.yesNo(damaged))
                .with("unit", raw(unitKey.unitEmoji()))
                .with("tile", raw(tile.getRepresentation(Lang.of(game))))
                .build(player);

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        UnitModel removedUnit = player.getUnitsByAsyncID(unitKey.asyncID()).getFirst();
        if (tgAlready > 0) {
            tgAlready += (int) removedUnit.getCost();
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), scuttleTradeGoods(player, game, tgAlready));
            player.setTg(player.getTg() + tgAlready);
            ButtonHelperAbilities.pillageCheck(player, game);
            ButtonHelperAgents.resolveArtunoCheck(player, tgAlready);
        } else {
            tgAlready += (int) removedUnit.getCost();
            buttons.add(Buttons.green(
                    "startToScuttleAUnit_" + tgAlready,
                    Msg.of("ac.resolve.scuttle.another.button").build(player)));
            buttons.add(Buttons.red(
                    "endScuttle_" + tgAlready,
                    Msg.of("ac.resolve.scuttle.finished.button").build(player)));
            MessageHelper.sendMessageToChannelWithButtons(
                    event.getChannel(),
                    Msg.of("ac.resolve.scuttle.anotherOrEnd")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player),
                    buttons);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("checkForAllACAssignments")
    public static void checkForAllAssignmentACs(Game game, Player player) {
        checkForAssigningCoup(game, player);
        checkForAssigningExtremeDuress(game, player);
        checkForAssigningStasis(game, player);
        checkForAssigningCrisis(game, player);
        checkForAssigningPublicDisgrace(game, player);
        checkForPlayingManipulateInvestments(game, player);
        checkForPlayingSummit(game, player);
        checkForPlayingBountyContracts(game, player);
        EscapeClauseActionCardHandler.offerPreset(game, player);
        checkForPlayingSpliceCards(game, player);
        checkForPreassigningRelitigate(game, player);
        if (player.getPlayableActionCards().contains("puppetsonastring")) {
            String msg = Msg.of("ac.resolve.puppets.prePlayOffer").build(player);
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "resolvePreassignment_Puppets On A String",
                    Msg.of("ac.resolve.puppets.prePlay.button").build(player)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        }
    }

    private static void checkForPreassigningRelitigate(Game game, Player player) {
        if (!player.getPlayableActionCards().contains("relitigate")
                || !game.getStoredValue("Relitigate").isEmpty()) return;

        List<Button> buttons = List.of(
                Buttons.green(
                        "resolvePreassignment_Relitigate",
                        Msg.of("ac.resolve.relitigate.prePlay.button").build(player)),
                Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("ac.resolve.relitigate.prePlayOffer")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveCounterStroke")
    public static void resolveCounterStroke(Game game, Player player, ButtonInteractionEvent event) {
        RemoveCommandCounterService.fromTileWithoutMech(
                player.getColor(), game.getTileByPosition(game.getActiveSystem()), game);
        String message = counterstroke(player, game, game.getActiveSystem());
        player.setTacticalCC(player.getTacticalCC() + 1);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveCounterStroke_")
    public static void resolveCounterStroke(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        RemoveCommandCounterService.fromTileWithoutMech(
                player.getColor(), game.getTileByPosition(buttonID.split("_")[1]), game);
        String message = counterstroke(player, game, buttonID.split("_")[1]);
        player.setTacticalCC(player.getTacticalCC() + 1);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveSummit")
    public static void resolveSummit(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        String message2 = Msg.of("common.currentCommandTokensGainCommandTokens")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("tokens", raw(player.getCCRepresentation()))
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveWarEffort")
    public static void resolveWarEffort(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>(
                Helper.getTileWithShipsPlaceUnitButtons(player, game, "cruiser", "placeOneNDone_skipbuild"));
        String message = Msg.of("ac.resolve.warEffort.placeCruiser").build(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveFreeTrade")
    public static void resolveFreeTrade(Player player, Game game, ButtonInteractionEvent event) {
        Button convert2CommButton = Buttons.green(
                "convert_2_comms_stay",
                Msg.of("ac.resolve.freeTrade.convert.button").build(player),
                MiscEmojis.Wash);
        Button get2CommButton = Buttons.blue(
                "gain_2_comms_stay", Msg.of("common.gain2Commodities.button").build(player), MiscEmojis.comm);
        List<Button> buttons = List.of(convert2CommButton, get2CommButton, Buttons.doneRedDeleteButtons(Lang.of(game)));
        String message = Msg.of("ac.resolve.freeTrade.prompt").build(player);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolvePreparation")
    public static void resolvePreparation(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        String message = Msg.of("ac.resolve.preparation.prompt").build(player);
        buttons.add(Buttons.drawOneActionCardDelete(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    @ButtonHandler("resolveRally")
    public static void resolveRally(Game game, Player player, ButtonInteractionEvent event) {
        String message = Msg.of("ac.resolve.rally.gained")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("old", raw(player.getFleetCC()))
                .with("new", raw(player.getFleetCC() + 2))
                .build(player);
        player.setFleetCC(player.getFleetCC() + 2);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        ButtonHelper.deleteMessage(event);
        if (game.getLaws().containsKey("regulations") && player.getEffectiveFleetCC() > 4) {
            var buttons = ButtonHelper.getLoseFleetCCButtons(player);
            String msg = Msg.of("common.reminderFleetRegulationsLawPlayLimiting")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        }
    }

    public static List<Button> getArcExpButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<String> types = ButtonHelper.getTypesOfPlanetPlayerHas(game, player);
        for (String type : types) {
            if ("industrial".equals(type)) {
                buttons.add(Buttons.green(
                        "arcExp_industrial",
                        Msg.of("ac.resolve.arcExp.industrial.button").build(player)));
            }
            if ("cultural".equals(type)) {
                buttons.add(Buttons.blue(
                        "arcExp_cultural",
                        Msg.of("ac.resolve.arcExp.cultural.button").build(player)));
            }
            if ("hazardous".equals(type)) {
                buttons.add(Buttons.red(
                        "arcExp_hazardous",
                        Msg.of("ac.resolve.arcExp.hazardous.button").build(player)));
            }
        }
        return buttons;
    }

    @ButtonHandler("arcExp_")
    public static void resolveArcExpButtons(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.replace("arcExp_", "");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 3; i++) {
            String cardID = game.drawExplore(type);
            ExploreModel card = Mapper.getExplore(cardID);
            sb.append(card.textRepresentation(Lang.of(game))).append(System.lineSeparator());
            String cardType = card.getResolution();
            if (Constants.FRAGMENT.equalsIgnoreCase(cardType)) {
                sb.append(Msg.of("ac.resolve.arcExp.gainedFragment")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .build(player))
                        .append("\n");
                player.addFragment(cardID);
                game.purgeExplore(cardID);
            }
        }
        MessageChannel channel = player.getCorrectChannel();
        MessageHelper.sendMessageToChannel(channel, sb.toString());
        CommanderUnlockCheckService.checkPlayer(player, "kollecc");

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("getRepealLawButtons")
    public static void getRepealLawButtons(ButtonInteractionEvent event, Player player, Game game) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(), Msg.of("ac.resolve.repealLaw.chooseLaw").build(player), getRepealLawButtons(game));
        ButtonHelper.deleteMessage(event);
    }

    static List<Button> getRepealLawButtons(Game game) {
        List<Button> lawButtons = new ArrayList<>();
        for (String law : game.getLaws().keySet()) {
            var agenda = Mapper.getAgenda(law);
            String title =
                    agenda == null ? law : agenda.localizedName(Lang.of(game)).toUpperCase(Locale.ROOT);
            lawButtons.add(Buttons.green("repealLaw_" + game.getLaws().get(law), title));
        }
        return lawButtons;
    }

    @ButtonHandler("getDivertFundingButtons")
    public static void getDivertFundingButtons(ButtonInteractionEvent event, Player player) {
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.divertFunding.chooseTech").build(player),
                getDivertFundingLoseTechOptions(player));
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getDivertFundingLoseTechOptions(Player player) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (!techM.isUnitUpgrade()
                    && (techM.getFaction().isEmpty()
                            || techM.getFaction().orElse("").isEmpty())) {
                buttons.add(
                        Buttons.gray(factionChecker + "divertFunding@" + tech, techM.localizedName(Lang.of(player))));
            }
        }
        return buttons;
    }

    @ButtonHandler("divertFunding@")
    public static void divertFunding(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String techOut = buttonID.split("@")[1];
        player.removeTech(techOut);
        TechnologyModel techM1 = Mapper.getTech(techOut);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.divertFunding.removedTech")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("tech", raw(techM1.getName()))
                        .build(player));
        resolveResearch(game, player, event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("forwardSupplyBaseStep2_")
    public static void resolveForwardSupplyBaseStep2(
            Player hacan, Game game, ButtonInteractionEvent event, String buttonID) {
        Player player = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (player == null) {
            MessageHelper.sendMessageToChannel(
                    hacan.getCorrectChannel(),
                    Msg.of("common.couldNotResolveTargetPlayerResolve").build(hacan));
            return;
        }
        ActionCardTargets.record(game, "Forward Supply Base", hacan, player);
        String gained = player.gainTG(1);
        FoWHelper.notifyPlayerAndAffectedInFog(
                game,
                player,
                Msg.of("ac.resolve.forwardSupplyBase.gainedOne")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("change", raw(gained))
                        .build(player),
                hacan,
                Msg.of("ac.resolve.forwardSupplyBase.gainedOneFog")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(hacan));
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 1);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("courageousStarter")
    public static void resolveCourageousStarter(Player player, Game game, ButtonInteractionEvent event) {
        boolean nekro = ButtonHelper.doesPlayerHaveFSHere(
                "nekro_flagship", player, game.getTileByPosition(game.getActiveSystem()));
        String msg = Msg.of("ac.resolve.courageous.chooseShip")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .build(player);
        List<Button> options = getCourageousOptions(player, game, nekro, "courageous");
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, options);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("courageousFire")
    public static void resolveCourageousFire(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String baseType = buttonID.split("_")[1];
        String numHit = buttonID.split("_")[2];
        String type = buttonID.split("_")[3];
        boolean valiantGenome = game.isTwilightsFallMode() && "courageous".equalsIgnoreCase(type);
        String msg = Msg.of("ac.resolve.courageous.chosen")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("unit", raw(baseType))
                .with("hitsOn", raw(numHit))
                .with("valiantGenome", Arg.yesNo(valiantGenome))
                .build(player);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        String result = courageousRollingFor(player, game, type);
        Tile tile = game.getTileFromPositionOrAlias(game.getActiveSystem());
        // Actually roll for each unit
        int totalHits = 0;
        UnitModel unit = player.getUnitByBaseType(baseType);
        unit = player.getPriorityUnitByAsyncID(unit.getAsyncId(), null);
        int toHit = unit.getCombatDieHitsOnForAbility(CombatRollType.combatround, player);
        int modifierToHit = 0;
        int extraRollsForUnit = 0;
        int numRollsPerUnit = 1;

        if ("courageous".equalsIgnoreCase(type)) {
            StringBuilder resultBuilder = new StringBuilder(result);

            int numOfUnit = 2;
            if (game.isTwilightsFallMode()) {
                numOfUnit = 1;
            }

            int numRolls = (numOfUnit * numRollsPerUnit) + extraRollsForUnit;
            List<Die> resultRolls = DiceHelper.rollDice(toHit - modifierToHit, numRolls);
            CombatDiceLuckService.recordRollForDestroyedUnit(game, player, unit, resultRolls);
            player.setExpectedHitsTimes10(player.getExpectedHitsTimes10() + (numRolls * (11 - toHit + modifierToHit)));
            int hitRolls = DiceHelper.countSuccesses(resultRolls);
            totalHits += hitRolls;
            String unitRoll = CombatMessageHelper.displayUnitRoll(
                    unit, toHit, modifierToHit, numOfUnit, numRollsPerUnit, extraRollsForUnit, resultRolls, hitRolls);
            resultBuilder.append(unitRoll);

            result = resultBuilder.toString();
            result += CombatMessageHelper.displayHitResults(totalHits);
            player.setActualHits(player.getActualHits() + totalHits);
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), result);

            if (hitRolls > 0) {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) {
                        continue;
                    }
                    if (FoWHelper.playerHasShipsInSystem(p2, game.getTileFromPositionOrAlias(game.getActiveSystem()))) {
                        List<Button> buttons =
                                ButtonHelper.getButtonsForRemovingAllUnitsInSystem(p2, game, tile, "courageouscombat");
                        MessageHelper.sendMessageToChannelWithButtons(
                                p2.getCorrectChannel(),
                                Msg.of("ac.resolve.courageous.destroyYourUnits")
                                        .withPlayer(p2, PlayerForm.REPRESENTATION)
                                        .build(p2),
                                buttons);
                    }
                }
            }
        } else {
            Map<UnitHolder, Map<UnitKey, Integer>> pendingRemovals = new HashMap<>();
            int totalDamageDealt = 0;
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                for (UnitKey key : uH.getUnitKeys()) {
                    Player player_ = game.getPlayerFromColorOrFaction(key.getColor());
                    if (player_ == player || player.getAllianceMembers().contains(player_.getFaction())) {
                        continue;
                    }
                    int numOfUnit = uH.getUnitCount(key);
                    totalHits = 0;
                    result = courageousRollingFor(player, game, type);
                    StringBuilder resultBuilder = new StringBuilder(result);
                    resultBuilder
                            .append(Msg.of("ac.resolve.courageous.rollingAgainst")
                                    .with("count", raw(numOfUnit))
                                    .with("unit", raw(key.unitType().getUnitTypeEmoji()))
                                    .with("color", Arg.color(key.getColor()))
                                    .build(player))
                            .append("\n");
                    int numRolls = (numOfUnit * numRollsPerUnit) + extraRollsForUnit;
                    List<Die> resultRolls = DiceHelper.rollDice(toHit - modifierToHit, numRolls);
                    CombatDiceLuckService.recordRollForDestroyedUnit(game, player, unit, resultRolls);
                    player.setExpectedHitsTimes10(
                            player.getExpectedHitsTimes10() + (numRolls * (11 - toHit + modifierToHit)));
                    int hitRolls = DiceHelper.countSuccesses(resultRolls);
                    totalHits += hitRolls;
                    String unitRoll = CombatMessageHelper.displayUnitRoll(
                            unit,
                            toHit,
                            modifierToHit,
                            numOfUnit,
                            numRollsPerUnit,
                            extraRollsForUnit,
                            resultRolls,
                            hitRolls);
                    resultBuilder.append(unitRoll);

                    result = resultBuilder.toString();
                    result += CombatMessageHelper.displayHitResults(totalHits);
                    player.setActualHits(player.getActualHits() + totalHits);
                    MessageHelper.sendMessageToChannel(event.getMessageChannel(), result);

                    if (hitRolls > 0) {
                        pendingRemovals
                                .computeIfAbsent(uH, _ -> new HashMap<>())
                                .put(key, hitRolls);
                        totalDamageDealt += hitRolls;
                        if (key.unitType() == UnitType.Mech && player_.hasActiveBreakthrough("naazbt")) {
                            BreakthroughCommandHelper.deactivateBreakthrough(player_, "naazbt");
                        }
                    }
                }
            }

            if ("bastionhero".equalsIgnoreCase(type) && totalDamageDealt >= 10) {
                String message1 = "Moments before disaster in game " + game.getName() + ".";
                DisasterWatchHelper.postTileInDisasterWatch(game, event, tile, 0, message1);
            }

            for (Map.Entry<UnitHolder, Map<UnitKey, Integer>> removalEntry : pendingRemovals.entrySet()) {
                UnitHolder unitHolder = removalEntry.getKey();
                for (Map.Entry<UnitKey, Integer> unitEntry :
                        removalEntry.getValue().entrySet()) {
                    unitHolder.removeUnit(unitEntry.getKey(), unitEntry.getValue());
                }
            }

            if ("bastionhero".equalsIgnoreCase(type) && totalDamageDealt >= 10) {
                String message2 = tile.getRepresentation() + " has been devastated by ENTITY 4X41A \"APOLLO\" ("
                        + player.getRepresentation() + ") for " + totalDamageDealt + " damage.";
                DisasterWatchHelper.postTileInDisasterWatch(game, event, tile, 0, message2);
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getCourageousOptions(Player player, Game game, boolean nekro, String type) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();

        List<String> allowedUnits = new ArrayList<>(Stream.of(
                        UnitType.Destroyer,
                        UnitType.Cruiser,
                        UnitType.Carrier,
                        UnitType.Dreadnought,
                        UnitType.Flagship,
                        UnitType.Warsun,
                        UnitType.Fighter)
                .map(UnitType::getValue)
                .toList());
        // tkDestroyerCup's Avenge AC can target ground forces
        // isTwilightKart is Deprecated. Once removed, just check for DestroyerCup here
        boolean avengeAcUsed = game.isTwilightsFallMode() && (game.isTwilightKart() || game.isTkDestroyerCup());
        if (nekro || avengeAcUsed) {
            allowedUnits.add(UnitType.Mech.getValue());
            allowedUnits.add(UnitType.Infantry.getValue());
        }

        for (String asyncID : allowedUnits) {
            UnitModel ownedUnit = player.getUnitFromAsyncID(asyncID);
            if (ownedUnit != null) {
                String buttonID = factionChecker + "courageousFire_" + ownedUnit.getBaseType() + "_"
                        + ownedUnit.getCombatHitsOn() + "_" + type;
                String buttonText = Msg.of("ac.resolve.courageous.choose.button")
                        .with("unit", raw(ownedUnit.getName()))
                        .with("hitsOn", raw(ownedUnit.getCombatHitsOn()))
                        .build(player);
                buttons.add(Buttons.gray(buttonID, buttonText, ownedUnit.getUnitEmoji()));
            }
        }

        return buttons;
    }

    @ButtonHandler("forwardSupplyBase")
    public static void resolveForwardSupplyBaseStep1(Player player, Game game, ButtonInteractionEvent event) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.forwardSupplyBase.gainedThree")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("change", raw(player.gainTG(3)))
                        .build(player));
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, 3);
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("forwardSupplyBaseStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.forwardSupplyBase.chooseOther")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveReparationsStep1")
    public static void resolveReparationsStep1(Player player, Game game, ButtonInteractionEvent event) {
        String message = Msg.of("common.choosePlanetReady")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets()) {
            buttons.add(Buttons.gray(
                    "khraskHeroStep4Ready_" + player.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        Optional<String> pingedTarget = pingedTargetButtonId(game, player, REPARATIONS, reparationsSpec());
        if (pingedTarget.isPresent()) {
            resolveReparationsStep3(player, game, event, pingedTarget.get());
            return;
        }
        buttons = new ArrayList<>();
        Msg reparationsPrompt = Msg.of("ac.resolve.reparations.whoTookPlanet");
        if (game.isFowMode()) {
            // "Readied" is hidden state, so it cannot narrow the fog list at all - the list is simply the
            // planets the actor knows exist, and an unreadied pick comes to nothing at resolution.
            buttons = PlanetTargetService.targetButtons(game, player, reparationsSpec(), buttons);
            reparationsPrompt = Msg.of("common.choosePlanetExhaust");
        } else {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                buttons.add(FoWHelper.fogSafeTargetButton("reparationsStep2_" + p2.getFaction(), "gray", p2));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                reparationsPrompt.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveParleyStep1")
    public static void resolveParleyStep1(Player player, Game game, ButtonInteractionEvent event) {
        String message = Msg.of("ac.resolve.parley.choosePlanet")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "resolveParleyStep2_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveParleyStep2")
    public static void resolveParleyStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String message = Msg.of("ac.resolve.parley.parleyed")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("planet", raw(Helper.getPlanetRepresentationNoResInf(planet, game)))
                .build(player);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        Tile tile = game.getTileFromPlanet(planet);
        if (tile != null) {
            Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
            UnitHolder planetUnitHolder = unitHolders.get(planet);
            UnitHolder spaceUnitHolder = unitHolders.get(Constants.SPACE);
            if (planetUnitHolder != null && spaceUnitHolder != null) {

                for (UnitKey key : planetUnitHolder.getUnitKeys()) {
                    Player player_ = game.getPlayerFromColorOrFaction(key.getColor());
                    if (player_ == player || player.getAllianceMembers().contains(player_.getFaction())) {
                        continue;
                    }
                    int amt = planetUnitHolder.getUnitCount(key);
                    var removed = planetUnitHolder.removeUnit(key, amt);
                    spaceUnitHolder.addUnitsWithStates(key, removed);
                }
            }
        }
        if (game.isTwilightsFallMode()) {
            List<Button> buttons = ButtonHelperModifyUnits.getOpposingUnitsToHit(player, game, tile, true);
            String msg = Msg.of("ac.resolve.parley.chooseUnitToDestroy")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg, buttons);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveDiplomaticPressureStep1")
    public static void resolveDiplomaticPressureStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("diplomaticPressureStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.diplomaticPressure.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveReactorMeltdownStep1")
    public static void resolveReactorMeltdownStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        Msg msg = Msg.of("ac.resolve.reactorMeltdown.choosePlayer");
        if (game.isFowMode()) {
            buttons = PlanetTargetService.unitHolderTargetButtons(game, player, meltdownSpec(game), buttons);
            msg = Msg.of("ac.resolve.reactorMeltdown.chooseSpaceDock");
        } else {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                buttons.add(FoWHelper.fogSafeTargetButton("reactorMeltdownStep2_" + p2.getFaction(), "gray", p2));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveFrontline")
    public static void resolveFrontlineDeployment(Player player, Game game, ButtonInteractionEvent event) {
        String message = Msg.of("ac.resolve.frontline.choosePlanet")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        List<Button> buttons =
                new ArrayList<>(Helper.getPlanetPlaceUnitButtons(player, game, "3gf", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveUnexpected")
    public static void resolveUnexpectedAction(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "unexpected");
        if (game.isTwilightsFallMode()) {
            buttons.add(Buttons.red(
                    player.getFactionCheckerPrefix() + "unexpectedSomeoneElse",
                    Msg.of("ac.resolve.unexpected.liftOther.button").build(player)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.actionMenu.remove").build(player), buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("unexpectedSomeoneElse")
    public static void unexpectedSomeoneElse(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "unexpectedSomeoneElseStep2_" + p2.getFaction(),
                    p2.getFactionEmojiOrColor()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("ac.resolve.unexpected.choosePlayer").build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("unexpectedSomeoneElseStep2_")
    public static void unexpectedSomeoneElseStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (game.isFowMode() && p2 != null) {
            FogTokenRemovalService.startFlux(event, game, player, p2);
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = ButtonHelper.getButtonsToRemoveYourCC(player, game, event, "unexpectedOtherPerson", p2);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("ac.resolve.unexpected.chooseOtherSystem").build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveDistinguished")
    public static void resolveDistinguished(Player player, Game game, ButtonInteractionEvent event) {
        player.addSpentThing("distinguished_5");
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.distinguished.added")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveUprisingStep1")
    public static void resolveUprisingStep1(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Optional<String> pingedTarget = pingedTargetButtonId(game, player, UPRISING, uprisingSpec());
        if (pingedTarget.isPresent()) {
            resolveUprisingStep3(player, game, event, pingedTarget.get());
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (!game.isFowMode()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                Button button = Buttons.gray(
                        "uprisingStep2_" + p2.getFaction(), p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        ButtonHelper.deleteMessage(event);
        Msg msg = Msg.of("ac.resolve.uprising.choosePlayer");
        if (game.isFowMode()) {
            // Step3, not Step2: naming Step2 here sent a validated blind target into the player-picking
            // handler, which discarded the planet and posted the victim's entire readied-planet list.
            // "Readied" and "not a home system" are hidden state, so they are enforced at resolution.
            buttons = PlanetTargetService.targetButtons(game, player, uprisingSpec(), buttons);
            msg = Msg.of("common.choosePlanetExhaust");
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveAssRepsStep1") // don't skip ass day
    public static void resolveAssRepsStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("assRepsStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.assassinateReps.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveSignalJammingStep1")
    public static void resolveSignalJammingStep1(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player && !game.isTwilightsFallMode()) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("signalJammingStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.signalJamming.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveSeizeArtifactStep1")
    public static void resolveSeizeArtifactStep1(Player player, Game game, ButtonInteractionEvent event) {
        resolveSeizeArtifactStep1(player, game, event, "no");
    }

    public static void resolveSeizeArtifactStep1(
            Player player, Game game, ButtonInteractionEvent event, String kolleccTech) {
        List<Button> buttons = new ArrayList<>();
        Set<Player> neighbours = player.getAbilityNeighbours();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || !neighbours.contains(p2)) {
                continue;
            }
            if (game.isFowMode()) {
                buttons.add(Buttons.gray("seizeArtifactStep2_" + p2.getFaction() + "_" + kolleccTech, p2.getColor()));
            } else if (!p2.getFragments().isEmpty()) {
                Button button = Buttons.gray(
                        "seizeArtifactStep2_" + p2.getFaction() + "_" + kolleccTech,
                        p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.seizeArtifact.noFragments")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player));
            return;
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.seizeArtifact.chooseNeighbor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolvePlagueStep1")
    public static void resolvePlagueStep1(Player player, Game game, ButtonInteractionEvent event) {
        Optional<String> pingedTarget = pingedTargetButtonId(game, player, PLAGUE, plagueSpec());
        if (pingedTarget.isPresent()) {
            resolvePlagueStep3(player, game, event, pingedTarget.get());
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (!game.isFowMode()) {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                Button button = Buttons.gray(
                        "plagueStep2_" + p2.getFaction(), p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        Msg msg = Msg.of("ac.resolve.chooseTargetPlanetController");
        if (game.isFowMode()) {
            buttons = PlanetTargetService.targetButtons(game, player, plagueSpec(), buttons);
            msg = Msg.of("ac.resolve.chooseTargetPlanet");
        }

        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveEBSStep1_")
    public static void resolveEBSStep1(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        game.setStoredValue("EBSFaction", player.getFaction());
        if (buttonID.contains("_")) {
            ButtonHelper.resolveCombatRoll(
                    player, game, event, "combatRoll_" + buttonID.split("_")[1] + "_space_spacecannonoffence");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.couldNotFindActiveSystemNeed").build(player));
        }
        game.setStoredValue("EBSFaction", "");

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveBlitz_")
    public static void resolveBlitz(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        game.setStoredValue("BlitzFaction", player.getFaction());
        if (buttonID.contains("_")) {
            ButtonHelper.resolveCombatRoll(
                    player, game, event, "combatRoll_" + buttonID.split("_")[1] + "_space_bombardment");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.couldNotFindActiveSystemNeed").build(player));
        }
        game.removeStoredValue("BlitzFaction");
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveMicrometeoroidStormStep1")
    public static void resolveMicrometeoroidStormStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            if (game.isFowMode()) { // skip choosing player
                buttons.addAll(getMicrometeoroidStormTargetsFor(p2, game));
            } else {
                Button button = Buttons.gray(
                        "micrometeoroidStormStep2_" + p2.getFaction(),
                        p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        ButtonHelper.deleteMessage(event);
        Msg msg = Msg.of("ac.resolve.micrometeoroidStorm.choosePlayer");
        if (game.isFowMode()) {
            BlindSelectionService.filterForBlindPositionSelection(
                    game, player, buttons, "micrometeoroidStormStep3_" + BlindSelectionService.TBD_FACTION);
            msg = Msg.of("ac.resolve.micrometeoroidStorm.chooseSystem");
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveGhostShipStep1")
    public static void resolveGhostShipStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = getGhostShipButtons(game, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.ghostShip.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveProbeStep1")
    public static void resolveProbeStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = getProbeButtons(game, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.probe.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("ghostShipStep2_")
    public static void resolveGhostShipStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        if (tile == null || !FoWHelper.doesTileHaveWHs(game, tile.getPosition())) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        // getGhostShipButtons' own rule: no other player may have ships here. Blind Target skips the list,
        // so it has to be re-checked here too.
        for (Player p2 : game.getRealPlayersNNeutral()) {
            if (p2 != player && FoWHelper.playerHasActualShipsInSystem(p2, tile)) {
                PlanetTargetService.fizzle(event, player);
                return;
            }
        }
        // flipTileIfNeeded can itself hand back null for a tile it cannot resolve.
        tile = FlipTileService.flipTileIfNeeded(event, tile, game);
        if (tile == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        AddUnitService.addUnits(event, tile, game, player.getColor(), "destroyer");
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.ghostShip.placed")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player));

        // If Empyrean Commander is in game check if unlock condition exists
        Player p2 = game.getPlayerFromLeader("empyreancommander");
        CommanderUnlockCheckService.checkPlayer(p2, "empyrean");
        CommanderUnlockCheckService.checkPlayer(player, "ghost", "ghoti", "deep");
        if (tile.isFracture()) {
            CommanderUnlockCheckService.checkPlayer(player, "obsidian");
        }
    }

    @ButtonHandler("probeStep2_")
    public static void resolveProbeStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        // getFrontierTokenButtonsRaw's one rule common to both Frontier Rider and Circlet of the Void: the
        // system actually has a frontier token. Blind Target skips the list, so it has to be re-checked here
        // too - the button id alone can't say which of the two callers built it, so this only enforces the
        // rule they share, not Circlet's extra no-other-ships requirement.
        if (tile == null
                || !tile.getUnitHolders()
                        .get(Constants.SPACE)
                        .getTokenList()
                        .contains(Mapper.getTokenID(Constants.FRONTIER))) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        ButtonHelper.resolveFullFrontierExplore(game, player, tile, event);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.probe.explored")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player));
    }

    @ButtonHandler("resolveCrippleDefensesStep1")
    public static void resolveCrippleDefensesStep1(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Optional<String> pingedTarget = pingedTargetButtonId(game, player, CRIPPLE_DEFENSES, crippleSpec());
        if (pingedTarget.isPresent()) {
            resolveCrippleStep3(player, game, event, pingedTarget.get());
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (!game.isFowMode()) {
            for (Player p2 : game.getRealPlayers()) {
                Button button = Buttons.gray(
                        "crippleStep2_" + p2.getFaction(), p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        ButtonHelper.deleteMessage(event);
        Msg msg = Msg.of("ac.resolve.cripple.choosePlayer");
        if (game.isFowMode()) {
            // Cripple may legitimately target your own planets, so self-owned ones stay in the list.
            buttons = PlanetTargetService.targetButtons(game, player, crippleSpec(), buttons);
            msg = Msg.of("ac.resolve.cripple.choosePlanet");
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveInfiltrateStep1")
    public static void resolveInfiltrateStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        Msg msg = Msg.of("ac.resolve.infiltrate.choosePlayer");
        if (game.isFowMode()) {
            // Infiltrate resolves on the planet you have just gained control of, so the target is always a
            // planet you already hold. Listing your own planets discloses nothing, and it is a far shorter
            // list than "every planet you know about".
            for (String planet : player.getPlanets()) {
                buttons.add(Buttons.gray(
                        "infiltrateStep3_" + player.getFaction() + "_" + planet,
                        Helper.getPlanetRepresentation(planet, game)));
            }
            msg = Msg.of("ac.resolve.infiltrate.choosePlanet");
        } else {
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                buttons.add(FoWHelper.fogSafeTargetButton("infiltrateStep2_" + p2.getFaction(), "gray", p2));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveSpyStep1")
    public static void resolveSpyStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("spyStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.spy.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("psionicHammerStep1")
    public static void resolvepPsionicHammerStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : AgendaHelper.getPlayersWithMostPoints(game)) {
            if (p2 == player) continue;

            buttons.add(FoWHelper.fogSafeTargetButton("psionicHammerStep2_" + p2.getFaction(), "gray", p2, player));
        }
        ButtonHelper.deleteMessage(event);

        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.neuralHammer.noTargets").build(player));
        } else {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.neuralHammer.choosePlayer")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player),
                    buttons);
        }
    }

    @ButtonHandler("psionicHammerStep2_")
    public static void resolvepPsionicHammerStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String message = Msg.of("ac.resolve.neuralHammer.targeted")
                .withPlayer(p2, PlayerForm.UNFOGGED)
                .build(p2);
        MessageHelper.sendMessageToChannelWithButton(
                p2.getCardsInfoThread(),
                message,
                Buttons.green(
                        "psionicHammerStep3_" + player.getFaction(),
                        Msg.of("ac.resolve.neuralHammer.show.button").build(p2)));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.neuralHammer.buttonSent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getColorIfCanSeeStats(player)))
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("psionicHammerStep3_")
    public static void resolvepPsionicHammerStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        SecretObjectiveHelper.resolveShowRandomSecretObjective(game, player, p2, event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolvePSStep1")
    public static void resolvePSStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        game.setStoredValue("politicalStabilityFaction", player.getFaction());
        for (Integer sc : game.getSCList()) {
            if (sc <= 0) continue; // some older games have a 0 in the list of SCs
            if (!MegagameGroupService.allowsCard(game, player, sc)) continue;
            Button button;
            String label = Helper.getSCName(sc, game);
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
            if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                button = Buttons.gray("psStep2_" + sc, label, scEmoji);
            } else {
                button = Buttons.gray("psStep2_" + sc, sc + " " + label);
            }
            buttons.add(button);
        }
        if (game.getRealPlayers().size() < 5) {
            buttons.add(Buttons.deleteButtons(Lang.of(game)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.politicalStability.chooseCards")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveImpersonation")
    public static void resolveImpersonation(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        game.drawSecretObjective(player.getUserID());
        boolean plausibleDeniability = player.hasAbility("plausible_deniability");
        if (plausibleDeniability) {
            game.drawSecretObjective(player.getUserID());
        }
        String message = Msg.of("ac.resolve.impersonation.drew")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("plausibleDeniability", Arg.yesNo(plausibleDeniability))
                .build(player);
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player, event);
        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        buttons.add(Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.impersonation.pay")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("psStep2_")
    public static void resolvePSStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        int scNum = Integer.parseInt(buttonID.split("_")[1]);
        player.addSC(scNum);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.politicalStability.retained")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("card", raw(Helper.getSCName(scNum, game)))
                        .build(player));
        if (game.getRealPlayers().size() < 5) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        } else {
            ButtonHelper.deleteMessage(event);
        }
    }

    @ButtonHandler("resolveInsubStep1")
    public static void resolveInsubStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player || p2.getTacticalCC() < 1) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("insubStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.insubordination.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveUnstableStep1")
    public static void resolveUnstableStep1(Player player, Game game, ButtonInteractionEvent event) {
        Optional<String> pingedTarget = pingedTargetButtonId(game, player, UNSTABLE_PLANET, unstableSpec(game));
        if (pingedTarget.isPresent()) {
            resolveUnstableStep3(player, game, event, pingedTarget.get());
            return;
        }
        List<Button> buttons = new ArrayList<>();
        if (!game.isFowMode()) {
            for (Player p2 : game.getRealPlayersNDummies()) {
                if (p2 == player) {
                    continue;
                }
                Button button = Buttons.gray(
                        "unstableStep2_" + p2.getFaction(), p2.getFactionModel().getShortName());
                String factionEmojiString = p2.getFactionEmoji();
                button = button.withEmoji(Emoji.fromFormatted(factionEmojiString));
                buttons.add(button);
            }
        }
        ButtonHelper.deleteMessage(event);
        Msg msg = Msg.of("ac.resolve.unstablePlanet.choosePlayer");
        if (game.isFowMode()) {
            // Hazardous is a printed planet trait, so it is safe to filter the list on it.
            buttons = PlanetTargetService.targetButtons(game, player, unstableSpec(game), buttons);
            msg = Msg.of("common.choosePlanetExhaust");
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                msg.withPlayer(player, PlayerForm.UNFOGGED).build(player),
                buttons);
    }

    @ButtonHandler("resolveABSStep1")
    public static void resolveABSStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("absStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.ancientBurialSites.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveSalvageStep1")
    public static void resolveSalvageStep1(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton("salvageStep2_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.salvage.choosePlayer")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("insubStep2_")
    public static void resolveInsubStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Insubordination", player, p2);
        p2.setTacticalCC(p2.getTacticalCC() - 1);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.insubordination.removed")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getFactionEmojiOrColor()))
                        .build(player));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("ac.resolve.insubordination.lost")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("old", raw(p2.getTacticalCC() + 1))
                        .with("new", raw(p2.getTacticalCC()))
                        .build(p2));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("diplomaticPressureStep2_")
    public static void resolveDiplomaticPressureStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Diplomatic Pressure", player, p2);
        List<Button> stuffToTransButtons = ButtonHelper.getForcedPNSendButtons(game, player, p2);
        String message = Msg.of("ac.resolve.diplomaticPressure.forced")
                .withPlayer(p2, PlayerForm.UNFOGGED)
                .with("fog", Arg.yesNo(game.isFowMode()))
                .with("receiver", raw(player.getFactionEmojiOrColor()))
                .build(p2);
        MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), message, stuffToTransButtons);
        if (game.isWildWildGalaxyMode()) {
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), message, stuffToTransButtons);
            MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), message, stuffToTransButtons);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.diplomaticPressure.buttonsGiven")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getFactionEmojiOrColor()))
                        .build(player));

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("absStep2_")
    public static void resolveABSStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Ancient Burial Sites", player, p2);
        for (String planet : p2.getPlanetsAllianceMode()) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null && p.getPlanetTypes().contains("cultural")) {
                p2.exhaustPlanet(planet);
            }
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.ancientBurialSites.exhausted")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getFactionEmojiOrColor()))
                        .build(player));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("ac.resolve.ancientBurialSites.yoursExhausted")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .build(p2));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("salvageStep2_")
    public static void resolveSalvageStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Salvage", player, p2);
        int comm = p2.getCommodities();
        p2.setCommodities(0);
        player.setTg(player.getTg() + comm);
        if (comm == 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.salvage.nothingToSteal")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("target", raw(p2.getFactionEmojiOrColor()))
                            .build(player));
        } else {
            FoWHelper.notifyActorAndAffectedElsePublic(
                    game,
                    player,
                    Msg.of("ac.resolve.salvage.stole")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("count", Arg.count(comm))
                            .with("target", raw(p2.getFactionEmojiOrColor()))
                            .build(player),
                    p2,
                    Msg.of("ac.resolve.salvage.yoursStolen")
                            .withPlayer(p2, PlayerForm.UNFOGGED)
                            .build(p2),
                    Msg.of("ac.resolve.salvage.stolePublic")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("count", Arg.count(comm))
                            .with("target", raw(p2.getRepresentationUnfogged()))
                            .build(player));
            DisasterWatchHelper.sendMessageInDisasterWatch(
                    game,
                    player.getRepresentationUnfogged() + " has stolen " + comm + " commodit" + (comm == 1 ? "y" : "ies")
                            + " from " + p2.getRepresentationUnfogged() + " in " + game.getName() + " with _Salvage_. "
                            + switch (RandomHelper.current().nextInt(0, 5)) {
                                case 0 -> "Amazing";
                                case 1 -> "Incredible";
                                case 2 -> "Unbelievable";
                                case 3 -> "Remarkable";
                                default -> "Phenomenal";
                            }
                            + "!");
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("spyStep2_")
    public static void resolveSpyStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Spy", player, p2);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.spy.buttonSent")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getFactionEmojiOrColor()))
                        .build(player));
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "spyStep3_" + player.getFaction(),
                Msg.of("ac.resolve.spy.sendRandom.button").build(p2)));
        MessageHelper.sendMessageToChannelWithButtons(
                p2.getCardsInfoThread(),
                Msg.of("ac.resolve.spy.mustSend")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("struck", Arg.yesNo(RandomHelper.isOneInX(1000)))
                        .build(p2),
                buttons);
        if (p2.isNpc()) {
            ActionCardHelper.sendRandomACPart2(event, game, p2, player);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("spyStep3_")
    public static void resolveSpyStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("ac.resolve.spy.noReceiver").build(player));
            ButtonHelper.deleteMessage(event);
            return;
        }
        ActionCardHelper.sendRandomACPart2(event, game, player, p2);
        ButtonHelper.deleteMessage(event);
    }

    // Non-fog only: in fog the target list cannot be built from readied planets at all, since which of a
    // player's planets are readied is hidden state. See resolveReparationsStep1.
    @ButtonHandler("reparationsStep2_")
    public static void resolveReparationsStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        if (p2.getReadiedPlanets().isEmpty()) {
            // Outside fog this is harmless; in fog it would answer "does that player have any readied
            // planets" before the actor has committed to anything.
            if (game.isFowMode()) {
                PlanetTargetService.fizzle(event, player);
                return;
            }
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.reparations.noReadiedPlanets").build(player));
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getReadiedPlanets()) {
            buttons.add(Buttons.gray(
                    "reparationsStep3_" + p2.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("common.choosePlanetExhaust")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveInsiderInformation")
    public static void resolveInsiderInformation(Player player, Game game, ButtonInteractionEvent event) {
        AgendaHelper.sendTopAgendaToCardsInfoSkipCovert(game, player, 3);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("ac.resolve.insiderInformation.sent")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveEmergencyMeeting")
    public static void resolveEmergencyMeeting(Player player, Game game, ButtonInteractionEvent event) {
        game.shuffleAllAgendasBackIntoDeck();
        AgendaHelper.drawAgenda(3, game, player);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("ac.resolve.emergencyMeeting.sent")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("seizeArtifactStep2_")
    public static void resolveSeizeArtifactStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Seize Artifact", player, p2);
        List<Button> buttons = new ArrayList<>();
        List<String> playerFragments = p2.getFragments();
        for (String fragid : playerFragments) {
            String id = "seizeArtifactStep3_" + p2.getFaction() + "_" + fragid;
            String label = seizeFragmentLabel(fragid, player, game);
            if (fragid.contains("crf")) {
                buttons.add(Buttons.blue(id, label));
            }
            if (fragid.contains("irf")) {
                buttons.add(Buttons.green(id, label));
            }
            if (fragid.contains("hrf")) {
                buttons.add(Buttons.red(id, label));
            }
            if (fragid.contains("urf")) {
                buttons.add(Buttons.gray(id, label));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.seizeArtifact.chooseFragment")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        if (buttonID.split("_").length > 2 && buttonID.split("_")[2].contains("yes")) {
            p2.setTg(p2.getTg() + 2);
            ButtonHelperAbilities.pillageCheck(p2, game);
            ButtonHelperAgents.resolveArtunoCheck(p2, 2);
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    Msg.of("ac.resolve.seizeArtifact.seekerDrones")
                            .withPlayer(p2, PlayerForm.REPRESENTATION)
                            .build(p2));
        }
    }

    @ButtonHandler("uprisingStep2_")
    public static void resolveUprisingStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Uprising", player, p2);
        // Unreachable once the fog path names Step3 (it used to land here and dump p2's whole planet list),
        // but a null faction segment must never NPE.
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        if (p2.getReadiedPlanets().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.chosenPlayerNoReadiedPlanetsNothing").build(player));
            ButtonHelper.deleteMessage(event);
            return;
        }
        List<Button> buttons = getUprisingTargetsFor(p2, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("common.choosePlanetExhaust")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    private static List<Button> getUprisingTargetsFor(Player p2, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getReadiedPlanets()) {
            if (game.getTileFromPlanet(planet) != null
                    && game.getTileFromPlanet(planet).isHomeSystem(game)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    "uprisingStep3_" + p2.getFaction() + "_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        return buttons;
    }

    private static final int ASSASSINATE_JOKES = 15;

    @ButtonHandler("assRepsStep2_")
    public static void resolveAssRepsStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.assassinateReps.done")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("target", raw(p2.getFactionEmojiOrColor()))
                        .build(player));

        String jokeKey =
                "ac.resolve.assassinateReps.joke." + RandomHelper.current().nextInt(0, ASSASSINATE_JOKES);
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of(jokeKey).withPlayer(p2, PlayerForm.UNFOGGED).build(p2));
        ActionCardTargets.record(game, "Assassinate Representative", player, p2);
        game.setStoredValue("AssassinatedReps", game.getStoredValue("AssassinatedReps") + p2.getFaction());
        game.setStoredValue("preVoting" + p2.getFaction(), "");
    }

    @ButtonHandler("signalJammingStep2_")
    public static void resolveSignalJammingStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Signal Jamming", player, p2);
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                buttons.add(Buttons.gray(
                        "signalJammingStep3_" + p2.getFaction() + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.signalJamming.chooseOrigin")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("signalJammingStep3_")
    public static void resolveSignalJammingStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String pos = buttonID.split("_")[2];
        List<Button> buttons = new ArrayList<>();
        for (String tilePos : FoWHelper.getAdjacentTilesAndNotThisTile(game, pos, player, false)) {
            Tile tile = game.getTileByPosition(tilePos);
            if (!tile.isHomeSystem(game) || game.isTwilightsFallMode()) {
                buttons.add(Buttons.gray(
                        "signalJammingStep4_" + p2.getFaction() + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        Tile tile = game.getTileByPosition(pos);
        if (!tile.isHomeSystem(game) || game.isTwilightsFallMode()) {
            buttons.add(Buttons.gray(
                    "signalJammingStep4_" + p2.getFaction() + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.signalJamming.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("signalJammingStep4_")
    public static void resolveSignalJammingStep4(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        CommandCounterHelper.addCC(event, p2, tile);
        ButtonHelper.deleteMessage(event);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.signalJamming.placedActor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("system", raw(tile.getRepresentationForButtons(game, player)))
                        .build(player),
                p2,
                Msg.of("ac.resolve.signalJamming.placedTarget")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("system", raw(tile.getRepresentationForButtons(game, p2)))
                        .build(p2),
                Msg.of("ac.resolve.signalJamming.placedPublic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .with("system", raw(tile.getRepresentationForButtons(game, p2)))
                        .build(player));
    }

    /**
     * Reactor Meltdown melts one space dock, and a system can hold one in space and one on each planet, so
     * the target names the holder rather than just the system. VISIBLE_NOW because a dock is a unit: a
     * remembered system tells you nothing about whether it is still there.
     */
    private static UnitHolderTargetSpec meltdownSpec(Game game) {
        return UnitHolderTargetSpec.of("reactorMeltdownStep3_" + BlindSelectionService.TBD_FACTION, UnitType.Spacedock)
                .excludingSelf()
                .where((tile, uh) -> Constants.SPACE.equals(uh.getName())
                        || (!uh.getName().contains("custodia")
                                && !uh.getName().contains("ghoti")
                                && !tile.isHomeSystem(game)));
    }

    // Non-fog only: the fog path skips the player-picking step, because anonymising who you point at and
    // then listing that player's space docks leaks the same information in two steps.
    @ButtonHandler("reactorMeltdownStep2_")
    public static void resolveReactorMeltdownStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Reactor Meltdown", player, p2);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanetsAllianceMode()) {
            if (planet.contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (uH != null && uH.getUnitCount(UnitType.Spacedock, p2.getColor()) > 0) {
                if (!game.getTileFromPlanet(planet).isHomeSystem(game)) {
                    Tile tile = game.getTileFromPlanet(planet);
                    buttons.add(Buttons.gray(
                            "reactorMeltdownStep3_" + p2.getFaction() + "_" + tile.getPosition() + "_" + planet,
                            Helper.getPlanetRepresentation(planet, game)));
                }
            }
        }
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getUnitHolders().get("space").getUnitCount(UnitType.Spacedock, p2.getColor()) > 0) {
                buttons.add(Buttons.gray(
                        "reactorMeltdownStep3_" + p2.getFaction() + "_" + tile.getPosition() + "_space",
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.reactorMeltdown.chooseSpaceDock")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("reactorMeltdownStep3_")
    public static void resolveReactorMeltdownStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handleUnitHolderPage(event, game, player, buttonID, meltdownSpec(game))) return;
        var target = PlanetTargetService.resolveUnitHolder(game, player, buttonID, meltdownSpec(game));
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Tile tile = target.tile();
        UnitHolder holder = target.holder();
        Player p2 = target.owner();
        String unitHolderName = Constants.SPACE.equals(holder.getName()) ? "" : holder.getName();
        RemoveUnitService.removeUnits(event, tile, game, p2.getColor(), "sd " + unitHolderName);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.reactorMeltdown.meltedActor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player),
                p2,
                Msg.of("ac.resolve.reactorMeltdown.meltedTarget")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(p2),
                Msg.of("ac.resolve.reactorMeltdown.meltedPublic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player));
        ButtonHelper.checkFleetAndCapacity(p2, game, tile);
        if (p2.hasAbility("data_recovery")) {
            ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("plagueStep2_")
    public static void resolvePlagueStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Plague", player, p2);
        List<Button> buttons = getPlagueTargetsFor(p2, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.chooseTargetPlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    private static List<Button> getPlagueTargetsFor(Player p2, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanets()) {
            buttons.add(Buttons.gray(
                    "plagueStep3_" + p2.getFaction() + "_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        return buttons;
    }

    @ButtonHandler("micrometeoroidStormStep2_")
    public static void resolveMicrometeoroidStormStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<Button> buttons = getMicrometeoroidStormTargetsFor(p2, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.micrometeoroidStorm.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    private static List<Button> getMicrometeoroidStormTargetsFor(Player p2, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.playerHasFightersInSystem(p2, tile)) {
                buttons.add(Buttons.gray(
                        "micrometeoroidStormStep3_" + p2.getFaction() + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, p2)));
            }
        }
        return buttons;
    }

    @ButtonHandler("resolveRefitTroops")
    public static void resolveRefitTroops(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons =
                new ArrayList<>(ButtonHelperAbilities.getPlanetPlaceUnitButtonsForMechMitosis(player, game, "refit"));
        String message = Msg.of("ac.resolve.refitTroops.replace")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        List<Button> buttons2 =
                new ArrayList<>(ButtonHelperAbilities.getPlanetPlaceUnitButtonsForMechMitosis(player, game, "refit"));
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("crippleStep2_")
    public static void resolveCrippleStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Cripple Defenses", player, p2);
        List<Button> buttons = getCrippleTargetsFor(p2, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.cripple.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    private static List<Button> getCrippleTargetsFor(Player p2, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanets()) {
            buttons.add(Buttons.gray(
                    "crippleStep3_" + p2.getFaction() + "_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        return buttons;
    }

    // Non-fog only: the fog path skips straight from Step1 to Step3, so no filtering is needed here.
    @ButtonHandler("infiltrateStep2_")
    public static void resolveInfiltrateStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanets()) {
            buttons.add(Buttons.gray(
                    "infiltrateStep3_" + p2.getFaction() + "_" + planet, Helper.getPlanetRepresentation(planet, game)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.infiltrate.chooseTarget")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveUpgrade_")
    public static void resolveUpgrade(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        RemoveUnitService.removeUnits(event, tile, game, player.getColor(), "cruiser");
        AddUnitService.addUnits(event, tile, game, player.getColor(), "dread");
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.upgrade.replaced")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player));
    }

    public static void checkForAssigningCoup(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("coup")) {
            game.setStoredValue("Coup", "");
            String msg = Msg.of("ac.resolve.coup.preAssignOffer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            List<Button> scButtons = new ArrayList<>();
            for (Integer sc : game.getSCList()) {
                if (sc <= 0) continue; // some older games have a 0 in the list of SCs
                if (!MegagameGroupService.allowsCardInStrategyPhase(game, player, sc)) continue;
                Button button;
                String label = Msg.of("ac.resolve.coup.preAssign.button")
                        .with("card", raw(Helper.getSCName(sc, game)))
                        .build(player);
                TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
                if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                    button = Buttons.gray("resolvePreassignment_Coup_" + sc, label, scEmoji);
                } else {
                    button = Buttons.gray("resolvePreassignment_Coup_" + sc, sc + " " + label);
                }
                scButtons.add(button);
            }
            scButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, scButtons);
        }
    }

    public static void checkForAssigningExtremeDuress(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("extremeduress")) {
            game.setStoredValue("ExtremeDuress", "");
            String msg = Msg.of("ac.resolve.extremeDuress.preAssignOffer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            List<Button> scButtons = new ArrayList<>();
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                if ((!game.isFowMode() && !p2.hasUnplayedSCs())
                        || !MegagameGroupService.allowsTargetInStrategyPhase(game, player, p2)) {
                    continue;
                }
                String label = Msg.of("ac.resolve.extremeDuress.preAssign.button")
                        .with("target", raw(p2.getFactionNameOrColor()))
                        .build(player);
                String scEmoji = p2.getFactionEmojiOrColor();
                scButtons.add(Buttons.gray("resolvePreassignment_ExtremeDuress_" + p2.getColor(), label, scEmoji));
            }
            scButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, scButtons);
        }
    }

    public static void checkForAssigningCrisis(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("crisis")) {
            game.setStoredValue("Crisis Target", "");
            String msg = Msg.of("ac.resolve.crisis.preAssignOffer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            List<Button> scButtons = new ArrayList<>();
            for (Player p2 : game.getRealPlayers()) {
                if (!MegagameGroupService.allowsTargetInStrategyPhase(game, player, p2)) continue;
                String label = Msg.of("ac.resolve.crisis.preAssign.button")
                        .with("target", raw(p2.getFactionNameOrColor()))
                        .build(player);
                String scEmoji = p2.getFactionEmojiOrColor();
                scButtons.add(Buttons.gray("resolvePreassignment_Crisis Target_" + p2.getColor(), label, scEmoji));
            }
            scButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, scButtons);
        }
    }

    public static void checkForAssigningStasis(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("tf-stasis")) {
            game.setStoredValue("Stasis Target", "");
            String msg = Msg.of("ac.resolve.stasis.preAssignOffer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            List<Button> scButtons = new ArrayList<>();
            for (Player p2 : game.getRealPlayersExcludingThis(player)) {
                String label = Msg.of("ac.resolve.stasis.preAssign.button")
                        .with("target", raw(p2.getFactionNameOrColor()))
                        .build(player);
                String scEmoji = p2.getFactionEmojiOrColor();
                scButtons.add(Buttons.gray("resolvePreassignment_Stasis Target_" + p2.getColor(), label, scEmoji));
            }
            scButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, scButtons);
        }
    }

    public static void checkForPlayingSummit(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("summit")) {
            offerPrePlay(game, player, "Summit", "strategyPhase", "resolvePreassignment_Summit");
        }
    }

    public static void checkForPlayingStrategicFocus(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (!player.getPlayableActionCards().contains("strategic_focus")) {
            return;
        }
        Integer handIndex = player.getActionCards().get("strategic_focus");
        String msg = Msg.of("ac.resolve.strategicFocus.window")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .build(player);
        List<Button> buttons = new ArrayList<>();
        if (handIndex != null) {
            buttons.add(Buttons.green(
                    Constants.AC_PLAY_FROM_HAND + handIndex,
                    Msg.of("ac.resolve.strategicFocus.play.button").build(player),
                    CardEmojis.getACEmoji(game)));
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    public static void checkForPlayingBountyContracts(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("bounty_contracts")
                && game.getStoredValue("BountyContracts").isEmpty()) {
            offerPrePlay(game, player, "Bounty Contracts", "statusPhase", "resolvePreassignment_BountyContracts");
        }
    }

    public static void checkForPlayingSpliceCards(Game game, Player player) {
        if (player.getPlayableActionCards().contains("tf-reverse")) {
            offerPrePlay(game, player, "Reverse", "splice", "resolvePreassignment_Reverse Splice");
        }
        if (player.getPlayableActionCards().contains("tf-manipulate") && player != game.getActivePlayer()) {
            offerPrePlay(game, player, "Manipulate", "splice", "resolvePreassignment_Manipulate Splice");
        }
    }

    public static void checkForPlayingManipulateInvestments(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.getPlayableActionCards().contains("investments")) {
            offerPrePlay(game, player, "Manipulate Investments", "strategyPhase", "resolvePreassignment_Investments");
        }
        // if (player.getPlayableActionCards().contains("special_session")) {
        //     String msg = player.getRepresentation()
        //             + ", you have the option to pre-play _Special Session_."
        //             + " End-of-agenda-phase is an awkward timing window for async, so if you intend to play it, it's
        // best to pre-play it now."
        //             + " Feel free to ignore this message if you don't intend to play it any time soon.";
        //     List<Button> buttons = new ArrayList<>();
        //     buttons.add(Buttons.green("resolvePreassignment_SpecialSession", "Pre-play Special Session"));
        //     buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        //     MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        // }
        if (player.getPlayableActionCards().contains("revolution")) {
            offerPrePlay(game, player, "Revolution", "strategyPhase", "resolvePreassignment_PreRevolution");
        }
        if (player.getPlayableActionCards().contains("deflection")) {
            offerPrePlay(game, player, "Deflection", "strategyPhase", "resolvePreassignment_Deflection");
        }
        if (player.getPlayableActionCards().contains("tf-tartarus")) {
            offerPrePlay(game, player, "Tartarus", "strategyPhase", "resolvePreassignment_Tartarus");
        }
        if (player.getPlayableActionCards().contains("tk-compose")) {
            String msg = player.getRepresentation()
                    + ", you have the option to pre-play _Compose_."
                    + " Start-of-strategy-phase is an awkward timing window for async, so if you intend to play it, it's best to pre-play it now."
                    + " Feel free to ignore this message if you don't intend to play it any time soon.";
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "resolvePreassignment_Compose", Msg.of("common.prePlayCompose.button"), Lang.of(game)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        }
    }

    @ButtonHandler("resolveProfessionalArcheologists")
    public static void resolveProfessionalArcheologists(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        ButtonHelper.deleteMessage(event);
        String industrial = professionalArcheologistsLabel("industrial", player, game);
        String cultural = professionalArcheologistsLabel("cultural", player, game);
        String hazardous = professionalArcheologistsLabel("hazardous", player, game);
        String frontier = professionalArcheologistsLabel("frontier", player, game);
        buttons.add(Buttons.green("olradinPreserveStep2_industrial_prof", industrial));
        buttons.add(Buttons.blue("olradinPreserveStep2_cultural_prof", cultural));
        buttons.add(Buttons.red("olradinPreserveStep2_hazardous_prof", hazardous));
        buttons.add(Buttons.gray("olradinPreserveStep2_frontier_prof", frontier));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.professionalArcheologists.prompt")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(player),
                buttons);
    }

    public static void checkForAssigningPublicDisgrace(Game game, Player player) {
        if (IsPlayerElectedService.isPlayerElected(game, player, "censure")
                || IsPlayerElectedService.isPlayerElected(game, player, "absol_censure")) {
            return;
        }
        if (player.findPlayableActionCard("disgrace").isPresent()) {
            String msg = Msg.of("ac.resolve.publicDisgrace.preAssignOffer")
                    .withPlayer(player, PlayerForm.REPRESENTATION)
                    .build(player);
            List<Button> scButtons = new ArrayList<>();
            for (Integer sc : game.getSCList()) {
                if (sc <= 0) continue; // some older games have a 0 in the list of SCs
                if (!MegagameGroupService.allowsCardInStrategyPhase(game, player, sc)) continue;
                Button button;
                String label = Helper.getSCName(sc, game);
                TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
                if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                    button = Buttons.gray("resolvePreassignment_Public Disgrace_" + sc, label, scEmoji);
                } else {
                    button = Buttons.gray("resolvePreassignment_Public Disgrace_" + sc, sc + " " + label);
                }
                scButtons.add(button);
            }
            scButtons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, scButtons);
        }
    }

    @ButtonHandler("resolveDecoyOperationStep1_")
    public static void resolveDecoyOperationStep1(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH instanceof Planet) {
                buttons.add(Buttons.green(
                        "decoyOperationStep2_" + uH.getName(), Helper.getPlanetRepresentation(uH.getName(), game)));
            }
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.decoyOperation.choosePlanet")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("decoyOperationStep2_")
    public static void resolveDecoyOperationStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        List<Button> buttons = ButtonHelper.getButtonsForMovingGroundForcesToAPlanet(game, planet, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.decoyOperation.moveGroundForces")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("resolveEmergencyRepairs_")
    public static void resolveEmergencyRepairs(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        tile.removeAllUnitDamage(player.getColor());
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.emergencyRepairs.repaired")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                        .build(player));
    }

    @ButtonHandler("resolveTacticalBombardmentStep1")
    public static void resolveTacticalBombardmentStep1(Player player, Game game, ButtonInteractionEvent event) {
        List<Button> buttons = getTacticalBombardmentButtons(game, player);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.tacticalBombardment.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    @ButtonHandler("tacticalBombardmentStep2_")
    public static void resolveTacticalBombardmentStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        int exhaustCount = 0;
        Set<Player> bombarded = new LinkedHashSet<>();
        for (UnitHolder uH : tile.getUnitHolders().values()) {
            if (uH instanceof Planet) {
                for (Player p2 : game.getRealPlayers()) {
                    if (p2 == player) {
                        continue;
                    }
                    if (p2.getPlanets().contains(uH.getName())) {
                        bombarded.add(p2);
                        p2.exhaustPlanet(uH.getName());
                        MessageHelper.sendMessageToChannel(
                                p2.getCorrectChannel(),
                                Msg.of("ac.resolve.tacticalBombardment.yoursExhausted")
                                        .withPlayer(p2, PlayerForm.REPRESENTATION)
                                        .with("system", raw(tile.getRepresentation(Lang.of(game))))
                                        .build(p2));
                        exhaustCount++;
                    }
                }
            }
        }
        bombarded.forEach(p2 -> ActionCardTargets.record(game, "Tactical Bombardment", player, p2));
        ButtonHelper.deleteMessage(event);
        if (game.isFowMode() && exhaustCount == 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.tacticalBombardment.nothing")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .with("system", raw(tile.getRepresentation(Lang.of(game))))
                            .build(player));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.tacticalBombardment.exhausted")
                            .withPlayer(player, PlayerForm.FACTION_EMOJI)
                            .with("system", raw(tile.getRepresentation(Lang.of(game))))
                            .build(player));
        }
    }

    @ButtonHandler("unstableStep2_")
    public static void resolveUnstableStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Unstable Planet", player, p2);
        List<Button> buttons = getUnstableTargetsFor(p2, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("common.choosePlanetExhaust")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
    }

    // Each card's fog targeting rules live in exactly one place, so the candidate list and the
    // resolution check can never drift apart. Package-private so PlanetTargetSpecTest can pin them.

    /** Cripple Defenses may target your own planets, so self-owned ones stay in the list. */
    public static PlanetTargetSpec crippleSpec() {
        return PlanetTargetSpec.of("crippleStep3_" + BlindSelectionService.TBD_FACTION);
    }

    /** Uprising exhausts another player's readied planet, so it needs a controller. */
    public static PlanetTargetSpec uprisingSpec() {
        return PlanetTargetSpec.of("uprisingStep3_" + BlindSelectionService.TBD_FACTION)
                .excludingSelf()
                .requiringController();
    }

    public static PlanetTargetSpec plagueSpec() {
        return PlanetTargetSpec.of("plagueStep3_" + BlindSelectionService.TBD_FACTION)
                .excludingSelf()
                .requiringController();
    }

    public static PlanetTargetSpec reparationsSpec() {
        return PlanetTargetSpec.of("reparationsStep3_" + BlindSelectionService.TBD_FACTION)
                .excludingSelf()
                .requiringController();
    }

    /** Shared by the fog list and by resolution, so a blind-typed target obeys the same rules. */
    public static PlanetTargetSpec unstableSpec(Game game) {
        return PlanetTargetSpec.of("unstableStep3_" + BlindSelectionService.TBD_FACTION)
                .excludingSelf()
                .where(p -> ButtonHelper.getTypeOfPlanet(game, p.getName()).contains("hazardous"));
    }

    public static Optional<PlanetTargetSpec> singlePlanetTargetSpec(Game game, String cardTitle) {
        if (cardTitle == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(
                switch (cardTitle) {
                    case CRIPPLE_DEFENSES -> crippleSpec();
                    case PLAGUE -> plagueSpec();
                    case REPARATIONS -> reparationsSpec();
                    case UNSTABLE_PLANET -> unstableSpec(game);
                    case UPRISING -> uprisingSpec();
                    default -> null;
                });
    }

    private static Optional<String> pingedTargetButtonId(
            Game game, Player player, String cardTitle, PlanetTargetSpec spec) {
        return ActionCardPingButtonHandler.consumePingedPlanet(game, player, cardTitle)
                .map(spec::targetButtonId);
    }

    private static List<Button> getUnstableTargetsFor(Player p2, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : p2.getPlanets()) {
            if (ButtonHelper.getTypeOfPlanet(game, planet).contains("hazardous")) {
                buttons.add(Buttons.gray(
                        "unstableStep3_" + p2.getFaction() + "_" + planet,
                        Helper.getPlanetRepresentation(planet, game)));
            }
        }
        return buttons;
    }

    @ButtonHandler("unstableStep3_")
    public static void resolveUnstableStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, unstableSpec(game))) return;
        // The spec is passed so its hazardous filter runs here too: a blind-typed target never passed
        // through the list at all.
        var target = PlanetTargetService.resolve(game, player, buttonID, unstableSpec(game), null);
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        boolean didExhaust = false;
        if (p2.getReadiedPlanets().contains(planet)) {
            p2.exhaustPlanet(planet);
            didExhaust = true;
        }
        UnitHolder uH = target.unitHolder();
        int amountToKill = uH.getUnitCount(UnitType.Infantry, p2.getColor());
        if (amountToKill > 3) {
            amountToKill = 3;
        }
        if (amountToKill > 0) {
            if (p2.hasAbility("data_recovery")) {
                ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
            }
        }
        DestroyUnitService.destroyUnit(
                event,
                game.getTileFromPlanet(planet),
                game,
                Units.getUnitKey(UnitType.Infantry, p2.getColor()),
                amountToKill,
                uH,
                false);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.unstablePlanet.actor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("count", raw(amountToKill))
                        .build(player),
                p2,
                Msg.of("ac.resolve.unstablePlanet.target")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("count", raw(amountToKill))
                        .build(p2),
                Msg.of("ac.resolve.unstablePlanet.public")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("exhausted", Arg.yesNo(didExhaust))
                        .with("count", Arg.count(amountToKill))
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .build(player));
    }

    @ButtonHandler("seizeArtifactStep3_")
    public static void resolveSeizeArtifactStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String fragID = buttonID.split("_")[2];
        if (p2 == null || !p2.getFragments().contains(fragID)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.fragment.unavailable").build(player));
            ButtonHelper.deleteMessage(event);
            return;
        }
        ButtonHelper.deleteMessage(event);
        p2.removeFragment(fragID);
        player.addFragment(fragID);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.seizeArtifact.gainedActor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("fragment", raw(fragID))
                        .build(player),
                p2,
                Msg.of("ac.resolve.seizeArtifact.seizedTarget")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("fragment", raw(fragID))
                        .build(p2),
                Msg.of("ac.resolve.seizeArtifact.swipedPublic")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("fragment", raw(fragID))
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .build(player));
    }

    @ButtonHandler("uprisingStep3_")
    public static void resolveUprisingStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, uprisingSpec())) return;
        // Readied and not-a-home-system were previously enforced only by which buttons got built, so nothing
        // checked them once a target could be typed blind. Both are hidden state, so they fizzle here rather
        // than being filtered out of the list.
        // ^ This fizzle was improperly done for Triad. Removing it.

        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String planet = buttonID.split("_")[2];
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        p2.exhaustPlanet(planet);
        int resValue = Helper.getPlanetResources(planet, game);
        int oldTg = player.getTg();
        player.setTg(oldTg + resValue);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("ac.resolve.uprising.gainedTradeGoods")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("count", Arg.count(resValue))
                        .with("old", raw(oldTg))
                        .with("new", raw(player.getTg()))
                        .build(player));
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, resValue);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.uprising.exhaustedActor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .build(player),
                p2,
                Msg.of("ac.resolve.uprising.exhaustedTarget")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .build(p2),
                Msg.of("ac.resolve.uprising.public")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .build(player));
    }

    @ButtonHandler("plagueStep3_")
    public static void resolvePlagueStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, plagueSpec())) return;
        var target = PlanetTargetService.resolve(game, player, buttonID, plagueSpec(), null);
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        UnitHolder uH = target.unitHolder();
        int amount = uH.getUnitCount(UnitType.Infantry, p2.getColor());
        int hits = 0;
        UnitKey key = Units.getUnitKey(UnitType.Infantry, p2.getColor());
        if (amount > 0) {
            String msg;
            if (game.isTwilightsFallMode()) {
                hits = (amount + 1) / 2;
                msg = Msg.of("ac.resolve.plague.killed")
                        .with("count", raw(hits))
                        .build(p2);
            } else {
                StringBuilder dice = new StringBuilder();
                boolean nice = (amount == 2);
                for (int x = 0; x < amount; x++) {
                    Die d1 = new Die(6);
                    dice.append(d1.getRedDieIfSuccessOrGrayDieIfFailure());
                    if (d1.isSuccess()) {
                        hits++;
                    }
                    if (x == 0) nice &= (d1.getResult() == 6);
                    if (x == 1) nice &= (d1.getResult() == 9);
                }
                msg = Msg.of("ac.resolve.plague.rolled")
                                .with("unit", raw(UnitEmojis.infantry))
                                .with("dice", raw(dice))
                                .with("nice", Arg.yesNo(nice))
                                .build(p2)
                        + CombatMessageHelper.displayHitResults(hits).stripTrailing();
            }
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
            if (hits > 0 && p2.hasAbility("data_recovery")) {
                ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
            }
        }
        String severity = "none";
        if (amount >= 5) {
            if (hits == 0) {
                severity = "inconsequential";
            } else if (hits == amount) {
                severity = "catastrophic";
            } else if (hits <= amount / 3) {
                severity = "minor";
            } else if (hits >= 2 * (amount + 1) / 3) {
                severity = "major";
            } else if (hits * 2 == amount) {
                severity = "typical";
            }
        }
        // See resolveCrippleStep3: a zero-effect hit must be indistinguishable from an illegal target.
        String plagueActorMessage = game.isFowMode() && amount == 0
                ? player.getRepresentationUnfogged() + ", " + PlanetTargetService.fizzleMessage(game)
                : Msg.of("ac.resolve.plague.actor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("count", Arg.count(hits))
                        .build(player);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                plagueActorMessage,
                p2,
                plagueSuffered(p2, p2, game, planetRep, severity, hits),
                Msg.of("ac.resolve.plague.public")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("planet", raw(planetRep))
                                .build(player)
                        + "\n"
                        + plagueSuffered(p2, player, game, planetRep, severity, hits));
        DestroyUnitService.destroyUnit(event, game.getTileFromPlanet(planet), game, key, hits, uH, false);
    }

    /**
     * Picks whose fighters the storm actually hits. Deliberately never the acting player, and deliberately
     * not "first player with ships here" - that was the old behaviour and could select the wrong victim, or
     * the actor themselves. When several players qualify we do not ask the actor to choose, since being
     * offered a choice would itself reveal that two players have fighters in the system.
     */
    private static Player micrometeoroidVictim(Game game, Player actor, Tile tile) {
        UnitHolder space = tile.getUnitHolders().get(Constants.SPACE);
        if (space == null) return null;
        Player best = null;
        int bestCount = 0;
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == actor || p2.getColor() == null) continue;
            int count = space.getUnitCount(UnitType.Fighter, p2.getColor());
            if (count > bestCount) {
                bestCount = count;
                best = p2;
            }
        }
        return best;
    }

    @ButtonHandler("micrometeoroidStormStep3_")
    public static void resolveMicrometeoroidStormStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String tilePos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(tilePos);
        if (tile == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        String factionSegment = buttonID.split("_")[1];
        Player p2 = BlindSelectionService.TBD_FACTION.equals(factionSegment)
                ? micrometeoroidVictim(game, player, tile)
                : game.getPlayerFromColorOrFaction(factionSegment);
        if (p2 == null || p2.getColor() == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        ButtonHelper.deleteMessage(event);
        UnitHolder uH = tile.getUnitHolders().get(Constants.SPACE);
        if (uH == null) {
            PlanetTargetService.fizzle(player);
            return;
        }
        int amount = uH.getUnitCount(UnitType.Fighter, p2.getColor());
        int hits = 0;
        if (amount > 0) {
            List<String> results = new ArrayList<>();
            int threshold = 6;
            for (int x = 0; x < amount; x++) {
                Die d1 = new Die(threshold);
                results.add(String.valueOf(d1.getResult()));
                if (d1.isSuccess()) {
                    hits++;
                }
            }
            String msg = Msg.of("ac.resolve.micrometeoroidStorm.rolled")
                            .with("unit", raw(UnitEmojis.fighter))
                            .with("dice", raw(String.join(", ", results)))
                            .build(p2)
                    + CombatMessageHelper.displayHitResults(hits).stripTrailing();
            UnitKey key = Units.getUnitKey(UnitType.Fighter, p2.getColor());
            var unitParsed = new ParsedUnit(key, hits, Constants.SPACE);
            RemoveUnitService.removeUnit(event, tile, game, unitParsed);
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);

            if (ButtonHelper.doesPlayerHaveFSHere("cabal_flagship", p2, tile)
                    || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_1", p2, tile)
                    || ButtonHelper.doesPlayerHaveFSHere("sigma_vuilraith_flagship_2", p2, tile)) {
                ButtonHelperFactionSpecific.cabalEatsUnit(p2, game, p2, hits, "fighter", event);
            }
        }
        // Zero hits draws from the same pool as a fizzle, so "no fighters here" and "no victim at all" read
        // identically to the actor.
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                game.isFowMode() && hits == 0
                        ? player.getRepresentationUnfogged() + ", " + PlanetTargetService.fizzleMessage(game)
                        : Msg.of("ac.resolve.micrometeoroidStorm.actor")
                                .withPlayer(player, PlayerForm.UNFOGGED)
                                .with("system", raw(tile.getRepresentationForButtons(game, player)))
                                .with("count", Arg.count(hits))
                                .build(player));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("ac.resolve.micrometeoroidStorm.target")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("fighters", Arg.count(amount))
                        .with("system", raw(tile.getRepresentationForButtons(game, player)))
                        .with("count", Arg.count(hits))
                        .build(p2));
    }

    @ButtonHandler("crippleStep3_")
    public static void resolveCrippleStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, crippleSpec())) return;
        var target = PlanetTargetService.resolve(game, player, buttonID, crippleSpec(), null);
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        UnitHolder uH = target.unitHolder();

        int amount = uH.getUnitCount(UnitType.Pds, p2.getColor());
        if (amount > 0) {
            UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit("pds"), p2.getColor());
            var unit = new ParsedUnit(key, amount, planet);
            RemoveUnitService.removeUnit(event, game.getTileFromPlanet(planet), game, unit);
            if (p2.hasAbility("data_recovery")) {
                ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
            }
        }
        for (Player p3 : game.getRealPlayers()) {
            int amount2 = uH.getUnitCount(UnitType.Pds, p3.getColor());
            if (amount2 > 0) {
                UnitKey key = Mapper.getUnitKey(AliasHandler.resolveUnit("pds"), p3.getColor());
                var unit = new ParsedUnit(key, amount2, planet);
                RemoveUnitService.removeUnit(event, game.getTileFromPlanet(planet), game, unit);
                if (p3.hasAbility("data_recovery")) {
                    ButtonHelperAbilities.dataRecovery(p3, game, event, "dataRecovery_" + player.getColor());
                }
                amount += amount2;
            }
        }
        // In fog, a legal target that happened to hold no PDS must read exactly like a target that was never
        // legal at all - otherwise the actor learns "that planet is real and owned" for free. The victim is
        // still told, since they can legitimately see their own planet being hit.
        String actorMessage = game.isFowMode() && amount == 0
                ? player.getRepresentationUnfogged() + ", " + PlanetTargetService.fizzleMessage(game)
                : Msg.of("ac.resolve.cripple.actor")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("count", Arg.count(amount))
                        .build(player);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                actorMessage,
                p2,
                Msg.of("ac.resolve.cripple.target")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("count", Arg.count(amount))
                        .build(p2),
                Msg.of("ac.resolve.cripple.public")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .with("target", raw(p2.getRepresentationUnfogged()))
                        .with("count", Arg.count(amount))
                        .build(player));
    }

    @ButtonHandler("infiltrateStep3_")
    public static void resolveInfiltrateStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        var target = PlanetTargetService.resolve(game, player, buttonID, null);
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        ActionCardTargets.record(game, "Infiltrate", player, target.owner());
        ButtonHelperModifyUnits.infiltratePlanet(player, game, target.unitHolder(), event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("reparationsStep3_")
    public static void resolveReparationsStep3(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, reparationsSpec())) return;
        var target = PlanetTargetService.resolve(
                game,
                player,
                buttonID,
                reparationsSpec(),
                t -> t.owner().getReadiedPlanets().contains(t.planetId()));
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        ActionCardTargets.record(game, "Reparations", player, p2);
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        p2.exhaustPlanet(planet);
        FoWHelper.notifyActorAndAffectedElsePublic(
                game,
                player,
                Msg.of("ac.resolve.reparations.exhausted")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .build(player),
                p2,
                Msg.of("ac.resolve.uprising.exhaustedTarget")
                        .withPlayer(p2, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .build(p2),
                Msg.of("ac.resolve.reparations.exhausted")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("planet", raw(planetRep))
                        .build(player));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveResearch")
    public static void resolveResearch(Game game, Player player, ButtonInteractionEvent event) {
        if (!player.hasAbility("propagation")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.research.researchTech")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player),
                    List.of(Buttons.getATech(Lang.of(game))));
        } else {
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            buttons.add(Buttons.red(
                    player.factionButtonChecker() + "nekroTechExhaust",
                    Msg.of("common.exhaustPlanets.button").build(player)));
            String message2 = propagationInstead(player, game);
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("focusedResearch")
    public static void focusedResearch(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        if (player.getTg() < 4 && (!player.hasUnexhaustedLeader("keleresagent") || player.getCommodities() < 1)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.focusedResearch.cannotAfford")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(player));
            return;
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.focusedResearch.spent")
                            .with("player", raw(player.getRepresentation(false, false)))
                            .with("change", raw(player.gainTG(-4)))
                            .build(player));
        }
        if (!player.hasAbility("propagation")) {
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("common.intrigue.technology")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player),
                    List.of(Buttons.getATech(Lang.of(game))));
        } else {
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = propagationInstead(player, game);
            MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons);
            game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("repealLaw_")
    public static void repealLaw(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String numID = buttonID.split("_")[1];
        String name = "";
        for (String law : game.getLaws().keySet()) {
            if (numID.equalsIgnoreCase("" + game.getLaws().get(law))) {
                name = law;
            }
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.repealLaw.repealed")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("law", raw(Mapper.getAgendaTitleNoCap(name)))
                        .build(player));
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(),
                    Msg.of("ac.resolve.repealLaw.wasRepealed")
                            .with("law", raw(Mapper.getAgendaTitleNoCap(name)))
                            .build(Lang.of(game)));
        }
        game.removeLaw(name);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("getPlagiarizeButtons")
    public static void getPlagiarizeButtons(ButtonInteractionEvent event, Player player, Game game) {
        game.setComponentAction(true);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Msg.of("ac.resolve.plagiarize.chooseTech").build(player),
                getPlagiarizeButtons(game, player));
        List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "inf");
        Button doneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
        buttons.add(doneExhausting);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(), Msg.of("ac.resolve.plagiarize.pay").build(player), buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getPlagiarizeButtons(Game game, Player player) {
        List<String> techToGain = new ArrayList<>();
        for (Player p2 : player.getAbilityNeighbours()) {
            techToGain = ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(player, p2, techToGain, game);
        }
        List<Button> techs = new ArrayList<>();
        for (String tech : techToGain) {
            if (Mapper.getTech(AliasHandler.resolveTech(tech))
                    .getFaction()
                    .orElse("")
                    .isEmpty()) {
                if (Mapper.getTech(tech).isUnitUpgrade()) {
                    boolean hasSpecialUpgrade = false;
                    for (String factionTech : player.getNotResearchedFactionTechs()) {
                        TechnologyModel fTech = Mapper.getTech(factionTech);
                        if (fTech != null
                                && !fTech.getAlias()
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                                && fTech.isUnitUpgrade()
                                && fTech.getBaseUpgrade()
                                        .orElse("bleh")
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                            hasSpecialUpgrade = true;
                        }
                    }
                    for (String factionTech : player.getTechs()) {
                        TechnologyModel fTech = Mapper.getTech(factionTech);
                        if (fTech != null
                                && !fTech.getAlias()
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                                && fTech.isUnitUpgrade()
                                && fTech.getBaseUpgrade()
                                        .orElse("bleh")
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                            hasSpecialUpgrade = true;
                        }
                    }
                    if (!hasSpecialUpgrade) {
                        techs.add(Buttons.green(
                                "getTech_" + Mapper.getTech(tech).getAlias() + "__noPay",
                                Mapper.getTech(tech).localizedName(Lang.of(game))));
                    }
                } else {
                    techs.add(Buttons.green(
                            "getTech_" + Mapper.getTech(tech).getAlias() + "__noPay",
                            Mapper.getTech(tech).localizedName(Lang.of(game))));
                }
            }
        }
        return techs;
    }

    public static List<Button> getExtractButtons(Game game, Player player, Player p2) {
        List<String> techToGain = new ArrayList<>();
        techToGain = ButtonHelperAbilities.getPossibleTechForNekroToGainFromPlayer(player, p2, techToGain, game);
        List<Button> techs = new ArrayList<>();
        for (String tech : techToGain) {
            if (Mapper.getTech(AliasHandler.resolveTech(tech))
                    .getFaction()
                    .orElse("")
                    .isEmpty()) {
                if (Mapper.getTech(tech).isUnitUpgrade()) {
                    boolean hasSpecialUpgrade = false;
                    for (String factionTech : player.getNotResearchedFactionTechs()) {
                        TechnologyModel fTech = Mapper.getTech(factionTech);
                        if (fTech != null
                                && !fTech.getAlias()
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())
                                && fTech.isUnitUpgrade()
                                && fTech.getBaseUpgrade()
                                        .orElse("bleh")
                                        .equalsIgnoreCase(Mapper.getTech(tech).getAlias())) {
                            hasSpecialUpgrade = true;
                        }
                    }
                    if (!hasSpecialUpgrade) {
                        techs.add(Buttons.green(
                                "getTech_" + Mapper.getTech(tech).getAlias() + "__noPay",
                                Mapper.getTech(tech).localizedName(Lang.of(game))));
                    }
                } else {
                    techs.add(Buttons.green(
                            "getTech_" + Mapper.getTech(tech).getAlias() + "__noPay",
                            Mapper.getTech(tech).localizedName(Lang.of(game))));
                }
            }
        }
        return techs;
    }

    private static List<Button> getGhostShipButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (FoWHelper.doesTileHaveWHs(game, tile.getPosition())) {
                boolean hasOtherShip = false;
                for (Player p2 : game.getRealPlayersNNeutral()) {
                    if (p2 == player) {
                        continue;
                    }
                    if (FoWHelper.playerHasActualShipsInSystem(p2, tile)) {
                        hasOtherShip = true;
                    }
                }
                if (!hasOtherShip) {
                    buttons.add(Buttons.green(
                            "ghostShipStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                }
            }
        }
        BlindSelectionService.filterForBlindPositionSelection(game, player, buttons, "ghostShipStep2");
        return buttons;
    }

    private static List<Button> getTacticalBombardmentButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesOfUnitsWithBombard(player, game)) {
            buttons.add(Buttons.green(
                    "tacticalBombardmentStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        return buttons;
    }

    private static List<Button> getProbeButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Adjacency adjacency = Adjacency.of(game, player).forEffects();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getUnitHolders().get("space").getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER))) {
                boolean hasShips = false;
                for (String tile2pos : adjacency.into(tile.getPosition())) {
                    if (FoWHelper.playerHasShipsInSystem(player, game.getTileByPosition(tile2pos))) {
                        hasShips = true;
                    }
                }
                if (FoWHelper.playerHasShipsInSystem(player, tile)) {
                    hasShips = true;
                }
                if (hasShips) {
                    buttons.add(Buttons.green(
                            "probeStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                }
            }
        }
        return buttons;
    }

    /**
     * The raw candidate list, with no fog filtering and no Blind Target button. Use this for availability
     * checks: the filtered version always appends Blind Target, so it is never empty in fog and would report
     * an action as available when there is nothing on the map to target.
     */
    private static List<Button> getFrontierTokenButtonsRaw(
            Game game, Player player, boolean requireNoOtherPlayersShips) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getUnitHolders().get("space").getTokenList().contains(Mapper.getTokenID(Constants.FRONTIER))) {
                if (!requireNoOtherPlayersShips || !FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                    buttons.add(Buttons.green(
                            "probeStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                }
            }
        }
        return buttons;
    }

    private static List<Button> getFrontierTokenButtons(Game game, Player player, boolean requireNoOtherPlayersShips) {
        List<Button> buttons = getFrontierTokenButtonsRaw(game, player, requireNoOtherPlayersShips);
        BlindSelectionService.filterForBlindPositionSelection(game, player, buttons, "probeStep2");
        return buttons;
    }

    /** Availability check only - does not touch stored state and does not add a Blind Target button. */
    public static boolean hasCircletTargets(Game game, Player player) {
        return !getFrontierTokenButtonsRaw(game, player, true).isEmpty();
    }

    /** Availability check only - see {@link #hasCircletTargets}. */
    public static boolean hasFrontierTokenTargets(Game game, Player player) {
        return !getFrontierTokenButtonsRaw(game, player, false).isEmpty();
    }

    public static List<Button> getCircletButtons(Game game, Player player) {
        return getFrontierTokenButtons(game, player, true);
    }

    public static List<Button> getFrontierTokenButtons(Game game, Player player) {
        return getFrontierTokenButtons(game, player, false);
    }

    @ButtonHandler("resolveReverse_")
    public static void resolveReverse(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String acName = buttonID.replace("resolveReverse_", "");
        List<String> acStrings = new ArrayList<>(game.getDiscardActionCards().keySet());
        boolean hideUnplayed = ActionCardHelper.hidesUnplayedDiscards(game, player);
        for (String acStringID : acStrings) {
            if (ActionCardButtonRefs.namesSameCardAs(acName, acStringID)
                    && ActionCardHelper.isDiscardVisible(game, hideUnplayed, acStringID)) {
                boolean picked = game.pickActionCard(
                        player.getUserID(), game.getDiscardActionCards().get(acStringID));
                if (!picked) {
                    MessageHelper.sendMessageToChannel(
                            event.getChannel(),
                            Msg.of("ac.errors.noSuchIdRetry").build(player));
                    return;
                }
                String sb = Msg.of("ac.resolve.reverse.picked")
                        .with("game", raw(game.getName()))
                        .with("user", raw(player.getUserName()))
                        .with("card", raw(Mapper.getActionCard(acStringID).getRepresentation(game)))
                        .build(player);
                MessageHelper.sendMessageToChannel(event.getChannel(), sb);

                ActionCardHelper.sendActionCardInfo(game, player);
                break;
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveTwin_")
    public static void resolveTwinning(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String acName = buttonID.replace("resolveTwin_", "");
        List<String> acStrings =
                new ArrayList<>(Mapper.getDeck(game.getAcDeckID()).getCardIDs());
        for (String acStringID : acStrings) {
            if (ActionCardButtonRefs.namesSameCardAs(acName, acStringID)) {
                ActionCardHelper.resolveActionCard(event, game, player, acStringID, -99, player.getCorrectChannel());
                break;
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("economicInitiative")
    public static void economicInitiative(Player player, Game game, ButtonInteractionEvent event) {
        StringBuilder message = new StringBuilder();
        List<String> exhaustedPlanets = new ArrayList<>(player.getExhaustedPlanets());
        for (String planet : exhaustedPlanets) {
            if (ButtonHelper.getTypeOfPlanet(game, planet).contains("cultural")) {
                player.refreshPlanet(planet);
                message.append("\n> ")
                        .append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game));
            }
        }
        if (!"".equalsIgnoreCase(player.getAllianceMembers())) {
            for (Player player2 : game.getRealPlayers()) {
                if (player.getAllianceMembers().contains(player2.getFaction())) {
                    exhaustedPlanets = new ArrayList<>(player2.getExhaustedPlanets());
                    for (String planet : exhaustedPlanets) {
                        if (ButtonHelper.getTypeOfPlanet(game, planet).contains("cultural")) {
                            player2.refreshPlanet(planet);
                            message.append("\n> ")
                                    .append(Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game));
                        }
                    }
                }
            }
        }
        if (message.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.resolve.economicInitiative.none")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("ac.resolve.economicInitiative.readied")
                                    .withPlayer(player, PlayerForm.UNFOGGED)
                                    .build(player)
                            + message);
        }
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("industrialInitiative")
    public static void industrialInitiative(Player player, Game game, ButtonInteractionEvent event) {
        int oldTg = player.getTg();
        int count = ButtonHelper.getNumberOfXTypePlanets(player, game, "industrial", true);
        player.setTg(oldTg + count);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("ac.resolve.uprising.gainedTradeGoods")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("count", Arg.count(count))
                        .with("old", raw(oldTg))
                        .with("new", raw(player.getTg()))
                        .build(player));
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, count);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("miningInitiative")
    public static void miningInitiative(Player player, Game game, ButtonInteractionEvent event) {
        int oldTg = player.getTg();
        int count = 0;
        String bestPlanet = "";
        boolean tied = false;
        for (String planet : player.getPlanetsAllianceMode()) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null && p.getResources() > count && !"triad".equalsIgnoreCase(p.getName())) {
                count = p.getResources();
                bestPlanet = planet;
                tied = false;
            } else if (p != null && p.getResources() == count) {
                tied = true;
            }
        }
        player.setTg(oldTg + count);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("ac.resolve.miningInitiative.gained")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI)
                        .with("count", Arg.count(count))
                        .with("old", raw(oldTg))
                        .with("new", raw(player.getTg()))
                        .with("planet", raw(bestPlanet))
                        .with("tied", Arg.yesNo(tied))
                        .build(player));
        ButtonHelperAbilities.pillageCheck(player, game);
        ButtonHelperAgents.resolveArtunoCheck(player, count);
        ButtonHelper.deleteMessage(event);
    }

    public static int getAllCommsInHS(Player player, Game game) {
        int count = 0;

        for (String planet : player.getPlanets()) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null) {
                if (game.getTileFromPlanet(planet) == player.getHomeSystemTile()) {
                    count += game.changeCommsOnPlanet(0, planet);
                }
            }
        }
        return count;
    }

    public static void decrease10CommsinHS(Player player, Game game) {
        int count = 10;

        for (String planet : player.getPlanets()) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null) {
                if (game.getTileFromPlanet(planet) == player.getHomeSystemTile() && count > 0) {
                    int amount = game.changeCommsOnPlanet(0, planet);
                    game.changeCommsOnPlanet(-Math.min(amount, count), planet);
                    count -= Math.min(amount, count);
                }
            }
        }
    }

    public static String getBestResPlanetInHomeSystem(Player player, Game game) {
        String planetName = "";
        int count = 0;
        for (String planet : player.getPlanets()) {
            Planet p = game.getPlanetsInfo().get(planet);
            if (p != null && p.getResources() > count) {
                if (game.getTileFromPlanet(planet) == player.getHomeSystemTile()) {
                    count = p.getResources();
                    planetName = planet;
                }
            }
        }
        return planetName;
    }

    public static void sendExplorationRiderButtons(
            Player player, Game game, int remainingExplores, Set<String> selectedPlanets) {
        List<Button> buttons = getExplorationRiderButtons(player, game, remainingExplores, selectedPlanets);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.explorationRider.noPlanets")
                            .withPlayer(player, PlayerForm.REPRESENTATION)
                            .build(player));
            return;
        }

        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        String which = selectedPlanets.isEmpty() ? "first" : remainingExplores == 1 ? "last" : "another";
        String message = Msg.of("ac.resolve.explorationRider.choose")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("which", which)
                .build(player);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    private static List<Button> getExplorationRiderButtons(
            Player player, Game game, int remainingExplores, Set<String> selectedPlanets) {
        List<Button> buttons = new ArrayList<>();
        List<String> planets = new ArrayList<>(player.getPlanets());
        Collections.sort(planets);
        String selectedPlanetsValue = encodeExplorationRiderPlanets(selectedPlanets);
        for (String planetId : planets) {
            Planet planet = game.getPlanetsInfo().get(planetId);
            if (planet == null || !isExplorationRiderEligiblePlanet(player, game, planetId, selectedPlanets)) {
                continue;
            }
            buttons.addAll(
                    getExplorationRiderPlanetButtons(player, game, remainingExplores, selectedPlanetsValue, planet));
        }
        return buttons;
    }

    private static List<Button> getExplorationRiderPlanetButtons(
            Player player, Game game, int remainingExplores, String selectedPlanetsValue, Planet planet) {
        String planetId = planet.getName();
        String planetRepresentation = Helper.getPlanetRepresentation(planetId, game);
        List<Button> buttons = new ArrayList<>();
        Set<String> explorationTraits = new HashSet<>(planet.getPlanetTypes());
        for (String trait : explorationTraits.stream()
                .filter(trait -> List.of("industrial", "hazardous").contains(trait))
                .sorted()
                .toList()) {
            String buttonId = "resolveExplorationRiderStep2_" + remainingExplores + "_" + selectedPlanetsValue + "_"
                    + planetId + "_" + trait;
            String buttonLabel = Msg.of("ac.resolve.explorationRider.explore.button")
                    .with("planet", raw(planetRepresentation))
                    .with("trait", explorationTraits.size() > 1 ? trait : "none")
                    .build(player);
            buttons.add(getExplorationRiderButton(buttonId, buttonLabel, trait));
            if (player.hasReadyBreakthrough("kolleccbt")
                    && !game.getExploreDiscard(trait).isEmpty()) {
                String breakthroughButtonId = "resolveExplorationRiderStep2_" + remainingExplores + "_"
                        + selectedPlanetsValue + "_" + planetId + "_" + trait + "kolleccbt";
                String breakthroughLabel = Msg.of("ac.resolve.explorationRider.exploreBreakthrough.button")
                        .with("trait", trait)
                        .with("planet", raw(planetRepresentation))
                        .build(player);
                buttons.add(Buttons.gray(breakthroughButtonId, breakthroughLabel, ExploreEmojis.getTraitEmoji(trait)));
            }
        }
        return buttons;
    }

    private static Button getExplorationRiderButton(String buttonId, String buttonLabel, String trait) {
        return switch (trait) {
            case "industrial" -> Buttons.green(buttonId, buttonLabel, ExploreEmojis.Industrial);
            case "hazardous" -> Buttons.red(buttonId, buttonLabel, ExploreEmojis.Hazardous);
            default -> Buttons.gray(buttonId, buttonLabel, ExploreEmojis.getTraitEmoji(trait));
        };
    }

    public static boolean isExplorationRiderEligiblePlanet(
            Player player, Game game, String planetId, Set<String> selectedPlanets) {
        if (selectedPlanets.contains(planetId) || !player.getPlanets().contains(planetId)) {
            return false;
        }
        Planet planet = game.getPlanetsInfo().get(planetId);
        if (planet == null) {
            return false;
        }
        String originalPlanetType = planet.getOriginalPlanetType();
        return "industrial".equalsIgnoreCase(originalPlanetType) || "hazardous".equalsIgnoreCase(originalPlanetType);
    }

    private static String encodeExplorationRiderPlanets(Set<String> selectedPlanets) {
        if (selectedPlanets.isEmpty()) {
            return "";
        }
        List<String> planets = new ArrayList<>(selectedPlanets);
        Collections.sort(planets);
        return String.join(",", planets);
    }

    public static Set<String> decodeExplorationRiderPlanets(String selectedPlanets) {
        if (selectedPlanets.isBlank()) {
            return new HashSet<>();
        }
        return new HashSet<>(List.of(selectedPlanets.split(",")));
    }

    private static String propagationInstead(Player player, Game game) {
        return Msg.of("common.wouldResearchTechnologyButPropagationInstead")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("tokens", raw(player.getCCRepresentation()))
                .build(player);
    }

    private static String plagueSuffered(
            Player target, Player reader, Game game, String planet, String severity, int hits) {
        return Msg.of("ac.resolve.plague.target")
                .withPlayer(target, PlayerForm.UNFOGGED)
                .with("planet", raw(planet))
                .with("severity", severity)
                .with("count", raw(hits))
                .build(reader);
    }

    private static String professionalArcheologistsLabel(String type, Player player, Game game) {
        return Msg.of("ac.resolve.professionalArcheologists.explore.button")
                .with("type", type)
                .build(player);
    }

    private static void offerPrePlay(Game game, Player player, String card, String window, String buttonId) {
        String msg = Msg.of("ac.resolve.prePlay.offer")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("card", raw(card))
                .with("window", window)
                .build(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                buttonId,
                Msg.of("ac.resolve.prePlay.button").with("card", raw(card)).build(player)));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    private static String seizeFragmentLabel(String fragment, Player player, Game game) {
        String type = fragmentType(fragment);
        return Msg.of("ac.resolve.seizeArtifact.seize.button")
                .with("type", type)
                .with("fragment", raw(fragment))
                .build(player);
    }

    private static String fragmentType(String fragment) {
        if (fragment.contains("crf")) return "cultural";
        if (fragment.contains("irf")) return "industrial";
        if (fragment.contains("hrf")) return "hazardous";
        return "unknown";
    }

    private static String courageousRollingFor(Player player, Game game, String type) {
        return Msg.of("ac.resolve.courageous.rollingFor")
                        .withPlayer(player, PlayerForm.FACTION_EMOJI_OR_COLOR)
                        .with("type", raw(type))
                        .build(player)
                + "\n";
    }

    private static String counterstroke(Player player, Game game, String position) {
        return Msg.of("ac.resolve.counterstroke.removed")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("tile", raw(position))
                .build(player);
    }

    private static String scuttleTradeGoods(Player player, Game game, int gained) {
        return Msg.of("ac.resolve.scuttle.tradeGoodsIncreased")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("count", raw(gained))
                .with("old", raw(player.getTg()))
                .with("new", raw(player.getTg() + gained))
                .build(player);
    }

    private static Arg.Value raw(Object value) {
        return Arg.raw(String.valueOf(value));
    }
}
