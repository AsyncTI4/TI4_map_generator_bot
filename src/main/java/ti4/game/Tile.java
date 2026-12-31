package ti4.game;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.awt.Point;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javax.annotation.Nullable;
import lombok.Getter;
import lombok.Setter;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.natau.NatauAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesAbilityHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.helpers.AliasHandler;
import ti4.helpers.ButtonHelper;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.Constants;
import ti4.helpers.FoWHelper;
import ti4.helpers.Units.UnitKey;
import ti4.helpers.Units.UnitState;
import ti4.helpers.Units.UnitType;
import ti4.i18n.Arg;
import ti4.i18n.FracturePositions;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.model.MapPositionMapper;
import ti4.model.Mapper;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.model.TileModel.TileBack;
import ti4.model.TokenModel;
import ti4.model.UnitModel;
import ti4.model.WormholeModel;
import ti4.service.emoji.TI4Emoji;
import ti4.service.fow.TacticalFogService;
import ti4.service.map.CustomHyperlaneService;

public class Tile {
    @Getter
    private final String tileID;

    @Setter
    private String position;

    @Getter
    private final Map<String, UnitHolder> unitHolders = new LinkedHashMap<>();

    @JsonIgnore
    private final HashMap<String, Boolean> fog = new LinkedHashMap<>();

    @JsonIgnore
    private final HashMap<String, String> fogLabel = new LinkedHashMap<>();

    public Tile(String tileID, String position) {
        this(tileID, position, (Map<String, UnitHolder>) null);
    }

    @JsonCreator
    public Tile(
            @JsonProperty("tileID") String tileID,
            @JsonProperty("position") String position,
            @JsonProperty("unitHolders") Map<String, UnitHolder> unitHolders) {
        this.tileID = tileID;
        this.position = position != null ? position.toLowerCase() : null;
        initPlanetsAndSpace(tileID);
        mergeUnitHolders(unitHolders);
    }

    public Tile(String tileID, String position, Player player, Boolean fog_, String fogLabel_) {
        this.tileID = tileID;
        this.position = position != null ? position.toLowerCase() : null;
        if (player != null) {
            fog.put(player.getUserID(), fog_);
            fogLabel.put(player.getUserID(), fogLabel_);
        }
        initPlanetsAndSpace(tileID);
    }

    public Tile(String tileID, String position, UnitHolder space) {
        this.tileID = tileID;
        this.position = position != null ? position.toLowerCase() : null;
        initPlanetsAndSpace(tileID);

        UnitHolder tileSpace = getSpaceUnitHolder();

        // Copy stuff from space that can be copied
        for (UnitKey unit : space.getUnitKeys())
            tileSpace.addUnitsWithStates(unit, space.getUnitsByState().get(unit));
        space.getCcList().forEach(tileSpace::addCC);
        space.getControlList().forEach(tileSpace::addControl);
        space.getTokenList().forEach(tileSpace::addToken);
        if (space instanceof Space oldSpace) {
            getSpaceUnitHolder().setFowVisionGrant(oldSpace.getFowVisionGrant());
        }
    }

    private void initPlanetsAndSpace(String tileID) {
        Space space = new Space(Constants.SPACE, Constants.SPACE_CENTER_POSITION);
        unitHolders.put(Constants.SPACE, space);
        Map<String, Point> tilePlanetPositions = MapPositionMapper.getTilePlanetPositions(tileID);

        if (tilePlanetPositions != null)
            tilePlanetPositions.forEach(
                    (planetName, position) -> unitHolders.put(planetName, new Planet(planetName, position)));
    }

    private void mergeUnitHolders(@Nullable Map<String, UnitHolder> unitHolders) {
        if (unitHolders == null) return;

        for (Map.Entry<String, UnitHolder> entry : unitHolders.entrySet()) {
            UnitHolder incomingHolder = entry.getValue();
            if (incomingHolder == null) continue;

            String holderName = StringUtils.defaultIfBlank(entry.getKey(), incomingHolder.getName());
            UnitHolder existingHolder = this.unitHolders.get(holderName);
            if (existingHolder != null) {
                existingHolder.inheritEverythingFrom(incomingHolder);
            } else {
                this.unitHolders.put(holderName, incomingHolder);
            }
        }
    }

    public static Predicate<Tile> tileMayHaveThundersEdge() {
        return tile -> {
            if (tile.getTileModel().isHyperlane()) return false;
            if (!tile.getPlanetUnitHolders().isEmpty()) return false;
            if (tile.isSupernova()) return false;
            if (tile.isFracture()) return false;
            return !tile.getTileModel().hasWormhole();
        };
    }

    public void inheritFogData(Tile t) {
        fog.putAll(t.getFog());
        fogLabel.putAll(t.getFogLabel());
    }

    public static Predicate<Tile> tileHasPlayersInfAndCC(Player player) {
        Predicate<UnitKey> isInf = unit -> unit.unitType() == UnitType.Infantry;
        return tile -> tile.containsPlayersUnitsWithKeyCondition(player, isInf)
                && CommandCounterHelper.hasCC(null, player.getColor(), tile);
    }

    public boolean isSpaceHolderValid(String spaceHolder) {
        return unitHolders.get(spaceHolder) != null;
    }

    public static Predicate<Tile> tileHasNoPlayerShips(Game game) {
        return tile -> {
            for (Player p : game.getRealPlayers()) {
                if (FoWHelper.playerHasActualShipsInSystem(p, tile)) {
                    return false;
                }
            }
            return true;
        };
    }

    public void addUnit(String spaceHolder, UnitKey unitID, Integer count) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null) {
            unitHolder.addUnit(unitID, count);
        }
    }

    public void addUnitDamage(String spaceHolder, UnitKey unitID, @Nullable Integer count) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder == null || count == null) {
            return;
        }
        unitHolder.addDamagedUnit(unitID, count);
    }

    public void addGalvanize(String spaceHolder, UnitKey unitID, @Nullable Integer count) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder == null || count == null) {
            return;
        }
        unitHolder.addGalvanizedUnit(unitID, count);
    }

    public void addCC(String ccID) {
        UnitHolder unitHolder = unitHolders.get(Constants.SPACE);
        if (unitHolder != null) {
            unitHolder.addCC(ccID);
        }
    }

    public boolean hasPlayerCC(Player player) {
        String color = player.getColor();
        String ccID = Mapper.getCCID(color);
        return hasCC(ccID);
    }

    public boolean hasCC(String ccID) {
        UnitHolder unitHolder = unitHolders.get(Constants.SPACE);
        if (unitHolder != null) {
            return unitHolder.hasCC(ccID);
        }
        return false;
    }

    public void addControl(String ccID, String spaceHolder) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null) {
            unitHolder.addControl(ccID);
        }
    }

    public void addToken(String tokenID, String spaceHolder) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null) {
            unitHolder.addToken(tokenID);
        }
    }

    /** Read-only view of the fog-vision recipients (held on the space holder); empty means everyone. */
    @JsonIgnore
    public Set<String> getFowVisionGrant() {
        Space space = getSpaceUnitHolder();
        return space == null ? Collections.emptySet() : space.getFowVisionGrant();
    }

    /** Replaces the fog-vision recipients; null or empty means everyone. */
    public void setFowVisionGrant(@Nullable Collection<String> colors) {
        Space space = getSpaceUnitHolder();
        if (space != null) space.setFowVisionGrant(colors);
    }

    public boolean removeToken(String tokenID, String spaceHolder) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null) {
            boolean removed = unitHolder.removeToken(tokenID);
            if (removed && Mapper.isFowVisionToken(tokenID) && !hasFowVisionToken()) {
                setFowVisionGrant(null); // a later token placed here starts fresh as "everyone"
            }
            return removed;
        }
        return false;
    }

    public void removeCC(String ccID) {
        UnitHolder unitHolder = unitHolders.get(Constants.SPACE);
        if (unitHolder != null) {
            unitHolder.removeCC(ccID);
        }
    }

    public static Predicate<Tile> tileHasBreach() {
        return tile -> tile.hasAnyToken("token_breachActive.png", "token_breachInactive.png");
    }

    public void removeAllCC() {
        UnitHolder unitHolder = unitHolders.get(Constants.SPACE);
        if (unitHolder != null) {
            unitHolder.removeAllCC();
        }
    }

    public List<Integer> removeUnit(String spaceHolder, UnitKey unitID, Integer count) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null) {
            return unitHolder.removeUnit(unitID, count);
        }
        return UnitState.emptyList();
    }

    public void removeUnitDamage(String spaceHolder, UnitKey unitID, @Nullable Integer count) {
        UnitHolder unitHolder = unitHolders.get(spaceHolder);
        if (unitHolder != null && count != null) {
            unitHolder.removeDamagedUnit(unitID, count);
        }
    }

    public void removeAllUnits(String color) {
        for (UnitHolder unitHolder : unitHolders.values()) {
            unitHolder.removeAllUnits(color);
        }
    }

    public void removeAllUnitDamage(String color) {
        for (UnitHolder unitHolder : unitHolders.values()) {
            unitHolder.removeAllUnitDamage(color);
        }
    }

    public void addUnit(String spaceHolder, UnitKey unitID, String count) {
        try {
            int unitCount = Integer.parseInt(count);
            addUnit(spaceHolder, unitID, unitCount);
        } catch (Exception e) {
            BotLogger.error("Could not parse unit count", e);
        }
    }

    @JsonIgnore
    public List<Boolean> getHyperlaneData(Integer sourceDirection, Game game) {
        String property = Mapper.getHyperlaneData(tileID);
        if (property == null) {
            property = CustomHyperlaneService.getHyperlaneDataForTile(this, game);
        }

        if (property == null) {
            return null;
        }

        List<String> directions = Arrays.stream(property.split(";")).toList();
        List<List<Boolean>> fullHyperlaneData = new ArrayList<>();
        for (String dir : directions) {
            List<String> info = Arrays.stream(dir.split(",")).toList();
            List<Boolean> connections = new ArrayList<>();
            for (String value : info) connections.add("1".equals(value));
            fullHyperlaneData.add(connections);
        }

        if (fullHyperlaneData.isEmpty()) {
            return null;
        } else if (sourceDirection < 0 || sourceDirection > 5) {
            return Collections.emptyList();
        }
        return fullHyperlaneData.get(sourceDirection);
    }

    public String getPosition() {
        return position != null ? position.toLowerCase() : null;
    }

    public void swapFogData(Player player1, Player player2) {
        if (player1 == null || player2 == null) return;

        Boolean fog1 = fog.remove(player1.getUserID());
        if (fog1 != null) fog.put(player2.getUserID(), fog1);

        String label1 = fogLabel.remove(player1.getUserID());
        if (label1 != null) fogLabel.put(player2.getUserID(), label1);

        Boolean fog2 = fog.remove(player2.getUserID());
        if (fog2 != null) fog.put(player1.getUserID(), fog2);

        String label2 = fogLabel.remove(player2.getUserID());
        if (label2 != null) fogLabel.put(player1.getUserID(), label2);
    }

    private Map<String, Boolean> getFog() {
        return new HashMap<>(fog);
    }

    private Map<String, String> getFogLabel() {
        return new HashMap<>(fogLabel);
    }

    public boolean hasFog(Player player) {
        if (player == null) return true;
        Boolean hasFog = fog.get(player.getUserID());

        Game game = player.getGame();
        if (!game.isFowMode()) {
            return false;
        }
        if (game.isLightFogMode()
                && player.getFogTiles().containsKey(getPosition())
                && !TacticalFogService.isChartedOnly(game, player, getPosition())) {
            return false;
        }
        // default all tiles to being foggy to prevent unintended info leaks
        if (hasFog == null) {
            return true;
        }
        return hasFog;
    }

    public void setTileFog(@NotNull Player player, Boolean fog_) {
        fog.put(player.getUserID(), fog_);
    }

    public String getFogLabel(Player player) {
        return player == null ? null : fogLabel.get(player.getUserID());
    }

    public void setFogLabel(@NotNull Player player, String fogLabel_) {
        fogLabel.put(player.getUserID(), fogLabel_);
    }

    public List<Planet> getSpaceStations(Game game) {
        List<Planet> planets = new ArrayList<>();
        for (UnitHolder uH : unitHolders.values()) {
            if (uH instanceof Planet p
                    && uH.getTokenList().stream().noneMatch(token -> token.contains(Constants.WORLD_DESTROYED))) {
                if (!p.isSpaceStation(game)) continue;

                planets.add(p);
            }
        }
        return planets;
    }

    public List<Planet> getPlanetUnitHolders() {
        List<Planet> planets = new ArrayList<>();
        for (UnitHolder uH : unitHolders.values()) {
            if (uH instanceof Planet p
                    && uH.getTokenList().stream().noneMatch(token -> token.contains(Constants.WORLD_DESTROYED))) {
                if (p.isSpaceStation()) continue;
                planets.add(p);
            }
        }
        return planets;
    }

    public boolean hasSpaceStation() {
        for (UnitHolder uh : unitHolders.values()) if (uh instanceof Planet p && p.isSpaceStation()) return true;
        return false;
    }

    @JsonIgnore
    @Nullable
    public Planet getUnitHolderFromPlanet(String planetName) {
        for (Map.Entry<String, UnitHolder> unitHolderEntry : unitHolders.entrySet()) {
            if (unitHolderEntry.getValue() instanceof Planet p
                    && unitHolderEntry.getKey().equals(planetName)) {
                return p;
            }
        }
        return null;
    }

    @JsonIgnore
    public Space getSpaceUnitHolder() {
        UnitHolder space = unitHolders.get("space");
        if (space instanceof Space s) return s;
        return null;
    }

    @JsonIgnore
    public String getRepresentation() {
        return getRepresentation(SupportedLanguage.EN);
    }

    @JsonIgnore
    public String getRepresentation(SupportedLanguage language) {
        String representation = Mapper.getTileRepresentation(tileID, language);
        return representation == null
                ? tileID + "(" + FracturePositions.localized(getPosition(), language) + ")"
                : representation;
    }

    @JsonIgnore
    public String getRepresentationForButtons() {
        return getRepresentationForButtons(null, null);
    }

    @JsonIgnore
    public String getRepresentationForButtons(SupportedLanguage language) {
        return getAutoCompleteName(language);
    }

    @JsonIgnore
    public String getRepresentationForButtons(Game game, Player player) {
        try {
            if (game != null && game.isFowMode()) {
                SupportedLanguage language = Lang.of(game);
                String label = FracturePositions.localized(getPosition(), language);
                if (player == null) return label;

                Set<String> tilesToShow = FoWHelper.getTilePositionsToShow(game, player);
                if (tilesToShow.contains(getPosition()) && !StringUtils.isEmpty(getRepresentation())) {
                    return label + " (" + getRepresentation(language) + ")";
                } else {
                    return label;
                }
            } else {
                return getAutoCompleteName(Lang.of(game));
            }

        } catch (Exception e) {
            return tileID;
        }
    }

    @JsonIgnore
    public String getAutoCompleteName() {
        return getAutoCompleteName(SupportedLanguage.EN);
    }

    @JsonIgnore
    public String getAutoCompleteName(SupportedLanguage language) {
        try {
            return FracturePositions.localized(getPosition(), language) + " (" + getRepresentation(language) + ")";
        } catch (Exception e) {
            return tileID;
        }
    }

    @JsonIgnore
    public List<String> getPlanetsWithSleeperTokens() {
        List<String> planetsWithSleepers = new ArrayList<>();
        for (UnitHolder unitHolder : unitHolders.values()) {
            if (unitHolder instanceof Planet planet) {
                if (planet.getTokenList().contains(Constants.TOKEN_SLEEPER_PNG)) {
                    planetsWithSleepers.add(planet.getName());
                }
            }
        }
        return planetsWithSleepers;
    }

    @JsonIgnore
    public boolean isValid() {
        return getTileModel() != null;
    }

    @JsonIgnore
    public TileModel getTileModel() {
        return TileHelper.getTileById(tileID);
    }

    private boolean hasAnyToken(String... tokens) {
        for (UnitHolder unitHolder : unitHolders.values()) {
            if (CollectionUtils.containsAny(unitHolder.getTokenList(), tokens)) {
                return true;
            }
        }
        return false;
    }

    @JsonIgnore
    public boolean isAsteroidField() {
        if (hasAnyToken("token_asteroids_async.png", "token_asteroids_zelian.png", "token_beans_enigma_asteroids.png"))
            return true;
        return getTileModel().isAsteroidField();
    }

    @JsonIgnore
    public boolean isZelianAsteroidField() {
        return hasAnyToken("token_asteroids_zelian.png");
    }

    @JsonIgnore
    public boolean isSupernova() {
        return isSupernova(null, null);
    }

    @JsonIgnore
    public boolean isSupernova(Game game, Player player) {
        if (hasAnyToken("token_supernova_async.png", "token_beans_enigma_supernova.png")) return true;
        return getTileModel().isSupernova() || TheodisiMonumentsHandler.isThroneSupernova(game, player, this);
    }

    @JsonIgnore
    public boolean isNebula() {
        if (hasAnyToken(
                "token_ds_wound.png",
                "attachment_superweapon_availyn.png",
                "token_nebula_async.png",
                "token_beans_nexus.png",
                "token_beans_enigma_nebula.png")) return true;
        return getTileModel().isNebula();
    }

    @JsonIgnore
    public boolean isNebula(Game game) {
        if (hasAnyToken(
                "token_ds_wound.png",
                "attachment_superweapon_availyn.png",
                "token_nebula_async.png",
                "token_beans_nexus.png",
                "token_beans_enigma_nebula.png")) return true;
        if (game != null) {
            if (MonumentsBRButtonHandler.makesTileNebula(game, this)) {
                return true;
            }
            for (Player p : game.getPlayers().values()) {
                if ((p.hasUnlockedBreakthrough("veldyrbt") || p.hasTech("tf-harnessedaurora"))
                        && p.getHomeSystemTile() == this) {
                    return true;
                }
            }
        }
        if (game != null
                && game.getPlayers().values().stream()
                        .anyMatch(p -> ButtonHelper.doesPlayerHaveFSHere("thrones_flagship", p, this))) {
            return true;
        }
        return getTileModel().isNebula();
    }

    @JsonIgnore
    public boolean isGravityRift() {
        if (hasAnyToken(
                "token_gravityrift.png",
                "token_ds_wound.png",
                "token_vortex.png",
                "token_beans_enigma_gravityrift.png")) return true;
        return getTileModel().isGravityRift() || hasCabalSpaceDockOrGravRiftToken();
    }

    @JsonIgnore
    public boolean isGravityRift(Game game, Player player) {
        if (hasAnyToken(
                "token_gravityrift.png",
                "token_ds_wound.png",
                "token_vortex.png",
                "token_beans_enigma_gravityrift.png")) return true;
        if (player != null
                && (player.hasTech("tf-fraactalspikedrives") || player.hasTech("fsd"))
                && !getWormholes(game).isEmpty()) {
            return true;
        }
        return getTileModel().isGravityRift() || hasCabalSpaceDockOrGravRiftToken(game);
    }

    @JsonIgnore
    public boolean isScar() {
        if (hasAnyToken("token_entropicscar_async.png", "token_beans_enigma_scar.png")) return true;
        return getTileModel().isScar();
    }

    @JsonIgnore
    public boolean isScar(Game game) {
        if (hasAnyToken("token_entropicscar_async.png", "token_beans_enigma_scar.png")) return true;
        if (game != null) {
            for (Player p2 : game.getPlayers().values()) {
                if ((p2.hasUnlockedBreakthrough("nivynbt") || p2.hasTech("tf-singularitypoint"))
                        && hasAnyToken("token_ds_wound.png")) {
                    return true;
                }
            }
        }
        return getTileModel().isScar();
    }

    @JsonIgnore
    public boolean isFracture() {
        if (hasAnyToken(Constants.TOKEN_FRACTURE)) return true;
        TileModel model = getTileModel();
        if (model != null && model.isFracture()) return true;
        // Legacy: the frac1-frac7 slots alone used to mean fracture space
        return position != null && position.startsWith("frac");
    }

    @JsonIgnore
    public boolean hasEgress() {
        TileModel model = getTileModel();
        if (model == null) return false;
        if (model.hasEgress()) return true;
        // Legacy: egress tiles used to be identified by an "egress..." alias
        return model.getAliases().stream().anyMatch(alias -> alias.startsWith("egress"));
    }

    @JsonIgnore
    public boolean hasIngress() {
        TileModel model = getTileModel();
        if (model == null) return false;
        return model.hasIngress();
        // Legacy: ingress tiles used to be identified by an "ingress..." alias
    }

    @JsonIgnore
    public List<WormholeModel.Wormhole> getWormholes(Game game) {
        return getWormholes(creussFlagshipColors(game));
    }

    @JsonIgnore
    public List<WormholeModel.Wormhole> getWormholes(Collection<String> creussFlagshipColors) {
        return getWormholes(creussFlagshipColors, null);
    }

    @JsonIgnore
    public List<WormholeModel.Wormhole> getDepartureWormholes(Collection<String> creussFlagshipColors) {
        return getWormholes(creussFlagshipColors, WormholeModel.OneWay.EXIT);
    }

    @JsonIgnore
    public List<WormholeModel.Wormhole> getArrivalWormholes(Collection<String> creussFlagshipColors) {
        return getWormholes(creussFlagshipColors, WormholeModel.OneWay.ENTRY);
    }

    private List<WormholeModel.Wormhole> getWormholes(
            Collection<String> creussFlagshipColors, @Nullable WormholeModel.OneWay excludedOneWay) {
        List<WormholeModel.Wormhole> wormholes = new ArrayList<>(Mapper.getWormholes(tileID));
        for (UnitHolder unitHolder : unitHolders.values()) {
            for (String token : unitHolder.getTokenList()) {
                if (isOneWayToken(token, excludedOneWay)) continue;
                wormholes.addAll(Mapper.getTokenWormholes(token));
            }
        }
        for (String color : creussFlagshipColors) {
            if (unitHolders.values().stream().anyMatch(holder -> holder.getUnitCount(UnitType.Flagship, color) > 0)) {
                wormholes.add(WormholeModel.Wormhole.DELTA);
            }
        }
        return wormholes;
    }

    private static boolean isOneWayToken(String token, @Nullable WormholeModel.OneWay oneWay) {
        if (oneWay == null) return false;
        TokenModel oneWayToken = Mapper.getOneWayWormholeToken(token);
        return oneWayToken != null && oneWayToken.getOneWay() == oneWay;
    }

    public static List<String> creussFlagshipColors(Game game) {
        return game.getPlayers().values().stream()
                .filter(p -> p.ownsUnit("ghost_flagship")
                        || p.ownsUnit("sigma_creuss_flagship_1")
                        || p.ownsUnit("sigma_creuss_flagship_2"))
                .map(Player::getColor)
                .toList();
    }

    @JsonIgnore
    private boolean hasCabalSpaceDockOrGravRiftToken() {
        return hasCabalSpaceDockOrGravRiftToken(null);
    }

    @JsonIgnore
    public boolean hasCabalSpaceDockOrGravRiftToken(Game game) {
        if (hasAnyToken("token_gravityrift.png", "token_ds_wound.png", "token_vortex.png")) return true;
        for (UnitHolder unitHolder : unitHolders.values()) {
            for (UnitKey unit : unitHolder.getUnitKeys()) {
                if (unit.unitType() == UnitType.Spacedock && game != null) {
                    Player player = game.getPlayerFromColorOrFaction(unit.getColor());
                    if (player != null) {
                        UnitModel model = player.getUnitFromUnitKey(unit);
                        if (model != null
                                && (model.getId().contains("cabal_spacedock")
                                        || player.hasTech("tf-dimensionaltear"))) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    /**
     * True if this tile carries a fog-vision token (a token whose {@link TokenModel} has
     * {@code isFowVision}). Deliberately independent of {@link #isAnomaly()} — a fog-vision
     * marker is not an anomaly and must not gain anomaly movement/combat/ability behaviour.
     */
    @JsonIgnore
    public boolean hasFowVisionToken() {
        for (UnitHolder uh : unitHolders.values()) {
            for (String token : uh.getTokenList()) {
                if (Mapper.isFowVisionToken(token)) return true;
            }
        }
        return false;
    }

    @JsonIgnore
    public boolean isAnomaly() {
        return isAnomaly(null, null);
    }

    @JsonIgnore
    public boolean isAnomaly(Game game, Player player) {
        if (NatauAbilityHandler.isSacrilegeAnomaly(game, this)
                || isAsteroidField()
                || isSupernova(game, player)
                || TheodisiMonumentsHandler.hasThroneInSystem(game, this)
                || isNebula(game)
                || isGravityRift(game, player)
                || isScar(game)) {
            return true;
        }
        if (game != null
                && ThronesAbilityHandler.tracesOfRuinIsActive(game)
                && getPlanetUnitHolders().stream()
                        .anyMatch(planet -> ThronesAbilityHandler.isThronePlanet(planet.getName()))) {
            return true;
        }
        return hasAnyToken("token_ds_wound.png", "token_ds_sigil.png", "token_anomalydummy.png");
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(tileID);
    }

    @JsonIgnore
    public boolean isMecatol(Game game) {
        Tile mecatol = game.getMecatolTile();
        return mecatol != null && mecatol.getPosition().equals(getPosition());
    }

    @JsonIgnore
    public boolean isMecatol() {
        if (Constants.MECATOL_SYSTEMS.contains(tileID)) {
            return true;
        }
        return CollectionUtils.containsAny(unitHolders.keySet(), Constants.MECATOLS);
    }

    @JsonIgnore
    public boolean isEdgeOfBoard(Game game) {
        List<String> directlyAdjacentTiles = MapPositionMapper.getAdjacentTilePositions(position);
        if (directlyAdjacentTiles == null || directlyAdjacentTiles.size() != 6) {
            // adjacency file for this tile is not filled in
            return true;
        }
        // for each adjacent tile...
        for (int i = 0; i < 6; i++) {
            String position_ = directlyAdjacentTiles.get(i);
            Tile tile = game.getTileByPosition(position_);
            if (tile == null || "silver_flame".equals(tile.tileID)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasLegendary() {
        for (Planet planet : getPlanetUnitHolders()) {
            if (planet.isLegendary()) {
                return true;
            }
        }

        return false;
    }

    @JsonIgnore
    public boolean containsPlayersUnits(Player p) {
        return unitHolders.values().stream()
                .flatMap(uh -> uh.getUnitKeys().stream())
                .anyMatch(p::unitBelongsToPlayer);
    }

    @JsonIgnore
    public boolean hasPlayerNonFighterShips(Player p) {
        return containsPlayersUnitsWithModelCondition(p, UnitModel::isNonFighterShip);
    }

    @JsonIgnore
    public int getNumberOfUnitsInSystem() {

        int amount = 0;
        for (UnitHolder uH : unitHolders.values()) {
            amount += uH.getUnitCount();
        }
        return amount;
    }

    @JsonIgnore
    public boolean containsPlayersUnitsWithModelCondition(Player p, Predicate<? super UnitModel> condition) {
        return unitHolders.values().stream()
                .flatMap(uh -> uh.getUnitKeys().stream())
                .filter(p::unitBelongsToPlayer)
                .map(p::getUnitFromUnitKey)
                .filter(Objects::nonNull)
                .anyMatch(condition);
    }

    @JsonIgnore
    public boolean containsPlayersUnitsWithKeyCondition(Player p, Predicate<? super UnitKey> condition) {
        return unitHolders.values().stream()
                .flatMap(uh -> uh.getUnitKeys().stream())
                .filter(p::unitBelongsToPlayer)
                .anyMatch(condition);
    }

    @JsonIgnore
    public boolean search(String searchString) {
        return tileID.contains(searchString)
                || getPosition().contains(searchString)
                || getTileModel().search(searchString);
    }

    public boolean isHomeSystem(Game game) {
        for (Player p : game.getRealAndEliminatedPlayers()) {
            Tile home = p.getHomeSystemTile();
            if (home != null && home.tileID.equals(tileID)) return true;
        }
        return false;
    }

    @JsonIgnore
    public boolean isHomeSystem() {
        if ("0g".equalsIgnoreCase(tileID)) {
            return true;
        }
        TileModel tileM = TileHelper.getTileById(tileID);
        if (tileM != null) {
            return tileM.getTileBack() == TileBack.GREEN
                    && !"17".equalsIgnoreCase(tileID)
                    && !"94".equalsIgnoreCase(tileID);
        }

        for (UnitHolder unitHolder : unitHolders.values()) {
            if (unitHolder instanceof Planet planetHolder) {
                if (planetHolder.isSpaceStation()) {
                    continue;
                }
                boolean oneOfThree = (unitHolder.getTokenList() != null
                                && unitHolder.getTokenList().contains("attachment_threetraits.png"))
                        || ("industrial".equalsIgnoreCase(planetHolder.getOriginalPlanetType())
                                || "cultural".equalsIgnoreCase(planetHolder.getOriginalPlanetType())
                                || "hazardous".equalsIgnoreCase(planetHolder.getOriginalPlanetType()));

                if (!Constants.MECATOLS.contains(planetHolder.getName()) && !oneOfThree) {
                    return true;
                }
            }
        }
        return false;
    }

    @JsonIgnore
    public int getFleetSupplyBonusForPlayer(Player player) {
        return unitHolders.values().stream()
                .flatMap(unitHolder -> unitHolder.getUnitKeys().stream())
                .filter(player::unitBelongsToPlayer)
                .map(player::getUnitFromUnitKey)
                .filter(Objects::nonNull)
                .mapToInt(UnitModel::getFleetSupplyBonus)
                .sum();
    }

    public static Predicate<Tile> tileHasPlayerShips(Player player) {
        return tile -> tile.containsPlayersUnitsWithModelCondition(player, UnitModel::getIsShip);
    }

    public static Predicate<Tile> tileHasPlayerUnits(Player player) {
        return tile -> tile.containsPlayersUnits(player);
    }

    private static Predicate<Tile> tileHasPlayerPlanet(Player player) {
        return tile -> CollectionUtils.containsAny(
                player.getPlanets(),
                tile.getPlanetUnitHolders().stream().map(Planet::getName).toList());
    }

    public static Predicate<Tile> playerCanRetreatHere(Player player) {
        // No other player ships check is done elsewhere
        return tileHasPlayerUnits(player).or(tileHasPlayerPlanet(player));
    }

    public String getHexTileSummary() {
        // TILE +-X +-Y SPACE ; PLANET1 ; PLANET2 ;
        return tileID + AliasHandler.resolveTTPGPosition(getPosition());
    }

    @JsonIgnore
    public TI4Emoji getTileEmoji(Player player) {
        if (hasFog(player)) {
            return TI4Emoji.getRandomGoodDog();
        } else {
            return getTileModel().getEmoji();
        }
    }

    /**
     * Human-readable summary of the tile: position, tile name, and any added planets (TE, mirage, etc)
     * present (using display names when available). Used for UI strings and logs.
     */
    @JsonIgnore
    public Msg getDetailedDescription(SupportedLanguage language) {
        var model = getTileModel();
        boolean hasAddedPlanets = model.getNumPlanets() == 0 && unitHolders.size() > 1;
        String planets = unitHolders.keySet().stream()
                .filter(key -> !"space".equals(key))
                .map(Mapper::getPlanet)
                .filter(Objects::nonNull)
                .map(planet -> planet.localizedNameNullSafe(language))
                .collect(Collectors.joining(", "));
        return Msg.of("map.tile.detailed")
                .with("position", getPosition())
                .with("name", model.localizedNameNullSafe(language))
                .with("addedPlanets", Arg.yesNo(hasAddedPlanets))
                .with("planets", planets);
    }
}
