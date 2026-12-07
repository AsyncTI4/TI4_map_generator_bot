package ti4.discord.interactions.commands.explore;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.service.explore.ExploreService;

class ExploreFrontier extends GameStateSubcommand {

    public ExploreFrontier() {
        super(Constants.FRONTIER, "Explore a Frontier token on a Tile", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.TILE_NAME, "Location of the frontier tile")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(
                OptionType.BOOLEAN,
                Constants.FORCE,
                "True to explore even if there is no frontier token in the system"));
        addOptions(new OptionData(OptionType.STRING, Constants.EXPLORE_CARD_ID, "Exploration card ID")
                .setRequired(false)
                .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String tileName = event.getOption(Constants.TILE_NAME).getAsString();
        boolean force = event.getOption(Constants.FORCE, Boolean.FALSE, OptionMapping::getAsBoolean);
        String cardID = event.getOption(Constants.EXPLORE_CARD_ID, null, OptionMapping::getAsString);
        Game game = getGame();

        if (cardID != null && !Mapper.isValidExplore(cardID)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.command.invalidId").with("id", Arg.raw(cardID)), game);
            return;
        }

        if (!force && cardID != null && game.pickExplore(cardID) == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.command.notInDeck").with("id", Arg.raw(cardID)), game);
            return;
        }

        Tile tile = TileHelper.getTile(event, tileName, game);
        if (tile == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.command.invalidTile").with("tile", Arg.raw(tileName)), game);
            return;
        }

        if (cardID != null || force) {
            ExploreService.expFront(event, tile, game, getPlayer(), force, cardID);
        } else {
            ButtonHelper.resolveFullFrontierExplore(game, getPlayer(), tile, event);
        }
    }
}
