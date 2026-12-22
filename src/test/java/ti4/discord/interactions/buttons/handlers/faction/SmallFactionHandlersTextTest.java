package ti4.discord.interactions.buttons.handlers.faction;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.testUtils.BaseTi4Test;

/** Oracles for the small official faction, tech and relic handler texts, written as the old English expressions. */
class SmallFactionHandlersTextTest extends BaseTi4Test {

    private static final String P = "<@1>";

    private static String en(Msg msg) {
        return msg.build(SupportedLanguage.EN);
    }

    @Test
    void factionTextsMatch() {
        assertThat(en(Msg.of("common.faction.arborec.agent.choosePlace").with("player", P)))
                .isEqualTo(P + ", please choose which unit you wish to place down.");
        assertThat(en(Msg.of("common.faction.arborec.agent.chooseReplace").with("player", P)))
                .isEqualTo(P + ", please choose which unit you'd like to replace.");
        assertThat(en(Msg.of("common.faction.creuss.hero.swapped")
                        .with("player", P)
                        .with("from", "A")
                        .with("to", "B")))
                .isEqualTo(P + " Chose to swap " + "A" + " with " + "B");
        assertThat(en(Msg.of("common.faction.creuss.hero.chooseSwap")
                        .with("player", P)
                        .with("system", "A")))
                .isEqualTo(P + ", please chose the system you wish to swap places with " + "A" + ".");
        assertThat(en(Msg.of("common.faction.jolnar.techSwapped")
                        .with("player", ":jolnar:")
                        .with("out", "Gravity Drive")
                        .with("in", "Sling Relay")))
                .isEqualTo(
                        ":jolnar:" + " swapped the technology _" + "Gravity Drive" + "_ for _" + "Sling Relay" + "_.");
        assertThat(en(Msg.of("common.faction.naalu.hero.purged")
                        .with("player", P)
                        .with("leader", "L")))
                .isEqualTo(
                        P + " played " + "L"
                                + " - The Oracle, the Naalu hero, has been purged. \n\n Sent buttons to resolve to everyone's channels");
        assertThat(en(Msg.of("common.faction.naalu.hero.sendNote")))
                .isEqualTo(
                        "The Oracle, the Naalu hero, has been played and you must send a promissory note. Please choose the promissory note you wish to send.");
        assertThat(en(Msg.of("common.faction.winnu.structurePlaced")
                        .with("player", ":winnu:")
                        .with("unit", "pds")
                        .with("planet", "Jord")))
                .isEqualTo(":winnu:" + " placed a " + "pds" + " on " + "Jord" + ".");
        assertThat(en(Msg.of("common.faction.xxcha.agent.removed")
                        .with("player", P)
                        .with("planet", "Jord")))
                .isEqualTo(P + ", you removed 1 infantry from " + "Jord");
        assertThat(en(Msg.of("common.faction.xxcha.agent.removedYours")
                        .with("player", P)
                        .with("planet", "Jord")))
                .isEqualTo(P + ", 1 infantry of yours on " + "Jord"
                        + " was removed via the Ggrocuto Rinn, the Xxcha agent.");
        assertThat(en(Msg.of("common.faction.yin.spinner.using").with("player", P)) + "\n"
                        + en(Msg.of("common.faction.yin.spinner.counter").with("count", 4)))
                .isEqualTo(P + " is using _Yin Spinner_." + "\n-# _Yin Spinner_ has placed " + 4
                        + " infantry this game so far.");
        assertThat(en(Msg.of("common.faction.mahact.hero.moved")
                        .with("player", ":mahact:")
                        .with("from", "A")
                        .with("to", "B")))
                .isEqualTo(
                        ":mahact:" + " moved all units in space from " + "A" + " to " + "B"
                                + " using Airo Shir Aur, the Mahact hero. If they moved themselves and wish to move ground forces, they may do so either with slash command or modify units button.");
        assertThat(en(Msg.of("common.faction.mahact.hero.chooseDestination")
                        .with("player", P)
                        .with("system", "A")))
                .isEqualTo(P + " please choose the system you wish to send the ships in " + "A" + " to.");
        assertThat(en(Msg.of("common.faction.keleres.lawsOrder").with("player", ":keleres:")))
                .isEqualTo(":keleres:" + " is paying 1 trade good or 1 commodity to ignore laws for the turn.");
        assertThat(en(Msg.of("common.faction.keleres.hero.added")
                        .with("player", P)
                        .with("system", "305")))
                .isEqualTo(P + ", 2 cruisers and a flagship have been added to " + "305" + ".");
    }

    @Test
    void techRelicAndPlotTextsMatch() {
        assertThat(en(Msg.of("common.prism.purged").with("player", "Sol").with("tech", "X")))
                .isEqualTo("Sol" + " has purged their " + "X"
                        + " technology.\n-# \"Purged\" means that it is completely gone from the game. " + "Sol"
                        + " will not be able to gain it again at a later point.");
        assertThat(en(Msg.of("common.prism.chooseTech").with("player", P).with("count", 2)))
                .isEqualTo(P + ", please choose a technology to gain that also has " + 2 + " prerequisites.");
        assertThat(en(Msg.of("common.jrStructure.tradeGood")
                        .with("player", ":sol:")
                        .with("change", "(0 -> 1)")))
                .isEqualTo(":sol:" + " trade goods increased by 1 " + "(0 -> 1)" + ".");
        assertThat(en(Msg.of("common.dacxive.planetGone"))).isEqualTo("That planet is no longer on the map.");
        assertThat(en(Msg.of("common.dacxive.placed").with("player", ":sol:").with("planet", "Jord")) + "\n"
                        + en(Msg.of("common.dacxive.counter").with("count", 3)))
                .isEqualTo(":sol:" + " placed 1 infantry on " + "Jord" + " via _Dacxive Animators_."
                        + "\n-# _Dacxive Animators_ has placed " + 3 + " infantry this game so far.");
        assertThat(en(Msg.of("common.psychoarchaeology.choose").with("player", P)))
                .isEqualTo(P + ", use buttons to gain 1 trade good per planet exhausted.");
        assertThat(en(Msg.of("common.puppets.plotsRevealed").with("player", "Sol")))
                .isEqualTo("## __" + "Sol" + " plots are now revealed:__");
        String factions = ":a: :b: ";
        assertThat("\n"
                        + en(Msg.of("common.puppets.puppetedFor")
                                .with("plot", "Plot")
                                .with("factions", factions)))
                .isEqualTo("\n> - Puppeted Factions for " + "Plot" + ": [ " + factions + " ]");
        assertThat(en(Msg.of("common.puppets.revealedToPuppet")
                        .with("player", P)
                        .with("faction", "Sol")
                        .with("plots", "A, B")))
                .isEqualTo(P + ", " + "Sol" + " has flipped, revealing that you are puppeted by: " + "A, B" + ".");
    }
}
