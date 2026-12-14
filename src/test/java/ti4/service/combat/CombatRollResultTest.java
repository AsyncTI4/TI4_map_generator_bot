package ti4.service.combat;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.CombatMessageHelper;
import ti4.i18n.SupportedLanguage;
import ti4.service.emoji.MiscEmojis;
import ti4.service.fow.FOWCombatThreadMirroring;
import ti4.testUtils.BaseTi4Test;

/**
 * The roll message used to be post-processed as text: notes were spliced in after "With modifiers: \n", the
 * "**Total hits N**" line was regex-replaced, and Fog of War mirroring regex-read "rolls for" and "Total hits" back
 * out of it. These tests pin the old output while the parts are now kept apart, so the text can be translated.
 */
class CombatRollResultTest extends BaseTi4Test {

    private static final String MODS = "+1 for all\n";
    private static final String BODY = "> `2x`dd hits on **5** [ab] - 1 hit\n";
    private static final String TOTAL = CombatMessageHelper.displayHitResults(1);
    private static final String AFTER = "\nsomething after the total";

    private static CombatRollService.CombatRollResult result(String modifierLines) {
        return new CombatRollService.CombatRollResult(
                "With modifiers: \n", modifierLines, BODY, TOTAL, AFTER, 1, false, false, false, null);
    }

    /** The message before notes were spliced in, exactly as rollForUnitsWithResult used to build it. */
    private static String oldMessage(String modifierLines) {
        String modifiers = modifierLines.isEmpty() ? "" : "With modifiers: \n" + modifierLines;
        return modifiers + BODY + TOTAL + AFTER;
    }

    /** The old splice from CombatRollService.handleCombatRoll. */
    private static String oldWithNotes(String summary, String rawMessage, String notes) {
        String message = summary + rawMessage;
        if (!notes.isEmpty()) {
            String header = "With modifiers: \n";
            int index = message.indexOf(header);
            if (index >= 0) {
                int insert = index + header.length();
                message = message.substring(0, insert) + notes + message.substring(insert);
            } else {
                message = summary + header + notes + rawMessage;
            }
        }
        return message;
    }

    @Test
    void messageMatchesTheOldComposition() {
        String summary = "E rolls for Space combat (round #1) dice :\n";
        for (String mods : new String[] {MODS, ""}) {
            for (String notes : new String[] {"", "a note\n"}) {
                CombatRollService.CombatRollResult result = result(mods);
                assertThat(result.message()).isEqualTo(oldMessage(mods));
                assertThat(summary + result.message(notes, TOTAL, AFTER))
                        .as("mods=%s notes=%s", mods, notes)
                        .isEqualTo(oldWithNotes(summary, oldMessage(mods), notes));
            }
        }
    }

    @Test
    void replacingTheTotalLineMatchesTheOldRegex() {
        Pattern oldPattern = Pattern.compile("\\n\\*\\*Total hits \\d+\\*\\*[^\\n]*\\n");
        CombatRollService.CombatRollResult result = result(MODS);
        String old = oldPattern
                .matcher(result.message())
                .replaceFirst(CombatMessageHelper.displayHitResults(0) + "\nMass Hypnosis note");
        assertThat(result.message("", CombatMessageHelper.displayHitResults(0) + "\nMass Hypnosis note", AFTER))
                .isEqualTo(old);
    }

    @Test
    void fogMirrorTextMatchesTheOldParse() {
        Game game = new Game();
        game.setName("mirror");
        Player player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        String subject = "Space combat (round #2) " + MiscEmojis.RollDice;
        String line = player.getFactionEmoji() + " rolls for " + subject + " :\n";
        String message = line + result(MODS).message();

        String combat = find(message, "rolls for\\s+([^>]+>)");
        String hits = find(message, "Total hits (\\d+)");
        String old = player.getRepresentationNoPing() + " rolled for " + combat + ": "
                + CombatMessageHelper.displayHitResults(Integer.parseInt(hits)).replace("\n", "");

        assertThat(FOWCombatThreadMirroring.combatRollResult(player, subject, 1, SupportedLanguage.EN))
                .isEqualTo(old);
    }

    @Test
    void headingNameMatchesWhatTheReplayHeaderUsedToCutOut() {
        Game game = new Game();
        game.setName("heading");
        Player player = game.addPlayer("sol-user", "sol-user");
        player.setFaction("sol");
        player.setColor("blue");
        Tile tile = new Tile("19", "301");
        game.setTile(tile);
        for (CombatRollType rollType : CombatRollType.values()) {
            CombatMessageHelper.RollHeading heading =
                    CombatMessageHelper.rollHeading(player, tile, tile.getSpaceUnitHolder(), rollType);
            // buildRollHeader used to cut the display name out of the summary line like this.
            String oldName =
                    StringUtils.substringBetween(heading.line(), "rolls for ", " " + MiscEmojis.RollDice + " :");
            assertThat(heading.name()).as(rollType.name()).isEqualTo(oldName);
            assertThat(heading.line()).isEqualTo(player.getFactionEmoji() + " rolls for " + heading.subject() + " :\n");
        }
    }

    private static String find(String input, String regex) {
        Matcher matcher = Pattern.compile(regex).matcher(input);
        return matcher.find() ? matcher.group(1).trim() : null;
    }
}
