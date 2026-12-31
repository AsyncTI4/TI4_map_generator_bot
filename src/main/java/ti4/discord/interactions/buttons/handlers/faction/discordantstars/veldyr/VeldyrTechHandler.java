package ti4.discord.interactions.buttons.handlers.faction.discordantstars.veldyr;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.explore.beans.BeansExploreHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CombatMessageHelper;
import ti4.helpers.CombatModHelper;
import ti4.helpers.CombatTempModHelper;
import ti4.helpers.Constants;
import ti4.helpers.DiceHelper;
import ti4.helpers.DiceHelper.Die;
import ti4.helpers.Helper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thirtyk.ThirtyKExploreHooks;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.NamedCombatModifierModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.UnitModel;
import ti4.service.combat.CombatRollService;
import ti4.service.combat.CombatRollType;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class VeldyrTechHandler {
    private static final String SELECT = "veldyrSeidrUnit_";

    public static void addCombatButton(List<Button> buttons, Game game, Player player, Player opponent, Tile tile) {
        if (player == null || opponent == null || player == opponent || tile == null || !player.hasTech("dsveldr"))
            return;
        buttons.add(Buttons.gray(
                player.factionButtonChecker() + "veldyrSeidrStart_" + tile.getPosition() + "|" + opponent.getColor(),
                Msg.of("homebrew.seidrProject.use.button"),
                Lang.of(player),
                FactionEmojis.veldyr));
    }

    @ButtonHandler("veldyrSeidrStart_")
    public static void offerUnits(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring("veldyrSeidrStart_".length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        Player opponent = parts.length == 2 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        if (tile == null || opponent == null || !player.hasTech("dsveldr")) return;
        List<Button> buttons = unitButtons(game, player, opponent, tile);
        if (buttons.isEmpty()) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.seidrProject.noUnits").build(game));
            return;
        }
        NewStuffHelper.sendPaginated(
                event.getMessageChannel(),
                selectionMessage(player),
                buttons,
                List.of(Buttons.declineDeleteButtons(Lang.of(player))),
                player.factionButtonChecker() + SELECT + tile.getPosition() + "|" + opponent.getColor() + "|");
    }

    private static String selectionMessage(Player player) {
        return Msg.of("homebrew.seidrProject.chooseUnit")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .build(player);
    }

    private static List<Button> unitButtons(Game game, Player player, Player opponent, Tile tile) {
        List<Button> buttons = new ArrayList<>();
        for (UnitHolder holder : tile.getUnitHolders().values()) {
            for (UnitKey key : holder.getUnitKeysForPlayer(player)) {
                UnitModel unit = player.getPriorityUnitByAsyncID(key.asyncID(), holder);
                if (unit == null
                        || unit.getSpaceCannonDieCount(player) < 1
                        || ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, holder, unit)) continue;
                boolean inSpace = "space".equals(holder.getName());
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + SELECT + tile.getPosition() + "|" + opponent.getColor() + "|"
                                + holder.getName() + "|" + key.asyncID(),
                        Msg.of("homebrew.seidrProject.unit.button")
                                .with("unit", unit.localizedName(Lang.of(player)))
                                .with("where", Arg.spaceOrPlanet(inSpace))
                                .with("planet", inSpace ? "" : Helper.getPlanetRepresentation(holder.getName(), game)),
                        Lang.of(player),
                        unit.getUnitEmoji()));
            }
        }
        return buttons;
    }

    @ButtonHandler(SELECT)
    public static void roll(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(SELECT.length()).split("\\|", 4);
        Tile tile = parts.length > 0 ? game.getTileByPosition(parts[0]) : null;
        Player opponent = parts.length > 1 ? game.getPlayerFromColorOrFaction(parts[1]) : null;
        if (tile != null
                && opponent != null
                && NewStuffHelper.turnPage(
                        event,
                        buttonID,
                        selectionMessage(player),
                        () -> unitButtons(game, player, opponent, tile),
                        List.of(Buttons.declineDeleteButtons(Lang.of(player))),
                        player.factionButtonChecker() + SELECT + tile.getPosition() + "|" + opponent.getColor() + "|"))
            return;
        UnitHolder holder =
                tile == null || parts.length != 4 ? null : tile.getUnitHolders().get(parts[2]);
        UnitKey key = holder == null
                ? null
                : holder.getUnitKeysForPlayer(player).stream()
                        .filter(unitKey -> unitKey.asyncID().equals(parts[3]))
                        .findFirst()
                        .orElse(null);
        UnitModel unit = key == null ? null : player.getPriorityUnitByAsyncID(key.asyncID(), holder);
        if (opponent == null
                || opponent == player
                || unit == null
                || unit.getSpaceCannonDieCount(player) < 1
                || !player.hasTech("dsveldr")
                || ThurvialiUnitHandler.isStructureUnitAbilitySuppressed(player, holder, unit)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("homebrew.seidrProject.unavailable").build(game));
            return;
        }
        rollSpaceCannon(game, player, opponent, tile, holder, unit, event);
        ButtonHelper.deleteMessage(event);
    }

    private static void rollSpaceCannon(
            Game game,
            Player player,
            Player opponent,
            Tile tile,
            UnitHolder holder,
            UnitModel unit,
            ButtonInteractionEvent event) {
        CombatRollType type = CombatRollType.SpaceCannonOffence;
        TileModel tileModel = TileHelper.getTileById(tile.getTileID());
        Map<UnitModel, Integer> units = Map.of(unit, 1);
        Map<UnitModel, Integer> opponents = CombatRollService.getUnitsInCombat(
                tile, tile.getSpaceUnitHolder(), opponent, event, CombatRollType.combatround, game);
        List<NamedCombatModifierModel> modifiers = new ArrayList<>(CombatModHelper.getModifiers(
                player, opponent, units, opponents, tileModel, game, type, holder, Constants.COMBAT_MODIFIERS));
        CombatTempModHelper.ensureValidTempMods(player, tileModel, holder);
        CombatTempModHelper.initializeNewTempMods(player, tileModel, holder);
        CombatTempModHelper.activateQueuedOpponentMods(opponent, tileModel, holder);
        modifiers.addAll(
                CombatTempModHelper.buildCurrentRoundTempNamedModifiers(player, tileModel, holder, false, type));
        modifiers.addAll(
                CombatTempModHelper.buildCurrentRoundTempNamedModifiers(opponent, tileModel, holder, true, type));
        modifiers = new ArrayList<>(new LinkedHashSet<>(modifiers));
        int diceCount = unit.getSpaceCannonDieCount(player);
        int hitsOn = unit.getSpaceCannonHitsOn(player);
        int inherentBonus = BeansExploreHandler.fortificationsUnitAbilityBonus(game, player, unit, holder, type)
                + ThirtyKExploreHooks.spaceCannonRollBonus(game, type, unit, holder);
        List<Die> dice = new ArrayList<>();
        List<Integer> modifiersByDie = new ArrayList<>();
        for (int i = 0; i < diceCount; i++) {
            int bonus = inherentBonus;
            for (NamedCombatModifierModel named : modifiers) {
                if (named.getModifier().getMaxDice() != null
                        && i >= CombatModHelper.getMaxDice(named.getModifier(), player, opponent)) continue;
                bonus += CombatModHelper.getCombinedModifierForUnit(
                        unit, 1, List.of(named), player, opponent, game, List.of(unit), type, tile, holder);
            }
            modifiersByDie.add(bonus);
            dice.addAll(DiceHelper.rollDice(Math.max(1, hitsOn - bonus), 1));
        }
        int hits = DiceHelper.countSuccesses(dice);
        String result =
                Msg.of("homebrew.seidrProject.used")
                                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                                .build(player) + "\n"
                        + CombatMessageHelper.displayUnitRoll(
                                unit, hitsOn, 0, 1, diceCount, 0, dice, hits, "", modifiersByDie, Lang.of(player))
                        + CombatMessageHelper.displayHitResults(hits);
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), result);
        if (hits > 0) {
            MessageChannel channel = game.isFowMode() ? opponent.getCorrectChannel() : event.getMessageChannel();
            if (!BlueReverieTechHelper.offerGravitonLaserSystemAfterSpaceCannon(
                    game, player, opponent, tile, hits, event)) {
                CombatRollService.sendSpaceCannonOffenceHitAssignment(
                        game, player, opponent, tile, hits, channel, event);
            }
        }
    }
}
