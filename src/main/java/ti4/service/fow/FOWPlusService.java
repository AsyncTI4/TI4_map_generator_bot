package ti4.service.fow;

import com.nimbusds.jose.util.Pair;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.ids.DifferentDestinationIds;
import ti4.discord.interactions.buttons.ids.RingButtonIds;
import ti4.discord.interactions.commands.tokens.AddTokenCommand;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperActionCards;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.MapPositionMapper;
import ti4.model.UnitModel;
import ti4.service.RemoveCommandCounterService;
import ti4.service.combat.StartCombatService;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.UnitEmojis;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;
import ti4.service.unit.RemoveUnitService.RemovedUnit;
import ti4.spring.service.gameevent.GameEventDraft;

/*
 To activate FoW+ mode use /game weird_game_setup fow_plus:True

 * 0b tiles are hidden
 * Adjacent hyperlanes that don't connect to the viewing tile are hidden
 * Can only activate tiles you can see
   * Can activate any other tile with Blind Tile button including tiles without a tile
     -> Will send ships into the Void
 * Other players stats areas are visible only by seeing their HS - PNs don't count
 * To remove a token from the board, you need to see it
 * Prevents looking at explore/relic decks
*/
public final class FOWPlusService {
    private static final String FOWPLUS_TAG = "FoW+";
    private static final String VOID_TILEID = "-1";

    public static final String FOWPLUS_EXPLORE_DECK = "explores_fowplus";
    private static final String FOWPLUS_EXPLORE_WAVE = "fowplus_wave";
    private static final String FOWPLUS_EXPLORE_VORTEX = "fowplus_vortex";
    private static final String FOWPLUS_EXPLORE_CLARITY = "fowplus_clarity";
    private static final String FOWPLUS_EXPLORE_FRACTURE = "fowplus_fracture";
    private static final String FOWPLUS_EXPLORE_SPOOR = "fowplus_spoor";
    private static final String PREVIOUS_EXPLORE_DECK_KEY = "fowPlusPreviousExploreDeck";
    private static final String FOWPLUS_EXPLORE_SACRIFICE = "fowplus_sacrifice";

    public static final List<Pair<FOWOption, Boolean>> FORCED_FOWPLUS_OPTIONS = List.of(
            Pair.of(FOWOption.ALLOW_AGENDA_COMMS, false),
            Pair.of(FOWOption.HIDE_TOTAL_VOTES, true),
            Pair.of(FOWOption.HIDE_VOTE_ORDER, true),
            Pair.of(FOWOption.STATS_FROM_HS_ONLY, true),
            Pair.of(FOWOption.HIDE_STATS_VIA_FACTION_PN, true),
            Pair.of(FOWOption.HIDE_STATS_VIA_ALLIANCE, true),
            Pair.of(FOWOption.HIDE_STATS_VIA_SFTT, true),
            Pair.of(FOWOption.HIDE_STATS_VIA_MAHACT_CC, true),
            Pair.of(FOWOption.HIDE_EXPLORES, true),
            Pair.of(FOWOption.HIDE_MAP, true),
            Pair.of(FOWOption.HIDE_PLAYER_INFOS, true),
            Pair.of(FOWOption.BLIND_ACTIVATION, true));

    public static boolean isActive(Game game) {
        return game.getFowOption(FOWOption.FOW_PLUS);
    }

    public static boolean blindActivationActive(Game game) {
        return isActive(game) || game.getFowOption(FOWOption.BLIND_ACTIVATION);
    }

    public static final String FOWPLUS_PLAY_CHANGES = """
            - Can only activate tiles you can see (Blind Tile button to activate any other tile)
            - Activating a tile without a tile is valid and will send ships into The Void
            - Cannot remove tokens from tiles you cannot see
            - Explore deck set to `explores_fowplus`""";

    public static String playChanges(Game game) {
        return Texts.getBean().render(Msg.of("fow.plus.changes"), Lang.of(game), game);
    }

    public static void setActive(Game game, boolean active) {
        if (active) {
            enable(game);
            MessageHelper.sendMessageToChannel(
                    GMService.getGMChannel(game),
                    Texts.getBean()
                            .render(Msg.of("fow.plus.enabled").with("rules", playChanges(game)), Lang.of(game), game));
        } else {
            boolean deckRestored = disable(game);
            MessageHelper.sendMessageToChannel(
                    GMService.getGMChannel(game),
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.plus.ended")
                                            .with(
                                                    "result",
                                                    deckRestored
                                                            ? Texts.getBean()
                                                                    .render(
                                                                            Msg.of("fow.plus.restored")
                                                                                    .with(
                                                                                            "deck",
                                                                                            game
                                                                                                    .getExplorationDeckID()),
                                                                            Lang.of(game),
                                                                            game)
                                                            : Texts.getBean()
                                                                    .render(
                                                                            Msg.of("fow.plus.reset"),
                                                                            Lang.of(game),
                                                                            game)),
                                    Lang.of(game),
                                    game));
        }
    }

    public static void enable(Game game) {
        game.setFowOption(FOWOption.FOW_PLUS, true);
        for (var option : FORCED_FOWPLUS_OPTIONS) {
            game.setFowOption(option.getLeft(), option.getRight());
        }
        if (!FOWPLUS_EXPLORE_DECK.equals(game.getExplorationDeckID())) {
            game.setStoredValue(PREVIOUS_EXPLORE_DECK_KEY, game.getExplorationDeckID());
        }
        game.setExplorationDeckID(FOWPLUS_EXPLORE_DECK);
        game.addTag(FOWPLUS_TAG);
    }

    static boolean disable(Game game) {
        game.setFowOption(FOWOption.FOW_PLUS, false);
        game.removeTag(FOWPLUS_TAG);
        String previousDeck = game.getStoredValue(PREVIOUS_EXPLORE_DECK_KEY);
        if (!FOWPLUS_EXPLORE_DECK.equals(game.getExplorationDeckID()) || StringUtils.isBlank(previousDeck)) {
            return false;
        }
        game.setExplorationDeckID(previousDeck);
        game.removeStoredValue(PREVIOUS_EXPLORE_DECK_KEY);
        return true;
    }

    public static boolean canActivatePosition(String position, Player player, Game game, Set<String> visiblePositions) {
        if (!blindActivationActive(game) || game.isWarfareAction()) return true;
        if (visiblePositions != null) return visiblePositions.contains(position);
        return FoWHelper.getTilePositionsToShow(game, player).contains(position);
    }

    // Hide all 0b tiles from FoW map
    public static boolean hideFogTile(String tileID, String label, Game game) {
        return (isActive(game) || game.getFowOption(FOWOption.HIDE_MAP))
                && "0b".equals(tileID)
                && StringUtils.isEmpty(label);
    }

    public static boolean isVoid(Game game, String position) {
        return blindActivationActive(game) && game.getTileByPosition(position) == null;
    }

    public static Tile voidTile(String position) {
        return new Tile(VOID_TILEID, position);
    }

    @ButtonHandler(value = "blindTileSelection~MDL", save = false)
    public static void offerBlindActivation(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        TextInput position = TextInput.create(Constants.POSITION, TextInputStyle.SHORT)
                .setRequired(true)
                .build();

        Modal blindActivationModal = Modal.create("blindActivation_" + event.getMessageId(), "Activate a blind tile")
                .addComponents(Label.of("Position to activate", position))
                .build();

        event.replyModal(blindActivationModal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler("blindActivation_")
    public static void doBlindActivation(ModalInteractionEvent event, Player player, Game game) {
        String factionChecker = player.factionButtonChecker();
        String origMessageId = event.getModalId().replace("blindActivation_", "");
        String position = event.getValue(Constants.POSITION).getAsString().trim();

        if (!MapPositionMapper.isTilePositionValid(position)) {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), "Position " + position + " is invalid.");
            return;
        }

        String targetPosition = position;
        Tile tile = game.getTileByPosition(targetPosition);
        if (!blindActivationActive(game) && !ButtonHelper.canActivateTile(game, player, tile)) {
            MessageHelper.sendMessageToChannel(
                    event.getMessageChannel(),
                    Texts.getBean()
                            .render(
                                    Msg.of("fow.fOWPlus.cannotActivatePosition")
                                            .with("position", String.valueOf(position)),
                                    Lang.of(game),
                                    game));
            return;
        }
        if (tile == null) {
            tile = voidTile(targetPosition);
        }

        List<Button> chooseTileButtons = new ArrayList<>();
        chooseTileButtons.add(Buttons.green(
                factionChecker + "ringTile_" + targetPosition, tile.getRepresentationForButtons(game, player)));
        chooseTileButtons.add(Buttons.red(DifferentDestinationIds.FROM_RING_PICKER, "Get a Different Ring"));
        MessageHelper.sendMessageToChannelWithButtons(
                event.getMessageChannel(),
                Texts.getBean().render(Msg.of("fow.fOWPlus.chooseSystemWishActivate"), Lang.of(game), game),
                chooseTileButtons);

        event.getMessageChannel().deleteMessageById(origMessageId).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    public static void filterRingButtons(
            List<Button> ringButtons, Player player, Game game, @Nullable Set<String> visiblePositions) {
        if (visiblePositions == null) visiblePositions = FoWHelper.getTilePositionsToShow(game, player);
        Tile centerTile = game.getTileByPosition("000");
        if (!visiblePositions.contains("000")
                || centerTile != null
                        && centerTile.getTileModel() != null
                        && centerTile.getTileModel().isHyperlane()) {
            ringButtons.removeIf(b -> b.getCustomId().contains("ringTile_000"));
        }
        if (Collections.disjoint(
                visiblePositions,
                Arrays.asList("tl", "tr", "bl", "br", "frac1", "frac2", "frac3", "frac4", "frac5", "frac6", "frac7"))) {
            ringButtons.removeIf(b -> b.getCustomId().contains("ring_corners"));
        }
        for (Button button : new ArrayList<>(ringButtons)) {
            Optional<String> ringNumber = RingButtonIds.ringNumber(button.getCustomId());
            if (ringNumber.isPresent()) {
                String ring = ringNumber.get();
                int leftSize = ButtonHelper.getTileInARing(player, game, "ring_" + ring + "_left", visiblePositions)
                        .size();
                int rightSize = ButtonHelper.getTileInARing(player, game, "ring_" + ring + "_right", visiblePositions)
                        .size();
                int availableTiles = Math.max(0, leftSize - 2) + Math.max(0, rightSize - 2);
                if (availableTiles == 0) {
                    ringButtons.remove(button);
                }
            }
        }
    }

    public static void resolveVoidActivation(Player player, Game game) {
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                "## Your ships continued their journey into The Void " + MiscEmojis.GravityRift
                        + " never to be seen again...");

        Map<String, Map<UnitKey, List<Integer>>> unitsGoingToVoid = game.getTacticalActionDisplacement();
        float valueOfUnitsLost = 0.0f;
        StringBuilder unitEmojis = new StringBuilder();
        for (var unitHolder : unitsGoingToVoid.values()) {
            for (var unit : unitHolder.entrySet()) {
                int total = unit.getValue().stream().mapToInt(x -> x).sum();
                UnitModel model = player.getUnitFromUnitKey(unit.getKey());
                if (model != null) {
                    valueOfUnitsLost += model.getCost() * total;
                    unitEmojis.append(StringUtils.repeat("" + model.getUnitEmoji(), total));
                }
            }
        }

        String message = player.getRepresentationUnfoggedNoPing() + " lost " + valueOfUnitsLost + " resources ";
        message += unitEmojis + " to The Void round " + game.getRound() + " turn " + player.getInRoundTurnCount() + ".";
        GMService.logPlayerActivity(game, player, message, null, true);
        GameEventDraft.stageMovement(game, game.getActiveSystem(), unitsGoingToVoid);
        game.getTacticalActionDisplacement().clear();
    }

    // If the target position is void or hyperlane that does not connect to tile we are checking from
    public static boolean shouldTraverseAdjacency(Game game, String position, int dirFrom) {
        if (!isActive(game) && !game.getFowOption(FOWOption.HIDE_MAP)) return true;

        Tile targetTile = game.getTileByPosition(position);
        if (isVoid(game, position) || targetTile == null) {
            return false;
        }

        if (targetTile.getTileModel() != null && targetTile.getTileModel().isHyperlane()) {
            List<Boolean> lanesFromEntry = targetTile.getHyperlaneData(dirFrom, game);
            return lanesFromEntry != null && lanesFromEntry.contains(true);
        }

        return true;
    }

    // Can only remove CCs from tiles that can be seen
    public static boolean preventRemovingCCFromTile(Game game, Player player, Tile tile) {
        return blindActivationActive(game)
                && !FoWHelper.getTilePositionsToShow(game, player).contains(tile.getPosition());
    }

    // Hide explore and relic decks
    public static boolean deckInfoAvailable(Game game, @Nullable String viewerId, MessageChannel channel) {
        if (!isActive(game) && !game.getFowOption(FOWOption.HIDE_EXPLORES) || FoWHelper.isGameMaster(viewerId, game))
            return true;

        MessageHelper.sendMessageToChannel(
                channel, Texts.getBean().render(Msg.of("common.game.deckInfo"), Lang.of(game), game));
        return false;
    }

    // FOWPlus specific explores
    public static void resolveExplore(
            GenericInteractionCreateEvent event,
            String exploreCardId,
            Tile tile,
            String planetID,
            Player player,
            Game game) {
        if (!isActive(game)) return;

        switch (exploreCardId) {
            case FOWPLUS_EXPLORE_WAVE:
                List<Button> waveButtons = new ArrayList<>();
                for (String adjacentPos : FoWHelper.getAdjacentTiles(game, tile.getPosition(), player, false, false)) {
                    Tile adjacentTile = game.getTileByPosition(adjacentPos);
                    if (!adjacentTile.getTileModel().isHyperlane()
                            && !FoWHelper.otherPlayersHaveShipsInSystem(player, adjacentTile, game)) {
                        waveButtons.add(Buttons.green(
                                "fowplus_wave_" + adjacentPos + "_" + tile.getPosition(),
                                adjacentTile.getRepresentationForButtons(game, player)));
                    }
                }
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged()
                                + ", please choose a system to eject your non-infantry units.",
                        waveButtons);
                break;

            case FOWPLUS_EXPLORE_VORTEX:
                AddTokenCommand.addToken(event, tile, "vortex", game);
                FoWHelper.pingSystem(game, tile.getPosition(), "Space warps unnaturally.");
                int nonCarriedFF = ButtonHelper.fleetAndCapacity(player, game, tile, false)[4];
                if (nonCarriedFF > 0) {
                    RemoveUnitService.removeUnit(
                            event, tile, game, player, tile.getSpaceUnitHolder(), UnitType.Fighter, nonCarriedFF);
                    MessageHelper.sendMessageToChannel(
                            player.getCorrectChannel(),
                            player.getRepresentationUnfogged() + " You lost " + nonCarriedFF + " " + UnitEmojis.fighter
                                    + " Fighters to the Vortex.");
                }
                break;

            case FOWPLUS_EXPLORE_CLARITY:
                RemoveCommandCounterService.fromTile(event, player, tile);
                MessageHelper.sendMessageToChannelWithButton(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + ", use the button to gain one command token.",
                        Buttons.green(
                                player.factionButtonChecker() + "redistributeCCButtons_deleteThisMessage",
                                "Gain Command Token"));
                break;

            case FOWPLUS_EXPLORE_FRACTURE:
                MessageHelper.sendMessageToChannel(
                        player.getCorrectChannel(),
                        Texts.getBean()
                                .render(
                                        Msg.of("fow.fOWPlus.useMoveUnitsTileName")
                                                .with("tile", String.valueOf(tile.getPosition()))
                                                .with("tile2", String.valueOf(tile.getPosition())),
                                        Lang.of(game),
                                        game));
                break;

            case FOWPLUS_EXPLORE_SPOOR:
                List<Button> buttons = ButtonHelperActionCards.getPlagiarizeButtons(game, player);
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        !buttons.isEmpty()
                                ? "Please choose the technology you wish to gain."
                                : "No valid technologies to gain.",
                        buttons);
                break;

            case FOWPLUS_EXPLORE_SACRIFICE:
                MessageHelper.sendMessageToChannelWithButtons(
                        player.getCorrectChannel(),
                        player.getRepresentationUnfogged() + " Use buttons to resolve Founder's Sacrifice",
                        Arrays.asList(
                                Buttons.green(
                                        "winnuStructure_sd_" + planetID,
                                        "Place 1 space dock on " + Helper.getPlanetRepresentation(planetID, game),
                                        UnitEmojis.spacedock),
                                Buttons.gray(
                                        "fowplus_sacrifice_" + planetID,
                                        "Destroy ground forces on " + Helper.getPlanetRepresentation(planetID, game)),
                                Buttons.DONE_RED_DELETE_BUTTONS));
                break;
        }
    }

    @ButtonHandler("fowplus_sacrifice_")
    public static void resolveSacrificeExplore(
            ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String planetID = buttonID.replace("fowplus_sacrifice_", "");
        Tile tile = game.getTileFromPlanet(planetID);
        UnitHolder unitHolder = game.getUnitHolderFromPlanet(planetID);
        int mechs = unitHolder.getUnitCount(UnitType.Mech, player.getColor());
        int infs = unitHolder.getUnitCount(UnitType.Infantry, player.getColor());

        if (mechs > 0) RemoveUnitService.removeUnit(event, tile, game, player, unitHolder, UnitType.Mech, mechs);
        if (infs > 0) RemoveUnitService.removeUnit(event, tile, game, player, unitHolder, UnitType.Infantry, infs);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Texts.getBean()
                        .render(
                                Msg.of("fow.fOWPlus.destroyedAllGroundForces")
                                        .with(
                                                "stringUtils",
                                                String.valueOf(StringUtils.repeat(UnitEmojis.mech.toString(), mechs)))
                                        .with("planet", String.valueOf(Helper.getPlanetRepresentation(planetID, game))),
                                Lang.of(game),
                                game));
    }

    @ButtonHandler("fowplus_wave_")
    public static void resolveWaveExplore(ButtonInteractionEvent event, Player player, String buttonID, Game game) {
        String[] positions = buttonID.replace("fowplus_wave_", "").split("_");
        String targetPos = positions[0];
        String currentPos = positions[1];

        Tile currentTile = game.getTileByPosition(currentPos);
        Tile targetTile = game.getTileByPosition(targetPos);
        UnitHolder space = currentTile.getSpaceUnitHolder();
        int infs = space.getUnitCount(UnitType.Infantry, player.getColor());
        if (infs > 0) RemoveUnitService.removeUnit(event, currentTile, game, player, space, UnitType.Infantry, infs);

        String unitList = space.getPlayersUnitListOnHolder(player);
        List<RemovedUnit> removed =
                RemoveUnitService.removeUnits(event, currentTile, game, player.getColor(), unitList, false);
        AddUnitService.addUnits(event, targetTile, game, player.getColor(), unitList, removed);
        StartCombatService.combatCheck(game, event, targetTile);

        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentation()
                        + " Units ejected to " + targetPos + " due to Gravity Wave."
                        + (infs > 0
                                ? " " + infs + " " + StringUtils.repeat(UnitEmojis.infantry.toString(), infs)
                                        + " was left behind."
                                : ""));

        if (!currentTile.isGravityRift()) {
            AddTokenCommand.addToken(event, currentTile, "gravityrift", game);
        }

        FoWHelper.pingSystem(game, currentPos, "Gravity phenomenon detected.");
        event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
    }
}
