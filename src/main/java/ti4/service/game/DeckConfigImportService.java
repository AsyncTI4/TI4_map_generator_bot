package ti4.service.game;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.Data;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.json.JsonMapperManager;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.DeckModel;
import ti4.model.Mapper;

@UtilityClass
public class DeckConfigImportService {

    private static final String EXPECTED_SCHEMA = "ti4-deck-editor-config";
    private static final int MAX_UNKNOWN_IDS_LISTED = 10;

    public static boolean importDeckConfig(GenericInteractionCreateEvent event, Game game, String json) {
        DeckConfigIO config;
        try {
            config = JsonMapperManager.basic().readValue(json, DeckConfigIO.class);
        } catch (Exception e) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.deckConfigImport.failedParseDeckConfigJson")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
            return false;
        }

        String summary;
        try {
            summary = applyConfig(event, game, config);
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(game), "Failed to import deck config " + Constants.solaxPing(), e);
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.deckConfigImport.failedImportDeckConfigSolax")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
            return false;
        }
        MessageHelper.sendMessageToChannel(event.getMessageChannel(), summary);
        return true;
    }

    static String applyConfig(GenericInteractionCreateEvent event, Game game, DeckConfigIO config) {
        StringBuilder applied = new StringBuilder();
        StringBuilder problems = new StringBuilder();

        if (config.getSchema() != null && !EXPECTED_SCHEMA.equals(config.getSchema())) {
            problems.append("- Unexpected schema '")
                    .append(config.getSchema())
                    .append("' (expected '")
                    .append(EXPECTED_SCHEMA)
                    .append("') — attempting import anyway.\n");
        }

        Map<DeckConfigSlot, DeckModel> targets = resolveSlots(config, problems);
        Map<DeckConfigSlot, List<String>> exclusions = resolveExclusions(game, config, targets, problems);
        for (Map.Entry<DeckConfigSlot, DeckModel> target : targets.entrySet()) {
            DeckConfigSlot slot = target.getKey();
            List<String> excludedIds = exclusions.getOrDefault(slot, List.of());
            if (slot.hasDrawPile()) {
                rebuildSlot(game, slot, target.getValue(), excludedIds, applied, problems);
            } else {
                setSlotWithoutDrawPile(event, game, slot, target.getValue(), applied, problems);
            }
        }

        StringBuilder summary = new StringBuilder("Deck config imported.\n");
        summary.append(applied.isEmpty() ? "- No deck slots were changed.\n" : applied);
        if (!problems.isEmpty()) {
            summary.append("\nWarnings / skipped:\n").append(problems);
        }
        return summary.toString();
    }

    private static Map<DeckConfigSlot, DeckModel> resolveSlots(DeckConfigIO config, StringBuilder problems) {
        Map<DeckConfigSlot, DeckModel> targets = new LinkedHashMap<>();
        if (config.getSlots() == null) return targets;

        for (Map.Entry<String, String> entry : config.getSlots().entrySet()) {
            String slotKey = entry.getKey();
            String alias = entry.getValue();
            if (StringUtils.isBlank(alias)) continue;

            DeckConfigSlot slot = DeckConfigSlot.ofKey(slotKey);
            if (slot == null) {
                problems.append("- Slot '").append(slotKey).append("': not a settable deck slot — skipped.\n");
                continue;
            }
            DeckModel deck = Mapper.getDeck(alias);
            if (deck == null || !deck.isValid()) {
                problems.append("- Slot '")
                        .append(slotKey)
                        .append("': unknown or invalid deck '")
                        .append(alias)
                        .append("' — skipped.\n");
                continue;
            }
            if (deck.getType() != slot.getDeckType()) {
                problems.append("- Slot '")
                        .append(slotKey)
                        .append("': deck '")
                        .append(alias)
                        .append("' has the wrong type (")
                        .append(deck.getType().typeName())
                        .append(") — skipped.\n");
                continue;
            }
            targets.put(slot, deck);
        }
        return targets;
    }

    private static Map<DeckConfigSlot, List<String>> resolveExclusions(
            Game game, DeckConfigIO config, Map<DeckConfigSlot, DeckModel> targets, StringBuilder problems) {
        Map<DeckConfigSlot, List<String>> exclusions = new LinkedHashMap<>();
        if (config.getExclusions() == null) return exclusions;

        for (Map.Entry<String, List<String>> entry : config.getExclusions().entrySet()) {
            String alias = entry.getKey();
            List<String> cardIds = entry.getValue() == null
                    ? List.of()
                    : entry.getValue().stream().filter(StringUtils::isNotBlank).toList();
            if (cardIds.isEmpty()) continue;

            DeckModel deck = Mapper.getDeck(alias);
            DeckConfigSlot slot = deck == null ? null : DeckConfigSlot.ofDeckType(deck.getType());
            if (slot == null) {
                appendSkippedExclusions(problems, alias, cardIds, "unknown deck");
                continue;
            }
            if (!slot.hasDrawPile()) {
                appendSkippedExclusions(
                        problems, alias, cardIds, typeName(slot) + "s have no draw pile to exclude from");
                continue;
            }
            DeckModel deckAfterSlots = targets.get(slot);
            String currentAlias = deckAfterSlots != null ? deckAfterSlots.getAlias() : slot.currentDeckId(game);
            if (!alias.equals(currentAlias)) {
                appendSkippedExclusions(
                        problems,
                        alias,
                        cardIds,
                        "not the game's current " + typeName(slot) + " (current: " + currentAlias + ")");
                continue;
            }
            targets.putIfAbsent(slot, deck);
            exclusions.put(slot, cardIds);
        }
        return exclusions;
    }

    private static void rebuildSlot(
            Game game,
            DeckConfigSlot slot,
            DeckModel deck,
            List<String> excludedIds,
            StringBuilder applied,
            StringBuilder problems) {
        Set<String> deckCards = new LinkedHashSet<>(deck.getNewDeck());
        Set<String> excluded = new LinkedHashSet<>();
        List<String> unknownIds = new ArrayList<>();
        for (String id : excludedIds) {
            if (deckCards.contains(id)) {
                excluded.add(id);
            } else {
                unknownIds.add(id);
            }
        }
        appendUnknownIds(problems, deck, unknownIds);

        List<String> cardsElsewhere = slot.cardsOutsideDrawPile(game);
        List<String> drawPile = deck.getNewShuffledDeck();
        drawPile.removeIf(excluded::contains);
        int removedAsElsewhere = 0;
        for (String id : cardsElsewhere) {
            if (drawPile.remove(id)) removedAsElsewhere++;
        }

        if (!slot.isEveryCardLocationTracked() && game.hasStrategyPhaseStarted()) {
            List<String> wouldReturn = untrackedMissingCards(game, slot, cardsElsewhere).stream()
                    .filter(drawPile::contains)
                    .distinct()
                    .toList();
            if (!wouldReturn.isEmpty()) {
                problems.append("- ")
                        .append(slot.getKey())
                        .append(": not rebuilt — ")
                        .append(wouldReturn.size())
                        .append(" card(s) of ")
                        .append(slot.currentDeckId(game))
                        .append(
                                " are missing without a record (purged in play, or excluded earlier) and the game has started: ")
                        .append(listCapped(wouldReturn))
                        .append(". Exclude them in the config, or use `/game set_deck` with `reset_deck`.\n");
                return;
            }
        }

        slot.install(game, deck, drawPile, excluded);
        applied.append("- ")
                .append(slot.getKey())
                .append(": rebuilt ")
                .append(deck.getAlias())
                .append(" — ")
                .append(slot.drawPile(game).size())
                .append(" in draw pile (")
                .append(excluded.size())
                .append(" excluded, ")
                .append(removedAsElsewhere)
                .append(" in hands/discard/play)\n");
    }

    private static List<String> untrackedMissingCards(Game game, DeckConfigSlot slot, List<String> cardsElsewhere) {
        DeckModel currentDeck = Mapper.getDeck(slot.currentDeckId(game));
        if (currentDeck == null) return List.of();
        List<String> missing = currentDeck.getNewDeck();
        slot.drawPile(game).forEach(missing::remove);
        cardsElsewhere.forEach(missing::remove);
        return missing;
    }

    private static void setSlotWithoutDrawPile(
            GenericInteractionCreateEvent event,
            Game game,
            DeckConfigSlot slot,
            DeckModel deck,
            StringBuilder applied,
            StringBuilder problems) {
        if (SetDeckService.setDeck(event, game, slot.getKey(), deck, false)) {
            applied.append("- ")
                    .append(slot.getKey())
                    .append(": set to ")
                    .append(deck.getAlias())
                    .append('\n');
        } else {
            problems.append("- Slot '").append(slot.getKey()).append("': validation failed — skipped.\n");
        }
    }

    private static void appendSkippedExclusions(
            StringBuilder problems, String alias, List<String> cardIds, String reason) {
        problems.append("- Exclusions for '")
                .append(alias)
                .append("' skipped (")
                .append(cardIds.size())
                .append(" cards): ")
                .append(reason)
                .append('\n');
    }

    private static void appendUnknownIds(StringBuilder problems, DeckModel deck, List<String> unknownIds) {
        if (unknownIds.isEmpty()) return;
        problems.append("- Exclusions for '")
                .append(deck.getAlias())
                .append("': ")
                .append(unknownIds.size())
                .append(" id(s) are not in that deck and were ignored: ")
                .append(listCapped(unknownIds))
                .append('\n');
    }

    private static String listCapped(List<String> ids) {
        String listed = String.join(", ", ids.subList(0, Math.min(ids.size(), MAX_UNKNOWN_IDS_LISTED)));
        int more = ids.size() - MAX_UNKNOWN_IDS_LISTED;
        return more > 0 ? listed + " …and " + more + " more" : listed;
    }

    private static String typeName(DeckConfigSlot slot) {
        return slot.getDeckType().typeName().toLowerCase(Locale.ROOT);
    }

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class DeckConfigIO {
        private String schema;
        private Integer version;
        private String savedAt;
        // Keyed by deck-slot name (Constants.AC_DECK, AGENDA_DECK, ...); value is a deck alias.
        private Map<String, String> slots;
        // Keyed by deck alias; value is the list of card ids to remove from that deck.
        private Map<String, List<String>> exclusions;
    }
}
