package ti4.service.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Message;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ComponentActionHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.LeaderEmojis;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;
import ti4.testUtils.discord.FakeMessage;

/**
 * Byte-identity oracles for the start-of-turn buttons. The oracle lists are built with the button factories and
 * label expressions StartTurnService used before its labels moved to turn.startButtons.* keys; the summaries compare
 * style, custom id, label and emoji of every button, in order.
 */
class StartOfTurnButtonsTest extends BaseTi4Test {

    private final AtomicLong clock = new AtomicLong(1_800_000_000_000L);
    private FakeDiscord discord;
    private TextChannel channel;
    private Game game;
    private Player player;
    private GenericInteractionCreateEvent event;

    @BeforeEach
    void setUp() {
        discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        channel = discord.createTextChannel("startturn-actions");

        game = new Game();
        game.setName("startturn");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        Player other = game.addPlayer("hacan-user", "hacan-user");
        other.setFaction("hacan");
        other.setColor("yellow");
        event = mock(GenericInteractionCreateEvent.class);
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    private List<Button> newButtons(boolean doneAction) {
        return StartTurnService.getStartOfTurnButtons(player, game, doneAction, event, false, SupportedLanguage.EN);
    }

    /** The old component action count, copied from getStartOfTurnButtons (no promissory notes in these fixtures). */
    private int oldComponentActionCount() {
        List<Button> acButtons = ActionCardHelper.getActionPlayActionCardButtons(player);
        int numOfComponentActions = ComponentActionHelper.getAllPossibleCompButtons(game, player, event)
                        .size()
                - 2
                - acButtons.size();
        if (game.isFowMode()) {
            numOfComponentActions += acButtons.size();
        }
        return numOfComponentActions;
    }

    /** The old list for a player with unplayed strategy cards and nothing else special, before any action. */
    private List<Button> oldFreshTurnButtons() {
        String factionChecker = player.factionButtonChecker();
        List<Button> old = new ArrayList<>();
        old.add(Buttons.green(factionChecker + "tacticalAction", "Tactical Action (" + player.getTacticalCC() + ")"));
        old.add(Buttons.green(
                factionChecker + "componentAction", "Component Action (" + oldComponentActionCount() + ")"));
        for (Integer SC : player.getSCs()) {
            if (!game.getPlayedSCs().contains(SC)) {
                String name = Helper.getSCName(SC, game);
                if ("pbd1000".equalsIgnoreCase(game.getName())) {
                    name += "(" + SC + ")";
                }
                old.add(Buttons.green(
                        factionChecker + "strategicAction_" + SC,
                        "Play " + name,
                        CardEmojis.getSCFrontFromInteger(SC)));
            }
        }
        for (Leader leader : player.getLeaders()) {
            LeaderModel leaderModel = Mapper.getLeader(leader.getId());
            if (!leader.isExhausted()
                    && !leader.isLocked()
                    && leaderModel.hasActionWindow()
                    && "naaluagent".equalsIgnoreCase(leader.getId())) {
                old.add(Buttons.gray(
                        factionChecker + "componentActionRes_leader_" + leader.getId(),
                        "Use " + leaderModel.getName(),
                        LeaderEmojis.getLeaderEmoji(leader)));
            }
        }
        old.addAll(oldTrailingButtons());
        return old;
    }

    private List<Button> oldTrailingButtons() {
        List<Button> old = new ArrayList<>();
        old.add(Buttons.TRANSACTION);
        old.add(Buttons.gray("getModifyTiles", "Modify Units"));
        if (game.isFowMode()) {
            old.add(Buttons.gray("showGameAgain", "Refresh Map"));
        } else {
            old.add(Buttons.gray("showMap", "Show Map"));
            old.add(Buttons.gray("showPlayerAreas", "Show Player Areas"));
        }
        return old;
    }

    private static List<String> summaries(List<Button> buttons) {
        return buttons.stream().map(StartOfTurnButtonsTest::summary).toList();
    }

    private static String summary(Button button) {
        return button.getStyle() + "|" + button.getCustomId() + "|" + button.getLabel() + "|"
                + (button.getEmoji() == null ? "" : button.getEmoji().getFormatted());
    }

    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        assertThat(FoWHelper.isPrivateGame(game)).isTrue();
        check.run();
        game.setFowMode(false);
    }

    @Test
    void freshTurnButtonsMatchTheOldLabels() {
        player.setSCs(new LinkedHashSet<>(List.of(2, 5)));
        inBothFogModes(() -> {
            for (int tacticalTokens : new int[] {0, 3, 16}) {
                player.setTacticalCC(tacticalTokens);
                assertThat(summaries(newButtons(false)))
                        .as("tactical %d fog %s", tacticalTokens, game.isFowMode())
                        .containsExactlyElementsOf(summaries(oldFreshTurnButtons()));
            }
        });
    }

    @Test
    void numberedStrategyCardsKeepTheOldPbd1000Label() {
        game.setName("pbd1000");
        player.setSCs(new LinkedHashSet<>(List.of(1, 18)));
        List<String> labels = newButtons(false).stream().map(Button::getLabel).toList();
        assertThat(labels)
                .contains("Play " + Helper.getSCName(1, game) + "(1)", "Play " + Helper.getSCName(18, game) + "(18)");
        assertThat(summaries(newButtons(false))).containsExactlyElementsOf(summaries(oldFreshTurnButtons()));
    }

    @Test
    void naaluAgentButtonMatchesTheOldLabel() {
        player.setSCs(new LinkedHashSet<>(List.of(4)));
        player.addLeader("naaluagent");
        List<Button> buttons = newButtons(false);
        assertThat(summaries(buttons)).containsExactlyElementsOf(summaries(oldFreshTurnButtons()));
        assertThat(buttons)
                .extracting(Button::getLabel)
                .contains("Use " + Mapper.getLeader("naaluagent").getName());
    }

    @Test
    void afterAnActionTheLabelsMatchTheOldOnes() {
        game.setJustPlayedComponentAC(true);
        inBothFogModes(() -> {
            String factionChecker = player.factionButtonChecker();
            List<Button> old = new ArrayList<>();
            old.add(ButtonHelper.getEndTurnButton(game, player));
            old.addAll(oldTrailingButtons());
            old.add(Buttons.red(factionChecker + "confirmSecondAction", "Use Ability To Do Another Action"));
            game.setJustPlayedComponentAC(true);
            assertThat(summaries(newButtons(true))).containsExactlyElementsOf(summaries(old));
        });
    }

    @Test
    void countLabelsKeepRawDigits() {
        for (int n : new int[] {-1, 0, 1, 5, 16, 1000, 12_345}) {
            assertThat(en(StartTurnMessages.tacticalActionButton(n))).isEqualTo("Tactical Action (" + n + ")");
            assertThat(en(StartTurnMessages.componentActionButton(n))).isEqualTo("Component Action (" + n + ")");
        }
    }

    @Test
    void strategyCardLabelsMatch() {
        for (String name : List.of("Leadership", "Warfare", "Mega's Card {1}")) {
            assertThat(en(StartTurnMessages.playStrategyCardButton(name))).isEqualTo("Play " + name);
            for (int sc : new int[] {1, 18, 1000}) {
                String numbered = name;
                numbered += "(" + sc + ")";
                assertThat(en(StartTurnMessages.playNumberedStrategyCardButton(name, sc)))
                        .isEqualTo("Play " + numbered);
            }
        }
    }

    @Test
    void leaderLabelsMatch() {
        for (String leaderId : List.of("naaluagent", "yssarilagent", "mahactcommander")) {
            String leaderName = Mapper.getLeader(leaderId).getName();
            assertThat(en(StartTurnMessages.useLeaderAsNaaluAgentButton(leaderId)))
                    .isEqualTo("Use " + leaderName + " as Naalu Agent");
            assertThat(en(StartTurnMessages.useLeaderButton(leaderId))).isEqualTo("Use " + leaderName);
        }
    }

    @Test
    void fixedLabelsMatch() {
        assertThat(en(StartTurnMessages.mahactCommanderButton())).isEqualTo("Use Mahact Commander");
        assertThat(en(StartTurnMessages.ministerOfWarButton())).isEqualTo("Use Minister of War");
        for (boolean owner : new boolean[] {true, false}) {
            String label = (owner ? "Use" : "Use/Request") + " Thunder's Paradox";
            assertThat(en(StartTurnMessages.thundersParadoxButton(owner))).isEqualTo(label);
        }
        assertThat(en(StartTurnMessages.neuralParasiteButton())).isEqualTo("Use Neural Parasite (Mandatory)");
        assertThat(en(StartTurnMessages.chaosMappingButton())).isEqualTo("Use Chaos Mapping");
        assertThat(en(StartTurnMessages.ahkSylFierButton())).isEqualTo("Use Ahk Syl Fier Ability");
        assertThat(en(StartTurnMessages.deployFlagshipButton())).isEqualTo("Deploy Flagship");
        assertThat(en(StartTurnMessages.releaseVortexerButton())).isEqualTo("Release Vortexer Infantry/Fighters");
        assertThat(en(StartTurnMessages.payToIgnoreLawsButton())).isEqualTo("Pay To Ignore Laws");
        assertThat(en(StartTurnMessages.transitDiodesButton())).isEqualTo("Exhaust Transit Diodes");
        assertThat(en(StartTurnMessages.psychoarcheologyButton())).isEqualTo("Use Psychoarcheology");
        assertThat(en(StartTurnMessages.modifyUnitsButton())).isEqualTo("Modify Units");
        assertThat(en(StartTurnMessages.sleeperTokenButton())).isEqualTo("Add a sleeper token");
        assertThat(en(StartTurnMessages.hyperGenomeButton())).isEqualTo("Use Hyper Genome on Someone Else");
        assertThat(en(StartTurnMessages.refreshMapButton())).isEqualTo("Refresh Map");
        assertThat(en(StartTurnMessages.showMapButton())).isEqualTo("Show Map");
        assertThat(en(StartTurnMessages.showPlayerAreasButton())).isEqualTo("Show Player Areas");
        assertThat(en(StartTurnMessages.anotherActionButton())).isEqualTo("Use Ability To Do Another Action");
        assertThat(en(StartTurnMessages.ralNelHeroPresetButton())).isEqualTo("Preset Ral Nel Hero");
        assertThat(en(StartTurnMessages.puppetsPrePlayButton())).isEqualTo("Pre-Play Puppets On A String");
        assertThat(en(StartTurnMessages.proveEnduranceQueueButton())).isEqualTo("Queue Prove Endurance");
        assertThat(en(StartTurnMessages.proveEnduranceDeclineButton())).isEqualTo("Decline Prove Endurance");
        assertThat(en(StartTurnMessages.acceptPathButton())).isEqualTo("Accept Path");
        assertThat(en(StartTurnMessages.refusePathButton())).isEqualTo("Refuse Path");
        assertThat(en(StartTurnMessages.fullWashButton())).isEqualTo("Full Wash");
        assertThat(en(StartTurnMessages.partialWashButton())).isEqualTo("Partial Wash");
    }

    @Test
    void puppetsPromptIsSentToTheCardsInfoThreadWithTheOldTextAndButtons() {
        Message anchor = channel.sendMessage("anchor").complete();
        ThreadChannel thread = channel.createThreadChannel("Cards Info-startturn-sol", anchor.getIdLong())
                .complete();
        Player threaded = spy(player);
        doReturn(thread).when(threaded).getCardsInfoThread();
        doReturn(List.of("puppetsonastring")).when(threaded).getPlayableActionCards();

        String oldText =
                "You have _Puppets On A String_ in your hand. If you're not about to pass, you can ignore this message."
                        + " Otherwise, you can use the preset button to automatically use it when the last player passes."
                        + " Don't worry, you can always unset the preset later if you decide you don't want to use it.";
        List<Button> oldButtons = List.of(
                Buttons.green("resolvePreassignment_Puppets On A String", "Pre-Play Puppets On A String"),
                Buttons.DECLINE_DELETE_BUTTONS);

        List<FakeMessage> live = discord.channel(thread.getIdLong()).liveMessages();
        int before = live.size();
        StartTurnService.getStartOfTurnButtons(threaded, game, false, event, false, SupportedLanguage.EN);
        List<FakeMessage> after = discord.channel(thread.getIdLong()).liveMessages();
        List<FakeMessage> sent = after.subList(before, after.size());

        assertThat(sent).hasSize(1);
        assertThat(sent.getFirst().content()).isEqualTo(oldText);
        assertThat(summaries(sent.getFirst().buttons())).containsExactlyElementsOf(summaries(oldButtons));
    }

    @Test
    void ralNelHeroPromptMatches() {
        String old =
                "You have Director Nel, the Ral Nel hero, unlocked. If you're not about to pass, you can ignore this message."
                        + " Otherwise, you can use the preset button to automatically use your hero when the last player passes."
                        + " Don't worry, you can always unset the preset later if you decide you don't want to use it.";
        assertThat(en(StartTurnMessages.ralNelHeroPrompt())).isEqualTo(old);
    }

    @Test
    void cardsInfoPingsMatch() {
        Player p2 = game.getPlayer("hacan-user");
        String link = "https://discord.com/channels/1/2/3";
        inBothFogModes(() -> {
            for (String sc : List.of("Leadership", "Mega's Card")) {
                StringBuilder exhausted = new StringBuilder();
                exhausted.append(p2.getRepresentationUnfogged());
                exhausted
                        .append(" You are getting this ping because **")
                        .append(sc)
                        .append("** has been played and now it is their turn again and you haven't reacted.")
                        .append(" If you already reacted, check if your reaction got undone.");
                assertThat(en(StartTurnMessages.exhaustedStrategyCardPing(p2, sc)))
                        .isEqualTo(exhausted.toString());

                String reminder = p2.getRepresentationUnfogged() + " Reminder: **" + sc
                        + "** has been played and you haven't reacted yet.";
                assertThat(en(StartTurnMessages.followReminder(p2, sc))).isEqualTo(reminder);
            }
            String visionaria = "<:emoji:1> _Visionaria Select_";
            String oldVisionaria = p2.getRepresentationUnfogged() + " You are getting this ping because " + visionaria
                    + " has been played and now it is their turn again and you haven't reacted."
                    + " If you already reacted, check if your reaction got undone.";
            assertThat(en(StartTurnMessages.visionariaPing(p2, visionaria))).isEqualTo(oldVisionaria);
        });
        assertThat(" " + en(StartTurnMessages.messageLink(link)) + "\n").isEqualTo(" Message link is: " + link + ".\n");
        for (int tg : new int[] {0, 1, 2, 1000}) {
            assertThat(en(StartTurnMessages.visionariaPingTradeGoods(tg)))
                    .isEqualTo("You currently have " + tg + (tg == 1 ? " trade good." : " trade goods."));
        }
    }

    @Test
    void strategyPoolReminderPluralMatches() {
        for (int n : new int[] {0, 1, 2, 3, 21, 1000}) {
            String old = "You currently have " + n + " command token" + (n == 1 ? "" : "s") + " in your strategy pool.";
            assertThat(en(StartTurnMessages.strategyPoolReminder(n)))
                    .as("tokens %d", n)
                    .isEqualTo(old);
        }
    }

    @Test
    void reviveInfantryMessagesMatch() {
        for (int n : new int[] {0, 1, 2, 3, 1000}) {
            String old = "Use buttons to revive infantry. You have " + n + " infantry left to revive.";
            assertThat(en(StartTurnMessages.reviveInfantryPrompt(n)))
                    .as("infantry %d", n)
                    .isEqualTo(old);
        }
        inBothFogModes(() -> {
            for (boolean spaceDock : new boolean[] {true, false}) {
                String msg = player.getRepresentation() + ", you had infantry II to be revived, but";
                String placement = spaceDock
                        ? " a planet containing your space dock"
                        : " any planets you control in your home system";
                msg += " the bot couldn't find" + placement + " to place them on";
                msg += ", so per the rules they now disappear into the ether.";
                assertThat(en(StartTurnMessages.reviveInfantryLost(player, spaceDock)))
                        .isEqualTo(msg);
            }
        });
    }

    @Test
    void pathMessagesMatch() {
        inBothFogModes(() -> {
            for (String path : List.of("Strategic Action", "Pass Action", "Tactical Action")) {
                String old = player.getRepresentation() + " The Starlit path points you towards a " + path + ".";
                assertThat(en(StartTurnMessages.pathPointsTowards(player, path)))
                        .isEqualTo(old);
            }
            assertThat(en(StartTurnMessages.pathPrompt(player)))
                    .isEqualTo(player.getRepresentation() + " use buttons to either accept or refuse the path");
        });
    }

    @Test
    void proveEnduranceAndWashPromptsMatch() {
        Player p2 = game.getPlayer("hacan-user");
        inBothFogModes(() -> {
            assertThat(en(StartTurnMessages.proveEnduranceQueuePrompt(player)))
                    .isEqualTo(player.getRepresentation()
                            + " All other players have passed. As such, when you pass, you could score _Prove Endurance_."
                            + " You may use these buttons to queue scoring this when you pass (or not).");
            assertThat(en(StartTurnMessages.redCreussWashPrompt(player, p2)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", both you and " + p2.getRepresentationNoPing()
                            + " have commodities."
                            + " You may use these buttons to wash them, should you both agree."
                            + "\n-# \"Partial Wash\" will only swap commodities for an equal number of commodities. \"Full Wash\" will also swap trade goods, to wash as many commodities as possible."
                            + " If both player have the same number of commodities, the buttons are identical.");
        });
    }

    @Test
    void futureMessagesMatchAndKeepStoredTextAsIs() {
        Player p2 = game.getPlayer("hacan-user");
        inBothFogModes(() -> {
            for (String stored : List.of("remember {0} the 'plan'", "line one\nline two", "#1 #2 {count}")) {
                assertThat(en(StartTurnMessages.futureMessageToSelf(player, stored)))
                        .isEqualTo(player.getRepresentationUnfogged() + " you left yourself the following message: \n"
                                + stored);
                assertThat(en(StartTurnMessages.futureMessageFromThePast(stored)))
                        .isEqualTo("This is a message sent from the past:\n" + stored);
            }
            assertThat(en(StartTurnMessages.futureMessageDelivered(p2)))
                    .isEqualTo(p2.getRepresentationUnfogged() + " your future message got delivered");
        });
    }

    @Test
    void missedFollowsTextMatchesTheOldConcatenation() {
        Game followGame = new Game();
        followGame.setName("followgame");
        Player holder = followGame.addPlayer("p1", "Player 1");
        holder.setFaction("sol");
        holder.setColor("blue");
        holder.setSCs(new LinkedHashSet<>(List.of(2)));
        Player follower = followGame.addPlayer("p2", "Player 2");
        follower.setFaction("hacan");
        follower.setColor("yellow");
        follower.setSCs(new LinkedHashSet<>(List.of(8)));
        followGame.setSCPlayed(2, true);

        for (int tokens : new int[] {0, 1, 3}) {
            follower.setStrategicCC(tokens);
            String old = follower.getRepresentationNoPing() + " Please resolve these before doing anything else:\n"
                    + "> " + followGame.getSCEmojiWordRepresentation(2) + "\n"
                    + "You currently have " + tokens + " command token" + (tokens == 1 ? "" : "s")
                    + " in your strategy pool.";
            assertThat(StartTurnService.getMissedSCFollowsText(followGame, follower, SupportedLanguage.EN))
                    .isEqualTo(old);
            assertThat(StartTurnService.getMissedSCFollowsText(followGame, follower))
                    .isEqualTo(old);
        }
    }

    @Test
    void appendStrategyPoolReminderKeepsTheOldText() {
        for (int tokens : new int[] {0, 1, 2, 3}) {
            player.setStrategicCC(tokens);
            StringBuilder legacy = new StringBuilder("prefix ");
            StartTurnService.appendStrategyPoolReminderIfHelpful(legacy, game, player);
            String old = "prefix You currently have " + tokens + " command token" + (tokens == 1 ? "" : "s")
                    + " in your strategy pool.";
            assertThat(legacy.toString()).isEqualTo(old);
        }
    }
}
