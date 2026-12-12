package ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperExplore;
import ti4.helpers.ButtonHelperStats;
import ti4.helpers.FoWHelper;
import ti4.helpers.NewStuffHelper;
import ti4.helpers.RelicHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.explore.ExploreService;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
public class StonebornLeadersHandler {
    private static final String PURGE_HAZORUS_FRAGMENT = "purgeHazorusFragment_";
    private static final String EXPLORE_HAZORUS = "exploreHazorus_";
    private static final String GAIN_TEMPUS_UNLEASHED_TG = "gainTempusUnleashedTG";
    private static final String DRAW_TEMPUS_UNLEASHED_AC = "drawTempusUnleashedAc";
    private static final String CHOOSE_METEORIME_RELIC = "chooseMeteorimeRelic_";
    private static final String METEORIME_DRAWN_RELICS = "stonebornMeteorimeDrawnRelics_";
    private static final List<String> HAZORUS_AGENTS = List.of("stonebornagentdormant", "stonebornagentunleashed");
    private static final Pattern EXTRA_RELIC_SUFFIX_PATTERN = Pattern.compile("extra\\d+$");

    public static String tempusUsedKey(Player player) {
        return "stonebornTempusUsedAction_" + player.getFaction();
    }

    public static void offerHazorusFragmentPurge(Game game, Player agentOwner, Player target, String agent) {
        if (!HAZORUS_AGENTS.contains(agent)) {
            return;
        }
        List<Button> buttons = getHazorusFragmentButtons(target, agentOwner, agent);
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    target.getCorrectChannel(),
                    target.getRepresentationNoPing() + " has no relic fragments to purge for "
                            + hazorusNameShownTo(game, target) + ".");
            return;
        }
        NewStuffHelper.sendPaginated(
                target.getCorrectChannel(),
                getHazorusMessage(game, target),
                buttons,
                List.of(),
                target.factionButtonChecker() + PURGE_HAZORUS_FRAGMENT + hazorusIdSegment(agentOwner, agent) + "|");
    }

    public static void offerTempusUnleashedChoice(Game game, Player player, ButtonInteractionEvent event) {
        offerTempusUnleashedChoice(game, player);
    }

    public static boolean offerTempusUnleashedChoice(Game game, Player player) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "stoneborncommanderunleashed")
                || !game.getStoredValue(tempusUsedKey(player)).isEmpty()) {
            return false;
        }
        game.setStoredValue(tempusUsedKey(player), "used");
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCorrectChannel(),
                player.getRepresentation() + ", choose how to resolve _Tempus Unleashed_.",
                List.of(
                        Buttons.green(
                                player.factionButtonChecker() + GAIN_TEMPUS_UNLEASHED_TG,
                                "Gain 1 Trade Good",
                                FactionEmojis.stoneborn),
                        Buttons.green(player.factionButtonChecker() + DRAW_TEMPUS_UNLEASHED_AC, "Draw 1 Action Card")));
        return true;
    }

    @ButtonHandler(GAIN_TEMPUS_UNLEASHED_TG)
    public static void gainTempusUnleashedTradeGood(Game game, Player player, ButtonInteractionEvent event) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "stoneborncommanderunleashed")) {
            return;
        }
        ButtonHelperStats.gainTGs(event, game, player, 1, false);
        ButtonHelper.deleteAllButtons(event);
    }

    @ButtonHandler(DRAW_TEMPUS_UNLEASHED_AC)
    public static void drawTempusUnleashedActionCard(Game game, Player player, ButtonInteractionEvent event) {
        if (!game.playerHasLeaderUnlockedOrAlliance(player, "stoneborncommanderunleashed")) {
            return;
        }
        ActionCardHelper.drawActionCards(player, 1);
        MessageHelper.sendMessageToChannel(
                event.getMessageChannel(),
                player.getRepresentationNoPing() + " drew 1 action card with _Tempus Unleashed_.");
        ButtonHelper.deleteButtonAndDeleteMessageIfEmpty(event);
    }

    public static void resolveTempusAfterNonActionCardComponentPurge(Game game, Player player) {
        CommanderUnlockCheckService.checkPlayer(player, "stoneborn");
        if (game.playerHasLeaderUnlockedOrAlliance(player, "stoneborncommanderdormant")
                && game.getStoredValue(tempusUsedKey(player)).isEmpty()) {
            player.gainCommodities(1);
            game.setStoredValue(tempusUsedKey(player), "used");
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing() + " gained 1 commodity with _Tempus Dormant_.");
            return;
        }
        offerTempusUnleashedChoice(game, player);
    }

    public static boolean drawThreeRelicsAndOfferOne(Game game, Player player) {
        if (game.getAllRelics().size() < 3) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    player.getRepresentationNoPing()
                            + " cannot resolve _Meteorime Dormant_ because fewer than 3 relics remain.");
            return false;
        }
        if (!game.getStoredValue(METEORIME_DRAWN_RELICS + player.getFaction()).isEmpty()) {
            return false;
        }

        List<String> relics = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            relics.add(game.drawRelic());
        }
        game.setStoredValue(METEORIME_DRAWN_RELICS + player.getFaction(), String.join(",", relics));
        MessageHelper.sendMessageToChannelWithEmbedsAndButtons(
                player.getCorrectChannel(),
                player.getRepresentationNoPing()
                        + ", choose 1 relic to gain with _Meteorime Dormant_. The rest will be shuffled back into the relic deck.",
                getRelicEmbeds(relics),
                getMeteorimeRelicButtons(player, relics));
        return true;
    }

    @ButtonHandler(CHOOSE_METEORIME_RELIC)
    public static void chooseMeteorimeRelic(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        int relicIndex = getRelicIndex(buttonID.substring(CHOOSE_METEORIME_RELIC.length()));
        List<String> relics = getMeteorimeDrawnRelics(game, player);
        if (relicIndex < 0 || relicIndex >= relics.size()) {
            ButtonHelper.deleteMessage(event);
            return;
        }

        String relic = relics.remove(relicIndex);
        game.getAllRelics().addAll(relics);
        game.shuffleRelics();
        game.setStoredValue(METEORIME_DRAWN_RELICS + player.getFaction(), "");
        RelicHelper.gainRelicAndNotify(player, event, game, normalizeRelicID(relic), "gained");
        ButtonHelper.deleteMessage(event);
    }

    private static List<Button> getMeteorimeRelicButtons(Player player, List<String> relics) {
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < relics.size(); i++) {
            var relic = Mapper.getRelic(normalizeRelicID(relics.get(i)));
            if (relic != null) {
                buttons.add(Buttons.green(
                        player.factionButtonChecker() + CHOOSE_METEORIME_RELIC + i, "Choose " + relic.getName()));
            }
        }
        return buttons;
    }

    private static List<MessageEmbed> getRelicEmbeds(List<String> relics) {
        return relics.stream()
                .map(StonebornLeadersHandler::normalizeRelicID)
                .map(Mapper::getRelic)
                .filter(java.util.Objects::nonNull)
                .map(relic -> relic.getRepresentationEmbed(false, true))
                .toList();
    }

    private static List<String> getMeteorimeDrawnRelics(Game game, Player player) {
        String drawnRelics = game.getStoredValue(METEORIME_DRAWN_RELICS + player.getFaction());
        return drawnRelics.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(drawnRelics.split(",")));
    }

    private static String normalizeRelicID(String relicID) {
        return EXTRA_RELIC_SUFFIX_PATTERN.matcher(relicID).replaceFirst("");
    }

    private static int getRelicIndex(String indexText) {
        try {
            return Integer.parseInt(indexText);
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @ButtonHandler(PURGE_HAZORUS_FRAGMENT)
    public static void purgeHazorusFragment(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        purgeHazorusFragment(game, player, event, buttonID, false);
    }

    @ButtonHandler("hazorusAsterith_")
    public static void useAsterithForHazorus(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        purgeHazorusFragment(
                game, player, event, PURGE_HAZORUS_FRAGMENT + buttonID.substring("hazorusAsterith_".length()), true);
    }

    private static void purgeHazorusFragment(
            Game game, Player player, ButtonInteractionEvent event, String buttonID, boolean asterith) {
        String[] payload = buttonID.substring(PURGE_HAZORUS_FRAGMENT.length()).split("\\|", 3);
        if (payload.length != 3) {
            return;
        }
        Player agentOwner = game.getPlayerFromColorOrFaction(payload[0]);
        String agent = hazorusAgentFromIdSegment(payload[1]);
        if (agentOwner == null
                || !HAZORUS_AGENTS.contains(agent)
                || agentOwner.getLeader(agent).filter(Leader::isExhausted).isEmpty()) {
            return;
        }
        if (NewStuffHelper.turnPage(
                event,
                buttonID,
                getHazorusMessage(game, player),
                () -> getHazorusFragmentButtons(player, agentOwner, agent),
                List.of(),
                player.factionButtonChecker() + PURGE_HAZORUS_FRAGMENT + payload[0] + "|" + payload[1] + "|")) {
            return;
        }
        if (!player.getFragments().contains(payload[2])) {
            return;
        }
        if (asterith) {
            var fragment = Mapper.getExplore(payload[2]);
            if (fragment == null || !TheodisiMonumentsHandler.useAsterith(game, player, fragment.getType(), event))
                return;
        } else {
            ButtonHelperExplore.resolvePurgedFragments(game, player, event, List.of(payload[2]));
        }
        offerHazorusExploration(game, player, agentOwner, agent, payload[2], event);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(EXPLORE_HAZORUS)
    public static void exploreHazorus(Game game, Player player, ButtonInteractionEvent event, String buttonID) {
        String[] payload = buttonID.substring(EXPLORE_HAZORUS.length()).split("\\|", 4);
        if (payload.length != 4) {
            return;
        }
        Player agentOwner = game.getPlayerFromColorOrFaction(payload[0]);
        String agentId = hazorusAgentFromIdSegment(payload[1]);
        Leader agent = agentOwner == null ? null : agentOwner.getLeader(agentId).orElse(null);
        Planet planet = game.getPlanetsInfo().get(payload[3]);
        Tile tile = game.getTileFromPlanet(payload[3]);
        if (agent == null
                || !agent.isExhausted()
                || planet == null
                || !player.getPlanetsAllianceMode().contains(payload[3])
                || planet.getPlanetTypes().stream().noneMatch(payload[2]::equalsIgnoreCase)) {
            return;
        }
        int explorationCount = "stonebornagentunleashed".equals(agentId) ? 2 : 1;
        for (int i = 0; i < explorationCount; i++) {
            ExploreService.explorePlanet(event, tile, payload[3], payload[2], player, true, game, 1, false);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void offerHazorusExploration(
            Game game, Player target, Player agentOwner, String agent, String fragment, ButtonInteractionEvent event) {
        var fragmentModel = Mapper.getExplore(fragment);
        if (fragmentModel == null) {
            return;
        }
        List<String> traits = fragmentModel.getAlias().contains("unknown")
                ? List.of("cultural", "hazardous", "industrial")
                : List.of(fragmentModel.getType().toLowerCase());
        List<Button> buttons = new ArrayList<>();
        traits.forEach(trait -> game.getPlanetsInfo().values().stream()
                .filter(planet -> target.getPlanetsAllianceMode().contains(planet.getName()))
                .filter(planet -> planet.getPlanetTypes().stream().anyMatch(trait::equalsIgnoreCase))
                .forEach(planet -> {
                    buttons.add(Buttons.gray(
                            target.factionButtonChecker() + EXPLORE_HAZORUS + hazorusIdSegment(agentOwner, agent) + "|"
                                    + trait + "|" + planet.getName(),
                            "Explore " + planet.getRepresentation(game) + (traits.size() > 1 ? " As " + trait : ""),
                            ExploreEmojis.getTraitEmoji(trait)));
                    StonebornTechHandler.addDormantXenolithExploreButton(
                            buttons,
                            target,
                            planet.getName(),
                            trait,
                            "Explore " + planet.getRepresentation(game) + " With Xenolith"
                                    + (traits.size() > 1 ? " As " + trait : ""));
                }));
        if (buttons.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    target.getCorrectChannel(),
                    target.getRepresentationNoPing() + " has no eligible planet to explore with "
                            + hazorusNameShownTo(game, target) + ".");
            return;
        }
        String twice = "stonebornagentunleashed".equals(agent) ? " twice" : "";
        NewStuffHelper.sendPaginated(
                target.getCorrectChannel(),
                target.getRepresentation() + ", choose a planet to explore" + twice + " with "
                        + hazorusNameShownTo(game, target) + ".",
                buttons,
                List.of(),
                target.factionButtonChecker() + EXPLORE_HAZORUS + hazorusIdSegment(agentOwner, agent) + "|");
    }

    private static List<Button> getHazorusFragmentButtons(Player target, Player agentOwner, String agent) {
        List<Button> buttons = new ArrayList<>(target.getFragments().stream()
                .map(Mapper::getExplore)
                .filter(fragment -> fragment != null)
                .map(fragment -> Buttons.green(
                        target.factionButtonChecker() + PURGE_HAZORUS_FRAGMENT + hazorusIdSegment(agentOwner, agent)
                                + "|" + fragment.getAlias(),
                        "Purge " + fragment.getName(),
                        ExploreEmojis.getFragEmoji(fragment.getType())))
                .toList());
        buttons.addAll(TheodisiMonumentsHandler.getAsterithFragmentButtons(
                target.getGame(), target, "hazorusAsterith_" + hazorusIdSegment(agentOwner, agent) + "|"));
        return buttons;
    }

    private static String getHazorusMessage(Game game, Player target) {
        return target.getRepresentation()
                + ", you may purge 1 relic fragment to explore a matching planet with "
                + hazorusNameShownTo(game, target)
                + ".";
    }

    private static String hazorusNameShownTo(Game game, Player reader) {
        boolean ownsHazorus = HAZORUS_AGENTS.stream().anyMatch(reader::hasLeader);
        return game.isFowMode() && !ownsHazorus ? "an agent" : "Hazorus";
    }

    private static String hazorusIdSegment(Player agentOwner, String agent) {
        String agentSegment = agentOwner.getGame().isFowMode() ? String.valueOf(HAZORUS_AGENTS.indexOf(agent)) : agent;
        return FoWHelper.factionOrColorForButtonId(agentOwner) + "|" + agentSegment;
    }

    private static String hazorusAgentFromIdSegment(String segment) {
        return switch (segment) {
            case "0", "1" -> HAZORUS_AGENTS.get(Integer.parseInt(segment));
            default -> segment;
        };
    }
}
