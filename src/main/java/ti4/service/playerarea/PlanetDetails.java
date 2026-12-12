package ti4.service.playerarea;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import org.apache.commons.lang3.StringUtils;
import ti4.game.Game;
import ti4.game.Planet;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PlanetTypeModel.PlanetType;

public record PlanetDetails(
        Set<Marker> markers,
        @Nullable String homeFaction,
        boolean shared,
        @Nullable String coexistFaction,
        int commodities,
        int harvest) {

    public enum Marker {
        ATTACHMENT("attachment"),
        TOMB("Tomb of Emphidia"),
        LEGENDARY_READY("legendary ability ready"),
        LEGENDARY_EXHAUSTED("legendary ability exhausted"),
        GARDEN_WORLD("Garden World"),
        ENCRYPTION_KEY("Bentor encryption key"),
        GLEDGE_CORE("Gledge core"),
        COEXIST("coexisting");

        private final String label;

        Marker(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }
    }

    private static final String TOMB_TOKEN = "attachment_tombofemphidia.png";
    private static final String ENCRYPTION_KEY_TOKEN = "encryptionkey";
    private static final String UIKOS = "uikos";
    static final PlanetDetails NONE = new PlanetDetails(Set.of(), null, false, null, 0, 0);

    public static PlanetDetails of(Game game, Player player, String planetId, Predicate<Player> hiddenOwners) {
        Planet planet = game.getPlanetsInfo().get(planetId);
        PlanetModel model = Mapper.getPlanet(planetId);
        if (planet == null || model == null) {
            return NONE;
        }
        Set<Marker> markers = EnumSet.noneOf(Marker.class);
        addAttachmentMarkers(planet, markers);
        if (planet.isLegendary()) {
            markers.add(
                    player.getExhaustedPlanetsAbilities().contains(planetId)
                            ? Marker.LEGENDARY_EXHAUSTED
                            : Marker.LEGENDARY_READY);
        }
        Player sharer = sharer(game, player, planetId);
        boolean coexist = sharer != null
                || !player.getPlanets().contains(planetId)
                || game.getPlayersPlanetsThatOthersAreCoexistingOn(player).contains(planetId);
        if (coexist) {
            markers.add(Marker.COEXIST);
        }
        String coexistFaction = sharer == null || hiddenOwners.test(sharer) ? null : sharer.getFaction();
        return new PlanetDetails(
                Set.copyOf(markers),
                homeFaction(game, player, model),
                sharer != null,
                coexistFaction,
                commoditiesOn(game, planetId),
                UIKOS.equalsIgnoreCase(planetId) ? Math.max(0, player.getHarvestCounter()) : 0);
    }

    private static void addAttachmentMarkers(Planet planet, Set<Marker> markers) {
        Set<String> tokens = Set.copyOf(planet.getTokenList());
        if (planet.hasAttachment()) {
            markers.add(tokens.contains(TOMB_TOKEN) ? Marker.TOMB : Marker.ATTACHMENT);
        }
        if (tokens.contains(Constants.GARDEN_WORLDS_PNG)) {
            markers.add(Marker.GARDEN_WORLD);
        }
        if (tokens.contains(Constants.GLEDGE_CORE_PNG)) {
            markers.add(Marker.GLEDGE_CORE);
        }
        if (tokens.stream().anyMatch(token -> token.contains(ENCRYPTION_KEY_TOKEN))) {
            markers.add(Marker.ENCRYPTION_KEY);
        }
    }

    @Nullable
    private static Player sharer(Game game, Player player, String planetId) {
        return game.getRealPlayers().stream()
                .filter(other -> other != player && other.getPlanets().contains(planetId))
                .findFirst()
                .orElse(null);
    }

    @Nullable
    private static String homeFaction(Game game, Player player, PlanetModel model) {
        if (model.getPlanetTypes() == null || !model.getPlanetTypes().contains(PlanetType.FACTION)) {
            return null;
        }
        String faction = StringUtils.defaultIfBlank(model.getFactionHomeworld(), player.getFaction());
        if (game.isLiberationC4Mode() && "ghost".equals(faction)) {
            return "redcreuss";
        }
        if ("keleres".equals(player.getFaction())
                && Set.of("mentak", "xxcha", "argent").contains(faction)) {
            return "keleres";
        }
        return faction;
    }

    private static int commoditiesOn(Game game, String planetId) {
        String stored = game.getStoredValue("CommsOnPlanet" + planetId);
        if (stored.isEmpty()) {
            return 0;
        }
        try {
            return Math.max(0, Integer.parseInt(stored.trim()));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
