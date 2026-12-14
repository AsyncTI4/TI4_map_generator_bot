package ti4.image.map;

import javax.annotation.Nullable;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.helpers.DisplayType;

record MapRenderRequest(
        Game game,
        @Nullable DisplayType displayType,
        @Nullable GenericInteractionCreateEvent event,
        @Nullable String segment,
        @Nullable MapFocus focus,
        @Nullable PlayerAreaOverride areaOverride) {

    MapRenderRequest(
            Game game,
            @Nullable DisplayType displayType,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable String segment,
            @Nullable MapFocus focus) {
        this(game, displayType, event, segment, focus, null);
    }

    MapRenderRequest(
            Game game,
            @Nullable DisplayType displayType,
            @Nullable GenericInteractionCreateEvent event,
            @Nullable String segment) {
        this(game, displayType, event, segment, null, null);
    }
}
