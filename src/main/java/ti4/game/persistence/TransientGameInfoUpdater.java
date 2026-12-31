package ti4.game.persistence;

import java.util.ArrayList;
import java.util.Set;
import lombok.experimental.UtilityClass;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.choir.ChoirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoUnitHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.brynfolk.BrynfolkAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirAbilityHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising.KeeperCarapaceHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithLeadersHandler;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorUnitHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.MonumentsBRButtonHandler;
import ti4.discord.interactions.buttons.handlers.unit.monuments.TheodisiMonumentsHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.DiscordantStarsHelper;
import ti4.helpers.bluereverie.BlueReverieTechHelper;
import ti4.helpers.thundersedge.TeHelperGeneral;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.service.breakthrough.RohdhnaBreakthroughService;
import ti4.service.game.MonumentsService;
import ti4.service.leader.CommanderUnlockCheckService;

@UtilityClass
class TransientGameInfoUpdater {

    static void update(Game game) {
        try {
            ButtonHelperFactionSpecific.checkIihqAttachment(game);
            DiscordantStarsHelper.checkGardenWorlds(game);
            DiscordantStarsHelper.checkTFTerraform(game);
            TheodisiMonumentsHandler.syncNewColonyTraits(game);
            DiscordantStarsHelper.checkBRTaranisCrest(game);
            DiscordantStarsHelper.checkSigil(game);
            DiscordantStarsHelper.checkOlradinMech(game);
            VeylorUnitHandler.checkVeylorMech(game);
            VerydithLeadersHandler.checkVerydithCommander(game);
            DiscordantStarsHelper.checkUltimateAuthority(game);
            MonumentsService.syncZelianAsteroidFieldToken(game);
            TeHelperGeneral.checkTransientInfo(game);
            BlueReverieTechHelper.syncEcologicalEngineeringAttachments(game);
            MigoUnitHandler.syncNevermen(game);
            MigoLeadersHandler.syncMigoCommanderBonus(game);
            VaettirAbilityHandler.syncOldGrowthRootCards(game);
            KeeperCarapaceHandler.syncAttachments(game);
            for (Player player : game.getRealPlayers()) {
                ChoirAbilityHandler.syncMorbidHarmony(player);
                RohdhnaBreakthroughService.syncStations(game, player);
                BrynfolkAbilityHandler.syncBlotLegendaryAbility(player, game);
                BloomAbilityHandler.syncCoexistingAbilities(game, player);
                MigoAbilityHandler.syncHarvestCards(game, player);
                MonumentsBRButtonHandler.checkMonumentHonorDishonorFlip(game, player);
                MonumentsBRButtonHandler.checkDishonorMonumentCondition(game, player);
                CommanderUnlockCheckService.checkPlayer(player, "migo", "ta", "choir");
            }
        } catch (Exception e) {
            BotLogger.error(
                    new LogOrigin(game), "Error adding transient attachment tokens for game " + game.getName(), e);
        }
    }

    static void removePlanetsMissingFromTheGame(Game game) {
        Set<String> knownPlanets = game.getPlanetsInfo().keySet();
        for (Player player : game.getPlayers().values()) {
            for (String planet : new ArrayList<>(player.getPlanets())) {
                if (!knownPlanets.contains(planet)) {
                    player.removePlanet(planet);
                    BotLogger.warning(
                            new LogOrigin(player),
                            "Planet " + planet + " not found in game " + game.getName()
                                    + ". Removed planet from player.");
                }
            }
        }
    }
}
