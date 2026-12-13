package ti4.helpers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.cron.AutoPingCron;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BlueReverieArtifactRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.WftvMonumentsHandler;
import ti4.discord.interactions.buttons.ids.EnvoyRiderIds;
import ti4.discord.interactions.commands.planet.PlanetExhaustAbility;
import ti4.discord.interactions.listeners.context.ButtonContext;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.GameMessageType;
import ti4.message.MessageHelper;
import ti4.model.ActionCardModel;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.button.ReactionCheckService;
import ti4.service.button.ReactionService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.GMService;

public final class AgendaWhensAftersHelper {

    private static final String WHEN_QUEUE_HELD_BY_VETO = "whenQueueHeldByVeto";

    private AgendaWhensAftersHelper() {}

    static void offerEveryonePrepassOnShenanigans(Game game) {
        if (game.islandMode()) return;
        for (Player player : game.getRealPlayers()) {
            int result = ThreadLocalRandom.current().nextInt(0, 6);
            if (playerDoesNotHaveShenanigans(player) && result != 5) {
                String part2 = player.getFaction();
                if (!game.getStoredValue("Pass On Shenanigans").isEmpty()) {
                    part2 = game.getStoredValue("Pass On Shenanigans") + "_" + player.getFaction();
                }
                game.setStoredValue("Pass On Shenanigans", part2);
                continue;
            }
            offerShenanigansPrePass(player);
        }
    }

    private static void offerShenanigansPrePass(Player player) {
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green(
                "resolvePreassignment_Pass On Shenanigans", Msg.of("agenda.whens.shenanigans.prePass.button"), lang));
        buttons.add(Buttons.declineDeleteButtons(lang));
        sendToCardsInfo(
                player,
                withPlayer(Msg.of("agenda.whens.shenanigans.offer"), player, PlayerForm.REPRESENTATION),
                buttons);
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    private static String correctChannelText(Msg msg, Player player) {
        return text(msg, Lang.forCorrectChannel(player), player.getGame());
    }

    private static Msg keleresHeroPurged(Player player, Leader leader) {
        return withPlayer(Msg.of("agenda.afters.keleresHeroPurged"), player, PlayerForm.REPRESENTATION)
                .with("leader", Arg.raw(Helper.getLeaderFullRepresentation(leader)));
    }

    private static Msg withPlayer(Msg msg, Player player, PlayerForm form) {
        return msg.with("player", Arg.player(player, form));
    }

    private static void sendToCardsInfo(Player player, Msg msg) {
        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msg, Lang.of(player), player.getGame());
    }

    private static void sendToCardsInfo(Player player, Msg msg, List<Button> buttons) {
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(), msg, Lang.of(player), player.getGame(), buttons);
    }

    private static void sendDeclinedWhen(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.playAWhen(Lang.of(player)));
        sendToCardsInfo(player, Msg.of("agenda.whens.declined"), buttons);
    }

    private static void sendDeclinedAfter(Player player) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("queueAnAfter", Msg.of("agenda.afters.playAnAfter.button"), Lang.of(player)));
        sendToCardsInfo(player, Msg.of("agenda.afters.declined"), buttons);
    }

    private static String withPossibleList(
            String intro, String listKey, List<String> names, SupportedLanguage lang, Game game) {
        if (names.isEmpty()) {
            return intro;
        }
        StringBuilder msg = new StringBuilder(intro)
                .append('\n')
                .append(text(Msg.of(listKey).with("count", Arg.count(names.size())), lang, game));
        for (String name : names) {
            msg.append('\n').append(name);
        }
        return msg.toString();
    }

    static void eraseAgendaQueues(GenericInteractionCreateEvent event, Game game) {
        game.setStoredValue("queuedAgendasMode", "Yes");
        game.removeStoredValue("aftersResolved");
        game.removeStoredValue("whensResolved");
        game.removeStoredValue("lastPlayerToPlayAnAfter");
        game.removeStoredValue("lastPlayerToPlayAWhen");
        game.removeStoredValue(WHEN_QUEUE_HELD_BY_VETO);
        game.removeStoredValue("declinedWhens");
        game.removeStoredValue("declinedAfters");
        game.removeStoredValue("queuedWhens");
        game.removeStoredValue("queuedAfters");
        game.removeStoredValue("CommFormPreset");
        for (Player player : game.getRealPlayers()) {
            game.removeStoredValue("queuedWhensFor" + player.getFaction());
            game.removeStoredValue("queuedAftersFor" + player.getFaction());
            game.removeStoredValue("queuedAftersLockedFor" + player.getFaction());
            game.removeStoredValue(hydromorphicWhenKey(player));
            List<String> whens = getPossibleWhenNames(player);
            List<String> afters = getPossibleAfterNames(player);
            if (!game.getStoredValue("executiveOrder").isEmpty() && whens.isEmpty() && afters.isEmpty()) {
                game.setStoredValue("passOnAllWhensNAfters" + player.getFaction(), "Yes");
            }
            if ((!game.getStoredValue("passOnAllWhensNAfters" + player.getFaction())
                                    .isEmpty()
                            || player.isNpc())
                    && !"action".equalsIgnoreCase(game.getPhaseOfGame())) {
                game.setStoredValue("declinedWhens", game.getStoredValue("declinedWhens") + player.getFaction() + "_");
                sendDeclinedWhen(player);
                game.setStoredValue(
                        "declinedAfters", game.getStoredValue("declinedAfters") + player.getFaction() + "_");
                game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "Yes");
                sendDeclinedAfter(player);
                offerPreVote(player);
            }
        }
        if (event instanceof ButtonInteractionEvent bevent) {
            resolveWhenQueue(bevent, game);
        }
    }

    public static void offerPlayerPassOnWhensNAfters(Player player) {
        List<String> whens = getPossibleWhenNames(player);
        List<String> afters = getPossibleAfterNames(player);
        Game game = player.getGame();
        SupportedLanguage lang = Lang.of(player);
        String msg = text(
                withPlayer(Msg.of("agenda.whens.passAllOffer"), player, PlayerForm.REPRESENTATION)
                        .with("whens", Arg.count(whens.size()))
                        .with("afters", Arg.count(afters.size())),
                lang,
                game);
        msg = withPossibleList(msg, "agenda.whens.possibleList", whens, lang, game);
        msg = withPossibleList(msg, "agenda.afters.possibleList", afters, lang, game);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.green("passOnEverythingWhensNAfters", Msg.of("agenda.whens.passAll.button"), lang));
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("passOnEverythingWhensNAfters")
    public static void passOnEverythingWhensNAfters(Game game, ButtonInteractionEvent event, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.red("undoPassOnAllWhensNAfters", Msg.of("agenda.whens.undoPass.button"), Lang.of(player)));
        sendToCardsInfo(
                player, withPlayer(Msg.of("agenda.whens.passedAll"), player, PlayerForm.REPRESENTATION), buttons);
        game.setStoredValue("passOnAllWhensNAfters" + player.getFaction(), "Yes");

        if ("agendawaiting".equalsIgnoreCase(game.getPhaseOfGame())) {
            game.setStoredValue("declinedWhens", game.getStoredValue("declinedWhens") + player.getFaction() + "_");
            sendDeclinedWhen(player);
            game.setStoredValue("declinedAfters", game.getStoredValue("declinedAfters") + player.getFaction() + "_");
            game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "Yes");
            sendDeclinedAfter(player);
            offerPreVote(player);
            String alreadyResolved = game.getStoredValue("whensResolved");
            if (alreadyResolved.isEmpty()) {
                resolveWhenQueue(event, game);
            } else {
                resolveAfterQueue(event, game);
            }
        }
    }

    @ButtonHandler("undoPassOnAllWhensNAfters")
    public static void undoPassOnEverythingWhensNAfters(Game game, ButtonInteractionEvent event, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        sendToCardsInfo(player, withPlayer(Msg.of("agenda.whens.undonePassAll"), player, PlayerForm.REPRESENTATION));
        game.setStoredValue("passOnAllWhensNAfters" + player.getFaction(), "");
    }

    public static List<String> getPossibleWhenNames(Player player) {
        List<String> names = new ArrayList<>();
        if (player.hasAbility("quash") && (player.getStrategicCC() > 0 || player.hasRelicReady("emelpar"))) {
            names.add("Quash");
        }
        for (String acId : player.getPlayableActionCards()) {
            ActionCardModel actionCard = Mapper.getActionCard(acId);
            String actionCardWindow = actionCard.getWindow();
            if (actionCardWindow.contains("When an agenda is revealed")) {
                names.add(actionCard.getName());
            }
        }
        for (var hydromorphicCard : player.getHydromorphicCards().entrySet()) {
            if (Mapper.getHydromorphicCard(hydromorphicCard.getKey())
                    .getWindow()
                    .contains("When an agenda is revealed")) {
                names.add(Mapper.getHydromorphicCard(hydromorphicCard.getKey()).getName());
            }
        }
        for (String pnId : player.getPromissoryNotes().keySet()) {
            if (!player.ownsPromissoryNote(pnId)
                    && ((pnId.endsWith("_ps") && !pnId.contains("absol")) || "favor".equals(pnId))) {
                names.add(whenPromissoryNoteLabel(pnId));
            }
        }
        if (player.hasRelic("culturalartifact")) {
            names.add("Cultural Artifact");
        }
        if (player.hasRelic("handoftheemperor")) {
            names.add("Hand of the Emperor");
        }
        return names;
    }

    private static String whenPromissoryNoteLabel(String pnId) {
        PromissoryNoteModel promissoryNote = Mapper.getPromissoryNote(pnId);
        String colorPrefix = promissoryNote
                .getColor()
                .map(color -> StringUtils.capitalize(color) + " ")
                .orElse("");
        return colorPrefix + promissoryNote.getName();
    }

    static List<Button> getPossibleWhenButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        if (player.hasAbility("quash") && (player.getStrategicCC() > 0 || player.hasRelicReady("emelpar"))) {
            buttons.add(Buttons.red("queueWhen_ability_quash", "Quash"));
        }
        for (String acId : player.getPlayableActionCards()) {
            ActionCardModel actionCard = Mapper.getActionCard(acId);
            String actionCardWindow = actionCard.getWindow();
            if (actionCardWindow.contains("When an agenda is revealed")) {
                buttons.add(Buttons.green("queueWhen_ac_" + acId, actionCard.getName()));
            }
        }
        for (var hydromorphicCard : player.getHydromorphicCards().entrySet()) {
            if (Mapper.getHydromorphicCard(hydromorphicCard.getKey())
                    .getWindow()
                    .contains("When an agenda is revealed")) {
                buttons.add(Buttons.green(
                        "queueWhen_hydromorphic_" + hydromorphicCard.getValue(),
                        Mapper.getHydromorphicCard(hydromorphicCard.getKey()).getName()));
            }
        }
        for (String pnId : player.getPromissoryNotes().keySet()) {
            if (!player.ownsPromissoryNote(pnId)
                    && ((pnId.endsWith("_ps") && !pnId.contains("absol")) || "favor".equals(pnId))) {
                buttons.add(Buttons.red("queueWhen_pn_" + pnId, whenPromissoryNoteLabel(pnId)));
            }
        }
        Button culturalArtifactButton = BlueReverieArtifactRelicHandler.getCulturalArtifactButton(player);
        if (culturalArtifactButton != null) {
            buttons.add(culturalArtifactButton);
        }
        if (player.hasRelic("handoftheemperor")) {
            buttons.add(Buttons.red("queueWhen_relic_handoftheemperor", "Hand of the Emperor"));
        }
        return buttons;
    }

    @ButtonHandler("queueWhen_")
    public static void queueWhen(Game game, String buttonID, ButtonInteractionEvent event, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        String when = buttonID.replace("queueWhen_", "");
        game.setStoredValue("queuedWhens", game.getStoredValue("queuedWhens") + player.getFaction() + "_");
        game.setStoredValue("queuedWhensFor" + player.getFaction(), when);
        Msg msg = Msg.of("agenda.whens.queued")
                .with("label", Arg.raw(event.getButton().getLabel()));
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.passOnWhens(Lang.of(player)));
        GMService.addForcePassWhenButtonForFowGM(game, player, buttons);
        sendToCardsInfo(player, msg, buttons);
        resolveWhenQueue(event, game);
    }

    @ButtonHandler("explainQueue")
    public static void explainQueue(ButtonInteractionEvent event, Game game) {
        MessageHelper.sendEphemeralMessageToEventChannel(event, Msg.of("agenda.whens.explain"), game);
    }

    @ButtonHandler("queueAfter_")
    public static void queueAfter(Game game, String buttonID, ButtonInteractionEvent event, Player player) {
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        String after = buttonID.replace("queueAfter_", "");
        game.setStoredValue("queuedAfters", game.getStoredValue("queuedAfters") + player.getFaction() + "_");
        game.setStoredValue("queuedAftersFor" + player.getFaction(), after);
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.passOnAfters(lang));
        GMService.addForcePassAfterButtonForFowGM(game, player, buttons);
        sendToCardsInfo(
                player,
                Msg.of("agenda.afters.queued")
                        .with("label", Arg.raw(event.getButton().getLabel())),
                buttons);

        buttons = new ArrayList<>();
        buttons.add(Buttons.blue("lockAftersIn", Msg.of("agenda.afters.lockIn.button"), lang));
        sendToCardsInfo(player, Msg.of("agenda.afters.lockOffer"), buttons);
        resolveAfterQueue(event, game);
    }

    @ButtonHandler("lockAftersIn")
    public static void lockAftersIn(Game game, ButtonInteractionEvent event, Player player) {
        game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "Yes");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        sendToCardsInfo(player, Msg.of("agenda.afters.lockedIn"));
    }

    public static List<String> getPossibleAfterNames(Player player) {
        List<String> names = new ArrayList<>();
        List<String> abilities =
                new ArrayList<>(Arrays.asList("radiance", "galactic_threat", "conspirators", "radiance_br"));
        for (String ability : abilities) {
            if (player.hasAbility(ability)) {
                if ("galactic_threat".equalsIgnoreCase(ability)
                        && (!player.getGame()
                                        .getStoredValue("galacticThreatUsed")
                                        .isEmpty()
                                || !player.getGame()
                                        .getStoredValue("executiveOrder")
                                        .isEmpty())) {
                    continue;
                }
                names.add(Mapper.getAbility(ability).getName());
            }
        }
        for (String acId : player.getPlayableActionCards()) {
            ActionCardModel actionCard = Mapper.getActionCard(acId);
            String actionCardWindow = actionCard.getWindow();
            if (actionCardWindow.contains("After an agenda is revealed")
                    || actionCardWindow.contains("After the first agenda of this agenda phase is revealed")) {
                names.add(actionCard.getName());
            }
        }
        for (String pnId : player.getPromissoryNotes().keySet()) {
            if (!player.ownsPromissoryNote(pnId)) {
                if (pnId.contains("rider") || pnId.contains("dspnedyn") || pnId.contains("dspnkyro")) {
                    names.add(Mapper.getPromissoryNote(pnId).getName());
                }
            }
        }
        String planet = "tarrock";
        if (player.getPlanets().contains(planet)
                && !player.getExhaustedPlanetsAbilities().contains(planet)) {
            names.add("Tarrock Ability");
        }
        String sanctum = "innersanctum";
        if (player.hasTech("thveylorg")
                && player.getPlanets().contains(sanctum)
                && !player.getExhaustedPlanetsAbilities().contains(sanctum)) {
            names.add("Inner Sanctum Ability");
        }

        if (player.hasLeaderUnlocked("keleresheroodlynn")) {
            names.add("Keleres Hero");
        }
        if (player.getGame().playerHasLeaderUnlockedOrAlliance(player, "atokeracommander")) {
            names.add("Atokera Commander Ability");
        }
        if (player.hasTechReady("dsedyng")) {
            names.add("Unity Algorithm");
        }

        if (player.hasTechReady("thveylory")) {
            names.add("Kleptocratic Politics");
        }
        if (WftvMonumentsHandler.canQueueRostrumOfDues(player)) {
            names.add("Rostrum of Dues");
        }
        return names;
    }

    private static List<Button> getPossibleAferButtons(Player player) {
        List<Button> buttons = new ArrayList<>();
        List<String> abilities =
                new ArrayList<>(Arrays.asList("radiance", "galactic_threat", "conspirators", "radiance_br"));
        for (String ability : abilities) {
            if (player.hasAbility(ability)) {
                if ("galactic_threat".equalsIgnoreCase(ability)
                        && !player.getGame()
                                .getStoredValue("galacticThreatUsed")
                                .isEmpty()) {
                    continue;
                }
                buttons.add(Buttons.red(
                        "queueAfter_ability_" + ability,
                        Mapper.getAbility(ability).getName()));
            }
        }
        for (String acId : player.getPlayableActionCards()) {
            ActionCardModel actionCard = Mapper.getActionCard(acId);
            String actionCardWindow = actionCard.getWindow();
            if (actionCardWindow.contains("After an agenda is revealed")
                    || actionCardWindow.contains("After the first agenda of this agenda phase is revealed")) {
                buttons.add(Buttons.green("queueAfter_ac_" + acId, actionCard.getName()));
            }
        }
        for (String pnId : player.getPromissoryNotes().keySet()) {
            if (!player.ownsPromissoryNote(pnId)) {
                if (pnId.contains("rider") || pnId.contains("dspnedyn") || pnId.contains("dspnkyro")) {
                    buttons.add(Buttons.red(
                            "queueAfter_pn_" + pnId,
                            Mapper.getPromissoryNote(pnId).getName()));
                }
            }
        }
        String planet = "tarrock";
        if (player.getPlanets().contains(planet)
                && !player.getExhaustedPlanetsAbilities().contains(planet)) {
            buttons.add(Buttons.red(
                    "queueAfter_planet_" + planet, Msg.of("agenda.responses.tarrock.button"), Lang.of(player)));
        }
        String sanctum = "innersanctum";
        if (player.hasTech("thveylorg")
                && player.getPlanets().contains(sanctum)
                && !player.getExhaustedPlanetsAbilities().contains(sanctum)) {
            buttons.add(Buttons.red(
                    "queueAfter_planet_" + sanctum, Msg.of("agenda.responses.sanctum.button"), Lang.of(player)));
        }

        if (player.getGame().playerHasLeaderUnlockedOrAlliance(player, "atokeracommander")) {
            buttons.add(Buttons.red(
                    "queueAfter_leader_Atokera Commander", Msg.of("agenda.responses.atokera.button"), Lang.of(player)));
        }
        if (player.hasLeaderUnlocked("keleresheroodlynn")) {
            buttons.add(Buttons.red(
                    "queueAfter_leader_Keleres Xxcha Hero", Msg.of("agenda.responses.hero.button"), Lang.of(player)));
        }

        if (player.hasTechReady("dsedyng")) {
            buttons.add(Buttons.red("queueAfter_tech_dsedyng", "Unity Algorithm"));
        }

        if (player.hasTechReady("thveylory")) {
            buttons.add(Buttons.red("queueAfter_tech_thveylory", "Kleptocratic Politics"));
        }
        CryypterHelper.addVotCRiderQueueButtons(player, buttons);
        if (WftvMonumentsHandler.canQueueRostrumOfDues(player)) {
            buttons.add(WftvMonumentsHandler.getRostrumOfDuesAfterButton());
        }

        return buttons;
    }

    static void offerEveryoneWhensQueue(Game game) {
        String factionsThatHavePassedOnWhens = game.getStoredValue("declinedWhens");
        for (Player player : game.getRealPlayers()) {
            if (factionsThatHavePassedOnWhens.contains(player.getFaction())) {
                continue;
            }
            List<String> whens = getPossibleWhenNames(player);
            SupportedLanguage lang = Lang.of(player);
            String msg = text(
                    withPlayer(Msg.of("agenda.whens.decideNow"), player, PlayerForm.UNFOGGED)
                            .with("count", Arg.count(whens.size())),
                    lang,
                    game);
            msg = withPossibleList(msg, "agenda.whens.possibleList", whens, lang, game);
            List<Button> buttons = new ArrayList<>();

            buttons.add(Buttons.gray("queueAWhen", Msg.of("agenda.whens.playAWhen.button"), lang));
            buttons.add(Buttons.passOnWhens(lang));
            GMService.addForcePassWhenButtonForFowGM(game, player, buttons);
            buttons.add(Buttons.gray("explainQueue", Msg.of("agenda.whens.explain.button"), lang));
            MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
        }
    }

    public static void resumeWhenQueueAfterCanceledVeto(ButtonInteractionEvent event, Game game, Player vetoPlayer) {
        boolean waiting = "agendawaiting".equalsIgnoreCase(game.getPhaseOfGame());
        boolean whensOpen = game.getStoredValue("whensResolved").isEmpty();
        boolean vetoHeldTheQueue = vetoPlayer.getFaction().equals(game.getStoredValue(WHEN_QUEUE_HELD_BY_VETO));
        if (!waiting || !whensOpen || !vetoHeldTheQueue) return;
        game.removeStoredValue(WHEN_QUEUE_HELD_BY_VETO);
        resolveWhenQueue(event, game);
        offerEveryoneWhensQueue(game);
    }

    private static void resolveWhenQueue(ButtonInteractionEvent event, Game game) {
        if (!game.getStoredValue(WHEN_QUEUE_HELD_BY_VETO).isEmpty()) return;
        String alreadyResolved = game.getStoredValue("whensResolved");
        if (alreadyResolved.isEmpty()) {
            String lastPlayerToPlayAWhen = game.getStoredValue("lastPlayerToPlayAWhen");
            List<Player> agendaAbilityResolutionOrder = Helper.getSpeakerOrFullPriorityOrder(game);
            if (!lastPlayerToPlayAWhen.isEmpty()) {
                agendaAbilityResolutionOrder = Helper.getSpeakerOrFullPriorityOrderFromPlayer(
                        game.getPlayerFromColorOrFaction(lastPlayerToPlayAWhen), game);
                agendaAbilityResolutionOrder =
                        Helper.getSpeakerOrFullPriorityOrderFromPlayer(agendaAbilityResolutionOrder.get(1), game);
            }
            for (Player player : agendaAbilityResolutionOrder) {
                String factionsThatHavePassedOnWhens = game.getStoredValue("declinedWhens");
                if (!factionsThatHavePassedOnWhens.contains(player.getFaction())) {
                    String factionsThatHaveQueuedAWhen = game.getStoredValue("queuedWhens");
                    if (!factionsThatHaveQueuedAWhen.contains(player.getFaction())) {
                        sendToCardsInfo(player, Msg.of("agenda.whens.nudge"));
                        int num = 0;
                        for (Player p2 : game.getRealPlayers()) {
                            if (game.getStoredValue("queuedWhens").contains(p2.getFaction())
                                    || game.getStoredValue("declinedWhens").contains(p2.getFaction())) {
                                continue;
                            }
                            num++;
                        }

                        MessageHelper.sendMessageToChannel(
                                game.getActionsChannel(),
                                Msg.of("agenda.whens.waiting").with("count", Arg.count(num)),
                                game);
                    } else {
                        game.setStoredValue(
                                "queuedWhens",
                                game.getStoredValue("queuedWhens").replace(player.getFaction() + "_", ""));
                        game.setStoredValue("lastPlayerToPlayAWhen", player.getFaction());
                        String when = game.getStoredValue("queuedWhensFor" + player.getFaction());
                        String type = when.split("_")[0];
                        when = when.replace(type + "_", "");
                        switch (type) {
                            case "ability" -> ButtonHelperFactionSpecific.quash(event, player, game);
                            case "pn" -> {
                                PromissoryNoteHelper.resolvePNPlay(when, player, game, event);
                                resolveWhenQueue(event, game);
                                offerEveryoneWhensQueue(game);
                            }
                            case "ac" -> {
                                ActionCardHelper.playAC(event, game, player, when, game.getMainGameChannel());
                                if (when.contains("veto")) {
                                    game.setStoredValue(WHEN_QUEUE_HELD_BY_VETO, player.getFaction());
                                } else {
                                    resolveWhenQueue(event, game);
                                    offerEveryoneWhensQueue(game);
                                }
                            }
                            case "hydromorphic" -> {
                                try {
                                    if (HydromorphicHelper.beginCardResolution(game, player, Integer.parseInt(when))) {
                                        game.setStoredValue(hydromorphicWhenKey(player), "pending");
                                        return;
                                    }
                                } catch (NumberFormatException e) {
                                    MessageHelper.sendMessageToChannel(
                                            player.getCardsInfoThread(),
                                            Texts.getBean()
                                                    .render(Msg.of("agenda.responses.missing"), Lang.of(game), game));
                                }
                                resolveWhenQueue(event, game);
                                offerEveryoneWhensQueue(game);
                            }
                            case "relic" -> {
                                if (BeansRelicHandler.resolveHandOfEmperor(event, game, player, when)) {
                                    return;
                                }
                                BlueReverieArtifactRelicHandler.resolveCulturalArtifact(event, game, player);
                            }
                        }
                    }
                    return;
                }
            }
            MessageHelper.sendMessageToChannel(game.getMainGameChannel(), Msg.of("agenda.whens.allPassed"), game);
            game.setStoredValue("whensResolved", "Yes");
            resolveAfterQueue(event, game);
        }
    }

    public static void resumeHydromorphicWhen(ButtonInteractionEvent event, Game game, Player player) {
        if (!"pending".equals(game.getStoredValue(hydromorphicWhenKey(player)))) {
            return;
        }
        game.removeStoredValue(hydromorphicWhenKey(player));
        resolveWhenQueue(event, game);
        offerEveryoneWhensQueue(game);
    }

    private static String hydromorphicWhenKey(Player player) {
        return "hydromorphicWhen_" + player.getFaction();
    }

    private static void resolveAfterQueue(ButtonInteractionEvent event, Game game) {
        resolveAfterQueue(event, game, false);
    }

    private static void resolveAfterQueue(ButtonInteractionEvent event, Game game, boolean alreadyPinged) {
        String alreadyResolved = game.getStoredValue("aftersResolved");
        String whensResolved = game.getStoredValue("whensResolved");
        if (alreadyResolved.isEmpty() && !whensResolved.isEmpty()) {
            String lastPlayerToPlayAnAfter = game.getStoredValue("lastPlayerToPlayAnAfter");
            List<Player> agendaAbilityResolutionOrder = Helper.getSpeakerOrFullPriorityOrder(game);
            if (!lastPlayerToPlayAnAfter.isEmpty()) {
                agendaAbilityResolutionOrder = Helper.getSpeakerOrFullPriorityOrderFromPlayer(
                        game.getPlayerFromColorOrFaction(lastPlayerToPlayAnAfter), game);
                agendaAbilityResolutionOrder =
                        Helper.getSpeakerOrFullPriorityOrderFromPlayer(agendaAbilityResolutionOrder.get(1), game);
            }
            for (Player player : agendaAbilityResolutionOrder) {
                String factionsThatHavePassedOnAfters = game.getStoredValue("declinedAfters");
                if (!factionsThatHavePassedOnAfters.contains(player.getFaction())) {
                    String factionsThatHaveQueuedAnAfter = game.getStoredValue("queuedAfters");
                    if (!factionsThatHaveQueuedAnAfter.contains(player.getFaction())) {
                        sendToCardsInfo(player, Msg.of("agenda.afters.nudge"));
                        int num = 0;
                        for (Player p2 : game.getRealPlayers()) {
                            if (game.getStoredValue("queuedAfters").contains(p2.getFaction())
                                    || game.getStoredValue("declinedAfters").contains(p2.getFaction())) {
                                continue;
                            }
                            num++;
                        }
                        MessageHelper.sendMessageToChannel(
                                game.getActionsChannel(),
                                Msg.of("agenda.afters.waiting").with("count", Arg.count(num)),
                                game);
                    } else {
                        game.setStoredValue(
                                "queuedAfters",
                                game.getStoredValue("queuedAfters").replace(player.getFaction() + "_", ""));
                        game.setStoredValue("lastPlayerToPlayAnAfter", player.getFaction());
                        String after = game.getStoredValue("queuedAftersFor" + player.getFaction());
                        String type = after.split("_")[0];
                        after = after.replace(type + "_", "");
                        List<Button> riderButtons;
                        switch (type) {
                            case "ability" -> {
                                if ("conspirators".equalsIgnoreCase(after)) {
                                    game.setStoredValue("conspiratorsFaction", player.getFaction());
                                    game.setStoredValue("conspiratorsUsed", player.getFaction());
                                    MessageHelper.sendMessageToChannel(
                                            game.getMainGameChannel(),
                                            game.getPing() + " "
                                                    + Texts.getBean()
                                                            .render(
                                                                    Msg.of("agenda.responses.conspirators"),
                                                                    Lang.of(game),
                                                                    game));
                                    if (!game.isFowMode()) {
                                        AgendaHelper.listVoteCount(game, game.getMainGameChannel());
                                    }
                                } else {
                                    String ability = "Galactic Threat";
                                    if ("galactic_threat".equalsIgnoreCase(after)) {
                                        game.setStoredValue("galacticThreatUsed", "Yes");
                                        riderButtons = AgendaRiderHelper.getAgendaButtons(
                                                "Galactic Threat Rider", game, player.factionButtonChecker());
                                    } else {
                                        ability = "Radiance";
                                        riderButtons = AgendaRiderHelper.getAgendaButtons(
                                                "Radiance", game, player.factionButtonChecker());
                                    }
                                    MessageHelper.sendMessageToChannelWithFactionReact(
                                            player.getCorrectChannel(),
                                            correctChannelText(
                                                    withPlayer(
                                                                    Msg.of("agenda.afters.chooseAbilityTarget"),
                                                                    player,
                                                                    PlayerForm.REPRESENTATION)
                                                            .with("ability", Arg.raw(ability)),
                                                    player),
                                            game,
                                            player,
                                            riderButtons);
                                }
                            }
                            case "pn" -> PromissoryNoteHelper.resolvePNPlay(after, player, game, event);
                            case "planet" -> PlanetExhaustAbility.doAction(event, player, after, game, true);
                            case "tech" -> {
                                if ("dsedyng".equalsIgnoreCase(after)) {
                                    player.exhaustTech("dsedyng");
                                    riderButtons = AgendaRiderHelper.getAgendaButtons(
                                            "Edyn Unity Algorithm", game, player.factionButtonChecker());
                                    MessageHelper.sendMessageToChannelWithFactionReact(
                                            player.getCorrectChannel(),
                                            player.getRepresentation()
                                                    + Texts.getBean()
                                                            .render(
                                                                    Msg.of("agenda.responses.target"),
                                                                    Lang.of(game),
                                                                    game),
                                            game,
                                            player,
                                            riderButtons);
                                } else if ("thveylory".equalsIgnoreCase(after)) {
                                    player.exhaustTech("thveylory");
                                    riderButtons = AgendaRiderHelper.getAgendaButtons(
                                            "Veylor Kleptocratic Politics", game, player.factionButtonChecker());
                                    MessageHelper.sendMessageToChannelWithFactionReact(
                                            player.getCorrectChannel(),
                                            player.getRepresentation()
                                                    + Texts.getBean()
                                                            .render(
                                                                    Msg.of("agenda.responses.kleptoTarget"),
                                                                    Lang.of(game),
                                                                    game),
                                            game,
                                            player,
                                            riderButtons);
                                }
                            }
                            case "leader" -> {
                                after = EnvoyRiderIds.riderName(after);
                                if (after.toLowerCase().contains("keleres")) {
                                    Leader playerLeader = player.getLeader("keleresheroodlynn")
                                            .orElse(null);
                                    playerLeader = CryypterHelper.keleresHeroCheck(player, playerLeader);
                                    if (playerLeader != null) {
                                        Msg message = keleresHeroPurged(player, playerLeader);
                                        player.removeLeader(playerLeader);

                                        ButtonHelperHeroes.checkForMykoHero(game, playerLeader.getId(), player);
                                        MessageHelper.sendMessageToCorrectChannel(player, message);
                                    }
                                    riderButtons = AgendaRiderHelper.getAgendaButtons(
                                            "Keleres Xxcha Hero", game, player.factionButtonChecker());
                                } else if (after.toLowerCase().contains("envoy")) {
                                    riderButtons = AgendaRiderHelper.getAgendaButtons(
                                            after, game, player.factionButtonChecker());
                                } else {
                                    riderButtons = AgendaRiderHelper.getAgendaButtons(
                                            "Atokera Commander Ability", game, player.factionButtonChecker());
                                }
                                MessageHelper.sendMessageToChannelWithFactionReact(
                                        player.getCorrectChannel(),
                                        correctChannelText(
                                                withPlayer(
                                                        Msg.of("agenda.afters.chooseTarget"),
                                                        player,
                                                        PlayerForm.REPRESENTATION),
                                                player),
                                        game,
                                        player,
                                        riderButtons);
                            }
                            case "ac" -> ActionCardHelper.playAC(event, game, player, after, game.getMainGameChannel());
                            case "agenda" ->
                                AgendaHelper.autoResolve(event, player, "autoresolve_manualcommittee", game);
                            case "monument" -> WftvMonumentsHandler.resolveQueuedMonumentAfter(game, player, after);
                        }
                        for (Player p2 : game.getRealPlayers()) {
                            if (!game.getStoredValue("preVoting" + p2.getFaction())
                                    .isEmpty()) {
                                erasePreVoteDueToAfterPlay(p2, game);
                            }
                            if (!game.getStoredValue("queuedAftersLockedFor" + p2.getFaction())
                                    .isEmpty()) {
                                continue;
                            }
                            game.setStoredValue(
                                    "queuedAfters",
                                    game.getStoredValue("queuedAfters").replace(p2.getFaction() + "_", ""));
                            game.setStoredValue(
                                    "declinedAfters",
                                    game.getStoredValue("declinedAfters").replace(p2.getFaction() + "_", ""));
                        }
                        resolveAfterQueue(event, game, true);
                        if (!alreadyPinged) {
                            for (Player p2 : game.getRealPlayers()) {
                                if (game.getStoredValue("queuedAfters").contains(p2.getFaction())
                                        || game.getStoredValue("declinedAfters").contains(p2.getFaction())) {
                                    continue;
                                }
                                List<String> afters = getPossibleAfterNames(p2);
                                SupportedLanguage lang = Lang.of(p2);
                                String msg = text(
                                        withPlayer(Msg.of("agenda.afters.reask"), p2, PlayerForm.REPRESENTATION)
                                                .with("count", Arg.count(afters.size())),
                                        lang,
                                        game);
                                msg = withPossibleList(msg, "agenda.afters.possibleList", afters, lang, game);
                                List<Button> buttons = new ArrayList<>();

                                buttons.add(
                                        Buttons.gray("queueAnAfter", Msg.of("agenda.afters.playAnAfter.button"), lang));
                                buttons.add(Buttons.passOnAfters(lang));
                                GMService.addForcePassAfterButtonForFowGM(game, p2, buttons);
                                MessageHelper.sendMessageToChannelWithButtons(p2.getCardsInfoThread(), msg, buttons);
                            }
                        }
                    }
                    return; // The person up has not yet decided whether to queue or not queue an after
                }
            }
            if (!game.isOmegaPhaseMode() && !game.isHiddenAgendaMode()) {
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(), Msg.of("agenda.afters.allPassed.voting"), game);
                AgendaHelper.startTheVoting(game);
            } else {
                if (AgendaHelper.getPlayersWhoNeedToPreVoted(game).isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(), Msg.of("agenda.afters.allPassed.voting"), game);
                    AgendaHelper.startTheVoting(game);
                } else {
                    MessageHelper.sendMessageToChannel(
                            game.getMainGameChannel(),
                            Msg.of("agenda.afters.allPassed.needPreVotes")
                                    .with(
                                            "count",
                                            Arg.count(AgendaHelper.getPlayersWhoNeedToPreVoted(game)
                                                    .size()))
                                    .with("hidden", game.isHiddenAgendaMode() ? "yes" : "no"),
                            game);
                    for (Player p2 : AgendaHelper.getPlayersWhoNeedToPreVoted(game)) {
                        sendToCardsInfo(
                                p2,
                                withPlayer(Msg.of("agenda.afters.waitingOnYourVote"), p2, PlayerForm.REPRESENTATION));
                    }
                }
            }
            game.setStoredValue("aftersResolved", "Yes");
        }
    }

    @ButtonHandler("pingNonresponders")
    public static void pingNonresponders(Game game, Player player) {
        AutoPingCron.pingMissingAgendaPlayers(game);
        String alreadyResolved = game.getStoredValue("whensResolved");
        int num = 0;
        if (alreadyResolved.isEmpty()) {
            for (Player p2 : game.getRealPlayers()) {
                if (game.getStoredValue("queuedWhens").contains(p2.getFaction())
                        || game.getStoredValue("declinedWhens").contains(p2.getFaction())) {
                    continue;
                }
                num++;
            }
        } else {
            for (Player p2 : game.getRealPlayers()) {
                if (game.getStoredValue("queuedAfters").contains(p2.getFaction())
                        || game.getStoredValue("declinedAfters").contains(p2.getFaction())) {
                    continue;
                }
                num++;
            }
        }
        boolean voting = game.isHiddenAgendaMode() || game.isOmegaPhaseMode();
        int voters = voting ? AgendaHelper.getPlayersWhoNeedToPreVoted(game).size() : 0;
        MessageHelper.sendMessageToCorrectChannel(
                player,
                withPlayer(Msg.of("agenda.whens.pingedNonresponders"), player, PlayerForm.UNFOGGED_NO_PING)
                        .with("count", Arg.count(num))
                        .with("voting", voting ? "yes" : "no")
                        .with("voters", Arg.count(voters)));
    }

    @ButtonHandler("queueAWhen")
    public static void queueAWhen(Game game, ButtonInteractionEvent event, Player player) {
        List<Button> buttons = getPossibleWhenButtons(player);
        if (buttons.isEmpty()) {
            sendToCardsInfo(player, Msg.of("agenda.whens.noneKnown"));
            return;
        }
        buttons.add(Buttons.passOnWhens(Lang.of(player)));
        GMService.addForcePassWhenButtonForFowGM(game, player, buttons);
        game.setStoredValue(
                "declinedWhens", game.getStoredValue("declinedWhens").replace(player.getFaction() + "_", ""));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        sendToCardsInfo(player, Msg.of("agenda.whens.queueButtons"), buttons);
    }

    @ButtonHandler("declineToQueueAWhen")
    public static void declineToQueueAWhen(Game game, ButtonInteractionEvent event, Player player) {
        game.setStoredValue("queuedWhens", game.getStoredValue("queuedWhens").replace(player.getFaction() + "_", ""));
        game.setStoredValue("declinedWhens", game.getStoredValue("declinedWhens") + player.getFaction() + "_");
        resolveWhenQueue(event, game);
        sendDeclinedWhen(player);
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        List<String> afters = getPossibleAfterNames(player);
        SupportedLanguage lang = Lang.of(player);
        String msg = text(
                withPlayer(Msg.of("agenda.afters.decideNow"), player, PlayerForm.UNFOGGED)
                        .with("count", Arg.count(afters.size())),
                lang,
                game);
        msg = withPossibleList(msg, "agenda.afters.possibleList", afters, lang, game);
        List<Button> buttons = new ArrayList<>();

        buttons.add(Buttons.gray("queueAnAfter", Msg.of("agenda.afters.playAnAfter.button"), lang));
        buttons.add(Buttons.passOnAfters(lang));
        GMService.addForcePassAfterButtonForFowGM(game, player, buttons);
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @ButtonHandler("queueAnAfter")
    public static void queueAnAfter(Game game, ButtonInteractionEvent event, Player player) {
        List<Button> buttons = getPossibleAferButtons(player);
        if (buttons.isEmpty()) {
            sendToCardsInfo(player, Msg.of("agenda.afters.noneKnown"));
            return;
        }
        buttons.add(Buttons.passOnAfters(Lang.of(player)));
        GMService.addForcePassAfterButtonForFowGM(game, player, buttons);
        game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "");
        game.setStoredValue(
                "declinedAfters", game.getStoredValue("declinedAfters").replace(player.getFaction() + "_", ""));
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        sendToCardsInfo(player, Msg.of("agenda.afters.queueButtons"), buttons);
    }

    @ButtonHandler("unlockQueuedAfters")
    public static void unlockQueuedAfters(Game game, ButtonInteractionEvent event, Player player) {
        game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        sendToCardsInfo(player, Msg.of("agenda.afters.unlocked"));
    }

    @ButtonHandler("declineToQueueAnAfter")
    public static void declineToQueueAnAfter(Game game, ButtonInteractionEvent event, Player player) {
        game.setStoredValue("queuedAfters", game.getStoredValue("queuedAfters").replace(player.getFaction() + "_", ""));
        game.setStoredValue("declinedAfters", game.getStoredValue("declinedAfters") + player.getFaction() + "_");
        sendDeclinedAfter(player);
        game.setStoredValue("queuedAftersLockedFor" + player.getFaction(), "Yes");
        if (!getPossibleAfterNames(player).isEmpty()) {
            List<Button> buttons = new ArrayList<>();
            buttons.add(
                    Buttons.red("unlockQueuedAfters", Msg.of("agenda.afters.beAskedAgain.button"), Lang.of(player)));
            sendToCardsInfo(player, Msg.of("agenda.afters.notAskedAgain"), buttons);
        }
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        offerPreVote(player);
        resolveAfterQueue(event, game);
        if (!game.getStoredValue("Pass On Shenanigans").contains(player.getFaction())) {
            offerShenanigansPrePass(player);
        }
    }

    private static boolean playerDoesNotHaveShenanigans(Player player) {
        Set<String> shenanigans = Set.of("deadly_plot", "bribery", "confounding", "confusing");
        if (player.getActionCards().keySet().stream().anyMatch(shenanigans::contains)) {
            return false;
        }
        if (player.hasPlanet("garbozia")) {
            return ActionCardHelper.getGarboziaActionCards(player.getGame()).keySet().stream()
                    .noneMatch(shenanigans::contains);
        }
        return true;
    }

    private static void offerPreVote(Player player) {

        Game game = player.getGame();
        int[] voteInfo = AgendaHelper.getVoteTotal(player, game);
        if (voteInfo[0] < 1) {
            return;
        }
        SupportedLanguage lang = Lang.of(player);
        String msg = text(withPlayer(Msg.of("agenda.preVote.offer"), player, PlayerForm.REPRESENTATION), lang, game);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.preVote(lang));
        if (player.hasAbility("future_sight")
                && game.getStoredValue("executiveOrder").isEmpty()) {
            msg += " " + text(Msg.of("agenda.preVote.futureSight"), lang, game);
        }

        msg += CryypterHelper.argentEnvoyReminder(player, game);

        Msg modeMessage = preVoteModeMessage(player, game);
        if (modeMessage != null) {
            msg = text(modeMessage, lang, game);
        }
        if (!game.isOmegaPhaseMode()) {
            buttons.add(Buttons.preAbstain(lang));
            buttons.add(Buttons.declineDeleteButtons(lang));
        }

        if (!game.getStoredValue("agendaChecksNBalancesAgainst").isEmpty()) {
            msg += " " + text(Msg.of("agenda.preVote.checksAndBalances"), lang, game);
        }
        MessageHelper.sendMessageToChannelWithButtons(player.getCardsInfoThread(), msg, buttons);
    }

    @Nullable
    private static Msg preVoteModeMessage(Player player, Game game) {
        boolean omega = game.isOmegaPhaseMode();
        if (!omega && !game.isHiddenAgendaMode()) {
            return null;
        }
        Player argent = Helper.getPlayerFromAbility(game, "zeal");
        if (argent == null) {
            return withPlayer(
                    Msg.of(omega ? "agenda.preVote.omega" : "agenda.preVote.hidden"),
                    player,
                    PlayerForm.REPRESENTATION);
        }
        if (argent == player) {
            return withPlayer(
                    Msg.of(omega ? "agenda.preVote.omega.zealSelf" : "agenda.preVote.hidden.zealSelf"),
                    player,
                    PlayerForm.REPRESENTATION);
        }
        return withPlayer(
                        Msg.of(omega ? "agenda.preVote.omega.zealOther" : "agenda.preVote.hidden.zealOther"),
                        player,
                        PlayerForm.REPRESENTATION)
                .with("zeal", "argent".equalsIgnoreCase(argent.getFaction()) ? "argent" : "other");
    }

    private static List<Button> getWhenButtons(Game game) {
        SupportedLanguage lang = Lang.of(game);
        Button playWhen = Buttons.red("play_when", Msg.of("agenda.whens.playWhen.button"), lang);
        Button noWhen = Buttons.blue("no_when", Msg.of("agenda.whens.noWhens.button"), lang, MiscEmojis.NoWhens);
        Button noWhenPersistent = Buttons.blue(
                "no_when_persistent", Msg.of("agenda.whens.noWhensPersistent.button"), lang, MiscEmojis.NoWhens);
        List<Button> whenButtons = new ArrayList<>(List.of(playWhen, noWhen, noWhenPersistent));
        Player quasher = Helper.getPlayerFromAbility(game, "quash");
        if (quasher != null && quasher.getStrategicCC() > 0) {
            String factionChecker = "FFCC_" + quasher.getFaction() + "_";
            SupportedLanguage quashLang = game.isFowMode() ? Lang.of(quasher) : lang;
            Button quashButton = Buttons.red(
                    factionChecker + "quash",
                    Msg.of("agenda.whens.quashAgenda.button"),
                    quashLang,
                    FactionEmojis.Xxcha);
            if (game.isFowMode()) {
                MessageHelper.sendMessageToChannelWithButton(
                        quasher.getPrivateChannel(),
                        text(Msg.of("agenda.whens.quashOffer"), quashLang, game),
                        quashButton);
            } else {
                whenButtons.add(quashButton);
            }
        }
        return whenButtons;
    }

    public static List<Button> getAfterButtons(Game game) {
        SupportedLanguage lang = Lang.of(game);
        List<Button> afterButtons = new ArrayList<>();
        Button playAfter = Buttons.red("play_after_Non-AC Rider", Msg.of("agenda.afters.playNonAcRider.button"), lang);
        if (game.isFowMode()) {
            afterButtons.add(playAfter);
        }

        if (ButtonHelper.shouldKeleresRiderExist(game) && !game.isFowMode()) {
            afterButtons.add(Buttons.gray(
                    "play_after_Keleres Rider",
                    Msg.of("agenda.afters.playKeleresRider.button"),
                    lang,
                    FactionEmojis.Keleres));
        }

        if (!game.isFowMode()
                && Helper.getDateDifference(game.getCreationDate(), Helper.getDateRepresentation(1705824000011L)) < 0) {
            for (Player player : game.getRealPlayers()) {
                String factionChecker = player.factionButtonChecker();
                String planet = "tarrock";
                if (player.getPlanets().contains(planet)
                        && !player.getExhaustedPlanetsAbilities().contains(planet)) {
                    afterButtons.add(Buttons.green(
                            factionChecker + "planetAbilityExhaust_" + planet,
                            Msg.of("agenda.responses.useTarrock.button"),
                            Lang.of(game),
                            player.getFactionEmoji()));
                }
                if (player.hasTech("thveylorg")
                        && player.getPlanets().contains("innersanctum")
                        && !player.getExhaustedPlanetsAbilities().contains("innersanctum")) {
                    afterButtons.add(Buttons.green(
                            factionChecker + "planetAbilityExhaust_innersanctum",
                            Msg.of("agenda.responses.sanctum.button"),
                            Lang.of(game),
                            player.getFactionEmoji()));
                }
            }
        }

        if (game.getPNOwner("dspnedyn") != null && !game.isFowMode()) {
            afterButtons.add(Buttons.gray(
                    "play_after_Edyn Rider",
                    Msg.of("agenda.responses.edyn.button"),
                    Lang.of(game),
                    FactionEmojis.edyn));
        }

        if (game.getPNOwner("dspnkyro") != null && !game.isFowMode()) {
            afterButtons.add(Buttons.gray(
                    "play_after_Kyro Rider",
                    Msg.of("agenda.responses.kyro.button"),
                    Lang.of(game),
                    FactionEmojis.kyro));
        }

        if (!game.isFowMode() && Helper.getPlayerFromAbility(game, "galactic_threat") != null) {
            Player nekroProbably = Helper.getPlayerFromAbility(game, "galactic_threat");
            String factionChecker = "FFCC_" + nekroProbably.getFaction() + "_";
            afterButtons.add(Buttons.gray(
                    factionChecker + "play_after_Galactic Threat Rider",
                    Msg.of("agenda.afters.galacticThreat.button"),
                    lang,
                    FactionEmojis.Nekro));
        }

        // conspirators
        if (Helper.getPlayerFromAbility(game, "conspirators") != null && !game.isFowMode()) {
            Player nekroProbably = Helper.getPlayerFromAbility(game, "conspirators");
            String factionChecker = "FFCC_" + nekroProbably.getFaction() + "_";
            afterButtons.add(Buttons.gray(
                    factionChecker + "play_after_Conspirators",
                    Msg.of("agenda.responses.conspirators.button"),
                    Lang.of(game),
                    FactionEmojis.zealots));
        }

        if (!game.isFowMode() && Helper.getPlayerFromUnlockedLeader(game, "keleresheroodlynn") != null) {
            Player keleresX = Helper.getPlayerFromUnlockedLeader(game, "keleresheroodlynn");
            String factionChecker = "FFCC_" + keleresX.getFaction() + "_";
            afterButtons.add(Buttons.gray(
                    factionChecker + "play_after_Keleres Xxcha Hero",
                    Msg.of("agenda.afters.keleresXxchaHero.button"),
                    lang,
                    FactionEmojis.Keleres));
        }

        if (!game.isFowMode() && Helper.getPlayerFromAbility(game, "radiance") != null) {
            Player edyn = Helper.getPlayerFromAbility(game, "radiance");
            String factionChecker = "FFCC_" + edyn.getFaction() + "_";
            afterButtons.add(Buttons.gray(
                    factionChecker + "play_after_Edyn Radiance Ability",
                    Msg.of("agenda.responses.radiance.button"),
                    Lang.of(game),
                    FactionEmojis.edyn));
        }

        if (!game.isFowMode() && Helper.getPlayerFromAbility(game, "radiance_br") != null) {
            Player edyn = Helper.getPlayerFromAbility(game, "radiance_br");
            String factionChecker = "FFCC_" + edyn.getFaction() + "_";
            afterButtons.add(Buttons.gray(
                    factionChecker + "play_after_Edyn Radiance Ability",
                    Msg.of("agenda.responses.radiance.button"),
                    Lang.of(game),
                    FactionEmojis.edyn));
        }

        for (Player p1 : game.isFowMode() ? List.<Player>of() : game.getRealPlayers()) {
            String factionChecker = "FFCC_" + p1.getFaction() + "_";
            if (p1.hasTechReady("dsedyng")) {
                afterButtons.add(Buttons.gray(
                        factionChecker + "play_after_Edyn Unity Algorithm",
                        Msg.of("agenda.responses.unity.button"),
                        Lang.of(game),
                        FactionEmojis.edyn));
            }
            if (p1.hasTechReady("thveylory")) {
                afterButtons.add(Buttons.gray(
                        factionChecker + "play_after_Veylor Kleptocratic Politics",
                        Msg.of("agenda.responses.klepto.button"),
                        Lang.of(game),
                        FactionEmojis.veylor));
            }
            if (game.getCurrentAgendaInfo().contains("Player")
                    && IsPlayerElectedService.isPlayerElected(game, p1, "committee")) {
                afterButtons.add(Buttons.gray(
                        factionChecker + "autoresolve_manualcommittee",
                        Msg.of("agenda.afters.committeeFormation.button"),
                        lang,
                        CardEmojis.Agenda));
            }
        }
        if (!game.isFowMode()) {
            CryypterHelper.addVotCAfterButtons(game, afterButtons);
        }
        afterButtons.add(Buttons.blue("no_after", Msg.of("agenda.afters.noAfters.button"), lang, MiscEmojis.NoAfters));
        afterButtons.add(Buttons.blue(
                "no_after_persistent", Msg.of("agenda.afters.noAftersPersistent.button"), lang, MiscEmojis.NoAfters));
        return afterButtons;
    }

    static List<Button> ownAfterButtons(Game game, Player player) {
        List<Button> buttons = new ArrayList<>();
        String factionChecker = player.factionButtonChecker();
        SupportedLanguage lang = Lang.of(player);
        if (player.hasAbility("galactic_threat")) {
            buttons.add(Buttons.gray(
                    factionChecker + "play_after_Galactic Threat Rider",
                    Msg.of("agenda.afters.galacticThreat.button"),
                    lang,
                    FactionEmojis.Nekro));
        }
        if (player.hasLeaderUnlocked("keleresheroodlynn")) {
            buttons.add(Buttons.gray(
                    factionChecker + "play_after_Keleres Xxcha Hero",
                    Msg.of("agenda.afters.keleresXxchaHero.button"),
                    lang,
                    FactionEmojis.Keleres));
        }
        if (player.hasAbility("radiance") || player.hasAbility("radiance_br")) {
            buttons.add(Buttons.gray(
                    factionChecker + "play_after_Edyn Radiance Ability",
                    Msg.of("agenda.responses.radiance.button"),
                    Lang.of(game),
                    FactionEmojis.edyn));
        }
        if (player.hasTechReady("dsedyng")) {
            buttons.add(Buttons.gray(
                    factionChecker + "play_after_Edyn Unity Algorithm",
                    Msg.of("agenda.responses.unity.button"),
                    Lang.of(game),
                    FactionEmojis.edyn));
        }
        if (player.hasTechReady("thveylory")) {
            buttons.add(Buttons.gray(
                    factionChecker + "play_after_Veylor Kleptocratic Politics",
                    Msg.of("agenda.responses.klepto.button"),
                    Lang.of(game),
                    FactionEmojis.veylor));
        }
        if (game.getCurrentAgendaInfo().contains("Player")
                && IsPlayerElectedService.isPlayerElected(game, player, "committee")) {
            buttons.add(Buttons.gray(
                    factionChecker + "autoresolve_manualcommittee",
                    Msg.of("agenda.afters.committeeFormation.button"),
                    lang,
                    CardEmojis.Agenda));
        }
        if (game.isVotcMode()) {
            CryypterHelper.addVotCAfterButtons(player, buttons);
        }
        return buttons;
    }

    private static void sendOwnAfterButtons(Game game) {
        if (!game.isFowMode()) {
            return;
        }
        for (Player player : game.getRealPlayers()) {
            List<Button> buttons = ownAfterButtons(game, player);
            if (!buttons.isEmpty()) {
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCardsInfoThread(),
                        withPlayer(Msg.of("agenda.afters.ownAfters"), player, PlayerForm.UNFOGGED),
                        Lang.of(player),
                        game,
                        buttons);
            }
        }
    }

    @ButtonHandler("play_after_")
    public static void playAfter(ButtonInteractionEvent event, Game game, Player player, String buttonID) {
        String riderName = EnvoyRiderIds.riderName(buttonID.replace("play_after_", ""));
        List<Button> riderButtons = AgendaRiderHelper.getAgendaButtons(riderName, game, player.factionButtonChecker());
        MessageChannel mainGameChannel = game.getMainGameChannel();
        String pnKey = "fin";

        if ("Keleres Rider".equalsIgnoreCase(riderName)
                || "Edyn Rider".equalsIgnoreCase(riderName)
                || "Kyro Rider".equalsIgnoreCase(riderName)) {
            if ("Keleres Rider".equalsIgnoreCase(riderName)) {
                for (String pn : player.getPromissoryNotes().keySet()) {
                    if (pn.contains("rider")) {
                        pnKey = pn;
                    }
                }
                if ("fin".equalsIgnoreCase(pnKey)) {
                    MessageHelper.sendMessageToChannel(
                            mainGameChannel,
                            withPlayer(Msg.of("agenda.rider.noKeleresRider"), player, PlayerForm.REPRESENTATION),
                            game);
                    return;
                }
                if (player.getFaction().contains("keleres")) {
                    MessageHelper.sendMessageToChannel(
                            mainGameChannel,
                            withPlayer(Msg.of("agenda.rider.ownPromissoryNote"), player, PlayerForm.REPRESENTATION),
                            game);
                    return;
                }
            } else if ("Edyn Rider".equalsIgnoreCase(riderName)) {
                for (String pn : player.getPromissoryNotes().keySet()) {
                    if (pn.contains("dspnedyn")) {
                        pnKey = pn;
                    }
                }
                if ("fin".equalsIgnoreCase(pnKey)) {
                    MessageHelper.sendMessageToChannel(
                            mainGameChannel,
                            Texts.getBean().render(Msg.of("agenda.responses.noEdyn"), Lang.of(game), game));
                    return;
                }
            } else if ("Kyro Rider".equalsIgnoreCase(riderName)) {
                for (String pn : player.getPromissoryNotes().keySet()) {
                    if (pn.contains("dspnkyro")) {
                        pnKey = pn;
                    }
                }
                if ("fin".equalsIgnoreCase(pnKey)) {
                    MessageHelper.sendMessageToChannel(
                            mainGameChannel,
                            Texts.getBean().render(Msg.of("agenda.responses.noKyro"), Lang.of(game), game));
                    return;
                }
            }

            ReactionService.addReaction(event, game, player, true, true, playingRider(player, riderName), ".");
            PromissoryNoteHelper.resolvePNPlay(pnKey, player, game, event);
        } else {
            ReactionService.addReaction(event, game, player, true, true, playingRider(player, riderName), ".");

            if (riderName.contains("Unity Algorithm")) {
                player.exhaustTech("dsedyng");
            }
            if (riderName.contains("Kleptocratic Politics")) {
                player.exhaustTech("thveylory");
            }
            if ("conspirators".equalsIgnoreCase(riderName)) {
                game.setStoredValue("conspiratorsFaction", player.getFaction());
                MessageHelper.sendMessageToChannel(
                        game.getMainGameChannel(),
                        game.getPing() + " "
                                + Texts.getBean().render(Msg.of("agenda.responses.conspirators"), Lang.of(game), game));
                if (!game.isFowMode()) {
                    AgendaHelper.listVoteCount(game, game.getMainGameChannel());
                }
            } else {
                MessageHelper.sendMessageToChannelWithFactionReact(
                        mainGameChannel,
                        text(Msg.of("agenda.rider.chooseTarget"), Lang.of(game), game),
                        game,
                        player,
                        riderButtons);
                if ("Keleres Xxcha Hero".equalsIgnoreCase(riderName)) {
                    Leader playerLeader = player.getLeader("keleresheroodlynn").orElse(null);
                    playerLeader = CryypterHelper.keleresHeroCheck(player, playerLeader);
                    if (playerLeader != null) {
                        Msg message = keleresHeroPurged(player, playerLeader);
                        player.removeLeader(playerLeader);
                        MessageHelper.sendMessageToChannel(event.getMessageChannel(), message, game);
                    }
                }
            }
        }
        // "dspnedyn"
        ButtonHelper.deleteMessage(event);
    }

    private static String playingRider(Player player, String riderName) {
        return correctChannelText(Msg.of("agenda.rider.playing").with("rider", Arg.raw(riderName)), player);
    }

    @Nullable
    private static String fogReaction(Game game, Player player, String key) {
        return game.isFowMode() ? correctChannelText(Msg.of(key), player) : null;
    }

    @ButtonHandler("no_when_persistent")
    public static void noWhenPersistent(ButtonInteractionEvent event, Player player, Game game) {
        String message = fogReaction(game, player, "agenda.whens.noWhensLockedIn");
        game.addPlayersWhoHitPersistentNoWhen(player.getFaction());
        ReactionService.addReaction(event, game, player, message);
        sendToCardsInfo(player, Msg.of("agenda.whens.persistentNoWhens"));
    }

    @ButtonHandler("no_after_persistent")
    public static void noAfterPersistent(ButtonInteractionEvent event, Player player, Game game) {
        String message = fogReaction(game, player, "agenda.afters.noAftersLockedIn");
        game.addPlayersWhoHitPersistentNoAfter(player.getFaction());
        ReactionService.addReaction(event, game, player, message);
        sendToCardsInfo(player, Msg.of("agenda.afters.persistentNoAfters"));
    }

    @ButtonHandler("no_after")
    public static void noAfter(ButtonInteractionEvent event, Player player, Game game) {
        String message = fogReaction(game, player, "agenda.afters.noAfters");
        game.removePlayersWhoHitPersistentNoAfter(player.getFaction());
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("no_when")
    public static void noWhen(ButtonInteractionEvent event, Player player, Game game) {
        String message = fogReaction(game, player, "agenda.whens.noWhens");
        game.removePlayersWhoHitPersistentNoWhen(player.getFaction());
        ReactionService.addReaction(event, game, player, message);
    }

    @ButtonHandler("play_when")
    public static void playWhen(ButtonContext context) {
        playWhen(context.getEvent(), context.getGame(), context.getPlayer(), context.getMainGameChannel());
    }

    private static void playWhen(
            ButtonInteractionEvent event, Game game, Player player, MessageChannel mainGameChannel) {
        ReactionCheckService.clearAllReactions(event);
        ReactionService.addReaction(
                event, game, player, true, true, correctChannelText(Msg.of("agenda.whens.isPlaying"), player));
        List<Button> whenButtons = getWhenButtons(game);
        MessageHelper.sendMessageToChannelWithPersistentReacts(
                mainGameChannel,
                text(Msg.of("agenda.whens.indicateAgain"), Lang.of(game), game),
                game,
                whenButtons,
                GameMessageType.AGENDA_WHEN);
        List<Button> afterButtons = getAfterButtons(game);
        MessageHelper.sendMessageToChannelWithPersistentReacts(
                mainGameChannel,
                text(Msg.of("agenda.afters.indicateAgain"), Lang.of(game), game),
                game,
                afterButtons,
                GameMessageType.AGENDA_AFTER);
        sendOwnAfterButtons(game);
        ButtonHelper.deleteMessage(event);
    }

    public static void erasePreVoteDueToAfterPlay(Player player, Game game) {
        game.setStoredValue("preVoting" + player.getFaction(), "");
        player.resetSpentThings();
        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        buttons.add(Buttons.preVote(lang));
        buttons.add(Buttons.preAbstain(lang));
        buttons.add(Buttons.dontDoAnything(lang));
        sendToCardsInfo(
                player, withPlayer(Msg.of("agenda.preVote.erased"), player, PlayerForm.REPRESENTATION), buttons);
    }
}
