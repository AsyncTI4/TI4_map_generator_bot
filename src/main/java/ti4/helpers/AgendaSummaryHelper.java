package ti4.helpers;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.StringTokenizer;
import java.util.function.ObjIntConsumer;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.math.NumberUtils;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Mapper;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class AgendaSummaryHelper {

    public static String getSummaryOfVotes(Game game, boolean capitalize) {
        return getSummaryOfVotes(game, capitalize, false, false);
    }

    static String getSummaryOfVotes(Game game, boolean capitalize, boolean overwriteFog, boolean redactFactionInfo) {
        SupportedLanguage lang = Lang.of(game);
        String header = text(
                Msg.of("agenda.summary.header")
                        .with("agenda", Arg.raw(resolveAgendaName(game.getCurrentAgendaInfo(), lang, game))),
                lang,
                game);
        return header + "\n" + getVotesWithoutHeader(game, capitalize, overwriteFog, redactFactionInfo);
    }

    public static String getSummaryOfVotesWithoutHeader(Game game) {
        return getVotesWithoutHeader(game, true, false, false);
    }

    private static String getVotesWithoutHeader(
            Game game, boolean capitalize, boolean overwriteFog, boolean redactFactionInfo) {
        Map<String, String> outcomes = game.getCurrentAgendaVotes();
        SupportedLanguage lang = Lang.of(game);
        if (outcomes.isEmpty()) {
            return text(Msg.of("agenda.summary.noVotes"), lang, game);
        }

        StringBuilder summaryBuilder =
                new StringBuilder(text(Msg.of("agenda.summary.currentStatus"), lang, game) + " \n");

        for (Entry<String, String> entry : outcomes.entrySet()) {
            String outcome = entry.getKey();
            String outcomeName = AgendaHelper.getAgendaOutcomeName(game, outcome, capitalize);
            StringBuilder outcomeSummaryBuilder = new StringBuilder();
            int totalVotes = countNumericVotes(entry.getValue());

            StringTokenizer voteInfo = new StringTokenizer(entry.getValue(), ";");
            while (voteInfo.hasMoreTokens()) {
                String specificVote = voteInfo.nextToken();
                String faction = specificVote.substring(0, specificVote.indexOf('_'));
                String vote = specificVote.substring(specificVote.indexOf('_') + 1);

                if (capitalize) {
                    appendCapitalizedVote(game, overwriteFog, outcomeSummaryBuilder, faction, vote, lang);
                } else {
                    appendPlainVote(game, lang, outcomeSummaryBuilder, faction, vote);
                }
            }

            String outcomeSummary = outcomeSummaryBuilder.toString();

            if (capitalize) {
                appendCapitalizedOutcome(
                        game, summaryBuilder, outcome, outcomeName, totalVotes, outcomeSummary, redactFactionInfo);
            } else {
                summaryBuilder.append(text(
                        Msg.of("agenda.summary.plainOutcome")
                                .with("outcome", Arg.raw(outcomeName))
                                .with("votes", Arg.count(totalVotes)),
                        lang,
                        game));
                if (!redactFactionInfo) {
                    summaryBuilder.append(". ").append(outcomeSummary);
                }
                summaryBuilder.append('\n');
            }
        }
        return summaryBuilder.toString();
    }

    public static Map<String, Integer> getCurrentOutcomeVoteCounts(Game game) {
        Map<String, Integer> voteCounts = new LinkedHashMap<>();
        for (Entry<String, String> entry : game.getCurrentAgendaVotes().entrySet()) {
            voteCounts.put(entry.getKey(), countNumericVotes(entry.getValue()));
        }
        return voteCounts;
    }

    public static Map<String, Integer> getCurrentPlayerVoteCountsByColor(Game game) {
        Map<String, Integer> voteCounts = new LinkedHashMap<>();
        for (String voteInfoValue : game.getCurrentAgendaVotes().values()) {
            forEachNumericVote(voteInfoValue, (faction, votes) -> {
                Player player = game.getPlayerFromColorOrFaction(faction);
                if (player != null
                        && player.getColor() != null
                        && !player.getColor().isBlank()) {
                    voteCounts.merge(player.getColor(), votes, Integer::sum);
                }
            });
        }
        return voteCounts;
    }

    private static int countNumericVotes(String voteInfoValue) {
        int[] totalVotes = {0};
        forEachNumericVote(voteInfoValue, (faction, votes) -> totalVotes[0] += votes);
        return totalVotes[0];
    }

    /** Parses a "faction_votes;faction_votes" vote-info value, skipping riders and other non-numeric entries. */
    private static void forEachNumericVote(String voteInfoValue, ObjIntConsumer<String> consumer) {
        StringTokenizer voteInfo = new StringTokenizer(voteInfoValue, ";");
        while (voteInfo.hasMoreTokens()) {
            String specificVote = voteInfo.nextToken();
            int separator = specificVote.indexOf('_');
            if (separator < 0) {
                continue;
            }

            String vote = specificVote.substring(separator + 1);
            if (NumberUtils.isDigits(vote)) {
                consumer.accept(specificVote.substring(0, separator), Integer.parseInt(vote));
            }
        }
    }

    private static String text(Msg msg, SupportedLanguage lang, Game game) {
        return Texts.getBean().render(msg, lang, game);
    }

    private static String resolveAgendaName(String agendaDetails, SupportedLanguage lang, Game game) {
        int underscores = StringUtils.countMatches(agendaDetails, "_");
        if (underscores <= 2) {
            return text(Msg.of("agenda.summary.notTracked"), lang, game);
        }
        if (underscores > 3) {
            return Mapper.getAgendaTitleNoCap(
                    StringUtils.substringAfter(agendaDetails, agendaDetails.split("_")[2] + "_"));
        }
        return Mapper.getAgendaTitleNoCap(agendaDetails.split("_")[3]);
    }

    private static void appendCapitalizedVote(
            Game game,
            boolean overwriteFog,
            StringBuilder builder,
            String faction,
            String vote,
            SupportedLanguage lang) {
        Player p2 = game.getPlayerFromColorOrFaction(faction);
        String factionLabel = FactionEmojis.getFactionIcon(faction).toString();
        if (p2 != null) {
            factionLabel = p2.getFactionEmoji();
        }
        if (game.isFowMode() && !overwriteFog) {
            factionLabel = text(Msg.of(Arg.FOG_SOMEONE_CAPITAL), lang, game);
        }

        builder.append(factionLabel).append("-").append(vote);

        if (!game.isFowMode() && p2 != null) {
            if (NumberUtils.isDigits(vote) && p2.hasTech("dskyrog")) {
                builder.append(" (_Indoctrination Teams_)");
            }
            if (p2.hasAbility("future_sight")
                    && game.getStoredValue("executiveOrder").isEmpty()) {
                builder.append(" (**Future Sight**)");
            }
            if (p2.hasTech("dsatokcr") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p2, "cruiser", true) < 8) {
                builder.append(" (Mirrorshard DEPLOY)");
            }
            if (p2.hasUnit("kaltrim_mech") && ButtonHelper.getNumberOfUnitsOnTheBoard(game, p2, "mech", true) < 4) {
                builder.append(" (Mech DEPLOY)");
            }
        }
        builder.append(", ");
    }

    private static void appendPlainVote(
            Game game, SupportedLanguage lang, StringBuilder builder, String faction, String vote) {
        Msg msg = NumberUtils.isDigits(vote)
                ? Msg.of("agenda.summary.plainVote")
                        .with("faction", Arg.raw(faction))
                        .with("votes", Arg.count(Long.parseLong(vote)))
                : Msg.of("agenda.summary.plainRider")
                        .with("faction", Arg.raw(faction))
                        .with("rider", Arg.raw(vote));
        builder.append(text(msg, lang, game)).append(' ');
    }

    private static void appendCapitalizedOutcome(
            Game game,
            StringBuilder summaryBuilder,
            String outcome,
            String outcomeName,
            int totalVotes,
            String outcomeSummary,
            boolean redactFactionInfo) {
        if (outcomeSummary.length() > 2) {
            outcomeSummary = outcomeSummary.substring(0, outcomeSummary.length() - 2);
        }

        String agendaInfo = game.getCurrentAgendaInfo();

        if (!game.isFowMode() && agendaInfo.contains("Elect Player")) {
            String emoji =
                    FactionEmojis.getFactionIcon(outcomeName.toLowerCase()).toString();
            Player outcomerP = game.getPlayerFromColorOrFaction(outcomeName.toLowerCase());
            if (outcomerP != null) {
                emoji = outcomerP.getFactionEmoji();
            }
            summaryBuilder
                    .append("- ")
                    .append(emoji)
                    .append(' ')
                    .append(outcomeName)
                    .append(": ")
                    .append(totalVotes);
        } else if (!game.isHomebrewSCMode()
                && agendaInfo.contains("Elect Strategy Card")
                && NumberUtils.isDigits(outcome)) {
            int scNumber = Integer.parseInt(outcome);
            summaryBuilder
                    .append("- ")
                    .append(CardEmojis.getSCFrontFromInteger(scNumber))
                    .append(" **")
                    .append(Helper.getSCName(scNumber, game))
                    .append("**: ")
                    .append(totalVotes);
        } else {
            summaryBuilder.append("- ").append(outcomeName).append(": ").append(totalVotes);
        }

        if (!redactFactionInfo) {
            summaryBuilder.append(". (").append(outcomeSummary).append(")");
        }
        summaryBuilder.append('\n');
    }
}
