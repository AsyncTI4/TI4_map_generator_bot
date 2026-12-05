package ti4.service.strategycard;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.buttons.ButtonStyle;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.FoWHelper;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.service.emoji.MiscEmojis;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the strategy card play texts. Each assertion copies the string-building expression
 * PlayStrategyCardService used before it moved to {@link StrategyCardPlayMessages}, and compares it with the English
 * rendering of the new Msg. Player forms change in a private game, so the player cases run with Fog of War off and on.
 */
class StrategyCardPlayMessagesTest extends BaseTi4Test {

    private static final List<String> CARD_NAMES = List.of("Leadership", "**Trade**", "Kyro's \"Cursed\" Card");

    private Game game;
    private Player player;
    private Player other;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("scgame");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        other = game.addPlayer("hacan-user", "hacan-user");
        other.setFaction("hacan");
        other.setColor("yellow");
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
    void headerMatchesEveryPlayVerbWithAndWithoutTheActor() {
        Map<StrategyCardPlayKind, String> oldVerbs = Map.of(
                StrategyCardPlayKind.PLAYED, "played",
                StrategyCardPlayKind.OVERRULED, "overruled",
                StrategyCardPlayKind.OVERTHROWN, "overthrown",
                StrategyCardPlayKind.TEMPORAL_DISSIDENCE, "resolved via Temporal Dissidence",
                StrategyCardPlayKind.STRATEGIC_FLUIDITY, "resolved via Strategic Fluidity");
        assertThat(oldVerbs).hasSize(StrategyCardPlayKind.values().length);
        String emojiWord = "<:sc1:123> **Leadership**";
        inBothFogModes(() -> oldVerbs.forEach((kind, verb) -> {
            for (boolean fog : new boolean[] {false, true}) {
                StringBuilder old = new StringBuilder();
                old.append(emojiWord).append(" ").append(verb);
                if (!fog) {
                    old.append(" by ").append(player.getRepresentation());
                }
                old.append(".");
                assertThat(en(StrategyCardPlayMessages.header(emojiWord, kind, player, fog)))
                        .as("%s fog %s", kind, fog)
                        .isEqualTo(old.toString());
            }
        }));
    }

    @Test
    void playMessagesMatch() {
        String pings = player.getRepresentation() + ", " + other.getRepresentation();
        assertThat(en(StrategyCardPlayMessages.chooseWithButtons(pings)))
                .isEqualTo(pings + ", please indicate your choice with these buttons.");
        assertThat(en(StrategyCardPlayMessages.chooseWithButtons()))
                .isEqualTo("Please indicate your choice with these buttons.");
        assertThat(en(StrategyCardPlayMessages.buttonsWorkInThread()))
                .isEqualTo("These buttons will work inside the thread.");
        assertThat(en(StrategyCardPlayMessages.fogPlayed("<:blue:1>")))
                .isEqualTo("Strategy card played. " + "<:blue:1>");
        assertThat(en(StrategyCardPlayMessages.secondaryOrderHeader()) + "\n")
                .isEqualTo("__Order for performing the secondary ability:__\n");
        assertThat(en(StrategyCardPlayMessages.endTurnOrAnotherAction()))
                .isEqualTo("Use the buttons to end turn or take another action.");
        assertThat(en(StrategyCardPlayMessages.noQueueingForWinnuHero()))
                .isEqualTo(
                        "### No queuing will occur if secrets are drawn off of this. Handle timing yourselves if relevant.");
        assertThat(en(StrategyCardPlayMessages.executiveSanctionsReminder()))
                .isEqualTo(
                        "## Friendly reminder that _Executive Sanctions_ is a law in play, and so the action card hand limit is 3 instead of 7.");
        String gamePing = "<@&42>";
        assertThat(en(StrategyCardPlayMessages.twilightsFallWarfareNote(gamePing)))
                .isEqualTo(
                        "## " + gamePing
                                + " Dane has said that if you are using the secondary to produce at home, you do not need to spend the 4 resources.");
    }

    @Test
    void cardNameMessagesMatch() {
        inBothFogModes(() -> {
            for (String stratCardName : CARD_NAMES) {
                assertThat(en(StrategyCardPlayMessages.alreadyPlayed(stratCardName)))
                        .isEqualTo("**" + stratCardName + "** has already been played previously.");
                assertThat(en(StrategyCardPlayMessages.coupEndTurnPrompt(stratCardName)))
                        .isEqualTo("Use buttons to end turn, or, if _Coup D'etat_ is Sabo'd, play **" + stratCardName
                                + "**.");
                assertThat(en(StrategyCardPlayMessages.coupNotice(player, stratCardName)))
                        .isEqualTo(
                                player.getRepresentation()
                                        + " you have been Coup'd due to attempting to play **" + stratCardName
                                        + "**. If this is a mistake or the _Coup D'etat_ is Sabo'd, feel free to play **"
                                        + stratCardName
                                        + "**. Otherwise, please end turn after doing any end of turn abilities you wish to perform.");
                assertThat(en(StrategyCardPlayMessages.groupOverview(stratCardName, player)))
                        .isEqualTo("**" + stratCardName + "** played by " + player.getRepresentationNoPing());
                assertThat(en(StrategyCardPlayMessages.privateFollowOffer(player, stratCardName)))
                        .isEqualTo(player.getRepresentationUnfogged() + ", **" + stratCardName
                                + "** was played. You may use your faction ability with this button.");
            }
        });
    }

    @Test
    void autoNoFollowNoticesMatch() {
        for (String stratCardName : CARD_NAMES) {
            assertThat(en(StrategyCardPlayMessages.autoNoFollowNoStrategyTokens(stratCardName)))
                    .isEqualTo(
                            "You were automatically marked as not following **" + stratCardName
                                    + "**, because the bot believes you can't follow due to a lack of command tokens in your strategy pool.");
            assertThat(en(StrategyCardPlayMessages.autoNoFollowNoHomeSpaceDock(stratCardName)))
                    .isEqualTo("You were automatically marked as not following **"
                            + stratCardName
                            + "** because the bot does not believe you have a space dock in your home system.");
            assertThat(en(StrategyCardPlayMessages.autoNoFollowPreDeclined(stratCardName)))
                    .isEqualTo("You were automatically marked as not following **"
                            + stratCardName
                            + "** because you told the bot earlier that you wished to pass on it.");
            for (int scored : new int[] {0, 3, 1000}) {
                assertThat(en(StrategyCardPlayMessages.autoNoFollowAllSecretsScored(stratCardName, scored)))
                        .isEqualTo("You were automatically marked as not following **" + stratCardName
                                + "** because the bot believes you have already scored all "
                                + scored + " of your secret objectives.");
            }
        }
    }

    @Test
    void followWithMessagesMatch() {
        inBothFogModes(() -> {
            for (String stratCardName : CARD_NAMES) {
                String sillySpelling = "Scepter of Emelpar";
                assertThat(en(StrategyCardPlayMessages.followWithEmelpar(player, stratCardName, sillySpelling)))
                        .isEqualTo(player.getRepresentationUnfogged() + ", you may follow **" + stratCardName
                                + "** with the _" + sillySpelling + "_.");
                for (boolean followerHasYssaril : new boolean[] {true, false}) {
                    for (boolean primaryHasYssaril : new boolean[] {true, false}) {
                        String old = player.getRepresentationUnfogged() + " You may follow **" + stratCardName
                                + "** with "
                                + (followerHasYssaril ? "Clever Clever " : "")
                                + "Jae Mir Kan, the Mahact"
                                + (primaryHasYssaril ? "/Yssaril" : "") + " agent.";
                        assertThat(en(StrategyCardPlayMessages.followWithMahactAgent(
                                        player, stratCardName, followerHasYssaril, primaryHasYssaril)))
                                .isEqualTo(old);
                    }
                }
            }
            assertThat(en(StrategyCardPlayMessages.followWithAcquiescence(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + " you may use this button to play _Acquiescence_ to perform the secondary without spending a command token from your strategy pool.");
            assertThat(en(StrategyCardPlayMessages.ministerOfSciences(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + ", you have been elected as Minister of Sciences, so you do not need to pay resources to research off of technology. ");
        });
    }

    @Test
    void followSummaryPiecesMatch() {
        assertThat(en(StrategyCardPlayMessages.followSummaryHeader()) + "\n").isEqualTo("## __Following Summary__\n");
        String representation = player.getRepresentationNoPing();
        assertThat(en(StrategyCardPlayMessages.followSummaryPlayedTheCard(representation)))
                .isEqualTo(representation + " played the SC");
    }

    @Test
    void politicsMessagesMatch() {
        inBothFogModes(() -> {
            assertThat(en(StrategyCardPlayMessages.politicsChooseSpeaker(player, MiscEmojis.SpeakerToken)))
                    .isEqualTo(player.getRepresentation()
                            + ", please, __before__ you draw your action cards or look at agendas, choose a faction below to receive the Speaker token."
                            + MiscEmojis.SpeakerToken);
            assertThat(en(StrategyCardPlayMessages.politicsDrawAgendas(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " __after__ assigning speaker, use this button to look at the top agendas, which will be shown to you in your `#cards-info` thread.");
        });
    }

    @Test
    void tradeMessagesMatch() {
        inBothFogModes(() -> {
            assertThat(en(StrategyCardPlayMessages.tradeForceReplenish(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + " you may force players to replenish commodities. This is normally done in order to trigger a _Trade Agreement_ or because of a pre-existing deal."
                                    + " This is not required, and not advised if you are offering them a conditional replenishment. If you're offering them a conditional replenishment, it is advised to let them press replenish (or replenish and wash) themselves, since them pressing that can act as their acceptance of the deal. The bot will not auto-deduct a strategy command token.");
            assertThat(en(StrategyCardPlayMessages.tradeOwnAgreementElsewhere(other)))
                    .isEqualTo(
                            "Heads up, " + other.getRepresentationUnfogged()
                                    + ", **Trade** has just been played and this is a reminder that you do not hold your _Trade Agreement_.");
            for (boolean holderIsTradePlayer : new boolean[] {true, false}) {
                String message3 = "Heads up, " + other.getRepresentationUnfogged()
                        + ", **Trade** has just been played and this is a reminder that you hold the _Trade Agreement_ of "
                        + "red" + ". ";
                if (holderIsTradePlayer) {
                    message3 +=
                            "If you force that player to replenish commodities, then you will be prompted to play the _Trade Agreement_.";
                } else {
                    message3 += "If you work out a deal with the **Trade** holder,"
                            + " they may force the player to replenish commodities, and then you will be prompted to play the _Trade Agreement_.";
                }
                assertThat(en(StrategyCardPlayMessages.tradeHoldAgreement(other, "red", holderIsTradePlayer)))
                        .isEqualTo(message3);
            }
        });
        assertThat(en(StrategyCardPlayMessages.tradeGuildShips()))
                .isEqualTo(
                        "The **Trade** player has the **Guild Ships** ability, and thus may perform transactions with all players.");
        assertThat(en(StrategyCardPlayMessages.tradeConvoys()))
                .isEqualTo(
                        "The **Trade** player has _Trade Convoys_, and thus may perform transactions with all players.");
        assertThat(en(StrategyCardPlayMessages.tradeAgeOfCommerce()))
                .isEqualTo(
                        "The Age of Commerce Galactic event is in play, and thus the **Trade** player may perform transactions with all players.");
        assertThat(en(StrategyCardPlayMessages.tradeNeighborsHeader()))
                .isEqualTo("__Are__ neighbors with the **Trade** holder:");
        assertThat(en(StrategyCardPlayMessages.tradeNotNeighborsHeader()))
                .isEqualTo("__Not__ neighbors with the **Trade** holder:");
        assertThat(en(StrategyCardPlayMessages.tradeNeighborsWithAll()))
                .isEqualTo("The **Trade** player is neighbors with __all__ other players.");
        assertThat(en(StrategyCardPlayMessages.tradeNeighborsWithNone()))
                .isEqualTo("The **Trade** player is neighbors with __no__ other players.");
        String spaceStation = " <:hacan:1> <:sol:2>";
        assertThat(en(StrategyCardPlayMessages.tradeSpaceStation(spaceStation)))
                .isEqualTo(
                        "The **Trade** player has a space station and can transact with players who also have a space station ("
                                + spaceStation + ").");
    }

    @Test
    void followButtonsKeepIdStyleAndLabel() {
        assertSameButton(
                StrategyCardPlayMessages.followButton(4, SupportedLanguage.EN),
                Buttons.green("sc_follow_" + 4, "Spend A Strategy Token"));
        assertSameButton(
                StrategyCardPlayMessages.tradeFollowButton(SupportedLanguage.EN),
                Buttons.green("sc_trade_follow", "Spend A Strategy Token"));
        assertSameButton(
                StrategyCardPlayMessages.noFollowButtonBlue(4, SupportedLanguage.EN),
                Buttons.blue("sc_no_follow_" + 4, "Not Following"));
        assertSameButton(
                StrategyCardPlayMessages.noFollowButtonRed(2, SupportedLanguage.EN),
                Buttons.red("sc_no_follow_" + 2, "Not Following"));
    }

    @Test
    void officialCardButtonsKeepTheirLabels() {
        Map<String, String> oldLabels = Map.ofEntries(
                Map.entry("scs.play.requestAllFollow.button", "Request All Resolve Now"),
                Map.entry("scs.play.doAnotherAction.button", "Do Another Action"),
                Map.entry("scs.play.endTurnWhenAllReacted.button", "End Turn When All Have Reacted"),
                Map.entry("scs.play.fleetLogisticsWhenAllReacted.button", "Use Fleet Logistics When All Have Reacted"),
                Map.entry("scs.play.endTurnWhenSpliceEnds.button", "End Turn When Splice Ends"),
                Map.entry("scs.followWith.acquiescence.button", "Use Acquiescence"),
                Map.entry("scs.followWith.nekroPropagation.button", "Get Command Tokens"),
                Map.entry("scs.followWith.titansMech.button", "Deploy Titan Mech + Infantry"),
                Map.entry("scs.politics.drawAgendas.button", "Draw 2 Agendas"),
                Map.entry("scs.trade.sendTradeGood.button", "Send 1 Trade Good"),
                Map.entry("scs.trade.sendDebt.button", "Send 1 Debt"),
                Map.entry("scs.trade.replenishAndWash.button", "Replenish and Wash"),
                Map.entry("scs.diplomacy.diploSystem.button", "Diplo A System"),
                Map.entry("scs.construction.useProduction.button", "[Primary] Use Production"),
                Map.entry("scs.warfare.primary.button", "Do Warfare Primary"),
                Map.entry("scs.warfare.tacticalAction.button", "Warfare Tactical Action"),
                Map.entry("scs.technology.getTechnology.button", "Get a Technology"),
                Map.entry("scs.imperial.scoreImperial.button", "Score Imperial"),
                Map.entry("scs.imperial.scorePublic.button", "Score A Public"),
                Map.entry("scs.twilightsFall.startSplice.button", "Start Splice"),
                Map.entry("scs.twilightsFall.participateInSplice.button", "Participate In Splice"),
                Map.entry("scs.twilightsFall.ready2Planets.button", "Ready 2 Planets"),
                Map.entry("scs.twilightsFall.resolveProduction.button", "Resolve PRODUCTION In A System"),
                Map.entry("scs.twilightsFall.addSpliceCard.button", "Spend 3R And 3I To Add A Splice Card"),
                Map.entry("scs.twilightsFall.drawParadigm.button", "Draw Paradigm"));
        oldLabels.forEach((key, label) -> assertThat(en(Msg.of(key))).as(key).isEqualTo(label));
        assertThat(en(Msg.of("scs.followWith.emelpar.button").with("relic", "Scepter of Emelpar")))
                .isEqualTo("Exhaust " + "Scepter of Emelpar");
    }

    private static void assertSameButton(Button actual, Button expected) {
        assertThat(actual.getCustomId()).isEqualTo(expected.getCustomId());
        assertThat(actual.getLabel()).isEqualTo(expected.getLabel());
        assertThat(actual.getStyle()).isEqualTo(expected.getStyle());
        assertThat(actual.getStyle()).isNotEqualTo(ButtonStyle.UNKNOWN);
    }
}
