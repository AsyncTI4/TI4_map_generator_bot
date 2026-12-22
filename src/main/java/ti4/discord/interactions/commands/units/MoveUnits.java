package ti4.discord.interactions.commands.units;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.discord.interactions.commands.CommandHelper;
import ti4.discord.interactions.commands.GameStateCommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.service.combat.StartCombatService;
import ti4.service.tactical.TacticalActionService;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;

public class MoveUnits extends GameStateCommand {

    public MoveUnits() {
        super(true, true);
    }

    @Override
    public String getName() {
        return Constants.MOVE_UNITS;
    }

    @Override
    public String getDescription() {
        return "Move units from one system to another system";
    }

    @Override
    public List<OptionData> getOptions() {
        List<OptionData> data = new ArrayList<>();
        data.add(new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile to move units from", true, true));
        data.add(new OptionData(
                OptionType.STRING,
                Constants.UNIT_NAMES,
                "Comma separated list of '{count} unit {planet}' Eg. 2 infantry primor, carrier, 2 fighter, mech pri",
                true));
        data.add(new OptionData(OptionType.STRING, Constants.TILE_NAME_TO, "System/Tile to move units to", true, true));
        data.add(new OptionData(
                OptionType.STRING,
                Constants.UNIT_NAMES_TO,
                "Comma separated list of '{count} unit {planet}' Eg. 2 infantry primor, carrier, 2 fighter, mech pri",
                true));
        data.add(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for unit", false, true));
        data.add(new OptionData(
                OptionType.STRING,
                Constants.CC_USE,
                "\"t\"/\"tactic\" to add a token from tactic pool, \"r\"/\"retreat\" to add a token from reinforcements",
                false,
                true));
        data.add(new OptionData(
                OptionType.BOOLEAN, Constants.PRIORITIZE_DAMAGED, "Prioritize moving damaged units. Default false."));
        data.add(
                new OptionData(
                        OptionType.BOOLEAN,
                        Constants.COEXIST,
                        "\"True\" to coexist; \"False\" (default) to not, and to start a combat etc. if another player is present"));
        data.add(new OptionData(
                OptionType.BOOLEAN, Constants.NO_MAPGEN, "'True' to not generate a map update with this command"));
        return data;
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();

        Tile tileFrom = CommandHelper.getTile(event, game);
        if (tileFrom == null) {
            BotLogger.warning(new LogOrigin(event), "Could not find the system you're moving from.");
            return;
        }

        Tile tileTo = CommandHelper.getTile(
                event, game, event.getOption(Constants.TILE_NAME_TO).getAsString());
        if (tileTo == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("command.couldNotFindSystemYoure").build(game));
            return;
        }

        String color = getPlayer().getColor();
        boolean prioritizeDamaged =
                event.getOption(Constants.PRIORITIZE_DAMAGED, Boolean.FALSE, OptionMapping::getAsBoolean);
        boolean coexist = event.getOption(Constants.COEXIST, Boolean.FALSE, OptionMapping::getAsBoolean);
        String fromUnitList = event.getOption(Constants.UNIT_NAMES).getAsString();
        List<RemovedUnit> removed =
                RemoveUnitService.removeUnits(event, tileFrom, game, color, fromUnitList, prioritizeDamaged);
        String toUnitList = event.getOption(Constants.UNIT_NAMES_TO).getAsString();
        UnitHolder space = tileTo.getUnitHolders().get("space");
        boolean doesTileHaveFloatingGF = false;
        if (space != null && getPlayer().getColor() != null) {
            doesTileHaveFloatingGF = space.getUnitCount(UnitType.Mech, getPlayer()) > 0
                    || space.getUnitCount(UnitType.Infantry, getPlayer()) > 0;
        }
        AddUnitService.addUnits(event, tileTo, game, color, toUnitList, removed);
        if (space != null
                && getPlayer().getColor() != null
                && !doesTileHaveFloatingGF
                && ButtonHelper.getOtherPlayersWithShipsInTheSystem(getPlayer(), game, tileTo)
                        .isEmpty()) {
            doesTileHaveFloatingGF = space.getUnitCount(UnitType.Mech, getPlayer()) > 0
                    || space.getUnitCount(UnitType.Infantry, getPlayer()) > 0;
            if (doesTileHaveFloatingGF) {
                List<Button> buttons = TacticalActionService.getLandingUnitsButtons(game, getPlayer(), tileTo);
                Button concludeMove = Buttons.red(
                        getPlayer().factionButtonChecker() + "deleteButtons",
                        Msg.of("tactical.landing.doneLanding.button").build(getPlayer()));
                buttons.add(concludeMove);
                MessageHelper.sendMessageToChannelWithButtons(
                        event.getChannel(),
                        Msg.of("tactical.landing.optional")
                                .with("player", getPlayer().getRepresentation())
                                .build(getPlayer()),
                        buttons);
            }
        }
        if (!coexist || TwilightsFallMonumentsButtonHandler.preventsCoexistence(game, tileTo)) {
            StartCombatService.combatCheck(game, event, tileTo);
        }
        UnitCommandHelper.handleCcUseOption(event, tileTo, color, game);
        UnitCommandHelper.handleGenerateMapOption(event, game);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
