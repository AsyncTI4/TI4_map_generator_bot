package ti4.discord.interactions.commands.homebrew.lost_legacies;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnBreakthroughHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;

class RelicTradingHub extends GameStateSubcommand {
    RelicTradingHub() {
        super("relic_trading_hub", "Refresh Relic Trading Hub relics", true, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        if (!getPlayer().hasUnlockedBreakthrough("kairnbt")) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.relicTradingHub.doNotRelicTradingHub"),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }
        KairnBreakthroughHandler.refreshRelics(getGame(), getPlayer());
    }
}
