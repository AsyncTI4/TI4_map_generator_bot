package ti4.discord.interactions.commands.tf;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.unit.AddUnitService;

class SetupStartingFleet extends GameStateSubcommand {

    SetupStartingFleet() {
        super(Constants.SETUP_STARTING_FLEET, "Adding starting fleet", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION, "Fleets Faction Name")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.POSITION,
                        "Place where you want to add the fleet. E.g. '305' or '305 Moll Primus (Mentak)'")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Player who is being set up")
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String faction = event.getOption(Constants.FACTION, null, OptionMapping::getAsString);
        if (faction != null) {
            faction = StringUtils.substringBefore(faction.toLowerCase().replace("the ", ""), " ");
        }

        faction = AliasHandler.resolveFaction(faction);
        if (!Mapper.isValidFaction(faction)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setupBotPlayer.factionNotValidValidOptions")
                                            .with("faction", String.valueOf(faction))
                                            .with("factionids", String.valueOf(Mapper.getFactionIDs())),
                                    Lang.of(game),
                                    game));
            return;
        }

        Player player = getPlayer();

        if (!player.isRealPlayer() && !"neutral".equals(player.getFaction())) {
            MessageHelper.sendMessageToEventChannel(event, player.getRepresentation() + " is not a real player.");
            return;
        }

        String positionHS = StringUtils.substringBefore(
                event.getOption(Constants.POSITION, "", OptionMapping::getAsString),
                " "); // Substring to grab "305" from "305 Moll Primus (Mentak)" autocomplete
        Tile tile = game.getTileByPosition(positionHS);
        if (tile != null) {
            String unitList = Mapper.getFaction(faction).getStartingFleet();
            AddUnitService.addUnitsToDefaultLocations(event, tile, game, player.getColor(), unitList);
        } else {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setupStartingFleet.positionNotValidSelectValid")
                                            .with("positionHS", String.valueOf(positionHS)),
                                    Lang.of(game),
                                    game));
        }
    }
}
