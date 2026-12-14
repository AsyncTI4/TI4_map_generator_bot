package ti4.discord.interactions.commands.player;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.MapPositionMapper;

class SetStatsAnchor extends GameStateSubcommand {

    public SetStatsAnchor() {
        super(Constants.SET_STATS_ANCHOR, "Set the location your stats anchor appears on the map", true, true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.TILE_NAME, "Tile name or coordinate to anchor stats block")
                        .setRequired(true)
                        .setAutoComplete(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String tileID = StringUtils.substringBefore(
                event.getOption(Constants.TILE_NAME).getAsString().toLowerCase(), " ");

        if (!MapPositionMapper.isTilePositionValid(getGame(), tileID)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.setStatsAnchor.tileIdNotValid")
                                            .with("tileID", String.valueOf(tileID)),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        Player player = getPlayer();
        player.setPlayerStatsAnchorPosition(tileID);
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.action.setStatsAnchor.anchor").with("tileID", tileID),
                                Lang.of(player.getGame()),
                                player.getGame()));
    }
}
