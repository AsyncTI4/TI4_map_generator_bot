package ti4.service.player;

import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.FoWHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.model.StrategyCardModel;
import ti4.service.emoji.ColorEmojis;
import ti4.service.emoji.ExploreEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.RiftSetModeService;
import ti4.service.leader.CommanderUnlockCheckService;
import ti4.service.megagame.MegagameGroupService;
import ti4.spring.service.gameevent.GameEventService;
import ti4.spring.service.gameevent.GameEventType;

@UtilityClass
public class PlayerStatsService {

    private static void appendStat(StringBuilder sb, Game game, Msg label, Object value) {
        sb.append("> ")
                .append(statLabel(game, label))
                .append(": `")
                .append(value)
                .append("`\n");
    }

    private static String statLabel(Game game, Msg label) {
        return Texts.getBean().render(label, Lang.of(game), game);
    }

    private static String flag(Game game, boolean value) {
        return Texts.getBean()
                .render(Msg.of("cardsinfo.stats.flag").with("value", Boolean.toString(value)), Lang.of(game), game);
    }

    public String getPlayersCurrentStatsText(Player player, Game game) {
        StringBuilder sb = new StringBuilder(Texts.getBean()
                .render(
                        Msg.of("cardsinfo.stats.header").with("player", player.getRepresentationNoPing()),
                        Lang.of(game),
                        game));

        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.vp")))
                .append(": ")
                .append(player.getTotalVictoryPoints());
        sb.append("      ").append(MiscEmojis.getTGorNomadCoinEmoji(game)).append(player.getTg());
        sb.append("      ")
                .append(MiscEmojis.comm)
                .append(player.getCommodities())
                .append('/')
                .append(player.getCommoditiesTotal());

        sb.append("      ").append(ExploreEmojis.CFrag).append(player.getCrf());
        sb.append("   ").append(ExploreEmojis.IFrag).append(player.getIrf());
        sb.append("   ").append(ExploreEmojis.HFrag).append(player.getHrf());
        sb.append("   ").append(ExploreEmojis.UFrag).append(player.getUrf());

        sb.append('\n');
        appendStat(sb, game, Msg.of("cardsinfo.stats.base"), player.getCommoditiesBase());
        appendStat(sb, game, Msg.of("cardsinfo.stats.bonus"), player.getCommoditiesBonus());
        appendStat(sb, game, Msg.of("cardsinfo.stats.old"), player.getCommoditiesTotal(true));
        appendStat(sb, game, Msg.of("cardsinfo.stats.tokens"), player.getCCRepresentation());
        appendStat(sb, game, Msg.of("cardsinfo.stats.strategies"), player.getSCs());
        appendStat(sb, game, Msg.of("cardsinfo.stats.unfollowed"), player.getUnfollowedSCs());
        appendStat(sb, game, Msg.of("cardsinfo.stats.debt"), player.getAllDebtTokens());
        appendStat(
                sb,
                game,
                Msg.of("cardsinfo.stats.speaker"),
                flag(game, game.getSpeakerUserID().equals(player.getUserID())));
        appendStat(sb, game, Msg.of("cardsinfo.stats.passed"), flag(game, player.isPassed()));
        appendStat(sb, game, Msg.of("cardsinfo.stats.dummy"), flag(game, player.isDummy()));
        appendStat(sb, game, Msg.of("cardsinfo.stats.npc"), flag(game, player.isNpc()));
        appendStat(sb, game, Msg.of("cardsinfo.stats.emoji"), player.getFactionEmoji());
        appendStat(sb, game, Msg.of("cardsinfo.stats.name"), player.getDisplayName());
        appendStat(sb, game, Msg.of("cardsinfo.stats.anchor"), player.getPlayerStatsAnchorPosition());

        Tile homeSystemTile = player.getHomeSystemTile();
        if (homeSystemTile != null) {
            sb.append("> ")
                    .append(statLabel(game, Msg.of("cardsinfo.stats.home")))
                    .append(":  `")
                    .append(homeSystemTile.getPosition())
                    .append("`\n");
        }

        appendStat(sb, game, Msg.of("cardsinfo.stats.abilities"), player.getAbilities());
        appendStat(sb, game, Msg.of("cardsinfo.stats.planets"), player.getPlanets());
        appendStat(sb, game, Msg.of("cardsinfo.stats.tech"), player.getTechs());
        appendStat(sb, game, Msg.of("cardsinfo.stats.factionTech"), player.getFactionTechs());
        appendStat(sb, game, Msg.of("cardsinfo.stats.fragments"), player.getFragments());
        appendStat(sb, game, Msg.of("cardsinfo.stats.relics"), player.getRelics());
        if (player.getBreakthroughIDs().isEmpty()) {
            appendStat(
                    sb, game, Msg.of("cardsinfo.stats.breakthrough"), statLabel(game, Msg.of("cardsinfo.stats.none")));
        } else {
            appendStat(sb, game, Msg.of("cardsinfo.stats.breakthrough"), player.getBreakthroughIDs());
        }
        appendStat(sb, game, Msg.of("cardsinfo.stats.imperia"), player.getMahactCC());
        appendStat(sb, game, Msg.of("cardsinfo.stats.leaders"), player.getLeaderIDs());
        appendStat(sb, game, Msg.of("cardsinfo.stats.ownedNotes"), player.getPromissoryNotesOwned());
        appendStat(sb, game, Msg.of("cardsinfo.stats.playedNotes"), player.getPromissoryNotesInPlayArea());
        appendStat(sb, game, Msg.of("cardsinfo.stats.units"), player.getUnitsOwned());
        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.allies")))
                .append(": ")
                .append(player.getAllianceMembers().replace(player.getFaction(), ""))
                .append('\n');
        appendStat(
                sb,
                game,
                Msg.of("cardsinfo.stats.followed"),
                player.getFollowedSCs().toString());
        appendStat(sb, game, Msg.of("cardsinfo.stats.expected"), (player.getExpectedHitsTimes10() / 10.0));
        appendStat(sb, game, Msg.of("cardsinfo.stats.actual"), player.getActualHits());
        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.value")))
                .append(": ")
                .append(MiscEmojis.resources)
                .append('`')
                .append(player.getTotalResourceValueOfUnits("both"))
                .append("`\n");
        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.hp")))
                .append(": ")
                .append("🩷")
                .append('`')
                .append(player.getTotalHPValueOfUnits("both"))
                .append("`\n");
        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.combat")))
                .append(": ")
                .append("💥")
                .append('`')
                .append(player.getTotalCombatValueOfUnits("both"))
                .append("`\n");
        sb.append("> ")
                .append(statLabel(game, Msg.of("cardsinfo.stats.ability")))
                .append(": ")
                .append(TechEmojis.UnitUpgradeTech)
                .append('`')
                .append(player.getTotalUnitAbilityValueOfUnits())
                .append("`\n");
        appendStat(sb, game, Msg.of("cardsinfo.stats.decal"), player.getDecalName());
        sb.append('\n');
        return sb.toString();
    }

    public static boolean pickSC(
            GenericInteractionCreateEvent event, Game game, Player player, OptionMapping optionSC) {
        if (optionSC == null) {
            return false;
        }
        int scNumber = optionSC.getAsInt();
        return secondHalfOfPickSC(event, game, player, scNumber);
    }

    public static boolean secondHalfOfPickSC(
            GenericInteractionCreateEvent event, Game game, Player player, int scNumber) {
        Map<Integer, Integer> strategyCardToTradeGoodCount = game.getScTradeGoods();
        if (player.getColor() == null || "null".equals(player.getColor()) || player.getFaction() == null) {
            MessageHelper.sendMessageToChannel((MessageChannel) event.getChannel(), Msg.of("scs.pick.faction"), game);
            return false;
        }
        if (!strategyCardToTradeGoodCount.containsKey(scNumber)) {
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    Msg.of("scs.pick.valid")
                            .with("cards", strategyCardToTradeGoodCount.keySet().toString()),
                    game);
            return false;
        }

        Map<String, Player> players = game.getPlayers();
        for (Player playerStats : players.values()) {
            if (playerStats.getSCs().contains(scNumber)) {
                MessageHelper.sendMessageToChannel(
                        (MessageChannel) event.getChannel(),
                        Msg.of("scs.pick.busy").with("card", game.getSCName(scNumber, Lang.of(game))),
                        game);
                return false;
            }
            if (scNumber == 9 && !RiftSetModeService.canPickSacrifice(player, game)) {
                return false;
            }
        }
        if (MegagameGroupService.isActive(game) && !MegagameGroupService.sameGroup(game, player, scNumber)) {
            MessageHelper.sendMessageToChannel(
                    (MessageChannel) event.getChannel(),
                    Msg.of("scs.pick.group")
                            .with("card", game.getSCName(scNumber, Lang.of(game)))
                            .with("number", scNumber),
                    game);
            return false;
        }

        player.addSC(scNumber);
        GameEventService.commit(game, GameEventType.SC_PICKED, player, Map.of("scNumber", scNumber));
        SupportedLanguage gameLanguage = Lang.of(game);
        SupportedLanguage channelLanguage = Lang.forCorrectChannel(player);
        if (game.isFowMode()) {
            String messageToSend = Texts.getBean()
                    .render(
                            Msg.of("scs.pick.chosen")
                                    .with("player", ColorEmojis.getColorEmojiWithName(player.getColor()))
                                    .with("card", game.getSCName(scNumber, gameLanguage)),
                            gameLanguage,
                            game);
            FoWHelper.pingAllPlayersWithFullStats(game, event, player, messageToSend);
        }

        StrategyCardModel scModel =
                game.getStrategyCardModelByInitiative(scNumber).orElse(null);

        // WARNING IF PICKING TRADE WHEN PLAYER DOES NOT HAVE THEIR TRADE AGREEMENT
        if (!game.isTwilightsFallMode()
                && scModel.usesAutomationForSCID("pok5trade")
                && !player.getPromissoryNotes().containsKey(player.getColor() + "_ta")) {
            MessageHelper.sendMessageToChannel(
                    player.getCardsInfoThread(),
                    Msg.of("scs.pick.agreement")
                            .with("player", player.getRepresentationUnfogged())
                            .with("card", scModel.localizedName(Lang.of(player))),
                    game);
        }

        Integer tgCount = strategyCardToTradeGoodCount.get(scNumber);
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                Msg.of("scs.pick.chosen")
                        .with("player", player.getRepresentationUnfogged())
                        .with("card", scModel.getEmojiWordRepresentation(channelLanguage)),
                game);
        if (tgCount != null && tgCount != 0) {
            int tg = player.getTg();
            if (player.hasTech("tf-futurepath")) {
                tgCount *= 3;
            }
            tg += tgCount;
            Msg gain = Msg.of("scs.pick.gain").with("count", tgCount);
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(),
                    gain.with("player", player.getRepresentation())
                            .with("card", game.getSCName(scNumber, channelLanguage)),
                    game);
            if (game.isFowMode()) {
                String messageToSend = Texts.getBean()
                        .render(
                                gain.with("player", ColorEmojis.getColorEmojiWithName(player.getColor()))
                                        .with("card", game.getSCName(scNumber, gameLanguage)),
                                gameLanguage,
                                game);
                FoWHelper.pingAllPlayersWithFullStats(game, event, player, messageToSend);
            }
            player.setTg(tg);
            CommanderUnlockCheckService.checkPlayer(player, "hacan");
            ButtonHelperAbilities.pillageCheck(player, game);
            if (scNumber == 2 && game.isRedTapeMode()) {
                for (int x = 0; x < tgCount; x++) {
                    ButtonHelper.offerRedTapeButtons(game, player);
                }
            }
        }
        return true;
    }

    public void setValue(
            SlashCommandInteractionEvent event,
            Game game,
            Player player,
            OptionMapping option,
            Consumer<Integer> consumer,
            Supplier<Integer> supplier) {
        setValue(event, game, player, option.getName(), consumer, supplier, option.getAsString(), false);
    }

    public void setValue(
            SlashCommandInteractionEvent event,
            Game game,
            Player player,
            OptionMapping option,
            Consumer<Integer> consumer,
            Supplier<Integer> supplier,
            boolean suppressMessage) {
        setValue(event, game, player, option.getName(), consumer, supplier, option.getAsString(), suppressMessage);
    }

    public void setValue(
            SlashCommandInteractionEvent event,
            Game game,
            Player player,
            String optionName,
            Consumer<Integer> consumer,
            Supplier<Integer> supplier,
            String value,
            boolean suppressMessage) {
        try {
            boolean setValue = !value.startsWith("+") && !value.startsWith("-");
            String explanation = "";
            if (value.contains("?")) {
                explanation = value.substring(value.indexOf('?') + 1);
                value = value.substring(0, value.indexOf('?')).replace(" ", "");
            }

            int number = Integer.parseInt(value);
            int existingNumber = supplier.get();
            if (setValue) {
                consumer.accept(number);
                String messageToSend = getSetValueMessage(optionName, number, existingNumber, explanation);
                if (!suppressMessage) MessageHelper.sendMessageToEventChannel(event, messageToSend);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, messageToSend);
                }
            } else {
                int newNumber = existingNumber + number;
                newNumber = Math.max(newNumber, 0);
                consumer.accept(newNumber);
                String messageToSend =
                        getChangeValueMessage(optionName, number, existingNumber, newNumber, explanation);
                if (!suppressMessage) MessageHelper.sendMessageToEventChannel(event, messageToSend);
                if (game.isFowMode()) {
                    FoWHelper.pingAllPlayersWithFullStats(game, event, player, messageToSend);
                }
            }
        } catch (Exception e) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("common.playerStats.couldNotParseNumber")
                                            .with("optionName", String.valueOf(optionName)),
                                    Lang.of(game),
                                    game));
        }
    }

    public static String getSetValueMessage(
            String optionName, Integer setToNumber, Integer existingNumber, String explanation) {
        if (explanation == null || "".equalsIgnoreCase(explanation)) {
            return "Set __" + optionName + "__ to " + setToNumber + " (was "
                    + existingNumber + ", a change of " + (setToNumber - existingNumber)
                    + ").";
        } else {
            return "Set __" + optionName + "__ to " + setToNumber + " (was "
                    + existingNumber + ", a change of " + (setToNumber - existingNumber)
                    + ") for the reason of: " + explanation + ".";
        }
    }

    public static String getChangeValueMessage(
            String optionName, Integer changeNumber, Integer existingNumber, Integer newNumber, String explanation) {
        String changeDescription = "Changed";
        if (changeNumber > 0) {
            changeDescription = "Increased";
        } else if (changeNumber < 0) {
            changeDescription = "Decreased";
            changeNumber *= -1;
        }
        if (explanation == null || "".equalsIgnoreCase(explanation)) {
            return changeDescription + " __" + optionName + "__ by " + changeNumber + " (was " + existingNumber
                    + ", now " + newNumber + ").";
        } else {
            return changeDescription + " __" + optionName + "__ by " + changeNumber + " (was " + existingNumber
                    + ", now " + newNumber + ") for the reason of: " + explanation + ".";
        }
    }

    public static void setTotalCommodities(
            GenericInteractionCreateEvent event, Player player, Integer commoditiesTotalCount) {
        String message = "> Set base commodity to " + commoditiesTotalCount + MiscEmojis.comm + ".";
        if (commoditiesTotalCount < 1 || commoditiesTotalCount > 10) {
            message = "__Warning__: Total commodity count seems like a wrong value.\n" + message;
        }
        player.setCommoditiesBase(Math.max(0, commoditiesTotalCount));
        MessageHelper.sendMessageToEventChannel(event, message);
    }
}
