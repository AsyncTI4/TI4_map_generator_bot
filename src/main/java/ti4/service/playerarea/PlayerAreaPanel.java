package ti4.service.playerarea;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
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
import net.dv8tion.jda.api.entities.MessageEmbed;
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
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.leak.EnglishLeakCounter;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelView;
import ti4.service.fow.MapSegmentService;
import ti4.service.playerarea.PlayerAreaFacts.Category;
import ti4.service.playerarea.PlayerAreaFacts.Item;

@UtilityClass
public class PlayerAreaPanel {

    static final String OPEN_BUTTON = "playerAreaOpen";
    static final String TAB_PREFIX = "playerAreaTab_";
    static final String PAGE_PREFIX = "playerAreaPage_";
    static final String SEAT_SELECT = "playerAreaSeat";
    static final String INFO_PREFIX = "playerAreaInfo_";
    static final int PAGE_CHARACTERS = 2200;
    private static final int TABS_PER_ROW = 4;
    private static final Msg NOT_AVAILABLE = Msg.of("fow.area.unavailable");

    record View(String color, Category category, int page) {

        String encode() {
            return category.name() + "_" + page + "_" + color;
        }

        static Optional<View> decode(String encoded) {
            String[] parts = encoded.split("_", 3);
            if (parts.length < 3 || !StringUtils.isNumeric(parts[1])) {
                return Optional.empty();
            }
            try {
                return Optional.of(new View(parts[2], Category.valueOf(parts[0]), Integer.parseInt(parts[1])));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }
    }

    public static Optional<Button> openButton(Game game) {
        if (game == null || !game.isFowMode()) {
            return Optional.empty();
        }
        return Optional.of(
                Buttons.blue(OPEN_BUTTON, Msg.of("fow.area.open.button").build(game)));
    }

    @ButtonHandler(value = OPEN_BUTTON, save = false)
    public static void open(ButtonInteractionEvent event, Game game) {
        List<Player> seats = visibleSeats(game, event);
        if (seats.isEmpty()) {
            ComponentPanel.tell(event, Msg.of("fow.area.playersOnly").build(game));
            return;
        }
        View view = new View(seats.getFirst().getColor(), Category.TECH, 0);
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

    @ButtonHandler(value = TAB_PREFIX, save = false)
    public static void showTab(ButtonInteractionEvent event, Game game, String buttonID) {
        View.decode(buttonID.substring(TAB_PREFIX.length()))
                .ifPresentOrElse(
                        view -> refresh(event, game, view),
                        () -> ComponentPanel.tell(event, NOT_AVAILABLE.build(game)));
    }

    @ButtonHandler(value = PAGE_PREFIX, save = false)
    public static void showPage(ButtonInteractionEvent event, Game game, String buttonID) {
        View.decode(buttonID.substring(PAGE_PREFIX.length()))
                .ifPresentOrElse(
                        view -> refresh(event, game, view),
                        () -> ComponentPanel.tell(event, NOT_AVAILABLE.build(game)));
    }

    @SelectionHandler(value = SEAT_SELECT, save = false)
    public static void pickSeat(StringSelectInteractionEvent event, Game game) {
        if (event.getValues().isEmpty()) return;
        refresh(event, game, new View(event.getValues().getFirst(), Category.TECH, 0));
    }

    @SelectionHandler(value = INFO_PREFIX, save = false)
    public static void showInfo(StringSelectInteractionEvent event, Game game, String menuID) {
        Optional<View> view = View.decode(menuID.substring(INFO_PREFIX.length()));
        Optional<Player> seat = view.flatMap(shown -> seatOf(visibleSeats(game, event), shown.color()));
        if (seat.isEmpty() || event.getValues().isEmpty()) {
            ComponentPanel.tell(event, NOT_AVAILABLE.build(game));
            return;
        }
        String picked = event.getValues().getFirst();
        List<MessageEmbed> embeds =
                PlayerAreaFacts.of(game, seat.get(), hiddenOwners(game, event, seat.get()))
                        .in(view.get().category())
                        .stream()
                        .filter(item -> optionValue(item).equals(picked))
                        .findFirst()
                        .map(item -> PlayerAreaText.embeds(
                                game, seat.get(), viewer(game, event), item, Lang.of(event, game)))
                        .orElse(List.of());
        if (embeds.isEmpty()) {
            ComponentPanel.tell(event, Msg.of("fow.area.missing").build(game));
            return;
        }
        EnglishLeakCounter.checkEmbeds(event.getChannel(), embeds);
        for (List<MessageEmbed> part : MessageHelper.getPartitionedEmbedLists(embeds)) {
            event.getHook()
                    .sendMessageEmbeds(part)
                    .setEphemeral(true)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void refresh(GenericInteractionCreateEvent event, Game game, View view) {
        List<Player> seats = visibleSeats(game, event);
        Optional<Player> seat = seatOf(seats, view.color());
        if (seat.isEmpty()) {
            ComponentPanel.tell(event, NOT_AVAILABLE.build(game));
            return;
        }
        ComponentPanel.show(
                event,
                components(game, seats, seat.get(), view, PlayerAreaPanel.hiddenOwners(game, event, seat.get())));
    }

    static List<Player> visibleSeats(Game game, GenericInteractionCreateEvent event) {
        Player viewer = game.getPlayer(MapSegmentService.viewerId(game, event));
        return PlayerAreaFacts.seatsVisibleTo(game, viewer, FoWHelper.canSeeWholeMap(game, event));
    }

    @Nullable
    private static Player viewer(Game game, GenericInteractionCreateEvent event) {
        return game.getPlayer(MapSegmentService.viewerId(game, event));
    }

    static Predicate<Player> hiddenOwners(Game game, GenericInteractionCreateEvent event, Player seat) {
        Player viewer = viewer(game, event);
        return PlayerAreaFacts.hiddenOwnersFor(game, seat, viewer, FoWHelper.canSeeWholeMap(game, event));
    }

    private static Optional<Player> seatOf(List<Player> seats, String color) {
        return seats.stream().filter(seat -> seat.getColor().equals(color)).findFirst();
    }

    static List<MessageTopLevelComponent> components(
            Game game, List<Player> seats, Player seat, View view, Predicate<Player> hiddenOwners) {
        PlayerAreaFacts facts = PlayerAreaFacts.of(game, seat, hiddenOwners);
        List<PlayerAreaExtras.Extra> extras = PlayerAreaExtras.of(game, seat, facts.hidesSecrets());
        if (view.category() == Category.EXTRAS) {
            return extrasComponents(game, seats, seat, facts, extras, view);
        }
        List<Item> items = facts.in(view.category());
        List<List<Item>> pages = paginate(
                items,
                item -> PlayerAreaText.line(game, facts, item).length() + 1,
                SelectMenu.OPTIONS_MAX_AMOUNT,
                PAGE_CHARACTERS);
        int page = Math.clamp(view.page(), 0, pages.size() - 1);
        View shown = new View(view.color(), view.category(), page);

        List<ContainerChildComponent> body = new ArrayList<>();
        body.add(TextDisplay.of(PlayerAreaText.summary(game, facts.header())));
        body.add(Separator.createDivider(Separator.Spacing.SMALL));
        body.add(TextDisplay.of(PlayerAreaText.list(game, facts, view.category(), items, pages.get(page))));
        if (!pages.get(page).isEmpty()) {
            body.add(ActionRow.of(infoMenu(game, shown, pages.get(page))));
        }

        List<ActionRow> controls = new ArrayList<>(tabRows(seat, facts, extras, shown));
        List<Button> pageButtons = ComponentPanel.pageButtons(
                index -> PAGE_PREFIX + new View(shown.color(), shown.category(), index).encode(),
                page,
                pages.size(),
                Msg.of("fow.area.previous.button").build(game),
                Msg.of("fow.area.next.button").build(game));
        if (!pageButtons.isEmpty()) {
            controls.add(ActionRow.of(pageButtons));
        }
        if (seats.size() > 1) {
            controls.add(ActionRow.of(seatMenu(seats, seat)));
        }
        return ComponentPanel.compose(
                "### " + PlayerAreaText.seatLabel(seat), null, PanelView.of(body, controls), List.of());
    }

    private static List<MessageTopLevelComponent> extrasComponents(
            Game game,
            List<Player> seats,
            Player seat,
            PlayerAreaFacts facts,
            List<PlayerAreaExtras.Extra> extras,
            View view) {
        List<ContainerChildComponent> body = new ArrayList<>();
        body.add(TextDisplay.of(PlayerAreaText.summary(game, facts.header())));
        body.add(Separator.createDivider(Separator.Spacing.SMALL));
        body.add(TextDisplay.of(PlayerAreaText.extras(game, extras)));
        List<ActionRow> controls = new ArrayList<>(tabRows(seat, facts, extras, view));
        if (seats.size() > 1) {
            controls.add(ActionRow.of(seatMenu(seats, seat)));
        }
        return ComponentPanel.compose(
                "### " + PlayerAreaText.seatLabel(seat), null, PanelView.of(body, controls), List.of());
    }

    private static List<ActionRow> tabRows(
            Player seat, PlayerAreaFacts facts, List<PlayerAreaExtras.Extra> extras, View shown) {
        List<Category> categories = Arrays.stream(Category.values())
                .filter(category -> category != Category.EXTRAS || !extras.isEmpty())
                .toList();
        List<Button> labelled = ComponentPanel.tabButtons(
                categories,
                shown.category(),
                category -> TAB_PREFIX + new View(shown.color(), category, 0).encode(),
                category -> category.label(Lang.of(seat)) + " ("
                        + (category == Category.EXTRAS
                                ? extras.size()
                                : facts.in(category).size()) + ")");
        List<Button> tabs = new ArrayList<>();
        for (int index = 0; index < labelled.size(); index++) {
            Emoji emoji = PlayerAreaText.categoryEmoji(seat, categories.get(index));
            tabs.add(emoji == null ? labelled.get(index) : labelled.get(index).withEmoji(emoji));
        }
        List<ActionRow> rows = new ArrayList<>();
        for (int start = 0; start < tabs.size(); start += TABS_PER_ROW) {
            rows.add(ActionRow.of(tabs.subList(start, Math.min(start + TABS_PER_ROW, tabs.size()))));
        }
        return rows;
    }

    private static StringSelectMenu infoMenu(Game game, View shown, List<Item> items) {
        List<SelectOption> options = items.stream()
                .map(item -> withEmoji(
                        SelectOption.of(
                                        StringUtils.abbreviate(
                                                PlayerAreaText.itemName(game, item), SelectOption.LABEL_MAX_LENGTH),
                                        optionValue(item))
                                .withDescription(PlayerAreaText.stateLabel(game, item)),
                        PlayerAreaText.emojiOf(item)))
                .toList();
        return StringSelectMenu.create(INFO_PREFIX + shown.encode())
                .setPlaceholder(Msg.of("fow.area.showCard").build(game))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    private static StringSelectMenu seatMenu(List<Player> seats, Player shown) {
        List<SelectOption> options = seats.stream()
                .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                .map(seat -> withEmoji(
                        SelectOption.of(PlayerAreaText.seatName(seat), seat.getColor())
                                .withDefault(seat == shown),
                        PlayerAreaText.seatEmoji(seat)))
                .toList();
        return StringSelectMenu.create(SEAT_SELECT)
                .setPlaceholder(Msg.of("fow.area.seat").build(shown))
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    private static SelectOption withEmoji(SelectOption option, @Nullable Emoji emoji) {
        return emoji == null ? option : option.withEmoji(emoji);
    }

    static String optionValue(Item item) {
        return StringUtils.left(item.kind().name() + ":" + item.id(), SelectOption.VALUE_MAX_LENGTH);
    }

    static <T> List<List<T>> paginate(List<T> entries, ToIntFunction<T> length, int maxItems, int maxCharacters) {
        List<List<T>> pages = new ArrayList<>();
        List<T> current = new ArrayList<>();
        int characters = 0;
        for (T entry : entries) {
            int entryLength = length.applyAsInt(entry);
            boolean full = current.size() >= maxItems || characters + entryLength > maxCharacters;
            if (!current.isEmpty() && full) {
                pages.add(current);
                current = new ArrayList<>();
                characters = 0;
            }
            current.add(entry);
            characters += entryLength;
        }
        if (!current.isEmpty() || pages.isEmpty()) {
            pages.add(current);
        }
        return pages;
    }
}
