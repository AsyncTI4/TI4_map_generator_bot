package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Space;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.AgendaHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.map.FractureService;
import ti4.service.regex.RegexService;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.UnitMessages;

public final class TeHelperTechs {
    private static final String BLUE_REVERIE_EXECUTIVE_ORDER = "executiveOrderBr";

    // Generic Tech
    public static void resolveMagen(Game game, Player player, Tile tile, boolean bulwark) {
        int total = 0;
        UnitKey infKey = Units.getUnitKey(UnitType.Infantry, player.getColorID());
        String ability = bulwark ? "_Black Trench Bulwark_" : "_Magen Defense Grid_";
        StringBuilder msg = new StringBuilder(Msg.of("tech.teTechs.magen.resolved")
                .withPlayer(player, PlayerForm.FACTION_EMOJI)
                .with("ability", ability)
                .with("position", tile.getPosition())
                .build(game));
        for (UnitHolder uh : tile.getUnitHolders().values()) {
            int count = uh.countPlayersUnitsWithModelCondition(player, UnitModel::getIsStructure);
            if (player.hasAbility("byssus")) count += uh.getUnitCount(UnitType.Mech, player);
            for (String token : uh.getTokenList()) {
                if (player.getPlanets().contains(uh.getName()) && token.contains("superweapon")) {
                    count++;
                }
            }
            if (bulwark) {
                count = uh.getUnitCount(UnitType.Pds, player);
            }
            if (count > 0) {
                total += count;
                uh.addUnit(infKey, count);
                String emoji = infKey.unitEmoji().emojiString();
                String infStr = emoji.repeat(count);
                if (count > 6)
                    infStr += Msg.of("tech.teTechs.magen.total")
                            .with("count", count)
                            .build(game);
                boolean inSpace = uh instanceof Space;
                msg.append("\n")
                        .append(Msg.of("tech.teTechs.magen.added")
                                .with("infantry", infStr)
                                .with("where", Arg.spaceOrPlanet(inSpace))
                                .with("planet", inSpace ? "" : Helper.getPlanetRepresentation(uh.getName(), game))
                                .build(game));
            }
        }
        if (!bulwark) {
            player.setMagenInfantryCounter(player.getMagenInfantryCounter() + total);
            msg.append("\n")
                    .append(Msg.of("tech.teTechs.magen.counter")
                            .with("count", player.getMagenInfantryCounter())
                            .build(game));
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg.toString());
    }

    // Nanomachines
    public static List<Button> getNanomachineButtons(Player player) {
        // ACTION: Exhaust this card to place 1 PDS on a planet you control.
        // ACTION: Exhaust this card to repair all of your damaged units.
        // ACTION: Exhaust this card and discard an action card to draw 1 action card.
        String prefix = player.factionButtonChecker() + "nanomachines_";
        List<Button> buttons = new ArrayList<>();
        SupportedLanguage lang = Lang.of(player);
        buttons.add(Buttons.red(prefix + "pds", Msg.of("common.placePds.button"), lang, UnitEmojis.pds));
        buttons.add(Buttons.red(
                prefix + "actionCard",
                Msg.of("common.discardDraw1ActionCard.button"),
                lang,
                CardEmojis.getACEmoji(player)));
        buttons.add(Buttons.red(prefix + "repair", Msg.of("tech.teTechs.nano.repair.button"), lang, "💥"));
        return buttons;
    }

    @ButtonHandler("nanomachines_")
    public static void resolveNanomachines(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        TechnologyModel nano = Mapper.getTech("nanomachines");
        switch (buttonID) {
            case "nanomachines_pds" -> {
                List<Button> buttons = Helper.getPlanetPlaceUnitButtons(player, game, "pds", "placeOneNDone_skipbuild");
                String message = Msg.of("tech.teTechs.nano.pds").build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            }
            case "nanomachines_actionCard" -> {
                List<Button> buttons = ActionCardHelper.getDiscardActionCardButtonsWithSuffix(player, "redraw");
                String message = Msg.of("tech.teTechs.nano.actionCard").build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
            }
            case "nanomachines_repair" -> {
                game.getTileMap().values().stream()
                        .flatMap(t -> t.getUnitHolders().values().stream())
                        .forEach(uh -> uh.removeAllUnitDamage(player.getColorID()));
                String message = Msg.of("common.errorTech.repaired")
                        .withPlayer(player)
                        .with("tech", nano.getRepresentation(false, Lang.of(game)))
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            }
            default -> {
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), "error");
                return;
            }
        }
        ButtonHelper.deleteMessage(event);
    }

    private static List<Tile> tilesAdjToPlayersInf(Game game, Player player) {
        Predicate<UnitKey> isInf = uk -> uk.unitType() == UnitType.Infantry;
        List<Tile> tilesWithInf = game.getTileMap().values().stream()
                .filter(t -> t.containsPlayersUnitsWithKeyCondition(player, isInf))
                .toList();
        List<Tile> tilesAdjToInf = tilesWithInf.stream()
                .flatMap(t -> FoWHelper.getAdjacentTiles(game, t.getPosition(), player, false).stream())
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .toList();
        return new ArrayList<>(tilesAdjToInf);
    }

    private static List<Tile> tilesContainingOrAdjacentToPlayersInf(Game game, Player player) {
        Predicate<UnitKey> isInf = uk -> uk.unitType() == UnitType.Infantry;
        Set<Tile> tilesWithInf = new HashSet<>(game.getTileMap().values().stream()
                .filter(t -> t.containsPlayersUnitsWithKeyCondition(player, isInf))
                .toList());
        Set<Tile> adjacentTiles = tilesWithInf.stream()
                .flatMap(t -> FoWHelper.getAdjacentTiles(game, t.getPosition(), player, false).stream())
                .map(game::getTileByPosition)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        tilesWithInf.addAll(adjacentTiles);
        return new ArrayList<>(tilesWithInf);
    }

    public static boolean playerHasInfantryOnMap(Game game, Player player) {
        Predicate<UnitKey> isInf = uk -> uk.unitType() == UnitType.Infantry;
        return game.getTileMap().values().stream().anyMatch(t -> t.containsPlayersUnitsWithKeyCondition(player, isInf));
    }

    public static List<Button> neuralParasiteButtons(Game game, Player player) {
        Predicate<UnitKey> isInf = uk -> uk.unitType() == UnitType.Infantry;
        List<Tile> tilesAdjToObsInf = tilesAdjToPlayersInf(game, player);
        List<Player> playersWithInfAdj = game.getRealPlayersNNeutral().stream()
                .filter(p -> p != player
                        && tilesAdjToObsInf.stream().anyMatch(t -> t.containsPlayersUnitsWithKeyCondition(p, isInf)))
                .toList();
        String prefixID = player.factionButtonChecker() + "neuralParasiteS2_";
        return playersWithInfAdj.stream()
                .map(p -> Buttons.gray(prefixID + p.getFaction(), null, p.fogSafeEmoji()))
                .toList();
    }

    @ButtonHandler("startNeuralParasite")
    private static void handleNeuralParasiteStep1(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = neuralParasiteButtons(game, player);
        TechnologyModel biorganic = getNeuralParasiteModel();
        String message = Msg.of("tech.teTechs.parasite.choosePlayer")
                .withPlayer(player)
                .with("tech", biorganic.getNameRepresentation(Lang.of(game)))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    private static List<Button> getButtonsForEachUnitState(
            Game game, Tile tile, UnitHolder uh, UnitKey unit, String prefix) {
        List<Button> buttons = new ArrayList<>();
        for (UnitState state : UnitState.defaultRemoveOrder()) {
            int count = uh.getUnitCountForState(unit, state);
            if (count > 0) {
                String id = prefix + "_" + state.name();
                boolean inSpace = "space".equals(uh.getName());
                Msg label = Msg.of("tech.neuralParasite.place.button")
                        .with("where", Arg.spaceOrPlanet(inSpace))
                        .with(
                                "place",
                                inSpace ? tile.getPosition() : Helper.getPlanetRepresentation(uh.getName(), game))
                        .with("count", count)
                        .with("hasState", Arg.yesNo(state != UnitState.none))
                        .with("state", UnitMessages.state(state));
                buttons.add(Buttons.red(id, label, Lang.of(game), state.stateEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler("neuralParasiteS2_")
    private static void neuralParasiteStep2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String faction = buttonID.split("_")[1];
        Player victim = game.getPlayerFromColorOrFaction(faction);
        if (victim == null) return;

        UnitKey inf = Units.getUnitKey(UnitType.Infantry, victim.getColor());

        List<Button> buttons = new ArrayList<>();
        for (Tile t : tilesAdjToPlayersInf(game, player)) {
            for (UnitHolder uh : t.getUnitHolders().values()) {
                String id = "resolveNeuralParasite_" + t.getPosition() + "_" + uh.getName() + "_" + faction;
                buttons.addAll(getButtonsForEachUnitState(game, t, uh, inf, id));
            }
        }

        String message = Msg.of("tech.teTechs.parasite.chooseInfantry")
                        .withPlayer(player)
                        .with("victim", Arg.player(victim, PlayerForm.REPRESENTATION_NO_PING))
                        .build(game)
                + "\n" + Msg.of("tech.teTechs.parasite.countHint").build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveNeuralParasite_")
    private static void neuralParasiteFinish(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String part3 = "resolveNeuralParasite_" + RegexHelper.posRegex() + "_" + RegexHelper.unitHolderRegex(game, "uh")
                + "_" + RegexHelper.factionRegex(game) + "_" + RegexHelper.unitStateRegex();
        RegexService.runMatcher(part3, buttonID, matcher -> {
            String position = matcher.group("pos");
            String uhName = matcher.group("uh");
            String faction = matcher.group("faction");

            Player victim = game.getPlayerFromColorOrFaction(faction);
            Tile tile = game.getTileByPosition(position);
            if (victim == null || tile == null) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("tech.neuralParasiteNoLongerValid").build(game));
                return;
            }
            UnitHolder uh = tile.getUnitHolders().get(uhName);
            if (uh == null) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Msg.of("tech.neuralParasiteNoLongerValid").build(game));
                return;
            }
            boolean onPlanet = !"space".equals(uhName) && uh instanceof Planet;
            Msg location = Msg.of("tech.teTechs.parasite.location")
                    .with("where", Arg.spaceOrPlanet(!onPlanet))
                    .with(
                            "place",
                            onPlanet
                                    ? Helper.getPlanetRepresentation(uhName, game)
                                    : tile.getRepresentationForButtons(game, player));

            TechnologyModel biorganic = getNeuralParasiteModel();
            String bioorganicRepresentation = biorganic.getNameRepresentation();
            String message = Msg.of("tech.teTechs.parasite.destroyed")
                    .with("victim", Arg.player(victim, PlayerForm.UNFOGGED))
                    .with("location", location)
                    .with("tech", bioorganicRepresentation)
                    .build(victim);
            if (game.isFowMode()) {
                String privateMsg = Msg.of("tech.teTechs.parasite.used")
                        .with("tech", bioorganicRepresentation)
                        .with("location", location)
                        .build(player);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), privateMsg);
            }
            MessageHelper.sendMessageToChannel(victim.getCorrectChannel(), message);
            DestroyUnitService.destroyUnits(event, tile, game, victim.getColorID(), "inf " + uhName, false);
            ButtonHelper.deleteMessage(event);
        });
    }

    private static TechnologyModel getNeuralParasiteModel() {
        return Mapper.getTech("parasite-obs");
    }

    public static void initializePlanesplitterStep1(Game game, Player player) {
        // When you perform a strategic action, you may move an ingress token into a system that contains or is adjacent
        // to your units.\nThis technology cannot be researched.
        // Step 1 adds a token and step 2 removes one, so with no Fracture this conjures an ingress from nothing
        if (!FractureService.isFractureInPlay(game)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("tech.teTechs.planesplitter.noFracture")
                            .withPlayer(player)
                            .build(game));
            return;
        }
        handlePlanesplitterStep1(game, player, null, "planesplitterStep1_page0");
    }

    @ButtonHandler("planesplitterStep1_")
    public static void handlePlanesplitterStep1(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        // When you perform a strategic action, you may move an ingress token into a system that contains or is adjacent
        // to your units.\nThis technology cannot be researched.
        String buttonPrefix = player.factionButtonChecker() + "planesplitterStep1_";
        List<Button> buttons = getPlanesplitterStep1Buttons(game, player);

        String message = Msg.of("tech.teTechs.planesplitter.chooseInto")
                .with("add", Arg.yesNo(false))
                .build(game);
        if (event == null) {
            if (game.isTwilightsFallMode()) {
                message = Msg.of("tech.teTechs.planesplitter.chooseInto")
                        .with("add", Arg.yesNo(true))
                        .build(game);
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message, buttons);
            return;
        }

        String regex = "planesplitterStep1_" + RegexHelper.posRegex(game);
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("pos");
            Tile t = game.getTileByPosition(pos);
            t.getSpaceUnitHolder().addToken(Constants.TOKEN_INGRESS);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("tech.ingressTokenAdded")
                            .with("t", t.getRepresentation(Lang.of(game)))
                            .build(game));
            initializePlanesplitterStep2(game, player, event);
            ButtonHelper.deleteMessage(event);
        } else {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("tech.error")
                            .with("buttonID", String.valueOf(buttonID))
                            .build(game));
        }
    }

    private static List<Button> getPlanesplitterStep1Buttons(Game game, Player player) {
        // ACTION: Exhaust this card to place or move an ingress token into a system that contains or is adjacent to
        // your ships.
        String prefix = player.factionButtonChecker() + "planesplitterStep1_";
        List<Button> buttons = new ArrayList<>();
        if (player.hasUnlockedBreakthrough("cabalbt")) {
            for (Tile tile : game.getTileMap().values()) {
                if (tile.isGravityRift(game, player)) {
                    buttons.add(
                            Buttons.blue(prefix + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
                }
            }
        } else {
            Set<String> adjTilePositions = new HashSet<>();
            if (game.isTwilightsFallMode()) {
                for (Tile tile : game.getTileMap().values()) {
                    if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                        adjTilePositions.add(tile.getPosition());
                    }
                }
            } else {
                for (Tile tile : game.getTileMap().values()) {
                    if (FoWHelper.playerHasUnitsInSystem(player, tile)) {
                        adjTilePositions.addAll(
                                FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, true));
                    }
                }
            }

            adjTilePositions.stream()
                    .map(game::getTileByPosition)
                    .forEach(tile -> buttons.add(
                            Buttons.blue(prefix + tile.getPosition(), tile.getRepresentationForButtons(game, player))));
        }

        return buttons;
    }

    @ButtonHandler("planesplitterStep2_")
    private static void handlePlanesplitterStep2(
            Game game, Player player, ButtonInteractionEvent event, String buttonID) {

        String buttonPrefix = player.factionButtonChecker() + "planesplitterStep2_";
        List<Button> buttons = getPlanesplitterStep2Buttons(game, player);

        String message = Msg.of("tech.teTechs.planesplitter.chooseFrom").build(game);
        if (NewStuffHelper.checkAndHandlePaginationChange(
                event, player.getCorrectChannel(), buttons, message, buttonPrefix, buttonID)) {
            return;
        }

        String regex = "planesplitterStep2_" + RegexHelper.posRegex(game);
        Matcher matcher = Pattern.compile(regex).matcher(buttonID);
        if (matcher.matches()) {
            String pos = matcher.group("pos");
            Tile t = game.getTileByPosition(pos);
            t.getSpaceUnitHolder().removeToken(Constants.TOKEN_INGRESS);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("tech.ingressTokenRemovedFrom")
                            .with("t", t.getRepresentation(Lang.of(game)))
                            .build(game));
            ButtonHelper.deleteMessage(event);
        }
    }

    private static void initializePlanesplitterStep2(Game game, Player player, ButtonInteractionEvent event) {
        // ACTION: Exhaust this card to place or move an ingress token into a system that contains or is adjacent to
        // your ships.
        if (game.isTwilightsFallMode()) {
            return;
        }
        handlePlanesplitterStep2(game, player, event, "planesplitterStep2_page0");
    }

    private static List<Button> getPlanesplitterStep2Buttons(Game game, Player player) {
        // ACTION: Exhaust this card to place or move an ingress token into a system that contains or is adjacent to
        // your ships.
        String prefix = player.factionButtonChecker() + "planesplitterStep2_";
        List<Button> buttons = new ArrayList<>();

        game.getTileMap().values().forEach(tile -> {
            UnitHolder space = tile.getUnitHolders().get("space");
            if (space.getTokenList().contains(Constants.TOKEN_INGRESS))
                buttons.add(Buttons.red(prefix + tile.getPosition(), tile.getRepresentationForButtons(game, player)));
        });
        return buttons;
    }

    public static void postExecutiveOrderButtons(GenericInteractionCreateEvent event, Game game, Player player) {
        ButtonHelper.deleteMessage(event);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "useExecutiveOrder_top",
                Msg.of("tech.teTechs.executiveOrder.reveal.button").with("side", "top"),
                Lang.of(game)));
        buttons.add(Buttons.green(
                player.factionButtonChecker() + "useExecutiveOrder_bottom",
                Msg.of("tech.teTechs.executiveOrder.reveal.button").with("side", "bottom"),
                Lang.of(game)));
        String msg = Msg.of("tech.teTechs.executiveOrder.choose")
                .with("player", player.getPing())
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("useExecutiveOrder_")
    private static void executiveOrder(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        boolean top = buttonID.contains("top");
        boolean blueReverieExecutiveOrder = player.hasTech("executiveorder_br");
        revealExecutiveOrderAgenda(event, game, player, top, blueReverieExecutiveOrder, "Executive Order");
        ButtonHelper.deleteMessage(event);
    }

    public static void revealProFormaSessionAgenda(GenericInteractionCreateEvent event, Game game, Player player) {
        game.setStoredValue("proFormaSession", player.getFaction());
        revealExecutiveOrderAgenda(event, game, player, true, false, "Pro Forma Session");
    }

    private static void revealExecutiveOrderAgenda(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            boolean top,
            boolean blueReverieExecutiveOrder,
            String sourceName) {
        game.setStoredValue("executiveOrder", player.getFaction());
        game.setPhaseOfGame("agenda");

        String msg = Msg.of("tech.teTechs.executiveOrder.revealed")
                .with("ping", game.getPing())
                .with("side", top ? "top" : "bottom")
                .with("source", sourceName)
                .build(game);

        if (blueReverieExecutiveOrder) {
            msg += game.isFowMode()
                    ? "The Executive Order owner will vote first."
                    : player.getRepresentation() + " will vote first.";
        } else {
            msg += Msg.of("tech.teTechs.executiveOrder.speaker")
                    .with("fog", Arg.yesNo(game.isFowMode()))
                    .withPlayer(player)
                    .with("source", sourceName)
                    .build(game);
        }

        game.setStoredValue("oldSpeakerExecutiveOrder", game.getSpeakerUserID());
        if (blueReverieExecutiveOrder) {
            game.setStoredValue(BLUE_REVERIE_EXECUTIVE_ORDER, player.getFaction());
        } else {
            game.removeStoredValue(BLUE_REVERIE_EXECUTIVE_ORDER);
            game.setSpeaker(player);
        }

        MessageHelper.sendMessageToChannel(game.getMainGameChannel(), msg);
        AgendaHelper.revealAgenda(event, !top, game, game.getMainGameChannel());
    }
}
