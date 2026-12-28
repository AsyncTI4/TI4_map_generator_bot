package ti4.ai.component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.experimental.UtilityClass;
import ti4.ai.arborec.ArborecKit;
import ti4.ai.argent.ArgentKit;
import ti4.ai.bastion.BastionKit;
import ti4.ai.brain.AiDecision;
import ti4.ai.brain.AiTurnContext;
import ti4.ai.cabal.CabalKit;
import ti4.ai.crimson.CrimsonKit;
import ti4.ai.deepwrought.DeepwroughtKit;
import ti4.ai.empyrean.EmpyreanKit;
import ti4.ai.firmament.FirmamentKit;
import ti4.ai.firmament.ObsidianKit;
import ti4.ai.ghost.CreussKit;
import ti4.ai.keleres.AgencySupplyNetwork;
import ti4.ai.keleres.KeleresKit;
import ti4.ai.mahact.MahactKit;
import ti4.ai.mentak.MentakKit;
import ti4.ai.muaat.MuaatKit;
import ti4.ai.naaz.NaazKit;
import ti4.ai.nomad.NomadKit;
import ti4.ai.perception.AiPrompt;
import ti4.ai.ralnel.RalnelKit;
import ti4.ai.saar.SaarKit;
import ti4.ai.titans.TitansKit;
import ti4.ai.turn.ComponentChoice;
import ti4.ai.yssaril.YssarilKit;

@UtilityClass
public class FactionKits {

    private static final List<FactionKit> KITS = List.of(
            new ArborecKit(),
            new CreussKit(),
            new MentakKit(),
            new MuaatKit(),
            new SaarKit(),
            new YssarilKit(),
            new ArgentKit(),
            new CabalKit(),
            new EmpyreanKit(),
            new MahactKit(),
            new NomadKit(),
            new NaazKit(),
            new TitansKit(),
            new BastionKit(),
            new DeepwroughtKit(),
            new CrimsonKit(),
            new RalnelKit(),
            new KeleresKit(),
            new FirmamentKit(),
            new ObsidianKit());
    private static final List<ButtonChoice> CHOICES =
            KITS.stream().flatMap(kit -> kit.choices().stream()).toList();
    private static final List<ComponentAbility> ABILITIES =
            KITS.stream().flatMap(kit -> kit.abilities().stream()).toList();
    private static final List<String> PRODUCTION_SOURCES = List.of("arboHeroBuild", "muaatagent");
    private static final List<ButtonChoice> PLACEMENTS = List.of(
            ButtonChoice.of(
                            "place the structure where it helps most",
                            "placeOneNDone_skipbuild_pds_",
                            "placeOneNDone_skipbuild_sd_")
                    .scoredBy(Common::structureSite),
            ButtonChoice.of("place the unit where it helps most", "placeOneNDone_skipbuild_")
                    .scoredBy(Common::groundDrop));

    public static Optional<AiDecision> choose(AiTurnContext context) {
        return ChoiceRules.next(context, CHOICES);
    }

    public static Optional<AiDecision> place(AiTurnContext context) {
        return ChoiceRules.next(context, PLACEMENTS);
    }

    public static Optional<AiDecision> produce(AiTurnContext context) {
        return AgencySupplyNetwork.produce(context).or(() -> ProductionPrompts.next(context, PRODUCTION_SOURCES));
    }

    public static List<ComponentChoice> options(AiTurnContext context, List<AiPrompt> thisTurn) {
        return ComponentAbilityRules.options(context, thisTurn, ABILITIES);
    }

    public static Optional<AiDecision> insteadOfTacticalAction(AiTurnContext context, List<AiPrompt> thisTurn) {
        return ComponentAbilityRules.insteadOfTacticalAction(context, thisTurn, ABILITIES);
    }

    public static Optional<AiDecision> beforePassing(AiTurnContext context, List<AiPrompt> thisTurn) {
        return ComponentAbilityRules.beforePassing(context, thisTurn, ABILITIES);
    }

    static List<ComponentAbility> abilities() {
        return ABILITIES;
    }

    public static Set<String> windowPrefixes() {
        return CHOICES.stream().flatMap(choice -> choice.prefixes().stream()).collect(Collectors.toUnmodifiableSet());
    }
}
