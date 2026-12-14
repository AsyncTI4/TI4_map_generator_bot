package ti4.discord.interactions.commands.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.StringTokenizer;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.helpers.Constants;
import ti4.helpers.EronousTiles;
import ti4.helpers.RandomHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Source.ComponentSource;
import ti4.model.TileModel;
import ti4.service.map.AddTileListService;
import ti4.service.map.AddTileService;
import ti4.service.map.AddTileService.RandomOption;

class AddTileListRandom extends GameStateSubcommand {

    AddTileListRandom() {
        super(
                Constants.ADD_TILE_LIST_RANDOM,
                "Show dialog for tile list to generate map (supports random options from /map add_tile_random)",
                true,
                false);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        Game game = getGame();
        Modal modal = AddTileListService.buildMapStringModal(game, "addMapStringRandom");
        if (EronousTiles.OFFERED) modal = withEronousTilesInput(modal, game);
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    private static Modal withEronousTilesInput(Modal modal, Game game) {
        Modal.Builder newModalBuilder = Modal.create(modal.getId(), modal.getTitle());
        modal.getComponents().forEach(newModalBuilder::addComponents);
        boolean hasExistingErTiles = game.getTileMap().values().stream()
                .anyMatch(t -> t.getTileID().toLowerCase().startsWith("er"));
        TextInput sourcesInput = TextInput.create(Constants.INCLUDE_ERONOUS_TILES, TextInputStyle.SHORT)
                .setPlaceholder("(Y)es / (N)o")
                .setValue(hasExistingErTiles ? "Yes" : "No")
                .setRequired(false)
                .build();

        return newModalBuilder
                .addComponents(Label.of("Include Eronous tiles", sourcesInput))
                .build();
    }

    @ModalHandler("addMapStringRandom")
    public static void addMapStringFromModal(ModalInteractionEvent event, Game game) {
        String mapStringRaw = event.getValue("mapString").getAsString().replace(",", " ");
        Set<ComponentSource> sources = AddTileService.getSources(game, wantsEronousTiles(event));

        StringTokenizer tileListTokenizer = new StringTokenizer(mapStringRaw, " ");
        List<String> tilesToAdd = new ArrayList<>();

        // Replace each instance of RandomOption with a randomized tile
        while (tileListTokenizer.hasMoreTokens()) {
            String tileToken = tileListTokenizer.nextToken().trim();
            boolean isCenter = false;
            if (tileToken.contains("{")) {
                isCenter = true;
                tileToken = tileToken.replace("{", "").replace("}", "").trim();
            }

            if (RandomOption.isValid(tileToken)) {
                // Ignoring existing tiles from the map as those will be cleared by addTileListToMap
                List<TileModel> availableTiles = AddTileService.availableTiles(
                        sources, RandomOption.valueOf(tileToken), new HashSet<>(), tilesToAdd);
                if (availableTiles.isEmpty()) {
                    MessageHelper.sendMessageToChannel(
                            event.getChannel(),
                            Texts.getBean()
                                    .render(
                                            Msg.of("common.addTileListRandom.notEnoughTilesDrawFrom")
                                                    .with("tileToken", String.valueOf(tileToken)),
                                            Lang.of(game),
                                            game));
                    return;
                }

                Collections.shuffle(availableTiles, RandomHelper.current());
                tileToken = availableTiles.getFirst().getId();
            }
            tilesToAdd.add((isCenter ? "{" : "") + tileToken + (isCenter ? "}" : ""));
        }

        AddTileListService.addTileListToMap(game, String.join(", ", tilesToAdd), event);
    }

    private static boolean wantsEronousTiles(ModalInteractionEvent event) {
        ModalMapping input = event.getValue(Constants.INCLUDE_ERONOUS_TILES);
        if (input == null) return false;
        String answer = input.getAsString().toLowerCase().trim();
        return "y".equals(answer) || "yes".equals(answer);
    }
}
