package ti4.discord.interactions.buttons.handlers.game;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.helpers.ButtonHelper;
import ti4.helpers.DisplayType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.map.MapRenderPipeline;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.ShowGameService;
import ti4.service.fow.MapSegmentService;
import ti4.service.map.PlayerAreaPreview;
import ti4.settings.users.RefreshMapStyle;
import ti4.settings.users.UserSettingsManager;

@UtilityClass
class ShowGameButtonHandler {

    private static final String REFRESH = "showGameAgain";
    private static final String SHOW_MAP = "showMap";
    private static final String SHOW_PLAYER_AREAS = "showPlayerAreas";
    private static final String SHOW_FULL_MAP = "showFullMap";
    private static final String PREVIEW_CLASSIC = PlayerAreaPreview.BUTTON_PREFIX + "Classic";
    private static final String PREVIEW_V2 = PlayerAreaPreview.BUTTON_PREFIX + "V2";

    @ButtonHandler(value = REFRESH, save = false)
    public static void simpleShowGame(Game game, ButtonInteractionEvent event, String buttonID) {
        if (!mayRenderHere(game, event)) return;
        String segment = MapSegmentService.segmentFrom(buttonID, REFRESH);
        if (PlayerAreaPreview.isOffered(game, event.getUser().getId())) {
            offerPlayerAreaPreview(event, segment);
            return;
        }
        showRefreshedMap(game, event, segment);
    }

    private static void showRefreshedMap(Game game, ButtonInteractionEvent event, @Nullable String segment) {
        if (refreshMapStyle(event).isSplit()) {
            offerMapParts(game, event, segment);
            return;
        }
        ShowGameService.simpleShowGame(game, event, DisplayType.all, segment);
    }

    private static void offerPlayerAreaPreview(ButtonInteractionEvent event, @Nullable String segment) {
        List<Button> buttons = List.of(
                Buttons.gray(
                        MapSegmentService.withSegment(PREVIEW_CLASSIC, segment),
                        Msg.of("common.showGame.classic.button"),
                        Lang.of(event, null)),
                Buttons.blue(
                        MapSegmentService.withSegment(PREVIEW_V2, segment),
                        Msg.of("common.showGame.previewV2.button"),
                        Lang.of(event, null)));
        MessageHelper.sendMessageToEventChannelWithEphemeralButtons(
                event, Msg.of("common.showGame.whichPlayerAreasDoWant").build(Lang.of(event, null)), buttons);
    }

    @ButtonHandler(value = PREVIEW_CLASSIC, save = false)
    public static void showClassicFromPreview(Game game, ButtonInteractionEvent event, String buttonID) {
        if (!mayRenderHere(game, event)) return;
        showRefreshedMap(game, event, MapSegmentService.segmentFrom(buttonID, PREVIEW_CLASSIC));
    }

    @ButtonHandler(value = PREVIEW_V2, save = false)
    public static void showPlayerAreaPreview(Game game, ButtonInteractionEvent event, String buttonID) {
        if (!mayRenderHere(game, event)) return;
        String userId = event.getUser().getId();
        if (!PlayerAreaPreview.isOffered(game, userId)) return;
        MapRenderPipeline.queueWithPlayerAreaOverride(
                game,
                event,
                MapSegmentService.segmentFrom(buttonID, PREVIEW_V2),
                PlayerAreaPreview.overrideFor(userId),
                fileUpload -> MessageHelper.sendEphemeralFileInResponseToButtonPress(fileUpload, event));
    }

    private static void offerMapParts(Game game, ButtonInteractionEvent event, @Nullable String segment) {
        SupportedLanguage lang = Lang.of(event, game);
        String message = Msg.of("common.showGame.whichPart").build(lang);
        List<Button> buttons = List.of(
                Buttons.gray(
                        MapSegmentService.withSegment(SHOW_MAP, segment),
                        Msg.of("turn.startButtons.showMap.button"),
                        lang),
                Buttons.gray(SHOW_PLAYER_AREAS, Msg.of("common.showGame.playerStats.button"), lang),
                Buttons.gray(
                        MapSegmentService.withSegment(SHOW_FULL_MAP, segment),
                        Msg.of("common.showGame.fullMap.button"),
                        lang));
        if (postsInChannel(event)) {
            MessageHelper.sendMessageToChannelWithButtons(event.getMessageChannel(), message, buttons);
            if (REFRESH.equals(event.getComponentId())) {
                event.getHook().deleteOriginal().queue(Consumers.nop(), BotLogger::catchRestError);
            }
        } else {
            MessageHelper.sendMessageToEventChannelWithEphemeralButtons(event, message, buttons);
        }
    }

    private static boolean mayRenderHere(@Nullable Game game, ButtonInteractionEvent event) {
        if (game == null) {
            MessageHelper.sendEphemeralMessageToEventChannel(
                    event, Msg.of("common.showGame.noGame").build(Lang.of(event, null)));
            return false;
        }
        return ShowGameService.mayShowMap(game, event);
    }

    private static boolean postsInChannel(ButtonInteractionEvent event) {
        return refreshMapStyle(event).postsInChannel();
    }

    private static RefreshMapStyle refreshMapStyle(ButtonInteractionEvent event) {
        return UserSettingsManager.get(event.getUser().getId()).getRefreshMapStyle();
    }

    private static void showMapPart(
            Game game, ButtonInteractionEvent event, DisplayType part, @Nullable String segment) {
        if (!mayRenderHere(game, event)) return;
        boolean inChannel = postsInChannel(event);
        GenericInteractionCreateEvent renderEvent = ShowGameService.renderEventFor(game, event);
        MapRenderPipeline.queue(game, renderEvent, part, segment, fileUpload -> {
            if (!inChannel) {
                MessageHelper.sendEphemeralFileInResponseToButtonPress(fileUpload, event);
                return;
            }
            MessageChannel channel = ShowGameService.privateChannelOrEventChannel(game, event);
            List<Button> mapButtons = new ArrayList<>();
            if (part != DisplayType.stats) {
                mapButtons.addAll(ShowGameService.mapViewButtons(game, event, channel));
            }
            if (mapButtons.isEmpty()) {
                MessageHelper.sendFileUploadToChannel(channel, fileUpload);
            } else {
                ButtonHelper.sendFileWithCorrectButtons(channel, fileUpload, null, mapButtons, game, null);
            }
        });
    }

    @ButtonHandler(value = "showGameEphemeral", save = false)
    public static void simpleEphemeralShowGame(Game game, ButtonInteractionEvent event) {
        ShowGameService.simpleEphemeralShowGame(game, event);
    }

    @ButtonHandler(value = SHOW_MAP, save = false)
    public static void showMap(Game game, ButtonInteractionEvent event, String buttonID) {
        showMapPart(game, event, DisplayType.map, MapSegmentService.segmentFrom(buttonID, SHOW_MAP));
    }

    @ButtonHandler(value = SHOW_PLAYER_AREAS, save = false)
    public static void showPlayArea(Game game, ButtonInteractionEvent event) {
        showMapPart(game, event, DisplayType.stats, null);
    }

    @ButtonHandler(value = SHOW_FULL_MAP, save = false)
    public static void showFullMap(Game game, ButtonInteractionEvent event, String buttonID) {
        showMapPart(game, event, DisplayType.all, MapSegmentService.segmentFrom(buttonID, SHOW_FULL_MAP));
    }
}
