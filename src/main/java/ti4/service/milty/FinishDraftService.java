package ti4.service.milty;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.entities.emoji.Emoji;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import ti4.discord.interactions.buttons.Buttons;
import ti4.game.Game;
import ti4.game.Player;
import ti4.helpers.MapTemplateHelper;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.logging.BotLogger;
import ti4.logging.LogOrigin;
import ti4.message.MessageHelper;
import ti4.model.FactionModel;
import ti4.model.Mapper;
import ti4.service.draft.PlayerSetupService;
import ti4.service.draft.PlayerSetupState;
import ti4.service.map.AddTileListService;
import ti4.service.milty.MiltyDraftManager.PlayerDraft;

@UtilityClass
class FinishDraftService {

    private FactionModel determineKeleresFlavor(MiltyDraftManager manager, Game game) {
        List<String> flavors = List.of("mentak", "xxcha", "argent");
        List<String> valid =
                flavors.stream().filter(Predicate.not(manager::isFactionTaken)).toList();
        String preset = game.getStoredValue("keleresFlavorPreset");
        if (valid.contains(preset)) return Mapper.getFaction("keleres" + preset.charAt(0));
        if (valid.size() == 1) {
            preset = valid.getFirst();
            return Mapper.getFaction("keleres" + preset.charAt(0));
        }
        return null;
    }

    public boolean finishDraft(GenericInteractionCreateEvent event, MiltyDraftManager manager, Game game) {
        MessageChannel mainGameChannel = game.getMainGameChannel();
        boolean mapChanged = false;
        MiltyDraftEventRecorder.recordEnded(game, manager);
        try {
            mapChanged = MiltyDraftHelper.buildPartialMap(game);
            boolean keleresExists = false;
            for (String playerId : manager.getPlayers()) {
                Player player = game.getPlayer(playerId);
                PlayerDraft picks = manager.getPlayerDraft(playerId);
                String faction = picks.getFaction();
                String pos = MapTemplateHelper.getPlayerHomeSystemLocation(picks, manager.getMapTemplate());
                boolean speaker = picks.getPosition() == 1;

                if (faction.startsWith("keleres")) {
                    FactionModel preset = determineKeleresFlavor(manager, game);
                    if (preset != null) {
                        faction = preset.getAlias();
                    } else {
                        faction = null;
                        keleresExists = true;
                        Set<String> allowed = new HashSet<>(Set.of("mentak", "xxcha", "argent"));
                        for (PlayerDraft pd : manager.getDraft().values()) {
                            allowed.remove(pd.getFaction());
                        }
                        List<Button> buttons = new ArrayList<>();
                        String message = player.getPing() + " "
                                + Texts.getBean().render(Msg.of("setup.milty.end.choose"), Lang.of(game), game);
                        if (allowed.isEmpty()) {
                            MessageHelper.sendMessageToPlayerCardsInfoThread(
                                    player, Texts.getBean().render(Msg.of("setup.milty.end.any"), Lang.of(game), game));
                            allowed.addAll(Set.of("mentak", "xxcha", "argent"));
                        }
                        for (String flavor : allowed) {
                            String emoji = Mapper.getFaction(flavor).getFactionEmoji();
                            String keleres = "keleres" + flavor.charAt(0);
                            String id = String.format(
                                    "setupStep5_%s_%s_%s_%s_%s",
                                    player.getUserID(), keleres, null, pos, speaker ? "yes" : "no");
                            String msg = "Keleres (" + flavor + ")";
                            Button butt = Buttons.green(id, msg).withEmoji(Emoji.fromFormatted(emoji));
                            buttons.add(butt);
                        }
                        MessageHelper.sendMessageToChannelWithButtonsAndNoUndo(
                                player.getCardsInfoThread(), message, buttons);
                    }
                }

                if (faction != null) {
                    PlayerSetupState setupState = new PlayerSetupState(faction, pos, speaker);
                    PlayerSetupService.setupPlayer(setupState, player, game, event);
                }
            }
            game.setPhaseOfGame("playerSetup");
            AddTileListService.finishSetup(game, event);
            if (keleresExists) {
                MessageHelper.sendMessageToChannel(
                        game.getActionsChannel(),
                        "## " + game.getPing() + " "
                                + Texts.getBean().render(Msg.of("setup.milty.end.wait"), Lang.of(game), game));
            }
            game.getMiltyDraftManager().setFinished(true);
        } catch (Exception e) {
            StringBuilder error = new StringBuilder(
                    Texts.getBean().render(Msg.of("setup.milty.end.manual"), Lang.of(game), game) + " ");
            List<PlayerDraft> speakerOrdered = manager.getDraft().values().stream()
                    .sorted(Comparator.comparing(PlayerDraft::getPosition))
                    .toList();
            int index = 1;
            for (PlayerDraft d : speakerOrdered) {
                error.append('\n')
                        .append(index)
                        .append(". ")
                        .append(d.getSlice().ttsString());
            }
            MessageHelper.sendMessageToChannel(mainGameChannel, error.toString());
            BotLogger.error(new LogOrigin(event, game), e.getMessage(), e);
        }
        return mapChanged;
    }
}
