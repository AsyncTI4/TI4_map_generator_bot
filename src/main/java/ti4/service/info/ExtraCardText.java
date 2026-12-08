package ti4.service.info;

import java.util.Arrays;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.textdisplay.TextDisplay;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.Source.ComponentSource;
import ti4.service.emoji.FactionEmojis;

@UtilityClass
public class ExtraCardText {

    public static List<TextDisplay> relics(String faction, String... aliases) {
        return Arrays.stream(aliases)
                .map(Mapper::getRelic)
                .map(relic -> card(faction, relic.getSource(), relic.getName(), relic.getText(), relic.getNotes()))
                .toList();
    }

    public static List<TextDisplay> relics(String faction, String type, List<String> aliases) {
        return aliases.stream()
                .map(Mapper::getRelic)
                .map(relic -> card(
                        faction, relic.getSource(), typed(type, relic.getName()), relic.getText(), relic.getNotes()))
                .toList();
    }

    public static List<TextDisplay> planets(String faction, String... ids) {
        return Arrays.stream(ids)
                .map(Mapper::getPlanet)
                .map(planet -> planetCard(faction, planet.getSource(), planet))
                .toList();
    }

    public static TextDisplay planet(String faction, ComponentSource source, String id) {
        return planetCard(faction, source, Mapper.getPlanet(id));
    }

    private static TextDisplay planetCard(String faction, ComponentSource source, PlanetModel planet) {
        return card(
                faction,
                source,
                planet.getName() + " (" + planet.getResources() + "/" + planet.getInfluence() + ")",
                legendaryAbility(planet),
                null);
    }

    private static String legendaryAbility(PlanetModel planet) {
        if (planet.getLegendaryAbilityName() == null) {
            return "";
        }
        return "_" + planet.getLegendaryAbilityName() + "_\n" + planet.getLegendaryAbilityText();
    }

    public static List<TextDisplay> explores(String faction, String... ids) {
        return Arrays.stream(ids)
                .map(Mapper::getExplore)
                .map(explore -> card(faction, explore.getSource(), explore.getName(), explore.getText(), null))
                .toList();
    }

    public static String typed(String type, String name) {
        return type + ": " + name;
    }

    public static TextDisplay card(String faction, ComponentSource source, String title, String text, String notes) {
        String card = FactionEmojis.getFactionIcon(faction) + " " + title + " " + source.emoji();
        if (text != null && !text.isBlank()) {
            card += "\n> " + text.trim().replace("\n", "\n> ");
        }
        if (notes != null && !notes.isBlank()) {
            card += "\n-# [" + notes.trim().replace("\n", "\n-# ") + "]";
        }
        return TextDisplay.of(card);
    }
}
