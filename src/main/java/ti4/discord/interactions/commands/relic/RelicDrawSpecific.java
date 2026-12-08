package ti4.discord.interactions.commands.relic;

import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.RelicHelper;
import ti4.helpers.thundersedge.TeHelperUnits;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.RelicModel;

class RelicDrawSpecific extends GameStateSubcommand {

    RelicDrawSpecific() {
        super(Constants.RELIC_DRAW_SPECIFIC, "Draw a specific relic", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.RELIC, "Relic to exhaust")
                .setAutoComplete(true)
                .setRequired(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player for which you do edit"));
        addOption(OptionType.BOOLEAN, Constants.FORCE, "Force draw the relic (even if it's not in the deck)");
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        String relicID = event.getOption(Constants.RELIC).getAsString();
        boolean forced = event.getOption(Constants.FORCE, Boolean.FALSE, OptionMapping::getAsBoolean);
        List<String> allRelics = game.getAllRelics();
        if (!allRelics.contains(relicID) && !forced) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Msg.of("explore.relic.command.notInDeck").with("relic", Arg.raw(relicID)),
                    getGame());
            return;
        }
        allRelics.remove(relicID);
        Player player = getPlayer();
        player.addRelic(relicID);
        BeansRelicHandler.onRelicGained(game, player, relicID);
        RelicModel relicModel = Mapper.getRelic(relicID);
        String message = player.getFactionEmoji() + " drew _" + relicModel.getName() + "_ from the relic deck";
        if (forced) {
            message +=
                    " (this was a __forced__ draw; this relic might not have been the deck, but was forcefully summoned from the ether)";
        }
        message += ".";
        MessageHelper.sendMessageToChannelWithEmbed(
                event.getMessageChannel(), message, relicModel.getRepresentationEmbed(false, true));
        RelicHelper.resolveRelicEffects(event, game, player, relicID);
        TeHelperUnits.serveIconoclastDeployAbility(game, player);
    }

    @Override
    public boolean isSuspicious(SlashCommandInteractionEvent event) {
        return true;
    }
}
