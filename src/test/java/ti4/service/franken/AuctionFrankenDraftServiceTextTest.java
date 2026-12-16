package ti4.service.franken;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.draft.DraftCategory;
import ti4.game.Game;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/**
 * Oracles for the AuctionFrankenDraftService texts with variants. Each expected value is the English string the code
 * built before the text moved to a bundle key, written as the old expression, so its quirks stay.
 */
class AuctionFrankenDraftServiceTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String oldCategoryLabel(DraftCategory category) {
        return switch (category) {
            case FACTION -> "Factions";
            case ABILITY -> "Faction Abilities";
            case TECH -> "Faction Techs";
            case BREAKTHROUGH -> "Breakthroughs";
            case AGENT -> "Agents";
            case COMMANDER -> "Commanders";
            case HERO -> "Heroes";
            case COMMODITIES -> "Commodities";
            case FLAGSHIP -> "Flagships";
            case MECH -> "Mechs";
            case BLUETILE -> "Blue Tiles";
            case REDTILE -> "Red Tiles";
            case HOMESYSTEM -> "Home Systems";
            case PN -> "Promissory Notes";
            case STARTINGFLEET -> "Starting Fleets";
            case STARTINGTECH -> "Starting Techs";
            case DRAFTORDER -> "Draft Order";
            default -> category.name();
        };
    }

    private static Msg label(DraftCategory category) {
        return Msg.of("setup.auctionFrankenDraft.categoryLabel").with("category", category.name());
    }

    @Test
    void categoryTitlesMatchDraftCategoryTitleWithAndWithoutTwilightsFall() {
        for (boolean twilightsFall : new boolean[] {false, true}) {
            Game game = new Game();
            game.setTwilightsFallMode(twilightsFall);
            for (DraftCategory category : DraftCategory.values()) {
                assertThat(AuctionFrankenDraftService.categoryTitle(game, category)
                                .build(SupportedLanguage.EN))
                        .as("%s, Twilight's Fall %s", category, twilightsFall)
                        .isEqualTo(category.title(game).replaceFirst("^##\\s*", ""));
            }
        }
    }

    @Test
    void categoryLabelsAndTheirUsesMatchForEveryCategory() {
        for (DraftCategory category : DraftCategory.values()) {
            assertThat(label(category).build(SupportedLanguage.EN)).isEqualTo(oldCategoryLabel(category));
            assertThat(Msg.of("setup.auctionFrankenDraft.nominate.button")
                            .with("category", label(category))
                            .with("remaining", "3")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(oldCategoryLabel(category) + " (" + 3 + " Remaining)");
            for (boolean current : new boolean[] {false, true}) {
                StringBuilder line = new StringBuilder();
                line.append("- ")
                        .append(oldCategoryLabel(category))
                        .append(": ")
                        .append(2);
                if (current) line.append(" (current auction included)");
                assertThat(Msg.of("setup.auctionFrankenDraft.remainingAuctions.line")
                                .with("category", label(category))
                                .with("remaining", "2")
                                .with("current", current ? "yes" : "no")
                                .build(SupportedLanguage.EN))
                        .isEqualTo(line.toString());
            }
        }
    }

    @Test
    void statusLinesMatchBothStates() {
        for (boolean done : new boolean[] {false, true}) {
            assertThat(Msg.of("setup.auctionFrankenDraft.bidStatus.line")
                            .with("player", P)
                            .with("submitted", done ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + (done ? " has submitted bids." : " has not submitted bids."));
            for (int spent : new int[] {1, 7}) {
                assertThat(Msg.of("setup.auctionFrankenDraft.order.line")
                                .with("player", P)
                                .with("spent", spent)
                                .with("drafted", done ? "yes" : "no")
                                .build(SupportedLanguage.EN))
                        .isEqualTo(P + " (" + spent + " votes spent)" + (done ? " has drafted." : " has not drafted."));
            }
            assertThat(Msg.of("setup.auctionFrankenDraft.autoPick")
                            .with("enabled", done ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(
                            done
                                    ? "You will automatically take the first remaining component in the pool."
                                    : "Auto-pick disabled.");
        }
    }

    @Test
    void votePromptsMatch() {
        for (int votes : new int[] {1, 12}) {
            assertThat(Msg.of("setup.auctionFrankenDraft.votesRemaining")
                            .with("player", P)
                            .with("votes", votes)
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + ", you have " + votes + " votes remaining.");
            assertThat(Msg.of("setup.auctionFrankenDraft.choosePick")
                            .with("player", P)
                            .with("category", "C")
                            .with("cost", votes)
                            .with("votes", "4")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(P + ", choose one " + "C" + " component.\n-# Cost: " + votes
                            + " votes\n-# Remaining votes: " + 4);
        }
        assertThat(Msg.of("setup.auctionFrankenDraft.submitBids")
                        .with("player", P)
                        .with("category", "C")
                        .with("votes", "30")
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + ", submit your three private bids for " + "C" + ".\n-# Remaining votes: " + 30
                        + "\n**If you want to toggle auto-pick or rank your choices, do so before submitting.**");
    }

    @Test
    void continuedHeadersMatch() {
        for (boolean continued : new boolean[] {false, true}) {
            assertThat(Msg.of("setup.auctionFrankenDraft.yourDrafted.header")
                            .with("continued", continued ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(continued ? "__Your Drafted Components (continued)__" : "__Your Drafted Components__");
            assertThat(Msg.of("setup.auctionFrankenDraft.finalDrafted.header")
                            .with("continued", continued ? "yes" : "no")
                            .build(SupportedLanguage.EN))
                    .isEqualTo(continued ? "__Final Drafted Components (continued)__" : "__Final Drafted Components__");
        }
    }

    @Test
    void draftedThreadHeaderStillMatchesTheLegacyEnglishHeader() {
        assertThat(Msg.of("setup.auctionFrankenDraft.draftedThread.header")
                        .with("ping", P)
                        .build(SupportedLanguage.EN))
                .isEqualTo(P + " Drafted Components");
    }
}
