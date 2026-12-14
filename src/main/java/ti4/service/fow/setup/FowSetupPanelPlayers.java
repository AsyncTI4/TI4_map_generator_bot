package ti4.service.fow.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.special.SetupNeutralPlayer;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ColorChangeHelper;
import ti4.helpers.Constants;
import ti4.i18n.Collation;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelForms;
import ti4.message.componentsV2.PanelView;
import ti4.model.ColorModel;
import ti4.service.game.GameColorsService;

@GuardedBy(FowSetupPanelGuard.class)
final class FowSetupPanelPlayers {

    private static final String ROLES_PREFIX = "fowWizRoles_";
    private static final String SPEAKER = "fowWizSpeaker";
    private static final String MANUAL_ORDER = "fowWizOrderManual";
    private static final String SEAT = "fowWizSeat";
    private static final String DICE_MODAL = "fowWizDice~MDL";
    private static final String DICE_RESOLVE = "fowWizDiceResolve";
    private static final String RESOLVE_LOWEST = "fowWizResolveLow";
    private static final String RESOLVE_MIDDLE = "fowWizResolveMid";
    private static final String NEUTRAL_PREFIX = "fowWizNeutral_";
    private static final String NEUTRAL_PAGE_PREFIX = "fowWizNeutralPage_";
    private static final String NEUTRAL_RANDOM = "fowWizNeutralRandom";
    private static final String MANUAL_SUBVIEW = "order:manual";
    private static final int COLOUR_MENUS_PER_PAGE = 3;

    private FowSetupPanelPlayers() {}

    static PanelView roles(Game game, FowSetupWizardState state) {
        List<Player> roster = game.getPlayers().values().stream()
                .filter(player -> !player.isDummy())
                .toList();
        StringBuilder text = new StringBuilder(Texts.getBean().render(Msg.of("fow.roster.roles"), Lang.of(game), game));
        for (Player player : roster) {
            boolean playing = !state.getNonPlayingUserIds().contains(player.getUserID());
            text.append("> ")
                    .append(player.getUserName())
                    .append(": ")
                    .append(
                            playing
                                    ? Texts.getBean().render(Msg.of("fow.roster.playing"), Lang.of(game), game)
                                    : Texts.getBean().render(Msg.of("fow.roster.observer"), Lang.of(game), game))
                    .append('\n');
        }
        if (roster.isEmpty()) {
            text.append(Texts.getBean().render(Msg.of("fow.roster.empty"), Lang.of(game), game));
        }
        List<ActionRow> rows = new ArrayList<>();
        List<List<Player>> pages = ListUtils.partition(roster, SelectMenu.OPTIONS_MAX_AMOUNT);
        for (int index = 0; index < pages.size() && index < 3; index++) {
            List<SelectOption> options = pages.get(index).stream()
                    .map(player -> SelectOption.of(StringUtils.left(player.getUserName(), 100), player.getUserID())
                            .withDefault(!state.getNonPlayingUserIds().contains(player.getUserID())))
                    .toList();
            rows.add(ActionRow.of(StringSelectMenu.create(ROLES_PREFIX + index)
                    .setPlaceholder(Texts.getBean().render(Msg.of("fow.roster.none.placeholder"), Lang.of(game), game))
                    .addOptions(options)
                    .setRequiredRange(0, options.size())
                    .build()));
        }
        List<ContainerChildComponent> body = List.of(TextDisplay.of(text.toString()));
        return PanelView.of(body, rows);
    }

    @SelectionHandler(ROLES_PREFIX)
    static void setRoles(StringSelectInteractionEvent event, Game game) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        FowSetupPlayerRolesService.ensureInitialized(game, state);
        applyRoles(state, optionValues(event), event.getValues());
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game);
    }

    static void applyRoles(FowSetupWizardState state, List<String> menuUserIds, List<String> playingUserIds) {
        for (String userId : menuUserIds) {
            if (playingUserIds.contains(userId)) {
                state.getNonPlayingUserIds().remove(userId);
            } else {
                state.getNonPlayingUserIds().add(userId);
            }
        }
    }

    static List<String> optionValues(StringSelectInteractionEvent event) {
        return event.getSelectMenu().getOptions().stream()
                .map(SelectOption::getValue)
                .toList();
    }

    static PanelView tableOrder(Game game, FowSetupWizardState state) {
        if (MANUAL_SUBVIEW.equals(state.getSubView())) {
            return manualOrder(game, state);
        }
        List<Player> seats = FowSetupTableOrderService.seatCandidates(game, state);
        StringBuilder text = new StringBuilder(Texts.getBean().render(Msg.of("fow.roster.order"), Lang.of(game), game))
                .append(FowSetupTableOrderService.orderLines(game, state));
        if (state.getDiceCount() != null && state.getDiceSides() != null) {
            text.append(Texts.getBean()
                    .render(
                            Msg.of("fow.roster.progress")
                                    .with("count", state.getDiceCount())
                                    .with("sides", state.getDiceSides())
                                    .with("done", state.getDiceRolls().size())
                                    .with("total", seats.size()),
                            Lang.of(game),
                            game));
        }
        if (!state.getDiceRolls().isEmpty()) {
            text.append(Texts.getBean().render(Msg.of("fow.roster.rolls"), Lang.of(game), game))
                    .append(FowSetupTableOrderService.rollLines(game, state));
        }
        text.append(Texts.getBean().render(Msg.of("fow.roster.help"), Lang.of(game), game));

        List<ActionRow> rows = new ArrayList<>();
        if (!seats.isEmpty()) {
            rows.add(ActionRow.of(playerSelect(
                    SPEAKER,
                    seats,
                    Texts.getBean().render(Msg.of("fow.roster.speaker.placeholder"), Lang.of(game), game),
                    game.getSpeaker())));
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(MANUAL_ORDER, Msg.of("fow.roster.manual.button"), Lang.of(game)));
        buttons.add(Buttons.blue(DICE_MODAL, Msg.of("fow.roster.dice.button"), Lang.of(game)));
        if (!state.getDiceRolls().isEmpty()) {
            buttons.add(Buttons.green(RESOLVE_LOWEST, Msg.of("fow.roster.low.button"), Lang.of(game)));
            buttons.add(Buttons.green(RESOLVE_MIDDLE, Msg.of("fow.roster.closest.button"), Lang.of(game)));
        }
        rows.add(ActionRow.of(buttons));
        return PanelView.of(List.of(TextDisplay.of(text.toString())), rows);
    }

    private static PanelView manualOrder(Game game, FowSetupWizardState state) {
        List<String> picks = state.getManualOrderPicks();
        StringBuilder text = new StringBuilder(Texts.getBean().render(Msg.of("fow.roster.seats"), Lang.of(game), game));
        for (int index = 0; index < picks.size(); index++) {
            Player player = game.getPlayer(picks.get(index));
            text.append("> ")
                    .append(index + 1)
                    .append(". ")
                    .append(player == null ? picks.get(index) : player.getUserName())
                    .append('\n');
        }
        List<Player> remaining = FowSetupTableOrderService.seatCandidates(game, state).stream()
                .filter(player -> !picks.contains(player.getUserID()))
                .toList();
        text.append(
                remaining.isEmpty()
                        ? Texts.getBean().render(Msg.of("fow.roster.all"), Lang.of(game), game)
                        : Texts.getBean()
                                .render(Msg.of("fow.roster.pick").with("seat", picks.size() + 1), Lang.of(game), game));
        List<ActionRow> rows = new ArrayList<>();
        if (!remaining.isEmpty()) {
            rows.add(ActionRow.of(playerSelect(
                    SEAT,
                    remaining,
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.roster.seat.placeholder").with("seat", picks.size() + 1),
                                    Lang.of(game),
                                    game),
                    null)));
        }
        rows.add(ActionRow.of(
                Buttons.gray(MANUAL_ORDER, Msg.of("fow.roster.reset.button"), Lang.of(game)),
                FowSetupPanel.backButton(game)));
        return PanelView.subView(List.of(TextDisplay.of(text.toString())), rows, false);
    }

    private static StringSelectMenu playerSelect(String id, List<Player> players, String placeholder, Player chosen) {
        List<SelectOption> options = players.stream()
                .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                .map(player -> SelectOption.of(StringUtils.left(player.getUserName(), 100), player.getUserID())
                        .withDefault(chosen != null && chosen.getUserID().equals(player.getUserID())))
                .toList();
        return StringSelectMenu.create(id)
                .setPlaceholder(placeholder)
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    @SelectionHandler(SPEAKER)
    static void pickSpeaker(StringSelectInteractionEvent event, Game game) {
        Player player = game.getPlayer(event.getValues().getFirst());
        if (player == null) return;
        game.setSpeaker(player);
        FowSetupPanel.show(
                event,
                game,
                Texts.getBean()
                        .render(Msg.of("fow.order.chosen").with("name", player.getUserName()), Lang.of(game), game));
    }

    @ButtonHandler(MANUAL_ORDER)
    static void startManualOrder(ButtonInteractionEvent event, Game game) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.getManualOrderPicks().clear();
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.openSubView(event, game, MANUAL_SUBVIEW, null);
    }

    @SelectionHandler(SEAT)
    static void pickSeat(StringSelectInteractionEvent event, Game game) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        String userId = event.getValues().getFirst();
        if (!state.getManualOrderPicks().contains(userId)) {
            state.getManualOrderPicks().add(userId);
        }
        if (state.getManualOrderPicks().size()
                < FowSetupTableOrderService.seatCandidates(game, state).size()) {
            FowSetupWizardService.saveState(game, state);
            FowSetupPanel.show(event, game);
            return;
        }
        FowSetupTableOrderService.finalizeOrder(event, game, state, new ArrayList<>(state.getManualOrderPicks()));
        state.getManualOrderPicks().clear();
        state.setSubView(null);
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.roster.ready"), Lang.of(game), game));
    }

    static Modal diceModal(Game game, FowSetupWizardState state) {
        return Modal.create(
                        DICE_RESOLVE, Texts.getBean().render(Msg.of("fow.order.dice.modalTitle"), Lang.of(game), game))
                .addComponents(
                        TextDisplay.of(Texts.getBean().render(Msg.of("fow.roster.description"), Lang.of(game), game)),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.order.count.modalLabel"), Lang.of(game), game),
                                diceInput(
                                        "diceCount",
                                        state.getDiceCount(),
                                        Texts.getBean()
                                                .render(Msg.of("fow.order.count.placeholder"), Lang.of(game), game))),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.order.sides.modalLabel"), Lang.of(game), game),
                                diceInput(
                                        "diceSides",
                                        state.getDiceSides(),
                                        Texts.getBean()
                                                .render(Msg.of("fow.order.sides.placeholder"), Lang.of(game), game))))
                .build();
    }

    private static TextInput diceInput(String id, Integer current, String example) {
        TextInput.Builder input =
                TextInput.create(id, TextInputStyle.SHORT).setRequired(true).setPlaceholder(example);
        if (current != null) {
            input.setValue(String.valueOf(current));
        }
        return input.build();
    }

    @ButtonHandler(DICE_MODAL)
    static void openDiceModal(ButtonInteractionEvent event, Game game) {
        event.replyModal(diceModal(game, FowSetupWizardService.loadState(game)))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(DICE_RESOLVE)
    static void resolveDiceModal(ModalInteractionEvent event, Game game) {
        Integer count = PanelForms.parseInt(PanelForms.value(event, "diceCount"));
        Integer sides = PanelForms.parseInt(PanelForms.value(event, "diceSides"));
        if (count == null || sides == null) {
            FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.roster.invalid"), Lang.of(game), game));
            return;
        }
        FowSetupPanel.show(event, game, FowSetupTableOrderService.configureDice(game, count, sides));
    }

    @ButtonHandler(RESOLVE_LOWEST)
    static void resolveLowestFirst(ButtonInteractionEvent event, Game game) {
        FowSetupTableOrderService.applyDiceOrder(event, game, FowSetupTableOrderService.LOWEST_FIRST);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.roster.low"), Lang.of(game), game));
    }

    @ButtonHandler(RESOLVE_MIDDLE)
    static void resolveClosestToFifty(ButtonInteractionEvent event, Game game) {
        FowSetupTableOrderService.applyDiceOrder(event, game, FowSetupTableOrderService.CLOSEST_TO_50);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.roster.middle"), Lang.of(game), game));
    }

    static PanelView neutral(Game game, FowSetupWizardState state) {
        Player neutral = game.getPlayer(Constants.dicecordId);
        String color = neutral != null && StringUtils.isNotBlank(neutral.getColor()) ? neutral.getColor() : null;
        String text = Texts.getBean()
                .render(
                        Msg.of("fow.roster.unit")
                                .with(
                                        "color",
                                        color == null
                                                ? Texts.getBean()
                                                        .render(Msg.of("fow.roster.unset"), Lang.of(game), game)
                                                : "**" + color + "**"),
                        Lang.of(game),
                        game);

        List<SelectOption> options = FowSetupNeutralPlayerService.colorSelectOptions(neutralColors(game));
        int pages = ComponentPanel.pageCount(options.size(), COLOUR_MENUS_PER_PAGE);
        int page = Math.min(pageOf(state), pages - 1);
        List<ActionRow> rows = new ArrayList<>(ComponentPanel.selectPages(
                NEUTRAL_PREFIX,
                options,
                page,
                COLOUR_MENUS_PER_PAGE,
                Texts.getBean().render(Msg.of("fow.roster.neutral"), Lang.of(game), game)));
        List<Button> buttons = new ArrayList<>();
        buttons.addAll(ComponentPanel.pageButtons(
                target -> NEUTRAL_PAGE_PREFIX + target,
                page,
                pages,
                Texts.getBean().render(Msg.of("fow.roster.previous"), Lang.of(game), game),
                Texts.getBean().render(Msg.of("fow.roster.next"), Lang.of(game), game)));
        buttons.add(Buttons.gray(NEUTRAL_RANDOM, Msg.of("fow.roster.random.button"), Lang.of(game)));
        rows.add(ActionRow.of(buttons));
        return PanelView.of(List.of(TextDisplay.of(text)), rows);
    }

    private static int pageOf(FowSetupWizardState state) {
        Integer page = state.getStepTab() == null ? null : PanelForms.parseInt(state.getStepTab());
        return page == null || page < 0 ? 0 : page;
    }

    private static List<ColorModel> neutralColors(Game game) {
        return GameColorsService.getUnusedColors(game).stream()
                .filter(color -> ColorChangeHelper.isColorAllowedForPlayer(color.getName(), Constants.dicecordId, game))
                .sorted(Comparator.comparing(ColorModel::getName, Collation.ignoringCase(Lang.of(game))))
                .toList();
    }

    @SelectionHandler(NEUTRAL_PREFIX)
    static void pickNeutralColor(StringSelectInteractionEvent event, Game game) {
        String color = event.getValues().getFirst();
        game.setupNeutralPlayer(color);
        FowSetupPanel.show(
                event,
                game,
                Texts.getBean().render(Msg.of("fow.roster.chosen").with("color", color), Lang.of(game), game));
    }

    @ButtonHandler(NEUTRAL_PAGE_PREFIX)
    static void pageNeutralColors(ButtonInteractionEvent event, Game game, String buttonID) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.setStepTab(buttonID.substring(NEUTRAL_PAGE_PREFIX.length()));
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game);
    }

    @ButtonHandler(NEUTRAL_RANDOM)
    static void randomNeutralColor(ButtonInteractionEvent event, Game game) {
        String color = SetupNeutralPlayer.pickNeutralColor(game);
        game.setupNeutralPlayer(color);
        FowSetupPanel.show(
                event,
                game,
                Texts.getBean().render(Msg.of("fow.roster.chosen").with("color", color), Lang.of(game), game));
    }
}
