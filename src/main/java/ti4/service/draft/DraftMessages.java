package ti4.service.draft;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.model.Mapper;

@UtilityClass
public class DraftMessages {
    public enum Heading {
        SUMMARY(Msg.of("setup.draft.heading.summary")),
        SLICES(Msg.of("setup.draft.heading.slices")),
        FACTIONS(Msg.of("setup.draft.heading.factions")),
        POSITION(Msg.of("setup.draft.heading.position"));

        private final Msg title;

        Heading(Msg title) {
            this.title = title;
        }

        public String text(Game game) {
            return Texts.getBean().render(title, Lang.of(game), game);
        }

        public boolean matches(String content) {
            for (SupportedLanguage language : SupportedLanguage.values()) {
                String label = Texts.getBean().render(title, language, null);
                if (this == SUMMARY ? content.startsWith(label) : content.equals(label)) return true;
            }
            return false;
        }
    }

    public String prompt(Game game, Player player) {
        if (player == null) return Texts.getBean().render(Msg.of("setup.draft.idle"), Lang.of(game), game);
        return Texts.getBean().render(Msg.of("setup.draft.up").with("player", player.getPing()), Lang.of(game), game);
    }

    public String category(Game game, Draftable draftable) {
        Msg label = switch (draftable.getType().toString()) {
            case "Slice" -> Msg.of("setup.draft.category.Slice");
            case "Seat" -> Msg.of("setup.draft.category.Seat");
            case "Faction" -> Msg.of("setup.draft.category.Faction");
            case "King" -> Msg.of("setup.draft.category.King");
            case "SpeakerOrder" -> Msg.of("setup.draft.category.SpeakerOrder");
            default -> null;
        };
        return label == null ? draftable.getDisplayName() : Texts.getBean().render(label, Lang.of(game), game);
    }

    public String factionName(String alias, String fallback, SupportedLanguage language) {
        if (language.isEnglish()) return fallback;
        return Mapper.getLocalizedText().field(ModelType.FACTION, alias, "name", fallback, language);
    }

    public Button choiceButton(Game game, DraftChoice choice) {
        Button button = choice.button();
        if (!"Faction".equals(choice.type().toString()) || Lang.of(game).isEnglish()) return button;
        return button.withLabel(factionName(choice.choiceKey(), button.getLabel(), Lang.of(game)));
    }

    public String choice(Game game, DraftChoice choice) {
        if (choice.choiceKey() == null || Lang.of(game).isEnglish()) return choice.formattedName();
        return switch (choice.type().toString()) {
            case "Faction" ->
                choice.identifyingEmoji() + " **"
                        + factionName(choice.choiceKey(), choice.unformattedName(), Lang.of(game)) + "**";
            case "Slice" ->
                Texts.getBean().render(Msg.of("setup.draft.slice").with("id", choice.choiceKey()), Lang.of(game), game);
            case "SpeakerOrder" ->
                Texts.getBean()
                        .render(
                                Msg.of("setup.draft.order")
                                        .with("id", choice.choiceKey().replaceFirst("^pick", "")),
                                Lang.of(game),
                                game);
            case "Seat" ->
                Texts.getBean()
                        .render(
                                Msg.of("setup.draft.seat")
                                        .with("id", choice.choiceKey().replaceFirst("^seat", "")),
                                Lang.of(game),
                                game);
            default -> choice.formattedName();
        };
    }
}
