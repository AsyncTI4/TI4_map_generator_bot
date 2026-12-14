package ti4.discord.interactions.commands.draft.mantistile;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.draft.MantisMapBuildContext;
import ti4.service.draft.MantisMapBuildService;
import ti4.service.draft.draftables.MantisTileDraftable;

class MantisTileDraftableStartBuilding extends GameStateSubcommand {
    protected MantisTileDraftableStartBuilding() {
        super(Constants.DRAFT_MANTIS_TILE_START_BUILDING, "Send the buttons to build the map", true, false);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        MantisTileDraftable draftable = MantisTileDraftableGroup.getDraftable(getGame());
        if (draftable == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.mantisRequired"), Lang.of(getGame()), getGame()));
            return;
        }

        MantisMapBuildContext mapBuildContext =
                MantisMapBuildContext.from(getGame().getDraftManager(), draftable);
        MantisMapBuildService.initializeMapBuilding(mapBuildContext);
    }
}
