package ti4.service.objectives;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.tyris.TyrisLeaderHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.DisplayType;
import ti4.helpers.FoWHelper;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.image.map.MapRenderPipeline;
import ti4.logging.BotLogger;
import ti4.message.EmbedMessages;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.model.SecretObjectiveModel;
import ti4.service.StatusCleanupService;
import ti4.service.emoji.SourceEmojis;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.relic.NeuraloopService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class RevealPublicObjectiveService {

    private static void sendFogObjectiveProgress(Game game, String objectiveId) {
        if (!FoWHelper.isFogQol01(game)) return;
        int threshold = ListPlayerInfoService.getObjectiveThreshold(objectiveId, game);
        PublicObjectiveModel model = Mapper.getPublicObjective(objectiveId);
        if (threshold <= 0 || model == null) return;
        for (Player player : game.getRealPlayers()) {
            int progress =
                    Math.min(ListPlayerInfoService.getPlayerProgressOnObjective(objectiveId, game, player), threshold);
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    player,
                    Msg.of("status.reveal.fogProgress")
                            .with("objective", Arg.model(ModelType.PUBLIC_OBJECTIVE, objectiveId))
                            .with("progress", progress)
                            .with("threshold", threshold));
        }
    }

    private static final int WHITE_COLOR = 0xFFFFFF;

    private static Msg pinged(String key, Game game) {
        return Msg.of(key).with("ping", game.getPing());
    }

    private static void recordRevealed(Game game, Map.Entry<String, Integer> objective, int stage) {
        GameEventService.commit(
                game,
                GameEventType.PUBLIC_OBJECTIVE_REVEALED,
                null,
                Map.of("objectiveId", objective.getKey(), "stage", stage));
    }

    public static void unpinRevealedObjective(Game game, String objectiveKey) {
        PinnedObjectiveMessages.unpin(game, objectiveKey);
    }

    public static void revealS2(Game game, GenericInteractionCreateEvent event) {
        revealS2(game, event, false);
    }

    public static void revealS2(Game game, GenericInteractionCreateEvent event, boolean random) {
        Map.Entry<String, Integer> objective = random ? game.revealStage2Random() : game.revealStage2();
        handleStage2Revealed(game, event, objective);
    }

    /** Reveals a stage 2 objective from the deck itself (ignoring the peekable upcoming objectives). */
    public static void revealS2FromDeck(Game game, GenericInteractionCreateEvent event) {
        handleStage2Revealed(game, event, game.revealStage2FromDeck());
    }

    private static void handleStage2Revealed(
            Game game, GenericInteractionCreateEvent event, Map.Entry<String, Integer> objective) {
        if (objective == null) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), Msg.of("status.reveal.noStage2Left"), game);
            return;
        }

        recordRevealed(game, objective, 2);
        PublicObjectiveModel po = Mapper.getPublicObjective(objective.getKey());
        NeuraloopService.offerInitialNeuraloopChoice(game, objective.getKey());
        for (Player player : game.getRealPlayers()) {
            if (player.hasAbility("rewrite_destiny")) {
                TyrisAbilityHandler.offerRewriteDestiny(game, player, objective.getKey(), 2);
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "tyriscommander")) {
                TyrisLeaderHandler.offerInfantry(game, player);
            }
        }
        var channel = game.getActionsChannel();
        if (game.isLiberationC4Mode()) {
            Integer controlOrdinianIndex = game.revealedIndex(CustomObjective.CONTROL_ORDINIAN);
            if (controlOrdinianIndex == null || controlOrdinianIndex == 0) {
                game.addCustomPO(CustomObjective.CONTROL_ORDINIAN, 2);
                MessageHelper.sendMessageToChannel(
                        channel,
                        pinged("status.reveal.stage2", game).build(game) + "\n"
                                + pinged("status.reveal.controlOrdinian", game).build(game));
                EmbedBuilder control = new EmbedBuilder();
                control.setTitle(SourceEmojis.Codex + "__**Control Ordinian**__");
                control.setDescription("Control Ordinian.");
                control.setColor(WHITE_COLOR);
                EmbedMessages.create(channel, List.of(po.getRepresentationEmbed(Lang.of(game)), control.build()))
                        .queue(PinnedObjectiveMessages.pinAndRemember(game, objective.getKey()));
            } else {
                MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.stage2", game), game);
                EmbedMessages.create(channel, po.getRepresentationEmbed(Lang.of(game)))
                        .queue(PinnedObjectiveMessages.pinAndRemember(game, objective.getKey()));
            }
        } else {
            EmbedMessages.create(channel, po.getRepresentationEmbed(Lang.of(game)))
                    .queue(PinnedObjectiveMessages.pinAndRemember(game, objective.getKey()));
        }

        if (!"status".equalsIgnoreCase(game.getPhaseOfGame())) {
            if (!game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        channel, ListPlayerInfoService.representScoring(game, objective.getKey(), 0));
            }
            sendFogObjectiveProgress(game, objective.getKey());
            return;
        }
        // first do cleanup if necessary
        int playersWithSCs = 0;
        for (Player player : game.getRealPlayers()) {
            if (player.getSCs() != null
                    && !player.getSCs().isEmpty()
                    && !player.getSCs().contains(0)) {
                playersWithSCs++;
            }
        }

        if (playersWithSCs > 0) {
            StatusCleanupService.runStatusCleanup(game);
            if (!game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        channel, ListPlayerInfoService.representScoring(game, objective.getKey(), 0));
            }
            sendFogObjectiveProgress(game, objective.getKey());
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), pinged("status.reveal.cleanupRun", game), game);
            if (!game.isFowMode()) {
                DisplayType displayType = DisplayType.map;
                MapRenderPipeline.queue(
                        game,
                        event,
                        displayType,
                        fileUpload -> MessageHelper.sendFileUploadToChannel(game.getActionsChannel(), fileUpload));
            }
        }
    }

    public static void revealTwoStage2(Game game, MessageChannel channel) {
        Map.Entry<String, Integer> objective1 = game.revealStage2();
        Map.Entry<String, Integer> objective2 = game.revealStage2();
        recordRevealed(game, objective1, 2);
        recordRevealed(game, objective2, 2);

        PublicObjectiveModel po1 = Mapper.getPublicObjective(objective1.getKey());
        PublicObjectiveModel po2 = Mapper.getPublicObjective(objective2.getKey());

        NeuraloopService.offerInitialNeuraloopChoice(game, objective1.getKey());
        NeuraloopService.offerInitialNeuraloopChoice(game, objective2.getKey());

        MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.twoStage2", game), game);
        EmbedMessages.create(
                        channel,
                        List.of(po1.getRepresentationEmbed(Lang.of(game)), po2.getRepresentationEmbed(Lang.of(game))))
                .queue(PinnedObjectiveMessages.pinAndRemember(game, objective1.getKey(), objective2.getKey()));

        int maxSCsPerPlayer;
        if (game.getRealPlayers().isEmpty()) {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getPlayers().size());
        } else {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getRealPlayers().size());
        }

        if (maxSCsPerPlayer == 0) maxSCsPerPlayer = 1;

        if (game.getRealPlayers().size() == 1) {
            maxSCsPerPlayer = 1;
        }
        game.setStrategyCardsPerPlayer(maxSCsPerPlayer);
    }

    public static void revealSO(Game game, MessageChannel channel) {
        Map.Entry<String, Integer> objective = game.revealSecretObjective();
        NeuraloopService.offerInitialNeuraloopChoice(game, objective.getKey());

        SecretObjectiveModel po = Mapper.getSecretObjective(objective.getKey());
        if (po == null) {
            Map<String, String> sos = Mapper.getSecretObjectivesJustNames();
            for (Map.Entry<String, String> entry : sos.entrySet()) {
                if (entry.getValue().equalsIgnoreCase(objective.getKey())
                        && Mapper.getSecretObjective(entry.getKey()).getSource().isOfficial()) {
                    po = Mapper.getSecretObjective(entry.getKey());
                }
            }
        }
        MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.secretToPublic", game), game);
        if (po != null) {
            EmbedMessages.create(channel, List.of(po.getRepresentationEmbed(Lang.of(game))))
                    .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
        }
    }

    public String revealS1(Game game, GenericInteractionCreateEvent event) {
        return revealS1(game, event, false);
    }

    public String revealS1(Game game, GenericInteractionCreateEvent event, boolean random) {
        Map.Entry<String, Integer> objective = random ? game.revealStage1Random() : game.revealStage1();
        return handleStage1Revealed(game, event, objective);
    }

    /** Reveals a stage 1 objective from the deck itself (ignoring the peekable upcoming objectives). */
    public String revealS1FromDeck(Game game, GenericInteractionCreateEvent event) {
        return handleStage1Revealed(game, event, game.revealStage1FromDeck());
    }

    private String handleStage1Revealed(
            Game game, GenericInteractionCreateEvent event, Map.Entry<String, Integer> objective) {
        if (objective == null) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), Msg.of("status.reveal.noStage1Left"), game);
            return null;
        }

        recordRevealed(game, objective, 1);
        PublicObjectiveModel po = Mapper.getPublicObjective(objective.getKey());
        var channel = game.getActionsChannel();
        MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.stage1", game), game);
        EmbedMessages.create(channel, po.getRepresentationEmbed(Lang.of(game)))
                .queue(PinnedObjectiveMessages.pinAndRemember(game, objective.getKey()));
        NeuraloopService.offerInitialNeuraloopChoice(game, objective.getKey());
        for (Player player : game.getRealPlayers()) {
            if (player.hasAbility("rewrite_destiny")) {
                TyrisAbilityHandler.offerRewriteDestiny(game, player, objective.getKey(), 1);
            }
            if (game.playerHasLeaderUnlockedOrAlliance(player, "tyriscommander")) {
                TyrisLeaderHandler.offerInfantry(game, player);
            }
        }
        if (!"status".equalsIgnoreCase(game.getPhaseOfGame())) {
            if (!game.isFowMode() && !Objects.equals(objective.getKey(), Constants.IMPERIUM_REX_ID)) {
                MessageHelper.sendMessageToChannel(
                        channel, ListPlayerInfoService.representScoring(game, objective.getKey(), 0));
            }
            sendFogObjectiveProgress(game, objective.getKey());
            return objective.getKey();
        }
        // first do cleanup if necessary
        int playersWithSCs = 0;
        for (Player player : game.getRealPlayers()) {
            if (player.getSCs() != null
                    && !player.getSCs().isEmpty()
                    && !player.getSCs().contains(0)) {
                playersWithSCs++;
            }
        }

        if (playersWithSCs > 0) {
            StatusCleanupService.runStatusCleanup(game);
            if (!game.isFowMode() && !Objects.equals(objective.getKey(), Constants.IMPERIUM_REX_ID)) {
                MessageHelper.sendMessageToChannel(
                        channel, ListPlayerInfoService.representScoring(game, objective.getKey(), 0));
            }
            sendFogObjectiveProgress(game, objective.getKey());
            MessageHelper.sendMessageToChannel(
                    game.getMainGameChannel(), pinged("status.reveal.cleanupTime", game), game);
            if (!game.isFowMode()) {
                MapRenderPipeline.queue(
                        game,
                        event,
                        DisplayType.map,
                        fileUpload -> MessageHelper.sendFileUploadToChannel(game.getActionsChannel(), fileUpload));
            }
        }

        return objective.getKey();
    }

    public static void revealTwoStage1(Game game) {
        Map.Entry<String, Integer> objective1 = game.revealStage1();
        Map.Entry<String, Integer> objective2 = game.revealStage1();
        recordRevealed(game, objective1, 1);
        recordRevealed(game, objective2, 1);

        PublicObjectiveModel po1 = Mapper.getPublicObjective(objective1.getKey());
        PublicObjectiveModel po2 = Mapper.getPublicObjective(objective2.getKey());
        var channel = game.getActionsChannel();
        if (game.isLiberationC4Mode()) {
            MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.twoStage1.liberation", game), game);
            EmbedBuilder liberate = new EmbedBuilder();
            liberate.setTitle(SourceEmojis.Codex + "__**Liberate Ordinian**__");
            liberate.setDescription("Win a combat against the Nekro Virus.");
            liberate.setColor(WHITE_COLOR);
            EmbedMessages.create(
                            channel,
                            List.of(
                                    po1.getRepresentationEmbed(Lang.of(game)),
                                    po2.getRepresentationEmbed(Lang.of(game)),
                                    liberate.build()))
                    .queue(PinnedObjectiveMessages.pinAndRemember(game, objective1.getKey(), objective2.getKey()));
        } else {
            MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.twoStage1", game), game);
            EmbedMessages.create(
                            channel,
                            List.of(
                                    po1.getRepresentationEmbed(Lang.of(game)),
                                    po2.getRepresentationEmbed(Lang.of(game))))
                    .queue(PinnedObjectiveMessages.pinAndRemember(game, objective1.getKey(), objective2.getKey()));
        }

        int maxSCsPerPlayer;
        if (game.getRealPlayers().isEmpty()) {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getPlayers().size());
        } else {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getRealPlayers().size());
        }

        if (maxSCsPerPlayer == 0) maxSCsPerPlayer = 1;

        if (game.getRealPlayers().size() == 1) {
            maxSCsPerPlayer = 1;
        }
        game.setStrategyCardsPerPlayer(maxSCsPerPlayer);
    }

    public static void revealAllObjectives(Game game) {
        SupportedLanguage language = Lang.of(game);
        var channel = game.getMainGameChannel();
        Map.Entry<String, Integer> objective1 = game.revealStage1();
        Map.Entry<String, Integer> objective2 = game.revealStage1();
        Map.Entry<String, Integer> objective3 = game.revealStage1();
        Map.Entry<String, Integer> objective4 = game.revealStage1();
        Map.Entry<String, Integer> objective6 = game.revealStage2();
        Map.Entry<String, Integer> objective7 = game.revealStage2();
        Map.Entry<String, Integer> objective8 = game.revealStage2();
        Map.Entry<String, Integer> objective9 = game.revealStage2();
        PublicObjectiveModel po1 = Mapper.getPublicObjective(objective1.getKey());
        PublicObjectiveModel po2 = Mapper.getPublicObjective(objective2.getKey());
        PublicObjectiveModel po3 = Mapper.getPublicObjective(objective3.getKey());
        PublicObjectiveModel po4 = Mapper.getPublicObjective(objective4.getKey());
        PublicObjectiveModel po6 = Mapper.getPublicObjective(objective6.getKey());
        PublicObjectiveModel po7 = Mapper.getPublicObjective(objective7.getKey());
        PublicObjectiveModel po8 = Mapper.getPublicObjective(objective8.getKey());
        PublicObjectiveModel po9 = Mapper.getPublicObjective(objective9.getKey());
        if (game.getPublicObjectives1Peekable().isEmpty()) {
            MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.allRevealed", game), game);
            EmbedMessages.create(
                            channel,
                            List.of(
                                    po1.getRepresentationEmbed(language),
                                    po2.getRepresentationEmbed(language),
                                    po3.getRepresentationEmbed(language),
                                    po4.getRepresentationEmbed(language),
                                    po6.getRepresentationEmbed(language),
                                    po7.getRepresentationEmbed(language),
                                    po8.getRepresentationEmbed(language),
                                    po9.getRepresentationEmbed(language)))
                    .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));

        } else {
            Map.Entry<String, Integer> objective5 = game.revealStage1();
            Map.Entry<String, Integer> objective10 = game.revealStage2();
            PublicObjectiveModel po5 = Mapper.getPublicObjective(objective5.getKey());
            PublicObjectiveModel po10 = Mapper.getPublicObjective(objective10.getKey());
            MessageHelper.sendMessageToChannel(channel, pinged("status.reveal.allRevealed", game), game);
            EmbedMessages.create(
                            channel,
                            List.of(
                                    po1.getRepresentationEmbed(language),
                                    po2.getRepresentationEmbed(language),
                                    po3.getRepresentationEmbed(language),
                                    po4.getRepresentationEmbed(language),
                                    po5.getRepresentationEmbed(language),
                                    po6.getRepresentationEmbed(language),
                                    po7.getRepresentationEmbed(language),
                                    po8.getRepresentationEmbed(language),
                                    po9.getRepresentationEmbed(language),
                                    po10.getRepresentationEmbed(language)))
                    .queue(m -> m.pin().queue(Consumers.nop(), BotLogger::catchRestError));
        }

        int maxSCsPerPlayer;
        if (game.getRealPlayers().isEmpty()) {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getPlayers().size());
        } else {
            maxSCsPerPlayer =
                    game.getSCList().size() / Math.max(1, game.getRealPlayers().size());
        }

        if (maxSCsPerPlayer == 0) maxSCsPerPlayer = 1;

        if (game.getRealPlayers().size() == 1) {
            maxSCsPerPlayer = 1;
        }
        game.setStrategyCardsPerPlayer(maxSCsPerPlayer);
    }
}
