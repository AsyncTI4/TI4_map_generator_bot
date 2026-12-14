package ti4.service.fow.setup;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.section.Section;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.Constants;
import ti4.helpers.URLReaderHelper;
import ti4.helpers.async.JimboHandlers;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.componentsV2.PanelForms;
import ti4.message.componentsV2.PanelView;
import ti4.service.game.StartPhaseService;
import ti4.service.map.AddTileListService;
import ti4.service.map.MapJsonIOService;
import ti4.service.objectives.DrawSecretService;
import ti4.service.option.TEOptionService;

@GuardedBy(FowSetupPanelGuard.class)
final class FowSetupPanelBasics {

    private static final String EXPANSION_PREFIX = "fowWizExp_";
    private static final String BASE_CONFIRM = "fowWizBaseConfirm";
    private static final String SCENARIO_MODAL = "fowWizScenario~MDL";
    private static final String SCENARIO_RESOLVE = "fowWizScenarioResolve";
    private static final String MAP_JSON_MODAL = "fowWizMapJson~MDL";
    private static final String MAP_JSON_RESOLVE = "fowWizMapJsonResolve";
    private static final String MAP_STRING_MODAL = "fowWizMapString~MDL";
    private static final String MAP_STRING_RESOLVE = "fowWizMapStringResolve";
    private static final String MAP_DEV_TILES = "fowWizMapDevTiles";
    private static final String MAP_BUILDER = "fowWizMapBuilder";
    private static final String DEAL_SO = "fowWizDealSo";
    private static final String START = "fowWizStartAsk";
    private static final String START_CONFIRM = "fowWizStartConfirm";
    private static final String BASE_SUBVIEW = "type:base";
    private static final String START_SUBVIEW = "start:confirm";

    private FowSetupPanelBasics() {}

    static PanelView gameType(Game game, FowSetupWizardState state) {
        if (BASE_SUBVIEW.equals(state.getSubView())) {
            return baseGameConfirm(game);
        }
        if (FowSetupPanelTacticalFog.SUBVIEW.equals(state.getSubView())) {
            return FowSetupPanelTacticalFog.view(game);
        }
        List<ContainerChildComponent> body = new ArrayList<>();
        body.add(TextDisplay.of(Texts.getBean()
                .render(
                        Msg.of("fow.wizard.expansion").with("expansion", FowSetupPanel.expansionLabel(game)),
                        Lang.of(game),
                        game)));
        String note = state.getScenarioNote();
        body.add(Section.of(
                Buttons.blue(SCENARIO_MODAL, Msg.of("fow.wizard.edit.button"), Lang.of(game)),
                TextDisplay.of(Texts.getBean().render(Msg.of("fow.wizard.note"), Lang.of(game), game)
                        + (StringUtils.isBlank(note)
                                ? Texts.getBean().render(Msg.of("fow.wizard.blank"), Lang.of(game), game)
                                : StringUtils.abbreviate(note, 1000)))));
        body.add(TextDisplay.of(Texts.getBean()
                .render(
                        Msg.of("fow.wizard.tactical")
                                .with(
                                        "mode",
                                        game.isTacticalFogMode()
                                                ? Texts.getBean().render(Msg.of("fow.wizard.on"), Lang.of(game), game)
                                                : Texts.getBean()
                                                        .render(Msg.of("fow.wizard.off"), Lang.of(game), game)),
                        Lang.of(game),
                        game)));
        body.add(TextDisplay.of(Texts.getBean().render(Msg.of("fow.wizard.alternateInfo"), Lang.of(game), game)));

        String current = currentExpansion(game);
        List<Button> expansions = List.of(
                expansionButton(
                        "newPoK", Texts.getBean().render(Msg.of("fow.wizard.new"), Lang.of(game), game), current),
                expansionButton(
                        "oldPoK", Texts.getBean().render(Msg.of("fow.wizard.old"), Lang.of(game), game), current),
                expansionButton(
                        "te", Texts.getBean().render(Msg.of("fow.wizard.thunder"), Lang.of(game), game), current),
                Buttons.red(EXPANSION_PREFIX + "base", Msg.of("fow.wizard.base.button"), Lang.of(game)));
        List<Button> modes = List.of(
                Buttons.green("getHomebrewButtons", Msg.of("setup.create.homebrew.button"), Lang.of(game)),
                Buttons.green("offerTEOptionButtons", Msg.of("setup.create.events.button"), Lang.of(game)),
                Buttons.green("startTFGame", Msg.of("fow.wizard.twilight.button"), Lang.of(game)),
                Buttons.green("frankenSetup", Msg.of("fow.wizard.franken.button"), Lang.of(game)),
                FowSetupPanelTacticalFog.openButton());
        return PanelView.of(body, List.of(ActionRow.of(expansions), ActionRow.of(modes)));
    }

    private static String currentExpansion(Game game) {
        if (game.isBaseGameMode()) return "base";
        if (game.isThundersEdge()) return "te";
        if ("true".equals(game.getStoredValue("useOldPok"))) return "oldPoK";
        return "newPoK";
    }

    private static Button expansionButton(String choice, String label, String current) {
        return choice.equals(current)
                ? Buttons.gray(EXPANSION_PREFIX + choice, label)
                : Buttons.blue(EXPANSION_PREFIX + choice, label);
    }

    private static PanelView baseGameConfirm(Game game) {
        List<ContainerChildComponent> body =
                List.of(TextDisplay.of(Texts.getBean().render(Msg.of("fow.wizard.baseWarning"), Lang.of(game), game)));
        ActionRow confirm = ActionRow.of(
                Buttons.red(BASE_CONFIRM, Msg.of("fow.wizard.switch.button"), Lang.of(game)),
                Buttons.gray(FowSetupPanel.BACK, Msg.of("common.cancel.button"), Lang.of(game)));
        return PanelView.subView(body, List.of(confirm), true);
    }

    @ButtonHandler(EXPANSION_PREFIX)
    static void chooseExpansion(ButtonInteractionEvent event, Game game, String buttonID) {
        String choice = buttonID.substring(EXPANSION_PREFIX.length());
        switch (choice) {
            case "base" -> FowSetupPanel.openSubView(event, game, BASE_SUBVIEW, null);
            case "te" -> {
                game.setBaseGameMode(false);
                FowSetupWizardService.applyThundersEdge(event, game);
                FowSetupPanel.show(
                        event, game, Texts.getBean().render(Msg.of("fow.wizard.thunderSet"), Lang.of(game), game));
            }
            default -> {
                game.setBaseGameMode(false);
                TEOptionService.chooseExp(event, game, "chooseExp_" + choice);
                FowSetupPanel.show(event, game);
            }
        }
    }

    @ButtonHandler(BASE_CONFIRM)
    static void confirmBaseGame(ButtonInteractionEvent event, Game game) {
        game.setBaseGameMode(true);
        FowSetupPanel.openSubView(
                event, game, null, Texts.getBean().render(Msg.of("fow.wizard.switched"), Lang.of(game), game));
    }

    @ButtonHandler(SCENARIO_MODAL)
    static void openScenarioModal(ButtonInteractionEvent event, Game game) {
        String note = FowSetupWizardService.loadState(game).getScenarioNote();
        TextInput.Builder input = TextInput.create("scenarioNote", TextInputStyle.PARAGRAPH)
                .setPlaceholder(Texts.getBean().render(Msg.of("fow.wizard.scenario.placeholder"), Lang.of(game), game))
                .setRequired(false);
        if (StringUtils.isNotBlank(note)) {
            input.setValue(StringUtils.left(note, TextInput.MAX_VALUE_LENGTH));
        }
        Modal modal = Modal.create(
                        SCENARIO_RESOLVE,
                        Texts.getBean().render(Msg.of("fow.wizard.note.modalTitle"), Lang.of(game), game))
                .addComponents(Label.of(
                        Texts.getBean().render(Msg.of("fow.wizard.note.modalLabel"), Lang.of(game), game),
                        input.build()))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(SCENARIO_RESOLVE)
    static void resolveScenarioModal(ModalInteractionEvent event, Game game) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.setScenarioNote(PanelForms.value(event, "scenarioNote"));
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.wizard.saved"), Lang.of(game), game));
    }

    static PanelView mapLoad(Game game) {
        int tiles = game.getTileMap().size();
        long homeSystems =
                game.getTileMap().values().stream().filter(Tile::isHomeSystem).count();
        List<ContainerChildComponent> body = List.of(TextDisplay.of((tiles == 0
                        ? Texts.getBean().render(Msg.of("fow.wizard.noMap"), Lang.of(game), game)
                        : Texts.getBean()
                                .render(
                                        Msg.of("fow.wizard.tiles")
                                                .with("tiles", tiles)
                                                .with("home", homeSystems),
                                        Lang.of(game),
                                        game))
                + Texts.getBean().render(Msg.of("fow.wizard.replace"), Lang.of(game), game)));
        List<Button> buttons = List.of(
                Buttons.blue(MAP_JSON_MODAL, Msg.of("fow.wizard.upload.button"), Lang.of(game)),
                Buttons.blue(MAP_STRING_MODAL, Msg.of("fow.wizard.importString.button"), Lang.of(game)),
                Buttons.green(MAP_BUILDER, Msg.of("fow.wizard.editor.button"), Lang.of(game)),
                Buttons.gray(MAP_DEV_TILES, "Dev: test tiles"));
        return PanelView.of(body, List.of(ActionRow.of(buttons)));
    }

    static Modal mapJsonModal(Game game) {
        return PanelForms.urlOrFileModal(
                game,
                MAP_JSON_RESOLVE,
                Texts.getBean().render(Msg.of("fow.wizard.upload.modalTitle"), Lang.of(game), game),
                Texts.getBean().render(Msg.of("fow.wizard.jsonHelp"), Lang.of(game), game),
                "https://your.url/fow123_map.json");
    }

    @ButtonHandler(MAP_JSON_MODAL)
    static void openMapJsonModal(ButtonInteractionEvent event, Game game) {
        event.replyModal(mapJsonModal(game)).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(MAP_JSON_RESOLVE)
    static void resolveMapJsonModal(ModalInteractionEvent event, Game game) {
        String source = PanelForms.urlOrFile(event);
        if (source.isEmpty()) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.wizard.uploadMissing"), Lang.of(game), game));
            return;
        }
        String json = URLReaderHelper.readFromURL(source, event.getMessageChannel());
        if (json == null) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.wizard.readError"), Lang.of(game), game));
            return;
        }
        boolean imported = MapJsonIOService.importMapFromJson(game, json, event.getMessageChannel());
        FowSetupPanel.show(
                event,
                game,
                imported
                        ? Texts.getBean().render(Msg.of("fow.wizard.success"), Lang.of(game), game)
                        : Texts.getBean().render(Msg.of("fow.wizard.failed"), Lang.of(game), game));
    }

    @ButtonHandler(MAP_STRING_MODAL)
    static void openMapStringModal(ButtonInteractionEvent event, Game game) {
        event.replyModal(AddTileListService.buildMapStringModal(game, MAP_STRING_RESOLVE))
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(MAP_STRING_RESOLVE)
    static void resolveMapStringModal(ModalInteractionEvent event, Game game) {
        String mapString = PanelForms.value(event, "mapString");
        if (mapString.isEmpty()) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.wizard.emptyString"), Lang.of(game), game));
            return;
        }
        boolean imported = AddTileListService.addTileListToMap(game, mapString, event);
        FowSetupPanel.show(
                event,
                game,
                imported
                        ? Texts.getBean().render(Msg.of("fow.wizard.importedString"), Lang.of(game), game)
                        : Texts.getBean().render(Msg.of("fow.wizard.stringError"), Lang.of(game), game));
    }

    @ButtonHandler(MAP_BUILDER)
    static void openMapBuilder(ButtonInteractionEvent event, Game game) {
        JimboHandlers.sendMainMenu(event.getMessageChannel(), game);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.wizard.posted"), Lang.of(game), game));
    }

    @ButtonHandler(MAP_DEV_TILES)
    static void placeDevTestTiles(ButtonInteractionEvent event, Game game) {
        game.setTile(new Tile("18", "000"));
        game.setTile(new Tile("0g", "101"));
        game.setTile(new Tile("0g", "104"));
        FowSetupPanel.show(event, game, "Placed test tiles: 18@000, 0g@101, 0g@104.");
    }

    static PanelView start(Game game, FowSetupWizardState state) {
        Checklist checklist = checklist(game, state);
        if (START_SUBVIEW.equals(state.getSubView())) {
            List<ContainerChildComponent> body = List.of(TextDisplay.of(
                    checklist.text() + Texts.getBean().render(Msg.of("fow.wizard.confirm"), Lang.of(game), game)));
            ActionRow confirm = ActionRow.of(
                    Buttons.green(START_CONFIRM, Msg.of("fow.wizard.begin.button"), Lang.of(game)),
                    Buttons.gray(FowSetupPanel.BACK, Msg.of("common.cancel.button"), Lang.of(game)));
            return PanelView.subView(body, List.of(confirm), checklist.warning());
        }
        List<ContainerChildComponent> body = List.of(TextDisplay.of(
                checklist.text() + Texts.getBean().render(Msg.of("fow.wizard.dealInfo"), Lang.of(game), game)));
        Button deal = Buttons.green(DEAL_SO, Msg.of("fow.wizard.secrets.button"), Lang.of(game));
        List<Button> buttons = List.of(
                anyoneHasSecrets(game) ? deal.asDisabled() : deal,
                Buttons.green(START, Msg.of("fow.wizard.play.button"), Lang.of(game)));
        return PanelView.of(body, List.of(ActionRow.of(buttons)), checklist.warning());
    }

    private record Checklist(String text, boolean warning) {}

    private static Checklist checklist(Game game, FowSetupWizardState state) {
        List<Player> candidates = FowSetupFactionService.setupCandidates(game, state);
        long placed = candidates.stream()
                .filter(player ->
                        FowSetupFactionService.isPlacedOnMap(game, player) && StringUtils.isNotBlank(player.getColor()))
                .count();
        long withSecrets = game.getRealPlayers().stream()
                .filter(FowSetupPanelBasics::hasSecrets)
                .count();
        int tiles = game.getTileMap().size();
        Player speaker = game.getSpeaker();
        Player neutral = game.getPlayer(Constants.dicecordId);
        boolean neutralHasColor = neutral != null && StringUtils.isNotBlank(neutral.getColor());
        boolean allPlaced = !candidates.isEmpty() && placed == candidates.size();

        String text = Texts.getBean().render(Msg.of("fow.wizard.ready"), Lang.of(game), game)
                + check(
                        tiles > 0,
                        tiles > 0
                                ? Texts.getBean()
                                        .render(Msg.of("fow.wizard.loaded").with("tiles", tiles), Lang.of(game), game)
                                : Texts.getBean().render(Msg.of("fow.wizard.absent"), Lang.of(game), game))
                + "\n"
                + check(
                        allPlaced,
                        Texts.getBean()
                                .render(
                                        Msg.of("fow.wizard.placed")
                                                .with("count", placed)
                                                .with("total", candidates.size()),
                                        Lang.of(game),
                                        game))
                + "\n"
                + check(
                        speaker != null,
                        speaker == null
                                ? Texts.getBean().render(Msg.of("fow.wizard.speaker"), Lang.of(game), game)
                                : Texts.getBean()
                                        .render(
                                                Msg.of("fow.wizard.selected").with("name", speaker.getUserName()),
                                                Lang.of(game),
                                                game))
                + "\n"
                + (neutralHasColor
                        ? Texts.getBean()
                                .render(
                                        Msg.of("fow.wizard.neutralColor").with("color", neutral.getColor()),
                                        Lang.of(game),
                                        game)
                        : Texts.getBean().render(Msg.of("fow.wizard.optional"), Lang.of(game), game))
                + "\n"
                + check(
                        withSecrets > 0 && withSecrets == game.getRealPlayers().size(),
                        Texts.getBean()
                                .render(
                                        Msg.of("fow.wizard.secretCount")
                                                .with("count", withSecrets)
                                                .with(
                                                        "total",
                                                        game.getRealPlayers().size()),
                                        Lang.of(game),
                                        game))
                + "\n";
        boolean warning = tiles == 0 || !allPlaced || speaker == null;
        return new Checklist(text, warning);
    }

    private static String check(boolean ok, String text) {
        return (ok ? "✅ " : "⚠️ ") + text;
    }

    static boolean anyoneHasSecrets(Game game) {
        return game.getRealPlayers().stream().anyMatch(FowSetupPanelBasics::hasSecrets);
    }

    private static boolean hasSecrets(Player player) {
        return !player.getSecretsUnscored().isEmpty()
                || !player.getSecretsScored().isEmpty();
    }

    @ButtonHandler(DEAL_SO)
    static void dealSecrets(ButtonInteractionEvent event, Game game) {
        if (anyoneHasSecrets(game)) {
            FowSetupPanel.show(
                    event, game, Texts.getBean().render(Msg.of("fow.wizard.alreadyDealt"), Lang.of(game), game));
            return;
        }
        DrawSecretService.dealSOToAll(event, 2, game);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.wizard.dealt"), Lang.of(game), game));
    }

    @ButtonHandler(START)
    static void askToStart(ButtonInteractionEvent event, Game game) {
        FowSetupPanel.openSubView(event, game, START_SUBVIEW, null);
    }

    @ButtonHandler(START_CONFIRM)
    static void startGame(ButtonInteractionEvent event, Game game) {
        StartPhaseService.startPhase(event, game, "strategy");
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.setStep(FowSetupStep.DONE);
        state.setSubView(null);
        FowSetupWizardService.saveState(game, state);
        FowSetupPanel.show(event, game, Texts.getBean().render(Msg.of("fow.wizard.started"), Lang.of(game), game));
    }

    static PanelView done(Game game) {
        List<ContainerChildComponent> body =
                List.of(TextDisplay.of(Texts.getBean().render(Msg.of("fow.wizard.final"), Lang.of(game), game)));
        return PanelView.of(body, List.of());
    }
}
