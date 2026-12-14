package ti4.service.info;

import java.util.List;
import ti4.discord.interactions.buttons.handlers.faction.base.xxcha.XxchaComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.axis.AxisComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.lizho.LizhoComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.olradin.OlradinComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.toldar.ToldarComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.discordantstars.zealots.ZealotsComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.admins.AdminsComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.bloom.BloomComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.deep.DeepComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.iron.IronComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.migo.MigoComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.beans.ta.TaComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.BelkoseaComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.bluereverie.XinComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.frmisc.xyrix.XyrixComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.gamma.CladeComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.goose.vaettir.VaettirComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.keleresplus.DrahnComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.keleresplus.KeleresPlusComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.nomadfalcon.CouncilorsComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.aeterna.AeternaComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.arcanum.ArcanumComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.morpha.MorphaComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.revenant.RevenantComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.scrapyard.ScrapyardComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.stoneborn.StonebornComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thrones.ThronesComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.thurviali.ThurvialiComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.theodisi.veylor.VeylorComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.homebrew.wftv.arvaxi.ArvaxiComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.firmament.FirmamentComponentExtras;
import ti4.discord.interactions.buttons.handlers.faction.thundersedge.keleres.KeleresComponentExtras;

public final class FactionComponentExtrasCatalog {
    private FactionComponentExtrasCatalog() {}

    public static final List<FactionComponentExtras> EXTRAS = List.of(
            new AdminsComponentExtras(),
            new AeternaComponentExtras(),
            new ArcanumComponentExtras(),
            new ArvaxiComponentExtras(),
            new AxisComponentExtras(),
            new BelkoseaComponentExtras(),
            new BloomComponentExtras(),
            new CladeComponentExtras(),
            new CouncilorsComponentExtras(),
            new DeepComponentExtras(),
            new DrahnComponentExtras(),
            new FirmamentComponentExtras(),
            new IronComponentExtras(),
            new KeleresComponentExtras("keleresa"),
            new KeleresComponentExtras("keleresm"),
            new KeleresComponentExtras("keleresx"),
            new KeleresPlusComponentExtras(),
            new LizhoComponentExtras(),
            new MigoComponentExtras(),
            new MorphaComponentExtras(),
            new OlradinComponentExtras(),
            new RevenantComponentExtras(),
            new ScrapyardComponentExtras(),
            new StonebornComponentExtras(),
            new TaComponentExtras(),
            new ThronesComponentExtras(),
            new ThurvialiComponentExtras(),
            new ToldarComponentExtras(),
            new VaettirComponentExtras(),
            new VeylorComponentExtras(),
            new XinComponentExtras(),
            new XxchaComponentExtras(),
            new XyrixComponentExtras(),
            new ZealotsComponentExtras());
}
