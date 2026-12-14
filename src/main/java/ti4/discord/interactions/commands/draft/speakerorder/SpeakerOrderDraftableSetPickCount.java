package ti4.discord.interactions.commands.draft.speakerorder;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.draftables.SpeakerOrderDraftable;

class SpeakerOrderDraftableSetPickCount extends GameStateSubcommand {

    SpeakerOrderDraftableSetPickCount() {
        super(Constants.DRAFT_SPEAKER_ORDER_SET_PICK_COUNT, "Set the number of pick orders in the draft", true, false);
        addOption(
                OptionType.INTEGER,
                Constants.PICK_COUNT_OPTION,
                "The number of speaker positions to pick (defaults to player count)",
                false,
                true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SpeakerOrderDraftable draftable = SpeakerOrderDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.speakerOrderDraftableSetPickCount.speakerOrderIsnTDraftable"),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }
        OptionMapping optionData = event.getOption(Constants.PICK_COUNT_OPTION);
        int numPicks;
        if (optionData != null) {
            numPicks = optionData.getAsInt();
        } else {
            numPicks = getGame().getDraftManager().getPlayerStates().size();
        }
        draftable.setNumPicks(numPicks);
        MessageHelper.sendMessageToChannel(
                event.getChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("setup.speakerOrderDraftableSetPickCount.setNumberPicksDraft")
                                        .with("draftable", String.valueOf(draftable.getNumPicks())),
                                Lang.of(getGame()),
                                getGame()));
        draftable.validateState(getGame().getDraftManager());
    }
}
