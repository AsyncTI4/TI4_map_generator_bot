package ti4.discord.interactions.commands.relic;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.info.RelicInfoService;

class RelicShuffleBack extends GameStateSubcommand {

    public RelicShuffleBack() {
        super(Constants.SHUFFLE_BACK, "Shuffle relic back into deck from player area", true, true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.RELIC, "Relic to shuffle back into deck from player area")
                        .setAutoComplete(true)
                        .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String relicId = event.getOption(Constants.RELIC).getAsString();
        if (IronSalvageRelicHandler.isSalvageRelic(relicId)) {
            if (!player.hasRelic(relicId)) {
                MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.relic.command.notOwned"), getGame());
                return;
            }
            player.removeRelic(relicId);
            player.removeExhaustedRelic(relicId);
            MessageHelper.sendMessageToChannel(
                    getGame().isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                    Msg.of("explore.relic.command.discarded")
                            .with("relic", Arg.raw(Mapper.getRelic(relicId).localizedName(Lang.of(getGame())))),
                    Lang.forCorrectChannel(player),
                    getGame());
            RelicInfoService.sendRelicInfo(getGame(), player, event);
            return;
        }
        if (player.hasRelic(relicId)) {
            player.removeRelic(relicId);
            player.removeExhaustedRelic(relicId);
            boolean success = getGame().shuffleRelicBack(relicId);
            if (success) {
                String relicName = Mapper.getRelic(relicId).localizedName(Lang.of(getGame()));
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Msg.of("explore.relic.command.shuffledBack").with("relic", Arg.raw(relicName)),
                        getGame());
            } else {
                MessageHelper.sendMessageToEventChannel(
                        event, Msg.of("explore.relic.command.couldNotShuffle"), getGame());
            }
        } else {
            MessageHelper.sendMessageToEventChannel(event, Msg.of("explore.relic.command.notOwned"), getGame());
        }
    }
}
