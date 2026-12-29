package ti4.service.draft;

import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.service.draft.draftables.MantisTileDraftable;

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
            return title.build(game);
        }

        public boolean matches(String content) {
            for (SupportedLanguage language : SupportedLanguage.values()) {
                String label = title.build(language);
                if (this == SUMMARY ? content.startsWith(label) : content.equals(label)) return true;
            }
            return false;
        }
    }

    public String missingSettings(GenericInteractionCreateEvent event) {
        return Msg.of("setup.draft.problem.noSettings").build(Lang.of(event, null));
    }

    public String missingGame(GenericInteractionCreateEvent event) {
        return Msg.of("setup.draft.problem.noGame").build(Lang.of(event, null));
    }

    public String unknownCommand(DraftManager draftManager, String command) {
        return Msg.of("setup.draft.problem.unknownCommand")
                .with("command", command)
                .build(draftManager.getGame());
    }

    public String unknownButton(DraftManager draftManager, String button) {
        return Msg.of("setup.draft.problem.unknownButton")
                .with("button", button)
                .build(draftManager.getGame());
    }

    public String prompt(Game game, Player player) {
        if (player == null) return Msg.of("setup.draft.idle").build(game);
        return Msg.of("setup.draft.up").with("player", player.getPing()).build(game);
    }

    public String category(Game game, Draftable draftable) {
        Msg label = switch (draftable.getType().toString()) {
            case "Slice" -> Msg.of("setup.draft.category.Slice");
            case "Seat" -> Msg.of("setup.draft.category.Seat");
            case "Faction" -> Msg.of("common.faction");
            case "King" -> Msg.of("setup.draft.category.King");
            case "SpeakerOrder" -> Msg.of("setup.draft.category.SpeakerOrder");
            case "MantisTile" -> Msg.of("setup.draft.category.MantisTile");
            case "AndcatRefPackage" -> Msg.of("setup.draft.category.ReferenceCards");
            default -> null;
        };
        return label == null ? draftable.getDisplayName() : label.build(game);
    }

    public String factionName(String alias, String fallback, SupportedLanguage language) {
        if (language.isEnglish()) return fallback;
        return Mapper.getLocalizedText().field(ModelType.FACTION, alias, "name", fallback, language);
    }

    public String tileName(Game game, DraftChoice choice) {
        String name = Mapper.getTileRepresentation(MantisTileDraftable.getItemId(choice.choiceKey()), Lang.of(game));
        return name == null ? choice.unformattedName() : name;
    }

    public Button choiceButton(Game game, DraftChoice choice) {
        Button button = choice.button();
        if (MantisTileDraftable.TYPE.equals(choice.type())) return button.withLabel(tileName(game, choice));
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
                Msg.of("setup.draft.slice").with("id", choice.choiceKey()).build(game);
            case "SpeakerOrder" ->
                Msg.of("setup.draft.order")
                        .with("id", choice.choiceKey().replaceFirst("^pick", ""))
                        .build(game);
            case "Seat" ->
                Msg.of("setup.draft.seat")
                        .with("id", choice.choiceKey().replaceFirst("^seat", ""))
                        .build(game);
            case "MantisTile" -> tileName(game, choice);
            default -> choice.formattedName();
        };
    }
}
