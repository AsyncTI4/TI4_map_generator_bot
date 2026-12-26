package ti4.discord.interactions.commands.special;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.service.game.SeatNoticeService;

class SearchWarrant extends GameStateSubcommand {

    public SearchWarrant() {
        super(Constants.SEARCH_WARRANT, "Search Warrant set on/off.", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Color/Faction getting searched"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        player.flipSearchWarrant();
        SeatNoticeService.notifySearchWarrantFlippedByOther(event, player);
    }
}
