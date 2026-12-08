package ti4.website.model.stats;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.PlayerProperties;
import ti4.game.helper.GameHelper;
import ti4.helpers.Constants;
import ti4.model.AgendaModel;
import ti4.model.Mapper;
import ti4.model.PublicObjectiveModel;
import ti4.model.SecretObjectiveModel;
import ti4.service.game.GameModeService;
import ti4.service.map.FractureService;
import ti4.service.objectives.CustomObjective;

public class GameStatsDashboardPayload {

    private final Game game;

    public GameStatsDashboardPayload(Game game) {
        this.game = game;
    }

    public String getAsyncGameID() {
        return game.getID();
    }

    public String getAsyncFunGameName() {
        return game.getCustomName();
    }

    public String getHexSummary() {
        return game.getHexSummary();
    }

    @JsonProperty("isPoK")
    public boolean isPoK() {
        return game.isProphecyOfKings();
    }

    public List<String> getLaws() {
        var lawsInPlay = game.getLaws().keySet().stream()
                .map(Mapper::getAgenda)
                .filter(Objects::nonNull)
                .map(AgendaModel::getName)
                .toList();
        var agendasInDiscard = game.getDiscardAgendas().keySet().stream()
                .map(Mapper::getAgenda)
                .filter(Objects::nonNull)
                .map(AgendaModel::getName)
                .toList();
        return Stream.concat(lawsInPlay.stream(), agendasInDiscard.stream()).toList();
    }

    public String getMapString() {
        return game.getMapString();
    }

    public Map<String, List<String>> getObjectives() {
        Map<String, List<String>> objectives = new HashMap<>();

        // Relics
        var relics = new ArrayList<String>();
        game.getRealAndEliminatedPlayers().stream()
                .map(Player::getRelics)
                .flatMap(Collection::stream)
                .forEach(customPublicVp -> {
                    if (customPublicVp.startsWith("absol_shardofthethrone")) {
                        var shardNumber = customPublicVp.charAt(customPublicVp.length() - 1);
                        relics.add("Shard of the Throne " + shardNumber + " (Absol)");
                    } else if (customPublicVp.toLowerCase().contains("shard")) {
                        relics.add("Shard of the Throne");
                    }
                });
        // some older games may have added these custom
        customObjectiveEnglishNames(game).forEach(customPublicVp -> {
            if (customPublicVp.toLowerCase().contains("shard") && !relics.contains("Shard of the Throne")) {
                relics.add("Shard of the Throne");
            } else if (customPublicVp.toLowerCase().contains("emphidia")) {
                relics.add("The Crown of Emphidia");
            }
        });
        objectives.put("Relics", relics);

        // Agenda
        var agendas = new ArrayList<String>();
        customObjectiveEnglishNames(game).forEach(customPublicVp -> {
            if (customPublicVp.toLowerCase().contains("censure")) {
                agendas.add("Political Censure");
            } else if (CustomObjective.VOICE_OF_THE_COUNCIL.legacyName().equalsIgnoreCase(customPublicVp)) {
                agendas.add(Constants.VOICE_OF_THE_COUNCIL_ID);
            } else if (customPublicVp.toLowerCase().contains("mutiny")) {
                agendas.add("Mutiny");
            } else if (customPublicVp.toLowerCase().contains("seed")) {
                agendas.add("Seed of an Empire");
            }
        });
        objectives.put("Agenda", agendas);

        // Custom
        objectives.put("Custom", new ArrayList<>(customObjectiveEnglishNames(game)));

        // Other (Supports + Imperial Rider)
        var otherObjectives = new ArrayList<String>();
        game.getPlayers().values().stream()
                .map(Player::getPromissoryNotesOwned)
                .flatMap(Collection::stream)
                .map(Mapper::getPromissoryNote)
                .filter(Objects::nonNull)
                .filter(pn -> "Support for the Throne".equalsIgnoreCase(pn.getName()))
                .map(pn -> "Support for the Throne (" + pn.getColor().get() + ")")
                .forEach(otherObjectives::add);
        customObjectiveEnglishNames(game).forEach(customPublicVp -> {
            if (customPublicVp.toLowerCase().contains("rider")) {
                otherObjectives.add("Imperial Rider");
            }
        });
        objectives.put("Other", otherObjectives);

        var revealedPublics = game.getRevealedPublicObjectives().keySet().stream()
                .map(Mapper::getPublicObjective)
                .filter(Objects::nonNull)
                .toList();

        // Public I
        objectives.put(
                "Public Objectives I",
                revealedPublics.stream()
                        .filter(publicObjective -> publicObjective.getPoints() == 1)
                        .map(PublicObjectiveModel::getName)
                        .toList());

        // Public II
        objectives.put(
                "Public Objectives II",
                revealedPublics.stream()
                        .filter(publicObjective -> publicObjective.getPoints() == 2)
                        .map(PublicObjectiveModel::getName)
                        .toList());

        // Secrets
        List<String> secrets = new ArrayList<>();
        for (Player player : game.getRealAndEliminatedPlayers()) {
            secrets.addAll(player.getSecretsScored().keySet().stream()
                    .map(Mapper::getSecretObjective)
                    .filter(Objects::nonNull)
                    .map(SecretObjectiveModel::getName)
                    .toList());
        }
        objectives.put("Secret Objectives", secrets);

        return objectives;
    }

    public Set<String> getModes() {
        return GameModeService.getModes(game);
    }

    public static String getPlatform() {
        return "asyncti4";
    }

    public List<PlayerStatsDashboardPayload> getPlayers() {
        return game.getRealAndEliminatedPlayers().stream()
                .map(PlayerStatsDashboardPayload::new)
                .toList();
    }

    public int getRound() {
        return game.getRound();
    }

    public int getScoreboard() {
        return game.getVp();
    }

    @Deprecated
    public long getSetupTimestamp() {
        LocalDate localDate;
        try {
            localDate = GameHelper.getCreationDateAsLocalDate(game);
        } catch (DateTimeParseException e) {
            localDate = LocalDate.now();
        }

        int gameNameHash = game.getName().hashCode();
        int hours = Math.floorMod(gameNameHash, 24);
        int minutes = Math.floorMod(gameNameHash, 60);

        int customNameHash = game.getCustomName().hashCode();
        int seconds = Math.floorMod(customNameHash, 60);

        var localDateTime = localDate.atTime(hours, minutes, seconds);
        return localDateTime.atZone(ZoneId.of("UTC")).toInstant().getEpochSecond();
    }

    public long getCreationEpochMilliseconds() {
        return game.getCreationDateTime();
    }

    public Long getEndedEpochMilliseconds() {
        if (!game.isHasEnded()) {
            return null;
        }

        return game.getEndedDate();
    }

    public Long getLastUpdatedEpochMilliseconds() {
        return game.getLastModifiedDate();
    }

    public String getSpeaker() {
        if (game.getSpeaker() == null) return null;
        return game.getSpeaker().getColor();
    }

    public long getTimestamp() {
        try {
            return Instant.ofEpochMilli(game.getLastModifiedDate()).getEpochSecond();
        } catch (DateTimeException e) {
            return Instant.now().getEpochSecond();
        }
    }

    public Long getEndedTimestamp() {
        if (!game.isHasEnded()) {
            return null;
        }
        return Instant.ofEpochMilli(game.getEndedDate()).getEpochSecond();
    }

    public String getTurn() {
        Player activePlayer = game.getActivePlayer();
        if (activePlayer == null) return null;
        return activePlayer.getColor();
    }

    public Map<String, Integer> getUnpickedStrategyCards() {
        return game.getScTradeGoods().entrySet().stream()
                .filter(e -> e.getValue() > 0) // TGs > 0
                .map(e -> Map.entry(
                        game.getStrategyCardModelByInitiative(e.getKey()), e.getValue())) // Optional(SCModel), TGs
                .filter(e -> e.getKey().isPresent())
                .map(e -> Map.entry(e.getKey().get().getName(), e.getValue())) // SCName, TGs
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (e1, e2) -> e1));
    }

    public List<String> getWinners() {
        return game.getWinners().stream().map(PlayerProperties::getUserID).toList();
    }

    public boolean isCompleted() {
        return game.getWinner().isPresent() && game.isHasEnded();
    }

    public boolean isFractureInPlay() {
        return FractureService.isFractureInPlay(game);
    }

    public boolean isHomebrew() {
        return game.hasHomebrew();
    }

    public boolean isDiscordantStarsMode() {
        return game.isDiscordantStarsMode();
    }

    public boolean isAbsolMode() {
        return game.isAbsolMode();
    }

    public boolean isFrankenGame() {
        return game.isFrankenGame();
    }

    public boolean isAllianceMode() {
        return game.isAllianceMode();
    }

    public boolean isTiglGame() {
        return game.isCompetitiveTIGLGame();
    }

    private static List<String> customObjectiveEnglishNames(Game game) {
        return game.getCustomPublicVP().keySet().stream()
                .map(CustomObjective::englishName)
                .toList();
    }
}
