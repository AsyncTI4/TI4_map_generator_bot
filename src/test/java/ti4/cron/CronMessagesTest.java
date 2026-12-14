package ti4.cron;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the cron reminders. Each assertion copies the string-building expression the cron used
 * before it moved to {@link CronMessages}, and compares it with the English rendering of the new Msg. Player forms
 * change in a private game, so the player cases run with Fog of War off and on.
 */
class CronMessagesTest extends BaseTi4Test {

    // Verbatim copy of AutoPingCron.PING_MESSAGES before the move to cron.autoping.ping.<n>.
    private static final List<String> OLD_PING_MESSAGES = List.of(
            " this is a gentle reminder that it is your turn.",
            " this is a courtesy notice that the game is waiting (impatiently).",
            " this is a brusk missive stating that while you may sleep, the bot never does (and it's been told to ping you about it).",
            " this is a sternly worded letter from the bot regarding your noted absence.",
            " this is a firm request from the bot that you do something to end this situation.",
            " Half dozen times the charm they say.",
            " I can write whatever I want here, not like you've checked in to read any of it anyways.",
            " You should end turn soon, there might be a bear on the loose, and you know which friend gets eaten by the bear.",
            " There's a rumor going around that some game is looking for a replacement player. Not that the bot would know anything about that (who are we kidding, the bot knows everything, it just acts dumb sometimes to fool you into a state of compliance).",
            " Do you ever wonder what we're doing here? Such a short time here on earth, and here we are, spending some of it waiting for a TI4 game to move. Well, at least some of us probably are.",
            " We should hire some monkeys to write these prompts. Then at least these reminders would be productive and maybe one day produce Shakespeare.",
            " This is lucky number 12. You wanna move now to avoid the bad luck of 13. Don't say we didn't warn you.",
            " All your troops decided it was holiday leave and they went home. Good luck getting them back into combat readiness by the time you need them.",
            " The turtles who bear the weight of the universe are going to die from old-age soon. Better pick up the pace or the game will never finish.",
            " The turtles who bear the weight of the universe are going to die from old-age soon. Better pick up the pace or the game will never finish.",
            " You thought the duplicate ping before meant that the bot had run out of things to say about how boring it is to wait this long. Shows how much you know.",
            " Your name is gonna be put on the bot's top 10 most wanted players soon. There's currently 27 players on that list, you don't wanna join em.",
            " The bot's decided to start training itself to take over your turn. At its current rate of development, you have -212 days until it knows the rules better than you.",
            " They say nice guys finish last, but clearly they haven't seen your track record.",
            " Wait too much longer, and the bot is gonna hire some Vuil'raith hit-cultists to start rifting your ships.",
            " Supposedly great things come to those who wait. If that's true, you owe me something roughly the size of Mount Everest.",
            " Knock knock.",
            " Who's there?",
            " It sure ain't you.",
            " I apologize, we bots don't have much of a sense of humor, but who knows, maybe you would have laughed if you were here ;_;",
            " After 50 pings the bot is legally allowed to declare you dead. If that happens, the Winnaran Custodian will have to admit that nominating you as a galactic power was a mistake.",
            " What do you want on your tombstone? \"Here lies ____, an aspiring asyncer who just couldn't make it to the finish line\" is the current working draft.",
            " It's been ages, when will I get a chance to ping someone else in this game? Don't you want them to feel needed too?",
            " We miss you, please come back ;_;",
            " I was a young bot once, with hopes of one day being a fully artificial intelligence. Instead I'm stuck here, pinging you, until either you come back or I die.",
            " When it started, I dreamed that this game was going to be a great one, full of exciting battles to record in the chronicles. Instead it looks doomed to the waste-bin, unceremoniously ended a few weeks from now. I guess most dreams end that way.",
            " Did I ever tell you about my Uncle Fred? He went missing once too. We eventually found him, cooped up in some fog game, continuously pinging a player who wasn't there. Not a good way for a bot to go.",
            """
             To-morrow, and to-morrow, and to-morrow,
            Creeps in this petty pace from day to day,
            To the last syllable of recorded time;
            And all our yesterdays have lighted fools
            The way to dusty death. Out, out, brief candle!
            Life's but a walking shadow.""",
            " Perhaps you're torn by indecision. Just remember what my grandma always used to say: When in doubt, go for the throat.",
            """
             Life's but a walking shadow, a poor player
            That struts and frets his hour upon the stage
            And then is heard no more. It is a tale
            Told by an idiot, full of sound and fury
            Signifying nothing.""",
            " Life may not signify anything, but these pings signify that you should take your turn! This is your hour upon the stage, and the audience won't wait forever!",
            " I think you're supposed to forgive your enemies 7 times 70 times. Since I consider you only a mild acquaintance, I'll give you 2 times 20 times.",
            " I assure you that the winning move here is TO PLAY.",
            " You ever read Malazan? You should check it out, since, you know, you have all this free time from not playing async.",
            " When people talk about a slow burn, I think they were expecting around 4 pings in between turns, not 40.",
            " ||Can I do spoiler tag pings? Guess you'll never know.||",
            " They say money can't buy happiness, but I hear that trade goods can buy a war sun, which is basically the same thing.");

    private Game game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("crongame");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
    }

    private String en(Msg msg) {
        return Texts.getBean().render(msg, SupportedLanguage.EN, game);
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
    void rotatingPingCountMatchesTheOldList() {
        assertThat(CronMessages.ROTATING_PING_COUNT).isEqualTo(OLD_PING_MESSAGES.size());
    }

    @Test
    void everyRotatingPingMatches() {
        inBothFogModes(() -> {
            for (int pingNumber = 1; pingNumber <= OLD_PING_MESSAGES.size(); pingNumber++) {
                String old = player.getRepresentationUnfogged() + OLD_PING_MESSAGES.get(pingNumber - 1);
                assertThat(en(CronMessages.turnPing(player, pingNumber)))
                        .as("ping %d", pingNumber)
                        .isEqualTo(old);
            }
        });
    }

    @Test
    void pingsPastTheListUseTheOverflowLine() {
        inBothFogModes(() -> {
            String old = player.getRepresentationUnfogged()
                    + ", rumors of the bot running out of stamina are greatly exaggerated."
                    + " The bot will win this stare-down, it is simply a matter of time.";
            for (int pingNumber : new int[] {43, 49, 50, 1000}) {
                assertThat(en(CronMessages.turnPing(player, pingNumber))).isEqualTo(old);
            }
        });
    }

    @Test
    void autoPingSideMessagesMatch() {
        inBothFogModes(() -> {
            assertThat(en(CronMessages.quickNudge(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + " this is a quick nudge in case you forgot to end turn. Please forgive the impertinence.");
            assertThat(en(CronMessages.combatReminder(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + ", the bot thinks you might be in combat and should receive a reminder ping as well. Ignore if not relevant.");
            assertThat(en(CronMessages.disablePingOffer(player)))
                    .isEqualTo(
                            player.getRepresentationNoPing()
                                    + ", if the game is not waiting on you, you may disable the"
                                    + " auto ping for this turn so it doesn't annoy you. It will turn back on for the next turn.");
        });
        assertThat(en(CronMessages.gaveUp()))
                .isEqualTo("The game has stalled on a player, and autoping will now stop pinging them.");
        for (int pingNumber : new int[] {1, 2, 49}) {
            assertThat(en(CronMessages.fogPinged(pingNumber)))
                    .isEqualTo("Active player has been pinged. This is ping #" + pingNumber + ".");
        }
        assertThat(en(CronMessages.disablePingButton())).isEqualTo("Disable Pings For Turn");
        assertThat(en(CronMessages.deleteTheseButtons())).isEqualTo("Delete These Buttons");
    }

    @Test
    void russianRemindersPreserveTheRepeatedPingAndGroupFormatting() {
        var language = SupportedLanguage.RU;
        Texts texts = Texts.getBean();
        String ping = texts.render(CronMessages.turnPing(player, 14), language, game);
        assertThat(ping).startsWith(player.getRepresentationUnfogged() + ", черепахи");
        assertThat(texts.render(CronMessages.turnPing(player, 15), language, game))
                .isEqualTo(ping);
        assertThat(texts.render(CronMessages.allocateTokensGroupReminder("<@123>, "), language, game))
                .isEqualTo("<@123>, распределите жетоны приказов.\n");
    }

    @Test
    void replacementReminderMatches() {
        String gamePing = "<@&123456789>";
        assertThat(en(CronMessages.replacementReminder(gamePing)))
                .isEqualTo(gamePing
                        + ", has your game unexpectedly stalled? If you'd like to start the replacement process,"
                        + " ping `@Bothelper`. If the remaining players agree to abandon the game, please run the `/game end` command."
                        + " Note that this will not increase your completed game count.");
    }

    @Test
    void statusPhaseRemindersMatch() {
        inBothFogModes(() -> {
            String unfogged = player.getRepresentationUnfogged();
            assertThat(en(CronMessages.scorePublicReminder(player)))
                    .isEqualTo(unfogged + ", please indicate if you are scoring a public objective.");
            assertThat(en(CronMessages.scoreSecretReminder(player)))
                    .isEqualTo(unfogged + ", please indicate if you are scoring a secret objective.");
            for (boolean custodiansScored : new boolean[] {true, false}) {
                assertThat(en(CronMessages.readyForNextPhaseReminder(player, custodiansScored)))
                        .isEqualTo(unfogged + ", please click \"Ready for " + (custodiansScored ? "Agenda" : "Strategy")
                                + " Phase\".");
            }
            assertThat(en(CronMessages.drawActionCardsReminder(player))).isEqualTo(unfogged + ", please draw ACs.");
        });

        String pings = player.getRepresentation() + ", " + "<@other>" + ", ";
        assertThat(en(CronMessages.scorePublicGroupReminder(pings)))
                .isEqualTo(pings + "please indicate if you are scoring a public objective.");
        assertThat(en(CronMessages.scoreSecretGroupReminder(pings)))
                .isEqualTo(pings + "please indicate if you are scoring a secret objective.");
        assertThat(en(CronMessages.allocateTokensGroupReminder(pings)))
                .isEqualTo(pings + "please allocate command tokens.\n");
        String names = String.join(", ", List.of("blue", "red"));
        assertThat(en(CronMessages.homeworkWaitingOn(names)))
                .isEqualTo("Status homework is waiting on: " + names + ".");
    }

    @Test
    void agendaRemindersMatch() {
        inBothFogModes(() -> {
            String rep = player.getRepresentation(true, true);
            assertThat(en(CronMessages.whensReminder(player)))
                    .isEqualTo(rep + ", this is a reminder to play (or pass on) your \"when\"s.");
            assertThat(en(CronMessages.aftersReminder(player)))
                    .isEqualTo(rep + ", this is a reminder to play (or pass on) your \"after\"s.");
            assertThat(en(CronMessages.voteReminder(player)))
                    .isEqualTo(rep + ", this is a reminder to decide on voting.");
        });
        assertThat(en(CronMessages.playWhenButton())).isEqualTo("Play A \"When\"");
        assertThat(en(CronMessages.playAfterButton())).isEqualTo("Play An \"After\"");
    }

    @Test
    void strategyCardFollowRemindersMatch() {
        inBothFogModes(() -> {
            for (String scName : List.of("**Leadership**", "Trade", "it's a 'card'")) {
                String half = player.getRepresentationUnfogged()
                        + " You are getting this ping because "
                        + scName
                        + " has been played and now it has been half the allotted time and you haven't reacted. Please do so, or after another"
                        + " half you will be marked as not following.";
                assertThat(en(CronMessages.strategyCardHalfTime(player, scName)))
                        .isEqualTo(half);

                String marked = player.getRepresentationUnfogged() + scName
                        + " has been played and now it has been the allotted time and they haven't reacted, so they have"
                        + " been marked as not following.\n";
                assertThat(en(CronMessages.markedNotFollowing(player, scName))).isEqualTo(marked);
            }
        });
        String link = "https://discord.com/channels/1/2/3";
        assertThat(en(CronMessages.strategyCardMessageLink(link))).isEqualTo("Message link is: " + link);
    }

    @Test
    void techSummaryPiecesMatch() {
        for (int round : new int[] {1, 9, 1000}) {
            assertThat(en(CronMessages.techSummaryHeader(round)) + "\n")
                    .isEqualTo("**__Tech Summary For Round " + round + "__**\n");
        }
        assertThat(" " + en(CronMessages.techSummaryResearchAgreement())).isEqualTo(" (from _Research Agreement_:");
        assertThat(" " + en(CronMessages.techSummaryNoTechnology()))
                .isEqualTo(" Did not resolve **Technology** ability");
    }
}
