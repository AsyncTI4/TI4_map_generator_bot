package ti4.helpers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.lunarium.LunariumLeaderHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.SecretObjectiveModel;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.fow.FowScoringStatusService;
import ti4.service.fow.GMService;
import ti4.service.game.EndedGameScoringGuardService;
import ti4.service.info.KnownCardsService;
import ti4.service.info.KnownCardsService.KnownCardType;
import ti4.service.info.ListPlayerInfoService;
import ti4.service.info.SecretObjectiveInfoService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.leader.HeroUnlockCheckService;
import ti4.service.leader.UnlockLeaderService;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.SecretsOnlyService;
import ti4.service.objectives.fog.FogSecrets;

@UtilityClass
public class SecretObjectiveHelper {

    public static boolean scoreSO(
            GenericInteractionCreateEvent event, Game game, Player player, int soID, MessageChannel channel) {
        if (EndedGameScoringGuardService.sendPromptIfGameEnded(game, channel)) {
            return false;
        }
        if (game.isSecretsOnlyMode() && SecretsOnlyService.hasAlreadyScored(player, soID)) {
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("status.secret.duplicate"), Lang.of(game), game));
            return false;
        }
        SecretObjectiveModel scoring = player.getSecret(soID);
        Set<String> alreadyScoredSO = new HashSet<>(player.getSecretsScored().keySet());
        boolean scored = game.scoreSecretObjective(player.getUserID(), soID);
        if (!scored) {
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("status.secret.missing"), Lang.of(game), game));
            return false;
        }
        if (game.isSecretsOnlyMode() && scoring != null) {
            SecretsOnlyService.recordScore(game, player, scoring.getAlias());
        }

        StringBuilder message = new StringBuilder(Texts.getBean()
                        .render(
                                Msg.of("status.secret.scored").with("player", player.getRepresentation()),
                                Lang.of(game),
                                game)
                + " ");
        for (Map.Entry<String, Integer> entry : player.getSecretsScored().entrySet()) {
            if (alreadyScoredSO.contains(entry.getKey())) {
                continue;
            }
            StatusHelper.recordObjectiveScored(game, player, entry.getKey(), "SECRET");
            if (ListPlayerInfoService.getObjectiveThreshold(entry.getKey(), game) > 0
                    && !FogSecrets.isFogSecret(game, entry.getKey())) {
                message.append(SecretObjectiveInfoService.getSecretObjectiveRepresentationNoNewLine(
                        entry.getKey(), Lang.of(game)));
                message.append(" (")
                        .append(ListPlayerInfoService.getPlayerProgressOnObjective(entry.getKey(), game, player))
                        .append('/')
                        .append(ListPlayerInfoService.getObjectiveThreshold(entry.getKey(), game))
                        .append(")\n");
            } else {
                message.append(
                        SecretObjectiveInfoService.getSecretObjectiveRepresentation(entry.getKey(), Lang.of(game)));
            }
            boolean zealous = false;
            String leader = "";
            if (game.isZealousOrthodoxyMode()
                    && !game.hasScoredEntry(CustomObjective.ZEALOUS_ORTHODOXY)
                    && player.getSecretsScored().size() == 2) {
                zealous = true;
                int poIndex = game.addCustomPO(CustomObjective.ZEALOUS_ORTHODOXY, 1);
                game.scorePublicObjective(player.getUserID(), poIndex);
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("status.secret.zealous").with("player", player.getRepresentation()),
                                        Lang.of(game),
                                        game));
                for (Leader leaderP : player.getLeaders()) {
                    if (leaderP.getId().contains("commander")) {
                        leader = leaderP.getId();
                        if (leaderP.isLocked()) {
                            UnlockLeaderService.unlockLeader(leader, game, player);
                            game.addFakeCommander(leader);
                        }
                        break;
                    }
                }
            }
            for (Player p2 : game.getRealPlayers()) {
                if (p2 == player) {
                    continue;
                }
                if (zealous && !leader.isEmpty()) {
                    p2.addLeader(leader);
                    UnlockLeaderService.unlockLeader(leader, game, p2);
                }
                if (p2.hasLeaderUnlocked("tnelishero")) {
                    List<Button> buttons = new ArrayList<>();
                    String soStringID = entry.getKey();
                    buttons.add(Buttons.green(
                            "tnelisHeroAttach_" + soStringID,
                            Msg.of("status.secret.attach.button")
                                    .with(
                                            "name",
                                            Mapper.getSecretObjective(soStringID)
                                                    .localizedName(Lang.of(game))),
                            Lang.of(game)));
                    buttons.add(Buttons.declineDeleteButtons(Lang.of(game)));
                    String msg = Texts.getBean()
                            .render(
                                    Msg.of("status.secret.tnelis")
                                            .with("player", p2.getRepresentationUnfogged())
                                            .with(
                                                    "name",
                                                    Mapper.getSecretObjective(soStringID)
                                                            .localizedName(Lang.of(game))),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
                }
            }
            if (game.getPhaseOfGame().toLowerCase().contains("status")
                    && Mapper.getSecretObjective(entry.getKey()) != null) {
                game.setStoredValue(
                        player.getFaction() + "round" + game.getRound() + "SO",
                        Mapper.getSecretObjective(entry.getKey()).getName());
                FowScoringStatusService.refresh(game, player);
            }
            if (game.getPhaseOfGame().toLowerCase().contains("action")
                    && Mapper.getSecretObjective(entry.getKey()) != null
                    && Mapper.getSecretObjective(entry.getKey())
                            .getPhase()
                            .toLowerCase()
                            .contains("action")
                    && !game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        "## " + game.getPing() + ", a player has scored an Action Phase secret objective.");
            }
            if (Mapper.getSecretObjective(entry.getKey()) != null
                    && Mapper.getSecretObjective(entry.getKey())
                            .getPhase()
                            .toLowerCase()
                            .contains("agenda")
                    && !game.isFowMode()) {
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        "## " + game.getPing() + ", a player has scored an Agenda Phase secret objective.");
            }
            if ("dhw".equalsIgnoreCase(entry.getKey())) { // destroy heretical works
                if (player.getCrf() + player.getHrf() + player.getIrf() + player.getUrf() == 2
                        && !TheodisiMonumentsHandler.hasAsterithFragmentChoice(game, player)) {
                    List<String> playerFragments = player.getFragments();
                    List<String> fragmentsToPurge = new ArrayList<>(playerFragments);
                    StringBuilder fragments = new StringBuilder();
                    for (String fragId : fragmentsToPurge) {
                        player.removeFragment(fragId);
                        game.setNumberOfPurgedFragments(game.getNumberOfPurgedFragments() + 1);
                        if (fragId.startsWith("supermassive")) {
                            ButtonHelperExplore.offerSupermassiveFragmentGainIfApplicable(game, player, event, fragId);
                        }
                        switch (fragId) {
                            case "crf1", "crf2", "crf3", "crf4", "crf5", "crf6", "crf7", "crf8", "crf9" ->
                                fragments.append(" " + ExploreEmojis.CFrag);
                            case "hrf1", "hrf2", "hrf3", "hrf4", "hrf5", "hrf6", "hrf7" ->
                                fragments.append(" " + ExploreEmojis.HFrag);
                            case "irf1", "irf2", "irf3", "irf4", "irf5" -> fragments.append(" " + ExploreEmojis.IFrag);
                            case "urf1", "urf2", "urf3" -> fragments.append(" " + ExploreEmojis.UFrag);
                            default -> fragments.append(' ').append(fragId);
                        }
                    }
                    StonebornAbilityHandler.offerFragmentumTokenPlacement(game, player, event, fragmentsToPurge);
                    CommanderUnlockCheckService.checkAllPlayersInGame(game, "lanefir");
                    String message2 = Texts.getBean()
                            .render(
                                    Msg.of("status.secret.purged")
                                            .with("player", player.getRepresentation())
                                            .with("icons", fragments.toString()),
                                    Lang.of(game),
                                    game);
                    MessageHelper.sendMessageToChannel(player.getCorrectChannel(), message2);
                } else {
                    String factionChecker = player.factionButtonChecker();
                    List<Button> purgeFragButtons = new ArrayList<>();
                    if (ButtonHelperExplore.getNormalFragmentCount(player, Constants.CULTURAL) > 0) {
                        Button transact = Buttons.blue(
                                factionChecker + "purge_Frags_CRF_1",
                                Msg.of("status.secret.cultural.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(player, Constants.INDUSTRIAL) > 0) {
                        Button transact = Buttons.green(
                                factionChecker + "purge_Frags_IRF_1",
                                Msg.of("status.secret.industrial.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(player, Constants.HAZARDOUS) > 0) {
                        Button transact = Buttons.red(
                                factionChecker + "purge_Frags_HRF_1",
                                Msg.of("status.secret.hazardous.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    if (ButtonHelperExplore.getNormalFragmentCount(player, Constants.FRONTIER) > 0) {
                        Button transact = Buttons.gray(
                                factionChecker + "purge_Frags_URF_1",
                                Msg.of("status.secret.frontier.button"),
                                Lang.of(game));
                        purgeFragButtons.add(transact);
                    }
                    purgeFragButtons.addAll(
                            ButtonHelperExplore.getSupermassiveFragmentPurgeButtons(player, factionChecker));
                    purgeFragButtons.addAll(
                            TheodisiMonumentsHandler.getAsterithPurgeButtons(game, player, purgeFragButtons));
                    Button transact2 = Buttons.green(
                            factionChecker + "deleteButtons", Msg.of("status.secret.finish.button"), Lang.of(game));
                    purgeFragButtons.add(transact2);

                    MessageHelper.sendMessageToChannelWithButtons(
                            player.getCorrectChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("status.secret.purge")
                                                    .with("player", player.getRepresentationUnfogged()),
                                            Lang.of(game),
                                            game),
                            purgeFragButtons);
                }
            } else if ("fsn".equalsIgnoreCase(entry.getKey())) { // form a spy network
                String msg = Texts.getBean()
                        .render(
                                Msg.of("status.secret.discard").with("player", player.getRepresentationUnfogged()),
                                Lang.of(game),
                                game);
                List<Button> buttons = ActionCardHelper.getDiscardActionCardButtonsWithSuffix(player, "retain");
                MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
            }
        }
        if (game.isSecretsOnlyMode()) {
            message.append(Texts.getBean().render(Msg.of("status.secret.shuffled"), Lang.of(game), game));
        }
        if (event != null
                && channel.getName().equalsIgnoreCase(event.getChannel().getName())) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), message.toString());
        } else {
            MessageHelper.sendMessageToChannel(channel, message.toString());
        }

        // FoW logic, specific for players with visilibty, generic for the rest
        if (game.isFowMode()) {
            FoWHelper.pingPlayersDifferentMessages(
                    game,
                    event,
                    player,
                    message.toString(),
                    Texts.getBean().render(Msg.of("status.secret.changed"), Lang.of(game), game));
            MessageHelper.sendMessageToChannel(
                    channel, Texts.getBean().render(Msg.of("status.secret.notified"), Lang.of(game), game));
        }
        String headerText = player.getRepresentation();
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, headerText);
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        HeroUnlockCheckService.checkIfHeroUnlocked(game, player);
        if (player.hasAbility("dark_purpose")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.secret.dark").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
            List<Button> buttons = ButtonHelper.getGainCCButtons(player);
            String message2 = Texts.getBean()
                    .render(
                            Msg.of("status.secret.tokens")
                                    .with("player", player.getRepresentationUnfogged())
                                    .with("tokens", player.getCCRepresentation()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }

        if (player.hasTech("tf-plausibled") || player.hasAbility("plausible_deniability_br")) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.green(
                    "non_sc_draw_so", Msg.of("status.secret.draw.button"), Lang.of(game), CardEmojis.SecretObjective));
            buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.secret.plausible").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game),
                    buttons);
        }
        if (game.isMuaatManiaMode()) {
            ButtonHelper.offerMMBoon(player, game);
        }
        if (player.hasTech("tf-yinascendant")) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.secret.yin").with("player", player.getRepresentation()),
                                    Lang.of(game),
                                    game));
            List<Button> buttons = new ArrayList<>();
            buttons.add(Buttons.DRAW_1_ABILITY.withLabel(
                    Texts.getBean().render(Msg.of("status.secret.ability.button"), Lang.of(game), game)));
            buttons.add(Buttons.DRAW_1_UNIT_UPGRADE.withLabel(
                    Texts.getBean().render(Msg.of("status.secret.upgrade.button"), Lang.of(game), game)));
            buttons.add(Buttons.green(
                    "drawSingularNewSpliceCard_genome", Msg.of("status.secret.genome.button"), Lang.of(game)));
            buttons.add(Buttons.doneRedDeleteButtons(Lang.of(game)));
            String message2 = Texts.getBean()
                    .render(
                            Msg.of("status.secret.resolve").with("player", player.getRepresentationUnfogged()),
                            Lang.of(game),
                            game);
            MessageHelper.sendMessageToChannelWithButtons(player.getCorrectChannel(), message2, buttons);
        }
        CommanderUnlockCheckService.checkPlayer(player, "nomad");
        if (game.playerHasLeaderUnlockedOrAlliance(player, "lunariumcommander")) {
            LunariumLeaderHandler.drawSO(event, game, player);
        }
        RevenantBreakthroughHandler.gainAttachedAgent(game, player);
        return Helper.checkEndGame(game, player);
    }

    public static void showAll(Player player, Player player2, Game game) {
        if (XinTechHandler.hasAstromanticCloakSteel(player) && player != player2) {
            MessageHelper.sendMessageToChannel(
                    player2.getCorrectChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("status.secret.cloak")
                                            .with("viewer", player2.getRepresentation())
                                            .with("owner", player.getRepresentationNoPing()),
                                    Lang.of(game),
                                    game));
            return;
        }
        KnownCardsService.recordHandShown(player2, player, KnownCardType.SECRET_OBJECTIVE);
        StringBuilder sb = new StringBuilder();
        sb.append(Texts.getBean().render(Msg.of("status.secret.game"), Lang.of(game), game) + " ")
                .append(game.getName())
                .append('\n');
        sb.append(Texts.getBean().render(Msg.of("status.secret.player"), Lang.of(game), game) + " ")
                .append(player.getUserName())
                .append('\n');
        sb.append(Texts.getBean().render(Msg.of("status.secret.shown"), Lang.of(game), game))
                .append('\n');
        List<String> secrets = new ArrayList<>(player.getSecrets().keySet());
        Collections.shuffle(secrets, RandomHelper.current());
        SupportedLanguage language = Lang.of(player2);
        for (String id : secrets) {
            sb.append(SecretObjectiveInfoService.getSecretObjectiveRepresentation(id, language))
                    .append('\n');
        }
        MessageHelper.sendMessageToPlayerCardsInfoThread(player2, sb.toString());
        MessageHelper.sendMessageToPlayerCardsInfoThread(
                player,
                game.isFowMode()
                        ? Texts.getBean().render(Msg.of("status.secret.shownFog"), Lang.of(game), game)
                        : Texts.getBean()
                                .render(
                                        Msg.of("status.secret.shownTo")
                                                .with("target", player2.getRepresentationNoPing()),
                                        Lang.of(game),
                                        game));
    }

    public static List<Button> getUnscoredSecretObjectiveButtons(Player player) {
        Map<String, Integer> secretObjectives = player.getSecrets();
        List<Button> soButtons = new ArrayList<>();
        if (secretObjectives != null && !secretObjectives.isEmpty()) {
            SupportedLanguage language = Lang.of(player);
            for (Map.Entry<String, Integer> so : secretObjectives.entrySet()) {
                SecretObjectiveModel objective = Mapper.getSecretObjective(so.getKey());
                String soName = objective.localizedName(language);
                Integer idValue = so.getValue();
                if (soName != null) {
                    soButtons.add(Buttons.red(
                            Constants.SO_SCORE_FROM_HAND + idValue,
                            "(" + idValue + ") " + soName,
                            CardEmojis.SecretObjective));
                }
            }
        }
        return soButtons;
    }

    public static void sendSODiscardButtons(Player player) {
        sendSODiscardButtons(player, "");
    }

    public static void sendSODiscardButtons(Player player, String suffix) {
        List<Button> buttons = getSODiscardButtonsWithSuffix(player, suffix);
        String message =
                Texts.getBean().render(Msg.of("cardsinfo.secret.discardPrompt"), Lang.of(player), player.getGame());
        if ("redraw".equals(suffix)) {
            message += Texts.getBean().render(Msg.of("cardsinfo.secret.redraw"), Lang.of(player), player.getGame());
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), message, buttons);
    }

    public static List<Button> getUnscoredSecretObjectiveDiscardButtons(Player player) {
        return getSODiscardButtonsWithSuffix(player, "");
    }

    public static List<Button> getSODiscardButtonsWithSuffix(Player player, String suffix) {
        Map<String, Integer> secretObjectives = player.getSecrets();
        List<Button> soButtons = new ArrayList<>();
        if (secretObjectives != null && !secretObjectives.isEmpty()) {
            SupportedLanguage language = Lang.of(player);
            for (Map.Entry<String, Integer> so : secretObjectives.entrySet()) {
                SecretObjectiveModel objective = Mapper.getSecretObjective(so.getKey());
                String soName = objective.localizedName(language);
                Integer idValue = so.getValue();
                if (soName != null) {
                    soButtons.add(Buttons.blue(
                            "discardSecret_" + idValue + suffix,
                            Msg.of("cardsinfo.secret.discardItem.button")
                                    .with("objective", StringUtils.abbreviate("(" + idValue + ") " + soName, 70)),
                            language,
                            CardEmojis.SecretObjective));
                }
            }
        }
        return soButtons;
    }

    public static void showUnscored(Game game, GenericInteractionCreateEvent event) {
        if (game.isFowMode() && !isGmRoom(game, event.getMessageChannel())) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean().render(Msg.of("status.secret.fog"), Lang.of(game), game));
            return;
        }
        List<String> defaultSecrets =
                new ArrayList<>(Mapper.getDecks().get(game.getSoDeckID()).getNewShuffledDeck());
        if (game.isMonumentsMode()) {
            Mapper.getSecretObjectives().values().stream()
                    .filter(objective -> objective.getSource() == ComponentSource.monuments)
                    .map(SecretObjectiveModel::getAlias)
                    .filter(objective -> !defaultSecrets.contains(objective))
                    .forEach(defaultSecrets::add);
        }
        List<String> currentSecrets = new ArrayList<>(defaultSecrets);
        for (Player player : game.getPlayers().values()) {
            if (player == null) {
                continue;
            }
            if (player.getSecretsScored() != null) {
                currentSecrets.removeAll(player.getSecretsScored().keySet());
            }
        }
        currentSecrets.removeAll(game.getSoToPoList());
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), unscoredReport(game, currentSecrets));
    }

    static String unscoredReport(Game game, List<String> secrets) {
        SupportedLanguage language = Lang.of(game);
        StringBuilder sb = new StringBuilder(Texts.getBean()
                .render(Msg.of("status.secret.report").with("name", game.getName()), Lang.of(game), game));
        for (String phase : List.of("Action", "Status", "Agenda")) {
            sb.append('\n')
                    .append(Texts.getBean()
                            .render(
                                    Msg.of("status.secret.heading")
                                            .with("label", SecretObjectiveInfoService.phaseLabel(phase, language)),
                                    Lang.of(game),
                                    game))
                    .append('\n');
            int index = 1;
            for (String id : secrets) {
                SecretObjectiveModel objective = Mapper.getSecretObjective(id);
                if (objective == null || !phase.equalsIgnoreCase(objective.getPhase())) continue;
                sb.append(index++)
                        .append("\\. ")
                        .append(CardEmojis.SecretObjectiveAlt)
                        .append(" _")
                        .append(objective.localizedName(language))
                        .append("_ - ")
                        .append(SecretObjectiveInfoService.phaseLabel(phase, language))
                        .append("\n> ")
                        .append(objective.getText())
                        .append('\n');
                if (!"Action".equals(phase)) sb.append(getSecretObjectiveProgress(game, id));
            }
        }
        return sb.toString();
    }

    private static boolean isGmRoom(Game game, MessageChannel channel) {
        TextChannel gmRoom = GMService.gmRoomOrNull(game);
        return gmRoom != null && channel != null && gmRoom.getId().equals(channel.getId());
    }

    private static String getSecretObjectiveProgress(Game game, String id) {
        int threshold = ListPlayerInfoService.getObjectiveThreshold(id, game);
        if (threshold == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder("> ");
        for (Player player : game.getRealPlayers()) {
            int progress = ListPlayerInfoService.getPlayerProgressOnObjective(id, game, player);
            sb.append(player.getFactionEmoji())
                    .append(": ")
                    .append(progress)
                    .append('/')
                    .append(threshold)
                    .append(progress >= threshold ? "#" : "")
                    .append(UnitEmojis.Blank)
                    .append(UnitEmojis.Blank);
        }
        sb.append('\n');
        return sb.toString();
    }

    public static void resolveShowRandomSecretObjective(
            Game game, Player player, Player otherPlayer, GenericInteractionCreateEvent event) {
        List<String> secrets = new ArrayList<>(player.getSecrets().keySet());
        if (secrets.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event, Texts.getBean().render(Msg.of("status.secret.none"), Lang.of(game), game));
            MessageHelper.sendMessageToPlayerCardsInfoThread(
                    otherPlayer,
                    Texts.getBean()
                            .render(
                                    Msg.of("status.secret.empty")
                                            .with("player", otherPlayer.getRepresentationUnfogged()),
                                    Lang.of(game),
                                    game));
            return;
        }

        Collections.shuffle(secrets, RandomHelper.current());
        String soID = secrets.getFirst();

        String sb = Texts.getBean()
                .render(
                        Msg.of("status.secret.random")
                                .with("viewer", otherPlayer.getRepresentationUnfogged())
                                .with("owner", player.getColorIfCanSeeStats(otherPlayer))
                                .with(
                                        "objective",
                                        SecretObjectiveInfoService.getSecretObjectiveRepresentation(
                                                soID, Lang.of(game))),
                        Lang.of(game),
                        game);

        player.setSecret(soID);
        KnownCardsService.recordCardShown(
                otherPlayer, player, KnownCardType.SECRET_OBJECTIVE, KnownCardsService.secretObjectiveName(soID));

        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("status.secret.randomShown")
                                        .with("viewer", otherPlayer.getColorIfCanSeeStats(player)),
                                Lang.of(game),
                                game));
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        MessageHelper.sendMessageToPlayerCardsInfoThread(otherPlayer, sb);
    }
}
