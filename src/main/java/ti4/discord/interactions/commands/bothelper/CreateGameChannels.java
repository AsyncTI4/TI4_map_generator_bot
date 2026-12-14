package ti4.discord.interactions.commands.bothelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.entities.channel.concrete.Category;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.interactions.commands.OptionMapping;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import ti4.discord.JdaService;
import ti4.discord.interactions.commands.Subcommand;
import ti4.game.Game;
import ti4.game.persistence.GameManager;
import ti4.helpers.Constants;
import ti4.i18n.Msg;
import ti4.i18n.SupportedLanguage;
import ti4.i18n.Texts;
import ti4.message.MessageHelper;
import ti4.service.game.CreateGameService;

class CreateGameChannels extends Subcommand {

    private static final String LANGUAGE = "language";

    CreateGameChannels() {
        super(Constants.CREATE_GAME_CHANNELS, "Create Role and Game Channels for a New Game");
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.GAME_FUN_NAME,
                        "Fun Name for the Channel - e.g. pbd###-fun-name-goes-here")
                .setRequired(true));
        addOptions(new OptionData(
                        OptionType.USER,
                        Constants.PLAYER1,
                        "Player1 @playerName - this will be the game owner, who will complete /game setup")
                .setRequired(true));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER2, "Player2 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER3, "Player3 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER4, "Player4 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER5, "Player5 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER6, "Player6 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER7, "Player7 @playerName"));
        addOptions(new OptionData(OptionType.USER, Constants.PLAYER8, "Player8 @playerName"));
        addOptions(new OptionData(
                OptionType.STRING, Constants.GAME_NAME, "Override default game/role name (next pbd###)"));
        addOptions(new OptionData(
                        OptionType.STRING,
                        Constants.CATEGORY,
                        "Override default Category #category-name (PBD #XYZ-ZYX)")
                .setAutoComplete(true));
        OptionData language = new OptionData(OptionType.STRING, LANGUAGE, "Game language (default English)");
        for (SupportedLanguage supported : SupportedLanguage.playerSelectable()) {
            language.addChoice(supported.englishName(), supported.tag());
        }
        addOptions(language);
    }

    @Override
    public void execute(SlashCommandInteractionEvent event) {
        SupportedLanguage language = chosenLanguage(event);
        OptionMapping gameNameOption = event.getOption(Constants.GAME_NAME);
        String gameName;
        if (gameNameOption != null) {
            gameName = gameNameOption.getAsString();
        } else {
            gameName = CreateGameService.getNextPbdGameName();
        }
        if (CreateGameService.gameOrRoleAlreadyExists(gameName)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean().render(Msg.of("setup.createError.exists").with("name", gameName), language, null));
            return;
        }

        // CHECK IF GIVEN CATEGORY IS VALID
        String categoryChannelName = event.getOption(Constants.CATEGORY, null, OptionMapping::getAsString);
        Category categoryChannel = null;
        if (categoryChannelName != null && !categoryChannelName.isEmpty()) {
            List<Category> categoriesWithName = JdaService.jda.getCategoriesByName(categoryChannelName, false);
            if (categoriesWithName.size() > 1) {
                MessageHelper.sendMessageToEventChannel(
                        event, Texts.getBean().render(Msg.of("setup.createError.multiple"), language, null));
                return;
            } else if (categoriesWithName.isEmpty()) {
                MessageHelper.sendMessageToEventChannel(
                        event, Texts.getBean().render(Msg.of("setup.createError.missing"), language, null));
                return;
            } else {
                categoryChannel = JdaService.jda
                        .getCategoriesByName(categoryChannelName, false)
                        .getFirst();
            }
        } else { // CATEGORY WAS NOT PROVIDED, FIND OR CREATE ONE
            categoryChannelName = CreateGameService.getCategoryNameForGame(gameName);
            if (categoryChannelName == null) {
                MessageHelper.sendMessageToEventChannel(
                        event, Texts.getBean().render(Msg.of("setup.createError.manual"), language, null));
                return;
            }
            List<Category> categories = CreateGameService.getAllAvailablePBDCategories();
            for (Category category : categories) {
                if (category.getName().startsWith(categoryChannelName)) {
                    categoryChannel = category;
                    break;
                }
            }
            if (categoryChannel == null) categoryChannel = CreateGameService.createNewGameCategory(categoryChannelName);
            if (categoryChannel == null) {
                MessageHelper.sendMessageToEventChannel(
                        event,
                        Texts.getBean()
                                .render(
                                        Msg.of("setup.createError.find").with("name", categoryChannelName),
                                        language,
                                        null));
                return;
            }
        }

        // CHECK IF CATEGORY EXISTS
        if (categoryChannel == null || categoryChannel.getType() != ChannelType.CATEGORY) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.createError.invalid").with("name", categoryChannelName),
                                    language,
                                    null));
            return;
        }

        // CHECK IF SERVER CAN SUPPORT A NEW GAME
        Guild guild = categoryChannel.getGuild();
        if (!CreateGameService.serverCanHostNewGame(guild)) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.createError.server").with("server", guild.getName()),
                                    language,
                                    null));
            return;
        }

        // CHECK IF CATEGORY HAS ROOM
        Category category = categoryChannel;
        if (category.getChannels().size() > 48) {
            MessageHelper.sendMessageToEventChannel(
                    event,
                    Texts.getBean()
                            .render(
                                    Msg.of("setup.createError.full")
                                            .with("name", category.getName())
                                            .with("server", guild.getName()),
                                    language,
                                    null));
            return;
        }

        // PLAYERS
        List<Member> members = new ArrayList<>();
        Member gameOwner = null;
        for (int i = 1; i <= 8; i++) {
            if (Objects.nonNull(event.getOption("player" + i))) {
                Member member = event.getOption("player" + i).getAsMember();
                if (member != null) members.add(member);
                if (gameOwner == null) gameOwner = member;
            } else {
                break;
            }
        }
        String gameFunName = event.getOption(Constants.GAME_FUN_NAME).getAsString();

        Game game = CreateGameService.createGameChannels(
                members, event, gameFunName, gameName, gameOwner, categoryChannel, language);
        if (game != null) {
            GameManager.save(game, "Created game channels");
        }
    }

    private static SupportedLanguage chosenLanguage(SlashCommandInteractionEvent event) {
        return SupportedLanguage.fromTag(event.getOption(LANGUAGE, null, OptionMapping::getAsString));
    }
}
