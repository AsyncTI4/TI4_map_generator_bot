package ti4.helpers;

import static org.apache.commons.lang3.StringUtils.*;
import static ti4.helpers.ButtonHelperTexts.build;
import static ti4.helpers.ButtonHelperTexts.emojiArg;
import static ti4.helpers.ButtonHelperTexts.nameArg;
import static ti4.helpers.ButtonHelperTexts.planetArg;
import static ti4.helpers.ButtonHelperTexts.sendToCardsInfo;
import static ti4.helpers.ButtonHelperTexts.sendToCorrectChannel;
import static ti4.helpers.ButtonHelperTexts.systemArg;
import static ti4.helpers.ButtonHelperTexts.unfoggedArg;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.base.naalu.NaaluButtonHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornUnitHandler;
import ti4.discord.interactions.buttons.ids.AgentStepIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.thundersedge.DSHelperBreakthroughs;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ExploreModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.fow.RiftSetModeService;
import ti4.service.franken.FrankenLeaderService;
import ti4.service.leader.PlayHeroService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.planet.AddPlanetService;
import ti4.service.planet.FlipTileService;
import ti4.service.planet.PlanetService;
import ti4.service.transaction.HubrisAllianceRule;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.CheckUnitContainmentService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class ButtonHelperHeroes {

    public static void argentHeroStep1(Game game, Player player, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ButtonHelper.getTilesWithYourCC(player, game, event)) {
            buttons.add(Buttons.green(
                    "argentHeroStep2_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.forCorrectChannel(player)));
        sendToCorrectChannel(
                player, Msg.of("common.heroes.argent.chooseDestination").with("player", nameArg(player)), buttons);
    }

    /**
     * @param viewer the player who will be shown these buttons. In fog the list is built from the planets
     *               {@code viewer} knows about rather than from {@code p2}'s holdings - "which planets hold a
     *               shrine" is token state the viewer has no general right to, and listing one player's
     *               shrine planets discloses part of their holdings besides.
     */
    public static List<Button> getShrineButtons(Player p2, Player viewer, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            buttons = PlanetTargetService.targetButtons(
                    game, viewer, PlanetTargetSpec.of("shrineView").withPageNavPrefix("shrineView_"), buttons);
            buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.tokens.button"), Lang.of(game)));
            return buttons;
        }
        for (String planet : p2.getPlanets()) {
            UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (uH != null && uH.getTokenList().contains("token_kaltrimshrine1.png")) {
                buttons.add(Buttons.green("shrineView_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.tokens.button"), Lang.of(game)));

        return buttons;
    }

    @ButtonHandler("shrineView_")
    public static void resolveShrineView(
            Player player, Player p2, Game game, ButtonInteractionEvent event, String buttonID) {
        if (PlanetTargetService.handlePlanetPage(
                event, game, player, buttonID, PlanetTargetSpec.of("shrineView").withPageNavPrefix("shrineView_")))
            return;
        String planet = buttonID.replace("shrineView_", "");
        ButtonHelper.deleteMessage(event);
        if (planet.equalsIgnoreCase(game.getStoredValue("kaltrimcrownplanet"))) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("common.buttonHelperHeroes.thePlanetHasTheKaltrimCrown")
                            .with("player", player.getRepresentation())
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("common.buttonHelperHeroes.thePlanetDoesNotHaveThe")
                            .with("player", player.getRepresentation())
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game));
        }
    }

    public static List<Button> argentBreakthroughStep1(Game game, Player player, Tile activeSystem) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "argentHeroStep2_" + activeSystem.getPosition(),
                activeSystem.getRepresentationForButtons(game, player)));
        // TODO: Wing Transfer moves ships; should it use forMovement() so Sever and gravity-wave direction apply?
        for (String pos : FoWHelper.getAdjacentTilesAndNotThisTile(game, activeSystem.getPosition(), player, false)) {
            Tile tile = game.getTileByPosition(pos);
            if (CommandCounterHelper.hasCC(player, tile)
                    && !FoWHelper.otherPlayersHaveUnitsInSystem(player, tile, game)) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "argentHeroStep2_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("argentHeroStep2_")
    public static void argentHeroStep2(Game game, Player player, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String pos1 = buttonID.split("_")[1];
        Tile destination = game.getTileByPosition(pos1);
        for (Tile tile : ButtonHelper.getTilesWithShipsInTheSystem(player, game)) {
            buttons.add(Buttons.green(
                    "argentHeroStep3_" + pos1 + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons(game, player)));
        }
        Msg msg = Msg.of("common.heroes.argent.chooseOrigin")
                .with("player", nameArg(player))
                .with("destination", systemArg(destination, game, player));
        buttons.add(Buttons.red(
                "deleteButtons",
                Msg.of("common.buttonHelperHeroes.doneMoving.button")
                        .with("destination", String.valueOf(destination.getRepresentationForButtons(game, player))),
                Lang.of(game)));
        sendToCorrectChannel(player, msg, buttons);
    }

    public static void xxchaHeroTEStart(Player player) {
        List<Button> buttons = new ArrayList<>();

        Msg msg = Msg.of("common.heroes.xxchaTe.chooseUnit").with("player", nameArg(player));
        buttons.add(Buttons.gray(
                "xxchaHeroTEStep2_mech", Msg.of("common.faction.placeMech.button"), Lang.of(player), UnitEmojis.mech));
        buttons.add(Buttons.gray(
                "xxchaHeroTEStep2_pds", Msg.of("common.faction.placePds.button"), Lang.of(player), UnitEmojis.pds));
        sendToCorrectChannel(player, msg, buttons);
        sendToCorrectChannel(player, msg, buttons);
        sendToCorrectChannel(player, msg, buttons);
        sendToCorrectChannel(player, msg, buttons);
    }

    @ButtonHandler("xxchaHeroTEStep2_")
    public static void xxchaHeroTEStep2_(
            Game game, Player player, GenericInteractionCreateEvent event, String buttonID) {
        String unit = buttonID.split("_")[1];
        List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, unit, "placeOneNDone_skipbuildxxcha");

        sendToCorrectChannel(
                player,
                Msg.of("common.heroes.xxchaTe.choosePlanet")
                        .with("player", nameArg(player))
                        .with("unit", unit),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getArgentHeroStep3Buttons(Game game, Player player, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String pos1 = buttonID.split("_")[1];
        Tile destination = game.getTileByPosition(pos1);
        String pos2 = buttonID.split("_")[2];
        Tile origin = game.getTileByPosition(pos2);
        for (UnitHolder unitHolder : origin.getUnitHolders().values()) {
            Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null
                        || (unitModel.getIsStructure()
                                && !Objects.equals(unitHolder.getName(), "space")
                                && !player.hasAbility("miniaturization"))) continue;
                UnitKey unitKey = unitEntry.getKey();
                String unitName = unitKey.unitName();
                int totalUndamagedUnits = unitEntry.getValue();
                int damagedUnits = 0;

                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(unitKey) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                }
                boolean onPlanet = !"space".equalsIgnoreCase(unitHolder.getName());
                Msg label = Msg.of("common.heroes.argent.unit.button")
                        .with("unit", unitName)
                        .with("onPlanet", onPlanet ? "yes" : "no")
                        .with("planet", onPlanet ? planetArg(unitHolder.getName(), game) : Arg.raw(""));
                totalUndamagedUnits -= damagedUnits;
                if (totalUndamagedUnits > 0) {
                    buttons.add(Buttons.green(
                            "argentHeroStep4_" + pos1 + "_" + origin.getPosition() + "_" + unitHolder.getName() + "_"
                                    + unitName,
                            label.with("damaged", "no"),
                            Lang.of(game)));
                }
                if (damagedUnits > 0) {
                    buttons.add(Buttons.green(
                            "argentHeroStep4_" + pos1 + "_" + origin.getPosition() + "_" + unitHolder.getName() + "_"
                                    + unitName + "damaged",
                            label.with("damaged", "yes"),
                            Lang.of(game)));
                }
            }
        }
        buttons.add(Buttons.red(
                "deleteButtons",
                Msg.of("common.buttonHelperHeroes.doneMovingByRoute.button")
                        .with("route", origin.getPosition() + " → " + destination.getPosition()),
                Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("argentHeroStep3_")
    public static void argentHeroStep3(Game game, Player player, String buttonID) {
        List<Button> buttons = getArgentHeroStep3Buttons(game, player, buttonID);
        String pos1 = buttonID.split("_")[1];
        Tile destination = game.getTileByPosition(pos1);
        if (buttonID.contains("agent")) {
            CommandCounterHelper.addCC(null, player, destination);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.buttonHelperHeroes.addedCommandCounterDestinationSystem")
                            .build(game));
        }
        sendToCorrectChannel(player, argentChooseUnits(game, player, destination), buttons);
    }

    private static Msg argentChooseUnits(Game game, Player player, Tile destination) {
        return Msg.of("common.heroes.argent.chooseUnits")
                .with("player", nameArg(player))
                .with("destination", systemArg(destination, game, player));
    }

    @ButtonHandler("argentHeroStep4_")
    public static void argentHeroStep4(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos1 = buttonID.split("_")[1];
        Tile destination = game.getTileByPosition(pos1);
        String pos2 = buttonID.split("_")[2];
        Tile origin = game.getTileByPosition(pos2);
        String unitHolderName = buttonID.split("_")[3];
        String unitName = buttonID.split("_")[4];
        boolean damaged = false;
        if (unitName.contains("damaged")) {
            damaged = true;
            unitName = unitName.replace("damaged", "");
        }
        destination = FlipTileService.flipTileIfNeeded(event, destination, game);
        var removed = RemoveUnitService.removeUnits(
                event, origin, game, player.getColor(), unitName + " " + unitHolderName, damaged);
        AddUnitService.addUnits(event, destination, game, player.getColor(), unitName, removed);
        List<Button> buttons = getArgentHeroStep3Buttons(game, player, buttonID);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("common.heroes.argent.moved")
                        .with("player", emojiArg(player))
                        .with("unit", unitName)
                        .with("origin", systemArg(origin, game, player))
                        .with("destination", systemArg(destination, game, player)),
                game);
        String msg = build(argentChooseUnits(game, player, destination), Lang.forCorrectChannel(player));
        event.getMessage()
                .editMessage(msg)
                .setComponents(ButtonHelper.turnButtonListIntoActionRowList(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static List<String> getAttachmentsForFlorzenHero(Game game, Player player) {
        List<String> legendaries = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (!FoWHelper.playerHasShipsInSystem(player, tile)) {
                continue;
            }
            for (UnitHolder uh : tile.getPlanetUnitHolders()) {
                for (String token : uh.getTokenList()) {
                    if (!token.contains("attachment")) {
                        continue;
                    }
                    token = token.replace(".png", "").replace("attachment_", "");

                    String s = uh.getName() + "_" + token;
                    if (!token.contains("sleeper") && !token.contains("control") && !legendaries.contains(s)) {
                        legendaries.add(s);
                    }
                }
            }
        }
        return legendaries;
    }

    public static void resolveGledgeHero(Player player, Game game) {
        List<Button> buttons = getAttachmentSearchButtons(game, player);
        String msg = player.getRepresentation() + " use these buttons to find attachments. Exploration #";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg + "1", buttons);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg + "2", buttons);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg + "3", buttons);
    }

    public static void resolveKhraskHero(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            // Which of a player's planets are readied/exhausted is hidden state, so it cannot narrow the
            // list at all. Offer Ready/Exhaust straight away against the TBDF placeholder; the planet lists
            // behind them are built from what this player knows, and an illegal pick fizzles.
            buttons.add(Buttons.green(
                    "khraskHeroStep3Ready_" + BlindSelectionService.TBD_FACTION,
                    Msg.of("common.faction.ready.button"),
                    Lang.of(game)));
            buttons.add(Buttons.red(
                    "khraskHeroStep3Exhaust_" + BlindSelectionService.TBD_FACTION,
                    Msg.of("common.faction.exhaust.button"),
                    Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", please choose if you wish to exhaust or ready a planet.",
                    buttons);
            return;
        }
        for (Player p2 : game.getRealPlayers()) {
            buttons.add(FoWHelper.fogSafeTargetButton("khraskHeroStep2_" + p2.getFaction(), "gray", p2));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose whose planet you wish to exhaust or ready.",
                buttons);
    }

    @ButtonHandler("khraskHeroStep2_")
    public static void resolveKhraskHeroStep2(Player player, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String faction = buttonID.split("_")[1];
        buttons.add(Buttons.green(
                "khraskHeroStep3Ready_" + faction, Msg.of("common.faction.ready.button"), Lang.of(player)));
        buttons.add(Buttons.red(
                "khraskHeroStep3Exhaust_" + faction, Msg.of("common.faction.exhaust.button"), Lang.of(player)));
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose if you wish to exhaust or ready a planet.",
                buttons);
    }

    @ButtonHandler("khraskHeroStep3Exhaust_")
    public static void resolveKhraskHeroStep3Exhaust(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            buttons = PlanetTargetService.targetButtons(
                    game,
                    player,
                    PlanetTargetSpec.of("khraskHeroStep4Exhaust_" + BlindSelectionService.TBD_FACTION),
                    buttons);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", please choose the planet you wish to exhaust.",
                    buttons);
            ButtonHelper.deleteMessage(event);
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        if (p2.getReadiedPlanets().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.buttonHelperHeroes.chosenPlayerHadNoReadied").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        for (String planet : p2.getReadiedPlanets()) {
            buttons.add(Buttons.gray(
                    "khraskHeroStep4Exhaust_" + p2.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose the planet you wish to exhaust.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("khraskHeroStep4Exhaust_")
    public static void resolveKhraskHeroStep4Exhaust(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        var spec = PlanetTargetSpec.of("khraskHeroStep4Exhaust_" + BlindSelectionService.TBD_FACTION);
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, spec)) return;
        var target = PlanetTargetService.resolve(
                game, player, buttonID, spec, t -> t.owner().getReadiedPlanets().contains(t.planetId()));
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        p2.exhaustPlanet(planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("common.buttonHelperHeroes.youExhausted")
                        .with("player", player.getRepresentationUnfogged())
                        .with("planetRep", planetRep)
                        .build(game));
        MessageHelper.sendMessageToChannel(
                p2.getCorrectChannel(),
                Msg.of("common.buttonHelperHeroes.yourPlanetWasExhausted")
                        .with("player", p2.getRepresentationUnfogged())
                        .with("planetRep", planetRep)
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveAxisHeroStep1(Player player) {
        List<Button> buttons = new ArrayList<>();
        String message = player.getRepresentation() + ", please choose _Axis Order_ you wish to send.";
        for (String shipOrder : ButtonHelper.getPlayersShipOrders(player)) {
            Button transact = Buttons.green(
                    "axisHeroStep2_" + shipOrder, Mapper.getRelic(shipOrder).localizedName(Lang.of(player)));
            buttons.add(transact);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    private static List<String> getAllRevealedRelics(Game game) {
        List<String> relicsTotal = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            for (String relic : player.getRelics()) {
                if (relic.contains("axisorder")
                        || relic.contains("enigmatic")
                        || relic.contains("shiporder")
                        || relic.contains("starchart")) {
                    continue;
                }
                relicsTotal.add(player.getFaction() + ";" + relic);
            }
        }

        String key = "lanefirRelicReveal";
        for (int x = 1; x < 4; x++) {
            if (!game.getStoredValue(key + x).isEmpty()) {
                relicsTotal.add(key + ";" + game.getStoredValue(key + x));
            }
        }
        return relicsTotal;
    }

    public static void cheiranHeroResolution(Player player, Game game, GenericInteractionCreateEvent event) {
        // "dn,cv,dd,2 ff,mech a,2 inf g,sd a"
        List<Button> buttons = new ArrayList<>(
                Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "dreadnought", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.dreadnought").build(game), buttons);
        buttons = new ArrayList<>(
                Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "destroyer", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.destroyer").build(game), buttons);
        buttons = new ArrayList<>(
                Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "carrier", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.carrier").build(game), buttons);
        buttons = new ArrayList<>(
                Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "ff", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighter").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighter").build(game), buttons);

        buttons = new ArrayList<>();
        buttons.addAll(Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "gf", "placeOneNDone_skipbuild"));
        buttons.addAll(Helper.getPlanetPlaceUnitButtons(player, game, "gf", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.infantry").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.infantry").build(game), buttons);

        buttons = new ArrayList<>();
        buttons.addAll(Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "sd", "placeOneNDone_skipbuild"));
        buttons.addAll(Helper.getPlanetPlaceUnitButtons(player, game, "sd", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.dock").build(game), buttons);

        buttons = new ArrayList<>();
        buttons.addAll(Helper.getTileForCheiranHeroPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
        buttons.addAll(Helper.getPlanetPlaceUnitButtons(player, game, "mech", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.mech").build(game), buttons);
    }

    @ButtonHandler("lizhoHeroFighterResolution")
    public static void lizhoHeroFighterDistribution(Player player, Game game, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = new ArrayList<>(
                Helper.getTileWithTrapsPlaceUnitButtons(player, game, "2ff", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighters").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighters").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighters").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighters").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighters").build(game), buttons);
        buttons =
                new ArrayList<>(Helper.getTileWithTrapsPlaceUnitButtons(player, game, "ff", "placeOneNDone_skipbuild"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighter").build(game), buttons);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(), Msg.of("common.game.placeFighter").build(game), buttons);
    }

    public static void resolveLanefirHeroStep1(Player player, Game game) {
        List<String> revealedRelics = getAllRevealedRelics(game);
        String key = "lanefirRelicReveal";
        StringBuilder revealMsg =
                new StringBuilder(player.getRepresentation() + " you revealed the following 3 relics:\n");
        for (int x = 1; x < 4; x++) {
            String relic = game.drawRelic();
            game.setStoredValue(key + x, relic);
            revealMsg
                    .append(x)
                    .append(". ")
                    .append(Mapper.getRelic(relic).getName())
                    .append('\n');
        }
        int size = revealedRelics.size();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getFactionEmoji() + " may gain " + StringHelper.pluralize(size, "command token") + ".");
        List<Button> buttons = ButtonHelper.getGainCCButtons(player);
        String trueIdentity = player.getRepresentationUnfogged();
        String message2 = trueIdentity + ", your current command tokens are " + player.getCCRepresentation()
                + ". Use buttons to gain command tokens.";
        game.setStoredValue("originalCCsFor" + player.getFaction(), player.getCCRepresentation());
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        revealedRelics = getAllRevealedRelics(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), revealMsg.toString());

        List<Button> relicButtons = new ArrayList<>();
        for (String fanctionNRelic : revealedRelics) {
            String relic = fanctionNRelic.split(";")[1];
            relicButtons.add(Buttons.green(
                    "relicSwapStep1_" + fanctionNRelic, Mapper.getRelic(relic).localizedName(Lang.of(game))));
        }
        String revealMsg2 = player.getRepresentation()
                + " use buttons to swap any revealed relic or relic in play area with another relic. No Automated effects of a relic gain or loss will be applied. All relics may only move places once.\n";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), revealMsg2, relicButtons);
    }

    @ButtonHandler("relicSwapStep1")
    public static void resolveRelicSwapStep1(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String fanctionNRelic = buttonID.replace("relicSwapStep1_", "");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String relic = fanctionNRelic.split(";")[1];
        List<String> revealedRelics = getAllRevealedRelics(game);
        String revealMsg = player.getRepresentation() + " you chose to swap the relic "
                + Mapper.getRelic(relic).getName() + ". Choose another relic to swap it with";
        List<Button> relicButtons = new ArrayList<>();
        for (String fanctionNRelic2 : revealedRelics) {
            if (fanctionNRelic.equalsIgnoreCase(fanctionNRelic2)) {
                continue;
            }
            String relic2 = fanctionNRelic2.split(";")[1];
            relicButtons.add(Buttons.green(
                    "relicSwapStep2;" + fanctionNRelic + ";" + fanctionNRelic2,
                    Mapper.getRelic(relic2).localizedName(Lang.of(game))));
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), revealMsg, relicButtons);
    }

    @ButtonHandler("relicSwapStep2")
    public static void resolveRelicSwapStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        String faction = buttonID.split(";")[1];
        String relic = buttonID.split(";")[2];
        String faction2 = buttonID.split(";")[3];
        String relic2 = buttonID.split(";")[4];
        String revealMsg = player.getRepresentation() + " you chose to swap the relic "
                + Mapper.getRelic(relic).getName() + " with the relic "
                + Mapper.getRelic(relic2).getName();
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), revealMsg);
        if (faction.contains("lanefirRelicReveal")) {
            game.removeStoredValue(faction);
        } else {
            Player p2 = game.getPlayerFromColorOrFaction(faction);
            String msg = p2.getRepresentation() + " your relic "
                    + Mapper.getRelic(relic).getName()
                    + " was swapped via The Venerable, the Lanefir hero, with the relic "
                    + Mapper.getRelic(relic2).getName()
                    + ". Please resolve any necessary effects of this transition.";
            p2.removeRelic(relic);
            p2.addRelic(relic2);
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
        }
        if (faction2.contains("lanefirRelicReveal")) {
            game.removeStoredValue(faction2);
        } else {
            Player p2 = game.getPlayerFromColorOrFaction(faction2);
            String msg = p2.getRepresentation() + " your relic "
                    + Mapper.getRelic(relic2).getName()
                    + " was swapped via The Venerable, the Lanefir hero, with the relic "
                    + Mapper.getRelic(relic).getName()
                    + ". Please resolve any necessary effects of this transition.";
            p2.removeRelic(relic2);
            p2.addRelic(relic);
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
        }
    }

    @ButtonHandler("axisHeroStep2_")
    public static void resolveAxisHeroStep2(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String shipOrder = buttonID.split("_")[1];
        String message = player.getRepresentation()
                + ", please choose which player you wish to give the Axis Order to, and so force them to give you a promissory note.";
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(
                    FoWHelper.fogSafeTargetButton("axisHeroStep3_" + shipOrder + "_" + p2.getFaction(), "gray", p2));
        }
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("axisHeroStep3_")
    public static void resolveAxisHeroStep3(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String shipOrder = buttonID.split("_")[1];
        String faction = buttonID.split("_")[2];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        String message = player.getRepresentation() + " sent "
                + Mapper.getRelic(shipOrder).getName() + " to "
                + p2.getFactionEmojiOrColor()
                + ", who now owes a promissory note in return. Buttons have been sent to the players `#cards-info` thread to resolve.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        player.removeRelic(shipOrder);
        p2.addRelic(shipOrder);
        List<Button> stuffToTransButtons = ButtonHelper.getForcedPNSendButtons(game, player, p2);
        String message2 = p2.getRepresentationUnfogged()
                + " You have been given an Axis Order by Demi-Queen Mdcksssk, the Axis hero, and now must send a promissory note in return."
                + " Please choose the promissory note you wish to send.";
        MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), message2, stuffToTransButtons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("khraskHeroStep3Ready_")
    public static void resolveKhraskHeroStep3Ready(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            // Exhausted-ness is hidden state, so it cannot narrow the list; an already-readied pick fizzles.
            buttons = PlanetTargetService.targetButtons(
                    game,
                    player,
                    PlanetTargetSpec.of("khraskHeroStep4Ready_" + BlindSelectionService.TBD_FACTION),
                    buttons);
            ButtonHelper.deleteMessage(event);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationUnfogged() + ", please choose the planet you wish to ready.",
                    buttons);
            return;
        }
        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (p2 == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        if (p2.getExhaustedPlanets().isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("common.buttonHelperHeroes.chosenPlayerHadNoExhausted")
                            .build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        for (String planet : p2.getExhaustedPlanets()) {
            buttons.add(Buttons.gray(
                    "khraskHeroStep4Ready_" + p2.getFaction() + "_" + planet,
                    Helper.getPlanetRepresentation(planet, game)));
        }
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + ", please choose the planet you wish to ready.",
                buttons);
    }

    @ButtonHandler("khraskHeroStep4Ready_")
    public static void resolveKhraskHeroStep4Ready(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        AgentStepIds.Parsed step = AgentStepIds.parse(buttonID);
        String normalizedButtonID = step.id();
        var spec = PlanetTargetSpec.of("khraskHeroStep4Ready_" + BlindSelectionService.TBD_FACTION);
        if (PlanetTargetService.handlePlanetPage(event, game, player, normalizedButtonID, spec)) return;
        var target = PlanetTargetService.resolve(
                game,
                player,
                normalizedButtonID,
                spec,
                t -> t.owner().getExhaustedPlanets().contains(t.planetId()));
        if (target == null) {
            PlanetTargetService.fizzle(event, player);
            return;
        }
        Player p2 = target.owner();
        String planet = target.planetId();
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        ButtonHelper.deleteMessage(event);
        p2.refreshPlanet(planet);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("common.readiedPlanet.byYou")
                        .with("player", unfoggedArg(player))
                        .with("planet", Arg.raw(planetRep))
                        .build(game));
        if (p2 != player) {
            MessageHelper.sendMessageToChannel(
                    p2.getCorrectChannel(),
                    Msg.of("common.readiedPlanet.yours")
                            .with("player", unfoggedArg(p2))
                            .with("planet", Arg.raw(planetRep))
                            .build(game));
            if (player.hasLeader("xxchaagent") || step.viaYssaril()) {
                UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
                Tile tile = game.getTileFromPlanet(planet);
                if (uH != null
                        && uH.getUnitCount(UnitType.Infantry, p2) > 0
                        && isNextToPlanetControlledBy(game, player, tile)) {
                    List<Button> buttons = new ArrayList<>();
                    buttons.add(Buttons.red(
                            "xxchaAgentRemoveInfantry_" + p2.getFaction() + "_" + planet,
                            Msg.of("common.faction.remove.button"),
                            Lang.of(game)));
                    buttons.add(Buttons.declineDeleteButtonsGray(Lang.of(game)));
                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            Msg.of("common.readiedPlanet.removeInfantry")
                                    .with("player", nameArg(player))
                                    .build(game),
                            buttons);
                }
            }
        }
    }

    public static boolean isNextToPlanetControlledBy(Game game, Player player, Tile tile) {
        if (tile == null) return false;
        for (String position : Adjacency.of(game, player).forEffects().into(tile.getPosition())) {
            Tile adjacent = game.getTileByPosition(position);
            if (adjacent == null) continue;
            for (UnitHolder holder : adjacent.getPlanetUnitHolders()) {
                if (player.getPlanets().contains(holder.getName())) return true;
            }
        }
        return false;
    }

    public static List<Button> getAttachmentSearchButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        Set<String> types = ButtonHelper.getTypesOfPlanetPlayerHas(game, player);
        for (String type : types) {
            if ("industrial".equals(type) && doesExploreDeckHaveAnAttachmentLeft(type, game)) {
                buttons.add(Buttons.green(
                        "findAttachmentInDeck_industrial",
                        Msg.of("common.faction.industrialMany.button"),
                        Lang.of(game)));
            }
            if ("cultural".equals(type) && doesExploreDeckHaveAnAttachmentLeft(type, game)) {
                buttons.add(Buttons.blue(
                        "findAttachmentInDeck_cultural", Msg.of("common.faction.culturalMany.button"), Lang.of(game)));
            }
            if ("hazardous".equals(type) && doesExploreDeckHaveAnAttachmentLeft(type, game)) {
                buttons.add(Buttons.red(
                        "findAttachmentInDeck_hazardous", Msg.of("common.faction.hazardous.button"), Lang.of(game)));
            }
        }
        return buttons;
    }

    @ButtonHandler("attachAttachment_")
    public static void resolveAttachAttachment(
            Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        String planet = buttonID.split("_")[1];
        String attachment = buttonID.replace("attachAttachment_" + planet + "_", "");
        Tile tile = game.getTileFromPlanet(planet);
        PlanetModel planetInfo = Mapper.getPlanet(planet);
        if (Optional.ofNullable(planetInfo).isPresent()) {
            if (!Optional.ofNullable(planetInfo.getTechSpecialties())
                            .orElse(new ArrayList<>())
                            .isEmpty()
                    || ButtonHelper.doesPlanetHaveAttachmentTechSkip(tile, planet)) {
                if ((Constants.WARFARE.equals(attachment)
                        || Constants.PROPULSION.equals(attachment)
                        || Constants.CYBERNETIC.equals(attachment)
                        || Constants.BIOTIC.equals(attachment)
                        || Constants.WEAPON.equals(attachment))) {
                    attachment += "stat";
                }
            }
        }
        UnitHolder uH = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        uH.addToken("attachment_" + attachment + ".png");
        String msg = Msg.of("common.buttonHelperHeroes.putOn")
                .with("player", player.getRepresentationUnfogged())
                .with("attachment", attachment)
                .with("planet", Helper.getPlanetRepresentation(planet, game))
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    private static List<Button> getAttachmentAttach(Game game, Player player, String type, String attachment) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanetsAllianceMode()) {
            if (planet.toLowerCase().contains("custodia") || planet.contains("ghoti")) {
                continue;
            }
            Planet p = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (p != null
                    && (type.equalsIgnoreCase(p.getOriginalPlanetType())
                            || p.getTokenList().contains("attachment_titanspn.png"))) {
                buttons.add(Buttons.green(
                        "attachAttachment_" + planet + "_" + attachment, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        return buttons;
    }

    @ButtonHandler("findAttachmentInDeck_")
    public static void findAttachmentInDeck(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String type = buttonID.split("_")[1];
        int counter = 0;
        StringBuilder sb = new StringBuilder();
        MessageChannel channel = player.getCorrectChannel();
        if (!doesExploreDeckHaveAnAttachmentLeft(type, game)) {
            MessageHelper.sendMessageToChannel(
                    channel, "The " + type + " deck doesn't have any attachments left in it.");
            return;
        } else {
            ButtonHelper.deleteMessage(event);
        }
        while (counter < 40) {
            counter++;
            String cardID = game.drawExplore(type);
            ExploreModel explore = Mapper.getExplore(cardID);
            sb.append(explore.textRepresentation(Lang.of(game))).append(System.lineSeparator());
            if ("attach".equalsIgnoreCase(explore.getResolution())) {
                sb.append(player.getRepresentation())
                        .append(" Found attachment ")
                        .append(explore.getName());
                game.purgeExplore(cardID);
                MessageHelper.sendMessageToChannel(channel, sb.toString());
                String msg = player.getRepresentation() + ", please choose which planet this should be attached to.";
                MessageHelper.sendMessageToChannelWithButtons(
                        channel,
                        msg,
                        getAttachmentAttach(
                                game, player, type, explore.getAttachmentId().get()));
                return;
            }
        }
    }

    private static boolean doesExploreDeckHaveAnAttachmentLeft(String type, Game game) {
        List<String> deck = game.getExploreDeck(type);
        deck.addAll(game.getExploreDiscard(type));
        for (String cardID : deck) {
            ExploreModel explore = Mapper.getExplore(cardID);
            if ("attach".equalsIgnoreCase(explore.getResolution())) {
                return true;
            }
        }

        return false;
    }

    public static void resolveFlorzenHeroStep1(Player player, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (String attachment : getAttachmentsForFlorzenHero(game, player)) {
            String planet = substringBefore(attachment, "_");
            String attach = substringAfter(attachment, "_");
            buttons.add(Buttons.green(
                    "florzenHeroStep2_" + attachment,
                    Msg.of("common.buttonHelperHeroes.on")
                            .with("attach", attach)
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .build(game)));
        }
        String msg = player.getRepresentationUnfogged() + ", please choose the attachment you wish to steal.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("florzenHeroStep2_")
    public static void resolveFlorzenHeroStep2(
            Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        buttonID = buttonID.replace("florzenHeroStep2_", "");

        String planet = substringBefore(buttonID, "_");
        String attachment = substringAfter(buttonID, "_");
        List<Button> buttons = new ArrayList<>();
        Tile hs = player.getHomeSystemTile();
        for (UnitHolder uh : hs.getPlanetUnitHolders()) {
            String planet2 = uh.getName();
            buttons.add(Buttons.green(
                    "florzenAgentStep3_" + planet + "_" + planet2 + "_" + attachment,
                    Helper.getPlanetRepresentation(planet2, game)));
        }

        String msg = player.getRepresentationUnfogged()
                + ", please choose which of your home system planets you wish to attach" + attachment + "to.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("tnelisHeroAttach_")
    public static void resolveTnelisHeroAttach(
            Player tnelis, Game game, String buttonID, ButtonInteractionEvent event) {
        String soID = buttonID.split("_")[1];
        Map<String, Integer> customPOs = new HashMap<>(game.getRevealedPublicObjectives());
        for (Map.Entry<String, Integer> entry : customPOs.entrySet()) {
            if (entry.getKey().contains("Tnelis Hero")) {
                game.removeCustomPO(entry.getValue());
                String sb = "Removed Turra Sveyar, the Tnelis hero, from a secret objective.";
                MessageHelper.sendMessageToChannel(tnelis.getCorrectChannel(), sb);
            }
        }
        Integer poIndex = game.addCustomPO(
                "Tnelis Hero (" + Mapper.getSecretObjectivesJustNames().get(soID) + ")", 1);
        String sb = tnelis.getRepresentation() + " Attached Turra Sveyar, the Tnelis hero, to a secret objective ("
                + Mapper.getSecretObjectivesJustNames().get(soID)
                + "). This is represented in the bot as a custom objective (" + poIndex
                + ") and should only be scored by them. This custom objective will be removed/changed automatically if the hero is attached to another secret objective via button.";
        MessageHelper.sendMessageToChannel(tnelis.getCorrectChannel(), sb);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getTilesToGhotiHeroIn(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasShipsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                Button validTile = Buttons.green(
                        factionChecker + "ghotiHeroIn_" + tileEntry.getKey(),
                        tile.getRepresentationForButtons(game, player));
                buttons.add(validTile);
            }
        }
        Button validTile2 = Buttons.red(factionChecker + "deleteButtons", "Done");
        buttons.add(validTile2);
        return buttons;
    }

    public static List<Button> getUnitsToGlimmersHero(Player player, Tile tile) {
        String factionChecker = player.factionButtonChecker();
        Set<UnitType> allowedUnits = Set.of(
                UnitType.Destroyer,
                UnitType.Cruiser,
                UnitType.Carrier,
                UnitType.Dreadnought,
                UnitType.Flagship,
                UnitType.Warsun,
                UnitType.Fighter);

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
                Button validTile2 = Buttons.red(
                        factionChecker + "glimmersHeroOn_" + tile.getPosition() + "_" + unitName,
                        "Duplicate " + prettyName,
                        unitKey.unitEmoji());
                buttons.add(validTile2);
            }
        }
        Button validTile2 = Buttons.red(factionChecker + "deleteButtons", "Decline");
        buttons.add(validTile2);
        return buttons;
    }

    public static List<Button> getTilesToGlimmersHeroIn(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (FoWHelper.playerHasShipsInSystem(player, tileEntry.getValue())) {
                Tile tile = tileEntry.getValue();
                Button validTile = Buttons.green(
                        factionChecker + "glimmersHeroIn_" + tileEntry.getKey(),
                        tile.getRepresentationForButtons(game, player));
                buttons.add(validTile);
            }
        }
        Button validTile2 = Buttons.red(factionChecker + "deleteButtons", "Done");
        buttons.add(validTile2);
        return buttons;
    }

    public static void offerFreeSystemsButtons(Player player, Game game, GenericInteractionCreateEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            Planet planetReal = game.getPlanetsInfo().get(planet);
            if (!planet.contains("mr") && !planetReal.isHomePlanet(game) && !planetReal.isSpaceStation()) {
                buttons.add(
                        Buttons.green("freeSystemsHeroPlanet_" + planet, Helper.getPlanetRepresentation(planet, game)));
            }
        }
        String message = "Please choose the planet on which to use Count Otto P’may, the Free Systems hero.";
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
    }

    @ButtonHandler("freeSystemsHeroPlanet_")
    public static void freeSystemsHeroPlanet(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        String planet = buttonID.split("_")[1];
        Planet unitHolder = game.getPlanetsInfo().get(planet);
        unitHolder.addToken("token_dmz.png");
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            unitHolder.removeAllUnits(p2.getColor());
        }
        unitHolder.removeAllUnits(player.getColor());
        if (player.getExhaustedPlanets().contains(planet)) {
            PlanetService.refreshPlanet(player, planet);
        }
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Msg.of("common.buttonHelperHeroes.attachedCountOttoPMay")
                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planet, game)))
                        .build(game));
        ButtonHelper.deleteMessage(event);
    }

    private static Set<String> getTilesAdjacentToGheminaLadyAndFlagship(Player player, Game game) {
        Set<String> adjacentTiles = new LinkedHashSet<>();
        for (Tile tile : CheckUnitContainmentService.getTilesContainingPlayersUnits(
                game, player, UnitType.Lady, UnitType.Flagship)) {
            adjacentTiles.addAll(FoWHelper.getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false));
        }
        return adjacentTiles;
    }

    public static List<Button> getButtonsForGheminaLadyHero(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String pos : getTilesAdjacentToGheminaLadyAndFlagship(player, game)) {
            Tile tile = game.getTileByPosition(pos);
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    if (!player.getPlanetsAllianceMode().contains(planet.getName())
                            && !tile.isHomeSystem(game)
                            && !planet.getName().toLowerCase().contains("rex")) {
                        buttons.add(Buttons.green(
                                factionChecker + "gheminaLadyHero_" + planet.getName(),
                                Helper.getPlanetRepresentation(planet.getName(), game)));
                    }
                }
            }
        }
        return buttons;
    }

    public static List<Button> getButtonsForGheminaLordHero(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String pos : getTilesAdjacentToGheminaLadyAndFlagship(player, game)) {
            Tile tile = game.getTileByPosition(pos);
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                if (unitHolder instanceof Planet planet) {
                    Map<UnitKey, Integer> units = unitHolder.getUnits();
                    if (!player.getPlanetsAllianceMode().contains(planet.getName())
                            && !tile.isHomeSystem(game)
                            && !planet.getName().toLowerCase().contains("rex")
                            && (units == null || units.isEmpty())) {
                        buttons.add(Buttons.green(
                                factionChecker + "gheminaLordHero_" + planet.getName(),
                                Helper.getPlanetRepresentation(planet.getName(), game)));
                    }
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("gheminaLadyHero_")
    public static void resolveGheminaLadyHero(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planetName = buttonID.split("_")[1];
        UnitHolder unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planetName, game);
        StringBuilder destroyedUnits = new StringBuilder();
        for (Player p2 : game.getRealPlayers()) {
            destroyedUnits.append(unitHolder.getPlayersUnitListEmojisOnHolder(p2));
        }
        DestroyUnitService.destroyAllUnits(event, game.getTileFromPlanet(planetName), game, unitHolder, false);
        String planetRep = Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game);
        String msg = Msg.of("common.buttonHelperHeroes.destroyedAllUnitsOnThePlanet")
                .with("faction", player.getFactionEmoji())
                .with("destroyedUnits", destroyedUnits)
                .with("planetRep", planetRep)
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("gheminaLordHero_")
    public static void resolveGheminaLordHero(String buttonID, Player player, Game game, ButtonInteractionEvent event) {
        String planetID = FlipTileService.unlockMalliceIfNeeded(event, buttonID.split("_")[1], game);
        AddPlanetService.addPlanet(player, planetID, game, event, false);
        PlanetService.refreshPlanet(player, planetID);
        String planetRep = Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetID, game);
        String msg = Msg.of("common.buttonHelperHeroes.claimedThePlanetUsingTheLord")
                .with("faction", player.getFactionEmojiOrColor())
                .with("planetRep", planetRep)
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getPossibleTechForVeldyrToGainFromPlayer(Player veldyr, Player victim) {
        List<Button> techToGain = new ArrayList<>();
        List<String> techs = new ArrayList<>();
        for (String tech : victim.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (techM.isUnitUpgrade()) {
                if (!techM.getFaction().orElse("").isEmpty()) {
                    techM = Mapper.getTech(techM.getBaseUpgrade().orElse(tech));
                }
                for (String fTech : veldyr.getFactionTechs()) {
                    TechnologyModel techF = Mapper.getTech(fTech);
                    if (techF.isUnitUpgrade()) {
                        if (techF.getBaseUpgrade().orElse("").equalsIgnoreCase(techM.getAlias())) {
                            techM = techF;
                        }
                    }
                }
                if (!veldyr.getTechs().contains(techM.getAlias()) && !techs.contains(techM.getAlias())) {
                    techToGain.add(Buttons.green(
                            "getTech_" + techM.getAlias() + "__noPay", techM.localizedName(Lang.of(veldyr))));
                    techs.add(techM.getAlias());
                }
            }
        }
        return techToGain;
    }

    public static List<Button> getSaarHeroButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        List<Tile> tilesUsed = new ArrayList<>();
        for (Tile tile1 :
                CheckUnitContainmentService.getTilesContainingPlayersUnits(game, player, UnitType.Spacedock)) {
            for (String tile2Pos : FoWHelper.getAdjacentTilesAndNotThisTile(game, tile1.getPosition(), player, false)) {
                Tile tile2 = game.getTileByPosition(tile2Pos);
                if (!tilesUsed.contains(tile2)) {
                    tilesUsed.add(tile2);
                    buttons.add(Buttons.green(
                            "saarHeroResolution_" + tile2.getPosition(),
                            tile2.getRepresentationForButtons(game, player)));
                }
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
        return buttons;
    }

    @ButtonHandler("saarHeroResolution_")
    public static void resolveSaarHero(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[1];
        Tile tile = game.getTileByPosition(pos);
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            for (Player p2 : game.getRealPlayersNNeutral()) {
                if (p2 == player) {
                    continue;
                }
                String name = unitHolder.getName().replace("space", "");
                if (tile.containsPlayersUnits(p2)) {
                    int amountInf = unitHolder.getUnitCount(UnitType.Infantry, p2.getColor());
                    if (amountInf > 0) {
                        DestroyUnitService.destroyUnits(
                                event, tile, game, p2.getColor(), amountInf + " inf " + name, false);
                    }
                    int amountFF = unitHolder.getUnitCount(UnitType.Fighter, p2.getColor());
                    if (amountFF > 0) {
                        DestroyUnitService.destroyUnits(event, tile, game, p2.getColor(), amountFF + " ff", false);
                    }
                    if (amountFF + amountInf > 0 && p2.isRealPlayer()) {
                        sendToCardsInfo(
                                p2, Msg.of("common.heroes.saar.yourUnitsHit").with("player", nameArg(p2)));
                    }
                }
            }
        }
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("common.heroes.saar.destroyed")
                        .with("player", emojiArg(player))
                        .with("system", systemArg(tile, game, player)),
                game);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getNekroHeroButtons(Player player, Game game) {
        List<Button> techPlanets = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.containsPlayersUnits(player)) {
                for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                    if (unitHolder instanceof Planet planetHolder) {
                        String planet = planetHolder.getName();
                        if (ButtonHelper.checkForTechSkips(game, planet)) {
                            techPlanets.add(Buttons.gray(
                                    "nekroHeroStep2_" + planet,
                                    Mapper.getPlanet(planet).localizedName(Lang.of(game))));
                        }
                    }
                }
            }
        }
        return techPlanets;
    }

    @ButtonHandler("purgeCeldauriHero_")
    public static void purgeCeldauriHero(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        Leader playerLeader = player.unsafeGetLeader("celdaurihero");
        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), player.getFactionEmoji() + "You don't have Titus Flavius, the Celdauri hero.");
            return;
        }
        StringBuilder message = new StringBuilder(player.getRepresentation())
                .append(" played ")
                .append(Helper.getLeaderFullRepresentation(playerLeader));
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), message + " - Titus Flavius, the Celdauri hero, has been purged.");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.buttonHelperHeroes.titusFlaviusCeldauriHeroWas")
                            .build(game));
        }
        player.setTg(player.getCommodities() + player.getTg());
        Tile tile = game.getTileByPosition(buttonID.split("_")[1]);
        List<Button> buttons = new ArrayList<>();
        Button tgButton = Buttons.deleteButtons(Lang.of(game));
        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            if (player.getPlanets().contains(uH.getName())) {
                String planet = uH.getName();
                Button sdButton = Buttons.green(
                        "winnuStructure_sd_" + planet,
                        Msg.of("common.buttonHelperHeroes.place1SpaceDockOn")
                                .with("planet", Helper.getPlanetRepresentation(planet, game))
                                .build(game));
                buttons.add(sdButton);
            }
        }
        buttons.add(tgButton);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationUnfogged() + " Use buttons to place 1 space dock on a planet you control",
                buttons);
        List<Button> buttons2 = Helper.getPlaceUnitButtons(event, player, game, tile, "celdauriHero", "place");
        String message2 = player.getRepresentation() + " Use the buttons to produce units. ";
        String message3 = "You have " + Helper.getProductionValue(player, game, tile, false)
                + " PRODUCTION value in this system\n";
        if (Helper.getProductionValue(player, game, tile, false) > 0
                && game.playerHasLeaderUnlockedOrAlliance(player, "cabalcommander")) {
            message3 +=
                    ". You also have the That Which Molds Flesh, the Vuil'raith commander, which allows you to produce 2 fighters/infantry that don't count towards PRODUCTION limit.\n";
        }
        MessageHelper.sendMessageToChannel(event.getChannel(), message.toString());
        MessageHelper.sendSpendSummaryToChannel(
                event.getChannel(), message3 + ButtonHelper.getListOfStuffAvailableToSpend(player, game, tile, true));
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message2, buttons2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("purgeMentakHero_")
    public static void purgeMentakHero(Player player, Game game, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("mentakhero");
        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), Msg.of("common.heroes.mentak.missing").with("player", emojiArg(player)), game);
            return;
        }
        String message = build(
                Msg.of("common.heroes.played")
                        .with("player", nameArg(player))
                        .with("leader", Arg.raw(Helper.getLeaderFullRepresentation(playerLeader))),
                Lang.of(game));
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    message + " " + build(Msg.of("common.heroes.mentak.purged"), Lang.of(game)));
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.buttonHelperHeroes.ipswitchLooseCannonMentakHero")
                            .build(game));
        }

        MessageHelper.sendMessageToChannel(event.getChannel(), message);
        game.setStoredValue("mentakHero", player.getFaction());
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("refreshBelkoseaHero")
    public static void refreshBelkoseaHero(Player player, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("belkoseahero");
        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), player.getFactionEmoji() + "You don't have the Belkosea hero.");
            return;
        }
        String message =
                player.getRepresentation() + " refreshed " + Helper.getLeaderFullRepresentation(playerLeader) + ".";
        playerLeader.setExhausted(false);

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("exhaustBelkoseaHero")
    public static void exhaustBelkoseaHero(Player player, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("belkoseahero");
        if (playerLeader == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), player.getFactionEmoji() + "You don't have the Belkosea hero.");
            return;
        }
        String message =
                player.getRepresentation() + " exhausted " + Helper.getLeaderFullRepresentation(playerLeader) + ".";
        playerLeader.setExhausted(true);

        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                message
                        + "\nYou will have to use the \"Assign Hits\" button when ANTI-FIGHTER BARRAGE is rolled, since the bot will not know how to auto-assign the produced hits.");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    @ButtonHandler("purgeTech_")
    public static void purgeTech(Player player, ButtonInteractionEvent event, String buttonID) {
        String techID = buttonID.replace("purgeTech_", "");
        player.purgeTech(techID);
        String msg = player.getRepresentationUnfogged() + " purged _"
                + Mapper.getTech(techID).getName() + "_.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
        DSHelperBreakthroughs.doLanefirBtCheck(player.getGame(), player);
    }

    @ButtonHandler("dwsHeroPurge_")
    public static void dwsHeroPurge(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String techID = buttonID.replace("dwsHeroPurge_", "");
        Arg.Value tech = Arg.raw(Mapper.getTech(techID).getName());
        sendToCorrectChannel(
                player,
                Msg.of("common.heroes.deepwrought.purged")
                        .with("player", unfoggedArg(player))
                        .with("tech", tech));
        for (Player p2 : game.getRealPlayers()) {
            boolean owned = p2.getTechs().contains(techID);
            if (owned) {
                ButtonHelperActionCards.resolveResearch(game, p2, event);
            }
            sendToCorrectChannel(
                    p2,
                    Msg.of("common.heroes.deepwrought.yoursPurged")
                            .with("player", unfoggedArg(p2))
                            .with("tech", tech)
                            .with("owned", owned ? "yes" : "no"));
            p2.purgeTech(techID);
        }

        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getCabalHeroButtons(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> empties = new ArrayList<>();

        List<Tile> tiles = new ArrayList<>();
        if (game.isTwilightsFallMode()) {
            for (Tile tile : game.getTileMap().values()) {
                if (tile.isGravityRift(game, player)) {
                    tiles.add(tile);
                }
            }
        } else {
            for (Player p : game.getRealPlayers()) {
                if (p.hasTech("dt2")
                        || p.getUnitsOwned().contains("cabal_spacedock")
                        || p.getUnitsOwned().contains("cabal_spacedock2")
                        || p.hasTech("absol_dt2")
                        || p.getUnitsOwned().contains("absol_cabal_spacedock")
                        || p.getUnitsOwned().contains("absol_cabal_spacedock2")) {
                    tiles.addAll(
                            CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p, UnitType.Spacedock));
                }
            }
        }

        List<Tile> adjTiles = new ArrayList<>();
        if (RiftSetModeService.isActive(game)) {
            tiles = RiftSetModeService.getAllTilesWithRift(game);
            adjTiles.addAll(tiles);
        }
        for (Tile tile : tiles) {
            for (String pos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true)) {
                Tile tileToAdd = game.getTileByPosition(pos);
                if (!tileToAdd.getTileModel().isHyperlane()
                        && !adjTiles.contains(tileToAdd)
                        && FoWHelper.otherPlayersHaveShipsInSystem(player, tileToAdd, game)) {
                    adjTiles.add(tileToAdd);
                }
            }
        }

        for (Tile tile : adjTiles) {
            empties.add(Buttons.blue(
                    factionChecker + "cabalHeroTile_" + tile.getPosition(),
                    Msg.of("common.heroes.cabal.roll.button").with("system", systemArg(tile, game, player)),
                    Lang.of(game)));
        }
        SortHelper.sortButtonsByTitle(empties, Lang.of(game));
        return empties;
    }

    public static List<Button> getEmpyHeroButtons(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        var frontierTokenId = Mapper.getTokenID(Constants.FRONTIER);
        return game.getTileMap().values().stream()
                .filter(tile -> FoWHelper.playerHasShipsInSystem(player, tile))
                .filter(tile ->
                        tile.getUnitHolders().get("space").getTokenList().contains(frontierTokenId))
                .map(tile -> Buttons.blue(
                        factionChecker + "exploreFront_" + tile.getPosition(),
                        Msg.of("common.heroes.empyrean.explore.button").with("system", systemArg(tile, game, player)),
                        Lang.of(game)))
                .toList();
    }

    @ButtonHandler("naaluOracleSend_")
    public static void sendOracleNote(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        resolveNaaluHeroSend(player, game, buttonID, event);
    }

    @ButtonHandler("naaluHeroSend")
    public static void resolveNaaluHeroSend(Player p1, Game game, String buttonID, ButtonInteractionEvent event) {
        boolean oracle = buttonID.startsWith("naaluOracleSend_");
        buttonID = buttonID.substring(buttonID.indexOf('_') + 1);
        String factionToTrans = buttonID.substring(0, buttonID.indexOf('_'));
        String amountToTrans = buttonID.substring(buttonID.indexOf('_') + 1);
        Player p2 = game.getPlayerFromColorOrFaction(factionToTrans);
        if (p2 == null) {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(), Msg.of("common.game.secondManual").build(game));
            return;
        }
        String id = null;
        int pnIndex;
        pnIndex = Integer.parseInt(amountToTrans);
        for (Map.Entry<String, Integer> pn : p1.getPromissoryNotes().entrySet()) {
            if (pn.getValue().equals(pnIndex)) {
                id = pn.getKey();
            }
        }
        if (id == null) {
            MessageHelper.sendMessageToChannel(
                    p1.getCorrectChannel(),
                    Msg.of("common.buttonHelperHeroes.couldNotResolvePromissoryNote")
                            .build(game));
            return;
        }
        if (HubrisAllianceRule.refuses(p2, id)) {
            MessageHelper.sendMessageToChannel(p1.getCardsInfoThread(), HubrisAllianceRule.refusal(p1, p2));
            return;
        }
        p1.removePromissoryNote(id);
        p2.setPromissoryNote(id);
        if (id.contains("dspnveld") && !p2.getAllianceMembers().contains(p1.getFaction())) {
            PromissoryNoteHelper.resolvePNPlay(id, p2, game, event);
        }
        boolean sendSftT = false;
        boolean sendAlliance = false;
        String promissoryNoteOwner = Mapper.getPromissoryNote(id).getOwner();
        if ((id.endsWith("_sftt") || id.endsWith("_an"))
                && !promissoryNoteOwner.equals(p2.getFaction())
                && !promissoryNoteOwner.equals(p2.getColor())
                && !p2.isPlayerMemberOfAlliance(game.getPlayerFromColorOrFaction(promissoryNoteOwner))) {
            p2.addPromissoryNoteToPlayArea(id);
            if (id.endsWith("_sftt")) {
                sendSftT = true;
            } else {
                sendAlliance = true;
            }
        }
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, p1, false);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, p2, false);
        String sent = sendSftT ? "sftt" : sendAlliance ? "alliance" : "hand";
        sendToCorrectChannel(p2, naaluHeroSent(p1, sent, p2.getRepresentationNoPing(), true));
        if (game.isFowMode()) {
            sendToCorrectChannel(p1, naaluHeroSent(p1, sent, p2.getColorIfCanSeeStats(p1), false));
        }
        if (oracle) NaaluButtonHandler.HERO_TRACKER.sent(game, p2, p1);
        ButtonHelper.deleteMessage(event);
        Helper.checkEndGame(game, p2);
    }

    private static Msg naaluHeroSent(Player sender, String sent, String receiver, boolean period) {
        return Msg.of("common.heroes.naalu.sent")
                .with("player", Arg.raw(sender.getRepresentationNoPing()))
                .with("sent", sent)
                .with("receiver", Arg.raw(receiver))
                .with("period", period ? "yes" : "no");
    }

    public static void resolveNivynHeroSustainEverything(Game game, Player nivyn) {
        for (Tile tile : game.getTileMap().values()) {
            for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
                Map<UnitKey, Integer> units = unitHolder.getUnits();
                for (Player player : game.getRealPlayers()) {
                    for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                        if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                        UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                        if (unitModel == null) continue;
                        UnitKey unitKey = unitEntry.getKey();
                        int damagedUnits = 0;
                        if (unitHolder.getUnitDamage() != null
                                && unitHolder.getUnitDamage().get(unitKey) != null) {
                            damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                        }
                        int totalUnits = unitEntry.getValue() - damagedUnits;
                        if (totalUnits > 0
                                && unitModel.getSustainDamage()
                                && (player != nivyn || !"mech".equalsIgnoreCase(unitModel.getBaseType()))) {
                            tile.addUnitDamage(unitHolder.getName(), unitKey, totalUnits);
                            StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                        }
                    }
                }
            }
        }
    }

    public static void offerStealRelicButtons(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        String faction = buttonID.split("_")[1];
        Player victim = game.getPlayerFromColorOrFaction(faction);
        List<Button> buttons = new ArrayList<>();
        for (String relic : victim.getRelics()) {
            buttons.add(Buttons.green(
                    "stealRelic_" + victim.getFaction() + "_" + relic,
                    Msg.of("common.heroes.steal.button")
                            .with("relic", Mapper.getRelic(relic).localizedName(Lang.of(game)))
                            .build(game)));
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        String msg = Msg.of("common.heroes.stealRelic")
                .with("player", player.getRepresentationUnfogged())
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("stealRelic_")
    public static void stealRelic(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        ButtonHelper.deleteMessage(event);
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        String relic = buttonID.replace("stealRelic_" + faction + "_", "");
        String msg = player.getFactionEmojiOrColor() + " stole "
                + Mapper.getRelic(relic).getName() + " from " + p2.getFactionEmojiOrColor();
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
        }
        boolean exhausted = p2.getExhaustedRelics().contains(relic);
        p2.removeRelic(relic);
        player.addRelic(relic);
        if (exhausted) {
            p2.removeExhaustedRelic(relic);
            player.addExhaustedRelic(relic);
        }

        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
    }

    public static void resolvDihmohnHero(Game game) {
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        UnitHolder unitHolder = tile.getUnitHolders().get("space");
        Map<UnitKey, Integer> units = unitHolder.getUnits();
        for (Player player : game.getRealPlayers()) {
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;
                UnitModel unitModel = player.getUnitFromUnitKey(unitEntry.getKey());
                if (unitModel == null) continue;
                UnitKey unitKey = unitEntry.getKey();
                int damagedUnits = 0;
                if (unitHolder.getUnitDamage() != null
                        && unitHolder.getUnitDamage().get(unitKey) != null) {
                    damagedUnits = unitHolder.getUnitDamage().get(unitKey);
                }
                int totalUnits = unitEntry.getValue() - damagedUnits;
                if (totalUnits > 0 && unitModel.getIsShip()) {
                    tile.addUnitDamage(unitHolder.getName(), unitKey, totalUnits);
                    StonebornUnitHandler.syncMobileMountainDamage(game, player, unitKey);
                }
            }
        }
    }

    @ButtonHandler("augerHeroSwap.")
    public static void augersHeroSwap(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        buttonID = buttonID.replace("augerHeroSwap.", "");
        String id = substringAfter(buttonID, ".");
        String num = substringBefore(buttonID, ".");
        if ("1".equalsIgnoreCase(num)) {
            game.swapPublicObjectiveOut(1, 0, id);
        } else {
            game.swapPublicObjectiveOut(2, 0, id);
        }
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                player.getRepresentationUnfogged() + " put "
                        + Mapper.getPublicObjective(id).getName()
                        + " as next up. Feel free to peek at it to confirm it worked");
        // GameSaveLoadManager.saveMap(game, event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("augersHeroStart_")
    public static void augersHeroResolution(Player player, Game game, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        if ("1".equalsIgnoreCase(buttonID.split("_")[1])) {
            if (game.getPublicObjectives1Peekable().isEmpty()) {
                game.setUpPeekableObjectives(1, 1);
            }
            for (int x = 0; x < 3; x++) {
                String obj = game.getTopPublicObjective(1);
                PublicObjectiveModel po = Mapper.getPublicObjective(obj);
                buttons.add(Buttons.green(
                        "augerHeroSwap.1." + obj,
                        Msg.of("common.heroes.augers.button")
                                .with("objective", po.localizedName(Lang.of(player)))
                                .build(player)));
            }
        } else {
            for (int x = 0; x < 3; x++) {
                String obj = game.getTopPublicObjective(2);
                PublicObjectiveModel po = Mapper.getPublicObjective(obj);
                buttons.add(Buttons.green(
                        "augerHeroSwap.2." + obj,
                        Msg.of("common.heroes.augers.button")
                                .with("objective", po.localizedName(Lang.of(player)))
                                .build(player)));
            }
        }
        buttons.add(Buttons.red("deleteButtons", Msg.of("common.faction.keep.button"), Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("common.heroes.augers")
                        .with("player", player.getRepresentationUnfogged())
                        .build(game),
                buttons);
    }

    @ButtonHandler("poisonHeroInitiation")
    public static void resolvePoisonHeroInitiation(Player player, Game game, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("poisonhero");
        StringBuilder message2 = new StringBuilder(player.getRepresentation())
                .append(" played ")
                .append(Helper.getLeaderFullRepresentation(playerLeader));
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), message2 + " - The Oracle, the Poison hero, has been purged. \n\n ");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.buttonHelperHeroes.oraclePoisonHeroWasNot").build(game));
        }
        ButtonHelperTwilightsFallActionCards.resolvePoison(game, player);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("kyroHeroInitiation")
    public static void resolveKyroHeroInitiation(Player player, Game game, ButtonInteractionEvent event) {
        Leader playerLeader = player.unsafeGetLeader("kyrohero");
        StringBuilder message2 = new StringBuilder(player.getRepresentation())
                .append(" played ")
                .append(Helper.getLeaderFullRepresentation(playerLeader));
        boolean purged = PlayHeroService.removeLeader(game, player, playerLeader);
        if (purged) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), message2 + " - Speygh, the Kyro hero, has been purged. \n\n");
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.buttonHelperHeroes.speyghKyroHeroWasNot").build(game));
        }
        int dieResult = player.getLowestSC();
        game.setStoredValue("kyroHeroSC", dieResult + "");
        game.setStoredValue("kyroHeroPlayer", player.getFaction());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Helper.getSCName(dieResult, game) + ", has been marked with Speygh, the Kyro hero"
                        + (game.isFrankenGame()
                                ? ", and the faction that played the hero as " + player.getFaction()
                                : "")
                        + ".");
        ButtonHelper.deleteMessage(event);
    }

    public static void offerOlradinHeroFlips(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("olradinHeroFlip_people", Msg.of("common.faction.people.button"), Lang.of(player)));
        buttons.add(Buttons.green(
                "olradinHeroFlip_environment", Msg.of("common.faction.environment.button"), Lang.of(player)));
        buttons.add(Buttons.green("olradinHeroFlip_economy", Msg.of("common.faction.economy.button"), Lang.of(player)));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(player)));
        String msg = player.getRepresentation() + " you may flip one policy.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("olradinHeroFlip_")
    public static void olradinHeroFlipPolicy(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        int positivePolicies = 0;
        String policy = buttonID.split("_")[1];
        // go through each option and set the policy accordingly
        String msg = player.getRepresentation() + " ";
        if ("people".equalsIgnoreCase(policy)) {
            if (player.hasAbility("policy_the_people_connect")) {
                player.removeAbility("policy_the_people_connect");
                msg += "removed _Policy - The People: Connect ➕_ and added _Policy - The People: Control ➖_.";
                player.addAbility("policy_the_people_control");
            } else if (player.hasAbility("policy_the_people_control")) {
                player.removeAbility("policy_the_people_control");
                msg += "removed _Policy - The People: Control ➖_ and added _Policy - The People: Connect ➕_.";
                player.addAbility("policy_the_people_connect");
            }
        }
        if ("environment".equalsIgnoreCase(policy)) {
            if (player.hasAbility("policy_the_environment_preserve")) {
                player.removeAbility("policy_the_environment_preserve");
                msg +=
                        "removed _Policy - The Environment: Preserve ➕_ and added _Policy - The Environment: Plunder ➖_.";
                player.addAbility("policy_the_environment_plunder");
            } else if (player.hasAbility("policy_the_environment_plunder")) {
                player.removeAbility("policy_the_environment_plunder");
                msg +=
                        "removed _Policy - The Environment: Plunder ➖_ and added _Policy - The Environment: Preserve ➕_.";
                player.addAbility("policy_the_environment_preserve");
            }
        }
        if ("economy".equalsIgnoreCase(policy)) {
            if (player.hasAbility("policy_the_economy_empower")) {
                player.removeAbility("policy_the_economy_empower");
                msg += "removed _Policy - The Economy: Empower ➕_";
                player.addAbility("policy_the_economy_exploit");
                msg +=
                        " and added _Policy - The Economy: Exploit ➖_. Decreased commodities total by 1 (double check the value is correct).";
            } else if (player.hasAbility("policy_the_economy_exploit")) {
                player.removeAbility("policy_the_economy_exploit");
                msg += "removed _Policy - The Economy: Exploit ➖_";
                player.addAbility("policy_the_economy_empower");
                msg += " and added _Policy - The Economy: Empower ➕_.";
            }
        }
        player.removeOwnedUnitByID("olradin_mech");
        player.removeOwnedUnitByID("olradin_mech_positive");
        player.removeOwnedUnitByID("olradin_mech_negative");
        String unitModelID;
        if (!player.hasAbility("policy_the_economy_exploit")) {
            positivePolicies++;
        }
        if (!player.hasAbility("policy_the_environment_plunder")) {
            positivePolicies++;
        }
        if (player.hasAbility("policy_the_people_connect")) {
            positivePolicies++;
        }
        if (positivePolicies >= 2) {
            unitModelID = "olradin_mech_positive";
        } else {
            unitModelID = "olradin_mech_negative";
        }
        if (!player.getGame().isTwilightsFallMode()) {
            player.addOwnedUnitByID(unitModelID);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
        DiscordantStarsHelper.checkOlradinMech(game);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getGhostHeroTilesStep1(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : game.getTileMap().values()) {
            if (tile.getPosition().contains("t") || tile.getPosition().contains("b") || tile.isFracture()) {
                continue;
            }
            if (FoWHelper.doesTileHaveWHs(game, tile.getPosition()) || FoWHelper.playerHasUnitsInSystem(player, tile)) {
                buttons.add(Buttons.gray(
                        "creussHeroStep1_" + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
            }
        }
        return buttons;
    }

    public static List<Button> getJolNarHeroSwapOutOptions(Player player) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (String tech : player.getTechs()) {
            TechnologyModel techM = Mapper.getTech(tech);
            if (!techM.isUnitUpgrade()) {
                buttons.add(
                        Buttons.gray(factionChecker + "jnHeroSwapOut_" + tech, techM.localizedName(Lang.of(player))));
            }
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.forCorrectChannel(player)));
        return buttons;
    }

    public static List<Button> getBenediction1stTileOptions(Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();
        for (Tile tile1 : game.getTileMap().values()) {
            String pos1 = tile1.getPosition();
            for (Player p2 : game.getRealPlayersNNeutral()) {
                if (FoWHelper.playerHasShipsInSystem(p2, tile1)) {
                    boolean adjacentPeeps = false;
                    // TODO: Benediction moves ships; should it obey Travel Ban (mahact.md VIII) via forMovement()?
                    for (String pos2 : Adjacency.of(game, p2).forEffects().from(pos1)) {
                        if (pos1.equalsIgnoreCase(pos2)) {
                            continue;
                        }
                        Tile tile2 = game.getTileByPosition(pos2);
                        if (FoWHelper.otherPlayersHaveShipsInSystem(p2, tile2, game)) {
                            adjacentPeeps = true;
                        }
                    }
                    if (adjacentPeeps) {
                        buttons.add(Buttons.gray(
                                factionChecker + "benedictionStep1_" + pos1,
                                tile1.getRepresentationForButtons(game, player)));
                    }
                    break;
                }
            }
        }
        BlindSelectionService.filterForBlindPositionSelection(
                game, player, buttons, factionChecker + "benedictionStep1");
        return buttons;
    }

    public static void startVadenHero(Game game, Player vaden) {
        List<Button> buttons = new ArrayList<>();

        for (Player target : game.getRealPlayers()) {
            if (vaden.getDebtTokenCount(target.getColor(), Constants.VADEN_DEBT_POOL) > 0) {
                Button button;
                String prefix = "vadenHeroClearDebt";
                String faction = target.getFaction();
                if (!game.isFowMode() && !faction.contains("franken")) {
                    button = Buttons.gray(
                            prefix + "_" + faction, target.getFactionModel().getShortName());
                    button = button.withEmoji(Emoji.fromFormatted(target.getFactionEmoji()));
                } else {
                    button = Buttons.gray(prefix + "_" + target.getColor(), target.getColor());
                }
                buttons.add(button);
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(
                vaden.getCorrectChannel(), Msg.of("common.game.useButtons").build(game), buttons);
    }

    @ButtonHandler("vadenHeroClearDebt")
    public static void vadenHeroClearDebt(Game game, Player vaden, ButtonInteractionEvent event, String buttonID) {
        Player target = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<Button> buttons = new ArrayList<>();
        if (target.getTg() > 0) {
            buttons.add(Buttons.green(
                    "sendVadenHeroSomething_" + vaden.getFaction() + "_tg",
                    Msg.of("common.faction.sendTrade.button"),
                    Lang.of(game)));
        }
        if (target.getCommodities() > 1) {
            buttons.add(Buttons.gray(
                    "sendVadenHeroSomething_" + vaden.getFaction() + "_comms",
                    Msg.of("common.faction.sendGoods.button"),
                    Lang.of(game)));
        }
        buttons.add(Buttons.red(
                "sendVadenHeroSomething_" + vaden.getFaction() + "_pn",
                Msg.of("common.faction.sendNote.button"),
                Lang.of(game)));
        vaden.clearDebt(target, 1, Constants.VADEN_DEBT_POOL);
        MessageHelper.sendMessageToChannel(
                vaden.getCorrectChannel(),
                vaden.getRepresentation() + " returned 1 debt tokens owned by " + target.getRepresentation(false, true)
                        + ", from their \"Shark Loans\" pool, using Putriv Sirvonsk, the Vaden hero."
                        + " Buttons have been sent to their `#cards-info` thread to resolve.");
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCardsInfoThread(),
                target.getRepresentationUnfogged()
                        + ", please choose something to give due to Putriv Sirvonsk, the Vaden hero,"
                        + " returning one of your tokens (\"your kneecaps\" are not an option).",
                buttons);
        if (vaden.getDebtTokenCount(target.getColor(), Constants.VADEN_DEBT_POOL) == 0) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        }
    }

    @ButtonHandler("sendVadenHeroSomething_")
    public static void sendVadenHeroSomething(Player player, Game game, String buttonID, ButtonInteractionEvent event) {
        String tgOrComm = buttonID.split("_")[2];
        Player vaden = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ButtonHelper.deleteMessage(event);

        String msg = player.getRepresentation(false, true) + " sent ";
        if ("tg".equalsIgnoreCase(tgOrComm)) {
            msg += " 1 trade good to " + vaden.getRepresentation(false, true)
                    + " as a result of playing Putriv Sirvonsk, the Vaden Hero.";
            if (player.getTg() > 0) {
                vaden.setTg(vaden.getTg() + 1);
                player.setTg(player.getTg() - 1);
            } else {
                MessageHelper.sendMessageToChannel(
                        event.getMessageChannel(),
                        player.getRepresentationUnfogged()
                                + " you had no trade goods to send, so no no trade goods have been sent.");
                return;
            }
        } else {
            if ("comms".equalsIgnoreCase(tgOrComm)) {
                msg += " 2 commodities to " + vaden.getRepresentation(false, true)
                        + " as a result of playing Putriv Sirvonsk, the Vaden Hero.";
                if (player.getCommodities() > 1) {
                    vaden.setTg(vaden.getTg() + 2);
                    player.setCommodities(player.getCommodities() - 2);
                } else {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            player.getRepresentationUnfogged()
                                    + " you didn't have 2 commodities to send, so no commodities were sent.");
                    return;
                }
            } else {
                msg = player.getRepresentation(false, true)
                        + " will send 1 promissory note as a result of playing Putriv Sirvonsk, the Vaden Hero.";
                List<Button> stuffToTransButtons = ButtonHelper.getForcedPNSendButtons(game, vaden, player);
                String message = player.getRepresentationUnfogged()
                        + ", please choose the promissory you are obligated to send.";
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(), message, stuffToTransButtons);
            }
        }
        FoWHelper.notifyPlayerAndAffectedInFog(game, player, vaden, msg);
    }

    public static void killShipsSardakkHero(Player player, Game game, ButtonInteractionEvent event) {
        String pos1 = game.getActiveSystem();
        Tile tile1 = game.getTileByPosition(pos1);
        for (Map.Entry<String, UnitHolder> entry : tile1.getUnitHolders().entrySet()) {
            UnitHolder unitHolder = entry.getValue();
            Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());
            if (unitHolder instanceof Planet) continue;
            for (Map.Entry<UnitKey, Integer> unitEntry : units.entrySet()) {
                if (!player.unitBelongsToPlayer(unitEntry.getKey())) continue;

                UnitKey unitKey = unitEntry.getKey();
                int totalUnits = unitEntry.getValue();
                if (unitKey.unitType() != UnitType.Infantry && unitKey.unitType() != UnitType.Mech) {
                    var parsedUnit = new ParsedUnit(unitKey, totalUnits, Constants.SPACE);
                    RemoveUnitService.removeUnit(event, tile1, game, parsedUnit);
                }
            }
        }
    }

    public static void checkForMykoHero(Game game, String hero, Player player) {
        if (player.hasLeaderUnlocked("mykomentorihero")) {
            List<Leader> leaders = new ArrayList<>(player.getLeaders());
            for (Leader leader : leaders) {
                if (leader.getId().contains("hero")) {
                    player.removeLeader(leader);
                }
            }
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("mykoheroSteal_" + hero, "Copy " + hero));
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        for (Player p2 : game.getRealPlayers()) {
            if (p2.hasLeaderUnlocked("mykomentorihero")) {
                String msg = p2.getRepresentationUnfogged()
                        + " you have the opportunity to use Coprinus Comatus, the Myko-Mentori hero, to grab the ability of the hero "
                        + hero
                        + ". Use buttons to resolve";
                MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
            }
        }
    }

    @ButtonHandler("mykoheroSteal_")
    public static void resolveMykoHero(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String hero = buttonID.split("_")[1];
        PlayHeroService.playHero(event, game, player, player.unsafeGetLeader("mykomentorihero"));
        player.addLeader(hero);
        UnlockLeaderService.unlockLeader(hero, game, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), FrankenLeaderService.getAddLeaderText(player, hero));
        ButtonHelper.deleteMessage(event);
    }

    public static void resolveBentorHero(Game game, Player player) {
        for (String planet : player.getPlanetsAllianceMode()) {
            Planet unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
            if (unitHolder == null) {
                continue;
            }
            Planet planetReal = unitHolder;
            List<Button> buttons = ButtonHelper.getPlanetExplorationButtons(game, planetReal, player);
            if (buttons != null && !buttons.isEmpty()) {
                String message = Msg.of("common.buttonHelperHeroes.clickButtonToExplore")
                        .with("planet", Helper.getPlanetRepresentation(planet, game))
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
        }
    }

    public static void resolveToldarHero(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        String message =
                player.getRepresentation() + ", please choose the objective that you wish to attach your hero to."
                        + " You will draw 1 secret objective whenever another player scores it, and the player(s) with the fewest victory points will not need to meet its requirements in order to score it.";
        for (String obj : game.getRevealedPublicObjectives().keySet()) {
            if (Mapper.getPublicObjective(obj) != null) {
                buttons.add(Buttons.gray(
                        player.factionButtonChecker() + "toldarHero_" + obj,
                        Mapper.getPublicObjective(obj).localizedName(Lang.of(game))));
            }
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    @ButtonHandler("toldarHero_")
    public static void toldarHero(Game game, Player player, String buttonID) {
        String obj = buttonID.replace("toldarHero_", "");
        game.setStoredValue("toldarHeroObj", obj);
        game.setStoredValue("toldarHeroPlayer", player.getFaction());
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " successfully attached hero to " + toldarHeroObjectiveName(obj) + ".");
    }

    private static String toldarHeroObjectiveName(String objectiveReference) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(objectiveReference);
        return objective == null ? objectiveReference : objective.getName();
    }

    public static boolean isToldarHeroObjective(Game game, String publicObjectiveId) {
        String attached = game.getStoredValue("toldarHeroObj");
        if (attached.isEmpty() || publicObjectiveId == null) {
            return false;
        }
        return attached.equalsIgnoreCase(publicObjectiveId) || legacyAttachedByName(attached, publicObjectiveId);
    }

    private static boolean legacyAttachedByName(String attachedName, String publicObjectiveId) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(publicObjectiveId);
        return objective != null && attachedName.equalsIgnoreCase(objective.getName());
    }

    public static List<Button> getWinnuHeroSCButtons(Game game) {
        List<Button> scButtons = new ArrayList<>();
        for (Integer sc : game.getSCList()) {
            if (sc <= 0) continue; // some older games have a 0 in the list of SCs
            Button button;
            String label = Helper.getSCName(sc, game);
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
            if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                button = Buttons.gray("winnuHero_" + sc, label, scEmoji);
            } else {
                button = Buttons.gray("winnuHero_" + sc, sc + " " + label);
            }
            scButtons.add(button);
        }
        return scButtons;
    }

    public static List<Button> getNRAHeroButtons(Game game, Player naaz) {
        List<Button> scButtons = new ArrayList<>();
        if (isUnplayedForNaazHero(game, naaz, 1)) {
            scButtons.add(Buttons.spendAndGainCommandTokens(Lang.of(game)));
            // scButtons.add(Buttons.red("leadershipExhaust", "Exhaust Planets"));
        }
        if (isUnplayedForNaazHero(game, naaz, 2)) {
            scButtons.add(Buttons.diploReadyTwoPlanets(Lang.of(game)));
        }
        if (isUnplayedForNaazHero(game, naaz, 3)) {
            scButtons.add(Buttons.gray(
                    "draw2 AC", Msg.of("common.faction.draw.button"), Lang.of(game), CardEmojis.getACEmoji(game)));
        }
        if (isUnplayedForNaazHero(game, naaz, 4)) {
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK);
            scButtons.add(Buttons.CONSTRUCTION_PLACE_1_PDS);
        }
        if (isUnplayedForNaazHero(game, naaz, 5)) {
            scButtons.add(Buttons.replenishCommodities(Lang.of(game)));
        }
        if (isUnplayedForNaazHero(game, naaz, 6)) {
            scButtons.add(Buttons.warfareBuildAtHome(Lang.of(game)));
        }
        if (isUnplayedForNaazHero(game, naaz, 7)) {
            scButtons.add(Buttons.getATech(Lang.of(game)));
        }
        if (isUnplayedForNaazHero(game, naaz, 8)) {
            scButtons.add(Buttons.nonScDrawSecretObjective(Lang.of(game)));
        }
        scButtons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        return scButtons;
    }

    private static boolean isUnplayedForNaazHero(Game game, Player naaz, int cardNumber) {
        int sc = MegagameGroupService.groupCardFor(game, naaz, cardNumber);
        return game.getScPlayed().get(sc) == null || !game.getScPlayed().get(sc);
    }

    public static List<Button> getSecondaryButtons(Game game) {
        List<Button> scButtons = new ArrayList<>();
        scButtons.add(Buttons.spendAndGainCommandTokens(Lang.of(game)));
        // scButtons.add(Buttons.red("leadershipExhaust", "Exhaust Planets"));

        scButtons.add(Buttons.diploReadyTwoPlanets(Lang.of(game)));

        scButtons.add(Buttons.gray(
                "draw2 AC", Msg.of("common.faction.draw.button"), Lang.of(game), CardEmojis.getACEmoji(game)));

        scButtons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK);
        scButtons.add(Buttons.CONSTRUCTION_PLACE_1_PDS);

        scButtons.add(Buttons.replenishCommodities(Lang.of(game)));

        scButtons.add(Buttons.warfareBuildAtHome(Lang.of(game)));

        scButtons.add(Buttons.getATech(Lang.of(game)));

        scButtons.add(Buttons.nonScDrawSecretObjective(Lang.of(game)));

        scButtons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));

        return scButtons;
    }
}
