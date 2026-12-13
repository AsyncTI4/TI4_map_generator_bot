package ti4.service.fow.setup;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.User;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.fow.GMService;
import ti4.service.game.SetOrderService;
import ti4.service.testbed.TestBedService;

/** TABLE_ORDER step of the FoW setup wizard: seat order (manual or dice) and the speaker pick. */
final class FowSetupTableOrderService {

    private FowSetupTableOrderService() {}

    /**
     * Seat order and speaker are about people, not factions, so this deliberately uses every non-dummy player
     * rather than {@code getRealPlayers()}. A player only becomes "real" once they have both a faction and a
     * colour, which would have meant you couldn't roll for seat order until everyone was already set up -
     * exactly backwards if you want the roll to decide draft/pick order. Private channels exist from game
     * creation, so the roll buttons can be delivered regardless. Also excludes whoever the PLAYER_ROLES
     * step marked GM/observer (see {@link FowSetupPlayerRolesService}).
     */
    static List<Player> seatCandidates(Game game, FowSetupWizardState state) {
        return game.getPlayers().values().stream()
                .filter(player -> FowSetupPlayerRolesService.isPlayerCandidate(player, state))
                .toList();
    }

    static void render(Game game, FowSetupWizardState state, StringBuilder sb, List<Button> buttons) {
        sb.append(Texts.getBean().render(Msg.of("fow.order.current"), Lang.of(game), game))
                .append(orderLines(game, state));
        sb.append(Texts.getBean().render(Msg.of("fow.order.manual"), Lang.of(game), game));
        sb.append(Texts.getBean().render(Msg.of("fow.order.dice"), Lang.of(game), game));
        sb.append(Texts.getBean().render(Msg.of("fow.order.speaker"), Lang.of(game), game));

        buttons.add(Buttons.blue("fowSetupOrderManualStart", Msg.of("fow.order.manual.button"), Lang.of(game)));
        buttons.add(Buttons.blue("fowSetupDiceConfig~MDL", Msg.of("fow.order.dice.button"), Lang.of(game)));
        buttons.add(Buttons.gray("fowSetupPickSpeaker", Msg.of("fow.order.speaker.button"), Lang.of(game)));

        if (!state.getDiceRolls().isEmpty()) {
            sb.append(Texts.getBean().render(Msg.of("fow.order.rolls"), Lang.of(game), game))
                    .append(rollLines(game, state));
            buttons.add(Buttons.green("fowSetupOrderResolveAsc", Msg.of("fow.order.ascending.button"), Lang.of(game)));
            buttons.add(Buttons.green("fowSetupOrderResolveMid50", Msg.of("fow.order.closest.button"), Lang.of(game)));
            buttons.add(Buttons.gray("fowSetupOrderResolveManual", Msg.of("fow.order.resolve.button"), Lang.of(game)));
        }
    }

    static String orderLines(Game game, FowSetupWizardState state) {
        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (Player player : seatCandidates(game, state)) {
            sb.append("> ").append(i).append(". ").append(player.getUserName());
            i++;
            if (player.isSpeaker())
                sb.append(" " + Texts.getBean().render(Msg.of("fow.order.marker"), Lang.of(game), game));
            sb.append('\n');
        }
        return sb.toString();
    }

    static String rollLines(Game game, FowSetupWizardState state) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Integer> entry : state.getDiceRolls().entrySet()) {
            Player p = game.getPlayer(entry.getKey());
            sb.append("> ")
                    .append(p == null ? entry.getKey() : p.getUserName())
                    .append(": ")
                    .append(entry.getValue())
                    .append('\n');
        }
        return sb.toString();
    }

    // --- Manual order picking ---

    @ButtonHandler("fowSetupOrderManualStart")
    static void startManualOrder(ButtonInteractionEvent event, Game game) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.getManualOrderPicks().clear();
        FowSetupWizardService.saveState(game, state);
        postRemainingPickButtons(event, game, state, false);
    }

    @ButtonHandler("fowSetupOrderResolveManual")
    static void resolveManual(ButtonInteractionEvent event, Game game) {
        startManualOrder(event, game);
    }

    /** {@code editInPlace} updates the "Pick seat #N" message in place instead of posting a fresh one
     * for every single seat pick. */
    private static void postRemainingPickButtons(
            ButtonInteractionEvent event, Game game, FowSetupWizardState state, boolean editInPlace) {
        List<Button> playerButtons = new ArrayList<>();
        for (Player player : seatCandidates(game, state)) {
            if (state.getManualOrderPicks().contains(player.getUserID())) continue;
            playerButtons.add(Buttons.gray("fowSetupOrderPick_" + player.getUserID(), player.getUserName()));
        }
        if (playerButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Texts.getBean().render(Msg.of("fow.order.none"), Lang.of(game), game));
            return;
        }
        String msg = Texts.getBean()
                .render(
                        Msg.of("fow.order.seat")
                                .with("seat", state.getManualOrderPicks().size() + 1),
                        Lang.of(game),
                        game);
        MessageHelper.postOrEditWithButtons(event, msg, playerButtons, editInPlace);
    }

    @ButtonHandler("fowSetupOrderPick_")
    static void pickNextInOrder(ButtonInteractionEvent event, Game game, String buttonID) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        String userId = buttonID.replace("fowSetupOrderPick_", "");
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        if (!state.getManualOrderPicks().contains(userId)) {
            state.getManualOrderPicks().add(userId);
        }
        FowSetupWizardService.saveState(game, state);

        if (state.getManualOrderPicks().size() >= seatCandidates(game, state).size()) {
            finalizeOrder(event, game, state, state.getManualOrderPicks());
            state.getManualOrderPicks().clear();
            FowSetupWizardService.saveState(game, state);
            FowSetupWizardService.openOrRefresh(game);
        } else {
            postRemainingPickButtons(event, game, state, true);
        }
    }

    // --- Speaker (independent of seat order) ---

    @ButtonHandler("fowSetupPickSpeaker")
    static void pickSpeaker(ButtonInteractionEvent event, Game game) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        List<Button> playerButtons = new ArrayList<>();
        for (Player player : seatCandidates(game, state)) {
            playerButtons.add(Buttons.gray("fowSetupSpeakerPick_" + player.getUserID(), player.getUserName()));
        }
        if (playerButtons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Texts.getBean().render(Msg.of("fow.order.empty"), Lang.of(game), game));
            return;
        }
        playerButtons.add(Buttons.CANCEL);
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("fow.order.who"), Lang.of(game), game),
                playerButtons);
    }

    @ButtonHandler("fowSetupSpeakerPick_")
    static void resolveSpeakerPick(ButtonInteractionEvent event, Game game, String buttonID) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        Player player = game.getPlayer(buttonID.replace("fowSetupSpeakerPick_", ""));
        if (player == null) return;
        game.setSpeaker(player);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean()
                        .render(Msg.of("fow.order.chosen").with("name", player.getUserName()), Lang.of(game), game));
        FowSetupWizardService.openOrRefresh(game);
    }

    // --- Dice-based order ---

    @ButtonHandler("fowSetupDiceConfig~MDL")
    static void openDiceConfigModal(ButtonInteractionEvent event, Game game) {
        TextInput count = TextInput.create("diceCount", TextInputStyle.SHORT)
                .setPlaceholder(Texts.getBean().render(Msg.of("fow.order.count.placeholder"), Lang.of(game), game))
                .setRequired(true)
                .build();
        TextInput sides = TextInput.create("diceSides", TextInputStyle.SHORT)
                .setPlaceholder(Texts.getBean().render(Msg.of("fow.order.sides.placeholder"), Lang.of(game), game))
                .setRequired(true)
                .build();
        Modal modal = Modal.create(
                        "fowSetupDiceConfigResolve",
                        Texts.getBean().render(Msg.of("fow.order.dice.modalTitle"), Lang.of(game), game))
                .addComponents(
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.order.count.modalLabel"), Lang.of(game), game),
                                count),
                        Label.of(
                                Texts.getBean().render(Msg.of("fow.order.sides.modalLabel"), Lang.of(game), game),
                                sides))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("fowSetupDiceConfigResolve")
    static void resolveDiceConfigModal(ModalInteractionEvent event, Game game) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        int count;
        int sides;
        try {
            count = Integer.parseInt(event.getValue("diceCount").getAsString().trim());
            sides = Integer.parseInt(event.getValue("diceSides").getAsString().trim());
        } catch (NumberFormatException e) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("fow.order.invalid"), Lang.of(game), game));
            return;
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), configureDice(game, count, sides));
        FowSetupWizardService.openOrRefresh(game);
    }

    static String configureDice(Game game, int count, int sides) {
        if (count < 1 || sides < 2) return Texts.getBean().render(Msg.of("fow.order.minimum"), Lang.of(game), game);

        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        state.setDiceCount(count);
        state.setDiceSides(sides);
        state.getDiceRolls().clear();
        FowSetupWizardService.saveState(game, state);

        // One roll button per player's own channel - nobody sees anyone else's roll. If a player's private
        // channel isn't linked, getCorrectChannel() silently falls back to the GM room instead of failing -
        // report that explicitly rather than leaving the GM to wonder why nobody got a button.
        List<String> missingPrivateChannel = new ArrayList<>();
        for (Player player : seatCandidates(game, state)) {
            if (player.getPrivateChannel() == null) {
                missingPrivateChannel.add(player.getUserName());
            }
            MessageHelper.sendMessageToChannelWithButton(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.order.prompt")
                                            .with("count", count)
                                            .with("sides", sides),
                                    Lang.of(game),
                                    game),
                    Buttons.green("fowSetupDiceRoll", Msg.of("fow.order.roll.button"), Lang.of(game)));
        }

        StringBuilder confirmation = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("fow.order.sent")
                                .with("count", seatCandidates(game, state).size()),
                        Lang.of(game),
                        game));
        if (!missingPrivateChannel.isEmpty()) {
            confirmation.append(Texts.getBean()
                    .render(
                            Msg.of("fow.order.private")
                                    .with("count", missingPrivateChannel.size())
                                    .with("players", String.join(", ", missingPrivateChannel)),
                            Lang.of(game),
                            game));
        }
        return confirmation.toString();
    }

    @ButtonHandler("fowSetupDiceRoll")
    static void rollDice(ButtonInteractionEvent event, Game game) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);
        if (state.getDiceCount() == null || state.getDiceSides() == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("fow.order.unconfigured"), Lang.of(game), game));
            return;
        }
        Player player = TestBedService.resolveActingPlayer(
                game, event, game.getPlayer(event.getUser().getId()));
        if (player == null || !player.isRealPlayer()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("fow.order.playersOnly"), Lang.of(game), game));
            return;
        }
        if (state.getDiceRolls().containsKey(player.getUserID())) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.order.already")
                                            .with("roll", state.getDiceRolls().get(player.getUserID())),
                                    Lang.of(game),
                                    game));
            return;
        }

        int total = 0;
        for (int i = 0; i < state.getDiceCount(); i++) {
            total += RandomHelper.current().nextInt(state.getDiceSides()) + 1;
        }
        state.getDiceRolls().put(player.getUserID(), total);
        FowSetupWizardService.saveState(game, state);

        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("fow.order.result").with("roll", total), Lang.of(game), game));

        // The GM's panel only shows rolls when it's redrawn, and rolls land in each player's own private
        // channel where the GM can't see them - so tell the GM room once the last player is in, with the
        // full results, rather than leaving the GM to poll Refresh.
        List<Player> waitingOn = seatCandidates(game, state).stream()
                .filter(p -> !state.getDiceRolls().containsKey(p.getUserID()))
                .toList();
        if (waitingOn.isEmpty()) {
            StringBuilder sb = new StringBuilder(Texts.getBean()
                    .render(
                            Msg.of("fow.order.all")
                                    .with("count", state.getDiceRolls().size()),
                            Lang.of(game),
                            game));
            state.getDiceRolls().entrySet().stream()
                    .sorted(Map.Entry.comparingByValue())
                    .forEach(entry -> {
                        Player rolled = game.getPlayer(entry.getKey());
                        sb.append("> ")
                                .append(rolled == null ? entry.getKey() : rolled.getUserName())
                                .append(": ")
                                .append(entry.getValue())
                                .append('\n');
                    });
            sb.append(Texts.getBean().render(Msg.of("fow.order.resolve"), Lang.of(game), game));
            GMService.sendMessageToGMChannel(game, sb.toString(), true);
        }
        FowSetupWizardService.openOrRefresh(game);
    }

    static final Comparator<Map.Entry<String, Integer>> LOWEST_FIRST = Comparator.comparingInt(Map.Entry::getValue);
    static final Comparator<Map.Entry<String, Integer>> CLOSEST_TO_50 =
            Comparator.comparingInt(e -> Math.abs(e.getValue() - 50));

    @ButtonHandler("fowSetupOrderResolveAsc")
    static void resolveAscending(ButtonInteractionEvent event, Game game) {
        resolveDiceOrder(event, game, LOWEST_FIRST);
    }

    @ButtonHandler("fowSetupOrderResolveMid50")
    static void resolveClosestTo50(ButtonInteractionEvent event, Game game) {
        resolveDiceOrder(event, game, CLOSEST_TO_50);
    }

    private static void resolveDiceOrder(
            ButtonInteractionEvent event, Game game, Comparator<Map.Entry<String, Integer>> comparator) {
        if (!FowSetupWizardService.requireGM(event, game)) return;
        applyDiceOrder(event, game, comparator);
        FowSetupWizardService.openOrRefresh(game);
    }

    static void applyDiceOrder(
            GenericInteractionCreateEvent event, Game game, Comparator<Map.Entry<String, Integer>> comparator) {
        FowSetupWizardState state = FowSetupWizardService.loadState(game);

        List<String> ordered = new ArrayList<>(state.getDiceRolls().entrySet().stream()
                .sorted(comparator)
                .map(Map.Entry::getKey)
                .toList());
        for (Player player : seatCandidates(game, state)) {
            if (!ordered.contains(player.getUserID())) {
                ordered.add(player.getUserID());
            }
        }

        finalizeOrder(event, game, state, ordered);
        state.getDiceRolls().clear();
        state.setDiceCount(null);
        state.setDiceSides(null);
        FowSetupWizardService.saveState(game, state);
    }

    static void finalizeOrder(
            GenericInteractionCreateEvent event, Game game, FowSetupWizardState state, List<String> orderedUserIds) {
        List<User> users = new ArrayList<>();
        for (String userId : orderedUserIds) {
            Player player = game.getPlayer(userId);
            if (player != null && player.getUser() != null) {
                users.add(player.getUser());
            }
        }
        SetOrderService.setPlayerOrder(event, game, users);
    }
}
