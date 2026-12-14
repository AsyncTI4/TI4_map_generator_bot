package ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie;

import java.util.List;
import lombok.experimental.UtilityClass;

@UtilityClass
public class XinIntrigues {

    public record Intrigue(String name, String cost, String effect) {}

    public static final List<Intrigue> ALL = List.of(
            new Intrigue("Levy", "2 Steel", "The active player resolves PRODUCTION of 1 unit in any system."),
            new Intrigue(
                    "Intervention",
                    "3 Steel",
                    "The active player removes 1 of their command tokens from the game board."),
            new Intrigue("Omen", "4 Steel", "The active player draws 3 action cards."),
            new Intrigue(
                    "Recruit",
                    "5 Steel",
                    "The active player moves up to 3 of their ground forces to adjacent systems."),
            new Intrigue("Gambit", "4 Steel, 3 Star", "The active player resolves the Warfare primary ability."),
            new Intrigue(
                    "Commission", "2 Star", "The active player gains 2 trade goods and replenishes their commodities."),
            new Intrigue("Legislation", "3 Star", "The active player looks at the top 3 agenda cards."),
            new Intrigue("Cosmos", "4 Star", "The active player researches 1 technology."),
            new Intrigue(
                    "Secure",
                    "5 Star",
                    "The active player receives 2 promissory notes from each of 3 neighboring players."),
            new Intrigue(
                    "Mandate", "3 Steel, 4 Star", "The active player draws either 1 relic or 1 secret objective."));
}
