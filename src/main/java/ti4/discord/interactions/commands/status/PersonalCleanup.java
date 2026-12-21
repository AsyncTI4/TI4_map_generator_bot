package ti4.discord.interactions.commands.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.verydith.VerydithUnitHandler;
import ti4.discord.interactions.commands.GameStateSubcommand;
import ti4.game.Game;
import ti4.game.Leader;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.game.UnitHolder;
import ti4.helpers.Constants;
import ti4.i18n.Arg;
import ti4.i18n.Msg;
import ti4.image.io.ImageResources;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.game.MonumentsService;
import ti4.service.leader.PlayHeroService;
import ti4.service.leader.RefreshLeaderService;

class PersonalCleanup extends GameStateSubcommand {

    public PersonalCleanup() {
        super(Constants.PERSONAL_CLEANUP, "Run Status Phase cleanup for only your faction", true, true);
        addOptions(new OptionData(OptionType.STRING, Constants.CONFIRM, "Confirm command with YES").setRequired(true));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        OptionMapping option = event.getOption(Constants.CONFIRM);
        if (option == null || !"YES".equals(option.getAsString())) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Msg.of("status.command.confirmYes")
                            .with("caseOnly", Arg.raw("YES".equalsIgnoreCase(option.getAsString()) ? "yes" : "no")),
                    getGame());
            return;
        }
        Game game = getGame();
        runStatusCleanup(game);
        MessageHelper.sendMessageToEventChannel(event, Msg.of("status.command.personalCleanupDone"), game);
    }

    private void runStatusCleanup(Game game) {
        Map<String, Tile> tileMap = game.getTileMap();
        Player player = getPlayer();
        String color = player.getColor();
        String ccID = Mapper.getCCID(color);

        for (Tile tile : tileMap.values()) {
            if (tile.hasCC(ccID)) {
                VerydithUnitHandler.offerMechChoice(game, player, tile);
            }
            tile.removeCC(ccID);
            String ccPath = ImageResources.commandToken(ccID);

            Map<String, UnitHolder> unitHolders = tile.getUnitHolders();
            for (UnitHolder unitHolder : unitHolders.values()) {
                unitHolder.removeToken(ccPath);
                unitHolder.removeAllUnitDamage();
            }
        }
        Map<Integer, Boolean> scPlayed = game.getScPlayed();
        for (Map.Entry<Integer, Boolean> sc : scPlayed.entrySet()) {
            if (player.getSCs().contains(sc.getKey())) sc.setValue(false);
        }

        player.setPassed(false);
        Set<Integer> strategyCards = player.getSCs();
        for (int sc : strategyCards) {
            game.setScTradeGood(sc, 0);
        }
        player.clearSCs();
        player.clearFollowedSCs();
        player.clearExhaustedTechs();
        player.clearExhaustedPlanets(true);
        player.clearExhaustedRelics();
        player.clearExhaustedAbilities();
        MonumentsService.readyMonuments(game, player);
        List<Leader> leads = new ArrayList<>(player.getLeaders());
        for (Leader leader : leads) {
            if (!leader.isLocked()) {
                if (leader.isActive()) {
                    PlayHeroService.removeLeader(game, player, player.unsafeGetLeader(leader.getId()));
                } else {
                    RefreshLeaderService.refreshLeader(player, leader, game);
                }
            }
        }
    }
}
