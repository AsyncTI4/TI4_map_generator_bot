package ti4.discord.interactions.commands.relic;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class RelicExhaust extends GameStateSubcommand {

    public RelicExhaust() {
        super(Constants.RELIC_EXHAUST, "Exhaust a Relic", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.RELIC, "Relic to exhaust")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String relicId = event.getOption(Constants.RELIC).getAsString();
        if (player.hasRelic(relicId)) {
            player.addExhaustedRelic(relicId);
            String relicName = Mapper.getRelic(relicId).localizedName(Lang.of(getGame()));
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("explore.relic.command.exhausted")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION_NO_PING))
                            .with("relic", Arg.raw(relicName)),
                    getGame());
        } else {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.relic.command.notOwned"), getGame());
        }
    }
}
