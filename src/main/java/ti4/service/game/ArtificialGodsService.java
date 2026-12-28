package ti4.service.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperExplore;
import ti4.helpers.FoWHelper;
import ti4.helpers.SecretObjectiveHelper;
import ti4.helpers.thundersedge.BreakthroughCommandHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.map.FractureService;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class ArtificialGodsService {
    private static final String CLAIM = "artificialGodsClaim_";
    private static final List<String> PLANETS = List.of("minerva", "apollo", "terminus");
    private static final Map<String, List<String>> COSTS = Map.of(
            "minerva", List.of("Spend 5 Influence", "Exhaust a Technology Specialty Planet", "Purge 1 Relic Fragment"),
            "apollo", List.of("Spend 5 Resources", "Exhaust Planets of 2 Different Traits", "Discard 2 Action Cards"),
            "terminus", List.of("Spend 3 Trade Goods", "Exhaust a Legendary Planet", "Discard 1 Secret Objective"));

    public static List<String> getPlanetNames() {
        return PLANETS;
    }

    public static List<String> getExpeditionCosts(String planet) {
        return COSTS.getOrDefault(planet, List.of());
    }

    public static String claimant(Game game, String planet, int index) {
        return game.getStoredValue(CLAIM + planet + index);
    }

    public static boolean allPlanetsPlaced(Game game) {
        return getPlanetNames().stream().allMatch(p -> game.getTileFromPlanet(p) != null);
    }

    public static Button expeditionButton(Player player) {
        return Buttons.gray(
                player.factionButtonChecker() + "artificialGodsMenu",
                Msg.of("common.expeditions.start.button"),
                player);
    }

    public static List<Button> freeExpeditionButtons(Game game, Player player, String prefix) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : getPlanetNames()) {
            List<String> expeditions = getExpeditionCosts(planet);
            for (int i = 0; i < expeditions.size(); i++) {
                if (game.getStoredValue(CLAIM + planet + i).isBlank()) {
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + prefix + planet + "_" + i,
                            capitalize(planet) + ": " + expeditions.get(i)));
                }
            }
        }
        return buttons;
    }

    @ButtonHandler("artificialGodsMenu")
    public static void menu(Game game, Player player, ButtonInteractionEvent event) {
        if (!game.isArtificialGodsMode()) return;
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), expeditionStatus(game, player), expeditionButtons(game, player));
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    private static String expeditionStatus(Game game, Player player) {
        StringBuilder status = new StringBuilder("**Age of Artificial Gods expeditions**");
        for (String planet : getPlanetNames()) {
            List<String> expeditions = getExpeditionCosts(planet);
            status.append("\n__").append(capitalize(planet)).append("__");
            for (int i = 0; i < expeditions.size(); i++) {
                String owner = game.getStoredValue(CLAIM + planet + i);
                status.append("\n> ").append(expeditions.get(i)).append(": ");
                Player claimant = game.getPlayerFromColorOrFaction(owner);
                status.append(
                        claimant == null
                                ? "Available"
                                : game.isFowMode() && !FoWHelper.canSeeStatsOfPlayer(game, claimant, player)
                                        ? "Claimed"
                                        : claimant.getRepresentationNoPing());
            }
        }
        return status.toString();
    }

    private static List<Button> expeditionButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        for (String planet : getPlanetNames()) {
            List<String> expeditions = getExpeditionCosts(planet);
            for (int i = 0; i < expeditions.size(); i++) {
                String owner = game.getStoredValue(CLAIM + planet + i);
                if (owner.isBlank())
                    buttons.add(Buttons.green(
                            player.factionButtonChecker() + "artificialGodsClaim_" + planet + "_" + i,
                            capitalize(planet) + ": " + expeditions.get(i)));
            }
        }
        return buttons;
    }

    @ButtonHandler("artificialGodsClaim_")
    public static void claim(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        resolveExpedition(game, player, event, buttonID.substring("artificialGodsClaim_".length()), false);
    }

    public static void resolveExpedition(
            Game game, Player player, ButtonInteractionEvent event, String expedition, boolean free) {
        String[] parts = expedition.split("_");
        if (!game.isArtificialGodsMode()
                || parts.length != 2
                || !getPlanetNames().contains(parts[0])) return;
        List<String> expeditions = getExpeditionCosts(parts[0]);
        int index;
        try {
            index = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (index < 0
                || index >= expeditions.size()
                || !game.getStoredValue(CLAIM + parts[0] + index).isBlank()) return;
        String planet = parts[0];
        String cost = expeditions.get(index);
        game.setStoredValue(CLAIM + planet + index, player.getFaction());
        String breakthroughKey = "artificialGodsFirstExpedition_" + player.getFaction();
        if (game.getStoredValue(breakthroughKey).isBlank()) {
            game.setStoredValue(breakthroughKey, "true");
            BreakthroughCommandHelper.unlockAllBreakthroughs(game, player);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " completed the **" + capitalize(planet) + "** expedition"
                        + (free ? " without paying its cost." : ": " + cost + "."));
        if (!free) offerCost(game, player, event, planet, index);
        if (completed(game, planet) == expeditions.size()) {
            game.setStoredValue("artificialGodsPlacer_" + planet, player.getFaction());
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", you may place " + capitalize(planet) + ".",
                    List.of(
                            Buttons.green(
                                    player.factionButtonChecker() + "artificialGodsPlace_" + planet,
                                    "Place " + capitalize(planet)),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
        if (free) {
            ButtonHelper.deleteMessage(event);
        } else {
            event.getMessage()
                    .editMessage(expeditionStatus(game, player))
                    .setComponents(List.of())
                    .queue(null, BotLogger::catchRestError);
        }
    }

    private static void offerCost(Game game, Player player, ButtonInteractionEvent event, String planet, int index) {
        List<Button> buttons = new ArrayList<>();
        String prompt =
                "Please pay the expedition cost: " + getExpeditionCosts(planet).get(index) + ".";
        if ("apollo".equals(planet) && index == 1) {
            prompt += " One planet can count for both traits.";
        }
        if ("terminus".equals(planet) && index == 0 && player.getTg() >= 3) {
            int before = player.getTg();
            player.setTg(before - 3);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " spent 3 trade goods (" + before + " → " + player.getTg()
                            + ").");
            return;
        }
        if ("minerva".equals(planet) && index == 2) {
            for (String fragment : player.getFragments().stream().distinct().toList()) {
                var model = Mapper.getExplore(fragment);
                buttons.add(Buttons.red(
                        player.factionButtonChecker() + "artificialGodsPurge_" + fragment,
                        Msg.of("common.actionMenu.purge.button")
                                .with("name", model == null ? fragment : model.localizedName(Lang.of(game)))
                                .build(game)));
            }
        } else if ("apollo".equals(planet) && index == 2) {
            buttons.addAll(ActionCardHelper.getDiscardActionCardButtons(player, false));
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCardsInfoThread(),
                    player.getRepresentationNoPing() + ", please discard 2 action cards.",
                    buttons);
            return;
        } else if ("terminus".equals(planet) && index == 2) {
            buttons.addAll(SecretObjectiveHelper.getUnscoredSecretObjectiveDiscardButtons(player));
            if (!buttons.isEmpty()) MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, prompt, buttons);
            else MessageHelper.sendMessageToChannel(player.getCorrectChannel(), prompt);
            return;
        } else {
            String type = "minerva".equals(planet)
                    ? (index == 0 ? "inf" : "skips")
                    : "apollo".equals(planet) ? (index == 0 ? "res" : "both") : (index == 0 ? "tgsonly" : "both");
            buttons.addAll(ButtonHelper.getExhaustButtonsWithTG(game, player, type));
            buttons.add(Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), prompt, buttons);
    }

    @ButtonHandler("artificialGodsPurge_")
    public static void purge(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String fragment = buttonID.substring("artificialGodsPurge_".length());
        if (!game.isArtificialGodsMode() || !player.getFragments().contains(fragment)) return;
        ButtonHelperExplore.resolvePurgedFragments(game, player, event, List.of(fragment));
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("artificialGodsPlace_")
    public static void place(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("artificialGodsPlace_".length()).split("_");
        if (!game.isArtificialGodsMode()
                || parts.length < 1
                || !getPlanetNames().contains(parts[0])) return;
        String planet = parts[0];
        if (!player.getFaction().equals(game.getStoredValue("artificialGodsPlacer_" + planet))
                || game.getTileFromPlanet(planet) != null) return;
        if (parts.length == 1) {
            List<Button> buttons = new ArrayList<>();
            for (Tile tile : game.getTileMap().values()) {
                if (!eligible(game, tile)) continue;
                if (game.isFowMode()
                        && !FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition())) continue;
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + "artificialGodsPlace_" + planet + "_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)));
            }
            buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
            MessageHelper.sendMessageToChannelWithButtons(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + ", choose a system for " + capitalize(planet) + ".",
                    buttons);
            ButtonHelper.deleteMessage(event);
            return;
        }
        Tile tile = game.getTileByPosition(parts[1]);
        if (tile == null || !eligible(game, tile)) return;
        AddTokenCommand.addToken(event, tile, planet, game);
        game.clearPlanetsCache();
        if (game.getTileFromPlanet(planet) == null) return;
        ButtonHelper.deleteMessage(event);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("game.artificialGods.placedIn")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .with("capitalize", capitalize(planet))
                        .with("system", tile.getRepresentationForButtons(game, player))
                        .build(game));
        Map<String, Long> counts = IntStream.range(0, getExpeditionCosts(planet).size())
                .mapToObj(i -> game.getStoredValue(CLAIM + planet + i))
                .filter(s -> !s.isBlank())
                .collect(Collectors.groupingBy(s -> s, Collectors.counting()));
        long most = counts.values().stream().mapToLong(Long::longValue).max().orElse(0);
        List<Button> choices = new ArrayList<>();
        counts.forEach((faction, count) -> {
            if (count == most) {
                Player p = game.getPlayerFromColorOrFaction(faction);
                if (p != null)
                    choices.add(FoWHelper.fogSafeTargetButton(
                            player.factionButtonChecker() + "artificialGodsChoose_" + planet + "_"
                                    + FoWHelper.factionOrColorForButtonId(p),
                            "blue",
                            p,
                            player));
            }
        });
        choices.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + ", you may choose a player who completed the most expeditions on "
                        + capitalize(planet) + ".",
                choices);
        if (allPlanetsPlaced(game) && !FractureService.isFractureInPlay(game))
            FractureService.enterPlayOrExplain(event, game, player, player.getBreakthroughID());
    }

    @ButtonHandler("artificialGodsChoose_")
    public static void choose(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("artificialGodsChoose_".length()).split("_", 2);
        if (!game.isArtificialGodsMode()
                || parts.length != 2
                || !getPlanetNames().contains(parts[0])) return;
        Player target = game.getPlayerFromColorOrFaction(parts[1]);
        Tile tile = game.getTileFromPlanet(parts[0]);
        if (target == null || tile == null) return;
        int count = (int) IntStream.range(0, getExpeditionCosts(parts[0]).size())
                .filter(i -> target.getFaction().equals(game.getStoredValue(CLAIM + parts[0] + i)))
                .count();
        List<Button> buttons = new ArrayList<>();
        for (int i = 1; i <= count; i++)
            buttons.add(Buttons.green(
                    target.factionButtonChecker() + "artificialGodsInf_" + parts[0] + "_" + i,
                    "Place " + i + " Infantry"));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCorrectChannel(),
                target.getRepresentation() + ", you may place up to " + count + " infantry on " + capitalize(parts[0])
                        + ".",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("artificialGodsInf_")
    public static void infantry(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("artificialGodsInf_".length()).split("_", 2);
        if (!game.isArtificialGodsMode()
                || parts.length != 2
                || !getPlanetNames().contains(parts[0])) return;
        Tile tile = game.getTileFromPlanet(parts[0]);
        int amount;
        try {
            amount = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return;
        }
        if (tile == null || amount < 1 || amount > getExpeditionCosts(parts[0]).size()) return;
        AddUnitService.addUnits(event, tile, game, player.getColor(), amount + " infantry " + parts[0]);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " placed " + amount + " infantry on " + capitalize(parts[0]) + ".");
        ButtonHelper.deleteMessage(event);
    }

    private static boolean eligible(Game game, Tile tile) {
        return tile.getTileModel() != null
                && !tile.getTileModel().isHyperlane()
                && !tile.isHomeSystem(game)
                && !tile.isFracture()
                && tile != game.getMecatolTile()
                && tile.getPlanetUnitHolders().size() <= 1;
    }

    private static int completed(Game game, String planet) {
        return (int) IntStream.range(0, getExpeditionCosts(planet).size())
                .filter(i -> !game.getStoredValue(CLAIM + planet + i).isBlank())
                .count();
    }

    private static String capitalize(String value) {
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }
}
