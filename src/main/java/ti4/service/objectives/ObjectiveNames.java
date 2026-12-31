package ti4.service.objectives;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.experimental.UtilityClass;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PublicObjectiveModel;
import ti4.model.TileHelper;

@UtilityClass
public class ObjectiveNames {

    private static final String PLOTTED = "(Plotted) ";
    private static final String UNRAVEL = "Unravel ";
    private static final String MONUMENT = "Monument on ";
    private static final Pattern PLAYER_POINTS = Pattern.compile("(Total War|Bounty) VPs(?: \\((.+)\\)| (\\d+))?");

    public static String name(String key, SupportedLanguage language) {
        PublicObjectiveModel objective = Mapper.getPublicObjective(key);
        return objective == null ? customName(key, language) : objective.localizedName(language);
    }

    public static String customName(String key, SupportedLanguage language) {
        String english = CustomObjective.englishName(key);
        if (language.isEnglish()) return english;
        Optional<CustomObjective> custom = CustomObjective.fromKeyOrNumbered(key);
        if (custom.isPresent()) {
            String name = customLabel(custom.get()).build(language);
            return CustomObjective.numberOf(key)
                    .map(number -> name + " (" + number + ")")
                    .orElse(name);
        }
        if (english.startsWith(PLOTTED)) {
            return Msg.of("image.objective.plotted")
                    .with("secret", secretName(english.substring(PLOTTED.length()), language))
                    .build(language);
        }
        return generatedName(english, language).orElseGet(() -> sourceName(english, language));
    }

    private static String sourceName(String english, SupportedLanguage language) {
        PlanetModel styx = Mapper.getPlanet("styx");
        if (styx != null && english.equals(styx.getLegendaryAbilityName())) {
            return styx.localizedLegendaryAbilityName(language);
        }
        return Mapper.getAgendas().entrySet().stream()
                .filter(agenda -> english.equals(agenda.getValue().getName()))
                .map(agenda -> agenda.getValue().localizedName(language))
                .filter(name -> !name.equals(english))
                .findFirst()
                .orElseGet(() -> secretName(english, language));
    }

    public static String secretName(String english, SupportedLanguage language) {
        return Mapper.getSecretObjectivesJustNames().entrySet().stream()
                .filter(secret -> secret.getValue().equals(english))
                .map(secret -> Mapper.getLocalizedText()
                        .field(ModelType.SECRET_OBJECTIVE, secret.getKey(), "name", english, language))
                .filter(name -> !name.equals(english))
                .findFirst()
                .orElse(english);
    }

    private static Msg customLabel(CustomObjective objective) {
        return switch (objective) {
            case CUSTODIANS -> Msg.of("image.objective.custodians");
            case IMPERIAL_RIDER -> Msg.of("image.objective.imperialRider");
            case POLITICAL_CENSURE -> Msg.of("image.objective.politicalCensure");
            case SEED_OF_AN_EMPIRE -> Msg.of("image.objective.seedOfAnEmpire");
            case STYX_WIN -> Msg.of("image.objective.styxWin");
            case IXTHIAN_REX_POINT -> Msg.of("image.objective.ixthianRex");
            case SHARD_OF_THE_THRONE -> Msg.of("image.objective.shardOfTheThrone");
            case CROWN_OF_EMPHIDIA -> Msg.of("image.objective.crownOfEmphidia");
            case CONTROL_ORDINIAN -> Msg.of("image.objective.controlOrdinian");
            case LIBERATE_ORDINIAN -> Msg.of("image.objective.liberateOrdinian");
            case STELLAR_ATOMICS -> Msg.of("image.objective.stellarAtomics");
            case ASCEND -> Msg.of("image.objective.ascend");
            case ZEALOUS_ORTHODOXY -> Msg.of("image.objective.zealousOrthodoxy");
            case COATL_CONTROL -> Msg.of("image.objective.coatlControl");
            case COATL_HS -> Msg.of("image.objective.coatlHome");
            case STARLIGHT_THRONE -> Msg.of("image.objective.starlightThrone");
            case VOICE_OF_THE_COUNCIL -> Msg.of("image.objective.voiceOfTheCouncil");
            case SOVEREIGN_CROWN -> Msg.of("image.objective.sovereignCrown");
        };
    }

    private static Optional<String> generatedName(String english, SupportedLanguage language) {
        if (english.startsWith(UNRAVEL)) {
            return Optional.of(Msg.of("image.objective.unravel")
                    .with("relic", relicName(english.substring(UNRAVEL.length()), language))
                    .build(language));
        }
        if (english.startsWith(MONUMENT)) {
            return Optional.of(Msg.of("image.objective.monument")
                    .with("planet", planetName(english.substring(MONUMENT.length()), language))
                    .build(language));
        }
        Matcher points = PLAYER_POINTS.matcher(english);
        if (!points.matches()) return Optional.empty();
        Msg label = "Total War".equals(points.group(1))
                ? Msg.of("image.objective.totalWar")
                : Msg.of("image.objective.bounty");
        return Optional.of(label.with("holder", holderSuffix(points.group(2), points.group(3), language))
                .build(language));
    }

    private static String holderSuffix(String faction, String number, SupportedLanguage language) {
        if (number != null) return " " + number;
        if (faction == null) return "";
        FactionModel model = Mapper.getFaction(faction);
        return " (" + (model == null ? faction : model.localizedName(language)) + ")";
    }

    private static String relicName(String english, SupportedLanguage language) {
        return Mapper.getRelics().values().stream()
                .filter(relic -> english.equals(relic.getName()))
                .map(relic -> relic.localizedName(language))
                .filter(name -> !name.equals(english))
                .findFirst()
                .orElse(english);
    }

    private static String planetName(String english, SupportedLanguage language) {
        return TileHelper.getAllPlanetModels().stream()
                .filter(planet -> english.equals(planet.getName()))
                .map(planet -> planet.localizedName(language))
                .filter(name -> !name.equals(english))
                .findFirst()
                .orElse(english);
    }
}
