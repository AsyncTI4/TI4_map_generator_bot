package ti4.discord.interactions.commands.planet;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.apache.commons.lang3.StringUtils;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.AliasHandler;
import ti4.helpers.Constants;
import ti4.helpers.Helper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.service.emoji.PlanetEmojis;

abstract class PlanetAddRemove extends GameStateSubcommand {

    PlanetAddRemove(String id, String description) {
        super(id, description, true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET, "Planet")
                .setRequired(true)
                .setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET2, "2nd Planet").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET3, "3rd Planet").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET4, "4th Planet").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET5, "5th Planet").setAutoComplete(true));
        addOptions(new OptionData(OptionType.STRING, Constants.PLANET6, "6th Planet").setAutoComplete(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER, "Player for which you set up faction"));
        addOptions(
                new OptionData(OptionType.STRING, Constants.FACTION_COLOR, "Faction or Color for which you set stats")
                        .setAutoComplete(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        List<OptionMapping> planetOptions = new ArrayList<>();
        planetOptions.add(event.getOption(Constants.PLANET));
        planetOptions.add(event.getOption(Constants.PLANET2));
        planetOptions.add(event.getOption(Constants.PLANET3));
        planetOptions.add(event.getOption(Constants.PLANET4));
        planetOptions.add(event.getOption(Constants.PLANET5));
        planetOptions.add(event.getOption(Constants.PLANET6));

        Set<String> planetIDs = new LinkedHashSet<>(planetOptions.stream()
                .filter(Objects::nonNull)
                .map(OptionMapping::getAsString)
                .map(s -> AliasHandler.resolvePlanet(
                        StringUtils.substringBefore(s, " (").replace(" ", "")))
                .toList());

        Player player = getPlayer();
        MessageHelper.sendMessageToEventChannel(
                event, actionHeader(player, planetIDs.size()).build(getGame()));

        for (String planetID : planetIDs) {
            parseParameter(event, player, planetID, getGame());
        }
    }

    private void parseParameter(SlashCommandInteractionEvent event, Player player, String planetID, Game game) {
        try {
            if (Mapper.isValidPlanet(planetID)) {
                doAction(event, player, planetID, game);
                MessageHelper.sendMessageToEventChannel(event, "> " + resolvePlanetMessage(planetID));
            } else {
                Set<String> planets = game.getPlanets();
                List<String> possiblePlanets = planets.stream()
                        .filter(value -> value.toLowerCase().contains(planetID))
                        .toList();
                if (possiblePlanets.isEmpty()) {
                    if (player.getPlanets().remove(planetID)) { // To remove an invalid planet from player
                        MessageHelper.sendMessageToEventChannel(
                                event,
                                Msg.of("planet.planets.invalid")
                                        .with("planet", planetID)
                                        .build(game));
                        return;
                    }
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            Msg.of("planet.planets.missing")
                                    .with("planet", planetID)
                                    .build(game));
                    return;
                } else if (possiblePlanets.size() > 1) {
                    MessageHelper.sendMessageToEventChannel(
                            event,
                            Msg.of("planet.planets.ambiguous")
                                    .with("planet", planetID)
                                    .with("matches", possiblePlanets.toString())
                                    .build(game));
                    return;
                }
                String planet = possiblePlanets.getFirst();
                BotLogger.warning(
                        new LogOrigin(event),
                        "`PlanetAddRemove.parseParameter - " + getName() + " - isValidPlanet(" + planetID
                                + ") = false` - attempting to use planet: " + planet);
                doAction(event, player, planet, game);
                MessageHelper.sendMessageToEventChannel(event, "> " + resolvePlanetMessage(planet));
            }
        } catch (Exception e) {
            BotLogger.error(new LogOrigin(event, player), "Error parsing planet: " + planetID, e);
        }
    }

    protected abstract void doAction(GenericInteractionCreateEvent event, Player player, String techID, Game game);

    private Msg actionHeader(Player player, int count) {
        String key = switch (getName()) {
            case Constants.PLANET_ADD -> "planet.planets.added";
            case Constants.PLANET_REMOVE -> "planet.planets.removed";
            case Constants.PLANET_EXHAUST -> "planet.planets.exhausted";
            case Constants.PLANET_REFRESH -> "planet.planets.readied";
            case Constants.PLANET_EXHAUST_ABILITY -> "planet.planets.abilityExhausted";
            case Constants.PLANET_REFRESH_ABILITY -> "planet.planets.abilityReadied";
            default -> throw new IllegalStateException("No header for " + getName());
        };
        return Msg.of(key).withPlayer(player).with("count", count);
    }

    private String resolvePlanetMessage(String planet) {
        return switch (getName()) {
            case Constants.PLANET_EXHAUST_ABILITY -> legendaryAbility(planet, true);
            case Constants.PLANET_REFRESH_ABILITY -> legendaryAbility(planet, false);
            default -> Helper.getPlanetRepresentationPlusEmojiPlusResourceInfluence(planet, getGame());
        };
    }

    private String legendaryAbility(String planetId, boolean includeText) {
        PlanetModel planet = Mapper.getPlanet(planetId);
        if (planet == null || planet.getLegendaryAbilityName() == null) return planetId;
        SupportedLanguage language = Lang.of(getGame());
        String name = PlanetEmojis.getPlanetEmoji(planetId) + planet.getLegendaryNameRepresentation(language);
        return includeText ? name + ": " + planet.localizedLegendaryAbilityText(language) : name;
    }
}
