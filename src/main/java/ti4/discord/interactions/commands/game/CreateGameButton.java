package ti4.discord.interactions.commands.game;

import java.util.ArrayList;
import java.util.List;
import net.dv8tion.jda.api.components.buttons.Button;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.interactions.buttons.Buttons;
import ti4.discord.interactions.buttons.handlers.game.CreateGameButtonHandler;
import ti4.discord.interactions.commands.Subcommand;
import ti4.helpers.Constants;
import ti4.i18n.Lang;
import ti4.i18n.Msg;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.CreateGameService;

class CreateGameButton extends Subcommand {

    CreateGameButton() {
        super(Constants.CREATE_GAME_BUTTON, "Create Game Creation Button");
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.GAME_FUN_NAME,
                        "Fun name for the channel; a single underscore alone will generate a random name")
                .setRequired(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER1, "Player1").setRequired(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER2, "Player2"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER3, "Player3"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER4, "Player4"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER5, "Player5"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER6, "Player6"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER7, "Player7"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER8, "Player8"));
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        List<Member> members = new ArrayList<>();
        for (int i = 1; i <= 8; i++) {
            Member member = event.getOption("player" + i, null, OptionMapping::getAsMember);
            if (member == null) {
                continue;
            }
            members.add(member);
        }

        String gameFunName = event.getOption(Constants.GAME_FUN_NAME).getAsString();
        if ("_".equals(gameFunName)) {
            gameFunName = CreateGameService.autoGenerateGameName();
        }

        if (members.isEmpty()) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.createGameButton.provideAtLeastOneValid"),
                                    Lang.of(event, null),
                                    null));
            return;
        }

        List<Button> buttons = new ArrayList<>();
        buttons.add(
                Buttons.blue("launchGame", Msg.of("setup.createGameButton.launchGame.button"), Lang.of(event, null)));
        buttons.add(
                Buttons.green("joinGameList", Msg.of("setup.createGameButton.joinGame.button"), Lang.of(event, null)));
        buttons.add(
                Buttons.red("leaveGameList", Msg.of("setup.createGameButton.leaveGame.button"), Lang.of(event, null)));
        buttons.add(Buttons.gray(
                "editPlayers~MDL", Msg.of("setup.createGameButton.addPlayers.button"), Lang.of(event, null)));
        buttons.add(Buttons.gray(
                "removePlayers~MDL", Msg.of("setup.createGameButton.removePlayers.button"), Lang.of(event, null)));
        buttons.add(Buttons.gray(
                "addSillyName~MDL", Msg.of("setup.createGameButton.setGameName.button"), Lang.of(event, null)));

        String message = Texts.getBean()
                .render(
                        Msg.of("common.action.createGameButton.verify")
                                .with("actor", CreateGameButtonHandler.generateMemberListMessage(members, gameFunName)),
                        Lang.of(event, null),
                        null);
        MessageHelper.sendMessageToChannelWithButtons(event.getChannel(), message, buttons);
    }
}
