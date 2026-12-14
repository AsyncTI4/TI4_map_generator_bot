package ti4.service.tournament.panel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.actionrow.ActionRow;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.container.ContainerChildComponent;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.GuardedBy;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.message.componentsV2.ComponentPanel;
import ti4.message.componentsV2.PanelForms;
import ti4.message.componentsV2.PanelIds;
import ti4.message.componentsV2.PanelView;
import ti4.service.tournament.TournamentSetupOption;
import ti4.service.tournament.TournamentSetupOptions;
import ti4.service.tournament.panel.TournamentPanel.Context;
import ti4.service.tournament.panel.TournamentPanel.Tab;
import ti4.service.tournament.setup.TournamentSetupApplier;
import ti4.service.tournament.setup.TournamentSetupGame;
import ti4.spring.service.tournament.Tournament;
import ti4.spring.service.tournament.TournamentService;

@GuardedBy(TournamentPanelGuard.class)
final class TournamentPanelSetup {

    private static final String CYCLE = "trnSetup_";
    private static final String CREATE_SETUP_GAME = "trnSetupGame_";
    private static final String USE_GAME_MODAL = "trnSetupUse~MDL_";
    private static final String USE_GAME_SAVE = "trnSetupUseSave_";
    private static final String CLEAR_SOURCE = "trnSetupClear_";
    private static final String GET_ACCESS = "trnSetupAccess_";
    private static final int MAX_OPTIONS_SHOWN = 4;
    private static final String FOG_COMES_LATER = "Copying a setup into Fog of War games comes later.";

    private TournamentPanelSetup() {}

    static PanelView view(Context context) {
        Tournament tournament = context.tournament();
        List<ContainerChildComponent> body = new ArrayList<>();
        List<ActionRow> controls = new ArrayList<>();
        boolean warning = false;
        if (tournament.isFogMode()) {
            body.add(TextDisplay.of(FOG_COMES_LATER));
        } else {
            warning = sourceSection(tournament, body, controls);
        }
        registrySection(context, body);
        return PanelView.of(body, controls).withWarning(warning);
    }

    private static boolean sourceSection(
            Tournament tournament, List<ContainerChildComponent> body, List<ActionRow> controls) {
        long id = tournament.getId();
        List<Button> buttons = new ArrayList<>();
        String sourceName = tournament.getSetupSourceGame();
        boolean warning = false;
        if (StringUtils.isBlank(sourceName)) {
            body.add(TextDisplay.of("**Setup game:** none yet.\n-# Set up one game the normal way (expansion, homebrew,"
                    + " decks, removed cards, Milty or draft settings). Every game of this round copies it when it is"
                    + " created. Seating, slices and factions are still drawn in each game."));
            buttons.add(Buttons.green(CREATE_SETUP_GAME + id, "Create setup game"));
        } else {
            Game source = TournamentSetupApplier.loadSource(tournament);
            if (source == null) {
                body.add(TextDisplay.of("⚠️ **Setup game " + sourceName + "** no longer exists."));
                warning = true;
            } else {
                String link = TournamentSetupGame.actionsChannelMention(source);
                boolean ownSetupGame = TournamentSetupGame.isOwnSetupGame(source, tournament);
                String kind = ownSetupGame ? "Setup game" : "Setup copied from";
                if (ownSetupGame) buttons.add(Buttons.green(GET_ACCESS + id, "Get access"));
                body.add(TextDisplay.of("**" + kind + ":** " + link + "\n"
                        + String.join("\n", TournamentSetupApplier.summary(source))));
                List<String> warnings = TournamentSetupApplier.warnings(source, tournament.getGroupSize());
                if (!warnings.isEmpty()) {
                    body.add(TextDisplay.of("⚠️ " + String.join("\n⚠️ ", warnings)));
                    warning = true;
                }
            }
            buttons.add(Buttons.gray(CLEAR_SOURCE + id, "Stop copying"));
        }
        buttons.add(Buttons.blue(USE_GAME_MODAL + id, "Use setup from game"));
        controls.add(ActionRow.of(buttons));
        return warning;
    }

    private static void registrySection(Context context, List<ContainerChildComponent> body) {
        List<TournamentSetupOption> options = TournamentSetupOptions.all();
        if (options.isEmpty()) return;
        Tournament tournament = context.tournament();
        Map<String, String> values = TournamentService.gameSetup(tournament);
        boolean editable = tournament.getStatus().allowsRosterChanges();
        options.stream().limit(MAX_OPTIONS_SHOWN).forEach(option -> {
            String current = TournamentSetupOptions.currentChoice(option, values);
            body.add(ComponentPanel.settingRow(
                    option.label(),
                    current,
                    option.description(),
                    Buttons.blue(PanelIds.of(CYCLE, context.id(), option.id()), "Change")
                            .withDisabled(!editable)));
        });
    }

    @ButtonHandler(value = CREATE_SETUP_GAME, save = false)
    static void createSetupGame(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, CREATE_SETUP_GAME);
        Tournament tournament = TournamentService.getBean().find(id).orElseThrow();
        if (tournament.isFogMode()) {
            TournamentPanel.show(event, id, Tab.SETUP, FOG_COMES_LATER);
            return;
        }
        String notice = TournamentSetupGame.create(tournament, event.getMember(), event.getMessageChannel());
        TournamentPanel.show(event, id, Tab.SETUP, notice);
    }

    @ButtonHandler(value = GET_ACCESS, save = false)
    static void getAccess(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, GET_ACCESS);
        Tournament tournament = TournamentService.getBean().find(id).orElseThrow();
        TournamentPanel.show(event, id, Tab.SETUP, TournamentSetupGame.grantAccess(tournament, event.getMember()));
    }

    @ButtonHandler(value = USE_GAME_MODAL, save = false)
    static void openUseGame(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, USE_GAME_MODAL);
        PanelForms.open(
                event,
                USE_GAME_SAVE + id,
                "Use setup from game",
                TextDisplay.of("Every new game of this round copies that game's settings. Only settings are"
                        + " copied; seating, slices and factions are drawn in each game."),
                PanelForms.field("Game name, for example pbd9123", "game", null, true));
    }

    @ModalHandler(value = USE_GAME_SAVE, save = false)
    static void useGame(ModalInteractionEvent event) {
        long id = PanelIds.key(event.getModalId(), USE_GAME_SAVE);
        String gameName = PanelForms.value(event, "game").toLowerCase();
        if (!GameManager.isValid(gameName)) {
            TournamentPanel.show(event, id, Tab.SETUP, "There is no game called " + gameName + ".");
            return;
        }
        String started = TournamentSetupApplier.startedProblem(
                GameManager.getManagedGame(gameName).getGame());
        if (started != null) {
            TournamentPanel.show(event, id, Tab.SETUP, started);
            return;
        }
        TournamentService.getBean().update(id, pool -> pool.setSetupSourceGame(gameName));
        TournamentPanel.show(event, id, Tab.SETUP, "New games will copy the setup of **" + gameName + "**.");
    }

    @ButtonHandler(value = CLEAR_SOURCE, save = false)
    static void clearSource(ButtonInteractionEvent event, String buttonID) {
        TournamentPanel.change(
                event,
                PanelIds.key(buttonID, CLEAR_SOURCE),
                Tab.SETUP,
                pool -> pool.setSetupSourceGame(null),
                "New games no longer copy a setup. The setup game itself is kept; end it by hand when you no longer"
                        + " need it.");
    }

    @ButtonHandler(value = CYCLE, save = false)
    static void cycle(ButtonInteractionEvent event, String buttonID) {
        long id = PanelIds.key(buttonID, CYCLE);
        String optionId = PanelIds.arg(buttonID, CYCLE);
        TournamentService service = TournamentService.getBean();
        Tournament tournament = service.find(id).orElseThrow();
        TournamentSetupOptions.find(optionId).ifPresent(option -> {
            String current = TournamentSetupOptions.currentChoice(option, TournamentService.gameSetup(tournament));
            service.setGameSetupValue(id, option.id(), TournamentSetupOptions.nextChoice(option, current));
        });
        TournamentPanel.show(event, id, Tab.SETUP, null);
    }
}
