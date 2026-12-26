package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumBreakthroughHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.message.MessageHelper;
import ti4.service.info.SecretObjectiveInfoService;

public final class QueuedSecretDraws {

    public sealed interface Outcome permits Draw, Blocker {
        Player player();
    }

    public record Draw(Player player, boolean plausibleDeniability) implements Outcome {}

    public record Blocker(Player player) implements Outcome {}

    private static final Arg.Value IMPERIAL = Arg.model(ModelType.STRATEGY_CARD, "pok8imperial");

    private final Game game;
    private final List<Outcome> outcomes = new ArrayList<>();

    QueuedSecretDraws(Game game) {
        this.game = game;
    }

    void addDraw(Player player, boolean plausibleDeniability) {
        outcomes.add(new Draw(player, plausibleDeniability));
    }

    void addBlocker(Player player) {
        outcomes.add(new Blocker(player));
    }

    public List<Outcome> outcomes() {
        return Collections.unmodifiableList(outcomes);
    }

    public boolean hasDraws() {
        return outcomes.stream().anyMatch(Draw.class::isInstance);
    }

    public void announce() {
        for (Outcome outcome : outcomes) {
            switch (outcome) {
                case Draw draw -> announceDraw(draw);
                case Blocker blocker -> announceBlocker(blocker.player());
            }
        }
    }

    private void announceDraw(Draw draw) {
        Player player = draw.player();
        String message = Msg.of("common.queuedSecret.drew")
                .withPlayer(player, PlayerForm.REPRESENTATION_NO_PING)
                .with("strategyCard", IMPERIAL)
                .with("second", Arg.yesNo(draw.plausibleDeniability()))
                .with("ability", Arg.model(ModelType.ABILITY, "plausible_deniability"))
                .build(game);
        MessageHelper.sendMessageToChannel(
                player.getCardsInfoThread(),
                Msg.of("common.queuedSecret.yours")
                        .withPlayer(player, PlayerForm.REPRESENTATION)
                        .build(game));
        if (player.hasAbility("multitasking")) {
            LunariumAbilityHandler.offerFactionSheetCCButtons(game, player);
        }
        if (player.hasUnlockedBreakthrough("lunariumbt")) {
            LunariumBreakthroughHandler.offerDarkSideExploitationButtons(game, player);
        }
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        if (!game.isFowMode()) {
            repeatInImperialThread(player, message);
        }
    }

    private void announceBlocker(Player player) {
        if (game.isFowMode()) {
            return;
        }
        String message = Msg.of("common.queuedSecret.blocker")
                .withPlayer(player, PlayerForm.UNFOGGED)
                .with("strategyCard", IMPERIAL)
                .build(game);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message);
        repeatInImperialThread(player, message);
    }

    private void repeatInImperialThread(Player player, String message) {
        String imperialThreadName = ButtonHelper.getStratName("imperial", game);
        if (ButtonHelper.getRightStratThread(player, game, imperialThreadName) != null) {
            ButtonHelper.sendMessageToRightStratThread(player, game, message, "imperial");
        }
    }
}
