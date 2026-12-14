package ti4.discord.interactions.commands.tokens;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.CommandInteractionPayload;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.image.io.ImageResources;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.map.OneWayAdjacencyHintService;
import ti4.service.planet.PlanetService;

public class AddTokenCommand extends AddRemoveTokenCommand {

    @Override
    void doAction(SlashCommandInteractionEvent event, List<String> colors, Tile tile, Game game) {
        String tokenName =
                event.getOption(Constants.TOKEN, "", OptionMapping::getAsString).toLowerCase();
        if (tokenName.isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean().render(Msg.of("common.game.tokenMissing"), Lang.of(game), game));
            return;
        }
        tokenName = StringUtils.substringBefore(tokenName, " ");
        tokenName = AliasHandler.resolveAttachment(tokenName);
        if (!Mapper.isValidToken(tokenName)) {
            MessageHelper.sendMessageToChannel(
                    event.getChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("common.addTokenCommand.tokenNotFound")
                                            .with("tokenName", String.valueOf(tokenName)),
                                    Lang.of(game),
                                    game));
            return;
        }
        addToken(event, tile, tokenName, game);
        game.clearPlanetsCache();
    }

    public static void addToken(GenericInteractionCreateEvent event, Tile tile, String tokenName, Game game) {
        MessageChannel channel = event != null ? event.getMessageChannel() : game.getMainGameChannel();
        String tokenFileName = Mapper.getAttachmentImagePath(tokenName);
        String tokenPath = ImageResources.attachment(tokenFileName);
        if (tokenFileName != null && tokenPath != null) {
            addToken(event, tile, tokenFileName, true, game);
        } else {
            tokenName = AliasHandler.resolveToken(tokenName);
            tokenFileName = Mapper.getTokenID(tokenName);
            if (!ImageResources.hasTokenImage(tokenFileName)) {
                MessageHelper.sendMessageToChannel(channel, "Token: " + tokenName + " is not valid");
                return;
            }
            if ("token_theodisi_mine.png".equals(tokenFileName)) {
                if (!XytherisAbilityHandler.addMine(game, tile)) {
                    MessageHelper.sendMessageToChannel(
                            channel, Texts.getBean().render(Msg.of("common.game.mines"), Lang.of(game), game));
                }
                return;
            }
            if ("token_theodisi_oblivionreflection.png".equals(tokenFileName)) {
                if (!OblivionAbilityHandler.addReflection(game, tile)) {
                    MessageHelper.sendMessageToChannel(
                            channel, Texts.getBean().render(Msg.of("common.game.reflection"), Lang.of(game), game));
                }
                return;
            }
            if (Mapper.getOneWayWormholeToken(tokenFileName) != null) {
                OneWayAdjacencyHintService.hintOnce(game, channel);
            }
            addToken(
                    event,
                    tile,
                    tokenFileName,
                    Mapper.getSpecialCaseValues(Constants.PLANET).contains(tokenName)
                            || "token_theodisi_kairnexpedition.png".equals(tokenFileName),
                    game);
        }
    }

    private static void addToken(
            GenericInteractionCreateEvent event, Tile tile, String tokenID, boolean needSpecifyPlanet, Game game) {
        MessageChannel channel = event != null ? event.getMessageChannel() : game.getMainGameChannel();
        String unitHolder = Constants.SPACE;
        if (needSpecifyPlanet) {
            OptionMapping option = null;
            if (event instanceof SlashCommandInteractionEvent) {
                option = ((CommandInteractionPayload) event).getOption(Constants.PLANET);
            }

            if (option != null) {
                unitHolder = option.getAsString().toLowerCase();
            } else {
                Set<String> unitHolderIDs = tile.getUnitHolders().keySet();
                if (unitHolderIDs.size() == 2) {
                    Set<String> unitHolders = new HashSet<>(unitHolderIDs);
                    unitHolders.remove(Constants.SPACE);
                    unitHolder = unitHolders.iterator().next();
                } else {
                    String message = "Multiple planets present in system, need to specify planet.";
                    if (unitHolderIDs.size() == 1) {
                        message = "No planets present in system.";
                    }
                    MessageHelper.sendMessageToChannel(channel, message);
                    return;
                }
            }
        }

        unitHolder = unitHolder.replace(" ", "");
        StringTokenizer planetTokenizer = new StringTokenizer(unitHolder, ",");
        while (planetTokenizer.hasMoreTokens()) {
            String planet = planetTokenizer.nextToken();
            planet = PlanetService.getPlanet(tile, AliasHandler.resolvePlanet(planet));
            if (!tile.isSpaceHolderValid(planet)) {
                MessageHelper.sendMessageToChannel(channel, "Planet: " + planet + " is not valid and not supported.");
                continue;
            }
            if (tokenID.contains("dmz")) {
                Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
                UnitHolder planetUnitHolder = unitHolders.get(planet);
                UnitHolder spaceUnitHolder = unitHolders.get(Constants.SPACE);
                for (UnitKey key : planetUnitHolder.getUnitKeys()) {
                    int amt = planetUnitHolder.getUnitCount(key);
                    var removed = planetUnitHolder.removeUnit(key, amt);
                    if (Set.of(UnitType.Fighter, UnitType.Infantry, UnitType.Mech)
                            .contains(key.unitType())) {
                        spaceUnitHolder.addUnitsWithStates(key, removed);
                    }
                }
            }
            if (tokenID.contains("facility")) {
                String facility = tokenID;
                Player player = game.getActivePlayer();
                for (Player p2 : game.getRealPlayers()) {
                    if (p2.getPlanets().contains(planet)) {
                        player = p2;
                    }
                }
                if (!facility.contains("embassy")) {
                    tile.addToken(tokenID, planet);
                } else {
                    int embassy = ButtonHelperSCs.getNearbyEmbassyCount(game, tile, player);
                    tile.addToken("attachment_facilityembassy" + (embassy + 1) + ".png", planet);
                    ButtonHelperSCs.updateEmbassies(game, player, tile);
                }
            } else {
                tile.addToken(tokenID, planet);
            }
            for (String tp : Constants.TOKEN_PLANETS) {
                if (tokenID.equals(Mapper.getTokenID(tp))) {
                    Helper.addTokenPlanetToTile(game, tile, tp);
                }
            }
        }
    }

    @Override
    public String getDescription() {
        return "Add token to tile/planet";
    }

    @Override
    public String getName() {
        return Constants.ADD_TOKEN;
    }

    @Override
    public List<OptionData> getOptions() {
        return List.of(
                new OptionData(OptionType.STRING, Constants.TOKEN, "Token name")
                        .setRequired(true)
                        .setAutoComplete(true),
                new OptionData(OptionType.STRING, Constants.TILE_NAME, "System/Tile name")
                        .setRequired(true)
                        .setAutoComplete(true),
                new OptionData(OptionType.STRING, Constants.PLANET, "Planet name").setAutoComplete(true));
    }
}
