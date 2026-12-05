package ti4.helpers;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Byte-identity oracles for the strategy card follow texts in ButtonHelperSCs. Each assertion copies the
 * string-building expression the class used before it moved to {@link StrategyCardFollowMessages}, and compares it
 * with the English rendering. Player forms change in a private game, so the player cases run with Fog of War off and
 * on.
 */
class StrategyCardFollowMessagesTest extends BaseTi4Test {

    private static final List<String> CARD_NAMES = List.of("Leadership", "**Trade**", "Kyro's \"Cursed\" Card");

    private Game game;
    private Player player;
    private Player other;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setName("scfollow");
        player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        other = game.addPlayer("hacan-user", "hacan-user");
        other.setFaction("hacan");
        other.setColor("yellow");
    }

    private String en(Msg msg) {
        return StrategyCardFollowMessages.render(msg, SupportedLanguage.EN, game);
    }

    private void inBothFogModes(Runnable check) {
        game.setFowMode(false);
        check.run();
        game.setFowMode(true);
        check.run();
        game.setFowMode(false);
    }

    // ReactionService puts the player in front of a reaction text and collapses the double space a leading space
    // would make, so reaction texts that lost their leading space still post the same message.
    private String asReaction(String reaction) {
        return (player.getRepresentation(false, false) + " " + reaction).replace("  ", " ");
    }

    @Test
    void followTokenTextsMatch() {
        for (String card : CARD_NAMES) {
            String msgStart = " following to perform the secondary ability of " + "**" + card + "**" + ".";
            assertFollowToken(
                    "scs.followToken.spent", card, msgStart + " 1 command token has been spent from strategy pool.");
            assertFollowToken(
                    "scs.followToken.administrativeExemption",
                    card,
                    msgStart + " No command token was spent due to _Administrative Exemption_.");
            assertFollowToken(
                    "scs.followToken.endorse",
                    card,
                    msgStart + " You are elected for _Endorse_, so you do not spend a token.");
            assertFollowToken(
                    "scs.followToken.freeMarketCapitalism",
                    card,
                    msgStart + " No command token was spent due to _Free Market Capitalism_.");
            assertFollowToken(
                    "scs.followToken.netRunnersCommander",
                    card,
                    msgStart + " No command token was spent due to **Tek Mir-un**, the Net-Runners commander.");
        }
        String anyCardStart = " following to perform the secondary ability of " + "a strategy card" + ".";
        assertFollowToken(
                "scs.followToken.spent", null, anyCardStart + " 1 command token has been spent from strategy pool.");
        assertThat(en(StrategyCardFollowMessages.noFollowToken()))
                .isEqualTo(" have 0 command tokens in strategy pool, **can't follow.**");
    }

    private void assertFollowToken(String key, String card, String old) {
        assertThat(en(StrategyCardFollowMessages.followToken(key, card)))
                .as(key)
                .isEqualTo(old);
    }

    @Test
    void everyFollowTokenOutcomeHasItsText() {
        for (FollowTokenSpend.Outcome outcome : FollowTokenSpend.Outcome.values()) {
            Msg msg = outcome.key() == null
                    ? StrategyCardFollowMessages.noFollowToken()
                    : StrategyCardFollowMessages.followToken(outcome.key(), "Trade");
            assertThat(en(msg)).as(outcome.name()).startsWith(" ").doesNotContain("{");
        }
    }

    @Test
    void followReactionsMatch() {
        for (String card : CARD_NAMES) {
            String suffix = " **" + card + "**";
            assertThat(asReaction(en(StrategyCardFollowMessages.notFollowing(card))))
                    .isEqualTo(asReaction("is not following" + suffix + "."));
        }
        assertThat(en(StrategyCardFollowMessages.notFollowing())).isEqualTo("is not following" + "" + ".");
        assertThat(en(StrategyCardFollowMessages.diplomaticImmunity()))
                .isEqualTo("is following **Diplomacy** without spending a command token due to _Diplomatic Immunity_.");
        assertThat(en(StrategyCardFollowMessages.reactFailed()))
                .isEqualTo(
                        "Hey, something went wrong leaving a react. Try following anyways and if it spends a strategy token, given yourself one back with `/player cc`.");
        inBothFogModes(() -> assertThat(en(StrategyCardFollowMessages.holdsCard(player)))
                .isEqualTo(player.getRepresentation()
                        + " you currently hold this strategy card and therefore should not be spending a command token here."
                        + "\nYou may override this protection by running `/player stats strategy_cc:-1`."));
    }

    @Test
    void preDeclineTextsAndButtonsMatch() {
        for (String card : CARD_NAMES) {
            assertThat(en(StrategyCardFollowMessages.decidingLater(card)))
                    .isEqualTo("Deciding later for **" + card + "**.");
            assertThat(en(StrategyCardFollowMessages.prePassing(card)))
                    .isEqualTo("Pre-passing on following **" + card + "**.");
            assertSameButton(
                    StrategyCardFollowMessages.dontFollow(3, card, SupportedLanguage.EN),
                    Buttons.red("preDeclineSC_" + 3 + "_yes", "Don't Follow " + card));
        }
        assertThat(en(StrategyCardFollowMessages.decideAgain())).isEqualTo("Use these to decide again.");
        assertSameButton(
                StrategyCardFollowMessages.undoPreDecline(3, SupportedLanguage.EN),
                Buttons.gray("getPreDeclineSCButtons_" + "3", "Undo Decision"));
        assertSameButton(
                StrategyCardFollowMessages.decideLater(3, SupportedLanguage.EN),
                Buttons.gray("preDeclineSC_" + 3 + "_no", "Decide Later"));
    }

    @Test
    void commandTokenTextsAndButtonsMatch() {
        inBothFogModes(() -> {
            assertThat(en(StrategyCardFollowMessages.currentCommandTokens(player)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", your current command tokens are "
                            + player.getCCRepresentation() + ". Use buttons to gain command tokens.");
            assertThat(en(StrategyCardFollowMessages.choosePlanetsToExhaust(player)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", please choose the planets you wish to exhaust.");
            assertThat(en(StrategyCardFollowMessages.exhaustPlanetsPrompt(player)))
                    .isEqualTo(player.getRepresentation() + " Exhaust planets using this");
        });
        for (String prefix : List.of("", player.factionButtonChecker())) {
            List<Button> buttons = StrategyCardFollowMessages.gainCommandTokenButtons(prefix, SupportedLanguage.EN);
            assertSameButton(buttons.get(0), Buttons.green(prefix + "increase_tactic_cc", "Gain 1 Tactic Token"));
            assertSameButton(buttons.get(1), Buttons.green(prefix + "increase_fleet_cc", "Gain 1 Fleet Token"));
            assertSameButton(buttons.get(2), Buttons.green(prefix + "increase_strategy_cc", "Gain 1 Strategy Token"));
        }
        assertSameButton(
                StrategyCardFollowMessages.resetCommandTokens(player, SupportedLanguage.EN),
                Buttons.gray(player.factionButtonChecker() + "resetCCs", "Reset Command Tokens"));
        assertSameButton(
                StrategyCardFollowMessages.exhaustPlanets(SupportedLanguage.EN),
                Buttons.red("nekroTechExhaust", "Exhaust Planets"));
        for (int tokens : new int[] {0, 1, 2, 16}) {
            for (int tradeGoods : new int[] {0, 1, 5}) {
                assertThat(en(StrategyCardFollowMessages.reinforcements(tokens, tradeGoods)))
                        .isEqualTo("You have " + StringHelper.pluralize(tokens, "command token")
                                + " in your reinforcements that you could gain, and "
                                + StringHelper.pluralize(tradeGoods, "trade good") + " to spend.");
            }
        }
    }

    @Test
    void diplomacyAndPoliticsTextsMatch() {
        inBothFogModes(() -> {
            assertThat(en(StrategyCardFollowMessages.choosePlanetsToReady(player)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", please choose the planets you wish to ready.");
            assertThat(en(StrategyCardFollowMessages.peaceAccords(player)))
                    .isEqualTo(player.getRepresentationUnfogged() + ", please resolve **Peace Accords**.");
        });
        assertSameButton(
                StrategyCardFollowMessages.doneReadying(player, SupportedLanguage.EN),
                Buttons.red(player.factionButtonChecker() + "deleteButtons_diplomacy", "Done Readying Planets"));
        assertThat(en(StrategyCardFollowMessages.drewActionCards(true)))
                .isEqualTo("drew 3 action cards (**Scheming**) - please discard 1 action card from your hand.");
        assertThat(en(StrategyCardFollowMessages.drewActionCards(false))).isEqualTo("drew 2 action cards.");
        assertThat(en(StrategyCardFollowMessages.autoneticMemory(player)))
                .isEqualTo(player.getFactionEmoji() + " triggered **Autonetic Memory** option.");
    }

    @Test
    void imperialTextsMatch() {
        assertThat(en(StrategyCardFollowMessages.notMecatolController()))
                .isEqualTo("Only the player who controls Mecatol Rex may score the **Imperial** victory point.");
        // Built the way scDrawSO now joins the pieces, against the old concatenation.
        assertThat(asReaction(en(StrategyCardFollowMessages.drewSecret()) + " "
                        + en(StrategyCardFollowMessages.drewSecondSecret())))
                .isEqualTo(asReaction(" drew a secret objective."
                        + " Drew a second secret objective due to **Plausible Deniability**."));
        String queued = en(StrategyCardFollowMessages.secretQueued()) + "\n"
                + en(StrategyCardFollowMessages.secretQueueWaitingOn(other)) + " "
                + en(StrategyCardFollowMessages.secretQueueMustDiscard());
        String oldQueued =
                " wishes to draw a secret objective but has people ahead of them in speaker order who need to resolve first."
                        + " They have been queued and will automatically draw a secret objective when everyone ahead of them is clear."
                        + " They may cancel this by hitting \"No Follow\".";
        oldQueued += "\n" + other.getRepresentationUnfogged() + " is the one the game is currently waiting on.";
        oldQueued +=
                " Remember it is not enough to simply draw a secret objective, they will also need to discard one.";
        assertThat(asReaction(queued)).isEqualTo(asReaction(oldQueued));
        assertThat(en(StrategyCardFollowMessages.blockingSecretQueue(other)))
                .isEqualTo(other.getRepresentationNoPing() + " is blocking the secret objective draw queue.");
    }

    @Test
    void tradeTextsMatch() {
        assertThat(asReaction(en(StrategyCardFollowMessages.replenished())))
                .isEqualTo(asReaction(" has replenished commodities."))
                .isEqualTo(asReaction("has replenished commodities."));
        assertThat(en(StrategyCardFollowMessages.replenishingAndWashing())).isEqualTo("replenishing and washing.");
        assertThat(en(StrategyCardFollowMessages.tradeNotFound()))
                .isEqualTo("Unable to locate the **Trade** strategy card. Commodity washing was not processed.");
        inBothFogModes(() -> {
            assertThat(en(StrategyCardFollowMessages.replenishedWithoutTrade(player)))
                    .isEqualTo(player.getRepresentationNoPing() + "has replenished commodities.");
            assertThat(en(StrategyCardFollowMessages.washMilitaryIndustrialComplex(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + " since you cannot send players commodities due to your faction ability, washing here seems likely an error. Nothing has been processed as a result. Try a different route if this correction is wrong");
            assertThat(en(StrategyCardFollowMessages.washWhileHoldingTrade(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + " since you have the **Trade** strategy card, and the primary is done automatically when you play **Trade**, washing here seems likely an error. Nothing has been processed as a result. Try a different route if this correction is wrong.");
            assertThat(en(StrategyCardFollowMessages.washWithoutTradeAgreement(player)))
                    .isEqualTo(
                            player.getRepresentationUnfogged()
                                    + " since you do not currently hold your _Trade Agreement_, washing here seems likely an error and will mess with the _Trade Agreement_ resolution."
                                    + " Nothing has been processed as a result. Try a different route of washing your commodities if this correction is wrong.");
            int washedCommsPower = 7;
            assertThat(en(StrategyCardFollowMessages.commoditiesWashedSome(other, washedCommsPower, player)))
                    .isEqualTo(other.getRepresentationUnfogged() + ", " + washedCommsPower
                            + " of your commodities got washed in the process of washing "
                            + player.getRepresentationNoPing() + ".");
            assertThat(en(StrategyCardFollowMessages.commoditiesWashed(other, player)))
                    .isEqualTo(other.getRepresentationUnfogged()
                            + ", your commodities got washed in the process of washing "
                            + player.getFactionEmojiOrColor() + ".");
            assertThat(en(StrategyCardFollowMessages.darkPactUndo(other)))
                    .isEqualTo(
                            other.getRepresentationUnfogged()
                                    + ", due to you having _Dark Pact_ in play, we are undoing the recent wash of your commodities as it may not be desired.");
        });
    }

    @Test
    void constructionProductionPromptMatchesLineForLine() {
        String spendable = "\nYou have available to you to spend: Jord <:r4:1><:i2:2>, and 3 trade goods.";
        int productionVal = 5;
        String old = player.getRepresentation() + ", use these buttons to produce.";
        old += spendable + "\nYou have " + productionVal + " PRODUCTION value in this system.";
        old += "\nYou may only use the PRODUCTION ability of __one__ of your space docks in this system.";
        old +=
                "\nYou also have the That Which Molds Flesh, the Vuil'raith commander, which allows you to produce 2 fighters/infantry that don't count towards PRODUCTION limit.";
        old +=
                "\nA reminder that you have _Prophecy of Ixth_ and should produce at least 2 fighters if you wish to keep it. Its removal is not automated.";
        String joined = String.join(
                "\n",
                en(StrategyCardFollowMessages.productionPromptConstruction(player, spendable)),
                en(StrategyCardFollowMessages.productionValue(productionVal)),
                en(StrategyCardFollowMessages.oneSpaceDock()),
                en(StrategyCardFollowMessages.cabalCommander()),
                en(StrategyCardFollowMessages.prophecyOfIxth()));
        assertThat(joined).isEqualTo(old);
    }

    @Test
    void warfareProductionPromptMatchesTheThundersEdgeText() {
        // The Thunder's Edge Warfare text, which the base game Warfare secondary now shares. Its one-space-dock line
        // never showed (it compared the production value with itself), so the prompt never adds it.
        String spendable = " You have available to you to spend:  No readied planets and 0 trade goods.";
        int productionValue = 3;
        String message = player.getRepresentation() + " Use the buttons to produce.";
        message += spendable;
        message += "\nYou have " + productionValue + " PRODUCTION value in this system.";
        message +=
                "\nYou also have the That Which Molds Flesh, the Vuil'raith commander, which allows you to produce 2 fighters/infantry that don't count towards PRODUCTION limit.";
        String joined = String.join(
                "\n",
                en(StrategyCardFollowMessages.productionPrompt(player, spendable)),
                en(StrategyCardFollowMessages.productionValue(productionValue)),
                en(StrategyCardFollowMessages.cabalCommander()));
        assertThat(joined).isEqualTo(message);
    }

    @Test
    void productionAndConstructionTextsMatch() {
        inBothFogModes(() -> {
            assertThat(en(StrategyCardFollowMessages.productionPromptUnits(player)))
                    .isEqualTo(player.getRepresentation() + " Use the buttons to produce units. ");
            assertThat(en(StrategyCardFollowMessages.productionBiomes(player)))
                    .isEqualTo(player.getRepresentation()
                            + ", you have the Production Biomes spacedock unit upgrade, and so may spend a command counter to gain 4 trade goods that you can spend on this build."
                            + " If you do, you will also choose another player, who will gain 2 trade goods.");
            assertThat(en(StrategyCardFollowMessages.chooseProductionSystem(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + ", please choose the system where you wish to resolve the PRODUCTION ability of one of your space docks.");
            assertThat(en(StrategyCardFollowMessages.constructionBuilding(player, "Jord (001)")))
                    .isEqualTo(player.getFactionEmoji()
                            + " is resolving the primary ability of **Construction** to build in the " + "Jord (001)"
                            + " system.");
            assertThat(en(StrategyCardFollowMessages.constructionChoosePlanet(player, "space dock")) + "\n"
                            + en(StrategyCardFollowMessages.placesCommandToken()))
                    .isEqualTo(player.getRepresentationUnfogged() + ", please choose the planet you wish to put your "
                            + "space dock" + " on for **Construction**."
                            + "\n-# It will place a command token in the system as well.");
            assertThat(en(StrategyCardFollowMessages.warfareNoHomeSystem(player)))
                    .isEqualTo(
                            player.getRepresentation()
                                    + ", you have no home system to produce units in, so you cannot use the **Warfare** secondary.");
        });
        assertThat(en(StrategyCardFollowMessages.produceUnits())).isEqualTo("Produce Units");
        assertThat(en(StrategyCardFollowMessages.noEligiblePlanet()))
                .isEqualTo("You have no eligible planet on which to place that unit.");
        assertThat(en(StrategyCardFollowMessages.unknownUnit())).isEqualTo("Unable to resolve that unit.");
        Map<Integer, String> values = Map.of(0, "0", 12, "12", 1500, "1500");
        values.forEach((value, text) -> assertThat(en(StrategyCardFollowMessages.productionValue(value)))
                .isEqualTo("You have " + text + " PRODUCTION value in this system."));
    }

    private static void assertSameButton(Button actual, Button expected) {
        assertThat(actual.getCustomId()).isEqualTo(expected.getCustomId());
        assertThat(actual.getLabel()).isEqualTo(expected.getLabel());
        assertThat(actual.getStyle()).isEqualTo(expected.getStyle());
    }
}
