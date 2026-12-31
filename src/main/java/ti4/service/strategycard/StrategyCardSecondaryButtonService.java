package ti4.service.strategycard;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.model.StrategyCardModel;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.ExploreEmojis;

@UtilityClass
public class StrategyCardSecondaryButtonService {

    public static List<Button> getSecondaryAbilityButtons(Game game, Collection<Integer> scs) {
        Map<String, Button> buttons = new LinkedHashMap<>();
        for (int sc : scs) {
            if (sc <= 0) continue;
            for (Button button : getSecondaryAbilityButtons(game, sc)) {
                buttons.putIfAbsent(button.getCustomId(), button);
            }
        }
        return new ArrayList<>(buttons.values());
    }

    public static List<Button> getSecondaryAbilityButtons(Game game, int sc) {
        StrategyCardModel scModel = game.getStrategyCardModelByInitiative(sc).orElse(null);
        if (scModel == null) {
            return List.of();
        }
        return switch (scModel.getBotSCAutomationID()) {
            case "pok1leadership", "anarchy1" ->
                List.of(localized(
                        game,
                        Buttons.spendAndGainCommandTokens(Lang.of(game)),
                        Msg.of("common.spendGainCommandTokens.button")));
            case "pok2diplomacy", "base2", "luminous1" ->
                List.of(localized(
                        game, Buttons.diploReadyTwoPlanets(Lang.of(game)), Msg.of("common.ready2Planets.button")));
            case "anarchy2" ->
                List.of(
                        localized(game, Buttons.readyAComponent(Lang.of(game)), Msg.of("common.readyComponent.button")),
                        localized(
                                game, Buttons.diploReadyPlanets(Lang.of(game)), Msg.of("common.readyPlanets.button")));
            case "anarchy3", "luminous9" ->
                List.of(Buttons.gray("anarchy3secondary", Msg.of("scs.actions.unchosen.button"), Lang.of(game)));
            case "luminous2" ->
                List.of(
                        Buttons.gray(
                                "lumiACdraw",
                                Msg.of("common.draw1ActionCard.button"),
                                Lang.of(game),
                                CardEmojis.getACEmoji(game)),
                        Buttons.gray("exploreAPlanet", Msg.of("scs.actions.explore.button"), Lang.of(game)));
            case "pok3politics", "evenfall3", "ignisaurora3" ->
                List.of(Buttons.gray(
                        "draw2 AC",
                        Msg.of("common.draw2ActionCards.button"),
                        Lang.of(game),
                        CardEmojis.getACEmoji(game)));
            case "cryypter_3" ->
                List.of(Buttons.gray(
                        "cryypterSC3Draw",
                        Msg.of("common.cryypter.drawActionCards.button"),
                        Lang.of(game),
                        CardEmojis.getACEmoji(game)));
            case "pok4construction", "te4construction", "monuments4construction", "monumentstf4" ->
                getConstructionButtons(game, scModel);
            case "pok5trade" ->
                List.of(localized(
                        game,
                        Buttons.replenishCommodities(Lang.of(game)),
                        Msg.of("common.replenishCommodities.button")));
            case "pok6warfare", "anarchy7", "luminous7" ->
                List.of(localized(game, Buttons.warfareBuildAtHome(Lang.of(game)), Msg.of("common.buildHome.button")));
            case "te6warfare" ->
                List.of(localized(
                        game, Buttons.warfareTeBuildAtHome(Lang.of(game)), Msg.of("common.buildHome.button")));
            case "anarchy8" ->
                List.of(Buttons.green("resolveAnarchy8Secondary", Msg.of("scs.secondary.lift.button"), Lang.of(game)));
            case "anarchy10" ->
                List.of(Buttons.gray(
                        "anarchy10PeekStart", Msg.of("scs.actions.peek.button"), Lang.of(game), CardEmojis.Public1));
            case "tf2" ->
                List.of(Buttons.blue(
                        "participateInSplice_2",
                        Msg.of("scs.twilightsFall.participateInSplice.button"),
                        Lang.of(game)));
            case "tf6" ->
                List.of(
                        localized(game, Buttons.warfareTeBuildAtHome(Lang.of(game)), Msg.of("common.buildHome.button")),
                        Buttons.blue(
                                "participateInSplice_6",
                                Msg.of("scs.twilightsFall.participateInSplice.button"),
                                Lang.of(game)));
            case "tf7" ->
                List.of(Buttons.blue(
                        "participateInSplice_7",
                        Msg.of("scs.twilightsFall.participateInSplice.button"),
                        Lang.of(game)));
            case "tf8" ->
                List.of(
                        localized(
                                game,
                                Buttons.nonScDrawSecretObjective(Lang.of(game)),
                                Msg.of("common.drawSecretObjective.button")),
                        Buttons.gray("drawParadigm", Msg.of("common.drawParadigm.button"), Lang.of(game)));
            case "ignisaurora2" ->
                List.of(Buttons.green(
                        "ignisAuroraSC8Secondary",
                        Msg.of("scs.actions.fragment.button"),
                        Lang.of(game),
                        ExploreEmojis.UFrag));
            case "pok7technology", "manytech8", "manytech9", "manytech10", "manytech11", "manytech12" ->
                List.of(localized(game, Buttons.getATech(Lang.of(game)), Msg.of("common.getTechnology.button")));
            case "pok8imperial", "anarchy11", "manytech13" ->
                List.of(localized(
                        game,
                        Buttons.nonScDrawSecretObjective(Lang.of(game)),
                        Msg.of("common.drawSecretObjective.button")));
            default -> List.of();
        };
    }

    private static List<Button> getConstructionButtons(Game game, StrategyCardModel scModel) {
        List<Button> buttons = new ArrayList<>();
        buttons.add(localized(game, Buttons.CONSTRUCTION_PLACE_1_SPACE_DOCK, Msg.of("common.place1SpaceDock.button")));
        buttons.add(localized(game, Buttons.CONSTRUCTION_PLACE_1_PDS, Msg.of("common.place1Pds.button")));
        if (game.isFacilitiesMode()) {
            buttons.add(Buttons.green("construction_facility", Msg.of("scs.actions.facility.button"), Lang.of(game)));
        }
        if (game.isMonumentToTheAgesMode()) {
            buttons.add(localized(game, Buttons.CONSTRUCTION_PLACE_A_MONUMENT, Msg.of("scs.controls.monument.button")));
        }
        return buttons;
    }

    private static Button localized(Game game, Button button, Msg label) {
        return button.withLabel(label.build(game));
    }
}
