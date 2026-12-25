package ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.ButtonHelperModifyUnits;
import ti4.helpers.DisasterWatchHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.GenericCardModel;
import ti4.model.Mapper;
import ti4.model.StrategyCardModel;
import ti4.model.TechnologyModel;
import ti4.service.fow.PlanetTargetService;
import ti4.service.fow.PlanetTargetService.PlanetTargetSpec;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.regex.RegexService;
import ti4.service.tech.ListTechService;

public class PlotCardsService {

    private static final String MARIONETTES = "marionettes";
    private static final String SEETHE = "seethe";
    private static final String EXTRACT = "extract";
    private static final String SIPHON = "siphon";
    private static final String ENERVATE = "enervate";
    private static final String ASSAIL = "assail";

    public static boolean hasPuppetedWith(Player obsidian, Player puppet, String plotID) {
        return obsidian.hasAbility(MARIONETTES)
                && obsidian.getPuppetedFactionsForPlot(plotID).contains(puppet.getFaction());
    }

    private static Optional<Player> findPuppeteer(Game game, Player puppet, String plotID) {
        return Optional.ofNullable(Helper.getPlayerFromAbility(game, MARIONETTES))
                .filter(obsidian -> hasPuppetedWith(obsidian, puppet, plotID));
    }

    public static boolean isAssailed(Player obsidian, Player opponent) {
        return hasPuppetedWith(obsidian, opponent, ASSAIL);
    }

    public static void offerWhenRevealedEffect(Player obsidian, String plotID, List<Player> puppets) {
        if (SEETHE.equals(plotID)) offerWhenRevealedButtons(obsidian, puppets, "revealSeethe_", SEETHE);
        if (EXTRACT.equals(plotID)) offerWhenRevealedButtons(obsidian, puppets, "revealExtract_", EXTRACT);
    }

    private static void offerWhenRevealedButtons(
            Player obsidian, List<Player> puppets, String buttonPrefix, String plotID) {
        List<Button> buttons = new ArrayList<>();
        String prefix = obsidian.factionButtonChecker() + buttonPrefix;
        for (Player p : puppets) {
            if (p == null) continue;
            buttons.add(Buttons.red(prefix + p.getFaction(), p.getFactionNameOrColor(), p.fogSafeEmoji()));
        }
        String message = obsidian.getRepresentation() + " Resolve the " + plotName(obsidian, plotID) + " plot:";
        MessageHelper.sendMessageToChannelWithButtons(obsidian.getCorrectChannel(), message, buttons);
    }

    private static String plotName(Player player, String plotID) {
        return Mapper.getPlot(plotID).localizedName(Lang.of(player));
    }

    public static void resolveSeetheAtStatusPhase(Game game, Player puppet) {
        findPuppeteer(game, puppet, SEETHE).ifPresent(obsidian -> {
            String seetheMsg = obsidian.getRepresentation() + ", please destroy one infantry belonging to "
                    + puppet.getRepresentation() + ", using _" + plotName(obsidian, SEETHE) + "_.";
            List<Button> removeButtons = ButtonHelperModifyUnits.getRemoveThisTypeOfUnitButton(puppet, game, "gf");
            MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), seetheMsg, removeButtons);
        });
    }

    public static void resolveSiphon(Game game, Player puppet, int realGain) {
        findPuppeteer(game, puppet, SIPHON).ifPresent(obsidian -> {
            String siphonMsg;
            if (game.isFowMode()) {
                siphonMsg = obsidian.getRepresentation()
                        + ", the puppeted player for _" + plotName(obsidian, SIPHON)
                        + "_ has gained commodities, so you gain " + realGain
                        + " trade goods. ";
            } else {
                siphonMsg = obsidian.getRepresentation()
                        + ", your puppet, " + puppet.getRepresentationNoPing()
                        + ", has gained commodities, and so you have _Siphon_'d " + realGain
                        + " trade goods. ";
            }
            siphonMsg += "(" + obsidian.getTg() + "->" + (obsidian.getTg() + realGain) + ")";
            MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), siphonMsg);
            obsidian.setTg(obsidian.getTg() + realGain);

            ButtonHelperAbilities.pillageCheck(obsidian, game);
        });
    }

    public static void offerExtract(Game game, Player puppet, String techID, TechnologyModel techModel) {
        if (techModel.getFaction().isPresent()) return;
        Optional<Player> puppeteer = findPuppeteer(game, puppet, EXTRACT)
                .filter(obsidian -> !obsidian.is(puppet))
                .filter(obsidian -> !obsidian.getTechs().contains(techID));
        puppeteer.ifPresent(obsidian -> {
            String msg = obsidian.getRepresentation() + ", _"
                    + Mapper.getTech(techID).getName() + "_ has just been gained by " + puppet.getRepresentationNoPing()
                    + ". Your _" + plotName(obsidian, EXTRACT)
                    + "_ plot card allows you to gain this technology for yourself by paying 4 resources.";

            List<Button> buttons2 = new ArrayList<>();
            buttons2.add(Buttons.green(
                    "getTech_" + Mapper.getTech(techID).getAlias() + "__noPay",
                    Mapper.getTech(techID).localizedName(Lang.of(game))));
            buttons2.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(obsidian.getCardsInfoThread(), msg, buttons2);
            List<Button> buttons = ButtonHelper.getExhaustButtonsWithTG(game, obsidian, "res");
            Button doneExhausting = Buttons.doneExhaustingPlanetsSpitItOut(Lang.of(game));
            buttons.add(doneExhausting);
            buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannelWithButtons(
                    obsidian.getCardsInfoThread(),
                    Msg.of("faction.plotCards.canUseTheseButtonsPay").build(game),
                    buttons);
        });
    }

    public static void resolveEnervate(
            GenericInteractionCreateEvent event, Game game, Player puppet, StrategyCardModel scModel, int scToPlay) {
        findPuppeteer(game, puppet, ENERVATE)
                .filter(obsidian -> MegagameGroupService.allowsTarget(game, obsidian, puppet))
                .ifPresent(obsidian -> {
                    if (scModel.usesAutomationForSCID("pok1leadership")) {
                        String enervateMsg = obsidian.getRepresentation() + ", your _" + plotName(obsidian, ENERVATE)
                                + "_ puppet has played **Leadership**, so you can resolve the primary instead of the secondary. ";
                        MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), enervateMsg);
                    } else {
                        String enervateMsg = obsidian.getRepresentation() + ", your _" + plotName(obsidian, ENERVATE)
                                + "_ puppet has played a strategy card, so you have been marked as following for free. ";
                        MessageHelper.sendMessageToChannel(obsidian.getCorrectChannel(), enervateMsg);
                        obsidian.addFollowedSC(scToPlay, event);
                    }
                });
    }

    @ButtonHandler("addFactionTokenToPlot_")
    private static void addFactionToPlot(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String plotRx = RegexHelper.genericCardRegex();
        String factionRx = RegexHelper.optional("_" + RegexHelper.factionRegex(game));
        Matcher plotMatcher =
                Pattern.compile("addFactionTokenToPlot_" + plotRx + factionRx).matcher(buttonID);
        if (plotMatcher.matches()) {
            String plotID = plotMatcher.group("genericcard");
            String faction = plotMatcher.group("faction");
            GenericCardModel plot = Mapper.getPlot(plotID);
            if (StringUtils.isBlank(faction)) {
                List<Button> buttons =
                        ActionCardHelper.getFactionButtonsForPlot(game, player, plotID, "addFactionTokenToPlot_");
                String msg = Msg.of("faction.plotCards.addAFactionTo")
                        .with("name", plot.localizedName(Lang.of(player)))
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
            } else {
                player.setPlotCardFaction(plotID, faction);
                Player p2 = game.getPlayerFromColorOrFaction(faction);
                String player2 = p2 == null ? faction : p2.getRepresentation(false, true);
                String msg = Msg.of("faction.plotCards.addToken")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("target", player2)
                        .with("plot", player.getPlotCards().get(plotID))
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
            CommanderUnlockCheckService.checkPlayer(player, "firmament");
        }
    }

    @ButtonHandler("removeFactionTokenFromPlot_")
    private static void removeFactionFromPlot(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String plotRx = RegexHelper.genericCardRegex();
        String factionRx = RegexHelper.optional("_" + RegexHelper.factionRegex(game));
        Matcher plotMatcher = Pattern.compile("removeFactionTokenFromPlot_" + plotRx + factionRx)
                .matcher(buttonID);
        if (plotMatcher.matches()) {
            String plotID = plotMatcher.group("genericcard");
            String faction = plotMatcher.group("faction");
            GenericCardModel plot = Mapper.getPlot(plotID);
            if (StringUtils.isBlank(faction)) {
                List<Button> buttons =
                        ActionCardHelper.getFactionButtonsForPlot(game, player, plotID, "removeFactionTokenFromPlot_");
                String msg = Msg.of("faction.plotCards.removeAFactionFrom")
                        .with("name", plot.localizedName(Lang.of(player)))
                        .build(game);
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
            } else {
                player.removePlotCardFaction(plotID);
                Player p2 = game.getPlayerFromColorOrFaction(faction);
                String player2 = p2 == null ? faction : p2.getRepresentation(false, true);
                String msg = Msg.of("faction.plotCards.removeToken")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .with("target", player2)
                        .with("plot", player.getPlotCards().get(plotID))
                        .build(game);
                MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);
                ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            }
            CommanderUnlockCheckService.checkPlayer(player, "firmament");
        }
    }

    @ButtonHandler("revealSeethe_")
    private static void handleRevealSeethe(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "revealSeethe_" + RegexHelper.factionRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Player puppet = game.getPlayerFromColorOrFaction(matcher.group("faction"));
            if (puppet == null) return;

            List<Button> buttons = new ArrayList<>();
            String message = player.getRepresentation() + ", please choose a non-home planet controlled by "
                    + puppet.getRepresentation(false, false) + " to eradicate.";
            if (game.isFowMode()) {
                // This list disclosed the victim's entire non-home holdings AND the garrison size on each.
                // The unit count is dropped outright rather than made optional - it is the leak.
                buttons = PlanetTargetService.targetButtons(
                        game,
                        player,
                        PlanetTargetSpec.of(player.factionButtonChecker() + "resolveSeethe")
                                .where(pl -> game.getTileFromPlanet(pl.getName()) != null
                                        && !game.getTileFromPlanet(pl.getName()).isHomeSystem(game))
                                .withPageNavPrefix(player.factionButtonChecker() + "resolveSeethe_"),
                        buttons);
                message = player.getRepresentation() + ", please choose a non-home planet to eradicate.";
            } else {
                for (String planet : puppet.getPlanets()) {
                    Tile tile = game.getTileFromPlanet(planet);
                    if (tile == null) continue;
                    if (tile.isHomeSystem(game)) continue;

                    Planet p = tile.getUnitHolderFromPlanet(planet);
                    if (p == null) continue;

                    String id = player.factionButtonChecker() + "resolveSeethe_" + planet;
                    String label = Msg.of("faction.plotCards.units")
                            .with("planet", Helper.getPlanetRepresentation(planet, game))
                            .with("p", p.getUnitCount())
                            .build(game);
                    buttons.add(Buttons.red(id, label));
                }
            }
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        });
    }

    @ButtonHandler("revealExtract_")
    private static void handleRevealExtract(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "revealExtract_" + RegexHelper.factionRegex(game);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Player puppet = game.getPlayerFromColorOrFaction(matcher.group("faction"));
            if (puppet == null) return;

            List<TechnologyModel> techs = new ArrayList<>();
            for (String tech : puppet.getTechs()) {
                TechnologyModel model = Mapper.getTech(tech);
                if (player.hasTech(tech)) continue;
                if (player.getPurgedTechs().contains(tech)) continue;
                if (model.isFactionTech()) continue;
                techs.add(model);
            }
            List<Button> buttons = ListTechService.getTechButtons(techs, player, "free");

            String message = player.getRepresentation() + ", please choose a technology to gain from "
                    + puppet.getRepresentation(false, false) + ".";
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        });
    }

    @ButtonHandler("resolveSeethe_")
    private static void resolveSeethe(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        var seetheSpec = PlanetTargetSpec.of(player.factionButtonChecker() + "resolveSeethe")
                .where(pl -> game.getTileFromPlanet(pl.getName()) != null
                        && !game.getTileFromPlanet(pl.getName()).isHomeSystem(game))
                .withPageNavPrefix(player.factionButtonChecker() + "resolveSeethe_");
        if (PlanetTargetService.handlePlanetPage(event, game, player, buttonID, seetheSpec)) return;
        // planetNameRegex, not unitHolderRegex: the latter only matches planets on THIS map, so a
        // Blind-Target press naming a real-but-off-map planet would never match and the interaction would
        // silently fail instead of fizzling - the null checks below exist precisely to catch that case.
        String regex = "resolveSeethe_" + RegexHelper.planetNameRegex(game, "planet");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile t = game.getTileFromPlanet(matcher.group("planet"));
            if (t == null) {
                PlanetTargetService.fizzle(player);
                return;
            }

            Planet planet = t.getUnitHolderFromPlanet(matcher.group("planet"));
            if (planet == null) {
                PlanetTargetService.fizzle(player);
                return;
            }
            // Non-home is a builder filter, so a blind-typed target has to be re-checked here or Seethe
            // would eradicate units on any planet at all.
            if (t.isHomeSystem(game)) {
                PlanetTargetService.fizzle(player);
                return;
            }

            boolean disaster = planet.getUnitCount() >= 15;
            if (disaster) {
                String disastermsg = "Moments before disaster in game " + game.getName() + ".";
                DisasterWatchHelper.postTileInDisasterWatch(game, event, t, 0, disastermsg);
            }
            String disastermsg = Msg.of("faction.plotCards.hasBeenEradicatedWith")
                    .with("planet", Helper.getPlanetRepresentation(planet.getName(), game))
                    .with("plotName", plotName(player, SEETHE))
                    .build(game);

            MessageHelper.sendMessageToChannel(player.getCorrectChannel(), disastermsg);

            planet.getUnitsByState().clear();

            ButtonHelper.deleteMessage(event);

            if (disaster) {

                DisasterWatchHelper.postTileInDisasterWatch(game, event, t, 0, disastermsg);
            }
        });
    }
}
