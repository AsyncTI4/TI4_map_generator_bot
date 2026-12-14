package ti4.discord.interactions.commands.draft.slice;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.utils.FileUpload;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.draftables.SliceDraftable;
import ti4.service.milty.MiltyDraftSlice;
import ti4.service.milty.MiltyDraftTile;

class SliceDraftableAddSlice extends GameStateSubcommand {

    SliceDraftableAddSlice() {
        super(Constants.DRAFT_SLICE_ADD_SLICE, "Add a new slice with the specified tiles", true, false);
        addOption(OptionType.STRING, Constants.DRAFT_NEW_SLICE_OPTION, "The name of the new slice to add", true);
        addOption(
                OptionType.STRING, Constants.DRAFT_TILE_1_OPTION, "The ID of the first tile in the slice", true, true);
        addOption(
                OptionType.STRING,
                Constants.DRAFT_TILE_2_OPTION,
                "The ID of the second tile in the slice",
                false,
                true);
        addOption(
                OptionType.STRING, Constants.DRAFT_TILE_3_OPTION, "The ID of the third tile in the slice", false, true);
        addOption(
                OptionType.STRING,
                Constants.DRAFT_TILE_4_OPTION,
                "The ID of the fourth tile in the slice",
                false,
                true);
        addOption(
                OptionType.STRING, Constants.DRAFT_TILE_5_OPTION, "The ID of the fifth tile in the slice", false, true);
        addOption(
                OptionType.STRING, Constants.DRAFT_TILE_6_OPTION, "The ID of the sixth tile in the slice", false, true);
        addOption(
                OptionType.STRING,
                Constants.DRAFT_TILE_7_OPTION,
                "The ID of the seventh tile in the slice",
                false,
                true);
        addOption(
                OptionType.STRING,
                Constants.DRAFT_TILE_8_OPTION,
                "The ID of the eighth tile in the slice",
                false,
                true);
        addOption(
                OptionType.STRING, Constants.DRAFT_TILE_9_OPTION, "The ID of the ninth tile in the slice", false, true);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SliceDraftable draftable = SliceDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.sliceRequired"), Lang.of(getGame()), getGame()));
            return;
        }

        String sliceName = event.getOption(Constants.DRAFT_NEW_SLICE_OPTION).getAsString();
        MiltyDraftSlice slice = draftable.getSliceByName(sliceName);
        if (slice != null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.sliceDraftableAddSlice.sliceNameAlreadyExists")
                                            .with("sliceName", String.valueOf(sliceName)),
                                    Lang.of(getGame()),
                                    getGame()));
            return;
        }

        List<MiltyDraftTile> sliceTiles = new ArrayList<>();
        List<String> options = List.of(
                Constants.DRAFT_TILE_1_OPTION,
                Constants.DRAFT_TILE_2_OPTION,
                Constants.DRAFT_TILE_3_OPTION,
                Constants.DRAFT_TILE_4_OPTION,
                Constants.DRAFT_TILE_5_OPTION,
                Constants.DRAFT_TILE_6_OPTION,
                Constants.DRAFT_TILE_7_OPTION,
                Constants.DRAFT_TILE_8_OPTION,
                Constants.DRAFT_TILE_9_OPTION);
        for (String optionName : options) {
            if (event.getOption(optionName) != null) {
                MiltyDraftTile tile = SliceDraftableGroup.getTileFromOption(event, optionName);
                if (tile != null) {
                    sliceTiles.add(tile);
                } else {
                    MessageHelper.sendMessageToChannel(
                            event.getChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("setup.sliceDraftableAddSlice.couldNotFindTileId")
                                                    .with(
                                                            "event",
                                                            String.valueOf(event.getOption(optionName)
                                                                    .getAsString())),
                                            Lang.of(getGame()),
                                            getGame()));
                    return;
                }
            } else {
                break;
            }
        }

        String sliceTemplateError = SliceDraftableGroup.sliceWorksForTemplate(getGame(), sliceTiles);
        if (sliceTemplateError != null) {
            MessageHelper.sendMessageToChannel(event.getChannel(), sliceTemplateError);
            return;
        }

        slice = new MiltyDraftSlice();
        slice.setName(sliceName);
        slice.setTiles(sliceTiles);
        draftable.getSlices().add(slice);
        draftable.validateState(getGame().getDraftManager());
        FileUpload summaryImage =
                draftable.generateSummaryImage(getGame().getDraftManager(), "slice_update", List.of(slice.getName()));
        if (summaryImage != null) {
            MessageHelper.sendMessageWithFile(
                    event.getChannel(), summaryImage, "Added slice '" + sliceName + "'.", false, false);
        } else {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.sliceDraftableAddSlice.addedSlice")
                                            .with("sliceName", String.valueOf(sliceName)),
                                    Lang.of(getGame()),
                                    getGame()));
        }
    }
}
