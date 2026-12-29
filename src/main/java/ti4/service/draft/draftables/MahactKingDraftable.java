package ti4.service.draft.draftables;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.draft.items.MahactKingDraftItem;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.helpers.settingsFramework.menus.DraftSystemSettings;
import ti4.helpers.settingsFramework.menus.MahactKingDraftableSettings;
import ti4.helpers.settingsFramework.menus.SettingsMenu;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.draft.DraftButtonService;
import ti4.service.draft.DraftChoice;
import ti4.service.draft.DraftManager;
import ti4.service.draft.DraftMessages;
import ti4.service.draft.DraftableType;
import ti4.service.draft.PlayerSetupState;
import ti4.service.emoji.TI4Emoji;

public class MahactKingDraftable extends SinglePickDraftable {

    private List<String> draftFactions = new ArrayList<>();

    public static final DraftableType TYPE = DraftableType.of("King");

    public static String switchFactionSet(String faction) {
        return faction.contains("tf") ? faction.replace("tf", "tknova") : faction.replace("tknova", "tf");
    }

    public void initialize(
            int numFactions,
            Collection<String> allFactions,
            Collection<String> presetFactions,
            Collection<String> bannedFactions,
            String tkNovaSetupOption) {
        List<String> output = new ArrayList<>();
        for (Collection<String> factions : List.of(presetFactions, allFactions)) {
            List<String> randomOrder = new ArrayList<>(factions);
            Collections.shuffle(randomOrder, RandomHelper.current());
            for (String f : randomOrder) {
                if (output.size() == numFactions) {
                    break;
                }
                if (bannedFactions.contains(f)
                        || output.contains(f)
                        || ("onePerColor".equals(tkNovaSetupOption) && output.contains(switchFactionSet(f)))) {
                    continue;
                }
                output.add(f);
            }
        }
        draftFactions = output;
    }

    public void addFaction(String factionAlias) {
        if (factionAlias == null || factionAlias.isBlank()) {
            throw new IllegalArgumentException("factionAlias cannot be null or blank");
        }
        FactionModel faction = Mapper.getFaction(factionAlias);
        if (faction == null) {
            throw new IllegalArgumentException("Unknown faction: " + factionAlias);
        }
        if (factionAlias.contains("keleres")) {
            factionAlias = "keleresm";
        }
        if (draftFactions.contains(factionAlias)) {
            throw new IllegalArgumentException("Faction already in draft: " + factionAlias);
        }
        draftFactions.add(factionAlias);
    }

    public void removeFaction(String factionAlias) {
        if (factionAlias == null || factionAlias.isBlank()) {
            throw new IllegalArgumentException("factionAlias cannot be null or blank");
        }
        if (factionAlias.contains("keleres")) {
            factionAlias = "keleresm";
        }
        if (!draftFactions.contains(factionAlias)) {
            throw new IllegalArgumentException("Faction not in draft: " + factionAlias);
        }
        draftFactions.remove(factionAlias);
    }

    public static FactionModel getFactionByChoice(DraftChoice choice) {
        if (choice == null || choice.choiceKey() == null) return null;
        return getFactionByChoice(choice.choiceKey());
    }

    public static FactionModel getFactionByChoice(String choiceKey) {
        return Mapper.getFaction(choiceKey);
    }

    @Override
    public DraftableType getType() {
        return TYPE;
    }

    @Override
    public List<DraftChoice> getAllDraftChoices() {
        List<DraftChoice> choices = new ArrayList<>();
        for (String factionAlias : draftFactions) {
            FactionModel faction = Mapper.getFaction(factionAlias);
            if (faction == null) {
                throw new IllegalStateException("Unknown faction: " + factionAlias);
            }
            String factionName = faction.getFactionName();
            String choiceKey = factionAlias;
            String buttonText = factionName;
            String buttonEmoji = faction.getFactionEmoji();
            String unformattedName = factionName;
            String formattedName = faction.getFactionEmoji() + " **" + factionName + "**";
            DraftChoice choice = new DraftChoice(
                    TYPE,
                    choiceKey,
                    makeChoiceButton(choiceKey, buttonText, buttonEmoji),
                    formattedName,
                    unformattedName,
                    buttonEmoji);
            choices.add(choice);
        }
        return choices;
    }

    @Override
    public List<Button> getCustomChoiceButtons(List<String> restrictChoiceKeys, SupportedLanguage language) {
        List<Button> buttons = new ArrayList<>();
        if (restrictChoiceKeys == null) {
            buttons.add(Buttons.blue(makeButtonId("remaininginfo"), Msg.of("setup.draft.remaining.button"), language));
            buttons.add(Buttons.blue(makeButtonId("pickedinfo"), Msg.of("setup.draft.picked.button"), language));
            buttons.add(Buttons.blue(makeButtonId("allinfo"), Msg.of("setup.draft.all.button"), language));
        } else if (!restrictChoiceKeys.isEmpty()) {
            buttons.add(Buttons.blue(
                    makeButtonId("info_" + String.join("_", restrictChoiceKeys)),
                    Msg.of("setup.draft.available.button"),
                    language));
        }
        return buttons;
    }

    @Override
    public String handleCustomCommand(
            GenericInteractionCreateEvent event, DraftManager draftManager, String playerUserId, String buttonId) {
        List<String> informFactions;
        if ("remaininginfo".equals(buttonId)) {
            informFactions = new ArrayList<>(draftFactions);
            for (String pId : draftManager.getPlayerStates().keySet()) {
                List<DraftChoice> playerChoices =
                        draftManager.getPlayerStates().get(pId).getPicks().get(TYPE);
                if (playerChoices != null) {
                    for (DraftChoice choice : playerChoices) {
                        informFactions.remove(choice.choiceKey());
                    }
                }
            }
            if (informFactions.isEmpty()) {
                return DraftButtonService.USER_MISTAKE_PREFIX
                        + Msg.of("setup.draft.keleres.none").build(draftManager.getGame());
            } else {
                sendFactionInfo(draftManager, playerUserId, informFactions);
            }
        } else if ("pickedinfo".equals(buttonId)) {
            informFactions = new ArrayList<>();
            for (String pId : draftManager.getPlayerStates().keySet()) {
                List<DraftChoice> playerChoices =
                        draftManager.getPlayerStates().get(pId).getPicks().get(TYPE);
                if (playerChoices != null) {
                    for (DraftChoice choice : playerChoices) {
                        if (!informFactions.contains(choice.choiceKey())) {
                            informFactions.add(choice.choiceKey());
                        }
                    }
                }
            }
            if (informFactions.isEmpty()) {
                return DraftButtonService.USER_MISTAKE_PREFIX
                        + Msg.of("setup.draft.keleres.empty").build(draftManager.getGame());
            } else {
                sendFactionInfo(draftManager, playerUserId, informFactions);
            }
        } else if ("allinfo".equals(buttonId)) {
            informFactions = new ArrayList<>(draftFactions);
            sendFactionInfo(draftManager, playerUserId, informFactions);
        } else if (buttonId.startsWith("info_")) {
            String[] tokens = buttonId.substring("info_".length()).split("_");
            informFactions = List.of(tokens);
            sendFactionInfo(draftManager, playerUserId, informFactions);
        } else {
            return DraftMessages.unknownButton(draftManager, buttonId);
        }

        return null;
    }

    @Override
    public DraftChoice getNothingPickedChoice() {
        return new DraftChoice(
                TYPE,
                null,
                null,
                "No king picked",
                "No king picked",
                TI4Emoji.getRandomGoodDog().toString());
    }

    @Override
    public Consumer<Player> setupPlayer(
            DraftManager draftManager, String playerUserId, PlayerSetupState playerSetupState) {

        List<DraftChoice> playerPicks = draftManager.getPlayerPicks(playerUserId, TYPE);
        if (!playerPicks.isEmpty()) {
            String factionAlias = playerPicks.getFirst().choiceKey();
            playerSetupState.setFaction(factionAlias);
        }

        return null;
    }

    @Override
    public String save() {
        return String.join(SAVE_SEPARATOR, draftFactions);
    }

    @Override
    public void load(String data) {
        if (data == null || data.isBlank()) {
            draftFactions = new ArrayList<>();
        } else {
            String[] tokens = data.split(SAVE_SEPARATOR);
            draftFactions = new ArrayList<>();
            Collections.addAll(draftFactions, tokens);
        }
    }

    @Override
    public String validateState(DraftManager draftManager) {
        int numPlayers = draftManager.getPlayerStates().size();
        if (draftFactions.size() < numPlayers) {
            return Msg.of("setup.draft.problem.fewKings")
                    .with("count", draftFactions.size())
                    .with("players", numPlayers)
                    .build(draftManager.getGame());
        }

        // Ensure all factions in draftFactions are valid
        Set<String> distinctFactions = new HashSet<>();
        for (String factionAlias : draftFactions) {
            FactionModel faction = Mapper.getFaction(factionAlias);
            if (faction == null) {
                return Msg.of("setup.draft.problem.unknownKing")
                        .with("faction", factionAlias)
                        .build(draftManager.getGame());
            }

            if (factionAlias.contains("keleres")) {
                factionAlias = "keleres";
            }

            if (distinctFactions.contains(factionAlias)) {
                return Msg.of("setup.draft.problem.duplicateKing")
                        .with("faction", factionAlias)
                        .build(draftManager.getGame());
            }
            distinctFactions.add(factionAlias);
        }

        return super.validateState(draftManager);
    }

    @Override
    public String applySetupMenuChoices(GenericInteractionCreateEvent event, SettingsMenu menu) {
        if (!(menu instanceof DraftSystemSettings draftSystemSettings)) {
            return DraftMessages.missingSettings(event);
        }
        Game game = draftSystemSettings.getGame();
        if (game == null) {
            return DraftMessages.missingGame(event);
        }
        MahactKingDraftableSettings kingSettings = draftSystemSettings.getMahactKingDraftableSettings();
        // There may be homebrew here someday...
        // SourceSettings sourceSettings = draftSystemSettings.getSourceSettings();

        if (!game.isTwilightsFallMode()) {
            game.setupTwilightsFallMode(event);
        }
        initialize(
                kingSettings.getNumFactions().getVal(),
                MahactKingDraftItem.getAllFactions(game)
                        .map(FactionModel::getAlias)
                        .toList(),
                kingSettings.getPriFactions().getKeys(),
                kingSettings.getBanFactions().getKeys(),
                game.isTkNovaCup() ? game.getStoredValue(Constants.TK_NOVA_CUP + "_setup_option") : "");

        return null;
    }

    private static void sendFactionInfo(DraftManager draftManager, String playerUserId, List<String> informFactions) {
        if (informFactions != null && !informFactions.isEmpty()) {
            Player player = draftManager.getGame().getPlayer(playerUserId);
            List<FactionModel> factions = new ArrayList<>();
            for (String factionAlias : informFactions) {
                FactionModel faction = Mapper.getFaction(factionAlias);
                if (faction != null) {
                    factions.add(faction);
                }
            }

            List<MessageEmbed> embeds = factions.stream()
                    .map(faction -> faction.fancyEmbeds(Lang.of(player)).getFirst())
                    .toList();
            MessageHelper.sendMessageToChannelWithEmbeds(
                    player.getCardsInfoThread(),
                    Msg.of("setup.milty.queue.factions")
                            .withPlayer(player, PlayerForm.UNFOGGED)
                            .build(player),
                    embeds);
        }
    }
}
