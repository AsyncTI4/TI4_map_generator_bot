package ti4.service.planet;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.BreakthroughModel;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.RelicModel;
import ti4.model.TechnologyModel;
import ti4.model.UnitModel;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.game.MonumentsService;
import ti4.service.regex.RegexService;

@UtilityClass
public class EmelparService {

    public PlanetModel emelpar() {
        return Mapper.getPlanet("emelpar");
    }

    public List<Button> getReadyComponentButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();

        String prefix = "emelparReady_planet_" + player.getFaction() + "_";
        for (String planet : player.getExhaustedPlanets()) {
            buttons.add(Buttons.green(prefix + planet, Helper.getPlanetRepresentation(planet, game)));
        }

        prefix = "emelparReady_breakthrough_" + player.getFaction() + "_";
        for (String bt : player.getBreakthroughIDs()) {
            if (player.isBreakthroughExhausted(bt) && player.isBreakthroughUnlocked(bt)) {
                BreakthroughModel btModel = Mapper.getBreakthrough(bt);
                buttons.add(Buttons.blue(
                        prefix + bt,
                        readyLabel("breakthrough", btModel.localizedName(Lang.of(game))),
                        Lang.of(game),
                        player.fogSafeEmoji()));
            }
        }

        prefix = "emelparReady_leader_" + player.getFaction() + "_";
        for (Leader leader : player.getLeaders()) {
            if (leader.isExhausted()) {
                String leaderName =
                        leader.getLeaderModel().map(LeaderModel::getName).orElse(leader.getId());
                buttons.add(Buttons.gray(
                        prefix + leader.getId(),
                        readyLabel(Constants.AGENT.equals(leader.getType()) ? "agent" : "leader", leaderName),
                        Lang.of(game),
                        LeaderEmojis.getLeaderTypeEmoji(leader.getType())));
            }
        }

        prefix = "emelparReady_relic_" + player.getFaction() + "_";
        for (String relic : player.getExhaustedRelics()) {
            RelicModel model = Mapper.getRelic(relic);
            buttons.add(Buttons.red(
                    prefix + relic,
                    readyLabel("relic", model.localizedName(Lang.of(game))),
                    Lang.of(game),
                    ExploreEmojis.Relic));
        }

        prefix = "emelparReady_tech_" + player.getFaction() + "_";
        for (String tech : player.getExhaustedTechs()) {
            TechnologyModel model = Mapper.getTech(tech);
            buttons.add(Buttons.green(
                    prefix + tech,
                    readyLabel("tech", model.localizedName(Lang.of(game))),
                    Lang.of(game),
                    model.getCondensedReqsEmojis(true)));
        }

        prefix = "emelparReady_legendary_" + player.getFaction() + "_";
        for (String planet : player.getExhaustedPlanetsAbilities()) {
            PlanetModel model = Mapper.getPlanet(planet);
            buttons.add(Buttons.blue(
                    prefix + planet,
                    readyLabel("ability", model.localizedLegendaryAbilityName(Lang.of(game))),
                    Lang.of(game),
                    MiscEmojis.LegendaryPlanet));
        }

        prefix = "emelparReady_monument_" + player.getFaction() + "_";
        for (UnitModel monument : MonumentsService.getExhaustedMonuments(game, player)) {
            buttons.add(
                    Buttons.gray(prefix + monument.getId(), readyLabel("monument", monument.getName()), Lang.of(game)));
        }
        if (!game.isFowMode()) {
            buttons.add(Buttons.gray(
                    "getOtherFactionsEmelpar", Msg.of("planet.readyAnotherPlayersComponents.button"), Lang.of(game)));
        }

        return buttons;
    }

    @ButtonHandler(value = "getOtherFactionsEmelpar", save = false)
    private static void getOtherFactionsEmelpar(ButtonInteractionEvent event, Game game) {
        List<Button> buttons = new ArrayList<>();
        for (Player player2 : game.getRealPlayers()) {
            buttons.add(Buttons.gray(
                    "getEmelparButtons_" + player2.getFaction(),
                    player2.getFactionModel().getShortName(),
                    player2.getFactionEmoji()));
        }
        String msg = Msg.of("planet.emelpar.chooseFaction").build(game);
        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(value = "getEmelparButtons_", save = false)
    private static void getEmelparButtons(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String msg = Msg.of("planet.emelpar.chooseComponent")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .build(game);
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        List<Button> buttons = getReadyComponentButtons(game, player2);

        MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), msg, buttons);
        ButtonHelper.deleteMessage(event);
    }

    static Msg readyLabel(String kind, String name) {
        return Msg.of("planet.emelpar.ready.button").with("kind", kind).with("name", name);
    }

    private static void postSummary(ButtonInteractionEvent event, Player player, String whatReadied) {
        String summary = Msg.of("planet.emelpar.readied")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("item", whatReadied)
                .with("name", emelpar().getLegendaryNameRepresentation())
                .build(player);
        MessageHelper.sendMessageToEventChannel(event, summary);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("emelparReady_planet_")
    private static void readyPlanet(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        String regex = "emelparReady_planet_" + RegexHelper.unitHolderRegex(game, "planet");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String planet = matcher.group("planet");
            player2.refreshPlanet(planet);
            String readyItem = Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, game);
            postSummary(event, player, readyItem);
        });
    }

    @ButtonHandler("emelparReady_breakthrough_")
    private static void readyBreakthrough(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "emelparReady_breakthrough_" + RegexHelper.breakthroughRegex(game);
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String bt = matcher.group("breakthrough");
            player2.setBreakthroughExhausted(bt, false);
            String readyItem = player2.getBreakthroughModel(bt).getNameRepresentation(Lang.of(game));
            postSummary(event, player, readyItem);
        });
    }

    @ButtonHandler("emelparReady_leader_")
    private static void readyLeader(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "emelparReady_leader_" + RegexHelper.leaderRegex(game);
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String leaderID = matcher.group("leader");
            Leader leader = player2.getLeaderByID(leaderID).orElse(null);
            if (leader != null) {
                leader.setExhausted(false);
                String readyMsg = leader.getLeaderModel()
                        .map(leaderModel -> leaderModel.getNameRepresentation(Lang.of(game)))
                        .orElse(leaderID);
                postSummary(event, player, readyMsg);
            }
        });
    }

    @ButtonHandler("emelparReady_relic_")
    private static void readyRelic(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        String relicID = buttonID.replace("emelparReady_relic_", "");
        RelicModel model = Mapper.getRelic(relicID);
        player2.removeExhaustedRelic(relicID);
        String readyMsg = ExploreEmojis.Relic + " " + model.localizedName(Lang.of(game));
        postSummary(event, player, readyMsg);
    }

    @ButtonHandler("emelparReady_tech_")
    private static void readyTechnology(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "emelparReady_tech_" + RegexHelper.techRegex(game);
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String techID = matcher.group("tech");
            player2.refreshTech(techID);
            TechnologyModel model = Mapper.getTech(techID);
            String readyMsg = model.getNameRepresentation(Lang.of(game));
            postSummary(event, player, readyMsg);
        });
    }

    @ButtonHandler("emelparReady_legendary_")
    private static void readyLegendaryAbility(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "emelparReady_legendary_" + RegexHelper.unitHolderRegex(game, "planet");
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[2]);
        buttonID = buttonID.replace(player2.getFaction() + "_", "");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String planet = matcher.group("planet");
            PlanetModel model = Mapper.getPlanet(planet);
            player2.refreshPlanetAbility(planet);
            String readyMsg = model.getLegendaryNameRepresentation(Lang.of(game));
            postSummary(event, player, readyMsg);
        });
    }

    @ButtonHandler("emelparReady_monument_")
    private static void readyMonument(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String payload = buttonID.replace("emelparReady_monument_", "");
        int separator = payload.indexOf('_');
        if (separator < 1) {
            return;
        }
        Player player2 = game.getPlayerFromColorOrFaction(payload.substring(0, separator));
        if (player2 == null) {
            return;
        }
        String monumentId = payload.substring(separator + 1);
        if (!MonumentsService.readyMonument(game, player2, monumentId)) {
            return;
        }
        UnitModel monument = Mapper.getUnit(monumentId);
        postSummary(
                event,
                player,
                monument == null
                        ? monumentId
                        : Msg.of("planet.emelpar.monument")
                                .with("name", monument.localizedName(Lang.of(player)))
                                .build(player));
    }
}
