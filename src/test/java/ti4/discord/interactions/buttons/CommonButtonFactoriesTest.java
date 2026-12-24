package ti4.discord.interactions.buttons;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.function.Function;
import java.util.stream.Stream;
import net.dv8tion.jda.api.components.buttons.Button;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Each localized factory must build, in English, exactly the deprecated constant it replaces. */
@SuppressWarnings("deprecation")
class CommonButtonFactoriesTest extends BaseTi4Test {

    static Stream<Arguments> pairs() {
        return Stream.of(
                pair("doneDeleteButtons", Buttons.DONE_DELETE_BUTTONS, Buttons::doneDeleteButtons),
                pair("cancel", Buttons.CANCEL, Buttons::cancel),
                pair("declineDeleteButtons", Buttons.DECLINE_DELETE_BUTTONS, Buttons::declineDeleteButtons),
                pair("doneRedDeleteButtons", Buttons.DONE_RED_DELETE_BUTTONS, Buttons::doneRedDeleteButtons),
                pair("deleteButtons", Buttons.DELETE_BUTTONS, Buttons::deleteButtons),
                pair("cancelDeleteButtons", Buttons.CANCEL_DELETE_BUTTONS, Buttons::cancelDeleteButtons),
                pair(
                        "declineDeleteButtonsGray",
                        Buttons.DECLINE_DELETE_BUTTONS_GRAY,
                        Buttons::declineDeleteButtonsGray),
                pair("dontDoAnything", Buttons.DONT_DO_ANYTHING, Buttons::dontDoAnything),
                pair("cancelTheHit", Buttons.CANCEL_THE_HIT, Buttons::cancelTheHit),
                pair("transaction", Buttons.TRANSACTION, Buttons::transaction),
                pair("editSummaries", Buttons.EDIT_SUMMARIES, Buttons::editSummaries),
                pair("editNotepad", Buttons.EDIT_NOTEPAD, Buttons::editNotepad),
                pair("postNotepad", Buttons.POST_NOTEPAD, Buttons::postNotepad),
                pair("passOnWhens", Buttons.PASS_ON_WHENS, Buttons::passOnWhens),
                pair("passOnAfters", Buttons.PASS_ON_AFTERS, Buttons::passOnAfters),
                pair("playAWhen", Buttons.PLAY_A_WHEN, Buttons::playAWhen),
                pair("preVote", Buttons.PRE_VOTE, Buttons::preVote),
                pair("preAbstain", Buttons.PRE_ABSTAIN, Buttons::preAbstain),
                pair(
                        "doneExhaustingPlanets",
                        Buttons.DONE_EXHAUSTING_PLANETS_DELETE_BUTTONS,
                        Buttons::doneExhaustingPlanets),
                pair(
                        "doneExhaustingPlanetsSpitItOut",
                        Buttons.DONE_EXHAUSTING_PLANETS_SPIT_IT_OUT,
                        Buttons::doneExhaustingPlanetsSpitItOut),
                pair(
                        "doneExhaustingPlanetsFinishComponentAction",
                        Buttons.DONE_EXHAUSTING_PLANETS_FINISH_COMPONENT_ACTION,
                        Buttons::doneExhaustingPlanetsFinishComponentAction),
                pair("getATech", Buttons.GET_A_TECH, Buttons::getATech),
                pair("getAFreeTech", Buttons.GET_A_FREE_TECH, Buttons::getAFreeTech),
                pair("getAUnitTechWithInf", Buttons.GET_A_UNIT_TECH_WITH_INF, Buttons::getAUnitTechWithInf),
                pair("researchATechnology", Buttons.RESEARCH_A_TECHNOLOGY, Buttons::researchATechnology),
                pair("warfareBuildAtHome", Buttons.WARFARE_BUILD_AT_HOME, Buttons::warfareBuildAtHome),
                pair("warfareTeBuildAtHome", Buttons.WARFARE_TE_BUILD_AT_HOME, Buttons::warfareTeBuildAtHome),
                pair(
                        "spendAndGainCommandTokens",
                        Buttons.SPEND_AND_GAIN_COMMAND_TOKENS,
                        Buttons::spendAndGainCommandTokens),
                pair("replenishCommodities", Buttons.REPLENISH_COMMODITIES, Buttons::replenishCommodities),
                pair("drawOneAbility", Buttons.DRAW_1_ABILITY, Buttons::drawOneAbility),
                pair("drawOneUnitUpgrade", Buttons.DRAW_1_UNIT_UPGRADE, Buttons::drawOneUnitUpgrade),
                pair(
                        "nonScDrawSecretObjective",
                        Buttons.NON_SC_DRAW_SECRET_OBJECTIVE,
                        Buttons::nonScDrawSecretObjective),
                pair("scDrawSecretObjective", Buttons.SC_DRAW_SECRET_OBJECTIVE, Buttons::scDrawSecretObjective),
                pair("scDrawTwoActionCards", Buttons.SC_DRAW_2_ACTION_CARDS, Buttons::scDrawTwoActionCards),
                pair("drawOneActionCardDelete", Buttons.DRAW_1_ACTION_CARD_DELETE, Buttons::drawOneActionCardDelete),
                pair("diploReadyTwoPlanets", Buttons.DIPLO_READY_2_PLANETS, Buttons::diploReadyTwoPlanets),
                pair("diploReadyPlanets", Buttons.DIPLO_READY_PLANETS, Buttons::diploReadyPlanets),
                pair("useProductionBiomes", Buttons.USE_PRODUCTION_BIOMES, Buttons::useProductionBiomes),
                pair("gainOneCommodity", Buttons.GAIN_1_COMMODITY, Buttons::gainOneCommodity),
                pair("flipAgenda", Buttons.FLIP_AGENDA, Buttons::flipAgenda),
                pair("eraseMyVote", Buttons.ERASE_MY_VOTE, Buttons::eraseMyVote),
                pair("eraseMyRiders", Buttons.ERASE_MY_RIDERS, Buttons::eraseMyRiders),
                pair("dontRollAnything", Buttons.DONT_ROLL_ANYTHING, Buttons::dontRollAnything),
                pair("readyAComponent", Buttons.READY_A_COMPONENT, Buttons::readyAComponent),
                pair("factionEmbed", Buttons.FACTION_EMBED, Buttons::factionEmbed));
    }

    private static Arguments pair(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        return Arguments.of(name, constant, factory);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairs")
    void englishFactoryEqualsConstant(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        Button built = factory.apply(SupportedLanguage.EN);

        assertThat(built.getCustomId()).isEqualTo(constant.getCustomId());
        assertThat(built.getLabel()).isEqualTo(constant.getLabel());
        assertThat(built.getStyle()).isEqualTo(constant.getStyle());
        assertThat(built.getEmoji()).isEqualTo(constant.getEmoji());
        assertThat(built.isDisabled()).isEqualTo(constant.isDisabled());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("pairs")
    void pseudoFactoryChangesOnlyTheLabel(String name, Button constant, Function<SupportedLanguage, Button> factory) {
        Button pseudo = factory.apply(SupportedLanguage.PSEUDO);

        assertThat(pseudo.getLabel()).isNotEqualTo(constant.getLabel());
        assertThat(pseudo.getCustomId()).isEqualTo(constant.getCustomId());
        assertThat(pseudo.getStyle()).isEqualTo(constant.getStyle());
    }
}
