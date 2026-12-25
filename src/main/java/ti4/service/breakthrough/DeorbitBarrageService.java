package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;
import ti4.service.regex.RegexService;

@UtilityClass
public class DeorbitBarrageService {

    private String deorbitRep(boolean includeCardText) {
        return Mapper.getBreakthrough("saarbt").getRepresentation(includeCardText);
    }

    private List<Planet> getAllPlanetsInRange(Game game, Player player) {
        Predicate<Tile> asteroidWithUnit = Tile.tileHasPlayerShips(player).and(Tile::isAsteroidField);
        List<Tile> asteroids =
                game.getTileMap().values().stream().filter(asteroidWithUnit).toList();

        return asteroids.stream()
                .map(Tile::getPosition)
                .flatMap(pos -> FoWHelper.getAdjacentTiles(game, pos, player, false).stream())
                .flatMap(pos -> FoWHelper.getAdjacentTiles(game, pos, player, false).stream())
                .collect(Collectors.toSet())
                .stream()
                .map(game::getTileByPosition)
                .flatMap(tile -> tile.getPlanetUnitHolders().stream())
                .filter(Planet::hasUnits)
                .toList();
    }

    public void postInitialButtons(Game game, Player player) {
        Set<String> colorIDsInRange = getAllPlanetsInRange(game, player).stream()
                .flatMap(planet -> planet.getUnitColorsOnHolder().stream())
                .collect(Collectors.toSet());
        List<Button> buttons = new ArrayList<>();
        for (String colorID : colorIDsInRange) {
            Player p2 = game.getPlayerFromColorOrFaction(colorID);
            if (p2 == null || p2.is(player)) continue;

            buttons.add(Buttons.red("deorbitBarrageTarget_" + p2.getFaction(), null, p2.fogSafeEmoji()));
        }
        String msg = Msg.of("faction.deorbitBarrage.choosePlayer")
                .withPlayer(player, PlayerForm.REPRESENTATION)
                .with("name", deorbitRep(true))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), msg, buttons);
    }

    @ButtonHandler("deorbitBarrageTarget_")
    private static void deorbitBarrageStep1(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "deorbitBarrageTarget_" + RegexHelper.factionRegex(game);
        Player player2 = game.getPlayerFromColorOrFaction(buttonID.split("_")[1]);
        RegexService.runMatcher(regex, buttonID, matcher -> {
            String target = Mapper.getColorID(matcher.group("faction"));
            String prefixID = player.factionButtonChecker() + "deorbitBarragePlanet_";
            List<Button> buttons = getAllPlanetsInRange(game, player).stream()
                    .filter(planet -> planet.getUnitCount(player2.getColorID()) > 0)
                    .map(pl -> Buttons.gray(
                            prefixID + pl.getName(),
                            Msg.of("faction.deorbitBarrage.target.button")
                                    .with("planet", Helper.getPlanetName(pl.getName(), Lang.of(game))),
                            Lang.of(game)))
                    .toList();

            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("faction.choosePlanetTarget").build(game),
                    buttons);
            ButtonHelper.deleteMessage(event);
        });
    }

    @ButtonHandler("deorbitBarragePlanet_")
    private static void deorbitBarrageStep2(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String planet = buttonID.split("_")[1];
        for (int x = 0; x < Helper.getPlayerResourcesAvailable(player, game) + player.getTg() + 1; x++) {
            buttons.add(Buttons.gray("deorbitBarrageResource_" + planet + "_" + x, "" + x));
        }
        String message = Msg.of("faction.deorbitBarrage.chooseAmount")
                .with("goods", Arg.yesNo(player.getTg() > 0))
                .build(game);
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message, buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("deorbitBarrageResource_")
    private static void deorbitBarrageStep3(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        List<Button> buttons = new ArrayList<>();
        String planet = buttonID.split("_")[1];
        int amount = Integer.parseInt(buttonID.split("_")[2]);
        Player p2 = game.getPlanetOwner(planet);
        if (p2 == null) {
            p2 = game.getPlayerFromColorOrFaction("neutral");
        }
        String planetRep = Helper.getPlanetRepresentation(planet, game);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Msg.of("faction.deorbitBarrage.targeting")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("planet", planetRep)
                        .with("count", amount)
                        .build(game));
        ButtonHelper.deleteMessage(event);
        if (amount > 0) {
            int hits = 0;
            List<String> results = new ArrayList<>();
            for (int x = 0; x < amount; x++) {
                Die d1 = new Die(4);
                results.add(String.valueOf(d1.getResult()));
                if (d1.isSuccess()) {
                    hits++;
                }
            }
            String msg = Msg.of("faction.deorbitBarrage.rolled")
                    .with("emoji", FactionEmojis.Saar.toString())
                    .with("dice", String.join(", ", results))
                    .with("hits", hits)
                    .build(game);
            MessageHelper.sendMessageToChannel(p2.getCorrectChannel(), msg);
            if (hits > 0) {
                if (p2.hasAbility("data_recovery")) {
                    ButtonHelperAbilities.dataRecovery(p2, game, event, "dataRecovery_" + player.getColor());
                }
                buttons.add(Buttons.red(
                        "getDamageButtons_" + game.getTileFromPlanet(planet).getPosition() + "_bombardment",
                        Msg.of("combat.hits.assign.button").with("count", hits),
                        Lang.of(game)));
                MessageHelper.sendMessageToChannelWithButtons(
                        game.isFowMode() ? p2.getCorrectChannel() : event.getMessageChannel(),
                        Msg.of("faction.deorbitBarrage.assign")
                                .withPlayer(p2, PlayerForm.REPRESENTATION)
                                .with("hits", hits)
                                .build(game),
                        buttons);
            }
            buttons = ButtonHelper.getExhaustButtonsWithTG(game, player, "res");
            Button DoneExhausting = Buttons.doneExhaustingPlanetsFinishComponentAction(Lang.of(game));
            buttons.add(DoneExhausting);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    Msg.of("faction.deorbitBarrage.payOtherRolledDice")
                            .with("count", amount)
                            .build(game),
                    buttons);
        }
    }
}
