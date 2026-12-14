package ti4.service.fow;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.option.FOWOptionService;
import ti4.service.option.FOWOptionService.FOWOption;

@UtilityClass
public class FogPresetService {

    public static Map<FOWOption, Boolean> changes(Game game, FogPreset preset) {
        Map<FOWOption, Boolean> changes = new LinkedHashMap<>();
        if (FOWPlusService.isActive(game) != preset.isFowPlus()) {
            changes.put(FOWOption.FOW_PLUS, preset.isFowPlus());
        }
        preset.optionValues().forEach((option, value) -> {
            if (FOWOptionService.isEnabled(game, option) != value) {
                changes.put(option, value);
            }
        });
        return changes;
    }

    public static void apply(Game game, FogPreset preset) {
        if (preset.isFowPlus()) {
            FOWPlusService.enable(game);
        } else if (FOWPlusService.isActive(game)) {
            FOWPlusService.disable(game);
        }
        preset.optionValues().forEach(game::setFowOption);
    }

    public static void applyAndAnnounce(Game game, FogPreset preset) {
        boolean ghostHexesWereOn = game.getFowOption(FOWOption.GHOST_HEXES);
        boolean fowPlusWasOn = FOWPlusService.isActive(game);
        apply(game, preset);

        MessageChannel gmChannel = GMService.getGMChannel(game);
        if (gmChannel != null) {
            MessageHelper.sendMessageToChannelWithEmbed(
                    gmChannel, appliedText(game, preset, fowPlusWasOn), FogGameSummaryService.fogOptionsEmbed(game));
        }
        MessageChannel mainChannel = game.getMainGameChannel();
        if (!ghostHexesWereOn && game.getFowOption(FOWOption.GHOST_HEXES) && mainChannel != null) {
            MessageHelper.sendMessageToChannel(mainChannel, FogStandardService.ghostHexNote());
        }
    }

    public static Optional<FogPreset> matching(Game game) {
        return Stream.of(FogPreset.values())
                .filter(preset -> changes(game, preset).isEmpty())
                .findFirst();
    }

    public static String status(Game game) {
        Optional<FogPreset> matching = matching(game);
        if (matching.isPresent()) {
            return Texts.getBean()
                    .render(
                            Msg.of("fow.preset.current")
                                    .with("name", matching.get().title(game)),
                            Lang.of(game),
                            game);
        }
        FogPreset closest = Stream.of(FogPreset.values())
                .min(Comparator.comparingInt(preset -> changes(game, preset).size()))
                .orElseThrow();
        int differences = changes(game, closest).size();
        return Texts.getBean()
                .render(
                        Msg.of("fow.preset.custom")
                                .with("name", closest.title(game))
                                .with("count", differences),
                        Lang.of(game),
                        game);
    }

    public static String preview(Game game, FogPreset preset) {
        StringBuilder sb = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("fow.preset.preview")
                                .with("name", preset.title(game))
                                .with("description", preset.description(game)),
                        Lang.of(game),
                        game));
        Map<FOWOption, Boolean> changes = changes(game, preset);
        if (changes.isEmpty()) {
            return sb.append(Texts.getBean().render(Msg.of("fow.preset.same"), Lang.of(game), game))
                    .toString();
        }
        appendTitles(
                game,
                sb,
                Texts.getBean().render(Msg.of("fow.preset.enable"), Lang.of(game), game) + " ",
                changes,
                true);
        appendTitles(
                game,
                sb,
                Texts.getBean().render(Msg.of("fow.preset.disable"), Lang.of(game), game) + " ",
                changes,
                false);
        Boolean fowPlus = changes.get(FOWOption.FOW_PLUS);
        if (Boolean.TRUE.equals(fowPlus)) {
            sb.append(Texts.getBean()
                            .render(
                                    Msg.of("fow.preset.deck")
                                            .with("deck", FOWPlusService.FOWPLUS_EXPLORE_DECK)
                                            .with("rules", FOWPlusService.playChanges(game)),
                                    Lang.of(game),
                                    game))
                    .append('\n');
        } else if (Boolean.FALSE.equals(fowPlus)) {
            sb.append(Texts.getBean().render(Msg.of("fow.preset.restore"), Lang.of(game), game));
        }
        sb.append(Texts.getBean().render(Msg.of("fow.preset.unaffected"), Lang.of(game), game));
        return sb.toString();
    }

    private static void appendTitles(
            Game game, StringBuilder sb, String label, Map<FOWOption, Boolean> changes, boolean value) {
        List<String> titles = changes.entrySet().stream()
                .filter(change -> change.getValue() == value)
                .map(change -> change.getKey().title(game))
                .toList();
        if (!titles.isEmpty()) {
            sb.append(label).append(String.join(", ", titles)).append('\n');
        }
    }

    private static String appliedText(Game game, FogPreset preset, boolean fowPlusWasOn) {
        StringBuilder sb = new StringBuilder(Texts.getBean()
                        .render(Msg.of("fow.preset.applied").with("name", preset.title(game)), Lang.of(game), game))
                .append('\n');
        if (preset.isFowPlus() && !fowPlusWasOn) {
            sb.append(Texts.getBean().render(Msg.of("fow.preset.plus"), Lang.of(game), game))
                    .append(FOWPlusService.playChanges(game))
                    .append(Texts.getBean()
                            .render(
                                    Msg.of("fow.preset.currentDeck").with("deck", game.getExplorationDeckID()),
                                    Lang.of(game),
                                    game));
        }
        if (!preset.isFowPlus() && fowPlusWasOn) {
            sb.append(Texts.getBean()
                    .render(
                            Msg.of("fow.preset.oldDeck").with("deck", game.getExplorationDeckID()),
                            Lang.of(game),
                            game));
        }
        return sb.append(Texts.getBean().render(Msg.of("fow.preset.change"), Lang.of(game), game))
                .toString();
    }

    public static String presetList(Game game) {
        return Stream.of(FogPreset.values())
                .map(preset -> "**" + preset.title(game) + "**: " + preset.description(game))
                .collect(Collectors.joining("\n"));
    }
}
