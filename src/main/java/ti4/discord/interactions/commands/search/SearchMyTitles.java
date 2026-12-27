package ti4.discord.interactions.commands.search;

import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;
import ti4.helpers.TitlesHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;

class SearchMyTitles extends Subcommand {

    SearchMyTitles() {
        super(Constants.SEARCH_MY_TITLES, "List all the titles you've acquired");
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player to Show"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        User user = event.getOption(Constants.PLAYER, event.getUser(), OptionMapping::getAsUser);
        SupportedLanguage language = Lang.of(event, null);
        String titles = TitlesHelper.getPlayerTitles(user.getId(), user.getName(), true, language)
                .orElseGet(() -> Msg.of("common.playerTitle.none").build(language));
        MessageHelper.sendMessageToThread(event.getChannel(), user.getName() + "'s Titles List", titles);
    }
}
