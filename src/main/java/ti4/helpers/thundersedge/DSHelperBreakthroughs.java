package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAgents;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.model.UnitModel;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

public final class DSHelperBreakthroughs {
    // @ButtonHandler("componentActionRes_")

    public static void dihmohnBTExhaust(Game game, Player p1) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        AddTokenCommand.addToken(null, tile, Constants.FRONTIER, game);
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.dSHelperBreakthroughs.addedFrontierToken")
                                        .with("tile", String.valueOf(tile.getRepresentationForButtons())),
                                Lang.of(game),
                                game));
    }

    public static void cheiranBTExhaust(Game game, Player p1) {
        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.dSHelperBreakthroughs.system").with("player", p1.getRepresentation()),
                        Lang.of(game),
                        game);
        String factionChecker = "FFCC_" + p1.getFaction() + "_";
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasShipsInSystem(p1, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                Button validTile = Buttons.green(
                        factionChecker + "cheiranBTIn_" + tileEntry.getKey(),
                        tile.getRepresentationForButtons(game, p1));
                buttons.add(validTile);
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCorrectChannel(), p1.getRepresentationUnfogged() + message, buttons);
    }

    @ButtonHandler("useVaylerianBT_")
    public static void useVaylerianBT(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.move")
                                        .with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
        ButtonHelperAgents.moveShipToAdjacentSystemStep2(game, player, event, buttonID + "_hero");
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                event,
                Texts.getBean().render(Msg.of("common.game.discardAction"), Lang.of(game), game),
                ActionCardHelper.getDiscardActionCardButtons(player, false));
    }

    @ButtonHandler("cheiranBTIn_")
    public static void cheiranBTIn(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.substring(buttonID.indexOf('_') + 1);
        Tile tile = game.getTileByPosition(pos);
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
                    String buttonID2 =
                            factionChecker + "cheiranBTOn_" + tile.getPosition() + "_" + unitName + "damaged";
                    Button validTile2 = Buttons.red(buttonID2, "Remove A Damaged " + prettyName, unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
                totalUnits -= damagedUnits;
                for (int x = 1; x < totalUnits + 1 && x < 2; x++) {
                    Button validTile2 = Buttons.red(
                            factionChecker + "cheiranBTOn_" + tile.getPosition() + "_" + unitName,
                            "Remove " + x + " " + prettyName,
                            unitKey.unitEmoji());
                    buttons.add(validTile2);
                }
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.replace")
                                        .with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("cheiranBTOn_")
    public static void cheiranBTOn(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String pos = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        boolean damaged = false;
        if (unit.contains("damaged")) {
            unit = unit.replace("damaged", "");
            damaged = true;
        }
        UnitKey unitKey = Mapper.getUnitKey(AliasHandler.resolveUnit(unit), player.getColor());
        var parsedUnit = new ParsedUnit(unitKey);
        RemoveUnitService.removeUnit(event, tile, game, parsedUnit, damaged);
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.action.dSHelperBreakthroughs.removed")
                                .with(
                                        "actor",
                                        damaged
                                                ? Texts.getBean()
                                                        .render(
                                                                Msg.of("common.action.dSHelperBreakthroughs.damage"),
                                                                Lang.of(game),
                                                                game)
                                                : "")
                                .with("value", unitKey.unitEmoji())
                                .with("recipient", player.getFactionEmoji()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        List<Button> buttons =
                Helper.getPlaceUnitButtons(event, player, game, game.getTileByPosition(pos), "solBtBuild", "place");
        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.dSHelperBreakthroughs.place").with("player", player.getRepresentation()),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("lizhoBtStep1")
    public static void lizhoBtStep1(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = new ArrayList<>();
        String planetName = buttonID.split("_")[1];
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder uH : tile.getUnitHolders().values()) {
                if (uH.getName().equalsIgnoreCase(planetName)) {
                    continue;
                }
                if (uH.getUnitCount(UnitType.Infantry, player.getColor()) > 0) {
                    if (uH instanceof Planet) {
                        buttons.add(Buttons.green(
                                "mercerMove_" + planetName + "_" + tile.getPosition() + "_" + uH.getName()
                                        + "_infantry_lizhobt",
                                "Move Infantry From " + Helper.getPlanetRepresentation(uH.getName(), game) + " to "
                                        + Helper.getPlanetRepresentation(planetName, game)));
                    } else {

                        buttons.add(Buttons.green(
                                "mercerMove_" + planetName + "_" + tile.getPosition() + "_" + uH.getName()
                                        + "_infantry_lizhobt",
                                "Move Infantry From Space of " + tile.getPosition() + " To "
                                        + Helper.getPlanetRepresentation(planetName, game)));
                    }
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.dSHelperBreakthroughs.chooseInfantryMoveIntoCoexistence"),
                                Lang.of(game),
                                game),
                buttons);
    }

    @ButtonHandler("readyBT")
    public static void readyBT(Game game, Player p1, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteTheOneButton(event);
        String btID = buttonID.split("_")[1];
        BreakthroughModel btModel = Mapper.getBreakthrough(btID);
        p1.getBreakthroughExhausted().put(btID, false);
        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.abilityReady.ready")
                                .with("player", p1.getRepresentation())
                                .with("name", btModel.localizedName(Lang.of(game))),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithEmbed(p1.getCorrectChannel(), message, btModel.getRepresentationEmbed());
        if ("dihmohnbt".equalsIgnoreCase(btID)) {
            Tile tile = game.getTileByPosition(game.getActiveSystem());
            if (tile != null) {
                List<Button> buttons =
                        Helper.getPlaceUnitButtons(event, p1, game, tile, "sling", "placeOneNDone_dontskip");
                String message2 = Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.produce")
                                        .with("player", p1.getRepresentation())
                                        .with("value", ButtonHelper.getListOfStuffAvailableToSpend(p1, game, tile)),
                                Lang.of(game),
                                game);

                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.action.dSHelperBreakthroughs.exodus")
                                                .with("player", p1.getFactionEmoji()),
                                        Lang.of(game),
                                        game));
                MessageHelper.sendSpendSummaryToChannelWithButtons(event.getChannel(), message2, buttons);
                MessageHelper.sendSpendSummaryToChannelWithButtons(event.getChannel(), message2, buttons);
            }
        }
    }

    @ButtonHandler("exhaustBT")
    public static void exhaustBT(Game game, Player p1, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteTheOneButton(event);
        String btID = buttonID.split("_")[1];
        BreakthroughModel btModel = Mapper.getBreakthrough(btID);
        p1.getBreakthroughExhausted().put(btID, true);
        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.abilityExhaust.exhaust")
                                .with("player", p1.getRepresentation())
                                .with("name", btModel.localizedName(Lang.of(game))),
                        Lang.of(game),
                        game);
        MessageHelper.sendMessageToChannelWithEmbed(p1.getCorrectChannel(), message, btModel.getRepresentationEmbed());
        boolean implemented = TeHelperBreakthroughs.handleBreakthroughExhaust(event, game, p1, buttonID);

        if (!implemented) {
            String unimplemented = "IDK how to do this yet. Please resolve manually.";
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), unimplemented);
        }
    }

    public static void edynBTStep1(Game game, Player p1) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(p1)) {
            buttons.add(Buttons.blue(
                    p1.factionButtonChecker() + "edynbtSelect_" + p2.getFaction(),
                    p2.getFactionNameOrColor(),
                    p2.getFactionEmojiOrColor()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.dSHelperBreakthroughs.choosePlayerTargetArmsBrokerage"),
                                Lang.of(game),
                                game),
                buttons);
    }

    public static void kolumeBTStep1(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(
                Buttons.green("gain_CC_deleteThisMessage", Msg.of("common.game.gainCommand.button"), Lang.of(game)));
        buttons.add(Buttons.RESEARCH_A_TECHNOLOGY);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.synchronicity")
                                        .with("player", player.getRepresentation()),
                                Lang.of(game),
                                game));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.choose")
                                        .with("player", player.getRepresentation()),
                                Lang.of(game),
                                game),
                buttons);
    }

    public static void bentorBTStep1(Game game, Player p1) {
        for (Player p2 : game.getRealPlayersExcludingThis(p1)) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green("acceptBentorBT_" + p1.getFaction(), "Explore 1 Planet"));
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    p2.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.offer")
                                            .with("player", p2.getRepresentationUnfogged())
                                            .with("target", p1.getFactionNameOrColor()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(), Texts.getBean().render(Msg.of("common.game.sent"), Lang.of(game), game));
    }

    @ButtonHandler("acceptBentorBT")
    public static void acceptBentorBT(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 != p1) {
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.accepted")
                                            .with("player", p2.getRepresentation())
                                            .with("target", p1.getFactionNameOrColor()),
                                    Lang.of(game),
                                    game));
            List<Button> buttons2 = new ArrayList<>();
            if (game.isFowMode()) {
                buttons2 = PlanetTargetService.targetButtons(
                        game,
                        p2,
                        PlanetTargetSpec.of(p2.factionButtonChecker() + "exchangeProgramPart3")
                                .where(p -> !p.isHomePlanet(game)),
                        buttons2);
            } else {
                for (String planet : p1.getPlanets()) {
                    if (game.getUnitHolderFromPlanet(planet) != null
                            && !game.getUnitHolderFromPlanet(planet).isHomePlanet(game)
                            && FoWHelper.playerHasUnitsOnPlanet(p1, game.getUnitHolderFromPlanet(planet))) {
                        buttons2.add(Buttons.gray(
                                p2.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                                Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            buttons2.add(Buttons.DECLINE_DELETE_BUTTONS);
            String msg = Texts.getBean()
                    .render(
                            Msg.of("common.action.dSHelperBreakthroughs.coexist")
                                    .with("player", p2.getRepresentation()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), msg, buttons2);
        }
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(p1, game);
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.game.exploreChoice"), Lang.of(game), game),
                buttons);
    }

    @ButtonHandler("useAxisBT")
    public static void useAxisBT(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        p1.setBreakthroughExhausted("axisbt", true);
        if (p1.hasTech("tf-armsbrokerage")) {
            p1.exhaustTech("tf-armsbrokerage");
        }
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.swap")
                                        .with("player", p1.getRepresentation()),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String message =
                Texts.getBean().render(Msg.of("common.action.dSHelperBreakthroughs.first"), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, p1, UnitType.Spacedock);
        for (Tile tile : tiles) {
            if (FoWHelper.otherPlayersHaveShipsInSystem(p1, tile, game)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "axisBTStep2_" + tile.getPosition(),
                    tile.getRepresentationForButtons()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCorrectChannel(), p1.getRepresentationUnfogged() + message, buttons);
    }

    @ButtonHandler("useFlorzenBT")
    public static void useFlorzenBT(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        p1.setBreakthroughExhausted("florzenbt", true);
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.brokerage")
                                        .with("player", p1.getRepresentation())
                                        .with("target", p1.getRepresentationNoPing()),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String message =
                Texts.getBean().render(Msg.of("common.action.dSHelperBreakthroughs.target"), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(p1)) {
            buttons.add(Buttons.gray(
                    p1.factionButtonChecker() + "florzenBTStep2_" + p2.getFaction(),
                    p2.getFactionNameOrColor(),
                    p2.getFactionEmojiOrColor()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCorrectChannel(), p1.getRepresentationUnfogged() + message, buttons);
    }

    @ButtonHandler("florzenBTStep2")
    public static void florzenBTStep2(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.targeted")
                                        .with("player", p1.getRepresentation())
                                        .with("target", p2.getRepresentation()),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteMessage(event);
        String message =
                Texts.getBean().render(Msg.of("common.action.dSHelperBreakthroughs.amount"), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        for (int x = 0; x < 3 && x <= p1.getTg(); x++) {
            buttons.add(
                    Buttons.gray(p1.factionButtonChecker() + "florzenBTStep3_" + p2.getFaction() + "_" + x, x + " tg"));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p1.getCardsInfoThread(), p1.getRepresentationUnfogged() + message, buttons);
    }

    @ButtonHandler("florzenBTStep3")
    public static void florzenBTStep3(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String originalBid = buttonID.split("_")[2];
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.confirmed")
                                        .with("player", p1.getRepresentation())
                                        .with("target", p2.getRepresentation()),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteMessage(event);
        String message =
                Texts.getBean().render(Msg.of("common.action.dSHelperBreakthroughs.spend"), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        for (int x = 0; x < 3 && x <= p2.getTg(); x++) {
            buttons.add(Buttons.gray(
                    p2.factionButtonChecker() + "florzenBTStep4_" + p1.getFaction() + "_" + originalBid + "_" + x,
                    x + " tg"));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                p2.getCardsInfoThread(), p2.getRepresentationUnfogged() + message, buttons);
    }

    @ButtonHandler("florzenBTStep4")
    public static void florzenBTStep4(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        String originalBid = buttonID.split("_")[2];
        String originalBidFlorz = buttonID.split("_")[3];
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.spent")
                                        .with("player", p1.getRepresentation())
                                        .with(
                                                "firstBid",
                                                StringUtils.isNumeric(originalBidFlorz)
                                                        ? Integer.parseInt(originalBidFlorz)
                                                        : 0)
                                        .with("secondPlayer", p2.getRepresentation())
                                        .with(
                                                "secondBid",
                                                StringUtils.isNumeric(originalBid) ? Integer.parseInt(originalBid) : 0)
                                        .with(
                                                "consequence",
                                                !originalBid.equalsIgnoreCase(originalBidFlorz)
                                                        ? Texts.getBean()
                                                                .render(
                                                                        Msg.of(
                                                                                        "common.action.dSHelperBreakthroughs.unequal")
                                                                                .with("player", p2.getRepresentation()),
                                                                        Lang.of(game),
                                                                        game)
                                                        : ""),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteMessage(event);
        if (StringUtils.isNumeric(originalBidFlorz) && Integer.parseInt(originalBidFlorz) > 0) {
            p1.setTg(p1.getTg() - Integer.parseInt(originalBidFlorz));
        }
        if (StringUtils.isNumeric(originalBid) && Integer.parseInt(originalBid) > 0) {
            p2.setTg(p2.getTg() - Integer.parseInt(originalBid));
        }
        if (!originalBid.equalsIgnoreCase(originalBidFlorz)) {
            List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(p2, game);
            buttons.add(Buttons.red(
                    p2.getFactionCheckerPrefix() + "florzenBTStep5_" + p1.getFaction(), "Gain Random Promissory Note"));
            MessageHelper.sendMessageToChannelWithButtons(
                    p2.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.option")
                                            .with("player", p2.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
    }

    @ButtonHandler("florzenBTStep5")
    public static void florzenBTStep5(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        PromissoryNoteHelper.sendRandom(event, game, p2, p1);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("useLanefirBt")
    public static void useLanefirBt(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        p1.setBreakthroughExhausted("lanefirbt", true);
        MessageHelper.sendMessageToChannel(
                p1.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.explore")
                                        .with("player", p1.getRepresentation()),
                                Lang.of(game),
                                game));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        List<Button> buttons = ButtonHelper.getButtonsToExploreAllPlanets(p1, game);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("common.game.exploreChoice"), Lang.of(game), game),
                buttons);
    }

    @ButtonHandler("resolveMirvedaBT")
    public static void resolveMirvedaBT(Game game, Player player, ButtonInteractionEvent event) {
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.action.dSHelperBreakthroughs.land").with("player", player.getRepresentation()),
                        Lang.of(game),
                        game);
        List<Button> buttons = TeHelperAbilities.miniLandingButtons(game, player);
        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        }
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler("readyLanefirBt")
    public static void readyLanefirBt(Game game, Player player, ButtonInteractionEvent event) {
        String msg = Texts.getBean()
                .render(
                        Msg.of("common.action.dSHelperBreakthroughs.readyBreakthrough")
                                .with("player", player.getRepresentation()),
                        Lang.of(game),
                        game);
        player.setBreakthroughExhausted("lanefirbt", false);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
    }

    public static void doLanefirBtCheck(Game game, Player player) {
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            if (p2.hasUnlockedBreakthrough("lanefirbt")) {
                List<Button> buttons = new ArrayList<>();
                if (p2.isBreakthroughExhausted("lanefirbt")) {
                    buttons.add(Buttons.green("readyLanefirBt", Msg.of("common.game.erasure.button"), Lang.of(game)));
                }
                buttons.add(Buttons.green(
                        "gain_CC_deleteThisMessage", Msg.of("common.game.gainCommand.button"), Lang.of(game)));
                buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
                MessageHelper.sendMessageToChannel(
                        p2.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.dSHelperBreakthroughs.anotherPlayerHasPurgedComponent")
                                                .with("p2", String.valueOf(p2.getRepresentation())),
                                        Lang.of(game),
                                        game));
                MessageHelper.sendMessageToChannel(
                        p2.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.action.dSHelperBreakthroughs.erasure")
                                                .with("player", p2.getRepresentation()),
                                        Lang.of(game),
                                        game),
                        buttons);
            }
        }
    }

    @ButtonHandler("axisBTStep2_")
    public static void axisBTStep2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        String message = Texts.getBean()
                .render(Msg.of("common.action.dSHelperBreakthroughs.second").with("pos", pos), Lang.of(game), game);
        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Spacedock);
        for (Tile tile : tiles) {
            if (tile.getPosition().equalsIgnoreCase(pos)) {
                continue;
            }
            if (FoWHelper.otherPlayersHaveShipsInSystem(player, tile, game)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "redcreussAgentPart2_" + pos + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentationUnfogged() + message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("edynbtSelect_")
    public static void edynbtSelect(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        Map<String, Integer> secretsUnscored = p1.getSecretsUnscored();
        if (!secretsUnscored.isEmpty()) {
            for (String soID : secretsUnscored.keySet()) {
                buttons.add(Buttons.blue(
                        p1.factionButtonChecker() + "edynbtTarget_" + p2.getFaction() + "_" + soID,
                        Mapper.getSecretObjective(soID).getName()));
            }
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                    event, Texts.getBean().render(Msg.of("common.game.secretChoose"), Lang.of(game), game), buttons);
            ButtonHelper.deleteMessage(event);
        } else {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.cards")
                                            .with("player", p2.getFactionNameOrColor()),
                                    Lang.of(game),
                                    game));
            edynbtTarget(game, p1, event, "edynbtTarget_" + p2.getFaction() + "_none");
        }
    }

    @ButtonHandler("edynbtTarget_")
    public static void edynbtTarget(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        SecretObjectiveModel so = Mapper.getSecretObjective(buttonID.split("_")[2]);
        if (so != null) {
            MessageHelper.sendMessageToChannel(
                    p1.getCardsInfoThread(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.dSHelperBreakthroughs.shown")
                                            .with("so", String.valueOf(so.getName()))
                                            .with("p2", String.valueOf(p2.getFactionNameOrColor())),
                                    Lang.of(game),
                                    game));
            MessageHelper.sendMessageToChannelWithEmbed(
                    p2.getCardsInfoThread(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.shown")
                                            .with("player", p1.getFactionNameOrColor())
                                            .with("name", so.localizedName(Lang.of(game))),
                                    Lang.of(game),
                                    game),
                    so.getRepresentationEmbed());
        }
        if (!p2.getSecretsUnscored().isEmpty()) {
            buttons.add(Buttons.green(
                    "edynbtFinal_showSecret_" + p1.getFaction(),
                    "Show Random Secret Objective to " + p1.getFactionNameOrColor()));
        }
        buttons.add(Buttons.blue(
                "edynbtFinal_noShowSecret_" + p1.getFaction(), "Allow Coexistence to " + p1.getFactionNameOrColor()));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("common.action.dSHelperBreakthroughs.secret")
                                        .with("player", p2.getRepresentation())
                                        .with("target", p1.getFactionNameOrColor()),
                                Lang.of(game),
                                game),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("edynbtFinal_")
    public static void edynbtFinal(Game game, Player p1, ButtonInteractionEvent event, String buttonID) {
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        String action = buttonID.split("_")[1];
        if ("showSecret".equals(action)) {
            List<String> unscoredSOs = new ArrayList<>(p1.getSecretsUnscored().keySet());
            Collections.shuffle(unscoredSOs, RandomHelper.current());
            String randomSOID = unscoredSOs.getFirst();
            SecretObjectiveModel so = Mapper.getSecretObjective(randomSOID);
            if (so != null) {
                MessageHelper.sendMessageToChannelWithEmbed(
                        p2.getCardsInfoThread(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.action.dSHelperBreakthroughs.objective")
                                                .with("player", p2.getRepresentation())
                                                .with("target", p1.getFactionNameOrColor())
                                                .with("name", so.localizedName(Lang.of(game))),
                                        Lang.of(game),
                                        game),
                        so.getRepresentationEmbed());
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.action.dSHelperBreakthroughs.random")
                                                .with("player", p2.getFactionNameOrColor()),
                                        Lang.of(game),
                                        game));
            } else {
                MessageHelper.sendMessageToChannel(
                        p1.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.action.dSHelperBreakthroughs.empty")
                                                .with("player", p1.getFactionNameOrColor()),
                                        Lang.of(game),
                                        game));
            }
        } else {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.allowed")
                                            .with("player", p2.getRepresentation())
                                            .with("target", p1.getFactionNameOrColor()),
                                    Lang.of(game),
                                    game));
            List<Button> buttons = new ArrayList<>();
            Player target = p1;
            Player player = p2;
            if (game.isFowMode()) {
                buttons = PlanetTargetService.targetButtons(
                        game,
                        player,
                        PlanetTargetSpec.of(player.factionButtonChecker() + "exchangeProgramPart3"),
                        buttons);
            } else {
                for (String planet : target.getPlanetsAllianceMode()) {
                    if (game.getUnitHolderFromPlanet(planet) != null
                            && game.getUnitHolderFromPlanet(planet).hasGroundForces(target)) {
                        buttons.add(Buttons.gray(
                                player.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                                Helper.getPlanetRepresentation(planet, game)));
                    }
                }
            }
            buttons.add(Buttons.CANCEL_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.action.dSHelperBreakthroughs.planet")
                                            .with("player", player.getRepresentationUnfogged())
                                            .with("target", target.getFactionNameOrColor()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
        ButtonHelper.deleteMessage(event);
    }
}
