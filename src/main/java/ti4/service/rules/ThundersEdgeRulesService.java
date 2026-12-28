package ti4.service.rules;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.dv8tion.jda.api.entities.MessageEmbed;
import ti4.game.Game;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;

/**
 * There are a lot of new rules. I think compiling all of the new rules into embeds that we can post into tabletalk when they become relevant
 * will go a long way toward players not getting too lost with all the new stuff. It will help prevent constant questions in rules channels,
 * and should waylay hard feelings that could come from misunderstanding the new stuff.
 */
public final class ThundersEdgeRulesService {

    private static List<MessageEmbed> getRuleEmbeds(SupportedLanguage language, String... rules) {
        return Arrays.stream(rules)
                .map(Mapper::getRule)
                .filter(Objects::nonNull)
                .map(rule -> rule.getRepresentationEmbed(language))
                .filter(Objects::nonNull)
                .toList();
    }

    public static List<MessageEmbed> startOfDraftRules(Game game) {
        List<MessageEmbed> relevantRules =
                new ArrayList<>(getRuleEmbeds(Lang.of(game), "expeditions", "breakthroughAndSynergy", "coexist"));

        Set<String> extraRules = new HashSet<>();
        for (var slice : game.getMiltyDraftManager().getSlices()) {
            for (var tile : slice.getTiles()) {
                if (tile.getTile().isScar()) extraRules.add("entropicScar");
                for (var planet : tile.getTile().getPlanetUnitHolders()) {
                    if (planet.isSpaceStation()) extraRules.add("spaceStations");
                    if (planet.getPlanetTypes().size() > 1) extraRules.add("dualTraitsSkips");
                    if (planet.getTechSpecialities().size() > 1) extraRules.add("dualTraitsSkips");
                }
            }
        }
        for (String rule : extraRules) relevantRules.addAll(getRuleEmbeds(Lang.of(game), rule));
        return relevantRules;
    }

    public static List<MessageEmbed> fractureSpawnedRuleEmbeds(Game game) {
        return getRuleEmbeds(
                Lang.of(game), "fractureOverview", "ingressPlacement", "otherFractureRules", "neutralUnits");
    }

    public static void alertTabletalkWithRulesAtStartOfDraft(Game game) {
        String msg = Msg.of("setup.thundersEdge.draftRules")
                .with("ping", Arg.raw(game.getPing()))
                .build(game);
        if (game.getTableTalkChannel() != null) {
            List<MessageEmbed> embeds = startOfDraftRules(game);
            MessageHelper.sendMessageToChannelWithEmbeds(game.getTableTalkChannel(), msg, embeds);
        }
    }

    public static void alertTabletalkWithFractureRules(Game game) {
        String msg = Msg.of("setup.thundersEdge.fractureRules")
                .with("ping", Arg.raw(game.getPing()))
                .build(game);
        if (game.getTableTalkChannel() != null) {
            List<MessageEmbed> fractureEmbeds = fractureSpawnedRuleEmbeds(game);
            MessageHelper.sendMessageToChannelWithEmbeds(game.getTableTalkChannel(), msg, fractureEmbeds);
        }
    }
}
