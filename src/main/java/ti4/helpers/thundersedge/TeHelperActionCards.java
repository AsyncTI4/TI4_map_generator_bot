package ti4.helpers.thundersedge;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.onyxxa.OnyxxaTechHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardTargets;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.ButtonHelperHeroes;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.RegexHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.StringHelper;
import ti4.helpers.Units.UnitType;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.service.abilities.MahactTokenService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.BlindSelectionService;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.planet.FlipTileService;
import ti4.service.regex.RegexService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class TeHelperActionCards {

    public static final String EXTREME_DURESS_AUTO_RESOLVING = "ExtremeDuressAutoResolving";
    private static final String EXTREME_DURESS = "ExtremeDuress";
    private static final String CRISIS_TARGET = "Crisis Target";
    private static final String STASIS_TARGET = "Stasis Target";
    public static final String LIE_IN_WAIT_SUFFIX = "_lieinwait";
    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");

    public static void nop() {}

    public static boolean resolveTeActionCard(ActionCardModel card, Player player, String introMsg) {
        String resolve = "Resolve " + card.getName();
        String ffcc = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();

        switch (DIGIT_PATTERN.matcher(card.getAlias()).replaceAll("")) {
            case "blackmarketdealing" ->
                buttons.add(Buttons.green(ffcc + "transaction_BMD", "Start Black Market Transaction"));
            case "brilliance" -> buttons.add(Buttons.green(ffcc + "brilliance", resolve));
            case "crashlanding" -> buttons.add(Buttons.green(ffcc + "crashLandingStart", "Start Crash Landing"));
            case "crisis" -> nop(); // preset
            case "extremeduress" -> {
                if (!isAutoResolvingExtremeDuress(player.getGame())) {
                    buttons.add(Buttons.green(ffcc + "extremeDuressStart", resolve));
                }
            }
            case "exchangeprogram" ->
                buttons.add(Buttons.green(ffcc + "exchangeProgramStart", "Start Exchange Program"));
            case "lieinwait" -> buttons.add(Buttons.green(ffcc + "lieInWait", resolve));
            case "mercenarycontract" -> buttons.add(Buttons.green(ffcc + "teMercenaryContract_page0", resolve));
            case "piratecontract" -> buttons.add(Buttons.green(ffcc + "pirateContract", resolve));
            case "piratefleet" -> buttons.add(Buttons.green(ffcc + "pirateFleet", resolve));
            case "puppetsonastring" -> buttons.add(Buttons.green(ffcc + "startAction", "Start Your Action")); // preset
            case "rescue" -> buttons.add(Buttons.green(ffcc + "startRescue", "Start Rescue"));
            case "overrule" -> buttons.add(Buttons.green(ffcc + "overruleStart", "Start Overrule"));
            case "overrule_br" -> buttons.add(Buttons.green(ffcc + "overruleBrStart", "Start Overrule"));
            case "strategize" -> buttons.add(Buttons.green(ffcc + "strategize", resolve));
        }

        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), introMsg, buttons);
            return true;
        }

        return false;
    }

    public static List<Button> getOverrulePrimaryButtons(Game game, Player player, boolean blueReverie) {
        List<Button> scButtons = new ArrayList<>();
        for (Integer sc : game.getSCList()) {
            if (sc <= 0
                    || (game.getScPlayed().get(sc) != null && game.getScPlayed().get(sc))
                    || !MegagameGroupService.allowsCard(game, player, sc)) continue;
            Button button;
            String label = Helper.getSCName(sc, game);
            TI4Emoji scEmoji = CardEmojis.getSCBackFromInteger(sc);
            String buttonID =
                    player.factionButtonChecker() + "winnuHero_" + sc + "_overrule" + (blueReverie ? "_br" : "");
            if (scEmoji != CardEmojis.SCBackBlank && !game.isHomebrewSCMode()) {
                button = Buttons.gray(buttonID, label, scEmoji);
            } else {
                button = Buttons.gray(buttonID, sc + " " + label);
            }
            scButtons.add(button);
        }
        return scButtons;
    }

    @ButtonHandler("exchangeProgramStart")
    private static void exchangeProgramStart(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayers()) {
            if (p2 == player) {
                continue;
            }
            buttons.add(Buttons.gray("exchangeProgramPart2_" + p2.getFaction(), p2.getFactionNameOrColor()));
        }
        String message = "Choose the player who you are trying to have an exchange with.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("extremeDuressStart")
    private static void extremeDuressStart(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : game.getRealPlayersExcludingThis(player)) {
            if (!p2.hasUnplayedSCs()) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "extremeDuressTarget_" + p2.getColor(), "gray", p2));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", no other player has a readied strategy card, so there is no legal target for _Extreme Duress_ right now.");
            return;
        }
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose the player who will experience _Extreme Duress_.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("extremeDuressTarget_")
    private static void extremeDuressTarget(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String color = buttonID.split("_")[1];
        Player target = game.getPlayerFromColorOrFaction(color);
        if (target == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    "Could not find that player. Please resolve _Extreme Duress_ manually.");
            return;
        }
        game.removeStoredValue(EXTREME_DURESS);
        ActionCardTargets.record(game, "Extreme Duress", player, target);
        sendExtremeDuressResolutionButtons(target, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation() + " played _Extreme Duress_ on " + target.getRepresentationNoPing() + ".");
        ButtonHelper.deleteMessage(event);
    }

    public static void resolvePresetTurnStartCards(GenericInteractionCreateEvent event, Game game, Player player) {
        if (resolvePresetCrisis(event, game, player)) {
            return;
        }
        resolvePresetStartOfTurnCards(event, game, player);
    }

    private static boolean resolvePresetCrisis(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.getStoredValue(CRISIS_TARGET).equalsIgnoreCase(player.getColor())) {
            return false;
        }
        Player crisisPlayer = findPlayerHoldingCard(game, "crisis");
        if (crisisPlayer == null) {
            return false;
        }
        game.removeStoredValue(CRISIS_TARGET);
        ActionCardHelper.playAC(event, game, crisisPlayer, "crisis", game.getMainGameChannel());
        ActionCardTargets.record(game, "Crisis", crisisPlayer, player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(player.factionButtonChecker() + "turnEnd", "End Turn"));
        buttons.add(Buttons.green("crisisSabotaged_" + player.getColor(), "Delete These (If Crisis Was Sabo'd)"));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentation() + ", please resolve _Crisis_.", buttons);
        return true;
    }

    @ButtonHandler("crisisSabotaged_")
    private static void crisisSabotaged(Game game, ButtonInteractionEvent event, String buttonID) {
        ButtonHelper.deleteMessage(event);
        Player target = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        if (target != null) {
            resolvePresetStartOfTurnCards(event, game, target);
        }
    }

    private static void resolvePresetStartOfTurnCards(GenericInteractionCreateEvent event, Game game, Player player) {
        resolvePresetExtremeDuress(event, game, player);
        resolvePresetStasis(event, game, player);
    }

    private static void resolvePresetExtremeDuress(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.getStoredValue(EXTREME_DURESS).equalsIgnoreCase(player.getColor()) || !player.hasUnplayedSCs()) {
            return;
        }
        Player duressPlayer = findPlayerHoldingCard(game, "extremeduress");
        if (duressPlayer != null) {
            game.removeStoredValue(EXTREME_DURESS);
            autoResolveExtremeDuress(event, game, player, duressPlayer);
        }
    }

    private static void resolvePresetStasis(GenericInteractionCreateEvent event, Game game, Player player) {
        if (!game.getStoredValue(STASIS_TARGET).equalsIgnoreCase(player.getColor())) {
            return;
        }
        Player stasisPlayer = findPlayerHoldingCard(game, "tf-stasis");
        if (stasisPlayer == null) {
            return;
        }
        game.removeStoredValue(STASIS_TARGET);
        ActionCardHelper.playAC(event, game, stasisPlayer, "tf-stasis", game.getMainGameChannel());
        List<Button> buttons = new ArrayList<>();
        buttons.add(ButtonHelper.getEndTurnButton(game, player));
        buttons.add(Buttons.green("deleteButtons", "Delete These (If Stasis Was Sabo'd)"));
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(), player.getRepresentation() + ", please resolve _Stasis_.", buttons);
    }

    private static Player findPlayerHoldingCard(Game game, String actionCardId) {
        for (Player p2 : game.getRealPlayers()) {
            if (p2.getPlayableActionCards().contains(actionCardId)) {
                return p2;
            }
        }
        return null;
    }

    public static void autoResolveExtremeDuress(
            GenericInteractionCreateEvent event, Game game, Player target, Player duressPlayer) {
        game.setStoredValue(EXTREME_DURESS_AUTO_RESOLVING, "true");
        try {
            ActionCardHelper.playAC(event, game, duressPlayer, "extremeduress", game.getMainGameChannel());
        } finally {
            game.removeStoredValue(EXTREME_DURESS_AUTO_RESOLVING);
        }
        ActionCardTargets.record(game, "Extreme Duress", duressPlayer, target);
        sendExtremeDuressResolutionButtons(target, duressPlayer);
    }

    private static boolean isAutoResolvingExtremeDuress(Game game) {
        return !game.getStoredValue(EXTREME_DURESS_AUTO_RESOLVING).isEmpty();
    }

    public static void sendExtremeDuressResolutionButtons(Player target, Player duressPlayer) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red(
                target.factionButtonChecker() + "concedeToED_" + duressPlayer.getFaction(),
                "Lose Action Cards, Give Trade Goods, And Show Secrets"));
        buttons.add(Buttons.green("deleteButtons", "Give In And Play Strategy Card (or Sabo Extreme Duress)"));
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(), target.getRepresentation() + ", please resolve _Extreme Duress_.", buttons);
    }

    @ButtonHandler("concedeToED")
    private static void concedeToED(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String faction = buttonID.split("_")[1];
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        int acCount = player.getAcCount();
        ActionCardHelper.discardRandomAC(event, game, player, player.getAcCount());
        int tgCount = player.getTg();
        if (tgCount > 0) {
            p2.gainTG(tgCount, true);
            player.setTg(0);
        }
        int soCount = player.getSecretsUnscored().size();
        if (soCount != 0) {
            SecretObjectiveHelper.showAll(player, p2, game);
        }
        String message =
                player.getRepresentation() + " discarded their " + StringHelper.pluralize(acCount, "action card")
                        + ", gave their " + StringHelper.pluralize(tgCount, "trade good") + " to "
                        + p2.getRepresentationNoPing() + ", and showed their "
                        + StringHelper.pluralize(soCount, "unscored secret objective") + " to them as well.";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("lieInWait")
    private static void lieInWait(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        for (Player p2 : player.getAbilityNeighbours()) {
            if (p2 == player || p2.getAcCount() == 0) {
                continue;
            }
            buttons.add(FoWHelper.fogSafeTargetButton(
                    player.factionButtonChecker() + "getACFrom_" + p2.getFaction() + LIE_IN_WAIT_SUFFIX, "gray", p2));
        }
        String message = player.getRepresentationUnfogged()
                + ", please tell the bot which two of your neighbors did the transaction.";
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("crashLandingStart")
    private static void crashLandingStart(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = new ArrayList<>();
        Tile tile = game.getTileByPosition(game.getActiveSystem());
        for (Planet planet : tile.getPlanetUnitHolders()) {
            if (planet.getName().contains("mr")) {
                continue;
            }
            if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Mech, player) > 0) {
                buttons.add(Buttons.blue(
                        "crashLandOn_" + planet.getName() + "_mech",
                        "Crash Mech on " + Helper.getPlanetRepresentation(planet.getName(), game),
                        UnitEmojis.mech));
            }
            if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0) {
                buttons.add(Buttons.green(
                        "crashLandOn_" + planet.getName() + "_infantry",
                        "Crash Infantry on " + Helper.getPlanetRepresentation(planet.getName(), game),
                        UnitEmojis.infantry));
            }
        }
        String message = "Choose the unit and planet you wish to crash land on.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("crashLandOn")
    private static void crashLandOn(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String planet = buttonID.split("_")[1];
        String unit = buttonID.split("_")[2];
        UnitType type = UnitType.Mech;
        if (unit.contains("inf")) {
            type = UnitType.Infantry;
        }
        game.setStoredValue("coexistFlag", "yes");
        RemoveUnitService.removeUnit(
                event,
                game.getTileFromPlanet(planet),
                game,
                player,
                game.getTileFromPlanet(planet).getSpaceUnitHolder(),
                type,
                1);
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), unit + " " + planet);
        game.removeStoredValue("coexistFlag");

        String unitMessage = "infantry".equals(unit) ? "an infantry" : "a mech";
        String message = player.getRepresentation() + " crashed " + unitMessage + " onto the planet of "
                + Helper.getPlanetRepresentation(planet, game) + ".";
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
        ButtonHelperAbilities.oceanBoundCheck(game);
    }

    @ButtonHandler("exchangeProgramPart2")
    private static void exchangeProgramPart2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {

        Player p2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        ActionCardTargets.record(game, "Exchange Program", player, p2);
        List<Button> buttons = new ArrayList<>();
        if (game.isFowMode()) {
            buttons = PlanetTargetService.targetButtons(
                    game, player, PlanetTargetSpec.of(player.factionButtonChecker() + "exchangeProgramPart3"), buttons);
        } else {
            for (String planet : p2.getPlanets()) {
                if (game.getUnitHolderFromPlanet(planet) != null
                        && game.getUnitHolderFromPlanet(planet).hasGroundForces(p2)) {
                    buttons.add(Buttons.gray(
                            player.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                            Helper.getPlanetRepresentation(planet, game)));
                }
            }
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "loseAFleetCultural", "Lose A Fleet Token"));
        String message = player.getRepresentation()
                + ", after reaching an agreement, please choose the planet that you will coexist on.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);

        buttons = new ArrayList<>();
        for (String planet : player.getPlanets()) {
            if (game.getUnitHolderFromPlanet(planet) != null
                    && game.getUnitHolderFromPlanet(planet).hasGroundForces(player)) {
                buttons.add(Buttons.gray(
                        p2.factionButtonChecker() + "exchangeProgramPart3_" + planet,
                        Helper.getPlanetRepresentation(planet, game)));
            }
        }
        buttons.add(Buttons.red(p2.factionButtonChecker() + "loseAFleetCultural", "Lose a fleet token"));
        message = p2.getRepresentation()
                + ", after reaching and agreement, please choose the planet that you will coexist on.";
        MessageHelper.sendMessageToChannelWithButtons(p2.getCorrectChannel(), message, buttons);

        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("exchangeProgramPart3")
    private static void exchangeProgramPart3(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        var exchangeSpec = PlanetTargetSpec.of(player.factionButtonChecker() + "exchangeProgramPart3");
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, exchangeSpec)) return;

        String planet = buttonID.split("_")[1];
        Planet unitHolder = ButtonHelper.getUnitHolderFromPlanetName(planet, game);
        boolean somebodyToCoexistWith = game.getRealPlayers().stream()
                .anyMatch(other ->
                        other != player && other.getColor() != null && unitHolder.getUnitCount(other.getColorID()) > 0);
        if (!somebodyToCoexistWith) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentation()
                            + ", there are no other players with units on that planet, so you cannot coexist there.");
            return;
        }
        game.setStoredValue("coexistFlag", "yes");
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "inf " + planet);
        game.removeStoredValue("coexistFlag");

        String message = player.getRepresentation() + " placed an infantry into coexistence on the planet of "
                + Helper.getPlanetRepresentation(planet, game) + ". ";

        Player owner = null;
        for (Player p : game.getRealPlayers()) {
            if (p.getPlanets().contains(planet)) {
                owner = p;
            }
        }
        if (owner != null && !game.isFowMode()) {
            message += owner.getRepresentation()
                    + " since this is your planet, you are getting a ping here to let you know.";
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        ButtonHelper.deleteMessage(event);
        ButtonHelperAbilities.oceanBoundCheck(game);
    }

    @ButtonHandler("loseAFleetCultural")
    private static void loseAFleetCultural(Game game, Player player, ButtonInteractionEvent event) {
        String mahactReason = "due to failing to reach an agreement on _Exchange Program_";
        MahactTokenService.removeFleetCC(game, player, mahactReason);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("overruleStart")
    private static void resolveOverrule(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = getOverrulePrimaryButtons(game, player, false);
        String message = "Choose the strategy card you wish to perform the primary of.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("overruleBrStart")
    private static void resolveBlueReverieOverrule(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = getOverrulePrimaryButtons(game, player, true);
        String message = "Choose the strategy card you wish to perform the primary of.";
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    public static List<Button> getReadiedStrategyCardSecondaryButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();

        if (isReadiedForStrategize(game, player, 1)) {
            buttons.add(Buttons.green("leadershipGenerateCCButtons", "Spend & Gain Command Tokens", CardEmojis.SC1));
        }
        if (isReadiedForStrategize(game, player, 2)) {
            buttons.add(Buttons.green("diploRefresh2", "Ready 2 Planets", CardEmojis.SC2));
        }
        if (isReadiedForStrategize(game, player, 3)) {
            buttons.add(Buttons.green("draw2 AC", "Draw 2 Action Cards", CardEmojis.getACEmoji(game)));
        }
        if (isReadiedForStrategize(game, player, 4)) {
            buttons.add(Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK);
            buttons.add(Buttons.CONSTRUCTION_PLACE_1_PDS);
        }
        if (isReadiedForStrategize(game, player, 5)) {
            buttons.add(Buttons.green("non_sc_refresh", "Replenish Commodities", MiscEmojis.comm));
        }
        if (isReadiedForStrategize(game, player, 6)) {
            buttons.add(Buttons.green("warfareBuild", "Build At Home", CardEmojis.SC6));
        }
        if (isReadiedForStrategize(game, player, 7)) {
            if (player.hasAbility("propagation")) {
                buttons.add(Buttons.green("leadershipGenerateCCButtons_", "Gain 3 Command Tokens (for Nekro)"));
            } else {
                buttons.add(Buttons.GET_A_TECH.withEmoji(CardEmojis.SC7.asEmoji()));
            }
        }
        if (isReadiedForStrategize(game, player, 8)) {
            buttons.add(Buttons.green("non_sc_draw_so", "Draw Secret Objective", CardEmojis.SecretObjective));
        }

        return buttons;
    }

    private static Set<Player> readiedStrategyCardHolders(Game game, Player player) {
        Set<Player> holders = new HashSet<>();
        for (int cardNumber = 1; cardNumber <= 8; cardNumber++) {
            if (!isReadiedForStrategize(game, player, cardNumber)) continue;
            Player holder = game.getPlayerFromSC(MegagameGroupService.groupCardFor(game, player, cardNumber));
            if (holder != null) holders.add(holder);
        }
        return holders;
    }

    private static boolean isReadiedForStrategize(Game game, Player player, int cardNumber) {
        int sc = MegagameGroupService.groupCardFor(game, player, cardNumber);
        return game.getScPlayed().get(sc) == null || !game.getScPlayed().get(sc);
    }

    @ButtonHandler("strategize")
    private static void resolveStrategize(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = getReadiedStrategyCardSecondaryButtons(game, player);
        buttons.addAll(OnyxxaAbilityHandler.getStrategicFluidityPrimaryButtons(game, player));

        String message = player.getRepresentationUnfogged() + ", please resolve _Strategize_ using these buttons.";
        String msg2 = player.getRepresentation()
                + ", A strategy token was auto deducted (if possible) due to so many people forgetting to do so. If you end up resolving leadership, please gain it back (the bot wont make you pay for it).";
        if (player.getStrategicCC() > 0) {

            player.setStrategicCC(player.getStrategicCC() - 1);
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
            OnyxxaTechHandler.offerSacrificialCommandRefundForStrategize(
                    game, player, readiedStrategyCardHolders(game, player));
        } else {
            msg2 = player.getRepresentation()
                    + ", you have no strategy tokens to deduct, so the bot did not deduct one. You should probably only resolve leadership.";
        }
        buttons.add(Buttons.DONE_RED_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg2);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("teMercenaryContract_")
    private static void beginTeMercenaryContract(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Button> buttons = game.getPlanetsInfo().values().stream()
                .filter(p -> !p.isHomePlanet(game)
                        && !p.hasUnits()
                        && !player.getPlanetsAllianceMode().contains(p.getName()))
                .filter(p -> game.getTileFromPlanet(p.getName()) != null)
                .filter(p -> game.getUnitHolderFromPlanet(p.getName()) != null
                        && !game.getUnitHolderFromPlanet(p.getName()).isSpaceStation(game)
                        && !p.getTokenList().contains("dmz")
                        && !p.getTokenList().contains("dmz_large"))
                .map(p -> {
                    String id = player.factionButtonChecker() + "resolveTeMercenaryContract_" + p.getName();
                    String label = Helper.getPlanetRepresentation(p.getName(), game);
                    for (Player p2 : game.getRealPlayers()) {
                        if (p2.hasPlanet(p.getName())) {
                            return game.isFowMode()
                                    ? Buttons.red(id, label)
                                    : Buttons.red(id, label, p2.getFactionEmoji());
                        }
                    }
                    return Buttons.gray(id, label);
                })
                .filter(Objects::nonNull)
                .toList();

        String prefix = player.factionButtonChecker() + "teMercenaryContract_";
        String message = player.getRepresentation() + ", please choose a planet to place 2 neutral infantry on.";
        NewStuffHelper.checkAndHandlePaginationChange(
                event, player.getCorrectChannel(), buttons, message, prefix, buttonID);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("resolveTeMercenaryContract_")
    private static void resolveTeMercenaryContract(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "resolveTeMercenaryContract_" + RegexHelper.unitHolderRegex(game, "planet");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String planet = matcher.group("planet");
            Tile tile = game.getTileFromPlanet(planet);
            game.getRealPlayers().stream()
                    .filter(owner -> owner.hasPlanet(planet))
                    .forEach(owner -> ActionCardTargets.record(game, "Mercenary Contract", player, owner));
            resolvePiratesGeneric(event, game, player, tile, "2 inf " + planet);
            player.setTg(player.getTg() - 2);
            String message = player.getRepresentation() + " paid some mercenaries 2 trade goods to post up at "
                    + Helper.getPlanetRepresentation(planet, game) + ".";
            if (tile != null && tile.isFracture()) {
                Planet uh = game.getUnitHolderFromPlanet(planet);
                if (uh != null && !"mirage".equalsIgnoreCase(planet)) {
                    uh.addToken("token_relictoken.png");
                }
            }
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("startRescue")
    public static void startRescue(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = game.getActiveSystem();
        String message =
                ", please choose the system that you wish to move the ship from. Reminder that it can't contain a command counter.";
        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesWithShipsInTheSystem(player, game);
        for (Tile tile : tiles) {
            if (tile.getPosition().equalsIgnoreCase(pos) || CommandCounterHelper.hasCC(player, tile)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "rescuePart2_" + pos + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons()));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentationUnfogged() + message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("rescuePart2_")
    public static void rescuePart2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        String pos2 = buttonID.split("_")[1];
        Tile tile2 = game.getTileByPosition(pos2);
        String message = ", please choose the one ship you wish to move from " + tile.getRepresentation() + " to "
                + tile2.getRepresentation() + " (along with any units it transports).";
        List<Button> buttons = ButtonHelperHeroes.getArgentHeroStep3Buttons(game, player, "spoof_" + pos2 + "_" + pos);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentationUnfogged() + message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("pirateContract")
    private static void beginPirateContract(Game game, Player player, ButtonInteractionEvent event) {
        beginPirates(game, player, "resolvePirateContract", 0, false);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("pirateFleet")
    private static void beginPirateFleet(Game game, Player player, ButtonInteractionEvent event) {
        beginPirates(game, player, "resolvePirateFleet", 3, true);
        ButtonHelper.deleteMessage(event);
    }

    public static void beginPirates(Game game, Player player, String prefix, int cost, boolean allowRes) {
        String message = player.getRepresentation() + " choose a system to place the pirates! 🦜☠";
        if (allowRes) {
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
            Button DoneExhausting = Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT;
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(), "Please pay the kind pirates.", buttons);
        } else {
            if (cost == 0) {
                message += "\n-# This one is free :)";
            } else if (player.getTg() < cost) {
                message += "\n-# Could not automatically deduct trade goods, please resolve that manually or undo.";
            } else {
                message += "\n-# Automatically deducted " + cost + " trade good" + (cost > 1 ? "s " : " ");
                message += "(" + player.getTg() + "->" + (player.getTg() - cost) + ")";
                player.setTg(player.getTg() - cost);
            }
        }

        Predicate<Tile> emptyTile = Tile.tileHasNoPlayerShips(game)
                .and(tile -> !tile.getTileModel().isHyperlane())
                .and(tile -> !tile.isHomeSystem(game) || prefix.contains("NokarBt"));
        List<Button> buttons = ButtonHelper.getTilesWithPredicateForAction(player, game, prefix, emptyTile, false);
        BlindSelectionService.filterForBlindPositionSelection(
                game, player, buttons, player.factionButtonChecker() + prefix);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
    }

    /**
     * Re-derives {@link #beginPirates}' {@code emptyTile} rule for one resolved tile. A Blind Target press
     * skips the builder's list and its predicate entirely, so this has to be re-checked at resolution.
     */
    public static boolean legalPirateTarget(Game game, Tile tile, String prefix) {
        return tile != null
                && Tile.tileHasNoPlayerShips(game).test(tile)
                && !tile.getTileModel().isHyperlane()
                && (!tile.isHomeSystem(game) || prefix.contains("NokarBt"));
    }

    @ButtonHandler("resolvePirateContract_")
    private static void resolvePirateContract(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "resolvePirateContract_" + RegexHelper.posRegex();
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            // posRegex accepts any bot-legal position, not only positions on this map, so a blind-typed
            // target can reach here with no tile. RegexService swallows the NPE, so guard explicitly.
            if (!legalPirateTarget(game, tile, "resolvePirateContract")) {
                PlanetTargetService.fizzle(event, player);
                return;
            }
            resolvePiratesGeneric(event, game, player, tile, "dd");

            String message = player.getRepresentation() + " paid a pirate to post up at "
                    + tile.getRepresentationForButtons(game, player) + ".";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("resolveNokarBt_")
    private static void resolveNokarBt(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "resolveNokarBt_" + RegexHelper.posRegex();
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            // posRegex accepts any bot-legal position, not only positions on this map, so a blind-typed
            // target can reach here with no tile. RegexService swallows the NPE, so guard explicitly.
            if (!legalPirateTarget(game, tile, "resolveNokarBt")) {
                PlanetTargetService.fizzle(event, player);
                return;
            }
            resolvePiratesGeneric(event, game, player, tile, "2 dd, cr");

            String message = player.getRepresentation() + " hired 2 neutral destroyers and a cruiser to post up at "
                    + tile.getRepresentationForButtons(game, player) + ".";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("resolvePirateFleet_")
    private static void resolvePirateFleet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "resolvePirateFleet_" + RegexHelper.posRegex();
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            // posRegex accepts any bot-legal position, not only positions on this map, so a blind-typed
            // target can reach here with no tile. RegexService swallows the NPE, so guard explicitly.
            if (!legalPirateTarget(game, tile, "resolvePirateFleet")) {
                PlanetTargetService.fizzle(event, player);
                return;
            }
            resolvePiratesGeneric(event, game, player, tile, "cv, ca, dd, 2 ff");

            String message = player.getRepresentation() + " paid a fleet of pirates to post up at "
                    + tile.getRepresentationForButtons(game, player) + ".";
            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
            ButtonHelper.deleteMessage(event);
        });
    }

    public static void resolvePiratesGeneric(
            ButtonInteractionEvent event, Game game, Player player, Tile tile, String units) {
        tile = FlipTileService.flipTileIfNeeded(event, tile, game);
        AddUnitService.addUnits(event, tile, game, game.getNeutralColor(), units);
    }

    @ButtonHandler("brilliance")
    private static void beginBrilliance(ButtonInteractionEvent event, Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : player.getExhaustedPlanets()) {
            if (ButtonHelper.checkForTechSkips(game, planet)) {
                String id = "biostimsReady_planet_" + planet;
                String label = "Ready " + Helper.getPlanetRepresentation(planet, game);
                buttons.add(Buttons.green(id, label));
            }
        }
        for (Player p : game.getRealPlayers()) {
            int lockedCount = 0;
            for (String btID : p.getBreakthroughIDs()) {
                if (!p.isBreakthroughUnlocked(btID)) {
                    lockedCount++;
                }
            }

            String id = "resolveBrillianceUnlock_" + p.getFaction();
            if (lockedCount == 1) {
                if (game.isFowMode()) {
                    buttons.add(Buttons.gray(id, "Unlock 1 Breakthrough (" + p.getColor() + ")"));
                } else {
                    String label = "Unlock " + p.getBreakthroughModel().getName();
                    buttons.add(Buttons.gray(id, label, p.getFactionEmoji()));
                }
            } else if (lockedCount > 1) {
                if (game.isFowMode()) {
                    buttons.add(Buttons.gray(id, "Unlock " + lockedCount + " " + p.getColor() + " Breakthroughs"));
                } else {
                    String label =
                            "Unlock " + lockedCount + " " + p.getFactionModel().getShortName() + " Breakthroughs";
                    buttons.add(Buttons.gray(id, label, p.getFactionEmoji()));
                }
            }
        }

        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), "", buttons);
    }

    @ButtonHandler("resolveBrillianceUnlock_")
    private static void resolveBrillianceUnlockBreakthrough(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "resolveBrillianceUnlock_" + RegexHelper.factionRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Player p2 = game.getPlayerFromColorOrFaction(matcher.group("faction"));
            ActionCardTargets.record(game, "Brilliance", player, p2);
            BreakthroughCommandHelper.unlockAllBreakthroughs(game, p2);
            ButtonHelper.deleteMessage(event);
        });
    }
}
