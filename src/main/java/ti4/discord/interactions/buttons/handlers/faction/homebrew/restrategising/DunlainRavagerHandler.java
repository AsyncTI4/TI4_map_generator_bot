package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.SabotageButtonIds;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperCommanders;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.UnitEmojis;
import ti4.service.unit.DestroyUnitService;
import ti4.service.unit.ParsedUnit;

@UtilityClass
public class DunlainRavagerHandler {
    private static final String SELECT = "dunlainRavagerSelect_";
    public static final String CANCEL_METHOD = "dunlainRavager|";

    public static void offer(Game game, Player cardPlayer, String cardId, String cardName) {
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (combat == null || !combat.factions().contains(cardPlayer.getFaction())) return;
        String position = combat.tilePosition() == null ? game.getActiveSystem() : combat.tilePosition();
        Tile tile = position == null ? null : game.getTileByPosition(position);
        if (tile == null) return;
        for (Player owner : game.getRealPlayersExcludingThis(cardPlayer)) {
            if (!combat.factions().contains(owner.getFaction()) || !hasRavager(owner)) continue;
            UnitHolder space = tile.getSpaceUnitHolder();
            UnitKey key = Units.getUnitKey(UnitType.Dreadnought, owner.getColorID());
            int count = space.getUnitCount(key);
            if (count == 0) continue;
            int damaged = space.getDamagedUnitCount(key);
            String countText = count + " Dunlain Ravager" + (count == 1 ? "" : "s")
                    + (owner.hasUnit("letnev_dreadnought2") ? " (" + damaged + " damaged)" : "");
            String id = owner.factionButtonChecker() + SELECT + position + "|" + cardId + "|" + cardPlayer.getColor();
            MessageHelper.sendMessageToChannelWithButtons(
                    owner.getCorrectChannel(),
                    owner.getRepresentation() + ", you have " + countText + " in "
                            + tile.getRepresentationForButtons(game, owner) + ". You may cancel _" + cardName
                            + "_ using a Dunlain Ravager.",
                    List.of(
                            Buttons.gray(id, "Use Dunlain Ravager", UnitEmojis.dreadnought),
                            Buttons.DECLINE_DELETE_BUTTONS));
        }
    }

    private static boolean hasRavager(Player player) {
        return player.hasUnit("letnev_dreadnought") || player.hasUnit("letnev_dreadnought2");
    }

    @ButtonHandler(SELECT)
    public static void chooseRavager(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] parts = buttonID.substring(SELECT.length()).split("\\|", 3);
        Tile tile = parts.length == 3 ? game.getTileByPosition(parts[0]) : null;
        Player opponent = parts.length == 3 ? game.getPlayerFromColorOrFaction(parts[2]) : null;
        if (!isEligible(game, player, opponent, tile)) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, "A Dunlain Ravager is no longer available for this combat.");
            return;
        }
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitKey key = Units.getUnitKey(UnitType.Dreadnought, player.getColorID());
        int damaged = space.getDamagedUnitCount(key);
        int fresh = space.getUnitCount(key) - damaged;
        List<Button> buttons = new ArrayList<>();
        if (fresh > 0) {
            buttons.add(cancelButton(player, parts, "destroyFresh", "Destroy Undamaged Ravager"));
            if (player.hasUnit("letnev_dreadnought2")) {
                buttons.add(cancelButton(player, parts, "sustain", "Sustain Damage With Ravager"));
            }
        }
        if (damaged > 0) buttons.add(cancelButton(player, parts, "destroyDamaged", "Destroy Damaged Ravager"));
        buttons.add(Buttons.DECLINE_DELETE_BUTTONS);
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(), player.getRepresentation() + ", choose a Dunlain Ravager to use.", buttons);
        ButtonHelper.deleteMessage(event);
    }

    private static Button cancelButton(Player player, String[] parts, String choice, String label) {
        return Buttons.gray(
                player.factionButtonChecker()
                        + SabotageButtonIds.format(CANCEL_METHOD + parts[0] + "|" + choice, parts[1], parts[2]),
                label,
                UnitEmojis.dreadnought);
    }

    private static boolean isEligible(Game game, Player player, Player opponent, Tile tile) {
        StartCombatService.CurrentCombat combat = StartCombatService.getCurrentCombat(game);
        if (combat == null
                || opponent == null
                || tile == null
                || !hasRavager(player)
                || !combat.factions().contains(player.getFaction())
                || !combat.factions().contains(opponent.getFaction())) return false;
        String position = combat.tilePosition() == null ? game.getActiveSystem() : combat.tilePosition();
        return tile.getPosition().equals(position)
                && tile.getSpaceUnitHolder().getUnitCount(UnitType.Dreadnought, player) > 0;
    }

    public static boolean payCost(
            Game game, Player player, Player opponent, ButtonInteractionEvent event, String method) {
        String[] parts = method.substring(CANCEL_METHOD.length()).split("\\|", 2);
        Tile tile = parts.length == 2 ? game.getTileByPosition(parts[0]) : null;
        if (!isEligible(game, player, opponent, tile)) return false;
        UnitHolder space = tile.getSpaceUnitHolder();
        UnitKey key = Units.getUnitKey(UnitType.Dreadnought, player.getColorID());
        int damaged = space.getDamagedUnitCount(key);
        int fresh = space.getUnitCount(key) - damaged;
        if ("sustain".equals(parts[1])) {
            if (!player.hasUnit("letnev_dreadnought2") || fresh < 1 || space.addDamagedUnit(key, 1) < 1) return false;
            ButtonHelperCommanders.resolveLetnevCommanderCheck(player, game, event);
        } else if ("destroyFresh".equals(parts[1]) || "destroyDamaged".equals(parts[1])) {
            boolean destroyDamaged = "destroyDamaged".equals(parts[1]);
            if (destroyDamaged ? damaged < 1 : fresh < 1) return false;
            DestroyUnitService.destroyUnit(
                    event, tile, game, new ParsedUnit(key, 1, space.getName()), true, destroyDamaged);
        } else {
            return false;
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ("sustain".equals(parts[1]) ? " used SUSTAIN DAMAGE on" : " destroyed")
                        + " 1 Dunlain Ravager in " + tile.getRepresentationForButtons(game, player) + ".");
        return true;
    }
}
