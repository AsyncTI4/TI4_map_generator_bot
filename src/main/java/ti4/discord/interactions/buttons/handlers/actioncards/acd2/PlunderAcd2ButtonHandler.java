package ti4.discord.interactions.buttons.handlers.actioncards.acd2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DiceHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.async.DieRollSequenceService;
import ti4.service.emoji.ExploreEmojis;

@UtilityClass
class PlunderAcd2ButtonHandler {

    private static final int RELIC_THRESHOLD = 10;
    private static final int MAX_PLANET_BUTTONS = 25;
    private static final List<Msg> ACTIVITIES = List.of(
            Msg.of("ac.plunderAcd2.activity.climbing"),
            Msg.of("ac.plunderAcd2.activity.swimming"),
            Msg.of("ac.plunderAcd2.activity.rowing"),
            Msg.of("ac.plunderAcd2.activity.biking"),
            Msg.of("ac.plunderAcd2.activity.racing"),
            Msg.of("ac.plunderAcd2.activity.fencing"),
            Msg.of("ac.plunderAcd2.activity.yippee"),
            Msg.of("ac.plunderAcd2.activity.parachuting"),
            Msg.of("ac.plunderAcd2.activity.skiing"),
            Msg.of("ac.plunderAcd2.activity.sightSeeing"),
            Msg.of("ac.plunderAcd2.activity.consultingNatives"),
            Msg.of("ac.plunderAcd2.activity.breakingIn"),
            Msg.of("ac.plunderAcd2.activity.ascending"),
            Msg.of("ac.plunderAcd2.activity.krakatoa"),
            Msg.of("ac.plunderAcd2.activity.mirage"),
            Msg.of("ac.plunderAcd2.activity.shipwrecked"),
            Msg.of("ac.plunderAcd2.activity.courting"),
            Msg.of("ac.plunderAcd2.activity.marksTheSpot"),
            Msg.of("ac.plunderAcd2.activity.slaying"),
            Msg.of("ac.plunderAcd2.activity.runningAway"),
            Msg.of("ac.plunderAcd2.activity.stealthing"),
            Msg.of("ac.plunderAcd2.activity.wishing"),
            Msg.of("ac.plunderAcd2.activity.sleuthing"),
            Msg.of("ac.plunderAcd2.activity.springingTraps"),
            Msg.of("ac.plunderAcd2.activity.snakes"),
            Msg.of("ac.plunderAcd2.activity.boulder"),
            Msg.of("ac.plunderAcd2.activity.fireballs"),
            Msg.of("ac.plunderAcd2.activity.mummy"),
            Msg.of("ac.plunderAcd2.activity.pottery"),
            Msg.of("ac.plunderAcd2.activity.hieroglyphs"),
            Msg.of("ac.plunderAcd2.activity.digging"),
            Msg.of("ac.plunderAcd2.activity.navigating"),
            Msg.of("ac.plunderAcd2.activity.torch"),
            Msg.of("ac.plunderAcd2.activity.lockPicking"),
            Msg.of("ac.plunderAcd2.activity.cobwebs"),
            Msg.of("ac.plunderAcd2.activity.grave"),
            Msg.of("ac.plunderAcd2.activity.crocodiles"),
            Msg.of("ac.plunderAcd2.activity.temple"),
            Msg.of("ac.plunderAcd2.activity.idol"),
            Msg.of("ac.plunderAcd2.activity.camel"),
            Msg.of("ac.plunderAcd2.activity.gem"));

    @ButtonHandler("resolvePlunder")
    public static void resolvePlunder(Player player, Game game, ButtonInteractionEvent event) {
        List<String> activeSystemPlanets = getActiveSystemPlanets(player, game);
        List<Button> buttons = new ArrayList<>(getPlanetButtons(player, game, activeSystemPlanets));
        if (buttons.isEmpty()) {
            buttons.addAll(getPlanetButtons(player, game, player.getPlanets()));
        } else if (!getOtherPlanets(player, activeSystemPlanets).isEmpty()) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "plunderOther",
                    Msg.of("ac.plunderAcd2.otherPlanets.button"),
                    game));
        }
        offerPlanets(player, game, event, buttons);
    }

    @ButtonHandler("plunderOther")
    public static void plunderOther(Player player, Game game, ButtonInteractionEvent event) {
        List<String> otherPlanets = getOtherPlanets(player, getActiveSystemPlanets(player, game));
        offerPlanets(player, game, event, getPlanetButtons(player, game, otherPlanets));
    }

    @ButtonHandler("plunderPlanet_")
    public static void plunderPlanet(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String planetName = buttonID.replace("plunderPlanet_", "");
        Planet planet = game.getPlanetsInfo().get(planetName);
        ButtonHelper.deleteMessage(event);
        if (planet == null || !player.hasPlanet(planetName)) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.planet").with("card", Arg.model(ModelType.ACTION_CARD, "plunder")),
                    game);
            return;
        }

        rollUntilTen(player, game, planetName, getDiceCount(planet), false);
    }

    @ButtonHandler("plunderKeepRolling_")
    public static void plunderKeepRolling(Player player, Game game, ButtonInteractionEvent event, String buttonID) {
        String payload = buttonID.replace("plunderKeepRolling_", "");
        int separator = payload.indexOf('_');
        ButtonHelper.deleteMessage(event);
        if (separator < 0) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.effect.resume").with("card", Arg.model(ModelType.ACTION_CARD, "plunder")),
                    game);
            return;
        }
        int remainingDice = Integer.parseInt(payload.substring(0, separator));
        rollUntilTen(player, game, payload.substring(separator + 1), remainingDice, true);
    }

    private static void rollUntilTen(Player player, Game game, String planetName, int diceCount, boolean continuing) {
        List<DiceHelper.Die> shownRolls = untilFirstSuccess(DiceHelper.rollDice(RELIC_THRESHOLD, diceCount));
        MessageChannel channel = player.getCorrectChannel();
        String header = Msg.of("ac.plunderAcd2.roll")
                .withPlayer(player)
                .with(
                        "detail",
                        continuing ? Msg.of("homebrew.plunder.continueRoll") : Msg.of("homebrew.plunder.startRoll"))
                .with("diceCount", diceCount)
                .with("planet", Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planetName, game))
                .build(game);
        String relicButtonId = player.factionButtonChecker() + "drawRelic";
        String keepRollingButtonId = player.factionButtonChecker() + "plunderKeepRolling_"
                + (diceCount - shownRolls.size()) + "_" + planetName;
        DieRollSequenceService.play(
                channel,
                header,
                pickActivities(game, shownRolls.size()),
                shownRolls,
                () -> announceOutcome(game, channel, shownRolls, diceCount, relicButtonId, keepRollingButtonId));
    }

    private static List<DiceHelper.Die> untilFirstSuccess(List<DiceHelper.Die> rolls) {
        for (int i = 0; i < rolls.size(); i++) {
            if (rolls.get(i).isSuccess()) {
                return rolls.subList(0, i + 1);
            }
        }
        return rolls;
    }

    private static void announceOutcome(
            Game game,
            MessageChannel channel,
            List<DiceHelper.Die> shownRolls,
            int diceCount,
            String relicButtonId,
            String keepRollingButtonId) {
        boolean foundRelic = DiceHelper.countSuccesses(shownRolls) > 0;
        String message = getPlunderLoreQuip(foundRelic).build(game);
        if (!foundRelic) {
            MessageHelper.sendMessageToChannel(channel, message);
            return;
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(relicButtonId, Msg.of("common.drawRelic.button"), game, ExploreEmojis.Relic));
        int remainingDice = diceCount - shownRolls.size();
        if (remainingDice > 0) {
            message += "\n"
                    + Msg.of("ac.plunderAcd2.keepRolling")
                            .with("count", remainingDice)
                            .build(game);
            buttons.add(Buttons.gray(
                    keepRollingButtonId,
                    Msg.of("ac.plunderAcd2.keepRolling.button").with("count", remainingDice),
                    game));
        }
        MessageHelper.sendMessageToChannelWithButtons(channel, message, buttons);
    }

    private static List<String> pickActivities(Game game, int count) {
        List<String> activities = new ArrayList<>();
        while (activities.size() < count) {
            List<Msg> shuffled = new ArrayList<>(ACTIVITIES);
            Collections.shuffle(shuffled, RandomHelper.current());
            shuffled.forEach(activity -> activities.add(activity.build(game)));
        }
        return activities.subList(0, count);
    }

    private static int getDiceCount(Planet planet) {
        if (planet.getPlanetTypes().isEmpty()) {
            return planet.getSumResourcesInfluence();
        }
        return planet.getHigherofInfluenceOrResource();
    }

    private static void offerPlanets(Player player, Game game, ButtonInteractionEvent event, List<Button> buttons) {
        ButtonHelper.deleteMessage(event);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Msg.of("ac.plunderAcd2.noPlanets").withPlayer(player).build(game));
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("ac.plunderAcd2.choosePlanet").withPlayer(player).build(game),
                buttons);
    }

    private static List<Button> getPlanetButtons(Player player, Game game, List<String> planets) {
        return planets.stream()
                .limit(MAX_PLANET_BUTTONS)
                .map(planet -> Buttons.green(
                        player.factionButtonChecker() + "plunderPlanet_" + planet,
                        Helper.getPlanetRepresentation(planet, game)))
                .toList();
    }

    private static List<String> getOtherPlanets(Player player, List<String> activeSystemPlanets) {
        return player.getPlanets().stream()
                .filter(planet -> !activeSystemPlanets.contains(planet))
                .toList();
    }

    private static List<String> getActiveSystemPlanets(Player player, Game game) {
        Tile activeSystem = game.getTileByPosition(game.getCurrentActiveSystem());
        if (activeSystem == null) {
            return List.of();
        }
        return activeSystem.getPlanetUnitHolders().stream()
                .map(Planet::getName)
                .filter(player::hasPlanet)
                .toList();
    }

    private static Msg getPlunderLoreQuip(boolean foundRelic) {
        List<Msg> quips = foundRelic
                ? List.of(
                        Msg.of("ac.plunderAcd2.quip.museum"),
                        Msg.of("ac.plunderAcd2.quip.fortune"),
                        Msg.of("ac.plunderAcd2.quip.wisely"))
                : List.of(
                        Msg.of("ac.plunderAcd2.quip.wrongPlace"),
                        Msg.of("ac.plunderAcd2.quip.marksTheSpot"),
                        Msg.of("ac.plunderAcd2.quip.poorly"));
        return quips.get(RandomHelper.current().nextInt(quips.size()));
    }
}
