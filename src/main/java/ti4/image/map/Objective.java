package ti4.image.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.model.Mapper;
import ti4.model.PlanetModel;
import ti4.model.PublicObjectiveModel;
import ti4.service.objectives.CustomObjective;

record Objective(
        String key,
        ti4.image.map.Objective.Type type,
        Integer index,
        Boolean revealed,
        List<String> scoredPlayerIDs,
        List<String> peekPlayerIDs) {

    private static final String PLOTTED = "(Plotted) ";

    public enum Type {
        Stage1,
        Stage2,
        Custom
    }

    public static List<Objective> retrieve(Game game) {
        List<Objective> objectives = retrievePublic1(game);

        appendRevealedObjectives(game, objectives, Type.Stage2);
        appendUnrevealedObjectives(game, objectives, Type.Stage2);
        appendRevealedObjectives(game, objectives, Type.Custom);

        return objectives;
    }

    public static List<Objective> retrievePublic1(Game game) {
        List<Objective> objectives = new ArrayList<>();
        appendRevealedObjectives(game, objectives, Type.Stage1);
        appendUnrevealedObjectives(game, objectives, Type.Stage1);
        return objectives;
    }

    public static List<Objective> retrievePublic2(Game game) {
        List<Objective> objectives = new ArrayList<>();
        appendRevealedObjectives(game, objectives, Type.Stage2);
        appendUnrevealedObjectives(game, objectives, Type.Stage2);
        return objectives;
    }

    public static List<Objective> retrieveCustom(Game game) {
        List<Objective> objectives = new ArrayList<>();
        appendRevealedObjectives(game, objectives, Type.Custom);
        return objectives;
    }

    private Integer getWorth(Game game) {
        return switch (type) {
            case Stage1 -> 1;
            case Stage2 -> 2;
            case Custom -> game.getCustomPublicVP().getOrDefault(key, 1);
        };
    }

    String localizedName(SupportedLanguage language) {
        if (type == Type.Custom) {
            return customName(language);
        }
        PublicObjectiveModel po = Mapper.getPublicObjective(key);
        if (po == null) {
            BotLogger.warning(String.format("Objective not found: key = %s", key));
            return "";
        }
        return po.localizedName(language);
    }

    private String customName(SupportedLanguage language) {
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
        return sourceName(english, language);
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

    static String secretName(String english, SupportedLanguage language) {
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

    public String getDisplayText(Game game) {
        SupportedLanguage language = Lang.of(game);
        Integer worth = getWorth(game);
        if (revealed) {
            return Msg.of("image.objective.revealed")
                    .with(
                            "number",
                            String.valueOf(game.getRevealedPublicObjectives().get(key)))
                    .with("name", localizedName(language))
                    .with("vp", String.valueOf(worth))
                    .build(language);
        } else if (game.isRedTapeMode()) {
            return Msg.of("image.objective.hiddenNamed")
                    .with("number", String.valueOf(index))
                    .with("name", localizedName(language))
                    .with("vp", String.valueOf(worth))
                    .build(language);
        }
        return Msg.of("image.objective.hidden")
                .with("number", String.valueOf(index))
                .with("vp", String.valueOf(worth))
                .build(language);
    }

    public Boolean isMultiScoring(Game game) {
        return CustomObjective.scoresRepeatedly(key) || game.isFowMode();
    }

    private static Map<String, String> getCustomObjectives(Game game) {
        return game.getCustomPublicVP().keySet().stream()
                .collect(Collectors.toMap(
                        key -> key,
                        name -> {
                            name = name.replace("extra1", "");
                            name = name.replace("extra2", "");
                            String nameOfPO =
                                    Mapper.getSecretObjectivesJustNames().get(name);
                            return nameOfPO != null ? nameOfPO : name;
                        },
                        (key1, _) -> key1,
                        LinkedHashMap::new));
    }

    private static List<String> getObjectiveList(Game game, Type type) {
        return switch (type) {
            case Stage1 ->
                game.getRevealedPublicObjectives().keySet().stream()
                        .filter(Mapper.getPublicObjectivesStage1().keySet()::contains)
                        .collect(Collectors.toList());
            case Stage2 ->
                game.getRevealedPublicObjectives().keySet().stream()
                        .filter(Mapper.getPublicObjectivesStage2().keySet()::contains)
                        .collect(Collectors.toList());
            case Custom -> getCustomObjectives(game).keySet().stream().toList();
        };
    }

    private static void appendRevealedObjectives(Game game, List<Objective> objectives, Type type) {
        Integer index = 1;
        for (String key : getObjectiveList(game, type)) {
            objectives.add(new Objective(
                    key, type, index, Boolean.TRUE, getScoredPlayerIDs(game, key), getPeekPlayerIDs(game, key)));
            index++;
        }
    }

    private static void appendUnrevealedObjectives(Game game, List<Objective> objectives, Type type) {
        List<String> inputList;
        Integer index = 1;

        if (type == Type.Stage1) {
            inputList = game.getPublicObjectives1Peekable();
        } else {
            inputList = game.getPublicObjectives2Peekable();
        }

        for (String key : inputList) {
            objectives.add(new Objective(
                    key, type, index, Boolean.FALSE, getScoredPlayerIDs(game, key), getPeekPlayerIDs(game, key)));
            index++;
        }
    }

    private static List<String> getScoredPlayerIDs(Game game, String objectiveKey) {
        return game.getScoredPublicObjectives().getOrDefault(objectiveKey, Collections.emptyList());
    }

    private static List<String> getPeekPlayerIDs(Game game, String objectiveKey) {
        if (game.getPublicObjectives1Peeked().containsKey(objectiveKey)) {
            return new LinkedHashMap<>(game.getPublicObjectives1Peeked()).get(objectiveKey);
        }
        if (game.getPublicObjectives2Peeked().containsKey(objectiveKey)) {
            return new LinkedHashMap<>(game.getPublicObjectives2Peeked()).get(objectiveKey);
        }
        return new ArrayList<>();
    }
}
