package ti4.service.breakthrough;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.ButtonHelper;
import ti4.helpers.Units;
import ti4.i18n.Arg;
import ti4.i18n.Lang;
import ti4.i18n.ModelType;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.model.UnitModel;

@UtilityClass
public class ValefarZService {

    @ButtonHandler("valefarZ_")
    public void resolveValefarZ(ButtonInteractionEvent event, Game game, Player nekro, String buttonID) {
        Player victim = game.getPlayerFromColorOrFaction(buttonID.replace("valefarZ_", ""));
        if (victim == null) return;
        UnitModel fs = victim.getUnitByBaseType("flagship");
        if (fs == null) {
            MessageHelper.sendMessageToChannel(
                    nekro.getCorrectChannel(),
                    Msg.of("faction.targetNoFlagship").build(game));
            return;
        }
        SupportedLanguage lang = Lang.of(game);
        String flagship = fs.getNameRepresentation(null, lang);
        String englishAbility = fs.getAbility()
                .orElseGet(() -> Msg.of("faction.valefarZ.noAbility")
                        .with("flagship", flagship)
                        .build(lang));
        String msg = Msg.of("faction.valefarZ.placed")
                .with("breakthrough", Arg.model(ModelType.BREAKTHROUGH, "nekrobt"))
                .with("faction", shortFactionNameOrColorInFog(victim, lang))
                .with("flagship", flagship)
                .with(
                        "ability",
                        Mapper.getLocalizedText().field(ModelType.UNIT, fs.getAlias(), "ability", englishAbility, lang))
                .build(lang);

        game.setStoredValue("valefarZ", game.getStoredValue("valefarZ") + victim.getFaction() + "|");
        MessageHelper.sendMessageToChannel(nekro.getCorrectChannel(), msg);
        ButtonHelper.deleteMessage(event);
    }

    private String shortFactionNameOrColorInFog(Player player, SupportedLanguage lang) {
        if (player.getGame().isFowMode()) return player.getLocalizedColorName();
        String englishName = player.getFactionModel().getShortName();
        return Mapper.getLocalizedText().shortName(ModelType.FACTION, player.getFaction(), englishName, lang);
    }

    public boolean hasFlagshipAbility(Game game, Player player, String flagship) {
        if (player == null) return false;
        if (player.getUnitsOwned().contains(flagship)) return true;

        // Check for Valefar Z
        if (player.hasUnlockedBreakthrough("nekrobt")) {
            String valefarZ = game.getStoredValue("valefarZ");
            for (Player p : game.getPlayers().values()) {
                if (p.getUnitsOwned().contains(flagship) && valefarZ.contains(p.getFaction())) {
                    return true;
                }
            }
        }
        return false;
    }

    public List<String> getFlagshipAbilitys(Game game, Player player) {
        List<String> abilities = new ArrayList<>();
        if (player == null) return abilities;
        abilities.add(player.getUnitByType(Units.UnitType.Flagship).getAlias());
        // Check for Valefar Z
        if (player.hasUnlockedBreakthrough("nekrobt")) {
            String valefarZ = game.getStoredValue("valefarZ");
            for (Player p : game.getPlayers().values()) {
                if (valefarZ.contains(p.getFaction())) {
                    abilities.add(p.getUnitByType(Units.UnitType.Flagship).getAlias());
                }
            }
        }
        return abilities;
    }

    public boolean hasAnyFlagshipAbility(Game game, Player player, String... flagships) {
        if (player == null) return false;
        for (String fs : flagships) {
            if (hasFlagshipAbility(game, player, fs)) {
                return true;
            }
        }
        return false;
    }

    public List<Player> getAllPlayersWithFlagships(Game game, String... flagships) {
        List<Player> players = new ArrayList<>();
        for (Player player : game.getRealPlayers()) {
            if (hasAnyFlagshipAbility(game, player, flagships)) {
                players.add(player);
            }
        }
        return players;
    }
}
