package ti4.service.info;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.concrete.ThreadChannel;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.florzen.FlorzenTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.nokar.NokarTechHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.BeansRelicHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.BelkoseaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.KaltrimBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.SarcosaBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixTomeHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.jotunn.JotunnLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaUnitsHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.kairn.KairnBreakthroughHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.oblivion.OblivionAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesThroneHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.xytheris.XytherisAbilityHandler;
import ti4.discord.interactions.buttons.handlers.relics.bluereverie.BRLightrailOrdnanceRelicHandler;
import ti4.discord.interactions.buttons.handlers.relics.theodisi.LostLegaciesRelicHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.BeansMonumentHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsDSButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsTEButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TwilightsFallMonumentsButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ActionCardHelper;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperAbilities;
import ti4.helpers.PromissoryNoteHelper;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.agenda.IsPlayerElectedService;
import ti4.service.breakthrough.VoidTetherService;
import ti4.service.emoji.CardEmojis;
import ti4.service.emoji.FactionEmojis;
import ti4.service.emoji.MiscEmojis;
import ti4.service.emoji.TI4Emoji;
import ti4.service.emoji.TechEmojis;
import ti4.service.fow.GMService;
import ti4.service.fow.RiftSetModeService;
import ti4.service.game.MonumentsService;
import ti4.service.game.NekroMonumentService;
import ti4.service.leader.agent.modules.HacanAgent;
import ti4.service.leader.agent.modules.NekroAgent;
import ti4.service.leader.agent.modules.homebrew.EdynAgent;
import ti4.service.leader.agent.modules.homebrew.KolleccAgent;
import ti4.service.leader.agent.modules.homebrew.MykoMentoriAgent;
import ti4.service.leader.agent.modules.homebrew.PharadnAgent;
import ti4.service.leader.agent.modules.homebrew.VaylerianAgent;
import ti4.service.leader.agent.modules.homebrew.beans.AshenAgent;
import ti4.service.leader.agent.modules.homebrew.beans.CrystellumAgent;
import ti4.service.leader.agent.modules.homebrew.beans.DreamAgent;
import ti4.service.leader.agent.modules.homebrew.beans.NatauAgent;
import ti4.service.leader.agent.modules.homebrew.beans.NetrunnersAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.AtokeraAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.BelkoseaAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.QhetAgent;
import ti4.service.leader.agent.modules.homebrew.bluereverie.XinAgent;
import ti4.service.leader.agent.modules.homebrew.frmisc.XyrixAgent;
import ti4.service.leader.agent.modules.homebrew.goose.BrynfolkAgent;
import ti4.service.leader.agent.modules.homebrew.goose.VaettirAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.ArcanumAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.GolgiAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.HazorusAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.HopeOfTheCosmosAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.KairnAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.MyrrAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.OblivionAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantScrapyardAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantStratumAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.RevenantVerydithAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.ThronesAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.VerydithAgent;
import ti4.service.leader.agent.modules.homebrew.theodisi.XytherisAgent;
import ti4.service.leader.genome.ResearchGenome;
import ti4.service.leader.genome.homebrew.tknova.RecursiveGenome;
import ti4.service.map.RefractureRulesService;
import ti4.service.megagame.MegagameTradeInfoService;

@UtilityClass
public class CardsInfoService {

    public static void sendCardsInfo(Game game, Player player, GenericInteractionCreateEvent event) {
        if (player == null) return;
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, header(player, event));
        sendCardsInfo(game, player);
    }

    public static void sendCardsInfo(Game game, Player player) {
        SecretObjectiveInfoService.sendSecretObjectiveInfo(game, player);
        ActionCardHelper.sendActionCardInfo(game, player);
        XyrixTomeHandler.sendTomeInfo(game, player);
        PromissoryNoteHelper.sendPromissoryNoteInfo(game, player, false);
        sendVariousAdditionalButtons(game, player);
        MessageHelper.sendMessageToPlayerCardsInfoThread(player, Msg.of("cardsinfo.whisperHelp"));
    }

    static Msg header(Player player, GenericInteractionCreateEvent event) {
        Msg header = Msg.of("cardsinfo.header").with("player", Arg.player(player, PlayerForm.REPRESENTATION));
        if (event instanceof SlashCommandInteractionEvent slash) {
            return header.with("kind", "slash").with("command", Arg.command(slash.getCommandString()));
        }
        if (event instanceof ButtonInteractionEvent button) {
            return header.with("kind", "button")
                    .with("command", Arg.raw(button.getButton().getCustomId()));
        }
        return header.with("kind", "other").with("command", Arg.raw(""));
    }

    public static void sendVariousAdditionalButtons(Game game, Player player) {
        ThreadChannel playerCardsInfoThread = player.getCardsInfoThread();
        if (playerCardsInfoThread == null) return;

        SupportedLanguage lang = Lang.of(player);
        List<Button> buttons = new ArrayList<>();
        if (player.hasTechReady("dsnokay")) {
            buttons.add(NokarTechHandler.cardsInfoButton(player));
        }
        Button cenotaphCircuitButton = ChoirBreakthroughHandler.getCenotaphCircuitButton(game, player);
        if (cenotaphCircuitButton != null) {
            buttons.add(cenotaphCircuitButton);
        }
        Button lyraOfTheCryptButton = ChoirLeadersHandler.getLyraOfTheCryptCardsInfoButton(player);
        if (lyraOfTheCryptButton != null) {
            buttons.add(lyraOfTheCryptButton);
        }
        if (RefractureRulesService.canUseExperiment(game, player)) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "refractureExperimentStart",
                    Msg.of("common.experiment.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        Button tomeCardsButton = XyrixTomeHandler.getTomeCardsInfoButton(game, player);
        if (tomeCardsButton != null) {
            buttons.add(tomeCardsButton);
        }
        Button hamitsTreasureButton = BeansRelicHandler.getHamitsTreasureCardsInfoButton(game, player);
        if (hamitsTreasureButton != null) {
            buttons.add(hamitsTreasureButton);
        }
        Button ouroborosFragmentsButton = BeansRelicHandler.getOuroborosFragmentsCardsInfoButton(player);
        if (ouroborosFragmentsButton != null) {
            buttons.add(ouroborosFragmentsButton);
        }
        if (TheodisiMonumentsHandler.knowsThrone(game, player)) {
            buttons.add(TheodisiMonumentsHandler.getThroneButton(player));
        }
        if (MonumentsService.isMonumentReady(game, player, "mentak_monument")) {
            buttons.add(MonumentsButtonHandler.getMentakMonumentButton(player));
        }
        if (MonumentsService.isMonumentReady(game, player, "bloom_monument")) {
            buttons.add(BeansMonumentHandler.getBloomMonumentButton(player));
        }
        if (MonumentsService.isMonumentReady(game, player, "choir_monument")) {
            buttons.add(BeansMonumentHandler.getChoirMonumentButton(player));
        }
        if (MonumentsService.isMonumentOnBoard(game, player, "lanefir_monument")
                && game.getStoredValue("lanefirMonumentUsed_" + player.getFaction())
                        .isEmpty()) {
            buttons.add(MonumentsDSButtonHandler.getForbiddenLibraryButton(player));
        }
        if (game.isMonumentsMode()
                && player.hasUnit("bluetf_monument")
                && MonumentsService.isMonumentOnBoard(game, player, "bluetf_monument")) {
            buttons.add(TwilightsFallMonumentsButtonHandler.getBlueTfMonumentButton(player));
        }
        if (game.isMonumentsMode()
                && player.hasUnit("orangetf_monument")
                && MonumentsService.isMonumentOnBoard(game, player, "orangetf_monument")) {
            buttons.add(TwilightsFallMonumentsButtonHandler.getOrangeTfMonumentButton(player));
        }
        if (game.isMonumentsMode() && player.hasUnit("yellowtf_monument")) {
            buttons.add(TwilightsFallMonumentsButtonHandler.getYellowTfMonumentStatusButton(game, player));
        }
        if (game.isMonumentsMode()
                && (player.hasUnit("keleres_monument")
                        || MonumentsService.isMonumentOnBoard(game, player, "keleres_monument"))) {
            buttons.add(MonumentsTEButtonHandler.getKeleresMonumentStatusButton(game, player));
        }
        if (MonumentsService.hasMonument(game, player, "firmament_monument")) {
            buttons.add(MonumentsTEButtonHandler.getEpiphanyControlTokensButton(game, player));
        }
        if (game.isMonumentsMode() && player.hasUnit("nekro_monument")) {
            buttons.add(NekroMonumentService.getCopyMonumentButton(player));
        }
        Button transaction = Buttons.transaction(lang);
        buttons.add(transaction);
        if (MegagameTradeInfoService.isAvailable(game)) {
            buttons.add(MegagameTradeInfoService.openButton());
        }
        Button modify = Buttons.gray("getModifyTiles", Msg.of("common.modifyUnits.button"), lang);
        buttons.add(modify);
        if (game.playerHasLeaderUnlockedOrAlliance(player, "naalucommander")) {
            buttons.add(Buttons.gray(
                    "naaluCommander", Msg.of("cardsinfo.naaluCommander.button"), lang, FactionEmojis.Naalu));
        }
        if (game.playerHasLeaderUnlockedOrAlliance(player, "uydaicommander")) {
            buttons.add(Buttons.gray(
                    "uydaiCommander", Msg.of("cardsinfo.actions.uydai.button"), lang, FactionEmojis.uydai));
        }
        if (player.hasAbility("oracle_ai")
                || player.getPromissoryNotesInPlayArea().contains("dspnauge")) {
            buttons.add(
                    Buttons.gray("initialPeak", Msg.of("cardsinfo.actions.peek.button"), lang, FactionEmojis.augers));
        }
        if (player.hasUnexhaustedLeader("mykomentoriagent")) {
            buttons.add(MykoMentoriAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("hacanagent")) {
            buttons.add(HacanAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("atokeraagent")) {
            buttons.add(AtokeraAgent.button(player));
        }
        if (player.hasUnexhaustedLeader(XyrixAgent.ID)) {
            buttons.add(XyrixAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("kairnagent")) {
            buttons.add(KairnAgent.cardsInfoButton(player));
        }
        if (player.hasLeader("myrragent")) {
            buttons.add(MyrrAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("morphaagent")) {
            buttons.add(GolgiAgent.cardsInfoButton(player));
        }
        if (KairnAbilityHandler.canOfferSharedDiscoveriesCardsInfoButton(game, player)) {
            buttons.add(KairnAbilityHandler.getSharedDiscoveriesButton(player));
        }
        if (player.hasUnlockedBreakthrough("kairnbt")) {
            buttons.add(KairnBreakthroughHandler.getRelicsCardsInfoButton(player));
        }
        Button trinityStockpileButton = BelkoseaBreakthroughHandler.getTrinityStockpileButton(game, player);
        if (trinityStockpileButton != null) {
            buttons.add(trinityStockpileButton);
        }
        if (!"setup".equalsIgnoreCase(game.getPhaseOfGame()) && player.hasUnexhaustedLeader("arcanumagent")) {
            buttons.add(ArcanumAgent.cardsInfoButton(player));
        }
        if ("action".equalsIgnoreCase(game.getPhaseOfGame())
                && player.isActivePlayer()
                && player.hasTech("tharcanumpmy")
                && player.getPlanets().contains("fabricatestation")
                && !player.getExhaustedPlanetsAbilities().contains("fabricatestation")) {
            buttons.add(Buttons.green(
                    player.factionButtonChecker() + "planetAbilityExhaust_fabricatestation",
                    Msg.of("cardsinfo.actions.station.button"),
                    lang,
                    MiscEmojis.LegendaryPlanet));
        }
        if (player.hasUnexhaustedLeader("oblivionagent")) {
            buttons.add(OblivionAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("ashenagent")) {
            buttons.add(AshenAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("netrunnersagent")) {
            buttons.add(NetrunnersAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("jotunnagent")) {
            buttons.add(JotunnLeadersHandler.cardsInfoAgentButton(player));
        }
        if (player.hasUnexhaustedLeader("dreamagent")
                && !DreamAgent.anomalyTiles(game).isEmpty()) {
            buttons.add(DreamAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("natauagent")) {
            buttons.add(NatauAgent.cardsInfoButton(player));
        }
        if (player.hasAbility("intrigue")) {
            buttons.add(Buttons.blue(
                    "startIntrigueCard", Msg.of("cardsinfo.actions.intrigue.button"), lang, FactionEmojis.xin));
        }
        if (game.getRealPlayers().stream().anyMatch(p -> p.hasAbility("intrigue"))) {
            buttons.add(Buttons.blue(
                    "viewAvailableIntrigues",
                    Msg.of("cardsinfo.actions.listIntrigues.button"),
                    lang,
                    FactionEmojis.xin));
        }
        if (player.hasRelicReady("superweaponavailyn")) {
            String factionChecker = player.factionButtonChecker();
            buttons.add(Buttons.gray(
                    factionChecker + "exhaustSuperweapon_availyn",
                    Msg.of("common.produce3FightersAvailyn.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (player.hasSpaceStation()) {
            buttons.add(Buttons.gray(
                    "startTradeStationConvert", Msg.of("cardsinfo.spaceStationConvert.button"), lang, MiscEmojis.comm));
        }
        if (player.hasPlanet("aurelionstation") && !player.getExhaustedPlanets().contains("aurelionstation")) {
            buttons.add(ThronesUnitHandler.getAurelionCommodityConversionButton(player));
        }
        if (player.getPlanets().contains("conviction")
                && !player.getExhaustedPlanetsAbilities().contains("conviction")) {
            buttons.add(Buttons.gray(
                    "planetAbilityExhaust_conviction",
                    Msg.of("cardsinfo.actions.conviction.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (player.hasUnexhaustedLeader("researchagent")) {
            buttons.add(ResearchGenome.button(player));
        }
        if (player.hasUnexhaustedLeader("pharadnagent")) {
            buttons.add(PharadnAgent.button(player));
        }
        Button lightrailOrdnanceButton = BRLightrailOrdnanceRelicHandler.getCardsInfoButton(game, player);
        if (lightrailOrdnanceButton != null) {
            buttons.add(lightrailOrdnanceButton);
        }
        if (player.hasReadyBreakthrough("pharadnbt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "hiddenVaultsDestroy",
                    Msg.of("common.destroyUnits.button"),
                    lang,
                    FactionEmojis.pharadn));
        }
        if (IsPlayerElectedService.isPlayerElected(game, player, "minister_peace")) {
            buttons.add(
                    Buttons.gray("ministerOfPeace", Msg.of("common.ministerPeace.button"), lang, CardEmojis.Agenda));
        }
        if (IsPlayerElectedService.isPlayerElected(game, player, "ministercontrol")) {
            buttons.add(Buttons.gray(
                    "theodisiMinisterControl", Msg.of("cardsinfo.actions.minister.button"), lang, CardEmojis.Agenda));
        }
        if (!game.isFowMode()
                        && game.getPlayers().values().stream()
                                .anyMatch(p -> p.getAbilities().contains("galvanize"))
                || game.isFowMode() && player.getAbilities().contains("galvanize")) {
            buttons.add(Buttons.gray(
                    "getToggleGalvanizeTiles", Msg.of("cardsinfo.galvanize.button"), lang, FactionEmojis.Bastion));
        }
        if (!game.isFowMode()
                        && game.getPlayers().values().stream()
                                .anyMatch(p -> p.getAbilities().contains("einherjar_descent"))
                || game.isFowMode() && player.getAbilities().contains("einherjar_descent")) {
            buttons.add(Buttons.gray(
                    "getHallowTiles", Msg.of("cardsinfo.actions.hallow.button"), lang, FactionEmojis.valdyrjur));
        }
        if (player.hasUnlockedBreakthrough("titansbt")) {
            buttons.add(Buttons.gray(
                    "selectPlayerToSleeper", Msg.of("common.addSleeperToken.button"), lang, MiscEmojis.Sleeper));
        }
        if (player.hasUnexhaustedLeader("vadenagent")) {
            buttons.add(Buttons.gray("getAgentSelection_vadenagent", useAgent("Vaden"), lang, FactionEmojis.vaden));
        }
        if (player.hasUnexhaustedLeader("olradinagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_olradinagent", useAgent("Olradin"), lang, FactionEmojis.olradin));
        }
        if (player.hasUnexhaustedLeader("edynagent")) {
            buttons.add(EdynAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("celdauriagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_celdauriagent", useAgent("Celdauri"), lang, FactionEmojis.celdauri));
        }
        if (player.hasUnexhaustedLeader("cheiranagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_cheiranagent", useAgent("Cheiran"), lang, FactionEmojis.cheiran));
        }
        if (player.hasUnexhaustedLeader("freesystemsagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_freesystemsagent", useAgent("Free Systems"), lang, FactionEmojis.freesystems));
        }
        if (player.hasUnexhaustedLeader("florzenagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_florzenagent", useAgent("Florzen"), lang, FactionEmojis.florzen));
        }
        if (player.hasUnexhaustedLeader("naazagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_naazagent", agentOnSomeoneElse("NRA"), lang, FactionEmojis.Naaz));
        }
        if (player.hasUnexhaustedLeader("crystellumagent")) {
            CrystellumAgent.addCardsInfoButton(buttons, player);
        }
        if (player.hasUnexhaustedLeader("brynfolkagent")) {
            BrynfolkAgent.addCardsInfoButton(buttons, player);
        }
        if (player.hasUnexhaustedLeader("vaettiragent")) {
            VaettirAgent.addCardsInfoButton(buttons, player);
        }
        if (player.hasUnexhaustedLeader("empyreanagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_empyreanagent", agentOnSomeoneElse("Empyrean"), lang, FactionEmojis.Empyrean));
        }
        if (player.hasUnexhaustedLeader("keleresagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_keleresagent", agentOnSomeoneElse("Keleres"), lang, FactionEmojis.Keleres));
        }
        if (player.hasUnexhaustedLeader("winnuagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_winnuagent", agentOnSomeoneElse("Winnu"), lang, FactionEmojis.Winnu));
        }
        if (player.hasUnexhaustedLeader("jolnaragent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_jolnaragent", agentOnSomeoneElse("Jolnar"), lang, FactionEmojis.Jolnar));
        }
        if (player.hasUnexhaustedLeader("l1z1xagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_l1z1xagent", agentOnSomeoneElse("L1Z1X"), lang, FactionEmojis.L1Z1X));
        }
        if (player.hasUnexhaustedLeader("experimentalagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_experimentalagent",
                    Msg.of("cardsinfo.experimentalGenomeOnSomeoneElse.button"),
                    lang,
                    FactionEmojis.Jolnar));
        }
        if (player.hasUnexhaustedLeader("sardakkagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_sardakkagent", agentOnSomeoneElse("Sardakk"), lang, FactionEmojis.Sardakk));
        }
        if (player.hasUnexhaustedLeader("nokaragent")) {
            buttons.add(Buttons.gray("getAgentSelection_nokaragent", useAgent("Nokar"), lang, FactionEmojis.nokar));
        }
        if (player.hasUnexhaustedLeader("zelianagent")) {
            buttons.add(Buttons.gray("getAgentSelection_zelianagent", useAgent("Zelian"), lang, FactionEmojis.zelian));
        }
        if (player.hasUnexhaustedLeader("tnelisagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_tnelisagent",
                    Msg.of("cardsinfo.useAgent.button").with("faction", Arg.raw("Tnelis")),
                    lang,
                    FactionEmojis.tnelis));
        }
        if (player.hasUnexhaustedLeader("mirvedaagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_mirvedaagent", useAgent("Mirveda"), lang, FactionEmojis.mirveda));
        }
        if (player.hasUnexhaustedLeader("cymiaeagent")) {
            buttons.add(Buttons.gray("getAgentSelection_cymiaeagent", useAgent("Cymiae"), lang, FactionEmojis.cymiae));
        }
        if (player.hasUnexhaustedLeader("mortheusagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_mortheusagent", useAgent("Mortheus"), lang, FactionEmojis.mortheus));
        }
        if (player.hasUnexhaustedLeader("zealotsagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_zealotsagent", useAgent("Rhodun"), lang, FactionEmojis.zealots));
        }
        if (player.hasUnexhaustedLeader("rohdhnaagent")) {
            buttons.add(
                    Buttons.gray("getAgentSelection_rohdhnaagent", useAgent("Roh'Dhna"), lang, FactionEmojis.rohdhna));
        }
        if (player.hasUnexhaustedLeader("veldyragent")) {
            buttons.add(Buttons.gray("getAgentSelection_veldyragent", useAgent("Veldyr"), lang, FactionEmojis.veldyr));
        }
        if (player.hasUnexhaustedLeader("gledgeagent")) {
            buttons.add(Buttons.gray("getAgentSelection_gledgeagent", useAgent("Gledge"), lang, FactionEmojis.gledge));
        }
        if (player.hasUnexhaustedLeader("saaragent")) {
            buttons.add(Buttons.gray("getAgentSelection_saaragent", useAgent("Saar"), lang, FactionEmojis.Saar));
        }
        if (player.hasUnlockedBreakthrough("yssarilbt")) {
            buttons.add(Buttons.green(
                    "startYssarilbt", Msg.of("cardsinfo.yssarilBreakthrough.button"), lang, FactionEmojis.Yssaril));
        }
        if (player.hasUnlockedBreakthrough("empyreanbt") && VoidTetherService.hasEnforcedTether(game)) {
            buttons.add(Buttons.gray(
                    "voidTetherAccessMenu", Msg.of("cardsinfo.voidTether.button"), lang, FactionEmojis.Empyrean));
        }
        if (player.hasAbility("pillage") && !game.isTwilightsFallMode()) {
            if (game.getStoredValue("willPillageOwnTransactions" + player.getFaction())
                    .isEmpty()) {
                buttons.add(Buttons.green(
                        "setwillPillageOwnTransactions_no",
                        Msg.of("cardsinfo.pillagePings.off.button"),
                        lang,
                        FactionEmojis.Mentak));
            } else {
                buttons.add(Buttons.red(
                        "setwillPillageOwnTransactions_yes",
                        Msg.of("cardsinfo.pillagePings.on.button"),
                        lang,
                        FactionEmojis.Mentak));
            }
        }
        if (player.hasUnexhaustedLeader("deepwroughtagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_deepwroughtagent",
                    agentOnSomeoneElse("Deepwrought"),
                    lang,
                    FactionEmojis.Deepwrought));
        }
        if (player.hasUnexhaustedLeader("hyperagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_hyperagent", agentOnSomeoneElse("Hyper"), lang, FactionEmojis.Mentak));
        }
        if (player.hasTech("tf-predictivecommand")
                && !player.getExhaustedTechs().contains("tf-predictivecommand")) {
            buttons.add(Buttons.gray(
                    "exhaustTech_tf-predictivecommand",
                    Msg.of("common.exhaustPredictiveCommand.button"),
                    lang,
                    FactionEmojis.mykomentori));
        }
        if (player.hasTech("tf-radiantsigils") && !player.getExhaustedTechs().contains("tf-radiantsigils")) {
            buttons.add(Buttons.gray(
                    "exhaustTech_tf-radiantsigils",
                    Msg.of("common.exhaustRadiantSigils.button"),
                    lang,
                    FactionEmojis.edyn));
        }
        if (player.hasUnexhaustedLeader("firmamentagent")) {
            buttons.add(Buttons.gray(
                    "getAgentSelection_firmamentagent", useAgent("Firmament"), lang, FactionEmojis.Firmament));
        }
        if (player.hasAbility("laws_order") && !game.getLaws().isEmpty()) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "useLawsOrder",
                    Msg.of("common.lawsOrder.button"),
                    lang,
                    FactionEmojis.Keleres));
        }
        if (game.isVeiledHeartMode()) {
            buttons.add(Buttons.green("revealVeiledCards", Msg.of("common.revealVeiledCards.button"), lang));
        }
        if (player.hasAbility("military_industrial_complex")) {
            buttons.add(Buttons.gray(
                    "getAxisOrderReturns", Msg.of("cardsinfo.actions.refund.button"), lang, FactionEmojis.axis));
        }
        if (player.hasUnexhaustedLeader("belkoseaagent")) {
            buttons.add(BelkoseaAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("qhetagent")) {
            buttons.add(QhetAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("xinagent")) {
            buttons.add(XinAgent.button(player));
        }
        if (player.hasAbility("hired_guns")) {
            buttons.add(
                    Buttons.gray("fakeHiredGuns", Msg.of("cardsinfo.actions.hired.button"), lang, FactionEmojis.nokar));
        }
        if (player.hasUnexhaustedLeader("ghostagent")) {
            buttons.add(Buttons.gray("getAgentSelection_ghostagent", useAgent("Ghost"), lang, FactionEmojis.Ghost));
        }
        if (player.getPathTokenCounter() > 0) {
            buttons.add(Buttons.gray(
                    "redistributePath", Msg.of("cardsinfo.actions.path.button"), lang, FactionEmojis.uydai));
        }
        if (player.hasAbility("prescience")) {
            buttons.add(
                    Buttons.gray("listPath", Msg.of("cardsinfo.actions.pathCount.button"), lang, FactionEmojis.uydai));
        }
        if (player.hasUnexhaustedLeader("uydaiagent")) {
            buttons.add(Buttons.gray("getAgentSelection_uydaiagent", useAgent("Uydai"), lang, FactionEmojis.uydai));
        }
        if (player.hasUnexhaustedLeader("khraskagent")) {
            buttons.add(Buttons.gray("getAgentSelection_khraskagent", useAgent("Khrask"), lang, FactionEmojis.khrask));
        }
        if (player.hasUnexhaustedLeader("nivynagent")) {
            buttons.add(Buttons.gray("getAgentSelection_nivynagent", useAgent("Nivyn"), lang, FactionEmojis.nivyn));
        }
        if (player.hasUnexhaustedLeader("ghotiagent")) {
            buttons.add(Buttons.gray("getAgentSelection_ghotiagent", useAgent("Ghoti"), lang, FactionEmojis.ghoti));
        }
        if (!player.getNomboxTile().getUnitHolders().get("space").getUnits().isEmpty()) {
            TI4Emoji f = null;
            if ("cabal".equalsIgnoreCase(player.getFaction())) {
                f = FactionEmojis.Cabal;
            }
            if (player.hasAbility("mark_of_pharadn")) {
                f = FactionEmojis.pharadn;
            }
            if (player.hasAbility("forged_in_fire")) {
                f = FactionEmojis.ashen;
            }
            if (player.hasAbility("shroud_of_lith")) {
                f = FactionEmojis.kollecc;
            }
            if (f == null) {
                buttons.add(Buttons.gray("getReleaseButtons", Msg.of("cardsinfo.releaseCaptured.button"), lang));
            } else {
                buttons.add(Buttons.gray("getReleaseButtons", Msg.of("cardsinfo.releaseCaptured.button"), lang, f));
            }
        }
        if (player.hasRelicReady("e6-g0_network")) {
            buttons.add(Buttons.green("exhauste6g0network", Msg.of("cardsinfo.actions.network.button"), lang));
        }
        if (player.hasTech("pa")
                && ButtonHelper.getPsychoTechPlanets(game, player).size() > 1) {
            buttons.add(Buttons.green(
                    "getPsychoButtons", Msg.of("common.psychoarcheology.button"), lang, TechEmojis.BioticTech));
        }
        if (player.hasTechReady("dsbelky")) {
            buttons.add(Buttons.gray(
                    "exhaustTech_dsbelky", Msg.of("common.synchronyMatrix.button"), lang, TechEmojis.CyberneticTech));
        }
        if (player.hasTechReady("dsuydag")) {
            buttons.add(Buttons.green(
                    "exhaustTech_dsuydag",
                    Msg.of("common.exhaustMessiahProtocols.button"),
                    lang,
                    TechEmojis.BioticTech));
        }
        if (player.hasUnexhaustedLeader("nekroagent")) {
            buttons.add(NekroAgent.button(player));
        }
        if (player.hasUnexhaustedLeader("tknovarecursiveagent")) {
            buttons.add(RecursiveGenome.button(player));
        }
        if (player.hasReadyBreakthrough("lanefirbt")) {
            buttons.add(Buttons.gray(
                    "useLanefirBt", Msg.of("common.lanefirBreakthrough.button"), lang, FactionEmojis.lanefir));
        }
        if (player.hasReadyBreakthrough("axisbt")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "axisBrokerageUse",
                    Msg.of("cardsinfo.axis.brokerage.button").build(player),
                    FactionEmojis.axis));
        }
        if (player.hasTechReady("dsflorg") && player.getStrategicCC() > 0) {
            buttons.add(FlorzenTechHandler.presetButton(player));
        }
        if (player.hasRelicReady("superweapongrom")) {
            buttons.add(Buttons.gray(
                    "exhaustSuperweapon_grom", Msg.of("cardsinfo.actions.grom.button"), lang, FactionEmojis.belkosea));
        }
        if (player.hasRelicReady("superweaponmors")) {
            buttons.add(Buttons.gray(
                    "exhaustSuperweapon_mors", Msg.of("cardsinfo.actions.mors.button"), lang, FactionEmojis.belkosea));
        }
        if (player.hasRelicReady("superweaponcaled")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "exhaustSuperweapon_caled_" + game.getActiveSystem(),
                    Msg.of("cardsinfo.actions.caled.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        if (player.hasRelicReady("superweaponglatison")) {
            buttons.add(Buttons.gray(
                    "exhaustSuperweapon_glatison",
                    Msg.of("cardsinfo.actions.glatison.button"),
                    lang,
                    FactionEmojis.belkosea));
        }
        MonumentsBRButtonHandler.addArmageddonProjectCardsInfoButtons(buttons, game, player);
        if (player.hasUnexhaustedLeader("vaylerianagent")) {
            buttons.add(VaylerianAgent.pickTargetButton(player));
        }
        if (player.ownsUnit("ghost_mech")
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", false) > 0
                && !ButtonHelper.isLawInPlay(game, "articles_war")) {
            buttons.add(
                    Buttons.gray("creussMechStep1_", Msg.of("common.creussMech.button"), lang, FactionEmojis.Ghost));
        }
        if (player.ownsUnit("nivyn_mech2")
                && ButtonHelper.getNumberOfUnitsOnTheBoard(game, player, "mech", false) > 0
                && !game.getLaws().containsKey("articles_war")) {
            buttons.add(Buttons.gray("nivynMechStep1_", Msg.of("common.nivynMech.button"), lang, FactionEmojis.nivyn));
        }
        if (player.hasUnexhaustedLeader("kolleccagent")) {
            buttons.add(KolleccAgent.button(player));
        }
        if (player.hasAbility("cunning")) {
            buttons.add(Buttons.green("setTrapStep1", Msg.of("cardsinfo.actions.trap.button"), lang));
            buttons.add(Buttons.red("revealTrapStep1", Msg.of("cardsinfo.actions.revealTrap.button"), lang));
            buttons.add(Buttons.gray("removeTrapStep1", Msg.of("cardsinfo.actions.removeTrap.button"), lang));
        }
        if (player.hasTech("absol_vw")) {
            buttons.add(Buttons.gray(
                    "resolveExp_Look_frontier",
                    Msg.of("cardsinfo.actions.frontier.button"),
                    lang,
                    FactionEmojis.Empyrean));
        }
        if (game.getPhaseOfGame().toLowerCase().contains("agendawaiting")) {
            buttons.add(Buttons.blue("declineToQueueAWhen", Msg.of("cardsinfo.passOnWhens.button"), lang));
            GMService.addForcePassWhenButtonForFowGM(game, player, buttons);
        }

        if (player.hasRelicReady("heartofixth")) {
            buttons.add(
                    Buttons.blue("exhaustRelic_heartofixth", Msg.of("explore.relic.heartOfIxth.exhaust.button"), lang));
        }

        if (player.hasAbility("planetary_reconfiguration")) {
            TaAbilityHandler.sendPlanetaryReconfigurationStatus(player, game);
        }

        if (player.hasAbility("divination")
                && !ButtonHelperAbilities.getAllOmenDie(game).isEmpty()) {
            StringBuilder omenDice = new StringBuilder();
            for (int omenDie : ButtonHelperAbilities.getAllOmenDie(game)) {
                omenDice.append(' ').append(omenDie);
            }
            omenDice = new StringBuilder(omenDice.toString().trim());
            buttons.add(Buttons.gray(
                    "getOmenDice",
                    Msg.of("cardsinfo.actions.omen.button").with("dice", omenDice.toString()),
                    lang,
                    FactionEmojis.mykomentori));
        }
        if (player.hasLeader("xytherisagent")) {
            buttons.add(XytherisAgent.cardsInfoButton(player));
        }
        if (player.hasAbility("sting_of_the_hive") && XytherisAbilityHandler.hasStingOfTheHiveMines(game)) {
            buttons.add(XytherisAbilityHandler.getStingOfTheHiveMineLedgerButton(player));
        }
        if (player.hasAbility("reflections_of_the_void") && OblivionAbilityHandler.hasReflections(game)) {
            buttons.add(OblivionAbilityHandler.getReflectionLedgerButton(player));
        }
        if (player.hasAbility("fragmentum_unleashed")) {
            buttons.add(StonebornAbilityHandler.getFragmentumTokensInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("stonebornagentdormant")
                || player.hasUnexhaustedLeader("stonebornagentunleashed")) {
            buttons.add(HazorusAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("thronesagent")) {
            buttons.add(ThronesAgent.button(player));
        }
        if (player.hasUnit("aeterna_flagship")) {
            buttons.add(AeternaUnitsHandler.getCryptCapacityInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("revenantagent")) {
            buttons.add(RevenantAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("revenantscrapyardagent")) {
            buttons.add(RevenantScrapyardAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("revenantstonebornagent")) {
            buttons.add(RevenantStratumAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("revenantverydithagent")) {
            buttons.add(RevenantVerydithAgent.cardsInfoButton(player));
        }
        if (player.hasLeaderUnlocked("revenantmyrrhero")) {
            buttons.add(RevenantLeadersHandler.getRevMyrrHeroButton(player));
        }
        if (player.hasPlanet("cineron")
                && !player.getExhaustedPlanetsAbilities().contains("cineron")) {
            buttons.add(ThronesThroneHandler.getCineronButton(player));
        }
        if (player.hasUnexhaustedLeader("verydithagent")) {
            buttons.add(VerydithAgent.cardsInfoButton(player));
        }
        if (player.hasUnexhaustedLeader("thurvialiagent")) {
            buttons.add(HopeOfTheCosmosAgent.cardsInfoButton(player));
        }
        buttons.addAll(KaltrimBreakthroughHandler.getEchoOperativesRepairButtons(game, player));
        if (player.hasReadyBreakthrough("sarcosabt")) {
            buttons.add(SarcosaBreakthroughHandler.getGraveholdButton(player));
        }
        if (player.hasTechReady("l4_br")) {
            buttons.add(Buttons.gray(
                    player.factionButtonChecker() + "repairUnitsL4",
                    Msg.of("common.repairAllDamagedUnits.button"),
                    lang,
                    FactionEmojis.Letnev));
        }
        Button viralEntanglementButton = BlueReverieTechHelper.getViralEntanglementButton(player);
        if (viralEntanglementButton != null) {
            buttons.add(viralEntanglementButton);
        }
        Button doubleDragonsDeploy = ThurvialiUnitHandler.getDoubleDragonsDeployButton(game, player);
        if (doubleDragonsDeploy != null) {
            buttons.add(doubleDragonsDeploy);
        }
        Button diplomaticBoonButton = LostLegaciesRelicHandler.getDiplomaticBoonCardsInfoButton(game, player);
        if (diplomaticBoonButton != null) buttons.add(diplomaticBoonButton);
        if (game.isMonumentsMode()) {
            if (MonumentsService.isMonumentOnBoard(game, player, "saar_monument")) {
                buttons.add(MonumentsButtonHandler.getSaarMonumentButton(player));
            }
            if (MonumentsService.isMonumentOnBoard(game, player, "edyn_monument")
                    && MonumentsService.isMonumentReady(game, player, "edyn_monument")) {
                buttons.add(MonumentsDSButtonHandler.getTwilightThroneButton(player));
            }
            if (MonumentsService.hasMonument(game, player, "rhodun_monumentback")) {
                buttons.add(MonumentsDSButtonHandler.getReliquatFlipButton(player));
            }
        }
        if (ActionCardHelper.usesPlots(player)) {
            buttons.add(Buttons.localizedInfoButton(Buttons.REFRESH_PLOT_INFO, lang));
        }
        buttons.add(Buttons.gray("offerPlayerPref", Msg.of("cardsinfo.playerSettings.button"), lang));
        buttons.add(Buttons.gray("searchMyGames", Msg.of("cardsinfo.listMyGames.button"), lang));
        buttons.add(Buttons.green("showObjInfo_both", Msg.of("cardsinfo.scoringInfo.button"), lang));
        buttons.add(Buttons.gray("chooseMapView", Msg.of("cardsinfo.mapFeatures.button"), lang));
        boolean hadAnyUnplayedSCs = false;
        for (Integer SC : player.getSCs()) {
            if (!game.getPlayedSCs().contains(SC)) {
                hadAnyUnplayedSCs = true;
            }
        }
        if (!hadAnyUnplayedSCs) {
            buttons.add(Buttons.red(
                    "resolvePreassignment_Pre Pass " + player.getFaction(),
                    Msg.of("cardsinfo.passOnNextTurn.button"),
                    lang));
        }
        buttons.add(Buttons.refreshInfo(lang));

        List<String> phasesBeforeAction = List.of("miltydraft", "action", "strategy", "playerSetup");
        boolean hasSummary = false;
        for (int x = 1; x <= game.getRound(); ++x) {
            if (!game.getStoredValue("endofround" + x + player.getFaction()).isEmpty()) hasSummary = true;
        }
        if (game.getRound() > 1 || !phasesBeforeAction.contains(game.getPhaseOfGame()) || hasSummary) {
            // after the Action Phase round 1, show the edit summary button by default
            buttons.add(Buttons.editSummaries(lang));
        }
        buttons.add(Buttons.postNotepad(lang));
        buttons.add(Buttons.editNotepad(lang));
        buttons.add(Buttons.green("cardsInfo", Msg.of("cardsinfo.refresh.button"), lang));
        if (!KnownCardsService.getKnownCardHandEmbeds(game, player).isEmpty()) {
            buttons.add(Buttons.gray(
                    "showKnownCardHands", Msg.of("cardsinfo.showKnownCardHands.button"), lang, CardEmojis.ActionCard));
        }
        RiftSetModeService.addCapturedUnitsButton(buttons, game);

        String message = Msg.of("cardsinfo.buttons.prompt").build(lang);

        // Refresh the various buttons if they're the last message in the thread
        playerCardsInfoThread
                .retrieveMessageById(player.getCardsInfoThread().getLatestMessageId())
                .queue(
                        msg -> {
                            if (msg != null && message.equals(msg.getContentRaw())) {
                                msg.delete().queue(Consumers.nop(), BotLogger::catchRestError);
                            }
                        },
                        BotLogger::catchRestError);
        MessageHelper.sendMessageToChannelWithButtons(playerCardsInfoThread, message, buttons);
        if (game.isTwilightsFallMode() && game.isFowMode()) {
            MessageHelper.sendMessageToCorrectChannel(
                    player,
                    Msg.of("cardsinfo.genomeShatterReminder")
                            .with("player", Arg.player(player, PlayerForm.REPRESENTATION)));
        }
    }

    private static Msg agentOnSomeoneElse(String faction) {
        return Msg.of("cardsinfo.agentOnSomeoneElse.button").with("faction", Arg.raw(faction));
    }

    private static Msg useAgent(String faction) {
        return Msg.of("cardsinfo.useAgent.button").with("faction", Arg.raw(faction));
    }
}
