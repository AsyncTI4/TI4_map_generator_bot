package ti4.service.fow.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.radiogroup.RadioGroup;
import net.dv8tion.jda.api.components.selections.SelectMenu;
import net.dv8tion.jda.api.components.selections.SelectOption;
import net.dv8tion.jda.api.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.commands.player.AddAllianceMember;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.discord.interactions.routing.SelectionHandler;
import ti4.draft.FrankenDraft;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Collation;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelForms;
import ti4.message.componentsV2.PanelView;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.emoji.FactionEmojis;

@GuardedBy(FowSetupPanelGuard.class)
final class FowSetupPanelFactions {

    private static final String PLAYER_SELECT = "fowWizFacPlayer";
    private static final String VIEW_PREFIX = "fowWizFacView_";
    private static final String FACTION_PREFIX = "fowWizFac_";
    private static final String POSITION_PREFIX = "fowWizPos_";
    private static final String POSITION_CUSTOM_PREFIX = "fowWizPosCustom_";
    private static final String POSITION_RESOLVE_PREFIX = "fowWizPosResolve_";
    private static final String POSITION_CLEAR_PREFIX = "fowWizPosClear_";
    private static final String COLOUR_PREFIX = "fowWizColor_";
    private static final String GATE_PREFIX = "fowWizGate_";
    private static final String GATE_CUSTOM_PREFIX = "fowWizGateCustom_";
    private static final String GATE_RESOLVE_PREFIX = "fowWizGateResolve_";
    private static final String BAN_PAGE_PREFIX = "fowWizBanPage_";
    private static final String BAN_SELECT_PREFIX = "fowWizBanSel_";
    private static final String DEAL_MODAL = "fowWizDeal~MDL";
    private static final String DEAL_RESOLVE = "fowWizDealResolve";
    private static final String ALLIANCE_MODAL = "fowWizAlliance~MDL";
    private static final String ALLIANCE_RESOLVE = "fowWizAllianceResolve";
    private static final String RANDOMIZE = "fowWizRandomize";
    private static final String PLAYER_SUBVIEW = "factions:player:";
    private static final String BAN_SUBVIEW = "factions:ban:";
    private static final String AUTO = "auto";
    private static final String FACTION_STAGE = "faction";
    private static final int MENUS_PER_PAGE = 3;
    private static final int BAN_MENUS_PER_PAGE = 4;
    private static final String MDL = "~MDL";

    private FowSetupPanelFactions() {}

    private record PlayerView(String userId, String stage, int page) {

        static PlayerView parse(String token) {
            String[] parts = token.split(":");
            String stage = parts.length > 1 ? parts[1] : AUTO;
            Integer page = parts.length > 2 ? PanelForms.parseInt(parts[2]) : null;
            return new PlayerView(parts[0], stage, page == null || page < 0 ? 0 : page);
        }

        String token() {
            return PLAYER_SUBVIEW + userId + ":" + stage + ":" + page;
        }
    }

    static String playerSubView(String userId, String stage, int page) {
        return new PlayerView(userId, stage, page).token();
    }

    static PanelView view(Game game, FowSetupWizardState state) {
        String subView = StringUtils.defaultString(state.getSubView());
        if (subView.startsWith(PLAYER_SUBVIEW)) {
            PlayerView view = PlayerView.parse(subView.substring(PLAYER_SUBVIEW.length()));
            Player player = game.getPlayer(view.userId());
            if (player != null) return playerView(game, state, player, view);
        }
        if (subView.startsWith(BAN_SUBVIEW)) {
            Integer page = PanelForms.parseInt(subView.substring(BAN_SUBVIEW.length()));
            return banView(game, page == null ? 0 : page);
        }
        return overview(game, state);
    }

    private static PanelView overview(Game game, FowSetupWizardState state) {
        boolean noMap = FowSetupFactionService.mapIsEmpty(game);
        boolean draftRunning = game.getActiveBagDraft() != null;
        StringBuilder text =
                new StringBuilder(Texts.getBean().render(Msg.of("fow.factions.overview"), Lang.of(game), game));
        if (noMap) {
            text.append(Texts.getBean().render(Msg.of("fow.factions.mapWarning"), Lang.of(game), game));
        }
        if (draftRunning) {
            text.append(Texts.getBean().render(Msg.of("fow.factions.active"), Lang.of(game), game));
        }
        List<Player> candidates = FowSetupFactionService.setupCandidates(game, state);
        text.append('\n').append(StringUtils.abbreviate(FowSetupFactionService.playerStatusLines(game, state), 2000));
        if (candidates.isEmpty()) {
            text.append(Texts.getBean().render(Msg.of("fow.factions.nobody"), Lang.of(game), game));
        }
        if (game.isAllianceMode()) {
            text.append(Texts.getBean().render(Msg.of("fow.factions.pairs"), Lang.of(game), game))
                    .append(FowSetupFactionService.alliancePairLines(game));
        }

        List<ActionRow> rows = new ArrayList<>();
        if (!candidates.isEmpty()) {
            List<SelectOption> options = candidates.stream()
                    .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                    .map(player -> SelectOption.of(StringUtils.left(player.getUserName(), 100), player.getUserID())
                            .withDescription(StringUtils.abbreviate(playerSummary(game, state, player), 100)))
                    .toList();
            rows.add(ActionRow.of(StringSelectMenu.create(PLAYER_SELECT)
                    .setPlaceholder(
                            Texts.getBean().render(Msg.of("fow.factions.player.placeholder"), Lang.of(game), game))
                    .addOptions(options)
                    .setRequiredRange(1, 1)
                    .build()));
        }
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.blue(DEAL_MODAL, Msg.of("fow.factions.deal.button"), Lang.of(game)));
        buttons.add(Buttons.gray(BAN_PAGE_PREFIX + 0, Msg.of("fow.factions.banMenu.button"), Lang.of(game)));
        buttons.add(Buttons.green(RANDOMIZE, Msg.of("fow.factions.shuffle.button"), Lang.of(game)));
        buttons.add(Buttons.gray("fowSetupShowBoards", Msg.of("fow.factions.show.button"), Lang.of(game)));
        if (game.isAllianceMode() && game.getRealPlayers().size() >= 2) {
            buttons.add(Buttons.blue(ALLIANCE_MODAL, Msg.of("fow.factions.alliance.button"), Lang.of(game)));
        }
        rows.add(ActionRow.of(buttons));
        return PanelView.of(List.of(TextDisplay.of(text.toString())), rows, noMap || draftRunning);
    }

    private static String playerSummary(Game game, FowSetupWizardState state, Player player) {
        String faction = FowSetupFactionService.effectiveFaction(state, player);
        String position = FowSetupFactionService.effectivePosition(player);
        if (faction == null) return Texts.getBean().render(Msg.of("fow.factions.notSet"), Lang.of(game), game);
        String summary = factionName(faction);
        if (position != null && FowSetupFactionService.isPlacedOnMap(game, player)) {
            summary += " @ " + position;
        } else if (state.getPendingPositionByUserId().containsKey(player.getUserID())) {
            summary += " " + Texts.getBean().render(Msg.of("fow.factions.needsColor"), Lang.of(game), game);
        } else {
            summary += " " + Texts.getBean().render(Msg.of("fow.factions.needsPosition"), Lang.of(game), game);
        }
        return summary;
    }

    private static String factionName(String alias) {
        FactionModel faction = Mapper.getFaction(alias);
        return faction == null ? alias : faction.getFactionName();
    }

    private static PanelView playerView(Game game, FowSetupWizardState state, Player player, PlayerView view) {
        String userId = player.getUserID();
        String faction = FowSetupFactionService.effectiveFaction(state, player);
        String pendingPosition = state.getPendingPositionByUserId().get(userId);
        boolean placed = FowSetupFactionService.isPlacedOnMap(game, player);
        boolean real = player.isRealPlayer();

        StringBuilder text = new StringBuilder("### ")
                .append(player.getUserName())
                .append(Texts.getBean().render(Msg.of("fow.factions.factionLabel"), Lang.of(game), game) + " ")
                .append(
                        faction == null
                                ? Texts.getBean().render(Msg.of("fow.factions.notYet"), Lang.of(game), game)
                                : factionName(faction))
                .append(" " + Texts.getBean().render(Msg.of("fow.factions.positionLabel"), Lang.of(game), game) + " ")
                .append(
                        placed
                                ? FowSetupFactionService.effectivePosition(player)
                                : pendingPosition == null
                                        ? Texts.getBean().render(Msg.of("fow.factions.absent"), Lang.of(game), game)
                                        : pendingPosition + " "
                                                + Texts.getBean()
                                                        .render(
                                                                Msg.of("fow.factions.pendingMarker"),
                                                                Lang.of(game),
                                                                game))
                .append(" " + Texts.getBean().render(Msg.of("fow.factions.colourLabel"), Lang.of(game), game) + " ")
                .append(
                        StringUtils.isBlank(player.getColor()) || "null".equals(player.getColor())
                                ? Texts.getBean().render(Msg.of("fow.factions.absent"), Lang.of(game), game)
                                : player.getColor())
                .append('\n');

        List<ActionRow> rows = new ArrayList<>();
        List<Button> buttons = new ArrayList<>();
        boolean chooseFaction = !real && (faction == null || FACTION_STAGE.equals(view.stage()));
        boolean warning = false;
        if (chooseFaction) {
            text.append(Texts.getBean().render(Msg.of("fow.factions.pickAllowed"), Lang.of(game), game));
            List<SelectOption> options = FowSetupFactionService.assignableFactions(game).stream()
                    .map(FowSetupFactionService::factionOption)
                    .toList();
            int pages = ComponentPanel.pageCount(options.size(), MENUS_PER_PAGE);
            int page = Math.min(view.page(), pages - 1);
            rows.addAll(ComponentPanel.selectPages(
                    FACTION_PREFIX + userId + "_",
                    options,
                    page,
                    MENUS_PER_PAGE,
                    Texts.getBean().render(Msg.of("fow.factions.faction"), Lang.of(game), game)));
            addPaging(game, buttons, userId, FACTION_STAGE, page, pages);
        } else if (!placed && pendingPosition == null) {
            if (FowSetupFactionService.mapIsEmpty(game)) {
                text.append("⚠ ").append(FowSetupFactionService.noMapMessage(game));
                warning = true;
            } else {
                text.append(Texts.getBean().render(Msg.of("fow.factions.pickPosition"), Lang.of(game), game));
                List<String> positions = FowSetupFactionService.availableHomeSystemPositions(game);
                if (!positions.isEmpty()) {
                    rows.add(ActionRow.of(positionSelect(
                            POSITION_PREFIX + userId,
                            positions,
                            Texts.getBean().render(Msg.of("fow.factions.homePosition"), Lang.of(game), game))));
                } else {
                    text.append(" " + Texts.getBean().render(Msg.of("fow.factions.noOpen"), Lang.of(game), game));
                }
                buttons.add(Buttons.blue(
                        POSITION_CUSTOM_PREFIX + userId + MDL, Msg.of("fow.factions.type.button"), Lang.of(game)));
            }
            if (!real) {
                buttons.add(Buttons.gray(
                        VIEW_PREFIX + userId + "_" + FACTION_STAGE + "_0",
                        Msg.of("fow.factions.change.button"),
                        Lang.of(game)));
            }
        } else if (!placed) {
            text.append(Texts.getBean()
                    .render(Msg.of("fow.factions.finish").with("name", player.getUserName()), Lang.of(game), game));
            List<SelectOption> options =
                    FowSetupNeutralPlayerService.colorSelectOptions(FowSetupFactionService.colorsFor(game, player));
            int pages = ComponentPanel.pageCount(options.size(), MENUS_PER_PAGE);
            int page = Math.min(view.page(), pages - 1);
            rows.addAll(ComponentPanel.selectPages(
                    COLOUR_PREFIX + userId + "_",
                    options,
                    page,
                    MENUS_PER_PAGE,
                    Texts.getBean().render(Msg.of("fow.factions.colour"), Lang.of(game), game)));
            addPaging(game, buttons, userId, AUTO, page, pages);
            buttons.add(
                    Buttons.gray(POSITION_CLEAR_PREFIX + userId, Msg.of("fow.factions.move.button"), Lang.of(game)));
        } else {
            text.append(Texts.getBean().render(Msg.of("fow.factions.onMap"), Lang.of(game), game));
            if (FowSetupFactionService.gateFactionHomeTile(player) != null) {
                text.append(Texts.getBean()
                        .render(
                                Msg.of("fow.factions.gateInfo")
                                        .with(
                                                "position",
                                                StringUtils.defaultString(
                                                        player.getHomeSystemPosition(),
                                                        Texts.getBean()
                                                                .render(
                                                                        Msg.of("fow.factions.unknown"),
                                                                        Lang.of(game),
                                                                        game))),
                                Lang.of(game),
                                game));
                List<String> positions = FowSetupFactionService.availableHomeSystemPositions(game);
                if (!positions.isEmpty()) {
                    rows.add(ActionRow.of(positionSelect(
                            GATE_PREFIX + userId,
                            positions,
                            Texts.getBean().render(Msg.of("fow.factions.actual"), Lang.of(game), game))));
                }
                buttons.add(Buttons.blue(
                        GATE_CUSTOM_PREFIX + userId + MDL, Msg.of("fow.factions.type.button"), Lang.of(game)));
            }
        }
        buttons.add(FowSetupPanel.backButton(game));
        rows.add(ActionRow.of(buttons));
        return PanelView.subView(List.of(TextDisplay.of(text.toString())), rows, warning);
    }

    private static void addPaging(Game game, List<Button> buttons, String userId, String stage, int page, int pages) {
        buttons.addAll(ComponentPanel.pageButtons(
                target -> VIEW_PREFIX + userId + "_" + stage + "_" + target,
                page,
                pages,
                Texts.getBean().render(Msg.of("fow.factions.back"), Lang.of(game), game),
                Texts.getBean().render(Msg.of("fow.factions.forward"), Lang.of(game), game)));
    }

    private static StringSelectMenu positionSelect(String id, List<String> positions, String placeholder) {
        List<SelectOption> options = positions.stream()
                .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                .map(position -> SelectOption.of(position, position))
                .toList();
        return StringSelectMenu.create(id)
                .setPlaceholder(placeholder)
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    private static String userIdBeforeIndex(String idTail) {
        return idTail.substring(0, idTail.lastIndexOf('_'));
    }

    @SelectionHandler(PLAYER_SELECT)
    static void pickPlayer(StringSelectInteractionEvent event, Game game) {
        FowSetupPanel.openSubView(event, game, playerSubView(event.getValues().getFirst(), AUTO, 0), null);
    }

    @ButtonHandler(VIEW_PREFIX)
    static void changePlayerView(ButtonInteractionEvent event, Game game, String buttonID) {
        String[] parts = buttonID.substring(VIEW_PREFIX.length()).split("_");
        FowSetupPanel.openSubView(event, game, PLAYER_SUBVIEW + String.join(":", parts), null);
    }

    @SelectionHandler(FACTION_PREFIX)
    static void pickFaction(StringSelectInteractionEvent event, Game game, String menuID) {
        String userId = userIdBeforeIndex(menuID.substring(FACTION_PREFIX.length()));
        Player player = game.getPlayer(userId);
        if (player == null) return;
        String faction = event.getValues().getFirst();
        String error = FowSetupFactionService.assignPendingFaction(game, player, faction);
        String notice = error != null
                ? error
                : Texts.getBean()
                        .render(
                                Msg.of("fow.factions.pending")
                                        .with("name", player.getUserName())
                                        .with("faction", factionName(faction)),
                                Lang.of(game),
                                game);
        FowSetupPanel.openSubView(event, game, playerSubView(userId, AUTO, 0), notice);
    }

    @SelectionHandler(POSITION_PREFIX)
    static void pickPosition(StringSelectInteractionEvent event, Game game, String menuID) {
        pendPosition(
                event,
                game,
                menuID.substring(POSITION_PREFIX.length()),
                event.getValues().getFirst());
    }

    @ButtonHandler(POSITION_CUSTOM_PREFIX)
    static void openPositionModal(ButtonInteractionEvent event, Game game, String buttonID) {
        String userId = StringUtils.removeEnd(buttonID.substring(POSITION_CUSTOM_PREFIX.length()), MDL);
        event.replyModal(positionModal(
                        game,
                        POSITION_RESOLVE_PREFIX + userId,
                        Texts.getBean().render(Msg.of("fow.factions.positionTitle"), Lang.of(game), game),
                        game.getPlayer(userId)))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    static Modal positionModal(Game game, String modalId, String title, Player player) {
        TextInput position = TextInput.create("position", TextInputStyle.SHORT)
                .setPlaceholder(Texts.getBean().render(Msg.of("fow.factions.tile.placeholder"), Lang.of(game), game))
                .setRequired(true)
                .build();
        String name = player == null
                ? ""
                : " "
                        + Texts.getBean()
                                .render(
                                        Msg.of("fow.factions.forName").with("name", player.getUserName()),
                                        Lang.of(game),
                                        game);
        return Modal.create(modalId, StringUtils.left(title + name, Modal.MAX_TITLE_LENGTH))
                .addComponents(Label.of(
                        Texts.getBean().render(Msg.of("fow.factions.position.modalLabel"), Lang.of(game), game),
                        position))
                .build();
    }

    @ModalHandler(POSITION_RESOLVE_PREFIX)
    static void resolvePositionModal(ModalInteractionEvent event, Game game) {
        String userId = event.getModalId().substring(POSITION_RESOLVE_PREFIX.length());
        pendPosition(event, game, userId, PanelForms.value(event, "position"));
    }

    private static void pendPosition(GenericInteractionCreateEvent event, Game game, String userId, String position) {
        Player player = game.getPlayer(userId);
        if (player == null) return;
        String error = FowSetupFactionService.pendPosition(game, player, position);
        if (error != null) {
            FowSetupPanel.openSubView(event, game, playerSubView(userId, AUTO, 0), error);
            return;
        }
        if (FowSetupFactionService.colorsFor(game, player).isEmpty()) {
            finishSetup(event, game, player, null);
            return;
        }
        FowSetupPanel.openSubView(event, game, playerSubView(userId, AUTO, 0), null);
    }

    @ButtonHandler(POSITION_CLEAR_PREFIX)
    static void clearPosition(ButtonInteractionEvent event, Game game, String buttonID) {
        String userId = buttonID.substring(POSITION_CLEAR_PREFIX.length());
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.getPendingPositionByUserId().remove(userId);
        state.setSubView(playerSubView(userId, AUTO, 0));
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game);
    }

    @SelectionHandler(COLOUR_PREFIX)
    static void pickColour(StringSelectInteractionEvent event, Game game, String menuID) {
        Player player = game.getPlayer(userIdBeforeIndex(menuID.substring(COLOUR_PREFIX.length())));
        if (player == null) return;
        finishSetup(event, game, player, event.getValues().getFirst());
    }

    private static void finishSetup(GenericInteractionCreateEvent event, Game game, Player player, String colour) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        String userId = player.getUserID();
        String faction = FowSetupFactionService.effectiveFaction(state, player);
        String position = state.getPendingPositionByUserId().get(userId);
        if (StringUtils.isBlank(faction) || StringUtils.isBlank(position)) {
            FowSetupPanel.openSubView(
                    event,
                    game,
                    playerSubView(userId, AUTO, 0),
                    Texts.getBean().render(Msg.of("fow.factions.retry"), Lang.of(game), game));
            return;
        }
        FowSetupFactionService.completeSetup(event, game, player, faction, position, colour);
        String notice = colour == null
                ? Texts.getBean()
                        .render(
                                Msg.of("fow.factions.setup")
                                        .with("name", player.getUserName())
                                        .with("faction", factionName(faction))
                                        .with("position", position),
                                Lang.of(game),
                                game)
                : Texts.getBean()
                        .render(
                                Msg.of("fow.factions.setupColor")
                                        .with("name", player.getUserName())
                                        .with("faction", factionName(faction))
                                        .with("position", position)
                                        .with("colour", colour),
                                Lang.of(game),
                                game);
        if (FowSetupFactionService.gateFactionHomeTile(player) != null) {
            FowSetupPanel.openSubView(
                    event,
                    game,
                    playerSubView(userId, AUTO, 0),
                    notice + " " + Texts.getBean().render(Msg.of("fow.factions.chooseGate"), Lang.of(game), game));
            return;
        }
        FowSetupPanel.openSubView(event, game, null, notice);
    }

    @SelectionHandler(GATE_PREFIX)
    static void pickGateHome(StringSelectInteractionEvent event, Game game, String menuID) {
        placeGateHome(
                event,
                game,
                menuID.substring(GATE_PREFIX.length()),
                event.getValues().getFirst());
    }

    @ButtonHandler(GATE_CUSTOM_PREFIX)
    static void openGateModal(ButtonInteractionEvent event, Game game, String buttonID) {
        String userId = StringUtils.removeEnd(buttonID.substring(GATE_CUSTOM_PREFIX.length()), MDL);
        event.replyModal(positionModal(
                        game,
                        GATE_RESOLVE_PREFIX + userId,
                        Texts.getBean().render(Msg.of("fow.factions.systemTitle"), Lang.of(game), game),
                        game.getPlayer(userId)))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(GATE_RESOLVE_PREFIX)
    static void resolveGateModal(ModalInteractionEvent event, Game game) {
        String userId = event.getModalId().substring(GATE_RESOLVE_PREFIX.length());
        placeGateHome(event, game, userId, PanelForms.value(event, "position"));
    }

    private static void placeGateHome(GenericInteractionCreateEvent event, Game game, String userId, String position) {
        Player player = game.getPlayer(userId);
        if (player == null) return;
        String error = FowSetupFactionService.placeGateHome(game, player, position);
        if (error != null) {
            FowSetupPanel.openSubView(event, game, playerSubView(userId, AUTO, 0), error);
            return;
        }
        FowSetupPanel.openSubView(
                event,
                game,
                null,
                Texts.getBean()
                        .render(
                                Msg.of("fow.factions.gatePlaced")
                                        .with("name", player.getUserName())
                                        .with("position", position),
                                Lang.of(game),
                                game));
    }

    private static PanelView banView(Game game, int requestedPage) {
        List<FactionModel> factions = FrankenDraft.getAllFrankenLegalFactions(game).stream()
                .sorted(Comparator.comparing(FactionModel::getFactionName, Collation.ignoringCase(Lang.of(game))))
                .toList();
        List<String> banned = FowSetupFactionService.bannedFactionAliases(game);
        int pages = ComponentPanel.pageCount(factions.size(), BAN_MENUS_PER_PAGE);
        int page = Math.clamp(requestedPage, 0, pages - 1);

        List<String> bannedNames =
                banned.stream().map(FowSetupPanelFactions::factionName).toList();
        String text = Texts.getBean()
                .render(
                        Msg.of("fow.factions.banIntro")
                                .with("count", banned.size())
                                .with(
                                        "names",
                                        banned.isEmpty()
                                                ? Texts.getBean()
                                                        .render(Msg.of("fow.factions.absent"), Lang.of(game), game)
                                                : StringUtils.abbreviate(String.join(", ", bannedNames), 1500)),
                        Lang.of(game),
                        game);

        List<List<FactionModel>> menus = ListUtils.partition(factions, SelectMenu.OPTIONS_MAX_AMOUNT);
        List<ActionRow> rows = new ArrayList<>();
        int first = page * BAN_MENUS_PER_PAGE;
        for (int index = first; index < menus.size() && index < first + BAN_MENUS_PER_PAGE; index++) {
            List<FactionModel> menu = menus.get(index);
            List<SelectOption> options = menu.stream()
                    .map(faction -> SelectOption.of(StringUtils.left(faction.getFactionName(), 100), faction.getAlias())
                            .withEmoji(FactionEmojis.getFactionIcon(faction.getAlias())
                                    .asEmoji())
                            .withDefault(banned.contains(faction.getAlias())))
                    .toList();
            String range =
                    menu.getFirst().getFactionName() + " - " + menu.getLast().getFactionName();
            rows.add(ActionRow.of(StringSelectMenu.create(BAN_SELECT_PREFIX + index)
                    .setPlaceholder(StringUtils.left(
                            Texts.getBean()
                                    .render(
                                            Msg.of("fow.factions.range.placeholder")
                                                    .with("range", range),
                                            Lang.of(game),
                                            game),
                            SelectMenu.PLACEHOLDER_MAX_LENGTH))
                    .addOptions(options)
                    .setRequiredRange(0, options.size())
                    .build()));
        }
        List<Button> buttons = new ArrayList<>();
        buttons.addAll(ComponentPanel.pageButtons(
                target -> BAN_PAGE_PREFIX + target,
                page,
                pages,
                Texts.getBean().render(Msg.of("fow.factions.previous"), Lang.of(game), game),
                Texts.getBean().render(Msg.of("fow.factions.more"), Lang.of(game), game)));
        buttons.add(Buttons.green(FowSetupPanel.BACK, "Done"));
        rows.add(ActionRow.of(buttons));
        return PanelView.subView(List.of(TextDisplay.of(text)), rows, false);
    }

    @ButtonHandler(BAN_PAGE_PREFIX)
    static void openBanPage(ButtonInteractionEvent event, Game game, String buttonID) {
        FowSetupPanel.openSubView(event, game, BAN_SUBVIEW + buttonID.substring(BAN_PAGE_PREFIX.length()), null);
    }

    @SelectionHandler(BAN_SELECT_PREFIX)
    static void setBans(StringSelectInteractionEvent event, Game game) {
        List<String> banned = applyBans(
                FowSetupFactionService.bannedFactionAliases(game),
                FowSetupPanelPlayers.optionValues(event),
                event.getValues());
        FowSetupFactionService.saveBannedFactions(game, banned);
        FowSetupPanel.show(event, game);
    }

    static List<String> applyBans(List<String> banned, List<String> menuAliases, List<String> picked) {
        List<String> updated = new ArrayList<>(banned);
        updated.removeAll(menuAliases);
        updated.addAll(picked);
        return updated;
    }

    static Modal dealModal(Game game) {
        TextInput count = TextInput.create("count", TextInputStyle.SHORT)
                .setPlaceholder(Texts.getBean().render(Msg.of("fow.factions.count.placeholder"), Lang.of(game), game))
                .setRequired(true)
                .build();
        RadioGroup duplicates = RadioGroup.create("duplicates")
                .addOption(
                        Texts.getBean().render(Msg.of("fow.factions.exclusive"), Lang.of(game), game),
                        "nodup",
                        Texts.getBean().render(Msg.of("fow.factions.exclusiveInfo"), Lang.of(game), game),
                        true)
                .addOption(
                        Texts.getBean().render(Msg.of("fow.factions.repeat"), Lang.of(game), game),
                        "dup",
                        Texts.getBean().render(Msg.of("fow.factions.repeatInfo"), Lang.of(game), game))
                .setRequired(true)
                .build();
        return Modal.create(
                        DEAL_RESOLVE,
                        Texts.getBean().render(Msg.of("fow.factions.deal.modalTitle"), Lang.of(game), game))
                .addComponents(
                        TextDisplay.of(Texts.getBean().render(Msg.of("fow.factions.dealInfo"), Lang.of(game), game)),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.factions.count.modalLabel"), Lang.of(game), game),
                                count),
                        Label.of(
                                Texts.getBean()
                                        .render(Msg.of("fow.factions.duplicates.modalLabel"), Lang.of(game), game),
                                duplicates))
                .build();
    }

    @ButtonHandler(DEAL_MODAL)
    static void openDealModal(ButtonInteractionEvent event, Game game) {
        event.replyModal(dealModal(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(DEAL_RESOLVE)
    static void resolveDealModal(ModalInteractionEvent event, Game game) {
        Integer count = PanelForms.parseInt(PanelForms.value(event, "count"));
        if (count == null || count < 1) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.factions.invalidCount"), Lang.of(game), game));
            return;
        }
        boolean allowDuplicates = "dup".equals(PanelForms.value(event, "duplicates"));
        FowSetupPanel.show(event, game, FowSetupFactionService.dealFactions(game, count, allowDuplicates));
    }

    static Modal allianceModal(Game game) {
        List<SelectOption> options = game.getRealPlayers().stream()
                .limit(SelectMenu.OPTIONS_MAX_AMOUNT)
                .map(player -> SelectOption.of(StringUtils.left(player.getUserName(), 100), player.getUserID())
                        .withDescription(StringUtils.abbreviate(factionName(player.getFaction()), 100)))
                .toList();
        return Modal.create(
                        ALLIANCE_RESOLVE,
                        Texts.getBean().render(Msg.of("fow.factions.alliance.modalTitle"), Lang.of(game), game))
                .addComponents(
                        TextDisplay.of(
                                Texts.getBean().render(Msg.of("fow.factions.allianceInfo"), Lang.of(game), game)),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.factions.first.modalLabel"), Lang.of(game), game),
                                allianceSelect("first", options)),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.factions.second.modalLabel"), Lang.of(game), game),
                                allianceSelect("second", options)))
                .build();
    }

    private static StringSelectMenu allianceSelect(String id, List<SelectOption> options) {
        return StringSelectMenu.create(id)
                .addOptions(options)
                .setRequiredRange(1, 1)
                .build();
    }

    @ButtonHandler(ALLIANCE_MODAL)
    static void openAllianceModal(ButtonInteractionEvent event, Game game) {
        event.replyModal(allianceModal(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(ALLIANCE_RESOLVE)
    static void resolveAllianceModal(ModalInteractionEvent event, Game game) {
        Player first = game.getPlayer(firstValue(event.getValue("first")));
        Player second = game.getPlayer(firstValue(event.getValue("second")));
        if (first == null || second == null || first == second) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.factions.different"), Lang.of(game), game));
            return;
        }
        AddAllianceMember.makeAlliancePartners(first, second, event, game);
        FowSetupPanel.show(
                event,
                game,
                Texts.getBean()
                        .render(
                                Msg.of("fow.factions.allies")
                                        .with("first", first.getUserName())
                                        .with("second", second.getUserName()),
                                Lang.of(game),
                                game));
    }

    private static String firstValue(ModalMapping mapping) {
        if (mapping == null || mapping.getAsStringList().isEmpty()) return "";
        return mapping.getAsStringList().getFirst();
    }

    @ButtonHandler(RANDOMIZE)
    static void randomizePositions(ButtonInteractionEvent event, Game game) {
        FowSetupPanel.show(event, game, FowSetupFactionService.placeAtRandomPositions(event, game));
    }
}
