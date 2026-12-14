package ti4.discord.interactions.commands.megagame;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.service.megagame.MegagameFactionRoles;

class MegagameBindRoles extends MegagameGmSubcommand {

    private static final String PREFIX = "prefix";
    private static final String ROLE = "role";
    private static final String DRY_RUN = "dry_run";

    MegagameBindRoles() {
        super("bind_roles", "Ping each faction through its Discord role, e.g. '30K Arborec'", true);
        addOptions(new OptionData(OptionType.STRING, PREFIX, "Role name prefix before the faction, e.g. 30K"));
        addOptions(new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Bind just this faction")
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.ROLE, ROLE, "Role for the chosen faction"));
        addOptions(new OptionData(OptionType.BOOLEAN, DRY_RUN, "Only report what would be bound, change nothing"));
    }

    @Override
    String run(SlashCommandInteractionEvent event, Game game) {
        OptionMapping role = event.getOption(ROLE);
        boolean dryRun = event.getOption(DRY_RUN, false, OptionMapping::getAsBoolean);
        boolean hasFaction = event.getOption(Constants.FACTION_COLOR) != null;
        if (hasFaction != (role != null)) {
            return "Give both `faction` and `role` to bind one faction, or neither to bind them all.";
        }
        if (role != null) {
            Player player = targetPlayer(event, game);
            if (player == null) {
                return "That faction is not in this game.";
            }
            return MegagameFactionRoles.bind(game, player, role.getAsRole(), dryRun);
        }
        OptionMapping prefix = event.getOption(PREFIX);
        if (prefix == null) {
            return "Give a `prefix` (e.g. `30K`) to bind every faction to the role named `<prefix> <faction>`.";
        }
        return MegagameFactionRoles.bindAll(game, prefix.getAsString(), dryRun);
    }
}
