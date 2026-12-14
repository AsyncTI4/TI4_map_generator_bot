package ti4.discord.interactions.commands.draft.faction;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.draftables.FactionDraftable;

class FactionDraftableSetKeleresFlavor extends GameStateSubcommand {

    FactionDraftableSetKeleresFlavor() {
        super(Constants.DRAFT_FACTION_SET_KELERES_FLAVOR, "Set the Keleres flavor for the draft", true, false);
        addOption(
                OptionType.STRING,
                Constants.KELERES_FLAVOR_OPTION,
                "One of 'mentak', 'xxcha', or 'argent'",
                true,
                true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        FactionDraftable draftable = FactionDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.factionRequired"), Lang.of(getGame()), getGame()));
            return;
        }
        String flavor = event.getOption(Constants.KELERES_FLAVOR_OPTION).getAsString();
        try {
            draftable.setKeleresFlavor(flavor);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.factionDraftableSetKeleresFlavor.keleresFlavorSet")
                                            .with("flavor", String.valueOf(flavor)),
                                    Lang.of(getGame()),
                                    getGame()));
            draftable.validateState(getGame().getDraftManager());
        } catch (IllegalArgumentException e) {
            MessageHelper.sendMessageToChannel(event.getChannel(), e.getMessage());
        }
    }
}
