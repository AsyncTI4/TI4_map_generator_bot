package ti4.service.turn;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.TextChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import ti4.discord.JdaService;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.helpers.StringHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.testUtils.BaseTi4Test;
import ti4.testUtils.discord.FakeDiscord;
import ti4.testUtils.discord.FakeMessage;

/**
 * Byte-identity oracles for the turn start / end / pass texts. Each assertion copies the string-building expression
 * the call site used before it moved to {@link TurnMessages}, and compares it with the English rendering of the new
 * Msg. Every case runs with Fog of War off and on, since most player forms change in a private game.
 */
class TurnMessagesTest extends BaseTi4Test {

    private static final int[] TURNS = {0, 1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 101, 111, 112, 113, 1000};
    private static final int[] ROUNDS = {1, 10, 1000};

    private final AtomicLong clock = new AtomicLong(1_800_000_000_000L);
    private FakeDiscord discord;
    private TextChannel channel;
    private Game game;
    private Player player;
    private Player next;

    @BeforeEach
    void setUp() {
        discord = new FakeDiscord(clock::get);
        JdaService.jda = discord.jda();
        JdaService.guildPrimary = discord.guild();
        channel = discord.createTextChannel("turngame-actions");

        game = new Game();
        game.setName("turngame");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        next = game.addPlayer("hacan-user", "hacan-user");
        next.setFaction("hacan");
        next.setColor("yellow");
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
    }

    /** Runs the check with Fog of War off, then on (a private game, so getRepresentation hides the faction). */
    // PlayerForm.FACTION_EMOJI renders fogSafeEmoji(): the faction emoji outside fog, the color chip in fog.
    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        assertThat(FoWHelper.isPrivateGame(game)).isTrue();
        check.run();
        game.setFowMode(false);
    }

    @Test
    void turnStartHeaderMatchesOldOrdinalText() {
        inBothFogModes(() -> {
            for (int turn : TURNS) {
                for (int round : ROUNDS) {
                    String old = player.getRepresentationUnfogged() + ", it is now your turn (your "
                            + StringHelper.ordinal(turn) + " turn of round " + round + ").";
                    assertThat(en(TurnMessages.turnStartHeader(player, turn, round)))
                            .as("turn %d round %d", turn, round)
                            .isEqualTo(old);
                }
            }
        });
    }

    @Test
    void consecutiveTurnsLineMatches() {
        String old =
                "\n-# All other players are passed; you will take consecutive turns until you pass, ending the Action Phase.";
        assertThat("\n" + en(TurnMessages.allOthersPassed())).isEqualTo(old);
    }

    @Test
    void nextPlayerNoteMatchesEveryBranch() {
        inBothFogModes(() -> {
            // -1 can happen when the current player is already passed; the old ternary printed "players are".
            for (int numUnpassed : new int[] {-1, 0, 1, 2, 5, 1000}) {
                for (boolean anyPassed : new boolean[] {true, false}) {
                    for (boolean pingNext : new boolean[] {true, false}) {
                        String ping = pingNext ? next.getRepresentationUnfogged() : next.getRepresentationNoPing();
                        String text = "\n-# " + ping + " will start their turn once you've ended yours. ";
                        if (!anyPassed) {
                            text += "All players are yet to pass.";
                        } else if (numUnpassed == 0) {
                            text += "No other players are unpassed.";
                        } else {
                            text += numUnpassed + " other player" + (numUnpassed == 1 ? " is" : "s are")
                                    + " still unpassed.";
                        }
                        assertThat("\n" + en(TurnMessages.nextPlayerNote(next, pingNext, anyPassed, numUnpassed)))
                                .as("unpassed %d anyPassed %s ping %s", numUnpassed, anyPassed, pingNext)
                                .isEqualTo(text);
                    }
                }
            }
        });
    }

    @Test
    void joinedTurnStartTextMatchesOldConcatenation() {
        String old = player.getRepresentationUnfogged() + ", it is now your turn (your " + StringHelper.ordinal(2)
                + " turn of round " + 3 + ")."
                + "\n-# " + next.getRepresentationNoPing() + " will start their turn once you've ended yours. "
                + 2 + " other player" + "s are" + " still unpassed.";
        List<Msg> lines =
                List.of(TurnMessages.turnStartHeader(player, 2, 3), TurnMessages.nextPlayerNote(next, false, true, 2));
        assertThat(TurnMessages.render(lines, SupportedLanguage.EN, game)).isEqualTo(old);
    }

    @Test
    void turnButtonsPromptMatchesIncludingTrailingSpace() {
        assertThat(en(TurnMessages.turnButtonsPrompt(null))).isEqualTo("Use buttons to do your turn. ");
        // pbd1000 / pbd100two show the first strategy card's initiative number.
        for (Object sc : new Object[] {1, 8, 1000}) {
            String old = "Use buttons to do your turn. " + "Your strategy card initiative number is " + sc + ".";
            assertThat(en(TurnMessages.turnButtonsPrompt(sc))).isEqualTo(old);
        }
    }

    @Test
    void statsChangedPingsMatch() {
        inBothFogModes(() -> {
            assertThat(en(TurnMessages.statsChangedStartedTurn(player)))
                    .isEqualTo(player.getRepresentation() + " stats changed: " + "started turn");
            assertThat(en(TurnMessages.statsChangedEndedTurn(player)))
                    .isEqualTo(player.getRepresentation() + " stats changed: " + "ended turn");
        });
    }

    @Test
    void endOfTurnTextsMatch() {
        String summary = " Moved 2 {cruisers} into 'Mecatol'. Passed.";
        inBothFogModes(() -> {
            for (int turn : TURNS) {
                for (int round : ROUNDS) {
                    String turnText = "(Turn " + turn + ", Round " + round + ") ";
                    assertThat(en(TurnMessages.fogTurnSummary(turn, round, summary)))
                            .isEqualTo("Your turn summary " + turnText + summary);
                    assertThat(en(TurnMessages.endOfTurnMapCaption(player, turn, round)))
                            .isEqualTo("End of Turn " + turn + ", Round " + round + " for "
                                    + player.getRepresentationNoPing() + ".");
                    assertThat(en(TurnMessages.fogEndOfTurnHeader(player, turn, round)))
                            .isEqualTo("# End of Turn " + turn + ", Round " + round + " for "
                                    + player.getRepresentation());
                    assertThat(en(TurnMessages.passMapCaption(player, turn, round)))
                            .isEqualTo("End of Turn (PASS) " + turn + ", Round " + round + " for "
                                    + player.fogSafeEmoji());
                }
                assertThat(en(TurnMessages.turnSummaryLine(player, turn, summary)))
                        .isEqualTo("(Turn " + turn + ") " + player.fogSafeEmoji() + summary);
            }
            assertThat(en(TurnMessages.endedTurn(player)))
                    .isEqualTo(player.getRepresentation(true, false) + " ended turn.");
            assertThat(en(TurnMessages.styxWin(player)))
                    .isEqualTo(player.getRepresentation() + " won by holding styx for a round.");
            assertThat(en(TurnMessages.sandbagPrompt(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " the bot could auto pass on scoring secrets for you in the "
                                    + "status phase if you cannot score any secrets. This might speed up the game as people won't be waiting on you in the cases "
                                    + "where you can score nothing. Do you want to enable this feature? Once you answer, you will not be asked again. ");
        });
        assertThat(en(TurnMessages.sandbagAllowButton())).isEqualTo("Allow the bot");
        assertThat(en(TurnMessages.sandbagManualButton())).isEqualTo("Always manual");
        assertThat(en(TurnMessages.treasureHuntersShuffled()))
                .isEqualTo("Shuffled the explore decks due to the treasure hunter ability");
        assertThat(en(TurnMessages.puppetsPrompt()))
                .isEqualTo("If _Puppets On A String_ is sabo'd, please use these buttons to start the status phase.");
        assertThat(en(TurnMessages.puppetsSabotagedButton()))
                .isEqualTo("Puppets On A String Sabo'd - Start Status Phase");
        assertThat(en(TurnMessages.puppetsNotSabotagedButton())).isEqualTo("Was Not Sabo'd");
        assertThat(en(TurnMessages.proveEnduranceLastPass()))
                .isEqualTo("You were the last player to pass, and so you may score _Prove Endurance_.");
    }

    @Test
    void endTurnAndPassButtonLabelsMatch() {
        for (int abilities : new int[] {0, 1, 2, 5}) {
            String endTurn = "End Turn";
            String pass = "Pass";
            if (abilities > 0) {
                endTurn += " (+" + abilities + (abilities > 1 ? " abilities)" : " ability)");
                pass += " (+" + abilities + (abilities > 1 ? " abilities)" : " ability)");
            }
            assertThat(en(TurnMessages.endTurnButton(abilities))).isEqualTo(endTurn);
            assertThat(en(TurnMessages.passButton(abilities))).isEqualTo(pass);
        }
    }

    @Test
    void turnEndPromptsMatch() {
        assertThat(en(TurnMessages.endOfTurnAbilitiesPrompt())).isEqualTo("Use buttons to do an end of turn ability");
        assertThat(en(TurnMessages.passingAbilitiesPrompt()))
                .isEqualTo("Use these buttons to do an ability when you pass.");
        assertThat(en(TurnMessages.setPathBeforeEndingTurn()))
                .isEqualTo("You cannot end turn until you set your path with the end of turn buttons.");
        assertThat(en(TurnMessages.chooseNextPath())).isEqualTo("Please choose your next turn's Path.");
        assertThat(en(TurnMessages.notActivePlayerToEndTurn()))
                .isEqualTo(
                        "You are not the active player. If you need to, you can force end the current player's turn with `/player turn_end`.");
        assertThat(en(TurnMessages.confirmEndTurnWhenNotActive()))
                .isEqualTo("You are not the active player. Confirm End Turn with YES.");
        assertThat(en(TurnMessages.notActivePlayerToPass()))
                .isEqualTo(
                        "You are not the active player. If you need to, you can force pass with `/player stats passed:y`.");
        assertThat(en(TurnMessages.strategyCardsNotPlayed()))
                .isEqualTo("You have not played your strategy cards, you cannot pass.");
    }

    @Test
    void passedTextMatchesWithAndWithoutOrdinianNote() {
        inBothFogModes(() -> {
            for (boolean autoPass : new boolean[] {true, false}) {
                for (boolean ordinianUnused : new boolean[] {true, false}) {
                    String text =
                            player.getRepresentation(true, false) + " has passed" + (autoPass ? " (preset)." : ".");
                    List<Msg> lines = new ArrayList<>();
                    lines.add(TurnMessages.passed(player, autoPass));
                    if (autoPass && ordinianUnused) {
                        text += "\n# They did not use the Ordinian ability. If this was a mistake, let them do so now.";
                        lines.add(TurnMessages.ordinianUnused());
                    }
                    assertThat(TurnMessages.render(lines, SupportedLanguage.EN, game))
                            .as("autoPass %s ordinian %s", autoPass, ordinianUnused)
                            .isEqualTo(text);
                }
            }
        });
    }

    @Test
    void passAbilityMessagesMatch() {
        String ccs = player.getCCRepresentation();
        inBothFogModes(() -> {
            assertThat(en(TurnMessages.petraPrompt(player)))
                    .isEqualTo(
                            player.getRepresentation() + ", you may exhaust _Petra_ to explore 1 planet you control.");
            assertThat(en(TurnMessages.aiDevelopmentAlgorithmOffer(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " since you have _AI Development Algorithm_, you may research 1 unit upgrade now for 6 influence.");
            assertThat(en(TurnMessages.aiDevelopmentAlgorithmButtonPrompt(player)))
                    .isEqualTo(player.getRepresentationUnfogged()
                            + " you may use the button to get your unit upgrade technology.");
            assertThat(en(TurnMessages.aiDevelopmentAlgorithmPropagation(player, ccs)))
                    .isEqualTo(player.getRepresentation()
                            + ", you would research a unit upgrade technology, but because of **Propagation**, you instead gain 3 command tokens."
                            + " Your current command tokens are " + ccs
                            + ". Use buttons to gain command tokens.");
            assertThat(en(TurnMessages.deliberateActionOffer(player)))
                    .isEqualTo(
                            player.getRepresentation() + ", since you have the **Deliberate Action** ability,"
                                    + " and passed while one of your command pools contained no tokens, you may gain 1 command token to that pool.");
            assertThat(en(TurnMessages.deliberateActionTokens(player, ccs)))
                    .isEqualTo(player.getRepresentationUnfogged() + "! Your current command tokens are " + ccs
                            + ". Use buttons to gain a command token.");
            assertThat(en(TurnMessages.lazaxGateFoldingPlaced(player)))
                    .isEqualTo(player.getRepresentation()
                            + " placed 2 infantry into coexistence on Mecatol Rex using _Lazax Gate Folding_.");
            assertThat(en(TurnMessages.lazaxGateFoldingFailed(player)))
                    .isEqualTo(player.getRepresentation() + " could not place infantry using _Lazax Gate Folding_.");
            assertThat(en(TurnMessages.lazaxGateFoldingNoOtherUnits(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " could not place infantry using _Lazax Gate Folding_ because no other player's units are on Mecatol Rex.");
            for (int[] change : new int[][] {{0, 1}, {3, 7}}) {
                int oldComm = change[0];
                int newComm = change[1];
                assertThat(en(TurnMessages.appliedBiothermics(player, oldComm, newComm)))
                        .isEqualTo(player.getRepresentation()
                                + " since you have _Applied Biothermics_, you gained 1 commodity for each passed player"
                                + " (commodities went from " + oldComm + " -> " + newComm + ").");
            }
            assertThat(en(TurnMessages.flaahOrbitals(player)))
                    .isEqualTo(player.getRepresentation()
                            + ", choose a non-Mecatol planet in or adjacent to your Monument's system "
                            + "to place 1 infantry with **Flaah Orbitals**. If it contains another player's units, "
                            + "the infantry will enter coexistence.");
        });
        String abilityName = Mapper.getPlanet("petra").getLegendaryAbilityName();
        assertThat(en(TurnMessages.petraButton(abilityName))).isEqualTo("Use " + abilityName);
    }

    @Test
    void turnPromptStillGetsTheTurnTag() {
        List<Button> buttons = new ArrayList<>(List.of(Buttons.red("passForRound", "Pass")));
        List<FakeMessage> before =
                List.copyOf(discord.channel(channel.getIdLong()).liveMessages());
        // The Msg overload must hand the rendered English text to the String overload, which tags the message TURN.
        try (MockedStatic<MessageHelper> helper = mockStatic(MessageHelper.class, CALLS_REAL_METHODS)) {
            MessageHelper.sendTurnButtonsToChannel(
                    channel, TurnMessages.turnButtonsPrompt(null), SupportedLanguage.EN, game, buttons);
            helper.verify(
                    () -> MessageHelper.sendTurnButtonsToChannel(channel, "Use buttons to do your turn. ", buttons));
        }
        List<FakeMessage> after =
                List.copyOf(discord.channel(channel.getIdLong()).liveMessages());
        assertThat(after).hasSize(before.size() + 1);

        // The legacy String send posts the same content (the send path trims the trailing space for both).
        MessageHelper.sendTurnButtonsToChannel(channel, "Use buttons to do your turn. ", buttons);
        List<FakeMessage> legacy = discord.channel(channel.getIdLong()).liveMessages();
        assertThat(legacy.getLast().content()).isEqualTo(after.getLast().content());
    }
}
