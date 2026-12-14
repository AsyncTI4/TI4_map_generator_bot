package ti4.discord.interactions.commands.map;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import net.dv8tion.jda.api.utils.FileUpload;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.map.MapJsonIOService;

class ExportToJson extends GameStateSubcommand {

    public ExportToJson() {
        super(Constants.EXPORT_MAP_JSON, "Export map data to JSON", false, false);
        addOptions(new OptionData(OptionType.BOOLEAN, "include_tokens", "Include tokens (default: true)"));
        // addOptions(new OptionData(OptionType.BOOLEAN, "include_attachments", "Include attachments (default: true)"));
        addOptions(new OptionData(OptionType.BOOLEAN, "include_lore", "Include lore (default: true)"));
        addOptions(new OptionData(OptionType.STRING, Constants.GAME_NAME, "Game to export").setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        if (!FoWHelper.canSeeWholeMap(game, event)) {
            MessageHelper.replyToMessage(
                    event, "In an active Fog of War game only the GM can export, from the GM room.");
            return;
        }

        boolean includeTokens = event.getOption("include_tokens") == null
                || event.getOption("include_tokens").getAsBoolean();
        boolean includeAttachments = false;
        boolean includeLore = event.getOption("include_lore") == null
                || event.getOption("include_lore").getAsBoolean();
        String json = MapJsonIOService.exportMapAsJson(event, game, includeTokens, includeAttachments, includeLore);
        if (json == null) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(), "Failed to export map to JSON.\n-# Solax has been pinged");
            return;
        }

        File exportFile = new File(game.getName() + "_map.json");
        try (FileWriter writer = new FileWriter(exportFile, StandardCharsets.UTF_8)) {
            writer.write(json);
        } catch (IOException e) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.exportToJson.failedExportMapJson")
                                            .with("error", String.valueOf(e.getMessage())),
                                    Lang.of(game),
                                    game));
            return;
        }

        event.getChannel()
                .sendFiles(FileUpload.fromData(exportFile))
                .setContent("### Export of " + game.getName() + " Map:\n-# note that this feature is still WIP")
                .queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
