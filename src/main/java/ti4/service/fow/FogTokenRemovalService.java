package ti4.service.fow;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import lombok.experimental.UtilityClass;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.components.label.Label;
import net.dv8tion.jda.api.components.textinput.TextInput;
import net.dv8tion.jda.api.components.textinput.TextInputStyle;
import net.dv8tion.jda.api.events.interaction.GenericInteractionCreateEvent;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.modals.Modal;
import org.apache.commons.lang3.function.Consumers;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.routing.ButtonHandler;
import ti4.discord.interactions.routing.ModalHandler;
import ti4.game.Game;
import ti4.game.Player;
import ti4.game.Tile;
import ti4.helpers.ButtonHelper;
import ti4.helpers.ButtonHelperFactionSpecific;
import ti4.helpers.ButtonHelperSCs;
import ti4.helpers.CommandCounterHelper;
import ti4.helpers.FoWHelper;
import ti4.helpers.Helper;
import ti4.helpers.RandomHelper;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.FracturePositions;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.logging.BotLogger;
import ti4.message.MessageHelper;
import ti4.service.RemoveCommandCounterService;

@UtilityClass
public class FogTokenRemovalService {

    private static final String REMOVE = "fogTokenRemove_";
    private static final String RANDOM = "fogTokenRandom_";
    private static final String NEGOTIATE = "fogTokenNegotiate_";
    private static final String NEGOTIATE_RESOLVE = "fogTokenNegotiateResolve_";
    private static final String POSITION = "position";
    private static final String MAHACT = "mahact";
    private static final String FLUX = "flux";

    public static void startMahactAgent(GenericInteractionCreateEvent event, Game game, Player mahact, int sc) {
        offer(event, game, mahact, MAHACT, String.valueOf(sc));
    }

    public static void startFlux(ButtonInteractionEvent event, Game game, Player remover, Player owner) {
        offer(event, game, remover, FLUX, owner.getFaction());
    }

    private static void offer(
            GenericInteractionCreateEvent event, Game game, Player remover, String kind, String target) {
        Player owner = owner(game, kind, target);
        List<Tile> ownerTokens = owner == null ? List.of() : ButtonHelper.getTilesWithYourCC(owner, game, event);
        if (ownerTokens.isEmpty()) {
            fizzle(game, remover, kind, target, "board");
            return;
        }
        String checker = remover.factionButtonChecker();
        String ref = kind + "~" + target;
        Set<String> visible = FoWHelper.getTilePositionsToShow(game, remover);
        List<Button> buttons = new ArrayList<>();
        for (Tile tile : ownerTokens) {
            if (visible.contains(tile.getPosition())) {
                buttons.add(Buttons.green(
                        checker + REMOVE + ref + "~" + tile.getPosition(),
                        Msg.of("common.resonanceGenerator.remove.button")
                                .with("tile", tile.getRepresentationForButtons(game, remover)),
                        Lang.of(game)));
            }
        }
        buttons.add(Buttons.blue(checker + RANDOM + ref, Msg.of("fow.fogToken.random.button"), Lang.of(game)));
        buttons.add(Buttons.gray(
                checker + NEGOTIATE + ref + "~MDL", Msg.of("fow.fogToken.negotiate.button"), Lang.of(game)));
        game.setStoredValue(offerKey(ref, remover), "open");
        MessageHelper.sendMessageToChannelWithButtons(
                remover.getCorrectChannel(),
                Msg.of("fow.fogToken.choose")
                        .withPlayer(remover, PlayerForm.UNFOGGED)
                        .with("owner", ownerLabel(game, kind, target))
                        .with("effect", effectName(kind))
                        .build(remover),
                buttons);
    }

    @ButtonHandler(REMOVE)
    public static void removeVisible(ButtonInteractionEvent event, Game game, Player remover, String buttonID) {
        String[] parts = buttonID.replace(REMOVE, "").split("~");
        resolve(event, game, remover, parts[0], parts[1], game.getTileByPosition(parts[2]), true);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(RANDOM)
    public static void removeRandom(ButtonInteractionEvent event, Game game, Player remover, String buttonID) {
        String[] parts = buttonID.replace(RANDOM, "").split("~");
        Player owner = owner(game, parts[0], parts[1]);
        List<Tile> ownerTokens = owner == null ? List.of() : ButtonHelper.getTilesWithYourCC(owner, game, event);
        Tile tile = ownerTokens.isEmpty()
                ? null
                : ownerTokens.get(RandomHelper.current().nextInt(ownerTokens.size()));
        resolve(event, game, remover, parts[0], parts[1], tile, false);
        ButtonHelper.deleteMessage(event);
    }

    @ButtonHandler(value = NEGOTIATE, save = false)
    public static void openNegotiation(ButtonInteractionEvent event, Game game, String buttonID) {
        String ref = buttonID.replace(NEGOTIATE, "").replace("~MDL", "");
        TextInput position = TextInput.create(POSITION, TextInputStyle.SHORT)
                .setPlaceholder(Msg.of("fow.factions.tile.placeholder").build(game))
                .setRequiredRange(2, 6)
                .build();
        Modal modal = Modal.create(
                        NEGOTIATE_RESOLVE + ref,
                        Msg.of("fow.fogToken.modal.title").build(game))
                .addComponents(Label.of(Msg.of("fow.fogToken.modal.position").build(game), position))
                .build();
        event.replyModal(modal).queue(Consumers.nop(), BotLogger::catchRestError);
    }

    @ModalHandler(NEGOTIATE_RESOLVE)
    public static void resolveNegotiation(ModalInteractionEvent event, Game game, Player remover) {
        String[] parts = event.getModalId().replace(NEGOTIATE_RESOLVE, "").split("~");
        String position = FracturePositions.canonical(event.getValue(POSITION).getAsString())
                .trim();
        resolve(event, game, remover, parts[0], parts[1], game.getTileByPosition(position), true);
        if (event.getMessage() != null) {
            event.getMessage().delete().queue(Consumers.nop(), BotLogger::catchRestError);
        }
    }

    private static void resolve(
            GenericInteractionCreateEvent event,
            Game game,
            Player remover,
            String kind,
            String target,
            Tile tile,
            boolean nameTileToRemover) {
        String offerKey = offerKey(kind + "~" + target, remover);
        if (game.getStoredValue(offerKey).isEmpty()) {
            MessageHelper.sendMessageToChannel(
                    remover.getCorrectChannel(),
                    Msg.of("fow.fogToken.alreadyResolved")
                            .withPlayer(remover, PlayerForm.UNFOGGED)
                            .build(remover));
            return;
        }
        game.removeStoredValue(offerKey);
        Player owner = owner(game, kind, target);
        if (owner == null || tile == null || !CommandCounterHelper.hasCC(owner, tile)) {
            fizzle(game, remover, kind, target, "there");
            return;
        }
        RemoveCommandCounterService.fromTile(owner.getColor(), tile, game, remover);
        ButtonHelper.resolveAfterCommandTokenRemoved(game, owner, tile);
        String where = nameTileToRemover
                        || FoWHelper.getTilePositionsToShow(game, remover).contains(tile.getPosition())
                ? tile.getRepresentationForButtons(game, remover)
                : Msg.of("fow.fogToken.unseenSystem").build(remover);
        if (MAHACT.equals(kind)) {
            completeMahactFollow(event, game, remover, Integer.parseInt(target), where);
        } else {
            MessageHelper.sendMessageToChannel(
                    remover.getCorrectChannel(),
                    Msg.of("fow.fogToken.removed")
                            .withPlayer(remover, PlayerForm.UNFOGGED)
                            .with("where", where)
                            .build(remover));
        }
        MessageHelper.sendMessageToChannel(
                owner.getCorrectChannel(),
                Msg.of("fow.fogToken.ownerNotice")
                        .withPlayer(owner, PlayerForm.UNFOGGED)
                        .with("tile", tile.getRepresentationForButtons(game, owner))
                        .build(owner));
    }

    private static void completeMahactFollow(
            GenericInteractionCreateEvent event, Game game, Player mahact, int sc, String where) {
        if (!mahact.getFollowedSCs().contains(sc)) {
            ButtonHelperFactionSpecific.resolveVadenSCDebt(mahact, sc, game, event);
        }
        mahact.addFollowedSC(sc, event);
        ButtonHelperSCs.reactToStrategyCardMessage(
                game,
                mahact,
                sc,
                Msg.of("fow.fogToken.mahactFollowed")
                        .with("where", where)
                        .with("card", Helper.getSCName(sc, game))
                        .build(game));
    }

    private static void fizzle(Game game, Player remover, String kind, String target, String reason) {
        boolean mahact = MAHACT.equals(kind);
        String message = Msg.of("fow.fogToken.fizzle")
                .withPlayer(remover, PlayerForm.UNFOGGED)
                .with("effect", effectName(kind))
                .with("reason", reason)
                .with("mahact", Arg.yesNo(mahact))
                .with("card", mahact ? Helper.getSCName(Integer.parseInt(target), game) : "")
                .with("follow", Arg.yesNo(remover.getStrategicCC() > 0))
                .build(remover);
        MessageHelper.sendMessageToChannel(remover.getCorrectChannel(), message);
    }

    private static String offerKey(String ref, Player remover) {
        return "fogTokenOffer_" + ref + "_" + remover.getFaction();
    }

    private static Player owner(Game game, String kind, String target) {
        return MAHACT.equals(kind)
                ? game.getPlayerFromSC(Integer.parseInt(target))
                : game.getPlayerFromColorOrFaction(target);
    }

    private static String ownerLabel(Game game, String kind, String target) {
        if (MAHACT.equals(kind)) {
            return Msg.of("fow.fogToken.owner.sc")
                    .with("card", Helper.getSCName(Integer.parseInt(target), game))
                    .build(game);
        }
        Player owner = game.getPlayerFromColorOrFaction(target);
        return owner == null ? Msg.of("fow.fogToken.owner.unknown").build(game) : owner.getFactionEmojiOrColor();
    }

    private static String effectName(String kind) {
        return MAHACT.equals(kind) ? "Jae Mir Kan" : "Flux";
    }
}
