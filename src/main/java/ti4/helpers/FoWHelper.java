package ti4.helpers;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.Channel;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.GenericCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.callbacks.IDeferrableCallback;
import net.dv8tion.jda.api.interactions.callbacks.IReplyCallback;
import org.apache.commons.lang3.function.Consumers;
import org.jetbrains.annotations.NotNull;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.game.persistence.GameManager;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitType;
import ti4.helpers.adjacency.Adjacency;
import ti4.helpers.adjacency.AdjacencyPurpose;
import ti4.helpers.adjacency.GridRule;
import ti4.helpers.adjacency.WormholeRule;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.TileModel;
import ti4.model.WormholeModel.Wormhole;
import ti4.service.combat.StartCombatService;
import ti4.service.fow.FOWPlusService;
import ti4.service.fow.FogMemoryLabel;
import ti4.service.fow.TacticalFogService;
import ti4.service.game.GameNameService;
import ti4.service.option.FOWOptionService.FOWOption;
import ti4.service.unit.CheckUnitContainmentService;

public final class FoWHelper {
    public static boolean isFogQol01(Game game) {
        return game.isFowMode() && game.getFowOption(FOWOption.FOG_QOL_01);
    }

    public static boolean isPrivateGame(GenericInteractionCreateEvent event) {
        if (event == null) {
            return false;
        }
        return isPrivateGame(null, null, event.getChannel());
    }

    public static boolean isPrivateGame(GenericCommandInteractionEvent event) {
        return isPrivateGame(null, event);
    }

    public static boolean isPrivateGame(@Nullable Game game, GenericInteractionCreateEvent event) {
        return isPrivateGame(game, event, null);
    }

    public static boolean isPrivateGame(Game game) {
        return isPrivateGame(game, null, null);
    }

    public static boolean isPrivateGame(
            Game game, @Nullable GenericInteractionCreateEvent event, @Nullable Channel channel2) {
        Channel eventChannel = event == null ? null : event.getChannel();
        Channel channel = channel2 != null ? channel2 : eventChannel;
        if (channel == null) {
            return game.isFowMode();
        }
        if (channel instanceof ThreadChannel) {
            channel = ((ThreadChannel) channel).getParentChannel();
        }

        if (game == null) {
            String gameName = GameNameService.getGameNameFromChannel(channel);
            if (!GameManager.isValid(gameName)) {
                return false;
            }
            game = GameManager.getManagedGame(gameName).getGame();
        }
        if (game.isFowMode() && channel2 != null || event != null) {
            return channel.getName().endsWith(Constants.PRIVATE_CHANNEL);
        }
        return false;
    }

    /**
     * Shows who did something in a normal game, but hides it under fog. Returns the player's plain
     * (non-pinging) name when the game isn't fogged, or {@code fogPhrase} when it is — you pass the
     * placeholder to show instead: {@code "someone"}, {@code "another player"}, or {@code ""} to drop
     * the actor entirely. Replaces the hand-written
     * {@code game.isFowMode() ? "someone" : player.getRepresentationNoPing()} so the hide-the-actor
     * rule lives in one place.
     *
     * <p>Only use this where the visible (non-fog) text is the player's normal representation. It does
     * not fit sites that show something else when unfogged — a Discord username (e.g.
     * {@code ActionCardHelper.showAll}) or a bare faction emoji (the explore-discovery lines); handle
     * those directly.
     */
    public static String actorOrAnon(Game game, Player player, String fogPhrase) {
        return game.isFowMode() ? fogPhrase : player.getRepresentationNoPing();
    }

    /**
     * Like {@link #actorOrAnon}, but the visible (non-fog) form is the player's compact faction
     * emoji/color ({@code getFactionEmojiOrColor()}) instead of their full name. Under fog it returns
     * {@code fogPhrase} — usually a generic word, or the player's raw color for sites that
     * deliberately reveal color in fog. Replaces
     * {@code game.isFowMode() ? "<phrase>" : player.getFactionEmojiOrColor()}.
     */
    public static String factionEmojiOrAnon(Game game, Player player, String fogPhrase) {
        return game.isFowMode() ? fogPhrase : player.getFactionEmojiOrColor();
    }

    /**
     * Hides identity per-viewer — finer-grained than the game-wide fog flag. Under fog it returns what
     * {@code viewer} is actually allowed to see about {@code target}: the target's color, or
     * {@code "???"} if the viewer can't see the target's stats (this respects alliances and promissory
     * notes, via {@code target.getColorIfCanSeeStats(viewer)}). When not fogged it returns
     * {@code unfoggedRendering}, which you supply because it varies by site (full representation,
     * faction name, etc.).
     *
     * <p>Use this instead of a plain {@code isFowMode()} check when a message should reveal different
     * things to different players.
     */
    public static String identityOrColorIfCanSeeStats(
            Game game, Player target, Player viewer, String unfoggedRendering) {
        return game.isFowMode() ? target.getColorIfCanSeeStats(viewer) : unfoggedRendering;
    }

    /**
     * Picks where a public "X happened" announcement should go. In a normal game, if the player isn't
     * already acting in the shared Actions channel, returns that Actions channel so everyone sees it.
     * Under fog (or when they're already in the Actions channel) returns the channel the interaction
     * came from, keeping the message local. Send one message to whatever this returns.
     *
     * <p>If the public and local versions need different wording, use {@link #announcePublicOrLocal}
     * instead. Extracted from the repeated
     * {@code !game.isFowMode() && event.getChannel() != game.getActionsChannel()} shape in
     * {@code ExploreService}.
     */
    public static MessageChannel actionsChannelOrLocal(Game game, GenericInteractionCreateEvent event) {
        return shouldAnnouncePublicly(game, event) ? game.getActionsChannel() : event.getMessageChannel();
    }

    /**
     * The shared decision behind {@link #actionsChannelOrLocal} and {@link #announcePublicOrLocal}:
     * announce in the public Actions channel only in a non-fog game where the interaction didn't
     * already happen there. Always false under fog — the player pressed the button from their own
     * private channel, so the announcement stays with them.
     */
    private static boolean shouldAnnouncePublicly(Game game, GenericInteractionCreateEvent event) {
        return !game.isFowMode() && event.getChannel() != game.getActionsChannel();
    }

    /**
     * Sends an announcement to the right place with the right wording. In a non-fog game not already
     * in the Actions channel, posts {@code publicMessage} to the public Actions channel; otherwise
     * posts {@code localMessage} to the interaction's own channel.
     *
     * <p>Use this when the public and local versions read differently — e.g. the public one is
     * prefixed with the finder's faction emoji and the local one is a plain sentence. When both
     * messages are identical, use {@link #actionsChannelOrLocal} with a single send instead.
     */
    public static void announcePublicOrLocal(
            Game game, GenericInteractionCreateEvent event, String publicMessage, String localMessage) {
        if (shouldAnnouncePublicly(game, event)) {
            MessageHelper.sendMessageToChannel(game.getActionsChannel(), publicMessage);
        } else {
            MessageHelper.sendMessageToChannel(event.getMessageChannel(), localMessage);
        }
    }

    /**
     * Builds a "pick a player" button whose label and icon never reveal who the target is under fog.
     * Normal game: the target's faction short-name plus faction emoji. Fog game: the capitalized color
     * name (e.g. "Red", via {@link Player#getFactionNameOrColor()}) plus a neutral color-chip icon —
     * color only, never the faction. {@code style} sets the button color: "gray" (default), "green",
     * "red", or "blue".
     *
     * <p>This replaces several hand-rolled button blocks that had drifted apart (some showed a raw
     * lowercase color, some varied the non-fog label). The icon comes from
     * {@link Player#fogSafeEmoji()} — faction emoji when clear, color chip when fogged — matching the
     * Twilight's Fall action-card buttons.
     */
    public static Button fogSafeTargetButton(String buttonId, String style, Player target) {
        boolean fogged = target.getGame().isFowMode();
        String label = fogged
                ? target.getFactionNameOrColor()
                : target.getFactionModel().getShortName();
        if (target.getFaction().contains("franken")
                && !fogged
                && target.getDisplayName() != null
                && !target.getDisplayName().isEmpty()) {
            label = target.getDisplayName();
        }
        return styledButton(style, buttonId, label, target.fogSafeEmoji());
    }

    /**
     * Per-viewer version of {@link #fogSafeTargetButton(String, String, Player)}, for buttons that
     * must respect what one specific {@code viewer} is allowed to see (e.g. Psionic Hammer) rather
     * than just the game-wide fog flag. Under fog the label is
     * {@code target.getColorIfCanSeeStats(viewer)} — the target's color, or {@code "???"} if this
     * viewer isn't allowed to see them — with no icon, so it can't leak color to someone who shouldn't
     * see it. In a normal game it's the faction short-name plus faction emoji, as usual.
     */
    public static Button fogSafeTargetButton(String buttonId, String style, Player target, Player viewer) {
        boolean fogged = target.getGame().isFowMode();
        String label = fogged
                ? target.getColorIfCanSeeStats(viewer)
                : target.getFactionModel().getShortName();
        String emoji = fogged ? null : target.getFactionEmoji();
        return styledButton(style, buttonId, label, emoji);
    }

    /** Dispatch a {@link Buttons} factory by {@code style} ("gray" default, "green", "red", "blue"). */
    private static Button styledButton(String style, String buttonId, String label, String emoji) {
        if ("green".equals(style)) return Buttons.green(buttonId, label, emoji);
        if ("red".equals(style)) return Buttons.red(buttonId, label, emoji);
        if ("blue".equals(style)) return Buttons.blue(buttonId, label, emoji);
        return Buttons.gray(buttonId, label, emoji);
    }

    /**
     * Tells both the acting player and an affected player about something, with fog handled. Always
     * sends {@code message} to {@code primary}'s channel. Under fog — where each player is in their
     * own private channel — it also sends the same message to {@code affected}'s channel (unless
     * {@code affected} is {@code primary}) so they aren't left out. In a normal game that second send
     * is skipped, matching the original {@code send(primary…); if (fowMode && affected != primary)
     * send(affected…);} pattern.
     */
    public static void notifyPlayerAndAffectedInFog(Game game, Player primary, Player affected, String message) {
        notifyPlayerAndAffectedInFog(game, primary, message, affected, message);
    }

    /**
     * Same as {@link #notifyPlayerAndAffectedInFog(Game, Player, Player, String)}, but lets the
     * affected player get a different (usually anonymized) message than the acting player.
     */
    public static void notifyPlayerAndAffectedInFog(
            Game game, Player primary, String primaryMessage, Player affected, String affectedMessage) {
        MessageHelper.sendMessageToChannel(primary.getCorrectChannel(), primaryMessage);
        if (game.isFowMode() && affected != primary) {
            MessageHelper.sendMessageToChannel(affected.getCorrectChannel(), affectedMessage);
        }
    }

    public static void notifyAffectedInFog(Game game, @Nullable Player affected, String message) {
        if (game.isFowMode() && affected != null && affected.isRealPlayer() && !affected.isNeutral()) {
            String ping = affected.getPing();
            String pingedMessage = ping.isEmpty() ? message : ping + " " + message;
            MessageHelper.sendMessageToChannel(affected.getCorrectChannel(), pingedMessage);
        }
    }

    public static void sendButtonsToAffected(
            Game game, MessageChannel actorChannel, Player affected, String message, List<Button> buttons) {
        sendButtonsToAffected(game, actorChannel, affected, message, message, buttons);
    }

    public static void sendButtonsToAffected(
            Game game,
            MessageChannel actorChannel,
            Player affected,
            String message,
            String affectedFogMessage,
            List<Button> buttons) {
        if (!game.isFowMode()) {
            MessageHelper.sendMessageToChannelWithButtons(actorChannel, message, buttons);
            return;
        }
        MessageHelper.sendMessageToChannel(actorChannel, message);
        String ping = affected.getPing();
        String pingedMessage = ping.isEmpty() ? affectedFogMessage : ping + " " + affectedFogMessage;
        MessageHelper.sendMessageToChannelWithButtons(affected.getCorrectChannel(), pingedMessage, buttons);
    }

    /**
     * Announces a two-player interaction, with fog handled. Under fog, sends a private "you did X"
     * message to the {@code actor} and a private "X happened to you" message to the {@code affected}
     * player. In a normal game, sends a single third-person {@code publicMessage} to the actor's
     * channel. Replaces
     * {@code if (fowMode) { send(actor, …); send(affected, …); } else { send(actor, publicMsg); }}.
     *
     * <p><b>Only use this when the original non-fog message went to the main game channel.</b> The
     * non-fog send goes to {@code actor.getCorrectChannel()}, which outside fog is the main game
     * channel for every player. If the non-fog message instead went to the event channel, a thread or a
     * cards-info thread, keep explicit routing — this helper would move it.
     */
    public static void notifyActorAndAffectedElsePublic(
            Game game,
            Player actor,
            String actorFogMessage,
            Player affected,
            String affectedFogMessage,
            String publicMessage) {
        if (game.isFowMode()) {
            MessageHelper.sendMessageToChannel(actor.getCorrectChannel(), actorFogMessage);
            MessageHelper.sendMessageToChannel(affected.getCorrectChannel(), affectedFogMessage);
        } else {
            MessageHelper.sendMessageToChannel(actor.getCorrectChannel(), publicMessage);
        }
    }

    public static String factionOrColorForButtonId(Player player) {
        return player.getGame().isFowMode() ? player.getColor() : player.getFaction();
    }

    public static boolean canSeeStatsOfFaction(Game game, String faction, Player viewingPlayer) {
        return canSeeStatsOfFaction(game, faction, viewingPlayer, true);
    }

    public static boolean canSeeStatsOfFactionInCurrentFog(Game game, String faction, Player viewingPlayer) {
        return canSeeStatsOfFaction(game, faction, viewingPlayer, false);
    }

    private static boolean canSeeStatsOfFaction(
            Game game, String faction, Player viewingPlayer, boolean initializeFog) {
        for (Player player : game.getRealPlayers()) {
            if (faction.equalsIgnoreCase(player.getFaction())) {
                return canSeeStatsOfPlayer(game, player, viewingPlayer, initializeFog);
            }
        }
        return false;
    }

    public static boolean canSeeStatsOfPlayer(Game game, Player player, Player viewingPlayer) {
        return canSeeStatsOfPlayer(game, player, viewingPlayer, true);
    }

    public static boolean canSeeStatsOfPlayerInCurrentFog(Game game, Player player, Player viewingPlayer) {
        return canSeeStatsOfPlayer(game, player, viewingPlayer, false);
    }

    private static boolean canSeeStatsOfPlayer(Game game, Player player, Player viewingPlayer, boolean initializeFog) {
        if (game == null || !player.isRealPlayer() || !viewingPlayer.isRealPlayer()) {
            return false;
        }
        if (player == viewingPlayer) {
            return true;
        }
        if (viewingPlayer.getAllianceMembers().contains(player.getFaction())) {
            return true;
        }
        if (!FOWPlusService.isActive(game)
                && !game.getFowOption(FOWOption.STATS_FROM_HS_ONLY)
                && (hasPlayersPromInPlayArea(game, player, viewingPlayer)
                        || hasMahactCCInFleet(game, player, viewingPlayer))) {
            return true;
        }
        if (initializeFog) {
            initializeFog(game, viewingPlayer, false);
        }
        return hasHomeSystemInView(player, viewingPlayer);
    }

    /**
     * Check if the fog filter needs to be updated, then return the list of tiles
     * that the player can see
     */
    public static Set<String> fowFilter(Game game, Player player) {
        if (player != null) {
            updateFog(game, player);
            return visibleSystems(game, player);
        }
        return Collections.emptySet();
    }

    public static Set<String> visibleSystems(Game game, Player player) {
        Set<String> systems = new HashSet<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (!tileEntry.getValue().hasFog(player)) {
                systems.add(tileEntry.getKey());
            }
        }
        return systems;
    }

    private static void initializeFog(Game game, @NotNull Player player, boolean forceRecalculate) {
        if (player.isFogInitialized() && !forceRecalculate) {
            return;
        }

        player.setFogInitialized(true);
        TacticalFogService.refreshChart(game);

        // Get all tiles with the player in it
        Set<String> tilesWithPlayerUnitsPlanets = new HashSet<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (playerIsInSystem(game, tileEntry.getValue(), player, false)) {
                tilesWithPlayerUnitsPlanets.add(tileEntry.getKey());
            }
        }

        Set<String> tilePositionsToShow = new HashSet<>(tilesWithPlayerUnitsPlanets);
        for (String tilePos : tilesWithPlayerUnitsPlanets) {
            Set<String> adjacentTiles = getAdjacentTiles(game, tilePos, player, true);
            tilePositionsToShow.addAll(adjacentTiles);
        }

        addFowVisionTiles(game, player, tilePositionsToShow);

        String playerSweep = Mapper.getSweepID(player.getColor());
        for (Tile tile : game.getTileMap().values()) {
            if (tile.hasCC(playerSweep)) {
                tilePositionsToShow.add(tile.getPosition());
            }
            boolean tileHasFog = !tilePositionsToShow.contains(tile.getPosition());
            tile.setTileFog(player, tileHasFog);
        }

        updatePlayerFogTiles(game, player);
    }

    public static Set<String> getVisibleHyperlaneLanes(Game game, @NotNull Player player) {
        Set<String> lanes = new HashSet<>();
        for (Tile tile : new ArrayList<>(game.getTileMap().values())) {
            if (playerIsInSystem(game, tile, player, false)) {
                lanes.addAll(GridRule.hyperlaneLanesFrom(game, player, tile.getPosition()));
            }
        }
        return lanes;
    }

    public static Set<String> getTilePositionsToShow(Game game, @NotNull Player player) {
        // Get all tiles with the player in it
        Set<String> tilesWithPlayerUnitsPlanets = new HashSet<>();
        for (Map.Entry<String, Tile> tileEntry : new HashMap<>(game.getTileMap()).entrySet()) {
            if (playerIsInSystem(game, tileEntry.getValue(), player, false)) {
                tilesWithPlayerUnitsPlanets.add(tileEntry.getKey());
            }
        }

        Set<String> tilePositionsToShow = new HashSet<>(tilesWithPlayerUnitsPlanets);
        for (String tilePos : tilesWithPlayerUnitsPlanets) {
            Set<String> adjacentTiles = getAdjacentTiles(game, tilePos, player, true);
            tilePositionsToShow.addAll(adjacentTiles);
        }

        tilePositionsToShow.addAll(getDirectlyRevealedPositions(game, player));
        return tilePositionsToShow;
    }

    public static Set<String> getDirectlyRevealedPositions(Game game, @NotNull Player player) {
        Set<String> revealed = new HashSet<>();
        String playerSweep = Mapper.getSweepID(player.getColor());
        for (Tile tile : new ArrayList<>(game.getTileMap().values())) {
            if (tile.hasCC(playerSweep)) {
                revealed.add(tile.getPosition());
            }
        }
        addFowVisionTiles(game, player, revealed);
        return revealed;
    }

    /**
     * Fog-vision tokens/tiles reveal a system independent of unit presence. A tile is added to the
     * player's visible set if it is an intrinsic fog-vision tile (revealed to everyone) or carries a
     * fog-vision token whose recipient list ({@link Tile#getFowVisionGrant()}; empty = everyone) includes the
     * player. Only the tile's own position is added — this grants no adjacency or movement.
     */
    private static void addFowVisionTiles(Game game, @NotNull Player player, Set<String> tilePositionsToShow) {
        for (Tile tile : game.getTileMap().values()) {
            String pos = tile.getPosition();
            TileModel model = tile.getTileModel(); // null for unknown tile ids (see Tile.isValid)
            if (model != null && model.isFowVision()) {
                tilePositionsToShow.add(pos); // intrinsic vision tile: everyone sees it
                continue;
            }
            if (!tile.hasFowVisionToken()) continue; // token presence is the master gate
            Set<String> grant = tile.getFowVisionGrant();
            if (grant.isEmpty() || grant.contains(player.getColor())) {
                tilePositionsToShow.add(pos);
            }
        }
    }

    /**
     * Whether this tile has ever been revealed to the player, per their persisted fog memory.
     * <p>
     * Deliberately keys on position only. It does <b>not</b> compare the remembered tileID against the tile
     * currently at that position, because tiles get rewritten in place (FlipTileService turns 82a into 82b and
     * similar), which would turn a legitimately remembered system into a false negative. This matches the
     * existing precedent in {@link Tile#hasFog(Player)} for Light Fog mode.
     */
    public static boolean hasEverSeenTile(@NotNull Player player, String position) {
        return position != null && player.getFogTiles().containsKey(position);
    }

    /**
     * Positions the player can see right now, unioned with every position they have ever seen. Outside fog
     * everything is known, so this returns the whole map.
     */
    public static Set<String> getKnownTilePositions(Game game, @NotNull Player player) {
        if (!game.isFowMode()) {
            return new HashSet<>(game.getTileMap().keySet());
        }
        Set<String> known = new HashSet<>(getTilePositionsToShow(game, player));
        known.addAll(player.getFogTiles().keySet());
        return known;
    }

    /** Whether the player could know that the system at this position exists. */
    public static boolean knowsTile(Game game, @NotNull Player player, String position) {
        if (!game.isFowMode()) return true;
        return hasEverSeenTile(player, position)
                || getTilePositionsToShow(game, player).contains(position);
    }

    public static boolean isKnownAnomaly(Game game, @NotNull Player player, Tile tile, Set<String> visiblePositions) {
        if (!game.isFowMode() || visiblePositions.contains(tile.getPosition())) {
            return tile.isAnomaly(game, null);
        }
        String rememberedTileId = player.getFogTiles().get(tile.getPosition());
        return rememberedTileId != null && new Tile(rememberedTileId, tile.getPosition()).isAnomaly();
    }

    /**
     * Whether the player could know that this planet exists: either they can see (or have seen) the system it
     * sits in, or they can see the stats of whoever controls it, which discloses that player's planets.
     * <p>
     * Callers building a whole list should prefer the batched path in {@code PlanetTargetService}, which
     * computes the visible-position set once instead of once per planet.
     */
    public static boolean knowsPlanetExists(Game game, @NotNull Player player, String planetId) {
        if (!game.isFowMode()) return true;
        Tile tile = game.getTileFromPlanet(planetId);
        if (tile == null) return false;
        if (knowsTile(game, player, tile.getPosition())) return true;
        Player owner = game.getPlayerThatControlsPlanet(planetId, true);
        return owner != null && canSeeStatsOfPlayer(game, owner, player);
    }

    public static void updateFog(Game game, Player player) {
        if (player != null) initializeFog(game, player, true);
    }

    public static void ensureFogInitialized(Game game, @NotNull Player player) {
        initializeFog(game, player, false);
    }

    private static void updatePlayerFogTiles(Game game, Player player) {
        for (Tile tileToUpdate : game.getTileMap().values()) {
            if (!tileToUpdate.isValid()) {
                BotLogger.warning(
                        String.format("Tile %s is not valid in game %s", tileToUpdate.getTileID(), game.getName()));
                continue;
            }
            if (!tileToUpdate.hasFog(player)
                    || tileToUpdate.isSupernova() && game.getFowOption(FOWOption.BRIGHT_NOVAS)) {
                player.updateFogTile(tileToUpdate, FogMemoryLabel.roundSeen(game.getRound()));
            }
        }
    }

    public static boolean hasHomeSystemInView(@NotNull Player player, @NotNull Player viewingPlayer) {
        Tile tile = player.getHomeSystemTile();
        return tile != null && !tile.hasFog(viewingPlayer);
    }

    private static boolean hasPlayersPromInPlayArea(
            @NotNull Game game, @NotNull Player player, @NotNull Player viewingPlayer) {
        for (String prom_ : viewingPlayer.getPromissoryNotesInPlayArea()) {
            if (game.getPNOwner(prom_) != player) {
                continue;
            }
            if (!game.getFowOption(revealGateFor(Mapper.getPromissoryNote(prom_)))) {
                return true;
            }
        }
        return false;
    }

    private static FOWOption revealGateFor(PromissoryNoteModel pn) {
        // Faction-specific homebrew replacements (e.g. Black Spectrum's per-faction Alliance/SftT
        // cards) keep the alias of the card they replace here, so classify by that when present.
        String classificationAlias = pn.getHomebrewReplacesID().orElse(pn.getAlias());
        if (classificationAlias.endsWith("_an")) return FOWOption.HIDE_STATS_VIA_ALLIANCE;
        if (classificationAlias.endsWith("_sftt")) return FOWOption.HIDE_STATS_VIA_SFTT;
        return FOWOption.HIDE_STATS_VIA_FACTION_PN;
    }

    private static boolean hasMahactCCInFleet(
            @NotNull Game game, @NotNull Player player, @NotNull Player viewingPlayer) {
        if (game.getFowOption(FOWOption.HIDE_STATS_VIA_MAHACT_CC)) {
            return false;
        }
        return viewingPlayer.getMahactCC().contains(player.getColor());
    }

    /**
     * Return a list of tile positions that are adjacent to a source position.
     * Includes custom adjacent tiles defined on the map level, hyperlanes, and
     * wormholes
     */
    @Deprecated(forRemoval = true)
    public static Set<String> getAdjacentTiles(Game game, String position, Player player, boolean toShow) {
        return getAdjacentTiles(game, position, player, toShow, true);
    }

    @Deprecated(forRemoval = true)
    public static Set<String> getAdjacentTiles(
            Game game, String position, Player player, boolean toShow, boolean includeTile) {
        return getAdjacentTiles(game, position, player, toShow, includeTile, false);
    }

    @Deprecated(forRemoval = true)
    public static Set<String> getAdjacentTiles(
            Game game, String position, Player player, boolean toShow, boolean includeTile, boolean forDistance) {
        Adjacency adjacency =
                Adjacency.of(game, player).forPurpose(AdjacencyPurpose.fromLegacyFlags(toShow, forDistance));
        return includeTile ? adjacency.withSelf().from(position) : adjacency.from(position);
    }

    public static Set<Tile> getEmptyTiles(Game game) {
        Set<Tile> emptyTiles = new HashSet<>();
        Collection<Tile> tileList = game.getTileMap().values();
        List<String> frontierTileList = Mapper.getFrontierTileIds();
        for (Tile tile : tileList) {
            if (tile.getPlanetUnitHolders().isEmpty()
                    && (tile.getUnitHolders().size() == 2 || frontierTileList.contains(tile.getTileID()))) {
                emptyTiles.add(tile);
            }
        }
        return emptyTiles;
    }

    @Deprecated(forRemoval = true)
    public static Set<String> getAdjacentTilesAndNotThisTile(
            Game game, String position, Player player, boolean toShow) {
        return getAdjacentTiles(game, position, player, toShow, false);
    }

    /**
     * Return a list of tile positions that are adjacent to a source position either
     * directly or via hyperlanes
     * <p>
     * Does not traverse wormholes
     */
    public static Set<String> traverseAdjacencies(Game game, boolean naturalMapOnly, String position) {
        return GridRule.traverse(game, naturalMapOnly, position);
    }

    public static boolean isTileInExileRange(Game game, Tile tile, Player player) {
        return isTileInExileRange(game, tile, player, position -> true);
    }

    public static boolean isTileInExileRange(Game game, Tile tile, Player player, Predicate<String> seen) {
        if (player.hasUnit("crimson_destroyer")) {
            List<Tile> destroyers = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Destroyer);
            Adjacency adjacency = Adjacency.of(game, player).withSelf();
            Set<String> adjacent = seenTilesReaching(adjacency, tile.getPosition(), seen);
            for (Tile tile2 : destroyers) {
                if (adjacent.contains(tile2.getPosition())) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean isTileInUpgradedExileRange(Game game, Tile tile, Player player) {
        return isTileInUpgradedExileRange(game, tile, player, position -> true);
    }

    public static boolean isTileInUpgradedExileRange(Game game, Tile tile, Player player, Predicate<String> seen) {
        if (player.hasUnit("crimson_destroyer2")) {
            List<Tile> destroyers = ButtonHelper.getTilesOfPlayersSpecificUnits(game, player, UnitType.Destroyer);
            Adjacency adjacency = Adjacency.of(game, player).withSelf();
            for (String adjPos : seenTilesReaching(adjacency, tile.getPosition(), seen)) {
                Set<String> secondRing = seenTilesReaching(adjacency, adjPos, seen);
                for (Tile tile2 : destroyers) {
                    if (secondRing.contains(tile2.getPosition())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    // TODO: seen-filtering still links two seen tiles through an unseen hyperlane (FoW+ / HIDE_MAP already block it)
    private static Set<String> seenTilesReaching(Adjacency adjacency, String position, Predicate<String> seen) {
        Set<String> sources = adjacency.into(position);
        sources.removeIf(seen.negate());
        return sources;
    }

    public static boolean isTileAdjacentToAnAnomaly(Game game, String position, Player player) {
        return isTileAdjacentToAnAnomaly(game, position, player, adjacent -> true);
    }

    public static boolean isTileAdjacentToAnAnomaly(Game game, String position, Player player, Predicate<String> seen) {
        for (String adjPos : getAdjacentTilesAndNotThisTile(game, position, player, false)) {
            if (seen.test(adjPos) && game.getTileByPosition(adjPos).isAnomaly(game, player)) {
                return true;
            }
        }
        return false;
    }

    public static boolean doesTileHaveWHs(Game game, String position) {
        return !getTileWHs(game, position).isEmpty();
    }

    public static Set<Wormhole> getTileWHs(Game game, String position) {
        Set<Wormhole> wormholes = EnumSet.noneOf(Wormhole.class);
        wormholes.addAll(game.getTileByPosition(position).getWormholes(game));
        return wormholes;
    }

    public static boolean doesTileHaveAlphaOrBeta(Game game, String position) {
        Set<Wormhole> wormholes = getTileWHs(game, position);
        return wormholes.contains(Wormhole.ALPHA) || wormholes.contains(Wormhole.BETA);
    }

    public static boolean doesTileHaveBeta(Game game, String position) {
        return getTileWHs(game, position).contains(Wormhole.BETA);
    }

    public static boolean doesTileHaveAlpha(Game game, String position) {
        return getTileWHs(game, position).contains(Wormhole.ALPHA);
    }

    /**
     * Check the map for other tiles that have wormholes connecting to the source
     * system.
     * <p>
     * Also takes into account player abilities and agendas
     */
    static Set<String> getWormholeAdjacencies(Game game, String position, Player player) {
        return WormholeRule.connectionsFrom(game, player, position);
    }

    /**
     * Return the list of players that are adjacent to a particular position
     * <p>
     * WARNING: This function returns information that certain players may not be
     * privy to
     */
    public static List<Player> getAdjacentPlayers(Game game, String position, boolean includeSweep) {
        return getAdjacentPlayers(game, position, includeSweep, AdjacencyPurpose.EFFECTS);
    }

    public static List<Player> getAdjacentPlayers(
            Game game, String position, boolean includeSweep, AdjacencyPurpose purpose) {
        List<Player> players = new ArrayList<>();
        if (FOWPlusService.isVoid(game, position)) return players;

        Tile startingTile = game.getTileByPosition(position);

        for (Player player_ : game.getRealPlayers()) {
            Set<String> tiles =
                    Adjacency.of(game, player_).forPurpose(purpose).withSelf().into(position);

            if (includeSweep && startingTile.hasCC(Mapper.getSweepID(player_.getColor()))) {
                players.add(player_);
                continue;
            }

            for (String position_ : tiles) {
                Tile tile = game.getTileByPosition(position_);
                if (tile != null) {
                    if (playerIsInSystem(game, tile, player_, true)) {
                        players.add(player_);
                        break;
                    }
                }
            }
        }

        return players;
    }

    /** Check if the specified player should have vision on the system */
    public static boolean playerIsInSystem(Game game, Tile tile, Player player, boolean forNeighbors) {
        if (tile == null) return false;

        Set<String> unitHolderNames = tile.getUnitHolders().keySet();
        List<String> playerPlanets = player.getPlanetsAllianceMode();
        if (forNeighbors) {
            playerPlanets = player.getPlanets();
        }
        if (playerPlanets.stream().anyMatch(unitHolderNames::contains)) {
            return true;
        } else if (player.hasIIHQ() && tile.isMecatol(game)) {
            return true;
        } else if ("s11".equals(tile.getTileID()) && canSeeStatsOfFaction(game, "cabal", player)) {
            return true;
        } else if ("s12".equals(tile.getTileID()) && canSeeStatsOfFaction(game, "nekro", player)) {
            return true;
        } else if ("s13".equals(tile.getTileID()) && canSeeStatsOfFaction(game, "yssaril", player)) {
            return true;
        }

        if (game.isAllianceMode() && !forNeighbors) {
            boolean allianceHasUnits = game.getRealPlayers().stream()
                    .filter(alliancePlayer -> alliancePlayer != player)
                    .filter(alliancePlayer -> player.getAllianceMembers().contains(alliancePlayer.getFaction()))
                    .anyMatch(alliancePlayer -> playerHasUnitsInSystem(alliancePlayer, tile));

            if (allianceHasUnits) {
                return true;
            }
        }
        return playerHasUnitsInSystem(player, tile);
    }

    /** Check if the player has units in the system */
    public static boolean playerHasUnitsInSystem(Player player, Tile tile) {
        return tile != null && tile.containsPlayersUnits(player);
    }

    public static boolean playerHasPlanetsInSystem(Player player, Tile tile) {
        if (tile == null || player == null) return false;

        for (UnitHolder uH : tile.getPlanetUnitHolders()) {
            if (player.getPlanetsAllianceMode().contains(uH.getName())) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasShipsInSystem(Player player, Tile tile) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        UnitHolder unitHolder = tile.getUnitHolders().get(Constants.SPACE);
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

        for (UnitKey unitKey : units.keySet()) {
            if (unitKey != null && unitKey.colorID().equals(colorID)) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasActualShipsInSystem(Player player, Tile tile) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        UnitHolder unitHolder = tile.getUnitHolders().get(Constants.SPACE);
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

        for (UnitKey unitKey : units.keySet()) {
            if (unitKey != null
                    && unitKey.colorID().equals(colorID)
                    && player.getUnitFromAsyncID(unitKey.asyncID()) != null
                    && player.getUnitFromAsyncID(unitKey.asyncID()).getIsShip()) {
                return true;
            }
        }
        return false;
    }

    public static boolean otherPlayersHaveShipsInSystem(Player player, Tile tile, Game game) {
        for (Player p2 : game.getRealPlayersNDummies()) {
            if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) {
                continue;
            }
            if (playerHasActualShipsInSystem(p2, tile)) {
                return true;
            }
        }
        return false;
    }

    public static boolean otherPlayersHaveMovementBlockersInSystem(Player player, Tile tile, Game game) {
        if (player.hasTech("dsrhody")) {
            return false;
        }
        for (Player p2 : game.getRealPlayersNDummies()) {
            if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) {
                continue;
            }
            if (p2.hasTech("ah") && ButtonHelperAgents.doesTileHaveAStructureInIt(p2, tile)) {
                return true;
            }
            if ((p2.hasAbility("decree") || p2.hasTech("tf-radiantsigils")) && tile.isAnomaly(game, p2)) {
                List<Tile> tiles = new ArrayList<>();
                tiles.addAll(CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p2, UnitType.Infantry));
                tiles.addAll(CheckUnitContainmentService.getTilesContainingPlayersUnits(game, p2, UnitType.Mech));
                if (tiles.contains(tile)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean otherPlayersHaveUnitsInSystem(Player player, Tile tile, Game game) {
        for (Player p2 : game.getRealPlayersNDummies()) {
            if (p2 == player || player.getAllianceMembers().contains(p2.getFaction())) {
                continue;
            }
            if (playerHasUnitsInSystem(p2, tile)) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasFightersInSystem(Player player, Tile tile) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        UnitHolder unitHolder = tile.getUnitHolders().get(Constants.SPACE);
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

        for (UnitKey unitKey : units.keySet()) {
            if (unitKey != null && unitKey.colorID().equals(colorID) && unitKey.unitType() == UnitType.Fighter) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasFightersInAdjacentSystems(Player player, Tile tile, Game game) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        for (String pos : Adjacency.of(game, player).into(tile.getPosition())) {
            Tile tile2 = game.getTileByPosition(pos);
            UnitHolder unitHolder = tile2.getUnitHolders().get(Constants.SPACE);
            if (unitHolder.getUnitCount(UnitType.Fighter, player.getColor()) > 0) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasShipsInAdjacentSystems(Player player, Tile tile, Game game) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        for (String pos : getAdjacentTilesAndNotThisTile(game, tile.getPosition(), player, false)) {
            Tile tile2 = game.getTileByPosition(pos);
            if (playerHasActualShipsInSystem(player, tile2)) {
                return true;
            }
        }
        return false;
    }

    public static boolean playerHasUnitsOnPlanet(Player player, Tile tile, String planet) {
        return playerHasUnitsOnPlanet(player, tile.getUnitHolders().get(planet));
    }

    public static boolean playerHasUnitsOnPlanet(Player player, UnitHolder unitHolder) {
        String colorID = Mapper.getColorID(player.getColor());
        if (colorID == null) return false;

        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

        for (UnitKey unitKey : units.keySet()) {
            if (unitKey != null && unitKey.colorID().equals(colorID)) {
                return true;
            }
        }
        return false;
    }

    public static boolean otherPlayersHaveUnitsOnPlanet(Player player, UnitHolder unitHolder) {

        for (Player p2 : player.getGame().getRealPlayersExcludingThis(player)) {
            String colorID = Mapper.getColorID(p2.getColor());
            if (colorID == null) return false;

            Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

            for (UnitKey unitKey : units.keySet()) {
                if (unitKey != null && unitKey.colorID().equals(colorID)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static boolean playerHasInfantryOnPlanet(Player player, Tile tile, String planet) {
        String colorID = Mapper.getColorID(player.getColor());
        if (tile == null || colorID == null) return false;

        UnitHolder unitHolder = tile.getUnitHolders().get(planet);
        Map<UnitKey, Integer> units = new HashMap<>(unitHolder.getUnits());

        for (UnitKey unitKey : units.keySet()) {
            if (unitKey != null && unitKey.colorID().equals(colorID) && unitKey.unitType() == UnitType.Infantry) {
                return true;
            }
        }
        return false;
    }

    /** Ping the players adjacent to a given system */
    public static void pingSystem(Game game, String position, String message) {
        pingSystem(game, position, message, true);
    }

    public static void pingSystem(Game game, String position, String message, boolean viewSystemButton) {
        if (!game.isFowMode()) {
            return;
        }
        Tile tile = game.getTileByPosition(position);
        if (tile == null) {
            return;
        }
        // get players adjacent
        for (Player player_ : game.getRealPlayers()) {

            if (isNamedInPing(player_, message)) {
                continue; // skip pinging players if their color is mentioned in the message
            }
            if (getTilePositionsToShow(game, player_).contains(position)) {
                String playerMessage = player_.getRepresentationUnfogged() + " - System "
                        + tile.getRepresentationForButtons() + " has been pinged:\n>>> " + message;
                List<Button> refreshButton = viewSystemButton
                        ? StartCombatService.getGeneralCombatButtons(game, position, player_, player_, "justPicture")
                        : new ArrayList<>();
                MessageHelper.sendMessageToChannelWithButtons(
                        player_.getPrivateChannel(), playerMessage, refreshButton);
            }
        }
    }

    public static boolean isNamedInPing(Player player, String message) {
        return mentionsColorAsWholeWord(message, player.getColor());
    }

    private static boolean mentionsColorAsWholeWord(String text, String color) {
        return Pattern.compile("(?<![a-z])" + Pattern.quote(color) + "(?![a-z])", Pattern.CASE_INSENSITIVE)
                .matcher(text)
                .find();
    }

    public static void pingAllPlayersWithFullStats(
            Game game, GenericInteractionCreateEvent event, Player playerWithChange, String message) {
        if (!game.isFowMode()) {
            return;
        }
        var playersToPing = game.getRealPlayers().stream()
                .filter(viewer -> initializeAndCheckStatVisibility(game, playerWithChange, viewer))
                .collect(Collectors.toSet());

        String playerMessage = playerWithChange.getRepresentation() + " stats changed: " + message;
        for (Player player_ : playersToPing) {
            MessageHelper.sendPrivateMessageToPlayer(player_, game, playerMessage);
        }
    }

    public static void pingAllPlayersWithFullStats(
            Game game, GenericInteractionCreateEvent event, Player playerWithChange, Msg message) {
        if (!game.isFowMode()) {
            return;
        }
        var playersToPing = game.getRealPlayers().stream()
                .filter(viewer -> initializeAndCheckStatVisibility(game, playerWithChange, viewer))
                .collect(Collectors.toSet());
        for (Player viewer : playersToPing) {
            MessageHelper.sendPrivateMessageToPlayer(viewer, game, message);
        }
    }

    public static void pingPlayersDifferentMessages(
            Game game,
            GenericInteractionCreateEvent event,
            Player playerWithChange,
            String messageForFullInfo,
            String messageForAll) {
        if (!game.isFowMode()) {
            return;
        }
        Set<Player> playersWithVisiblity = game.getRealPlayers().stream()
                .filter(viewer -> initializeAndCheckStatVisibility(game, playerWithChange, viewer))
                .collect(Collectors.toSet());
        Set<Player> playersWithoutVisiblity = game.getRealPlayers().stream()
                .filter(player -> !playersWithVisiblity.contains(player) && player != playerWithChange)
                .collect(Collectors.toSet());

        for (Player player_ : playersWithVisiblity) {
            MessageHelper.sendPrivateMessageToPlayer(player_, game, messageForFullInfo);
        }
        for (Player player_ : playersWithoutVisiblity) {
            MessageHelper.sendPrivateMessageToPlayer(player_, game, messageForAll);
        }
    }

    public static void pingPlayersTransaction(
            Game game,
            GenericInteractionCreateEvent event,
            Player sendingPlayer,
            Player receivingPlayer,
            String transactedObject,
            String noVisibilityMessage // for stuff like SFTT
            ) {
        pingPlayersTransaction(
                game, sendingPlayer, receivingPlayer, lang -> transactedObject, lang -> noVisibilityMessage);
    }

    public static void pingPlayersTransaction(
            Game game, Player sendingPlayer, Player receivingPlayer, Msg transactedObject) {
        pingPlayersTransaction(game, sendingPlayer, receivingPlayer, transactedObject, null);
    }

    public static void pingPlayersTransaction(
            Game game,
            Player sendingPlayer,
            Player receivingPlayer,
            Msg transactedObject,
            @Nullable Msg noVisibilityMessage) {
        pingPlayersTransaction(
                game,
                sendingPlayer,
                receivingPlayer,
                lang -> Texts.getBean().render(transactedObject, lang, game),
                lang -> noVisibilityMessage == null ? null : Texts.getBean().render(noVisibilityMessage, lang, game));
    }

    private static void pingPlayersTransaction(
            Game game,
            Player sendingPlayer,
            Player receivingPlayer,
            Function<SupportedLanguage, String> transactedObject,
            Function<SupportedLanguage, String> noVisibilityMessage) {
        if (!game.isFowMode()) {
            return;
        }
        // iterate through the player list. this may result in some extra pings, we'll
        // sort that out later
        for (Player player_ : game.getRealPlayers()) {
            if ("null".equals(player_.getColor())) continue;
            if (player_ == sendingPlayer || player_ == receivingPlayer) continue;

            // let's figure out what they can see!
            initializeFog(game, player_, false);
            boolean senderVisible = canSeeStatsOfPlayer(game, sendingPlayer, player_);
            boolean receiverVisible = canSeeStatsOfPlayer(game, receivingPlayer, player_);

            SupportedLanguage lang = Lang.of(player_);
            String message = Texts.getBean()
                    .render(
                            Msg.of("transaction.fow.sent")
                                    .with(
                                            "sender",
                                            transactionSide(
                                                    sendingPlayer, senderVisible, Arg.FOG_SOMEONE_CAPITAL, lang, game))
                                    .with("object", Arg.raw(transactedObject.apply(lang)))
                                    .with(
                                            "receiver",
                                            transactionSide(
                                                    receivingPlayer, receiverVisible, Arg.FOG_SOMEONE, lang, game)),
                            lang,
                            game);
            if (!senderVisible && !receiverVisible) {
                message = noVisibilityMessage.apply(lang);
            }
            MessageHelper.sendPrivateMessageToPlayer(player_, game, message);
        }
    }

    private static Arg.Value transactionSide(
            Player player, boolean visible, String fogKey, SupportedLanguage lang, Game game) {
        return Arg.raw(visible ? player.getRepresentation() : Texts.getBean().render(Msg.of(fogKey), lang, game));
    }

    private static boolean initializeAndCheckStatVisibility(Game game, Player player, Player viewer) {
        if (viewer == player) return false;
        if ("null".equals(viewer.getColor())) return false;
        initializeFog(game, viewer, false);
        return canSeeStatsOfPlayer(game, player, viewer);
    }

    public static boolean refusesNonGmInFog(Game game, GenericInteractionCreateEvent event) {
        if (!game.isFowMode() || isGameMaster(event.getUser().getId(), game)) {
            return false;
        }
        String message = "Only the GM can use this in Fog of War.";
        if (event instanceof IReplyCallback reply && !reply.isAcknowledged()) {
            reply.reply(message).setEphemeral(true).queue(Consumers.nop(), BotLogger::catchRestError);
        } else if (event instanceof IDeferrableCallback deferred) {
            deferred.getHook()
                    .setEphemeral(true)
                    .sendMessage(message)
                    .queue(Consumers.nop(), BotLogger::catchRestError);
        }
        return true;
    }

    public static boolean isGameMaster(String userId, Game game) {
        return game.getPlayersWithGMRole().stream()
                .anyMatch(player -> player.getUserID().equals(userId));
    }

    public static boolean canSeeWholeMap(Game game, GenericInteractionCreateEvent event) {
        if (!game.isFowMode() || game.isHasEnded()) {
            return true;
        }
        return isGameMasterInGmRoom(game, event);
    }

    public static boolean isGameMasterInGmRoom(Game game, GenericInteractionCreateEvent event) {
        return isGameMaster(event.getUser().getId(), game) && isGmRoom(game, event.getChannel());
    }

    public static boolean isGmRoom(Game game, @Nullable Channel channel) {
        if (channel instanceof ThreadChannel thread) {
            channel = thread.getParentChannel();
        }
        return channel != null && channel.getName().equalsIgnoreCase(game.getName() + "-gm-room");
    }
}
