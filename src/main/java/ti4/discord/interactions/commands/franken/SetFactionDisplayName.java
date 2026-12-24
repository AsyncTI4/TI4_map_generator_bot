package ti4.discord.interactions.commands.franken;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;

class SetFactionDisplayName extends GameStateSubcommand {

    public SetFactionDisplayName() {
        super(
                Constants.SET_FACTION_DISPLAY_NAME,
                "Set your faction Display Name (instead of your username)",
                true,
                true);
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.FACTION_DISPLAY_NAME,
                        "Name to use. Enter 'none' to delete currently set name.")
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String displayName = event.getOption(Constants.FACTION_DISPLAY_NAME, null, OptionMapping::getAsString);
        if ("none".equals(displayName)) {
            player.setDisplayName(null);
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("setup.factionDisplayNameRemoved").build(player.getGame()));
            return;
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                Msg.of("setup.setFactionDisplayName.displayNameSetTo")
                        .with("faction", Arg.player(player, PlayerForm.FACTION_EMOJI_OR_COLOR))
                        .with("displayName", displayName)
                        .build(player));
        player.setDisplayName(displayName);
    }
}
