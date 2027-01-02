package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kryxos;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.Units;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.message.MessageHelper;
import ti4.service.unit.AddUnitService;

@UtilityClass
public class KryxosUnitHandler {
    private static final String DAMAGE_WARSPAWN_JUGGERNAUT = "kryxosDamageWarspawnJuggernaut_";
    private static final String DECLINE_WARSPAWN_JUGGERNAUT = "kryxosDeclineWarspawnJuggernaut";

    public static void offerWarspawnJuggernautHitButtons(
            GenericInteractionCreateEvent event,
            Game game,
            Player player,
            Tile tile,
            UnitHolder unitHolder,
            List<Integer> hitsByMech) {
        if (event == null
                || game == null
                || player == null
                || tile == null
                || unitHolder == null
                || hitsByMech == null
                || hitsByMech.isEmpty()
                || !player.hasMutation("cmutation_delta")
                || !player.hasAbility("iterative_morphogenesis")
                || !player.ownsUnit("kryxos_mech2")) {
            return;
        }

        UnitKey mechKey = Units.getUnitKey(UnitType.Mech, player.getColorID());
        int undamagedMechs = unitHolder.getUnitCount(mechKey) - unitHolder.getDamagedUnitCount(mechKey);
        if (undamagedMechs <= 0) {
            return;
        }

        List<Button> buttons = new ArrayList<>();
        for (int hits : hitsByMech) {
            if (hits <= 0 || buttons.size() >= undamagedMechs) {
                continue;
            }
            buttons.add(Buttons.red(
                    player.factionButtonChecker()
                            + DAMAGE_WARSPAWN_JUGGERNAUT
                            + tile.getPosition()
                            + "|"
                            + unitHolder.getName()
                            + "|"
                            + hits
                            + "|"
                            + buttons.size(),
                    "Damage Colossus II: Place " + hits + " Infantry"));
        }
        if (buttons.isEmpty()) {
            return;
        }

        buttons.add(Buttons.red(player.factionButtonChecker() + DECLINE_WARSPAWN_JUGGERNAUT, "Decline Colossus II"));
        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                player.getRepresentation()
                        + ", each Colossus II with C-Mutation: Type δ that rolled at least one hit may SUSTAIN DAMAGE to place infantry "
                        + "with it equal to the hits it rolled.",
                buttons);
    }

    @ButtonHandler(DAMAGE_WARSPAWN_JUGGERNAUT)
    public static void resolveWarspawnJuggernautDamage(
            ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        if (event == null) {
            return;
        }
        if (game == null
                || player == null
                || !player.hasMutation("cmutation_delta")
                || !player.hasAbility("iterative_morphogenesis")
                || !player.ownsUnit("kryxos_mech2")) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String[] parts = buttonID.substring(DAMAGE_WARSPAWN_JUGGERNAUT.length()).split("\\|", 4);
        if (parts.length != 4) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        Tile tile = game.getTileByPosition(parts[0]);
        UnitHolder unitHolder = tile == null ? null : tile.getUnitHolders().get(parts[1]);
        int hits;
        try {
            hits = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        UnitKey mechKey = Units.getUnitKey(UnitType.Mech, player.getColorID());
        if (hits <= 0
                || unitHolder == null
                || unitHolder.getUnitCount(mechKey) <= unitHolder.getDamagedUnitCount(mechKey)) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
            return;
        }

        unitHolder.addDamagedUnit(mechKey, 1);
        String location = unitHolder.getName();
        int infantryCount = hits;
        String infantry = infantryCount + " inf" + (Constants.SPACE.equals(location) ? "" : " " + location);
        AddUnitService.addUnits(event, tile, game, player.getColor(), infantry);
        boolean hasAnotherWarspawnButton = event.getMessage().getComponentTree().findAll(Button.class).stream()
                .anyMatch(button -> button.getCustomId() != null
                        && button.getCustomId().contains(DAMAGE_WARSPAWN_JUGGERNAUT)
                        && button.getUniqueId() != event.getButton().getUniqueId());
        if (hasAnotherWarspawnButton) {
            ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
        } else {
            ButtonHelper.deleteMessage(event);
        }

        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                player.getRepresentationNoPing() + " damaged a Colossus II (Kryxos mech) and placed "
                        + infantryCount
                        + " infantry with it on " + Helper.getUnitHolderRepresentation(tile, location, game, player)
                        + ".");
    }

    @ButtonHandler(DECLINE_WARSPAWN_JUGGERNAUT)
    public static void declineWarspawnJuggernautDamage(ButtonInteractionEvent event, Player player) {
        if (event == null) {
            return;
        }
        ButtonHelper.deleteMessage(event);
    }
}
