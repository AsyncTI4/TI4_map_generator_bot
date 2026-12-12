package ti4.service.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.interactions.modals.ModalMapping;
import net.dv8tion.jda.api.modals.Modal;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Tile;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Constants;
import ti4.helpers.DisplayType;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.service.ShowGameService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.explore.AddFrontierTokensService;
import ti4.service.fow.GMService;

@UtilityClass
public class AddTileListService {

    public static boolean addTileListToMap(Game game, String tileList, GenericInteractionCreateEvent event) {
        tileList = tileList.replace("\n", " ");
        tileList = tileList.replace(",", " ");
        tileList = tileList.replace("  ", " ");

        Map<String, String> mappedTilesToPosition = MapStringMapper.getMappedTilesToPosition(tileList, game);
        if (mappedTilesToPosition.isEmpty()) {
            MessageHelper.replyToMessage(
                    event, Texts.getBean().render(Msg.of("setup.map.invalid"), Lang.of(game), game));
            return false;
        }

        List<String> badTiles = new ArrayList<>();
        boolean added = true;
        game.clearTileMap();
        try {
            badTiles = addTileMapToGame(game, mappedTilesToPosition);
        } catch (Exception e) {
            added = false;
            BotLogger.error(new LogOrigin(event, game), e.getMessage(), e);
            MessageHelper.replyToMessage(event, e.getMessage());
        }

        MessageHelper.sendMessageToEventChannel(event, Msg.of("setup.map.set").with("map", game.getMapString()), game);

        if (!badTiles.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(), Msg.of("setup.map.badTiles").with("tiles", badTiles.toString()), game);
        }

        finishSetup(game, event);
        ShowGameService.simpleShowGame(game, event, DisplayType.map);
        return added;
    }

    public static List<String> addTileMapToGame(Game game, Map<String, String> tileMap) throws Exception {
        List<String> badTiles = new ArrayList<>();
        game.clearTileMap();
        for (Map.Entry<String, String> entry : tileMap.entrySet()) {
            String tileID = entry.getValue().toLowerCase();
            if ("-1".equals(tileID)) {
                continue;
            }
            if ("0".equals(tileID)) {
                tileID = "0g";
            }
            if (!TileHelper.isValidTile(tileID)) {
                badTiles.add(tileID);
                tileID = "0gray";
            }
            String tileName = Mapper.getTileID(tileID);
            String position = entry.getKey();
            String tilePath = ImageResources.tile(tileName);
            if (tilePath == null) {
                throw new Exception("Could not find tile: " + tileID);
            }
            Tile tile = new Tile(tileID, position);
            AddTileService.addCustodianToken(tile, game);
            game.setTile(tile);
        }
        return badTiles;
    }

    public static void finishSetup(Game game, @Nullable GenericInteractionCreateEvent event) {
        try {
            Tile tile;
            if (game.getTile("82a") == null) {
                if (game.getTileByPosition("tl") == null) {
                    game.setTile(new Tile("82a", "tl"));
                } else {
                    if (game.getTileByPosition("tr") == null) {
                        game.setTile(new Tile("82a", "tr"));
                    } else {
                        if (game.getTileByPosition("bl") == null) {
                            game.setTile(new Tile("82a", "bl"));
                        }
                    }
                }
            }
            if (Helper.getPlayerFromAbility(game, "diplomats") != null) {
                Tile mallice = game.getTile("82a");
                for (Planet uh : mallice.getPlanetUnitHolders()) {
                    uh.addToken("token_freepeople.png");
                }
            }
            if (game.getTileByPosition("000") == null) {
                tile = new Tile(AliasHandler.resolveTile(Constants.MR), "000");
                AddTileService.addCustodianToken(tile, game);
                game.setTile(tile);
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, game), "Could not add setup and Mallice tiles", e);
        }

        MessageChannel channel = event != null ? event.getMessageChannel() : game.getMainGameChannel();
        if (!game.isBaseGameMode()) {
            AddFrontierTokensService.addFrontierTokens(event, game);
            MessageHelper.sendMessageToChannel(
                    channel, Msg.of("setup.map.frontier").with("emoji", ExploreEmojis.Frontier.toString()), game);
        }
        if (!game.isOrdinianC1Mode() && !game.isLiberationC4Mode()) {
            MessageHelper.sendMessageToChannelWithButtons(
                    game.isFowMode() ? GMService.getGMChannel(game) : game.getMainGameChannel(),
                    Msg.of("setup.map.ready"),
                    game,
                    List.of(Buttons.green(
                            "deal2SOToAll",
                            Msg.of("setup.map.deal.button"),
                            Lang.of(game),
                            CardEmojis.SecretObjectiveAlt)));

            if (!game.isFowMode() && game.getRealPlayers().size() < 3) {
                ButtonHelper.offerPlayerSetupButtons(channel, game);
            }
        }
    }

    public static Modal buildMapStringModal(Game game, String modalId) {
        String fieldId = "mapString";
        SupportedLanguage lang = Lang.of(game);
        Texts texts = Texts.getBean();
        String mapString = game.getMapString();
        TextInput tags = TextInput.create(fieldId, TextInputStyle.PARAGRAPH)
                .setPlaceholder(texts.render(Msg.of("setup.map.paste"), lang, game))
                .setValue(mapString.substring(0, Math.min(mapString.length(), 4000)))
                .setRequired(true)
                .build();
        String title = texts.render(Msg.of("setup.map.title").with("game", game.getName()), lang, game);
        return Modal.create(modalId, title.substring(0, Math.min(title.length(), 45)))
                .addComponents(Label.of(texts.render(Msg.of("setup.map.enter"), lang, game), tags))
                .build();
    }

    @ModalHandler("addMapString")
    public static void addMapStringFromModal(ModalInteractionEvent event, Game game) {
        ModalMapping mapping = event.getValue("mapString");
        if (mapping == null) return;
        String mapStringRaw = mapping.getAsString();
        addTileListToMap(game, mapStringRaw, event);
    }
}
