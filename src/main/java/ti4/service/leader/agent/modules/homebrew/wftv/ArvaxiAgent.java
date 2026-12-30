package ti4.service.leader.agent.modules.homebrew.wftv;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ActionCardHelper.ACStatus;
import ti4.helpers.ButtonHelper;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.leader.agent.AgentLifecycle;
import ti4.service.leader.agent.AgentModule;
import ti4.service.leader.agent.AgentOutcome;
import ti4.service.leader.agent.AgentTargets;
import ti4.service.leader.agent.AgentUse;

public final class ArvaxiAgent extends AgentModule<ArvaxiAgent.Retrieval> {

    static final String ID = "arvaxiagent";
    private static final String LEGACY_PICK_TARGET = "arvaxiAgentPickTarget_";
    private static final String OFFER = "arvaxiAgentOffer_";

    public record Retrieval(int actionCardIndex, Player target) {}

    public ArvaxiAgent() {
        super(ID, "Marik, the Wise, the Arvaxi");
    }

    public static void postAgentOfferButtons(Game game, Player discarder, String acID) {
        if (ActionCardHelper.isSabotageOrShatter(acID)) return;
        Integer acIndex = game.getDiscardActionCards().get(acID);
        if (acIndex == null) return;
        if (isOnDataSkimmer(game, acID)) {
            explainCardWentOnDataSkimmer(game, discarder, acID);
            return;
        }
        if (!isInDiscardPile(game, acID)) return;
        for (Player p : game.getRealPlayers()) {
            if (!p.hasUnexhaustedLeader(ID)) continue;
            String acName = cardNameFor(game, p, acID, Lang.of(p));
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.gray(
                    p.factionButtonChecker() + OFFER + acIndex + "_" + FoWHelper.factionOrColorForButtonId(discarder),
                    useLabel(p, ID, "Arvaxi Agent"),
                    CardEmojis.getACEmoji(game)));
            buttons.add(Buttons.declineDeleteButtons(Lang.of(p)));
            MessageHelper.sendMessageToChannelWithButtons(
                    p.getCardsInfoThread(),
                    Msg.of("homebrew.arvaxi.offer")
                            .withPlayer(p, PlayerForm.UNFOGGED_NO_PING)
                            .with("discarder", discarder.getFactionNameOrColor())
                            .with("card", acName)
                            .build(p),
                    buttons);
        }
    }

    private static void explainCardWentOnDataSkimmer(Game game, Player discarder, String acID) {
        Player ralnel = game.getRealPlayers().stream()
                .filter(p -> p != discarder && p.hasUnlockedBreakthrough("ralnelbt"))
                .findFirst()
                .orElse(null);
        if (ralnel == null) return;
        for (Player p : game.getRealPlayers()) {
            if (!p.hasUnexhaustedLeader(ID) || p == ralnel) continue;
            MessageHelper.sendMessageToChannel(
                    p.getCardsInfoThread(),
                    dataSkimmerNotice(game, p, discarder, ralnel, acID).build(p));
        }
    }

    private static Msg dataSkimmerNotice(Game game, Player arvaxi, Player discarder, Player ralnel, String acID) {
        SupportedLanguage lang = Lang.of(arvaxi);
        if (game.isFowMode()) {
            return Msg.of("homebrew.arvaxi.notInDiscardPile")
                    .withPlayer(arvaxi, PlayerForm.UNFOGGED_NO_PING)
                    .with("card", cardNameFor(game, arvaxi, acID, lang));
        }
        return Msg.of("homebrew.arvaxi.onDataSkimmer")
                .withPlayer(arvaxi, PlayerForm.UNFOGGED_NO_PING)
                .with("discarder", discarder.getFactionNameOrColor())
                .with("card", Mapper.getActionCard(acID).localizedName(lang))
                .with("skimmer", Mapper.getBreakthrough("ralnelbt").localizedName(lang))
                .with("ralnel", ralnel.getFactionNameOrColor());
    }

    @ButtonHandler(OFFER)
    static void chooseTarget(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String stripped = buttonID.replace(OFFER, "");
        int acIndex = Integer.parseInt(StringUtils.substringBefore(stripped, "_"));
        Player discarder = game.getPlayerFromColorOrFaction(StringUtils.substringAfter(stripped, "_"));

        String acID = cardInDiscardPile(game, acIndex);
        if (acID == null) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Msg.of("homebrew.actionCardNoLongerDiscard").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        String acName = cardNameFor(game, player, acID, Lang.of(player));
        List<Button> buttons = new ArrayList<>();
        for (Player target : game.getRealPlayers()) {
            if (target == discarder) continue;
            buttons.add(Buttons.green(
                    ownedButtonId(player, ID, String.valueOf(acIndex), FoWHelper.factionOrColorForButtonId(target)),
                    target.getFactionNameOrColor(),
                    target.fogSafeEmoji()));
        }
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("homebrew.noEligiblePlayersFound").build(game));
            ButtonHelper.deleteMessage(event);
            return;
        }
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("homebrew.arvaxi.choose")
                        .withPlayer(player, PlayerForm.UNFOGGED)
                        .with("card", acName)
                        .build(player),
                buttons);
        ButtonHelper.deleteMessage(event);
    }

    // TODO: drop this once games started before the agent-module migration (2026-10-27) have finished.
    @ButtonHandler(LEGACY_PICK_TARGET)
    static void legacyPickTarget(String buttonID, ButtonInteractionEvent event, Game game, Player player) {
        AgentLifecycle.pressLegacyButton(event, game, player, ID, buttonID.substring(LEGACY_PICK_TARGET.length()));
    }

    @Override
    public Optional<Retrieval> decode(Game game, Player user, String payload) {
        String index = StringUtils.substringBefore(payload, "_");
        if (!StringUtils.isNumeric(index) || index.isEmpty()) {
            return Optional.empty();
        }
        return AgentTargets.player(game, StringUtils.substringAfter(payload, "_"))
                .map(target -> new Retrieval(Integer.parseInt(index), target));
    }

    @Override
    public Optional<String> unusableReason(Game game, Player user, Retrieval retrieval) {
        if (cardInDiscardPile(game, retrieval.actionCardIndex()) == null) {
            return Optional.of("That action card is no longer in the discard pile");
        }
        return Optional.empty();
    }

    @Override
    public Msg exhaustAnnouncement(AgentUse<Retrieval> use) {
        return Msg.of("homebrew.arvaxi.exhausted")
                .with("agent", use.agentName())
                .with("target", use.payload().target().getRepresentationNoPing())
                .with("card", cardName(use.game(), null, use.payload(), Lang.of(use.game())))
                .with("emoji", CardEmojis.getACEmoji(use.game()));
    }

    @Override
    public AgentOutcome resolve(AgentUse<Retrieval> use) {
        Game game = use.game();
        Player target = use.payload().target();
        String acID = ActionCardHelper.getDiscardedAcID(game, use.payload().actionCardIndex());
        String acName =
                acID != null ? Mapper.getActionCard(acID).localizedName(Lang.of(target)) : unnamedCard(Lang.of(target));

        game.pickActionCard(target.getUserID(), use.payload().actionCardIndex());
        ActionCardHelper.sendActionCardInfo(game, target);

        List<Button> spendButtons = ButtonHelper.getExhaustButtonsWithTG(game, target, "inf");
        spendButtons.add(Buttons.doneExhaustingPlanets(Lang.of(target)));
        MessageHelper.sendMessageToChannelWithButtons(
                target.getCardsInfoThread(),
                Msg.of("homebrew.arvaxi.received")
                        .withPlayer(target, PlayerForm.UNFOGGED)
                        .with("agent", use.agentNameFor(target))
                        .with("card", acName)
                        .build(target),
                spendButtons);
        return AgentOutcome.none().deletingPressedMessage();
    }

    private static String cardInDiscardPile(Game game, int acIndex) {
        String acID = ActionCardHelper.getDiscardedAcID(game, acIndex);
        return acID != null && isInDiscardPile(game, acID) ? acID : null;
    }

    private static boolean isOnDataSkimmer(Game game, String acID) {
        return game.getDiscardACStatus().get(acID) == ACStatus.ralnelbt;
    }

    private static boolean isInDiscardPile(Game game, String acID) {
        return game.getDiscardACStatus().get(acID) == null;
    }

    private static String cardName(Game game, Player viewer, Retrieval retrieval, SupportedLanguage language) {
        String acID = ActionCardHelper.getDiscardedAcID(game, retrieval.actionCardIndex());
        return acID != null ? cardNameFor(game, viewer, acID, language) : unnamedCard(language);
    }

    private static String cardNameFor(Game game, Player viewer, String acID, SupportedLanguage language) {
        if (!ActionCardHelper.isDiscardVisible(game, viewer, acID)) return unnamedCard(language);
        return Mapper.getActionCard(acID).localizedName(language);
    }

    private static String unnamedCard(SupportedLanguage language) {
        return Msg.of("homebrew.arvaxi.card").build(language);
    }
}
