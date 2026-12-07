package ti4.discord.interactions.commands.relic;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronSalvageRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionUnitHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;
import ti4.service.explore.BlueReverieArtifactService;
import ti4.service.info.RelicInfoService;

class RelicPurge extends GameStateSubcommand {

    public RelicPurge() {
        super(Constants.RELIC_PURGE, "Purge a relic", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.RELIC, "Relic to purge")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Player player = getPlayer();
        String relicId = event.getOption(Constants.RELIC, null, OptionMapping::getAsString);
        if (relicId == null || !player.hasRelic(relicId)) {
            MessageHelper.sendMessageToEventChannel(
                    event, Msg.of("explore.relic.command.notOwnedNamed").with("relic", Arg.raw(relicId)), getGame());
            return;
        }
        boolean discardedSalvage = IronSalvageRelicHandler.isSalvageRelic(relicId);
        boolean discardedArtifact = BlueReverieArtifactService.discardArtifact(getGame(), player, relicId);
        if (!discardedArtifact) {
            player.removeRelic(relicId);
            player.removeExhaustedRelic(relicId);
            BeansRelicHandler.onRelicPurged(getGame(), player, relicId);
        }
        if (!discardedArtifact) {
            OblivionUnitHandler.doOblivionMechCheck(getGame(), player);
        }
        RelicModel relicData = Mapper.getRelic(relicId);
        if (relicData != null) {
            MessageHelper.sendMessageToChannel(
                    getGame().isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                    Msg.of("explore.relic.command.purged")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION))
                            .with("discarded", discardedArtifact || discardedSalvage ? "yes" : "no")
                            .with("relic", Arg.raw(relicData.getName()))
                            .with("text", Arg.raw(relicData.getText())),
                    Lang.forCorrectChannel(player),
                    getGame());
            RelicInfoService.sendRelicInfo(getGame(), player, event);
        } else {
            MessageHelper.sendMessageToChannel(
                    getGame().isFowMode() ? player.getCorrectChannel() : event.getMessageChannel(),
                    Msg.of("explore.relic.command.purgedUnknown"),
                    Lang.forCorrectChannel(player),
                    getGame());
        }
    }
}
