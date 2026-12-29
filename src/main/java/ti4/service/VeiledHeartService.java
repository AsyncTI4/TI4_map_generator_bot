package ti4.service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperTwilightsFallActionCards;
import ti4.helpers.Constants;
import ti4.helpers.RandomHelper;
import ti4.helpers.Units;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.LeaderModel;
import ti4.model.Mapper;
import ti4.model.UnitModel;
import ti4.service.unit.AddUnitService;
import ti4.service.unit.RemoveUnitService;

@UtilityClass
public class VeiledHeartService {
    private static final String VEILED_CARDS = "veiledCards";

    public enum VeiledCardType {
        ABILITY,
        UNIT,
        GENOME,
        PARADIGM;

        static Optional<VeiledCardType> fromCard(String card) {
            if (Mapper.getTech(card) != null) {
                return Optional.of(ABILITY);
            }
            if (Mapper.getUnit(card) != null) {
                return Optional.of(UNIT);
            }
            LeaderModel leaderModel = Mapper.getLeader(card);
            if (leaderModel != null) {
                if (Constants.AGENT.equalsIgnoreCase(leaderModel.getType())) {
                    return Optional.of(GENOME);
                }
                if (Constants.HERO.equalsIgnoreCase(leaderModel.getType())) {
                    return Optional.of(PARADIGM);
                }
            }
            return Optional.empty();
        }

        static Optional<VeiledCardType> fromString(String str) {
            str = str.toLowerCase();
            if (str.contains("abil") || str.contains("tech")) {
                return Optional.of(ABILITY);
            }
            if (str.contains("unit") || str.contains("upgr")) {
                return Optional.of(UNIT);
            }
            if (str.contains("genome") || str.contains("agent")) {
                return Optional.of(GENOME);
            }
            if (str.contains("para") || str.contains("hero")) {
                return Optional.of(PARADIGM);
            }
            return Optional.empty();
        }

        boolean matches(String card) {
            return Optional.of(this).equals(fromCard(card));
        }

        Button toButton(String buttonId, String buttonLabel) {
            return switch (this) {
                case ABILITY -> Buttons.green(buttonId, buttonLabel);
                case UNIT -> Buttons.gray(buttonId, buttonLabel);
                case GENOME -> Buttons.blue(buttonId, buttonLabel);
                case PARADIGM -> Buttons.red(buttonId, buttonLabel);
            };
        }
    }

    public enum VeiledCardAction {
        DISCARD,
        DRAW,
        SPLICE,
        SEND,
        UNVEIL;

        static Optional<VeiledCardAction> fromString(String str) {
            str = str.toLowerCase();
            if (str.contains("discard")) {
                return Optional.of(DISCARD);
            }
            if (str.contains("draw")) {
                return Optional.of(DRAW);
            }
            if (str.contains("splice")) {
                return Optional.of(SPLICE);
            }
            if (str.contains("send")) {
                return Optional.of(SEND);
            }
            if (str.contains("unveil")) {
                return Optional.of(UNVEIL);
            }
            return Optional.empty();
        }
    }

    public static boolean canBeVeiled(Game game, String card) {
        if (!game.isVeiledHeartMode()) {
            return false;
        }
        Optional<VeiledCardType> optional_type = VeiledCardType.fromCard(card);
        if (optional_type.isEmpty()) {
            return false;
        }
        VeiledCardType type = optional_type.get();
        String deckId = switch (type) {
            case ABILITY -> game.getAbilitySpliceDeckID();
            case UNIT -> game.getUnitSpliceDeckID();
            case GENOME -> game.getGenomeSpliceDeckID();
            case PARADIGM -> game.getParadigmSpliceDeckID();
        };
        return Mapper.getDeck(deckId).getNewDeck().contains(card);
    }

    private static String getKey(Player player) {
        return VEILED_CARDS + player.getFaction();
    }

    private static String getStoredValue(Player player) {
        return player.getGame().getStoredValue(getKey(player));
    }

    private static void setStoredValue(Player player, String value) {
        player.getGame().setStoredValue(getKey(player), value);
    }

    public static void addVeiledCard(Player player, String card) {
        setStoredValue(player, getStoredValue(player) + card + "_");
    }

    public static void removeVeiledCard(Player player, String card) {
        setStoredValue(player, getStoredValue(player).replace(card + "_", ""));
    }

    private static Stream<String> getVeiledCards(Player player) {
        return Arrays.stream(getStoredValue(player).split("_")).filter(card -> card.length() > 1);
    }

    private static Stream<String> getVeiledCards(VeiledCardType type, Player player) {
        return getVeiledCards(player).filter(type::matches);
    }

    private static List<String> getVeiledCards(Game game, VeiledCardType type) {
        List<String> veiledCards = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            veiledCards.addAll(getVeiledCards(type, player).toList());
        }
        return veiledCards;
    }

    public static int countVeiledCards(Player player) {
        return (int) getVeiledCards(player).count();
    }

    public static int countVeiledCards(VeiledCardType type, Player player) {
        return (int) getVeiledCards(type, player).count();
    }

    public static int countVeiledCards(Game game, String typeStr) {
        return VeiledCardType.fromString(typeStr)
                .map(type -> getVeiledCards(game, type).size())
                .orElse(0);
    }

    private static Map<VeiledCardType, List<String>> getVeiledCardsByType(Player player) {
        Map<VeiledCardType, List<String>> veiledCardsByType = new HashMap<>();
        for (VeiledCardType cardType : VeiledCardType.values()) {
            veiledCardsByType.put(cardType, new ArrayList<>());
        }

        getVeiledCards(player)
                .forEach(card -> VeiledCardType.fromCard(card)
                        .ifPresent(type -> veiledCardsByType.get(type).add(card)));
        return veiledCardsByType;
    }

    public static boolean hasVeiledCard(Player player, String card) {
        return getVeiledCards(player).anyMatch(card::equals);
    }

    private static boolean hasVeiledCard(VeiledCardType type, Player player) {
        return getVeiledCards(player).anyMatch(type::matches);
    }

    public static List<Button> getVeiledDiscardButtonsForRedDeploy(Player player) {
        return Stream.of(VeiledCardType.ABILITY, VeiledCardType.GENOME)
                .filter(type -> hasVeiledCard(type, player))
                .map(type -> type.toButton(
                        "veiled_discard_" + type,
                        Msg.of("common.veiled.type.button")
                                .with("type", typeArg(type))
                                .build(player)))
                .toList();
    }

    private static List<Button> getButtonsForChoosingForeignVeiledCard(
            VeiledCardType type, Player activePlayer, Player targetPlayer, String buttonIdFormat) {
        List<Button> buttons = new ArrayList<>();
        List<String> veiledCards =
                new ArrayList<>(getVeiledCards(type, targetPlayer).toList());

        if (veiledCards.isEmpty()) {
            return buttons;
        }
        if (veiledCards.size() == 1) {
            buttons.add(Buttons.gray(
                    String.format(buttonIdFormat, veiledCards.getFirst()),
                    Msg.of("common.veiled.foreign.button").with("type", typeArg(type)),
                    Lang.of(activePlayer)));
            return buttons;
        }

        Collections.shuffle(veiledCards, RandomHelper.current());

        StringBuilder msgForTarget = new StringBuilder(Msg.of("common.veiled.foreign.sent")
                .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                .build(targetPlayer));
        int i = 1;
        for (String veiledCard : veiledCards) {
            buttons.add(Buttons.red(
                    String.format(buttonIdFormat, veiledCard),
                    Msg.of("common.veiled.foreign.numbered.button")
                            .with("type", typeArg(type))
                            .with("number", i),
                    Lang.of(activePlayer)));
            msgForTarget
                    .append("\n")
                    .append(Msg.of("common.veiled.foreign.line")
                            .with("type", typeArg(type))
                            .with("number", i)
                            .with("card", getRepresentation(type, veiledCard, Lang.of(activePlayer)))
                            .build(targetPlayer));
            i++;
        }
        MessageHelper.sendMessageToChannel(targetPlayer.getCardsInfoThread(), msgForTarget.toString());
        return buttons;
    }

    public static List<Button> getVeiledDiscardButtonsForGenophage(Player activePlayer, Player targetPlayer) {
        return getButtonsForChoosingForeignVeiledCard(
                VeiledCardType.GENOME,
                activePlayer,
                targetPlayer,
                "veiled_discard_genome_%s_" + targetPlayer.getFaction());
    }

    public static List<Button> getVeiledPurgeButtonsForLawsHero(Player activePlayer, Player targetPlayer) {
        return getButtonsForChoosingForeignVeiledCard(
                VeiledCardType.ABILITY,
                activePlayer,
                targetPlayer,
                "lawsHeroStep3_" + targetPlayer.getFaction() + "_%s");
    }

    public static List<Button> getVeiledStealButtonsForPoisonHero(Player activePlayer, Player targetPlayer) {
        return getButtonsForChoosingForeignVeiledCard(
                VeiledCardType.ABILITY,
                activePlayer,
                targetPlayer,
                "poisonHeroStep3_" + targetPlayer.getFaction() + "_%s");
    }

    public static List<Button> getVeiledGiveButtonsForCoerce(Player sender, Player recipient) {
        return getVeiledCards(VeiledCardType.ABILITY, sender)
                .map(veiledAbility -> Buttons.red(
                        sender.factionButtonChecker() + "coerceStep3_" + recipient.getFaction() + "_" + veiledAbility,
                        getRepresentation(VeiledCardType.ABILITY, veiledAbility, Lang.of(sender))))
                .toList();
    }

    public static List<Button> getVeiledGiveButtonsForTranspose(Player activePlayer, Player targetPlayer) {
        return getVeiledCards(VeiledCardType.ABILITY, activePlayer)
                .map(veiledAbility -> Buttons.red(
                        "transposeStep3_" + targetPlayer.getFaction() + "_" + veiledAbility,
                        getRepresentation(VeiledCardType.ABILITY, veiledAbility, Lang.of(activePlayer))))
                .toList();
    }

    public static List<Button> getVeiledTakeButtonsForTranspose(
            Player activePlayer, Player targetPlayer, String abilityToGive) {
        return getButtonsForChoosingForeignVeiledCard(
                VeiledCardType.ABILITY,
                activePlayer,
                targetPlayer,
                "transposeStep4_" + targetPlayer.getFaction() + "_" + abilityToGive + "_%s");
    }

    private static String getRepresentation(VeiledCardType type, String card, SupportedLanguage language) {
        return switch (type) {
            case ABILITY -> Mapper.getTech(card).localizedName(language);
            case UNIT -> Mapper.getUnit(card).localizedName(language);
            case GENOME, PARADIGM -> Mapper.getLeader(card).localizedName(language);
        };
    }

    private static MessageEmbed getRepresentationEmbed(VeiledCardType type, String card, SupportedLanguage language) {
        return switch (type) {
            case ABILITY -> Mapper.getTech(card).getRepresentationEmbed(false, false, language);
            case UNIT -> Mapper.getUnit(card).getRepresentationEmbed(false, language);
            case GENOME, PARADIGM ->
                Mapper.getLeader(card).getRepresentationEmbed(false, true, false, false, true, language);
        };
    }

    public static void sendVeiledButtons(VeiledCardAction action, Player player) {
        for (VeiledCardType type : VeiledCardType.values()) {
            sendVeiledButtons(action, type, player);
        }
    }

    public static void sendVeiledButtons(VeiledCardAction action, String typeStr, Player player) {
        VeiledCardType.fromString(typeStr).ifPresent(type -> sendVeiledButtons(action, type, player));
    }

    private static void sendVeiledButtons(VeiledCardAction action, VeiledCardType type, Player player) {
        String buttonIdPrefix = "veiled_" + action + "_" + type + "_";
        List<Button> buttons = new ArrayList<>(getVeiledCards(type, player)
                .map(card -> type.toButton(buttonIdPrefix + card, getRepresentation(type, card, Lang.of(player))))
                .toList());
        if (buttons.isEmpty()) {
            return;
        }
        buttons.add(Buttons.doneRedDeleteButtons(Lang.of(player)));
        MessageHelper.sendMessageToChannelWithButtons(
                player.getCardsInfoThread(),
                Msg.of("common.veiled.choose")
                        .withPlayer(player)
                        .with("type", typeArg(type))
                        .with("action", actionArg(action))
                        .build(player),
                buttons);
    }

    @ButtonHandler("veiled")
    public static void veiledButton(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String[] splitID = buttonID.split("_");
        String actionString = splitID[1];
        String typeString = splitID[2];
        String card = splitID.length > 3 ? splitID[3] : "";
        Player targetPlayer = splitID.length > 4 ? game.getPlayerFromColorOrFaction(splitID[4]) : null;
        Stream.of(VeiledCardAction.values())
                .filter(action -> actionString.equalsIgnoreCase(action.toString()))
                .findAny()
                .ifPresent(action -> Stream.of(VeiledCardType.values())
                        .filter(type -> typeString.equalsIgnoreCase(type.toString()))
                        .findAny()
                        .ifPresent(type -> {
                            if (card.isEmpty()) {
                                sendVeiledButtons(action, type, player);
                            } else if (targetPlayer == null) {
                                doAction(action, type, player, card);
                            } else {
                                doAction(action, type, player, card, targetPlayer);
                            }
                        }));
        ButtonHelper.deleteMessage(event);
    }

    private static Stream<String> getUnveiledDuplicateUnits(Player player, String asyncId) {
        return player.getUnitsByAsyncID(asyncId).stream()
                .map(UnitModel::getAlias)
                .filter(unit -> unit.contains("tf-") || unit.contains("tk-"));
    }

    private static Stream<String> getVeiledDuplicateUnits(Player player, String asyncId) {
        return getVeiledCards(VeiledCardType.UNIT, player)
                .filter(unit -> asyncId.equalsIgnoreCase(Mapper.getUnit(unit).getAsyncId()));
    }

    @ButtonHandler("keepVeiledUnit_")
    public static void keepVeiledUnit(Game game, Player player, String buttonID, ButtonInteractionEvent event) {
        String unitToKeep = buttonID.split("_")[1];
        String asyncId = Mapper.getUnit(unitToKeep).getAsyncId().toLowerCase();

        getVeiledDuplicateUnits(player, asyncId)
                .filter(unit -> !unitToKeep.equals(unit))
                .forEach(unit -> doAction(VeiledCardAction.DISCARD, VeiledCardType.UNIT, player, unit));

        List<String> unitsToRemove = getUnveiledDuplicateUnits(player, asyncId)
                .filter(unit -> !unitToKeep.equals(unit))
                .toList();
        for (String unit : unitsToRemove) {
            player.removeOwnedUnitByID(unit);
            MessageHelper.sendMessageToChannelWithEmbed(
                    player.getCorrectChannel(),
                    Msg.of("common.veiled.unitDiscarded")
                            .with("player", player.getFactionNameOrColor())
                            .with("unit", Mapper.getUnit(unit).localizedName(Lang.of(player)))
                            .build(player),
                    Mapper.getUnit(unit).getRepresentationEmbed(false, Lang.of(player)));
        }
        if (!unitsToRemove.isEmpty()) {
            String replacementUnit = Mapper.getUnit(unitToKeep).getBaseType();
            player.addOwnedUnitByID(replacementUnit);
        }
        ButtonHelper.deleteMessage(event);
    }

    private static void handleDuplicateUnits(Player player, String newUnit) {
        String asyncId = Mapper.getUnit(newUnit).getAsyncId().toLowerCase();
        if ("fs".equals(asyncId) || "mf".equals(asyncId)) {
            // Duplicates are allowed for flagships & mechs
            return;
        }

        List<Button> keepButtons = new ArrayList<>();
        keepButtons.addAll(getUnveiledDuplicateUnits(player, asyncId)
                .map(unit -> Buttons.blue("keepVeiledUnit_" + unit, keepLabel(player, unit, "unveiled")))
                .toList());
        keepButtons.addAll(getVeiledDuplicateUnits(player, asyncId)
                .map(unit -> Buttons.red("keepVeiledUnit_" + unit, keepLabel(player, unit, "veiled")))
                .toList());
        if (keepButtons.isEmpty()) {
            // No duplicates found
            return;
        }

        String msgPrivate = Msg.of("common.veiled.duplicate.private")
                .withPlayer(player)
                .with("unit", Mapper.getUnit(newUnit).localizedName(Lang.of(player)))
                .with("count", keepButtons.size())
                .build(player);
        String msgPublic = Msg.of("common.veiled.duplicate.public")
                .with("player", player.getFactionNameOrColor())
                .with("count", keepButtons.size())
                .build(player);

        keepButtons.add(Buttons.green("keepVeiledUnit_" + newUnit, keepLabel(player, newUnit, "new")));

        MessageHelper.sendMessageToChannel(player.getCardsInfoThread(), msgPrivate, keepButtons);
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msgPublic);
    }

    public static void doSilentAction(VeiledCardAction action, VeiledCardType type, Player player, String card) {
        switch (action) {
            case SPLICE, DRAW -> {
                if (type == VeiledCardType.UNIT) {
                    handleDuplicateUnits(player, card);
                }
                addVeiledCard(player, card);
            }
            case DISCARD -> removeVeiledCard(player, card);
            case UNVEIL -> {
                switch (type) {
                    case ABILITY -> player.addTech(card);
                    case GENOME, PARADIGM -> {
                        player.addLeader(card);
                        player.getLeaderByID(card).ifPresent(leader -> leader.setLocked(false));
                    }
                    case UNIT -> {
                        UnitModel unitModel = Mapper.getUnit(card);
                        String asyncId = unitModel.getAsyncId();
                        if (!"fs".equalsIgnoreCase(asyncId) && !"mf".equalsIgnoreCase(asyncId)) {
                            List<UnitModel> unitsToRemove = player.getUnitsByAsyncID(asyncId).stream()
                                    .filter(unit -> unit.getFaction().isEmpty()
                                            || unit.getUpgradesFromUnitId().isEmpty())
                                    .toList();
                            for (UnitModel u : unitsToRemove) {
                                if (u.getAlias().contains("tf-") || u.getAlias().contains("tk-")) {
                                    List<Button> buttons = new ArrayList<>();
                                    buttons.add(Buttons.green(
                                            "keepUnit_" + u.getAlias(),
                                            Msg.of("common.twilightsFall.keepUnit.button")
                                                    .with("unit", u.localizedName(Lang.of(player))),
                                            Lang.of(player)));
                                    buttons.add(Buttons.red(
                                            "deleteButtons",
                                            Msg.of("common.keepNewUnit.button"),
                                            Lang.of(player.getGame())));
                                    MessageHelper.sendMessageToChannel(
                                            player.getCorrectChannel(),
                                            Msg.of("common.veiled.lostUpgrade")
                                                    .withPlayer(player)
                                                    .with("unit", u.getNameRepresentation(null, Lang.of(player)))
                                                    .build(player),
                                            buttons);
                                }
                                if ("tf-floatingfactory".equalsIgnoreCase(u.getAlias())) {
                                    Game game = player.getGame();
                                    for (Tile tile : ButtonHelper.getTilesOfPlayersSpecificUnits(
                                            game, player, Units.UnitType.Spacedock)) {
                                        for (UnitHolder uh : tile.getPlanetUnitHolders()) {
                                            if (uh.getUnitCount(Units.UnitType.Spacedock, player) > 0) {
                                                RemoveUnitService.removeUnit(
                                                        null,
                                                        tile,
                                                        game,
                                                        player,
                                                        uh,
                                                        Units.UnitType.Spacedock,
                                                        1,
                                                        false);
                                                AddUnitService.addUnits(null, tile, game, player.getColor(), "sd");
                                            }
                                        }
                                    }
                                    MessageHelper.sendMessageToChannel(
                                            player.getCorrectChannel(),
                                            Msg.of("common.twilightsFall.floatingFactory.moved")
                                                    .withPlayer(player)
                                                    .build(player));
                                }
                                player.removeOwnedUnitByID(u.getId());
                            }
                        }
                        player.addOwnedUnitByID(card);
                    }
                }
                removeVeiledCard(player, card);
            }
        }
    }

    public static void doAction(String actionStr, Player player, String card) {
        VeiledCardAction.fromString(actionStr).ifPresent(action -> doAction(action, player, card));
    }

    public static void doAction(VeiledCardAction action, Player player, String card) {
        VeiledCardType.fromCard(card).ifPresent(type -> doAction(action, type, player, card));
    }

    public static void doAction(VeiledCardAction action, String typeStr, Player player, String card) {
        VeiledCardType.fromString(typeStr).ifPresent(type -> doAction(action, type, player, card));
    }

    public static void doAction(VeiledCardAction action, VeiledCardType type, Player player, String card) {
        String msg;
        switch (action) {
            case SPLICE -> msg = veiledMsg("common.veiled.spliced", type, player);
            case DRAW -> msg = veiledMsg("common.veiled.drawn", type, player);
            case DISCARD -> msg = veiledMsg("common.veiled.discarded", type, player);
            case UNVEIL -> {
                msg = Msg.of("common.veiled.unveiled")
                        .withPlayer(player)
                        .with("type", typeArg(type))
                        .with("card", getRepresentation(type, card, Lang.of(player)))
                        .build(player);
                MessageHelper.sendMessageToChannelWithEmbed(
                        player.getCorrectChannel(), msg, getRepresentationEmbed(type, card, Lang.of(player)));
                doSilentAction(action, type, player, card);
                return;
            }
            default ->
                msg = Msg.of("common.veiled.failed")
                        .withPlayer(player)
                        .with("type", typeArg(type))
                        .with("action", actionArg(action))
                        .build(player);
        }
        MessageHelper.sendMessageToChannel(player.getCorrectChannel(), msg);

        doSilentAction(action, type, player, card);
    }

    public static void doAction(
            VeiledCardAction action, VeiledCardType type, Player activePlayer, String card, Player targetPlayer) {
        doAction(action, type, targetPlayer, card);
        MessageHelper.sendMessageToChannel(
                activePlayer.getCorrectChannel(),
                Msg.of("common.veiled.forced.public")
                        .withPlayer(activePlayer)
                        .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION))
                        .with("type", typeArg(type))
                        .with("action", actionArg(action))
                        .build(activePlayer));
        MessageHelper.sendMessageToChannelWithEmbed(
                targetPlayer.getCardsInfoThread(),
                Msg.of("common.veiled.forced.private")
                        .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                        .with("type", typeArg(type))
                        .with("action", actionArg(action))
                        .with("card", getRepresentation(type, card, Lang.of(activePlayer)))
                        .build(targetPlayer),
                getRepresentationEmbed(type, card, Lang.of(activePlayer)));
    }

    public static void doManipulate(String typeStr, Player activePlayer, String card, Player targetPlayer) {
        VeiledCardType.fromString(typeStr).ifPresent(type -> {
            doSilentAction(VeiledCardAction.SPLICE, type, targetPlayer, card);

            String msgPublic = veiledMsg("common.veiled.manipulate.public", type, targetPlayer);
            String msgForActivePlayer = Msg.of("common.veiled.manipulate.active")
                    .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING))
                    .with("type", typeArg(type))
                    .with("card", getRepresentation(type, card, Lang.of(activePlayer)))
                    .build(activePlayer);
            String msgForTargetPlayer = Msg.of("common.veiled.manipulate.target")
                    .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                    .with("type", typeArg(type))
                    .with("card", getRepresentation(type, card, Lang.of(activePlayer)))
                    .build(targetPlayer);

            MessageHelper.sendMessageToChannel(activePlayer.getCorrectChannel(), msgPublic);
            MessageHelper.sendMessageToChannel(activePlayer.getCardsInfoThread(), msgForActivePlayer);
            MessageHelper.sendMessageToChannelWithEmbed(
                    targetPlayer.getCardsInfoThread(),
                    msgForTargetPlayer,
                    getRepresentationEmbed(type, card, Lang.of(activePlayer)));
        });
    }

    public static void doCoerce(Player sender, Player recipient, String ability) {
        VeiledCardType type = VeiledCardType.ABILITY;
        boolean givingVeiled = !sender.hasTech(ability);

        sender.removeTech(ability);
        removeVeiledCard(sender, ability);
        addVeiledCard(recipient, ability);

        String msgPublic = Msg.of("common.veiled.coerce.public")
                .withPlayer(recipient)
                .with("target", Arg.player(sender, PlayerForm.REPRESENTATION))
                .with("ability", abilityArg(type, ability, givingVeiled, Lang.of(sender)))
                .with("veiled", Arg.yesNo(givingVeiled))
                .build(sender);
        String msgForSender = Msg.of("common.veiled.coerce.sender")
                .with("ability", getRepresentation(type, ability, Lang.of(sender)))
                .withPlayer(recipient, PlayerForm.REPRESENTATION_NO_PING)
                .build(sender);
        String msgForRecipient = Msg.of("common.veiled.coerce.recipient")
                .withPlayer(sender, PlayerForm.REPRESENTATION_NO_PING)
                .with("ability", getRepresentation(type, ability, Lang.of(sender)))
                .build(recipient);

        MessageHelper.sendMessageToChannel(sender.getCorrectChannel(), msgPublic);
        MessageHelper.sendMessageToChannel(sender.getCardsInfoThread(), msgForSender);
        MessageHelper.sendMessageToChannelWithEmbed(
                recipient.getCardsInfoThread(),
                msgForRecipient,
                getRepresentationEmbed(type, ability, Lang.of(sender)));

        if (!givingVeiled) {
            ButtonHelperTwilightsFallActionCards.checkForSingularityTransfer(sender, recipient, ability);
        }
    }

    public static void doTranspose(
            Player activePlayer, Player targetPlayer, String abilityToGive, String abilityToTake) {
        VeiledCardType type = VeiledCardType.ABILITY;
        boolean givingVeiled = !activePlayer.hasTech(abilityToGive);
        boolean takingVeiled = !targetPlayer.hasTech(abilityToTake);

        activePlayer.removeTech(abilityToGive);
        removeVeiledCard(activePlayer, abilityToGive);
        addVeiledCard(targetPlayer, abilityToGive);

        targetPlayer.removeTech(abilityToTake);
        removeVeiledCard(targetPlayer, abilityToTake);
        addVeiledCard(activePlayer, abilityToTake);

        String msgPublic = Msg.of("common.veiled.transpose.public")
                .withPlayer(activePlayer)
                .with("given", abilityArg(type, abilityToGive, givingVeiled, Lang.of(activePlayer)))
                .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION))
                .with("taken", abilityArg(type, abilityToTake, takingVeiled, Lang.of(activePlayer)))
                .with("targetName", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING))
                .with(
                        "outcome",
                        transposeOutcome(
                                activePlayer,
                                targetPlayer,
                                getRepresentation(type, abilityToGive, Lang.of(activePlayer)),
                                getRepresentation(type, abilityToTake, Lang.of(activePlayer)),
                                givingVeiled,
                                takingVeiled))
                .build(activePlayer);

        String msgForActivePlayer = Msg.of("common.veiled.transpose.active")
                .with("given", getRepresentation(type, abilityToGive, Lang.of(activePlayer)))
                .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING))
                .with("taken", getRepresentation(type, abilityToTake, Lang.of(activePlayer)))
                .build(activePlayer);
        String msgForTargetPlayer = Msg.of("common.veiled.transpose.target")
                .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                .with("taken", getRepresentation(type, abilityToTake, Lang.of(activePlayer)))
                .with("given", getRepresentation(type, abilityToGive, Lang.of(activePlayer)))
                .build(targetPlayer);

        MessageHelper.sendMessageToChannel(activePlayer.getCorrectChannel(), msgPublic);
        MessageHelper.sendMessageToChannelWithEmbed(
                activePlayer.getCardsInfoThread(),
                msgForActivePlayer,
                getRepresentationEmbed(type, abilityToTake, Lang.of(activePlayer)));
        MessageHelper.sendMessageToChannelWithEmbed(
                targetPlayer.getCardsInfoThread(),
                msgForTargetPlayer,
                getRepresentationEmbed(type, abilityToGive, Lang.of(activePlayer)));

        if (!givingVeiled) {
            ButtonHelperTwilightsFallActionCards.checkForSingularityTransfer(activePlayer, targetPlayer, abilityToGive);
        }
        if (!takingVeiled) {
            ButtonHelperTwilightsFallActionCards.checkForSingularityTransfer(targetPlayer, activePlayer, abilityToTake);
        }
    }

    public static void checkForAssigningTelepathic(Game game, Player player) {
        String card = "tf-telepathic";
        if (!hasVeiledCard(player, card)) {
            return;
        }
        String msg = Msg.of("common.veiled.telepathic.offer").withPlayer(player).build(player);
        PrePlayService.sendPrePlayButtons(
                player, card, msg, Msg.of("common.veiled.telepathic.button").build(player));
    }

    public static void resolveTelepathicPreset(Game game, Player player) {
        String card = "tf-telepathic";
        if (hasVeiledCard(player, card) && PrePlayService.isAssigned(game, card)) {
            doAction(VeiledHeartService.VeiledCardAction.UNVEIL, VeiledCardType.ABILITY, player, card);
            PrePlayService.unassign(game, card);
        }
        if (player.hasTech(card)) {
            game.setStoredValue("TFTelepathicHolder", player.getFaction());
        }
    }

    private static String typeArg(VeiledCardType type) {
        return type.name().toLowerCase(Locale.ROOT);
    }

    private static String actionArg(VeiledCardAction action) {
        return action.name().toLowerCase(Locale.ROOT);
    }

    private static String veiledMsg(String key, VeiledCardType type, Player player) {
        return Msg.of(key).withPlayer(player).with("type", typeArg(type)).build(player);
    }

    private static String keepLabel(Player player, String unit, String state) {
        return Msg.of("common.veiled.keep.button")
                .with("unit", Mapper.getUnit(unit).localizedName(Lang.of(player)))
                .with("state", state)
                .build(player);
    }

    private static Msg abilityArg(VeiledCardType type, String ability, boolean veiled, SupportedLanguage language) {
        if (veiled) {
            return Msg.of("common.veiled.ability.hidden");
        }
        return Msg.of("common.veiled.ability.named").with("ability", getRepresentation(type, ability, language));
    }

    private static Msg transposeOutcome(
            Player activePlayer,
            Player targetPlayer,
            String given,
            String taken,
            boolean givingVeiled,
            boolean takingVeiled) {
        if (givingVeiled && takingVeiled) {
            return Msg.of("common.veiled.transpose.bothVeiled");
        }
        if (givingVeiled || takingVeiled) {
            return Msg.of(
                            givingVeiled
                                    ? "common.veiled.transpose.takenRevealed"
                                    : "common.veiled.transpose.givenRevealed")
                    .withPlayer(activePlayer, PlayerForm.REPRESENTATION_NO_PING)
                    .with("target", Arg.player(targetPlayer, PlayerForm.REPRESENTATION_NO_PING))
                    .with("ability", givingVeiled ? taken : given);
        }
        return Msg.of("common.veiled.transpose.bothRevealed");
    }
}
