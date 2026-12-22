package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.RegexHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.PromissoryNoteModel;
import ti4.model.StrategyCardModel;
import ti4.service.button.ReactionService;
import ti4.service.emoji.FactionEmojis;
import ti4.service.megagame.MegagameGroupService;
import ti4.service.regex.RegexService;
import ti4.service.strategycard.StrategyCardMessageService;
import ti4.service.transaction.HubrisAllianceRule;
import ti4.service.transaction.SendPromissoryService;

@UtilityClass
public class MindsieveService {
    private final String id = "naalubt";

    private Arg.Value mindsieve(SupportedLanguage lang) {
        return Arg.raw(Mapper.getBreakthrough(id).getNameRepresentation(lang));
    }

    public boolean canUseMindsieve(Player naalu, Player primary, StrategyCardModel scModel) {
        if (primary == null || scModel == null || scModel.usesAutomationForSCID("pok1leadership")) return false;
        if (!naalu.hasUnlockedBreakthrough(id)) return false;
        for (String pn : naalu.getPromissoryNotes().keySet()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(pn);
            if (naalu.getPromissoryNotesInPlayArea().contains(pn) || !ownerInGroup(naalu, pn)) continue;
            if (hidesAllianceFrom(naalu.getGame(), primary, model)) continue;
            return true;
        }
        return false;
    }

    private static boolean hidesAllianceFrom(Game game, Player primary, PromissoryNoteModel model) {
        return !game.isFowMode() && "Alliance".equals(model.getName()) && primary.hasAbility("hubris");
    }

    private static boolean ownerInGroup(Player naalu, String pn) {
        Game game = naalu.getGame();
        return !MegagameGroupService.isActive(game)
                || MegagameGroupService.allowsTarget(game, naalu, game.getPNOwner(pn));
    }

    public void serveMindsieveButtons(Game game, Player naalu, int sc) {
        Player primary = game.getPlayerFromSC(sc);
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (!canUseMindsieve(naalu, primary, scModel)) return;

        SupportedLanguage lang = Lang.of(game);
        StringBuilder msg = new StringBuilder(Msg.of("faction.mindsieve.offer")
                .withPlayer(naalu, PlayerForm.REPRESENTATION)
                .with("mindsieve", mindsieve(lang))
                .with("target", Arg.raw(primary.getColorIfCanSeeStats(naalu)))
                .with("strategyCard", Arg.raw(scModel.localizedName(lang)))
                .build(lang));

        List<Button> buttons = new ArrayList<>();
        for (String pn : naalu.getPromissoryNotes().keySet()) {
            PromissoryNoteModel model = Mapper.getPromissoryNote(pn);
            if (naalu.getPromissoryNotesInPlayArea().contains(pn) || !ownerInGroup(naalu, pn)) continue;
            if (hidesAllianceFrom(game, primary, model)) {
                msg.append(Msg.of("faction.mindsieve.hubris")
                        .with("franken", game.isFrankenGame() ? "yes" : "no")
                        .with("ability", Arg.model(ModelType.ABILITY, "hubris"))
                        .with("note", Arg.raw(model.localizedName(lang)))
                        .build(lang));
                continue;
            }
            Player owner = game.getPNOwner(pn);
            buttons.add(Buttons.green(
                    "mindsieveFollow_" + sc + "_" + pn,
                    Msg.of("faction.mindsieve.send.button").with("note", Arg.raw(model.localizedName(lang))),
                    lang,
                    PromissoryNoteHelper.ownerEmoji(game, owner, pn)));
        }
        buttons.add(Buttons.gray(
                "deleteButtons",
                Msg.of("faction.mindsieve.decline.button").with("mindsieve", Arg.model(ModelType.BREAKTHROUGH, id)),
                lang,
                FactionEmojis.Naalu));
        MessageHelper.sendMessageToChannelWithButtons(naalu.getCardsInfoThread(), msg.toString(), buttons);
    }

    @ButtonHandler("mindsieveFollow_")
    private void followWithMindsieve(ButtonInteractionEvent event, Game game, Player naalu, String buttonID) {
        String regex = "mindsieveFollow_" + RegexHelper.intRegex("sc") + "_" + RegexHelper.pnRegex(game, naalu);
        RegexService.runMatcher(
                regex,
                buttonID,
                matcher -> {
                    int sc = Integer.parseInt(matcher.group("sc"));
                    String pn = matcher.group("pn");

                    Player primary = game.getPlayerFromSC(sc);
                    StrategyCardModel scModel =
                            game.getStrategyCardModelByInitiative(sc).orElse(null);
                    if (primary == null || scModel == null) {
                        MessageHelper.sendMessageToChannel(
                                event.getMessageChannel(),
                                Msg.of("faction.mindsieve.noPlayerCurrentlyHoldsStrategy")
                                        .build(game));
                        ButtonHelper.deleteMessage(event);
                        return;
                    }
                    if (HubrisAllianceRule.refuses(primary, pn)) {
                        MessageHelper.sendMessageToChannel(
                                naalu.getCardsInfoThread(), HubrisAllianceRule.refusal(naalu, primary));
                        return;
                    }
                    SendPromissoryService.sendPromissoryToPlayer(event, game, naalu, primary, pn);

                    if (!naalu.getFollowedSCs().contains(sc))
                        ButtonHelperFactionSpecific.resolveVadenSCDebt(naalu, sc, game, event);
                    naalu.addFollowedSC(sc, event);

                    StrategyCardMessageService.getStrategyCardMessage(game.getName(), game.getRound(), sc)
                            .ifPresent(scMessage ->
                                    ReactionService.addReaction(naalu, false, null, null, scMessage.messageId(), game));

                    MessageChannel resultChannel = game.isFowMode()
                            ? naalu.getCorrectChannel()
                            : ButtonHelper.getSCFollowChannel(game, naalu, sc);
                    String target = game.isFowMode()
                            ? primary.getColorIfCanSeeStats(naalu)
                            : primary.getRepresentationUnfogged();
                    SupportedLanguage lang = Lang.of(game);
                    MessageHelper.sendMessageToChannel(
                            resultChannel,
                            Msg.of("faction.mindsieve.sent")
                                    .withPlayer(naalu, PlayerForm.UNFOGGED)
                                    .with("target", Arg.raw(target))
                                    .with("mindsieve", mindsieve(lang))
                                    .with("strategyCard", Arg.raw(scModel.localizedName(lang)))
                                    .build(lang));
                    ButtonHelper.deleteMessage(event);
                },
                e -> {
                    MessageHelper.sendMessageToChannel(
                            event.getMessageChannel(),
                            Msg.of("faction.mindsieve.failed")
                                    .with("mindsieve", Arg.model(ModelType.BREAKTHROUGH, id))
                                    .build(game));
                });
    }
}
