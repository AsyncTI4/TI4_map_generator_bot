package ti4.discord.interactions.commands.homebrew.omega_phase;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.helpers.omega_phase.PriorityTrackHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class AssignPlayerPriority extends GameStateSubcommand {
    public AssignPlayerPriority() {
        super(
                Constants.ASSIGN_PLAYER_PRIORITY,
                "Assign a player's position on the Priority Track (use -1 to remove player from track)",
                true,
                true);
        addOptions(new OptionData(
                        OptionType.INTEGER,
                        Constants.PRIORITY_POSITION,
                        "Position on priority track (uses lowest available position if not set)"))
                .addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player for which you set stats"))
                .addOptions(new OptionData(
                                OptionType.STRING, Constants.FACTION_COLOR, "Set stats for another Faction or Color")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        var game = getGame();
        var player = getPlayer();
        var positionOption = event.getOption(Constants.PRIORITY_POSITION);
        Integer specificAssignment = null;
        if (positionOption != null) {
            specificAssignment = positionOption.getAsInt();
            var maxPosition = game.getPlayers().size();
            if (specificAssignment < -1 || specificAssignment > maxPosition) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("common.assignPlayerPriority.priorityPositionMustBeBetween")
                                                .with("maxPosition", String.valueOf(maxPosition)),
                                        Lang.of(getGame()),
                                        getGame()));
                return;
            }
        }

        PriorityTrackHelper.AssignPlayerToPriority(game, player, specificAssignment);
    }
}
