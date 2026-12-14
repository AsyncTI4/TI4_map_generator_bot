package ti4.discord.interactions.commands.custom;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

class PoSetDeck extends GameStateSubcommand {

    public PoSetDeck() {
        super(
                Constants.SET_PO_DECK,
                "Create fixed order public objective deck from specific public objectives",
                true,
                true);
        addOptions(new OptionData(OptionType.STRING, Constants.SET_PO_DECK_STAGE1_LIST, "ID list separated by comma"));
        addOptions(new OptionData(OptionType.STRING, Constants.SET_PO_DECK_STAGE2_LIST, "ID list separated by comma"));
        addOptions(new OptionData(
                OptionType.BOOLEAN, Constants.SET_PO_DECK_SHUFFLE, "Shuffle the deck after creation (default: false)"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        String stage1Ids = event.getOption(Constants.SET_PO_DECK_STAGE1_LIST, null, OptionMapping::getAsString);
        String stage2Ids = event.getOption(Constants.SET_PO_DECK_STAGE2_LIST, null, OptionMapping::getAsString);
        boolean shuffle = event.getOption(Constants.SET_PO_DECK_SHUFFLE, Boolean.FALSE, OptionMapping::getAsBoolean);

        List<String> stage1IdList = parseIds(stage1Ids);
        List<String> stage2IdList = parseIds(stage2Ids);

        if (!validateIds(stage1IdList, event) || !validateIds(stage2IdList, event)) {
            return;
        }

        if (!stage1IdList.isEmpty()) {
            if (shuffle) {
                Collections.shuffle(stage1IdList, RandomHelper.current());
            }
            getGame().setPublicObjectives1(stage1IdList);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.firstStage"), Lang.of(getGame()), getGame()));
        }

        if (!stage2IdList.isEmpty()) {
            if (shuffle) {
                Collections.shuffle(stage2IdList, RandomHelper.current());
            }
            getGame().setPublicObjectives2(stage2IdList);
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.secondStage"), Lang.of(getGame()), getGame()));
        }

        if (stage1IdList.isEmpty() && stage2IdList.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.poSetDeck.publicObjectiveStage1Deck")
                                            .with(
                                                    "getGame",
                                                    String.valueOf(getGame().getPublicObjectives1()))
                                            .with(
                                                    "getGame2",
                                                    String.valueOf(getGame().getPublicObjectives2())),
                                    Lang.of(getGame()),
                                    getGame()));
        }
    }

    private static List<String> parseIds(String idList) {
        return idList == null
                ? Collections.emptyList()
                : Arrays.stream(idList.split(",")).map(String::trim).collect(Collectors.toList());
    }

    private static boolean validateIds(List<String> ids, SlashCommandInteractionEvent event) {
        for (String id : ids) {
            if (!Mapper.getPublicObjectives().containsKey(id)) {
                MessageHelper.sendMessageToChannel(
                        event.getChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("status.poSetDeck.invalidPublicObjectiveId")
                                                .with("id", String.valueOf(id)),
                                        Lang.of(event, null),
                                        null));
                return false;
            }
        }
        return true;
    }
}
