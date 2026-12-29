package ti4.discord.interactions.buttons.handlers.faction.homebrew.restrategising;

import java.util.ArrayList;
import java.util.List;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.RelicHelper;
import ti4.message.MessageHelper;
import ti4.model.Mapper;
import ti4.service.relic.SendRelicService;

@UtilityClass
public class DeepOrderHandler {
    private static final String FIRMAMENT = "resfirr";
    private static final String OBSIDIAN = "resobsb";

    private static boolean isObsidianRelic(String relic) {
        return "obsidian".equals(relic) || "absol_obsidian".equals(relic);
    }

    public static void onGain(GenericInteractionCreateEvent event, Game game, Player player, String tech) {
        if (!FIRMAMENT.equals(tech)) return;
        if (player.getRelics().stream().noneMatch(DeepOrderHandler::isObsidianRelic)) {
            Player owner = game.getRealPlayers().stream()
                    .filter(other -> other != player)
                    .filter(other -> other.getRelics().stream().anyMatch(DeepOrderHandler::isObsidianRelic))
                    .findFirst()
                    .orElse(null);
            if (owner == null) {
                revealObsidian(event, game, player);
            } else {
                String relic = owner.getRelics().stream()
                        .filter(DeepOrderHandler::isObsidianRelic)
                        .findFirst()
                        .orElseThrow();
                SendRelicService.handleSendRelic(event, game, owner, player, relic);
                if (player.hasRelic(relic)) RelicHelper.drawRelicAndNotify(owner, event, game);
            }
        }
        if (game.getRealPlayers().stream().anyMatch(other -> "obsidian".equals(other.getFaction()))) {
            flip(player);
        }
    }

    private static void revealObsidian(GenericInteractionCreateEvent event, Game game, Player player) {
        List<String> revealed = new ArrayList<>();
        String obsidian = null;
        while (!game.getAllRelics().isEmpty()) {
            String card = game.drawRelic();
            String alias = card.replaceFirst("extra[0-9]+$", "");
            revealed.add(card);
            if (isObsidianRelic(alias)) {
                obsidian = alias;
                break;
            }
        }
        List<String> names = revealed.stream()
                .map(id -> Mapper.getRelic(id.replaceFirst("extra[0-9]+$", "")))
                .map(model -> model == null ? "Unknown relic" : model.getName())
                .toList();
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " revealed relics for _Deep Order_: "
                        + (names.isEmpty() ? "none" : String.join(", ", names)) + ".");
        if (obsidian != null) revealed.removeLast();
        game.getAllRelics().addAll(revealed);
        game.shuffleRelics();
        if (obsidian == null) {
            MessageHelper.sendMessageToChannel(
                    player.getCorrectChannel(), "The Obsidian was not found in the relic deck.");
            return;
        }
        RelicHelper.gainRelicAndNotify(player, event, game, obsidian, "gained");
    }

    public static void flipForObsidianInPlay(Game game) {
        for (Player player : game.getRealPlayers()) flip(player);
    }

    private static void flip(Player player) {
        boolean owned = player.hasTech(FIRMAMENT);
        boolean factionTech = player.getFactionTechs().contains(FIRMAMENT);
        if (!owned && !factionTech) return;
        if (factionTech) {
            player.removeFactionTech(FIRMAMENT);
            player.addFactionTech(OBSIDIAN);
        }
        if (owned) {
            boolean exhausted = player.getExhaustedTechs().contains(FIRMAMENT);
            player.removeTech(FIRMAMENT);
            player.addTech(OBSIDIAN);
            if (exhausted && !player.getExhaustedTechs().contains(OBSIDIAN))
                player.getExhaustedTechs().add(OBSIDIAN);
        }
        MessageHelper.sendMessageToChannel(
                player.getCorrectChannel(),
                player.getRepresentationNoPing() + " flipped _Deep Order_ to its Obsidian side.");
    }
}
