package ti4.service.unit;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.valdyrjur.ValdyrjurBreakthroughHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.RegexHelper;
import ti4.helpers.Units.UnitKey;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.emoji.FactionEmojis;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.regex.RegexService;

@UtilityClass
public class HallowedService {

    private static final int HALLOWED_TOKEN_LIMIT = 8;
    private static final String HERO_HALLOWING = "valdyrjurHeroHallowing_";
    private static final String HERO_HALLOWED_COUNT = "valdyrjurHeroHallowedCount_";

    public static List<Button> getHallowTileButtons(Player player, Game game) {
        if (!canHallow(player, game)) {
            return List.of();
        }
        List<Button> buttons = game.getTileMap().values().stream()
                .filter(tile -> !getHallowButtons(player, game, tile).isEmpty())
                .map(tile -> Buttons.green(
                        player.factionButtonChecker() + "chooseHallowSystem_" + tile.getPosition(),
                        tile.getRepresentationForButtons(game, player)))
                .limit(24)
                .collect(ArrayList::new, ArrayList::add, ArrayList::addAll);
        if (buttons.isEmpty()) {
            return List.of();
        }
        addHallowSystemCompletionButton(buttons, game, player);
        return buttons;
    }

    @ButtonHandler("getHallowTiles")
    public static void postHallowTiles(Game game, Player player) {
        List<Button> buttons = getHallowTileButtons(player, game);
        if (buttons.isEmpty()) {
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                Msg.of("common.hallow.chooseSystem")
                        .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                        .build(game),
                buttons);
    }

    public static List<Button> getHallowButtons(Player player, Game game, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        if (tile == null || !canHallow(player, game)) {
            return buttons;
        }
        String factionChecker = player.factionButtonChecker();
        for (UnitHolder unitHolder : tile.getUnitHolders().values()) {
            String holderName = unitHolder.getName();

            for (UnitKey unit : unitHolder.getUnitKeysForPlayer(player)) {
                if (unitHolder.getUnitCount(unit) <= unitHolder.getHallowedUnitCount(unit)) {
                    continue;
                }
                buttons.add(Buttons.green(
                        factionChecker + "hallow_" + tile.getPosition() + "_" + unit.asyncID() + "_" + holderName,
                        unitHolder instanceof Planet
                                ? Msg.of("common.hallow.onPlanet.button")
                                        .with(
                                                "unit",
                                                Msg.of("common.unitType.name")
                                                        .with(
                                                                "unit",
                                                                unit.unitType().plainName())
                                                        .with("name", unit.unitName()))
                                        .with("planet", Helper.getPlanetRepresentation(holderName, game))
                                        .build(game)
                                : Msg.of("common.hallow.inSpace")
                                        .with(
                                                "unit",
                                                Msg.of("common.unitType.name")
                                                        .with(
                                                                "unit",
                                                                unit.unitType().plainName())
                                                        .with("name", unit.unitName()))
                                        .build(game),
                        unit.unitEmoji()));
            }
        }
        return buttons;
    }

    public static List<Button> getHallowShipButtons(Player player, Game game, Tile tile) {
        if (tile == null || !canHallow(player, game)) {
            return List.of();
        }
        UnitHolder space = tile.getSpaceUnitHolder();
        List<Button> buttons = new ArrayList<>();
        for (UnitKey unit : space.getUnitKeysForPlayer(player)) {
            UnitModel model = player.getUnitFromUnitKey(unit);
            if (model == null || !model.getIsShip() || space.getUnitCount(unit) <= space.getHallowedUnitCount(unit)) {
                continue;
            }
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "hallow_" + tile.getPosition() + "_" + unit.asyncID() + "_space",
                    "Hallow 1 " + unit.unitName() + " in space",
                    unit.unitEmoji()));
        }
        return buttons;
    }

    public static void addRemoveHallowedTokenButton(List<Button> buttons, Game game, Tile tile) {
        if (game.getRealPlayers().stream().noneMatch(player -> player.hasAbility("einherjar_descent"))) {
            return;
        }
        buttons.add(Buttons.gray(
                "removeHallowedToken_" + tile.getPosition(), "Remove Hallowed Token", FactionEmojis.valdyrjur));
    }

    public static int getHallowedUnitCount(Player player, Game game) {
        return game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .mapToInt(holder -> holder.getHallowedUnitCount(player.getColorID()))
                .sum();
    }

    public static boolean canHallow(Player player, Game game) {
        return getTotalHallowedUnitCount(game) < HALLOWED_TOKEN_LIMIT
                && (!isHeroHallowing(game, player) || getHeroHallowedCount(game, player) < 3);
    }

    public static int getTotalHallowedUnitCount(Game game) {
        return game.getTileMap().values().stream()
                .flatMap(tile -> tile.getUnitHolders().values().stream())
                .mapToInt(UnitHolder::getTotalHallowedCount)
                .sum();
    }

    @ButtonHandler("chooseHallowSystem_")
    public static void chooseHallowSystem(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("chooseHallowSystem_".length()));
        List<Button> buttons = getHallowButtons(player, game, tile);
        if (buttons.isEmpty()) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        if (buttons.size() > 24) {
            buttons = new ArrayList<>(buttons.subList(0, 24));
        }
        addHallowUnitCompletionButton(buttons, game, player);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + ", please choose a unit to Hallow.",
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler("removeHallowedToken_")
    public static void offerRemoveHallowedTokenButtons(ButtonInteractionEvent event, Game game, String buttonID) {
        Tile tile = game.getTileByPosition(buttonID.substring("removeHallowedToken_".length()));
        List<Button> buttons = getRemoveHallowedTokenButtons(game, tile);
        if (buttons.isEmpty()) {
            ButtonHelper.deleteTheOneButton(event);
            return;
        }
        buttons.add(Buttons.red("deleteButtons", "Done"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Msg.of("common.hallowed.chooseHallowedUnitRemoveIts").build(game),
                buttons);
    }

    @ButtonHandler("removeHallowedUnit_")
    public static void removeHallowedToken(ButtonInteractionEvent event, Game game, String buttonID) {
        String regex = "removeHallowedUnit_" + RegexHelper.posRegex(game) + "_" + RegexHelper.colorRegex(game) + "_"
                + RegexHelper.unitTypeRegex() + "_" + RegexHelper.unitHolderRegex(game, "holder");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(matcher.group("holder"));
            UnitKey unit = Mapper.getUnitKey(matcher.group("unittype"), matcher.group("color"));
            if (holder == null || unit == null || holder.removeHallowedUnit(unit, 1) < 1) {
                ButtonHelper.deleteTheOneButton(event);
                return;
            }
            ButtonHelper.deleteTheOneButton(event);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("common.hallowed.hallowedTokenWasRemovedFrom")
                            .with("unit", String.valueOf(unit.unitName().toLowerCase()))
                            .build(game));
            game.getRealPlayers()
                    .forEach(player -> ValdyrjurBreakthroughHandler.offerSejdFateWeaving(event, game, player));
        });
    }

    @ButtonHandler("hallow_")
    public static void hallow(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String regex = "hallow_" + RegexHelper.posRegex(game) + "_" + RegexHelper.unitTypeRegex() + "_"
                + RegexHelper.unitHolderRegex(game, "holder");
        RegexService.runMatcher(regex, buttonID, matcher -> {
            Tile tile = game.getTileByPosition(matcher.group("pos"));
            UnitHolder holder = tile == null ? null : tile.getUnitHolders().get(matcher.group("holder"));
            UnitKey unit = Mapper.getUnitKey(matcher.group("unittype"), player.getColorID());
            if (holder == null || unit == null || !canHallow(player, game)) {
                ButtonHelper.deleteTheOneButton(event);
                return;
            }
            if (holder.addHallowedUnit(unit, 1) < 1) {
                ButtonHelper.deleteTheOneButton(event);
                return;
            }
            if (isHeroHallowing(game, player)) {
                game.setStoredValue(
                        HERO_HALLOWED_COUNT + player.getFaction(),
                        Integer.toString(getHeroHallowedCount(game, player) + 1));
            }
            refreshHallowButtons(event, player, game, tile);
            CommanderUnlockCheckService.checkAllPlayersInGame(game, "valdyrjur");
            String grammar = holder instanceof Planet ? " on " : " in ";
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    player.getRepresentationNoPing() + " Hallowed 1 " + unit.unitName() + grammar
                            + holder.getRepresentation(game) + ".");
        });
    }

    private static List<Button> getRemoveHallowedTokenButtons(Game game, Tile tile) {
        if (tile == null) {
            return List.of();
        }
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey unit : holder.getUnitKeys()) {
                if (holder.getHallowedUnitCount(unit) < 1) {
                    continue;
                }
                buttons.add(Buttons.gray(
                        "removeHallowedUnit_" + tile.getPosition() + "_" + unit.colorID() + "_" + unit.asyncID() + "_"
                                + holder.getName(),
                        "Remove Hallowed Token From " + unit.unitName(),
                        unit.unitEmoji()));
            }
        }
        return buttons;
    }

    private static void refreshHallowButtons(ButtonInteractionEvent event, Player player, Game game, Tile tile) {
        List<Button> buttons = getHallowButtons(player, game, tile);
        if (buttons.size() > 24) {
            buttons = new ArrayList<>(buttons.subList(0, 24));
        }
        addHallowUnitCompletionButton(buttons, game, player);
        event.getMessage()
                .editMessageComponents(ActionRow.partitionOf(buttons))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void beginHeroHallowing(Game game, Player player) {
        game.setStoredValue(HERO_HALLOWING + player.getFaction(), "true");
        game.setStoredValue(HERO_HALLOWED_COUNT + player.getFaction(), "0");
    }

    public static void finishHeroHallowing(Game game, Player player) {
        game.removeStoredValue(HERO_HALLOWING + player.getFaction());
        game.removeStoredValue(HERO_HALLOWED_COUNT + player.getFaction());
    }

    private static void addHallowSystemCompletionButton(List<Button> buttons, Game game, Player player) {
        if (!isHeroHallowing(game, player)) {
            buttons.add(Buttons.blue("deleteButtons", Msg.of("common.doneHallowingUnits.button"), Lang.of(game)));
            return;
        }
        buttons.add(Buttons.red(player.factionButtonChecker() + "valdyrjurHeroFinishHallow", "Done Hallowing Units"));
    }

    private static void addHallowUnitCompletionButton(List<Button> buttons, Game game, Player player) {
        if (!isHeroHallowing(game, player)) {
            buttons.add(Buttons.blue("deleteButtons", Msg.of("common.doneHallowingUnits.button"), Lang.of(game)));
            return;
        }
        buttons.add(
                Buttons.blue(player.factionButtonChecker() + "valdyrjurReturnToHeroHallow", "Done Hallowing Units"));
    }

    private static boolean isHeroHallowing(Game game, Player player) {
        return "true".equals(game.getStoredValue(HERO_HALLOWING + player.getFaction()));
    }

    private static int getHeroHallowedCount(Game game, Player player) {
        return org.apache.commons.lang3.math.NumberUtils.toInt(
                game.getStoredValue(HERO_HALLOWED_COUNT + player.getFaction()));
    }
}
