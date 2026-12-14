package ti4.discord.interactions.commands.franken;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.draft.BagDraft;
import ti4.draft.DraftBag;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.MapTemplateModel;
import ti4.model.Mapper;
import ti4.service.draft.MantisMapBuildContext;
import ti4.service.draft.MantisMapBuildService;
import ti4.service.draft.PartialMapService;
import ti4.service.franken.FrankenMapBuildContextHelper;

class BuildMap extends GameStateSubcommand {

    public BuildMap() {
        super(Constants.FRANKEN_BUILD_MAP, "Send buttons to build map from drafted tiles", true, false);
        addOption(OptionType.INTEGER, "mulligans", "Number of mulligans allowed (default: 1)", false);
    }

    public void execute(SlashCommandInteractionEvent event) {

        Game game = getGame();

        // Set a default template if none is set
        String mapTemplateId = game.getMapTemplateID();
        MapTemplateModel mapTemplate = mapTemplateId != null ? Mapper.getMapTemplate(mapTemplateId) : null;
        if (mapTemplate == null) {
            MapTemplateModel defaultTemplate = Mapper.getDefaultMapTemplateForPlayerCount(
                    game.getRealPlayers().size());
            if (defaultTemplate == null) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.buildMap.noMapTemplateSetAnd")
                                                .with(
                                                        "game",
                                                        String.valueOf(game.getRealPlayers()
                                                                .size())),
                                        Lang.of(game),
                                        game));
                return;
            }
            game.setMapTemplateID(defaultTemplate.getID());
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.buildMap.noMapTemplateWasSet")
                                            .with("defaultTemplate", String.valueOf(defaultTemplate.getAlias())),
                                    Lang.of(game),
                                    game));
            return;
        }

        // Put draft tiles onto the board for rendering purposes
        PartialMapService.placeFromTemplate(mapTemplate, game);

        BagDraft draft = game.getActiveBagDraft();
        if (draft == null) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.draftMissing"), Lang.of(game), game));
            return;
        }

        // Check that the draft is complete
        if (!draft.isDraftStageComplete()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("common.game.draftIncomplete"), Lang.of(game), game));
            return;
        }
        // Check that all players have an expected number of tiles
        // Check that all players have a speaker order
        int expectedBlueTiles = draft.getItemLimitForCategory(DraftCategory.BLUETILE);
        int expectedRedTiles = draft.getItemLimitForCategory(DraftCategory.REDTILE);
        int expectedDraftOrders = draft.getItemLimitForCategory(DraftCategory.DRAFTORDER);
        for (Player player : game.getRealPlayers()) {
            DraftBag draftHand = player.getDraftHand();
            if (draftHand == null) {
                continue;
            }
            int playerBlueTiles = draftHand.getCategoryCount(DraftCategory.BLUETILE);
            if (playerBlueTiles != expectedBlueTiles) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        "Player " + player.getUserName() + " has " + playerBlueTiles + " blue tiles, but "
                                + expectedBlueTiles + " are expected.");
                return;
            }
            int playerRedTiles = draftHand.getCategoryCount(DraftCategory.REDTILE);
            if (playerRedTiles != expectedRedTiles) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        "Player " + player.getUserName() + " has " + playerRedTiles + " red tiles, but "
                                + expectedRedTiles + " are expected.");
                return;
            }
            int playerDraftOrders = draftHand.getCategoryCount(DraftCategory.DRAFTORDER);
            if (playerDraftOrders != expectedDraftOrders) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        "Player " + player.getUserName() + " has " + playerDraftOrders + " draft orders, but "
                                + expectedDraftOrders + " are expected.");
                return;
            }
        }

        // Store mulligan limit
        int mulligansAllowed = event.getOption("mulligans", 1, OptionMapping::getAsInt);
        game.setStoredValue("frankenMapBuildMulliganLimit", Integer.toString(Math.max(0, mulligansAllowed)));

        // Send the buttons
        MantisMapBuildContext mapBuildContext = FrankenMapBuildContextHelper.createContext(game);
        MantisMapBuildService.initializeMapBuilding(mapBuildContext);
    }
}
