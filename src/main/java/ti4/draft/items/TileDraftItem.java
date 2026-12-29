package ti4.draft.items;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.util.List;
import ti4.draft.DraftCategory;
import ti4.draft.DraftItem;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.SupportedLanguage;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.TileHelper;
import ti4.model.TileModel;
import ti4.service.draft.DraftTileManager;
import ti4.service.emoji.MiscEmojis;
import ti4.service.milty.MiltyDraftTile;

public abstract class TileDraftItem extends DraftItem {

    protected TileDraftItem(DraftCategory cat, String itemId) {
        super(cat, itemId);
    }

    public TileModel getTileModel() {
        return TileHelper.getTileById(getItemId());
    }

    @JsonIgnore
    @Override
    public String getTitle(Game game) {
        return getTileModel().getNameRepresentation();
    }

    @JsonIgnore
    @Override
    public String getShortDescription() {
        return getTileModel().getName() + " (" + getItemId() + ")";
    }

    @JsonIgnore
    @Override
    public String getLongDescriptionImpl(Game game) {
        return describe(Lang.of(game));
    }

    @JsonIgnore
    @Override
    public String getLongDescriptionImpl() {
        return describe(SupportedLanguage.EN);
    }

    private String describe(SupportedLanguage language) {
        StringBuilder sb = new StringBuilder();
        List<String> planetIds = getTileModel().getPlanets();
        if (planetIds.isEmpty()) {
            return getTileModel().localizedName(language);
        }
        for (int i = 0; i < planetIds.size() - 1; i++) {
            buildPlanetString(Mapper.getPlanet(planetIds.get(i)), sb, language);
            sb.append(", ");
        }

        buildPlanetString(Mapper.getPlanet(planetIds.getLast()), sb, language);

        return sb.toString();
    }

    private void buildPlanetString(PlanetModel planet, StringBuilder sb, SupportedLanguage language) {
        sb.append(planet.localizedName(language));
        planet.getPlanetTypes().stream()
                .filter(type -> switch (type) {
                    case CULTURAL, HAZARDOUS, INDUSTRIAL -> true;
                    default -> false;
                })
                .forEach(type -> sb.append(' ').append(type.getEmoji()));
        sb.append(" (");
        sb.append(planet.getResources()).append('/').append(planet.getInfluence());
        if (planet.isLegendary()) {
            sb.append('/').append(MiscEmojis.LegendaryPlanet);
        }
        if (planet.getTechSpecialties() != null) {
            planet.getTechSpecialties().forEach(specialty -> sb.append('/').append(specialty.getEmoji()));
        }
        sb.append(") ");
        if (planet.getBasicAbilityText() != null) {
            sb.append('\n')
                    .append("**")
                    .append(planet.localizedName(language))
                    .append("**: ")
                    .append(planet.getBasicAbilityText());
        }
        if (planet.isLegendary()) {
            sb.append('\n')
                    .append(MiscEmojis.LegendaryPlanet)
                    .append(" **")
                    .append(planet.localizedLegendaryAbilityName(language))
                    .append("**: ")
                    .append(planet.localizedLegendaryAbilityText(language));
        }
    }

    public MiltyDraftTile getMiltyTile() {
        return DraftTileManager.findTile(getItemId());
    }
}
