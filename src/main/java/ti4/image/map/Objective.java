package ti4.image.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.service.objectives.CustomObjective;
import ti4.service.objectives.ObjectiveNames;

record Objective(
        String key,
        ti4.image.map.Objective.Type type,
        Integer index,
        Boolean revealed,
        List<String> scoredPlayerIDs,
        List<String> peekPlayerIDs) {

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
            return ObjectiveNames.customName(key, language);
        }
        PublicObjectiveModel po = Mapper.getPublicObjective(key);
        if (po == null) {
            BotLogger.warning(String.format("Objective not found: key = %s", key));
            return "";
        }
        return po.localizedName(language);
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
