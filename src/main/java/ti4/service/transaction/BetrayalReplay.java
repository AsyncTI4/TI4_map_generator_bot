package ti4.service.transaction;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import ti4.game.Player;

final class BetrayalReplay {

    record Haul(Player betrayer, Player betrayed) {}

    private static final class Goods {
        private final Player owner;
        private final int direction;
        private int position;

        private Goods(Player owner, int position, int direction) {
            this.owner = owner;
            this.position = position;
            this.direction = direction;
        }
    }

    private final List<Player> chain;
    private final Collection<Player> betrayers;
    private final List<Goods> goods = new ArrayList<>();

    private BetrayalReplay(List<Player> chain, Collection<Player> betrayers, Collection<Player> sidesWithGoods) {
        this.chain = chain;
        this.betrayers = betrayers;
        if (sidesWithGoods.contains(chain.getFirst())) goods.add(new Goods(chain.getFirst(), 0, 1));
        if (sidesWithGoods.contains(chain.getLast())) goods.add(new Goods(chain.getLast(), chain.size() - 1, -1));
    }

    static List<Haul> firstHauls(
            List<Player> chain,
            Collection<Player> betrayers,
            Collection<Player> sidesWithGoods,
            List<Player> turnCycle) {
        BetrayalReplay replay = new BetrayalReplay(chain, betrayers, sidesWithGoods);
        for (int round = 0; round < chain.size(); round++) {
            for (Player active : turnCycle) {
                List<Haul> hauls = replay.playTurn(active);
                if (!hauls.isEmpty()) return hauls;
            }
        }
        return List.of();
    }

    private List<Haul> playTurn(Player active) {
        int seat = chain.indexOf(active);
        if (seat < 0) return List.of();
        for (Goods travelling : goods) {
            if (travelling.position + travelling.direction == seat && passesOn(travelling)) {
                travelling.position = seat;
            }
        }
        for (Goods travelling : goods) {
            if (travelling.position == seat && passesOn(travelling)) {
                travelling.position += travelling.direction;
            }
        }
        return goods.stream()
                .filter(travelling -> betrayers.contains(chain.get(travelling.position)))
                .map(travelling -> new Haul(chain.get(travelling.position), travelling.owner))
                .toList();
    }

    private boolean passesOn(Goods travelling) {
        int next = travelling.position + travelling.direction;
        return next >= 0 && next < chain.size() && !betrayers.contains(chain.get(travelling.position));
    }
}
