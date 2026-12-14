package ti4.helpers;

import ti4.game.Game;
import ti4.game.Player;
import ti4.i18n.Arg;
import ti4.i18n.Arg.PlayerForm;
import ti4.i18n.Msg;
import ti4.service.tactical.TacticalMessages;

public final class ActionCardResolvePrompts {

    public enum Target {
        TECHNOLOGY("technology"),
        PLANET("planet"),
        PLANETS("planets"),
        PLAYER("player"),
        SYSTEM_AND_PLAYER("systemAndPlayer"),
        SYSTEM("system"),
        SHIP("ship"),
        SHIPS("ships"),
        SHIP_IF_MULTIPLE("shipIfMultiple"),
        PLANET_IF_MULTIPLE("planetIfMultiple"),
        INFANTRY("infantry"),
        GROUND_FORCES("groundForces"),
        SPACE_DOCK("spaceDock"),
        LAW("law"),
        RETURNED_TECHNOLOGY("returnedTechnology");

        private final String selector;

        Target(String selector) {
            this.selector = selector;
        }
    }

    private final Player player;
    private final Game game;
    private final String cardName;
    private final boolean cancelable;

    public ActionCardResolvePrompts(Player player, Game game, String cardName, boolean cancelable) {
        this.player = player;
        this.game = game;
        this.cardName = cardName;
        this.cancelable = cancelable;
    }

    public String intro() {
        return text(withPlayer(introMsg(Msg.of("ac.target.intro"))));
    }

    public String introBody() {
        return text(introMsg(Msg.of("ac.target.introBody")));
    }

    public String declare(Target target) {
        return intro() + " " + declareSentence(target);
    }

    public String declareInBody(Target target) {
        return introBody() + " " + declareSentence(target);
    }

    public String declareWithPlayer(Target target) {
        return text(withPlayer(Msg.of("ac.target.declareWithPlayer")).with("target", target.selector));
    }

    public String researching() {
        return intro() + " " + text(Msg.of("ac.target.researching"));
    }

    public String retreat() {
        return intro() + text(Msg.of("ac.target.declareRetreat"));
    }

    public String infiltrate() {
        return declare(Target.PLANET) + " " + text(Msg.of("ac.target.infiltrateWarning"));
    }

    public String experimental(boolean gravitonLaserSystemReady) {
        return intro() + (gravitonLaserSystemReady ? "\n" + text(Msg.of("ac.target.declareGls")) : "");
    }

    public String lash() {
        return intro() + "\n" + text(Msg.of("ac.target.lash"));
    }

    public String resolveLabel() {
        return text(Msg.of("ac.resolve.button").with("card", Arg.raw(cardName)));
    }

    public String resolveByAnyoneLabel() {
        return text(Msg.of("ac.resolve.anyone.button").with("card", Arg.raw(cardName)));
    }

    public String strategyCardLabel(int sc, String name) {
        return text(Msg.of("ac.resolve.strategyCard.button")
                .with("sc", String.valueOf(sc))
                .with("name", Arg.raw(name)));
    }

    public String withPlayerText(Msg msg) {
        return text(withPlayer(msg));
    }

    public String text(Msg msg) {
        return TacticalMessages.render(msg, player, game);
    }

    private String declareSentence(Target target) {
        return text(Msg.of("ac.target.declare").with("target", target.selector));
    }

    private Msg introMsg(Msg msg) {
        return msg.with("sabo", cancelable ? "yes" : "no").with("card", Arg.raw(cardName));
    }

    private Msg withPlayer(Msg msg) {
        return msg.with("player", Arg.player(player, PlayerForm.REPRESENTATION));
    }
}
