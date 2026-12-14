package ti4.discord.interactions.commands.user;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.message.MessageHelper;
import ti4.service.fow.FogViewService;
import ti4.settings.users.OverviewPlayerArea;
import ti4.settings.users.PlayerAreaLayout;
import ti4.settings.users.PlayerAreaStyle;

class FogView extends GameStateSubcommand {

    private static final String GHOST_HEXES = "ghost_hexes";
    private static final String OVERVIEW_LAYOUT = "overview_layout";
    private static final String HEXES = "hexes";
    private static final String BOXES = "boxes";
    private static final String OVERVIEW_ISLANDS = "overview_islands";
    private static final String OVERVIEW_LABELS = "overview_labels";
    private static final String NAMES = "names";
    private static final String CODES = "codes";
    private static final String PLAYER_AREA = "player_area";
    private static final String OVERVIEW_AREA = "overview_player_area";
    private static final String PLAYER_AREA_LAYOUT = "player_area_layout";

    public FogView() {
        super(
                Constants.FOG_VIEW,
                "Your fog view settings for all your fog games: layout, labels, islands, ghost hexes, colour.",
                true,
                true);
        addOptions(
                new OptionData(OptionType.STRING, Constants.FOG_FILTER, "Colour of the fog tiles")
                        .setAutoComplete(true),
                new OptionData(OptionType.BOOLEAN, GHOST_HEXES, "True to show ghost hexes, false to hide them"),
                new OptionData(OptionType.STRING, OVERVIEW_LAYOUT, "How the Overview packs the map")
                        .addChoice("Hexes", HEXES)
                        .addChoice("Boxes", BOXES),
                islandsOption(),
                new OptionData(OptionType.STRING, OVERVIEW_LABELS, "Segment names or short codes with a legend")
                        .addChoice("Names", NAMES)
                        .addChoice("Codes", CODES),
                areaStyleOption(),
                areaLayoutOption(),
                overviewAreaOption());
    }

    private static OptionData areaLayoutOption() {
        OptionData option = new OptionData(
                OptionType.STRING, PLAYER_AREA_LAYOUT, "Player areas side by side or one full-width area per row");
        for (PlayerAreaLayout layout : PlayerAreaLayout.values()) {
            option.addChoice(layout.label(), layout.name());
        }
        return option;
    }

    private static OptionData areaStyleOption() {
        OptionData option =
                new OptionData(OptionType.STRING, PLAYER_AREA, "How the player areas under your fog map are drawn");
        for (PlayerAreaStyle style : PlayerAreaStyle.values()) {
            option.addChoice(style.label(), style.name());
        }
        return option;
    }

    private static OptionData overviewAreaOption() {
        OptionData option = new OptionData(
                OptionType.STRING,
                OVERVIEW_AREA,
                "Player info added to the Overview: glance row, player areas or stats panel");
        for (OverviewPlayerArea choice : OverviewPlayerArea.values()) {
            option.addChoice(choice.label(), choice.name());
        }
        return option;
    }

    private static OptionData islandsOption() {
        OptionData option = new OptionData(
                OptionType.INTEGER, OVERVIEW_ISLANDS, "How close known systems must be to stay in one island");
        FogViewService.reachChoices().forEach((reach, label) -> option.addChoice(label, reach));
        return option;
    }

    @Override
    public boolean isEphemeral(SlashCommandInteractionEvent event) {
        return true;
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        if (!game.isFowMode()) {
            MessageHelper.replyToMessage(event, "Fog view settings are only available in Fog of War games.");
            return;
        }
        Player player = getPlayer();
        List<String> changes = new ArrayList<>();
        String filterInput = event.getOption(Constants.FOG_FILTER, null, OptionMapping::getAsString);
        if (filterInput != null) {
            String suffix = FogViewService.filterSuffixFor(filterInput);
            if (suffix == null) {
                MessageHelper.replyToMessage(
                        event,
                        "Unknown fog colour `" + filterInput + "`. Pick one of: "
                                + String.join(", ", FogViewService.filterLabels()));
                return;
            }
            player.setFogFilter(suffix);
            changes.add("fog tile colour");
        }
        Boolean ghosts = event.getOption(GHOST_HEXES, null, OptionMapping::getAsBoolean);
        if (ghosts != null) {
            player.setFogGhostHexes(ghosts);
            changes.add("ghost hexes");
        }
        String layout = event.getOption(OVERVIEW_LAYOUT, null, OptionMapping::getAsString);
        if (layout != null) {
            player.setFogOverviewBoxes(BOXES.equals(layout));
            changes.add("overview layout");
        }
        Integer reach = event.getOption(OVERVIEW_ISLANDS, null, OptionMapping::getAsInt);
        if (reach != null) {
            player.setFogOverviewReach(reach);
            changes.add("overview islands");
        }
        String labels = event.getOption(OVERVIEW_LABELS, null, OptionMapping::getAsString);
        if (labels != null) {
            player.setFogOverviewCodes(CODES.equals(labels));
            changes.add("overview labels");
        }
        String areaStyle = event.getOption(PLAYER_AREA, null, OptionMapping::getAsString);
        if (areaStyle != null) {
            player.setFogPlayerAreaStyle(PlayerAreaStyle.parse(areaStyle));
            changes.add("player area style");
        }
        String areaLayout = event.getOption(PLAYER_AREA_LAYOUT, null, OptionMapping::getAsString);
        if (areaLayout != null) {
            player.setFogPlayerAreaLayout(PlayerAreaLayout.parse(areaLayout));
            changes.add("player area layout");
        }
        String overviewArea = event.getOption(OVERVIEW_AREA, null, OptionMapping::getAsString);
        if (overviewArea != null) {
            player.setFogOverviewPlayerArea(OverviewPlayerArea.parse(overviewArea));
            changes.add("overview player area");
        }
        String notice = changes.isEmpty() ? null : "Changed: " + String.join(", ", changes) + ".";
        MessageChannel channel = player.getCorrectChannel();
        FogViewService.post(player, channel, notice);
        MessageHelper.replyToMessage(
                event,
                channel.getId().equals(event.getChannel().getId())
                        ? "Your fog view settings are below."
                        : "Your fog view settings are in " + channel.getAsMention() + ".");
    }
}
