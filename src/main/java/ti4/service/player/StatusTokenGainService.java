package ti4.service.player;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.DoneButtonKind;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.ObsidianPromissoryHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Helper;
import ti4.helpers.PromissoryNoteHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.abilities.MahactTokenService;

@UtilityClass
public class StatusTokenGainService {

    private static final int BASE_GAIN = 2;
    private static final String CYBERNETIC_ENHANCEMENTS = "ce";
    private static final String STATE_KEY = "statusTokenGainStateFor";
    private static final String NOTE_PLAYED_KEY = "statusTokenGainNotePlayedFor";
    private static final String BASELINE_KEY = "originalCCsFor";

    enum State {
        NONE,
        PENDING,
        OPEN,
        SET_BY_COMMAND,
        DONE
    }

    public record AllowedGain(int min, int max, String reasons) {
        public boolean allows(int netGain) {
            return netGain >= min && netGain <= max;
        }

        boolean isStandard() {
            return min == BASE_GAIN && max == BASE_GAIN;
        }
    }

    public static void startStatusHomework(Game game) {
        for (Player player : game.getRealPlayers()) {
            setState(game, player, State.PENDING);
            game.removeStoredValue(NOTE_PLAYED_KEY + player.getFaction());
        }
    }

    public static void openRedistribution(Game game, Player player) {
        State state = storedState(game, player);
        if (!isGainingForStatusPhase(game, state)) {
            game.removeStoredValue(STATE_KEY + player.getFaction());
            rememberCurrentTokens(game, player);
            return;
        }
        if (state == State.OPEN) return;
        rememberCurrentTokens(game, player);
        if (state == State.NONE || state == State.PENDING) {
            setState(game, player, State.OPEN);
        }
    }

    private static boolean isGainingForStatusPhase(Game game, State state) {
        if (isStatusHomework(game)) return true;
        boolean stillOwedTokens = state == State.PENDING || state == State.OPEN;
        return stillOwedTokens && !game.getPhaseOfGame().contains("action");
    }

    public static AllowedGain allowedGain(Game game, Player player) {
        if (storedState(game, player) == State.DONE) return new AllowedGain(0, 0, "");

        SupportedLanguage language = Lang.of(game);
        List<String> reasons = new ArrayList<>();
        if (player.hasAbility("versatile")) {
            reasons.add("**" + Mapper.getAbility("versatile").localizedName(language) + "**");
        }
        if (player.hasTech("hm")) {
            reasons.add(technologyName("hm", language));
        }
        if (player.hasTech("tf-inheritancesystems")) {
            reasons.add(technologyName("tf-inheritancesystems", language));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "ardentiacommander")) {
            reasons.add(Msg.of("common.tokens.commander").build(language));
        }
        boolean notePlayed = hasPlayedCyberneticEnhancements(game, player);
        if (notePlayed) {
            reasons.add(promissoryNoteName(CYBERNETIC_ENHANCEMENTS, language));
        }
        int guaranteedGain = BASE_GAIN + reasons.size();

        int optionalGain = 0;
        if (!notePlayed && holdsCyberneticEnhancements(player)) {
            optionalGain = 1;
            reasons.add(Msg.of("common.tokens.status.optional")
                    .with("source", Arg.raw(promissoryNoteName(CYBERNETIC_ENHANCEMENTS, language)))
                    .build(language));
        }

        int loss = 0;
        if (losesOwnTokenToMalevolency(player)) {
            loss = 1;
            reasons.add(promissoryNoteName("malevolency", language));
        }

        int available = tokensAvailableToGain(game, player);
        if (available < guaranteedGain + optionalGain) {
            reasons.add(Msg.of("common.tokens.status.reinforcements")
                    .with("count", available)
                    .build(language));
        }
        return new AllowedGain(
                Math.min(guaranteedGain, available) - loss,
                Math.min(guaranteedGain + optionalGain, available) - loss,
                String.join(", ", reasons));
    }

    private static int tokensAvailableToGain(Game game, Player player) {
        if (!game.isCcNPlasticLimit()) return Integer.MAX_VALUE;
        int usedBeforeGaining = Helper.getCCCount(game, player.getColor()) - netGain(game, player);
        return Math.max(0, player.getCommandTokenLimit() - usedBeforeGaining);
    }

    public static boolean refusesIncrease(ButtonInteractionEvent event, Game game, Player player) {
        if (!isRedistributionMessage(event) || !isEnforced(game, player)) return false;
        AllowedGain allowed = allowedGain(game, player);
        if (netGain(game, player) < allowed.max()) return false;
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                Msg.of("common.tokens.status.tooMany")
                        .with("count", allowed.max())
                        .build(game));
        return true;
    }

    public static boolean refusesToFinish(ButtonInteractionEvent event, Game game, Player player) {
        if (!isEnforced(game, player)) return false;
        AllowedGain allowed = allowedGain(game, player);
        int netGain = netGain(game, player);
        if (allowed.allows(netGain)) return false;
        MessageHelper.sendEphemeralMessageToEventChannel(
                event,
                Msg.of("common.tokens.status.wrongTotal")
                        .with("gain", netGain)
                        .with("min", allowed.min())
                        .with("max", allowed.max())
                        .with("isRange", Arg.yesNo(allowed.min() != allowed.max()))
                        .with("hasReasons", Arg.yesNo(!allowed.reasons().isEmpty()))
                        .with("reasons", Arg.raw(allowed.reasons()))
                        .build(game));
        return true;
    }

    public static boolean refusesReadyForNextPhase(ButtonInteractionEvent event, Game game, Player player) {
        if (!stillOwesTokenGain(game, player)) return false;
        MessageHelper.sendEphemeralMessageToEventChannel(
                event, Msg.of("common.tokens.status.unfinished").build(game));
        return true;
    }

    static boolean stillOwesTokenGain(Game game, Player player) {
        State state = storedState(game, player);
        return state == State.PENDING || state == State.OPEN;
    }

    public static void finish(ButtonInteractionEvent event, Game game, Player player) {
        State state = effectiveState(game, player);
        if (state == State.NONE || state == State.DONE) return;

        AllowedGain allowed = allowedGain(game, player);
        boolean usesNote = state != State.SET_BY_COMMAND
                && allowed.min() != allowed.max()
                && netGain(game, player) == allowed.max();
        setState(game, player, State.DONE);
        rememberCurrentTokens(game, player);

        if (ObsidianPromissoryHandler.losesFleetTokenToMalevolency(player)
                && !player.getMahactCC().isEmpty()) {
            MahactTokenService.removeFleetCC(
                    game,
                    player,
                    Msg.of("common.mahactTokens.reason.malevolency")
                            .with("note", Arg.model(ModelType.PROMISSORY_NOTE, "malevolency")));
        }
        if (usesNote) {
            PromissoryNoteHelper.resolvePNPlay(CYBERNETIC_ENHANCEMENTS, player, game, event);
        }
    }

    public static void sendGainSummary(Game game, Player player) {
        State state = effectiveState(game, player);
        if (state == State.NONE || state == State.SET_BY_COMMAND) return;
        if (ObsidianPromissoryHandler.losesFleetTokenToMalevolency(player)
                && !player.getMahactCC().isEmpty()) {
            ObsidianPromissoryHandler.sendMahactFleetTokenReminder(player);
        }
        AllowedGain allowed = allowedGain(game, player);
        if (allowed.isStandard()) return;
        String key = state == State.DONE ? "common.tokens.status.alreadyGained" : "common.tokens.expected";
        MessageHelper.sendMessageToChannel(
                game.isFowMode() ? player.getPrivateChannel() : player.getCardsInfoThread(),
                Msg.of(key)
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("count", allowed.max())
                        .with("reasons", Arg.raw(allowed.reasons()))
                        .build(game));
    }

    public static void recordTokensSetByCommand(Game game, Player player) {
        if (stillOwesTokenGain(game, player)) {
            setState(game, player, State.SET_BY_COMMAND);
        }
    }

    public static void recordPromissoryNotePlayed(Game game, Player player, String noteId) {
        if (CYBERNETIC_ENHANCEMENTS.equalsIgnoreCase(noteId) && stillOwesTokenGain(game, player)) {
            game.setStoredValue(NOTE_PLAYED_KEY + player.getFaction(), "true");
        }
    }

    private static boolean isEnforced(Game game, Player player) {
        State state = effectiveState(game, player);
        return (state == State.OPEN || state == State.DONE) && !keepsTokensOutsidePools(player);
    }

    private static boolean keepsTokensOutsidePools(Player player) {
        return player.hasAbility("multitasking");
    }

    private static State effectiveState(Game game, Player player) {
        State state = storedState(game, player);
        return state == State.NONE && isStatusHomework(game) ? State.OPEN : state;
    }

    static State storedState(Game game, Player player) {
        String stored = game.getStoredValue(STATE_KEY + player.getFaction());
        return stored.isEmpty() ? State.NONE : State.valueOf(stored);
    }

    private static void setState(Game game, Player player, State state) {
        game.setStoredValue(STATE_KEY + player.getFaction(), state.name());
    }

    private static void rememberCurrentTokens(Game game, Player player) {
        game.setStoredValue(BASELINE_KEY + player.getFaction(), player.getCCRepresentation());
    }

    private static int netGain(Game game, Player player) {
        String baseline = game.getStoredValue(BASELINE_KEY + player.getFaction());
        return baseline.isEmpty() ? 0 : ButtonHelper.checkNetGain(player, baseline);
    }

    private static boolean isStatusHomework(Game game) {
        return "statusHomework".equalsIgnoreCase(game.getPhaseOfGame());
    }

    private static boolean isRedistributionMessage(ButtonInteractionEvent event) {
        return event.getMessage().getComponentTree().findAll(Button.class).stream()
                .anyMatch(button -> DoneButtonKind.REDISTRIBUTING_CC.isKindOf(button.getCustomId()));
    }

    private static boolean holdsCyberneticEnhancements(Player player) {
        return player.getPromissoryNotes().containsKey(CYBERNETIC_ENHANCEMENTS)
                && !player.ownsPromissoryNote(CYBERNETIC_ENHANCEMENTS);
    }

    private static boolean hasPlayedCyberneticEnhancements(Game game, Player player) {
        return !game.getStoredValue(NOTE_PLAYED_KEY + player.getFaction()).isEmpty();
    }

    private static boolean losesOwnTokenToMalevolency(Player player) {
        return ObsidianPromissoryHandler.losesFleetTokenToMalevolency(player)
                && player.getMahactCC().isEmpty();
    }

    private static String technologyName(String id, SupportedLanguage language) {
        return "_" + Mapper.getTech(id).localizedName(language) + "_";
    }

    private static String promissoryNoteName(String id, SupportedLanguage language) {
        return "_" + Mapper.getPromissoryNote(id).localizedName(language) + "_";
    }
}
