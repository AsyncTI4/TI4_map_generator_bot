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
import ti4.helpers.ActionCardResolvePrompts;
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
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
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
    private static final String CRISIS_NAME = "Crisis";
    private static final String STASIS_NAME = "Stasis";
    private static final String EXTREME_DURESS_NAME = "Extreme Duress";
    public static final String LIE_IN_WAIT_SUFFIX = "_lieinwait";
    private static final Pattern DIGIT_PATTERN = Pattern.compile("\\d");

    public static void nop() {}

    public static boolean resolveTeActionCard(ActionCardModel card, Player player, ActionCardResolvePrompts prompts) {
        String resolve = prompts.resolveLabel();
        String ffcc = player.factionButtonChecker();
        List<Button> buttons = new ArrayList<>();

        switch (DIGIT_PATTERN.matcher(card.getAlias()).replaceAll("")) {
            case "blackmarketdealing" ->
                buttons.add(Buttons.green(
                        ffcc + "transaction_BMD", Msg.of("ac.resolve.te.blackMarket.button"), Lang.of(player)));
            case "brilliance" -> buttons.add(Buttons.green(ffcc + "brilliance", resolve));
            case "crashlanding" ->
                buttons.add(Buttons.green(
                        ffcc + "crashLandingStart",
                        Msg.of("ac.resolve.te.crashLanding.start.button").build(player)));
            case "crisis" -> nop(); // preset
            case "extremeduress" -> {
                if (!isAutoResolvingExtremeDuress(player.getGame())) {
                    buttons.add(Buttons.green(ffcc + "extremeDuressStart", resolve));
                }
            }
            case "exchangeprogram" ->
                buttons.add(Buttons.green(
                        ffcc + "exchangeProgramStart",
                        Msg.of("ac.resolve.te.exchangeProgram.start.button").build(player)));
            case "lieinwait" -> buttons.add(Buttons.green(ffcc + "lieInWait", resolve));
            case "mercenarycontract" -> buttons.add(Buttons.green(ffcc + "teMercenaryContract_page0", resolve));
            case "piratecontract" -> buttons.add(Buttons.green(ffcc + "pirateContract", resolve));
            case "piratefleet" -> buttons.add(Buttons.green(ffcc + "pirateFleet", resolve));
            case "puppetsonastring" ->
                buttons.add(Buttons.green(
                        ffcc + "startAction",
                        Msg.of("ac.resolve.te.puppets.start.button").build(player))); // preset
            case "rescue" ->
                buttons.add(Buttons.green(
                        ffcc + "startRescue",
                        Msg.of("ac.resolve.te.rescue.start.button").build(player)));
            case "overrule" ->
                buttons.add(Buttons.green(
                        ffcc + "overruleStart",
                        Msg.of("ac.resolve.te.overrule.start.button").build(player)));
            case "overrule_br" -> buttons.add(Buttons.green(ffcc + "overruleBrStart", "Start Overrule"));
            case "strategize" -> buttons.add(Buttons.green(ffcc + "strategize", resolve));
        }

        if (!buttons.isEmpty()) {
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), prompts.intro(), buttons);
            return true;
        }

        return false;
    }

    private static String playerText(Msg msg, Player player) {
        return msg.withPlayer(player, PlayerForm.REPRESENTATION).build(player);
    }

    private static String systemText(Msg msg, Tile tile, Player player) {
        return playerText(
                msg.with("system", Arg.raw(tile.getRepresentationForButtons(player.getGame(), player))), player);
    }

    private static String planetText(Msg msg, String planet, Player player) {
        return msg.with("planet", Arg.raw(Helper.getPlanetRepresentation(planet, player.getGame())))
                .build(player);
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
        String message = Msg.of("ac.resolve.te.exchangeProgram.choosePlayer").build(player);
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
                    player.getCorrectChannel(), playerText(Msg.of("ac.resolve.te.extremeDuress.noTarget"), player));
            return;
        }
        buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                playerText(Msg.of("ac.resolve.te.extremeDuress.chooseTarget"), player),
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
                    Msg.of("ac.resolve.te.extremeDuress.targetNotFound").build(player));
            return;
        }
        game.removeStoredValue(EXTREME_DURESS);
        ActionCardTargets.record(game, "Extreme Duress", player, target);
        sendExtremeDuressResolutionButtons(target, player);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                playerText(
                        Msg.of("ac.resolve.te.extremeDuress.played")
                                .with("target", Arg.player(target, PlayerForm.REPRESENTATION_NO_PING)),
                        player));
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
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "turnEnd",
                Msg.of("turn.end.endTurn.button").build(player)));
        buttons.add(Buttons.green("crisisSabotaged_" + player.getColor(), deleteIfSabodLabel(CRISIS_NAME, player)));
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), pleaseResolve(CRISIS_NAME, player), buttons);
        return true;
    }

    private static String pleaseResolve(String cardName, Player player) {
        return playerText(Msg.of("ac.resolve.te.pleaseResolve").with("card", Arg.raw(cardName)), player);
    }

    private static String deleteIfSabodLabel(String cardName, Player player) {
        return Msg.of("ac.resolve.te.deleteIfSabod.button")
                .with("card", Arg.raw(cardName))
                .build(player);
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
        buttons.add(Buttons.green("deleteButtons", deleteIfSabodLabel(STASIS_NAME, player)));
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), pleaseResolve(STASIS_NAME, player), buttons);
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
                Msg.of("ac.resolve.te.extremeDuress.concede.button").build(target)));
        buttons.add(Buttons.green(
                "deleteButtons",
                Msg.of("ac.resolve.te.extremeDuress.giveIn.button").build(target)));
        MessageHelper.sendMessageToChannel(
                target.getCorrectChannel(), pleaseResolve(EXTREME_DURESS_NAME, target), buttons);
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
        String message = playerText(
                Msg.of("ac.resolve.te.extremeDuress.conceded")
                        .with("acs", Arg.count(acCount))
                        .with("tgs", Arg.count(tgCount))
                        .with("secrets", Arg.count(soCount))
                        .with("target", Arg.player(p2, PlayerForm.REPRESENTATION_NO_PING)),
                player);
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
        String message = Msg.of("ac.resolve.te.lieInWait.chooseNeighbors")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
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
                        planetText(Msg.of("ac.resolve.te.crashLanding.mech.button"), planet.getName(), player),
                        UnitEmojis.mech));
            }
            if (tile.getSpaceUnitHolder().getUnitCount(UnitType.Infantry, player) > 0) {
                buttons.add(Buttons.green(
                        "crashLandOn_" + planet.getName() + "_infantry",
                        planetText(Msg.of("ac.resolve.te.crashLanding.infantry.button"), planet.getName(), player),
                        UnitEmojis.infantry));
            }
        }
        String message = Msg.of("ac.resolve.te.crashLanding.choose").build(player);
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

        String message = planetText(
                Msg.of("ac.resolve.te.crashLanding.crashed")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("unit", "infantry".equals(unit) ? "infantry" : "mech"),
                planet,
                player);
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
        buttons.add(Buttons.red(
                player.factionButtonChecker() + "loseAFleetCultural",
                Msg.of("ac.resolve.te.exchangeProgram.loseFleetToken.button").build(player)));
        String message = playerText(Msg.of("ac.resolve.te.exchangeProgram.choosePlanet"), player);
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
        buttons.add(Buttons.red(
                p2.factionButtonChecker() + "loseAFleetCultural",
                Msg.of("ac.resolve.te.exchangeProgram.loseFleetTokenPartner.button")
                        .build(p2)));
        message = playerText(Msg.of("ac.resolve.te.exchangeProgram.choosePlanetPartner"), p2);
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
                    playerText(Msg.of("ac.resolve.te.exchangeProgram.noOneToCoexist"), player));
            return;
        }
        game.setStoredValue("coexistFlag", "yes");
        AddUnitService.addUnits(event, game.getTileFromPlanet(planet), game, player.getColor(), "inf " + planet);
        game.removeStoredValue("coexistFlag");

        Player owner = null;
        for (Player p : game.getRealPlayers()) {
            if (p.getPlanets().contains(planet)) {
                owner = p;
            }
        }
        boolean pingOwner = owner != null && !game.isFowMode();
        Msg placed = Msg.of("ac.resolve.te.exchangeProgram.placed")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("ownerPing", pingOwner ? "yes" : "no")
                .with("owner", pingOwner ? Arg.player(owner, PlayerForm.REPRESENTATION) : Arg.raw(""));
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), planetText(placed, planet, player));
        ButtonHelper.deleteMessage(event);
        ButtonHelperAbilities.oceanBoundCheck(game);
    }

    @ButtonHandler("loseAFleetCultural")
    private static void loseAFleetCultural(Game game, Player player, ButtonInteractionEvent event) {
        MahactTokenService.removeFleetCC(
                game,
                player,
                Msg.of("common.mahactTokens.reason.exchangeProgram")
                        .with("card", Arg.model(ModelType.ACTION_CARD, "exchangeprogram")));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler("overruleStart")
    private static void resolveOverrule(Game game, Player player, ButtonInteractionEvent event) {
        List<Button> buttons = getOverrulePrimaryButtons(game, player, false);
        String message = Msg.of("ac.resolve.te.overrule.chooseStrategyCard").build(player);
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
            buttons.add(Buttons.green(
                    "leadershipGenerateCCButtons",
                    Msg.of("ac.resolve.te.strategize.leadership.button").build(player),
                    CardEmojis.SC1));
        }
        if (isReadiedForStrategize(game, player, 2)) {
            buttons.add(Buttons.green(
                    "diploRefresh2",
                    Msg.of("ac.resolve.te.strategize.diplomacy.button").build(player),
                    CardEmojis.SC2));
        }
        if (isReadiedForStrategize(game, player, 3)) {
            buttons.add(Buttons.green(
                    "draw2 AC",
                    Msg.of("ac.resolve.te.strategize.politics.button").build(player),
                    CardEmojis.getACEmoji(game)));
        }
        if (isReadiedForStrategize(game, player, 4)) {
            buttons.add(Buttons.green(
                    "construction_spacedock", Msg.of("scs.controls.dock.button"), Lang.of(game), UnitEmojis.spacedock));
            buttons.add(Buttons.green(
                    "construction_pds", Msg.of("scs.controls.pds.button"), Lang.of(game), UnitEmojis.pds));
        }
        if (isReadiedForStrategize(game, player, 5)) {
            buttons.add(Buttons.green(
                    "non_sc_refresh",
                    Msg.of("ac.resolve.te.strategize.trade.button").build(player),
                    MiscEmojis.comm));
        }
        if (isReadiedForStrategize(game, player, 6)) {
            buttons.add(Buttons.green(
                    "warfareBuild",
                    Msg.of("ac.resolve.te.strategize.warfare.button").build(player),
                    CardEmojis.SC6));
        }
        if (isReadiedForStrategize(game, player, 7)) {
            if (player.hasAbility("propagation")) {
                buttons.add(Buttons.green(
                        "leadershipGenerateCCButtons_",
                        Msg.of("ac.resolve.te.strategize.nekro.button").build(player)));
            } else {
                buttons.add(Buttons.getATech(Lang.of(game)).withEmoji(CardEmojis.SC7.asEmoji()));
            }
        }
        if (isReadiedForStrategize(game, player, 8)) {
            buttons.add(Buttons.green(
                    "non_sc_draw_so",
                    Msg.of("ac.resolve.te.strategize.imperial.button").build(player),
                    CardEmojis.SecretObjective));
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

        String message = Msg.of("ac.resolve.te.strategize.prompt")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(player);
        String msg2 = playerText(Msg.of("ac.resolve.te.strategize.tokenDeducted"), player);
        if (player.getStrategicCC() > 0) {

            player.setStrategicCC(player.getStrategicCC() - 1);
            ButtonHelperCommanders.resolveMuaatCommanderCheck(player, game, event);
            OnyxxaTechHandler.offerSacrificialCommandRefundForStrategize(
                    game, player, readiedStrategyCardHolders(game, player));
        } else {
            msg2 = playerText(Msg.of("ac.resolve.te.strategize.noToken"), player);
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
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
        String message = playerText(Msg.of("ac.resolve.te.mercenaryContract.choosePlanet"), player);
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
            String message = planetText(
                    Msg.of("ac.resolve.te.mercenaryContract.paid").withPlayer(player, PlayerForm.REPRESENTATION),
                    planet,
                    player);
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
        List<Button> buttons = new ArrayList<>();
        List<Tile> tiles = ButtonHelper.getTilesWithShipsInTheSystem(player, game);
        for (Tile tile : tiles) {
            if (tile.getPosition().equalsIgnoreCase(pos) || CommandCounterHelper.hasCC(player, tile)) {
                continue;
            }
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "rescuePart2_" + pos + "_" + tile.getPosition(),
                    tile.getRepresentationForButtons(Lang.of(game))));
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.resolve.te.rescue.chooseSystem")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("rescuePart2_")
    public static void rescuePart2(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String pos = buttonID.split("_")[2];
        Tile tile = game.getTileByPosition(pos);
        String pos2 = buttonID.split("_")[1];
        Tile tile2 = game.getTileByPosition(pos2);
        Msg message = Msg.of("ac.resolve.te.rescue.chooseShip")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("from", Arg.raw(tile.getRepresentation(Lang.of(game))))
                .with("to", Arg.raw(tile2.getRepresentation(Lang.of(game))));
        List<Button> buttons = ButtonHelperHeroes.getArgentHeroStep3Buttons(game, player, "spoof_" + pos2 + "_" + pos);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message.build(player), buttons);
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
        Msg chooseSystem = Msg.of("ac.resolve.te.pirates.chooseSystem")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("note", "none")
                .with("cost", Arg.count(cost))
                .with("old", Arg.raw(String.valueOf(player.getTg())))
                .with("new", Arg.raw(String.valueOf(player.getTg() - cost)));
        if (allowRes) {
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
            Button DoneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("ac.resolve.te.pirates.pay").build(player),
                    buttons);
        } else if (cost == 0) {
            chooseSystem = chooseSystem.with("note", "free");
        } else if (player.getTg() < cost) {
            chooseSystem = chooseSystem.with("note", "cannotDeduct");
        } else {
            chooseSystem = chooseSystem.with("note", "deducted");
            player.setTg(player.getTg() - cost);
        }
        String message = chooseSystem.build(player);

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

            String message = systemText(Msg.of("ac.resolve.te.pirateContract.paid"), tile, player);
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

            String message = systemText(Msg.of("ac.resolve.te.mercenaryCaptains.hired"), tile, player);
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

            String message = systemText(Msg.of("ac.resolve.te.pirateFleet.paid"), tile, player);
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
                String label = planetText(Msg.of("ac.resolve.te.brilliance.ready.button"), planet, player);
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
                    buttons.add(Buttons.gray(
                            id,
                            Msg.of("ac.resolve.te.brilliance.unlockOneFog.button")
                                    .with("color", Arg.raw(p.getColor()))
                                    .build(player)));
                } else {
                    String label = Msg.of("ac.resolve.te.brilliance.unlockNamed.button")
                            .with("name", Arg.raw(p.getBreakthroughModel().getName()))
                            .build(player);
                    buttons.add(Buttons.gray(id, label, p.getFactionEmoji()));
                }
            } else if (lockedCount > 1) {
                String owner =
                        game.isFowMode() ? p.getColor() : p.getFactionModel().getShortName();
                String label = Msg.of("ac.resolve.te.brilliance.unlockMany.button")
                        .with("count", Arg.count(lockedCount))
                        .with("name", Arg.raw(owner))
                        .build(player);
                if (game.isFowMode()) {
                    buttons.add(Buttons.gray(id, label));
                } else {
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
