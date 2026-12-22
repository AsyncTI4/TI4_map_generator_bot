package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.MessageTopLevelComponent;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.separator.Separator;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelView;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Item;

@UtilityClass
public class PlayerStatsPanel {

    static final String OPEN_BUTTON = "playerStatsOpen";
    static final String VIEW_PREFIX = "playerStats_";
    static final String SEAT_BUTTON = "playerStatsSeatPick_";
    static final String SEAT_SELECT = "playerStatsSeat_";
    private static final int SEATS_PER_ROW = 5;
    private static final int MAX_SEAT_BUTTONS = 15;
    private static final int SECTIONS_PER_ROW = 3;
    private static final int TEXT_LIMIT = 3800;
    private static final Msg NOT_AVAILABLE = Msg.of("fow.stats.unavailable");

    enum Section {
        MAIN(Msg.of("fow.stats.main.button"), MiscEmojis.tg),
        TECHNOLOGY(Msg.of("fow.stats.tech.button"), TechEmojis.SynergyAll),
        PLANETS(Msg.of("fow.stats.planets.button"), MiscEmojis.ResInf),
        LEADERS_AND_CARDS(Msg.of("fow.stats.leaders.button"), LeaderEmojis.Agent),
        UNITS(Msg.of("fow.stats.units.button"), UnitEmojis.carrier),
        OTHERS(Msg.of("fow.stats.other.button"), ExploreEmojis.Relic);

        private final Msg label;
        private final TI4Emoji emoji;

        Section(Msg label, TI4Emoji emoji) {
            this.label = label;
            this.emoji = emoji;
        }
    }

    record View(String color, Section section) {

        String encode() {
            return section.ordinal() + "_" + color;
        }

        static Optional<View> decode(String encoded) {
            String[] parts = encoded.split("_", 2);
            if (parts.length < 2 || !StringUtils.isNumeric(parts[0])) {
                return Optional.empty();
            }
            int index = Integer.parseInt(parts[0]);
            if (index >= Section.values().length) {
                return Optional.empty();
            }
            return Optional.of(new View(parts[1], Section.values()[index]));
        }
    }

    public static Optional<Button> openButton(Game game) {
        if (game == null || !game.isFowMode()) {
            return Optional.empty();
        }
        return Optional.of(
                Buttons.blue(OPEN_BUTTON, Msg.of("fow.stats.open.button").build(game)));
    }

    @ButtonHandler(value = OPEN_BUTTON, save = false)
    public static void open(ButtonInteractionEvent event, Game game) {
        List<Player> seats = PlayerAreaPanel.visibleSeats(game, event);
        if (seats.isEmpty()) {
            ComponentPanel.tell(event, Msg.of("fow.stats.playersOnly").build(game));
            return;
        }
        View view = new View(seats.getFirst().getColor(), Section.MAIN);
        event.getHook()
                .sendMessageComponents(components(
                        game,
                        seats,
                        seats.getFirst(),
                        view,
                        PlayerAreaPanel.hiddenOwners(game, event, seats.getFirst())))
                .useComponentsV2()
                .setEphemeral(true)
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ButtonHandler(value = VIEW_PREFIX, save = false)
    public static void show(ButtonInteractionEvent event, Game game, String buttonID) {
        View.decode(buttonID.substring(VIEW_PREFIX.length()))
                .ifPresentOrElse(
                        view -> refresh(event, game, view),
                        () -> ComponentPanel.tell(event, NOT_AVAILABLE.build(game)));
    }

    @ButtonHandler(value = SEAT_BUTTON, save = false)
    public static void showSeat(ButtonInteractionEvent event, Game game, String buttonID) {
        View.decode(buttonID.substring(SEAT_BUTTON.length()))
                .ifPresentOrElse(
                        view -> refresh(event, game, view),
                        () -> ComponentPanel.tell(event, NOT_AVAILABLE.build(game)));
    }

    @SelectionHandler(value = SEAT_SELECT, save = false)
    public static void pickSeat(StringSelectInteractionEvent event, Game game, String menuID) {
        if (event.getValues().isEmpty()) return;
        Section section = sectionOf(menuID.substring(SEAT_SELECT.length()));
        refresh(event, game, new View(event.getValues().getFirst(), section == null ? Section.MAIN : section));
    }

    private static void refresh(GenericInteractionCreateEvent event, Game game, View view) {
        List<Player> seats = PlayerAreaPanel.visibleSeats(game, event);
        Optional<Player> seat = seats.stream()
                .filter(candidate -> candidate.getColor().equals(view.color()))
                .findFirst();
        if (seat.isEmpty()) {
            ComponentPanel.tell(event, NOT_AVAILABLE.build(game));
            return;
        }
        ComponentPanel.show(
                event,
                components(game, seats, seat.get(), view, PlayerAreaPanel.hiddenOwners(game, event, seat.get())));
    }

    static List<MessageTopLevelComponent> components(
            Game game, List<Player> seats, Player seat, View view, Predicate<Player> hiddenOwners) {
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, seat, hiddenOwners);
        List<ContainerChildComponent> body = new ArrayList<>(seatControls(seats, seat, view.section()));
        body.add(TextDisplay.of(PlayerAreaText.seatLabel(seat)));
        body.add(Separator.createDivider(Separator.Spacing.SMALL));
        body.add(TextDisplay.of(StringUtils.abbreviate(sectionText(game, seat, facts, view.section()), TEXT_LIMIT)));
        List<ActionRow> controls = sectionRows(seat, view.section());
        return ComponentPanel.compose(
                Msg.of("fow.stats.title").build(game), null, PanelView.of(body, controls), List.of());
    }

    private static List<ContainerChildComponent> seatControls(List<Player> seats, Player shown, Section section) {
        List<ContainerChildComponent> rows = new ArrayList<>();
        if (seats.size() > MAX_SEAT_BUTTONS) {
            rows.add(ActionRow.of(seatMenu(seats, shown, section)));
            return rows;
        }
        for (int start = 0; start < seats.size(); start += SEATS_PER_ROW) {
            List<Button> buttons = seats.subList(start, Math.min(start + SEATS_PER_ROW, seats.size())).stream()
                    .map(seat -> seatButton(seat, seat == shown, section))
                    .toList();
            rows.add(ActionRow.of(buttons));
        }
        return rows;
    }

    private static Button seatButton(Player seat, boolean shown, Section section) {
        String id = SEAT_BUTTON + new View(seat.getColor(), section).encode();
        String label = PlayerAreaText.seatName(seat);
        Button button = shown ? Buttons.green(id, label) : Buttons.gray(id, label);
        Emoji emoji = PlayerAreaText.seatEmoji(seat);
        return emoji == null ? button : button.withEmoji(emoji);
    }

    private static StringSelectMenu seatMenu(List<Player> seats, Player shown, Section section) {
        List<SelectOption> options = seats.stream()
                .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                .map(seat -> {
                    SelectOption option = SelectOption.of(PlayerAreaText.seatName(seat), seat.getColor())
                            .withDefault(seat == shown);
                    Emoji emoji = PlayerAreaText.seatEmoji(seat);
                    return emoji == null ? option : option.withEmoji(emoji);
                })
                .toList();
        return StringSelectMenu.create(SEAT_SELECT + section.name())
                .setPlaceholder(Msg.of("fow.stats.seat").build(shown))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    private static List<ActionRow> sectionRows(Player seat, Section shown) {
        List<Button> buttons = new ArrayList<>();
        for (Section section : Section.values()) {
            String id = VIEW_PREFIX + new View(seat.getColor(), section).encode();
            String label = section.label.build(seat);
            Button button = section == shown ? Buttons.gray(id, label) : Buttons.blue(id, label);
            buttons.add(button.withEmoji(section.emoji.asEmoji()));
        }
        List<ActionRow> rows = new ArrayList<>();
        for (int start = 0; start < buttons.size(); start += SECTIONS_PER_ROW) {
            rows.add(ActionRow.of(buttons.subList(start, Math.min(start + SECTIONS_PER_ROW, buttons.size()))));
        }
        return rows;
    }

    static String sectionText(Game game, Player seat, PlayerAreaFacts facts, Section section) {
        return switch (section) {
            case MAIN -> PlayerAreaText.summary(game, facts.header());
            case TECHNOLOGY -> categoryText(game, facts, Category.TECH);
            case PLANETS -> categoryText(game, facts, Category.PLANETS);
            case LEADERS_AND_CARDS ->
                String.join(
                        "\n\n",
                        categoryText(game, facts, Category.LEADERS),
                        categoryText(game, facts, Category.CARDS),
                        categoryText(game, facts, Category.SECRETS));
            case UNITS -> categoryText(game, facts, Category.UNITS);
            case OTHERS -> othersText(game, seat, facts);
        };
    }

    private static String categoryText(Game game, PlayerAreaFacts facts, Category category) {
        List<Item> items = facts.in(category);
        return PlayerAreaText.list(game, facts, category, items, items);
    }

    private static String othersText(Game game, Player seat, PlayerAreaFacts facts) {
        String abilities = facts.in(Category.ABILITIES).stream().map(Item::name).collect(Collectors.joining(" · "));
        String extras = PlayerAreaText.extras(game, PlayerAreaExtras.of(game, seat, facts.hidesSecrets()));
        return abilities.isEmpty()
                ? extras
                : extras + "\n\n"
                        + Msg.of("fow.stats.abilities")
                                .with("abilities", abilities)
                                .build(game);
    }

    @Nullable
    static Section sectionOf(String name) {
        try {
            return Section.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
