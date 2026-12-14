package ti4.discord.interactions.buttons.handlers.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;

@UtilityClass
class EditTagsButtonHandler {

    @ButtonHandler(value = "editTags~MDL", save = false)
    public static void handleEditTags(ButtonInteractionEvent event, Game game) {
        String modalId = "editTags";
        String currentTags = String.join(";", game.getTags());
        if (currentTags.isBlank()) currentTags = null;

        String fieldID = "tags";
        TextInput tags = TextInput.create(fieldID, TextInputStyle.SHORT)
                .setPlaceholder("Add tags here, separated by semicolons. Leave blank to delete all tags.")
                .setValue(currentTags)
                .build();
        Modal modal = Modal.create(modalId, "Tags for Game " + game.getName())
                .addComponents(Label.of("Edit Tags", tags))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("editTags")
    public static void finishEditTags(ModalInteractionEvent event, Game game) {
        ModalMapping mapping = event.getValue("tags");
        String tagsRaw = mapping.getAsString();
        List<String> currentTags = game.getTags();
        if (tagsRaw.isEmpty()) {
            game.setTags(new ArrayList<>());
        } else {
            List<String> tags = new ArrayList<>(Arrays.asList((tagsRaw.split(";"))));
            game.setTags(tags);
        }
        MessageHelper.sendMessageToEventChannel(
                event,
                Texts.getBean()
                        .render(
                                Msg.of("common.editTags.changedTagsFrom")
                                        .with("currentTags", String.valueOf(currentTags))
                                        .with("game", String.valueOf(game.getTags())),
                                Lang.of(game),
                                game));
    }
}
