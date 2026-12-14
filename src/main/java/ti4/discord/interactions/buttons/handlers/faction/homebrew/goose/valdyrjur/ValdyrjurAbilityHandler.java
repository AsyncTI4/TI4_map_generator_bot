package ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur;

import java.util.ArrayList;
import java.util.List;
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
import ti4.message.MessageHelper;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class ValdyrjurAbilityHandler {

    private static final String SAGA = "attachment_sagatoken.png";
    private static final String USE_LONGHOUSE = "useValkyrieLonghouse_";
    private static final String USE_EDDA = "useComposeAnEdda_";
    private static final String LONGHOUSE_PRODUCTION = "valkyrieLonghouseProduction_";

    public static void addLonghouseProductionButton(List<Button> buttons, Game game, Player player, Tile tile) {
        Planet sagaPlanet = getControlledSagaPlanet(player, tile);
        if (sagaPlanet == null || player.getExhaustedPlanetsAbilities().contains(sagaPlanet.getName())) {
            return;
        }
        buttons.add(Buttons.green(
                player.factionButtonChecker() + USE_LONGHOUSE + tile.getPosition(),
                "Use Valkyrie Longhouse",
                FactionEmojis.valdyrjur));
    }

    public static void addComposeAnEddaButton(List<Button> buttons, Game game, Player player, Tile tile) {
        if (!player.hasTech("aovaldyrjurce")
                || tile.getPlanetUnitHolders().stream().noneMatch(Planet::isLegendary)) {
            return;
        }
        buttons.add(Buttons.green(
                player.factionButtonChecker() + USE_EDDA + tile.getPosition(),
                "Use Compose An Edda",
                FactionEmojis.valdyrjur));
    }

    public static void offerComposeAnEdda(Game game, Player player, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        addComposeAnEddaButton(buttons, game, player, tile);
        if (buttons.isEmpty()) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                player.getRepresentationNoPing() + ", if you win this combat, you may use _Compose An Edda_.",
                buttons);
    }

    @ButtonHandler(USE_EDDA)
    public static void useComposeAnEdda(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring(USE_EDDA.length()));
        if (tile == null
                || !player.hasTech("aovaldyrjurce")
                || tile.getPlanetUnitHolders().stream().noneMatch(Planet::isLegendary)) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        player.gainTG(2);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + " gained 2 trade goods with _Compose An Edda_ and may gain 1 command token.",
                ButtonHelper.getGainCCButtons(player));
        ButtonHelper.deleteTheOneButton(event);
    }

    @ButtonHandler(USE_LONGHOUSE)
    public static void useLonghouse(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring(USE_LONGHOUSE.length()));
        Planet sagaPlanet = getControlledSagaPlanet(player, tile);
        if (sagaPlanet == null || player.getExhaustedPlanetsAbilities().contains(sagaPlanet.getName())) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        player.exhaustPlanetAbility(sagaPlanet.getName());
        game.setStoredValue(LONGHOUSE_PRODUCTION + player.getFaction(), tile.getPosition());
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing()
                        + " exhausted _Valkyrie Longhouse_. Their total PRODUCTION is increased by "
                        + sagaPlanet.getInfluence() + " and their combined production cost is reduced by 2.");
        ButtonHelper.deleteTheOneButton(event);
    }

    public static int getLonghouseProductionBonus(Game game, Player player, Tile tile) {
        Planet sagaPlanet = getControlledSagaPlanet(player, tile);
        return sagaPlanet != null
                        && tile != null
                        && tile.getPosition().equals(game.getStoredValue(LONGHOUSE_PRODUCTION + player.getFaction()))
                ? sagaPlanet.getInfluence()
                : 0;
    }

    public static int getLonghouseProductionDiscount(Game game, Player player) {
        String position = game.getStoredValue(LONGHOUSE_PRODUCTION + player.getFaction());
        return !position.isBlank()
                        && player.getCurrentProducedUnits().keySet().stream()
                                .anyMatch(
                                        unit -> unit.split("_", 3).length > 1 && position.equals(unit.split("_", 3)[1]))
                ? 2
                : 0;
    }

    public static int applyLonghouseProductionDiscount(Game game, Player player, int cost) {
        if (getLonghouseProductionDiscount(game, player) > 0) {
            game.removeStoredValue(LONGHOUSE_PRODUCTION + player.getFaction());
        }
        return cost;
    }

    private static Planet getControlledSagaPlanet(Player player, Tile tile) {
        if (tile == null) {
            return null;
        }
        return tile.getPlanetUnitHolders().stream()
                .filter(planet -> player.getPlanets().contains(planet.getName()))
                .filter(planet -> planet.getTokenList().contains(SAGA))
                .findFirst()
                .orElse(null);
    }
}
