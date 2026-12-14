package ti4.service.emoji;

import java.util.Objects;
import javax.annotation.Nullable;
import org.jetbrains.annotations.NotNull;

public enum FactionEmojis implements TI4Emoji {

    // base
    Arborec,
    Ghost,
    Hacan,
    Jolnar,
    L1Z1X,
    Letnev,
    Mentak,
    Muaat,
    Naalu,
    Nekro,
    Saar,
    Sardakk,
    Sol,
    Winnu,
    Xxcha,
    Yin,
    Yssaril,

    // Prophecy of Kings
    Argent,
    Cabal,
    Empyrean,
    Mahact,
    Naaz,
    Nomad,
    Titans,
    Keleres,
    RedCreuss,

    // Thunder's Edge
    Ralnel,
    Crimson,
    Bastion,
    Deepwrought,
    Firmament,
    Obsidian,
    Firma_Obs,
    Neutral,

    // Twilight's Fall
    redtf,
    greentf,
    blacktf,
    pinktf,
    purpletf,
    yellowtf,
    bluetf,
    orangetf,

    // Twilight Kart
    redtknova,
    orangetknova,
    yellowtknova,
    greentknova,
    bluetknova,
    purpletknova,
    pinktknova,
    blacktknova,

    // BR TF
    whitetf,

    // Discordant Stars
    augers,
    axis,
    bentor,
    celdauri,
    cheiran,
    cymiae,
    dihmohn,
    edyn,
    florzen,
    freesystems,
    ghemina, //
    ghoti,
    gledge,
    khrask,
    kjalengard,
    kollecc,
    kolume,
    kortali,
    kyro,
    lanefir,
    lizho,
    mirveda,
    mortheus, //
    mykomentori,
    nivyn,
    nokar,
    olradin,
    rohdhna,
    tnelis,
    vaden,
    vaylerian,
    veldyr,
    zealots,
    zelian,
    uydai,
    pharadn,
    qhet,
    atokera,
    belkosea,
    toldar,
    kaltrim,
    sarcosa,
    xin, //

    // wftv
    arvaxi,
    xan,
    kalora,
    lunarium,
    onyxxa,
    tyris,
    vyserix,
    zephyrion,
    arachian,
    zooid,

    // beans
    iron,
    ta,
    netrunners,
    crystellum,
    dream,
    ashen,
    natau,
    valhavn,
    migo,
    deep,
    bloom,
    choir,

    // goose
    brynfolk,
    jotunn,
    vaettir,
    valdyrjur,

    // luminous
    arachnera,
    psm,
    opa,

    // theodisi
    aeterna,
    arcanum,
    ardentia,
    kairn,
    kryxos,
    myrr,
    oblivion,
    ponthous,
    revenant,
    thrones,
    verydith,
    veylor,
    xytheris,
    vanguard,
    scrapyard,
    stoneborn,
    morpha,
    thurviali,

    // bigcityleif
    nayeenshii,
    thrankir,
    zixxx,

    // nomadfalcon
    erock,
    explanetary,
    councilors,

    // endlesst
    Unfallen,
    Sophon,
    Uempire,
    Riftborn,
    Hissho,
    Uchoir,
    Nakalim,
    Horatio,
    Craver,
    Vaulter,
    Vodyani,
    Lumeris,

    // Franken
    Franken1,
    Franken2,
    Franken3,
    Franken4,
    Franken5,
    Franken6,
    Franken7,
    Franken8, //
    Franken9,
    Franken10,
    Franken11,
    Franken12,
    Franken13,
    Franken14,
    Franken15,
    Franken16, //
    Franken17,
    Franken18,
    Franken19,
    Franken20,
    Franken21,
    Franken22,
    Franken23,
    Franken24,
    Franken25,
    Franken26, //
    // Franken Emblems
    franken_aurilian_vanguard,
    franken_aelorian_clans,
    franken_dakari_hegemony,
    franken_durethian_shard,
    franken_elyndor_consortium, //
    franken_fal_kesh_covenant,
    franken_ghaldir_union,
    franken_helian_imperium,
    franken_jhoran_brotherhood,
    franken_kyrenic_republic, //
    franken_lysarian_order,
    franken_mydran_assembly,
    franken_nyridian_coalition,
    franken_olthax_collective,
    franken_qalorian_federation, //
    franken_prayers_of_trudval,
    franken_rak_thul_tribes,
    franken_sol_tari_dynasty,
    franken_syrketh_conclave,
    franken_thalassian_guild, //
    franken_thraxian_imperium,
    franken_thymarian_league,
    franken_valxian_pact,
    franken_var_sul_syndicate,
    franken_veridian_empire, //
    franken_zel_tharr_dominion,
    franken_zircon_ascendancy,
    franken_zor_thul_matriarchate, //

    // Other (random homebrew)
    Lazax,
    RandomFaction,
    AdminsFaction,
    netharii,
    Drahn, // misc
    Qulane,
    echoes,
    enclave,
    raven,
    syndicate,
    terminator,
    xyrix; // baldrick

    @Override
    public String toString() {
        return emojiString();
    }

    @NotNull
    public static TI4Emoji getFactionIcon(String faction) {
        TI4Emoji factionEmoji = getFactionEmoji(faction);
        return Objects.requireNonNullElse(factionEmoji, TI4Emoji.getRandomizedEmoji(0, null));
    }

    @Nullable
    private static TI4Emoji getFactionEmoji(String faction) {
        if (faction == null) return null;
        return switch (faction.toLowerCase()) {
            case "arborec" -> Arborec;
            case "argent" -> Argent;
            case "cabal" -> Cabal;
            case "empyrean" -> Empyrean;
            case "ghost", "creuss", "ghosts" -> Ghost;
            case "hacan" -> Hacan;
            case "jolnar" -> Jolnar;
            case "l1z1x" -> L1Z1X;
            case "barony", "letnev" -> Letnev;
            case "yssaril" -> Yssaril;
            case "mahact" -> Mahact;
            case "mentak" -> Mentak;
            case "muaat" -> Muaat;
            case "naalu" -> Naalu;
            case "naaz" -> Naaz;
            case "nekro" -> Nekro;
            case "nomad" -> Nomad;
            case "saar" -> Saar;
            case "sardakk" -> Sardakk;
            case "sol" -> Sol;
            case "titans" -> Titans;
            case "winnu" -> Winnu;
            case "xxcha" -> Xxcha;
            case "yin" -> Yin;

            case "lazax" -> Lazax;

            case "keleres", "keleresx", "keleresm", "keleresa" -> Keleres;
            case "redcreuss", "redghost" -> RedCreuss;

            case "ralnel" -> Ralnel;
            case "bastion" -> Bastion;
            case "crimson" -> Crimson;
            case "deepwrought" -> Deepwrought;
            case "obsidian" -> Obsidian;
            case "firmament" -> Firmament;
            case "neutral" -> Neutral;

            case "augers" -> augers;
            case "axis" -> axis;
            case "bentor" -> bentor;
            case "kyro" -> kyro;
            case "celdauri" -> celdauri;
            case "cheiran" -> cheiran;
            case "cymiae" -> cymiae;
            case "dihmohn" -> dihmohn;
            case "edyn" -> edyn;
            case "florzen" -> florzen;
            case "freesystems" -> freesystems;
            case "ghemina" -> ghemina;
            case "ghoti" -> ghoti;
            case "gledge" -> gledge;
            case "khrask" -> khrask;
            case "kjalengard" -> kjalengard;
            case "kollecc" -> kollecc;
            case "kolume" -> kolume;
            case "kortali" -> kortali;
            case "lanefir" -> lanefir;
            case "lizho" -> lizho;
            case "mirveda" -> mirveda;
            case "mortheus" -> mortheus;
            case "mykomentori" -> mykomentori;
            case "nivyn" -> nivyn;
            case "nokar" -> nokar;
            case "olradin" -> olradin;
            case "rohdhna" -> rohdhna;
            case "tnelis" -> tnelis;
            case "vaden" -> vaden;
            case "vaylerian" -> vaylerian;
            case "veldyr" -> veldyr;
            case "zealots" -> zealots;
            case "zelian" -> zelian;
            case "uydai" -> uydai;
            case "arvaxi" -> arvaxi;
            case "xan" -> xan;
            case "kalora" -> kalora;
            case "lunarium" -> lunarium;
            case "onyxxa" -> onyxxa;
            case "tyris" -> tyris;
            case "arachian" -> arachian;
            case "zooid" -> zooid;
            case "vyserix" -> vyserix;
            case "zephyrion" -> zephyrion;
            case "pharadn" -> pharadn;
            case "qhet" -> qhet;
            case "atokera" -> atokera;
            case "kaltrim" -> kaltrim;
            case "xin" -> xin;
            case "sarcosa" -> sarcosa;
            case "toldar" -> toldar;
            case "belkosea" -> belkosea;
            case "aeterna" -> aeterna;
            case "arcanum" -> arcanum;
            case "ardentia" -> ardentia;
            case "kairn" -> kairn;
            case "kryxos" -> kryxos;
            case "myrr" -> myrr;
            case "oblivion" -> oblivion;
            case "ponthous" -> ponthous;
            case "revenant" -> revenant;
            case "thrones" -> thrones;
            case "verydith" -> verydith;
            case "veylor" -> veylor;
            case "xytheris" -> xytheris;
            case "vanguard" -> vanguard;
            case "scrapyard" -> scrapyard;
            case "stoneborn" -> stoneborn;
            case "morpha" -> morpha;
            case "thurviali" -> thurviali;
            case "nayeenshii" -> nayeenshii;
            case "thrankir" -> thrankir;
            case "zixxx" -> zixxx;
            case "diaspora" -> Arborec;
            case "hlr" -> L1Z1X;
            case "clade" -> Naalu;
            case "archon" -> Xxcha;
            case "moyin" -> Yin;
            case "veilstrike" -> Yssaril;
            case "convocation" -> Argent;
            case "weaveway" -> Empyrean;
            case "initiative" -> Keleres;
            case "admins" -> AdminsFaction;
            case "qulane" -> Qulane;
            case "company" -> Letnev;
            case "industry" -> Sol;
            case "ironhull" -> Mentak;
            case "redtf" -> redtf;
            case "orangetf" -> orangetf;
            case "yellowtf" -> yellowtf;
            case "greentf" -> greentf;
            case "bluetf" -> bluetf;
            case "purpletf" -> purpletf;
            case "pinktf" -> pinktf;
            case "blacktf" -> blacktf;

            case "redtknova" -> redtknova;
            case "orangetknova" -> orangetknova;
            case "yellowtknova" -> yellowtknova;
            case "greentknova" -> greentknova;
            case "bluetknova" -> bluetknova;
            case "purpletknova" -> purpletknova;
            case "pinktknova" -> pinktknova;
            case "blacktknova" -> blacktknova;

            case "whitetf" -> whitetf;

            case "franken1" -> Franken1;
            case "franken2" -> Franken2;
            case "franken3" -> Franken3;
            case "franken4" -> Franken4;
            case "franken5" -> Franken5;
            case "franken6" -> Franken6;
            case "franken7" -> Franken7;
            case "franken8" -> Franken8;
            case "franken9" -> Franken9;
            case "franken10" -> Franken10;
            case "franken11" -> Franken11;
            case "franken12" -> Franken12;
            case "franken13" -> Franken13;
            case "franken14" -> Franken14;
            case "franken15" -> Franken15;
            case "franken16" -> Franken16;
            case "franken17" -> Franken17;
            case "franken18" -> Franken18;
            case "franken19" -> Franken19;
            case "franken20" -> Franken20;
            case "franken21" -> Franken21;
            case "franken22" -> Franken22;
            case "franken23" -> Franken23;
            case "franken24" -> Franken24;
            case "franken25" -> Franken25;
            case "franken26" -> Franken26;

            case "echoes" -> echoes;
            case "enclave" -> enclave;
            case "raven" -> raven;
            case "syndicate" -> syndicate;
            case "terminator" -> terminator;

            case "vaulter" -> Vaulter;
            case "sophon" -> Sophon;
            case "uempire" -> Uempire;
            case "riftborn" -> Riftborn;
            case "hissho" -> Hissho;
            case "uchoir" -> Uchoir;
            case "nakalim" -> Nakalim;
            case "horatio" -> Horatio;
            case "craver" -> Craver;
            case "vodyani" -> Vodyani;
            case "lumeris" -> Lumeris;
            case "unfallen" -> Unfallen;

            case "councilors" -> councilors;
            case "erock" -> erock;
            case "explanetary" -> explanetary;

            case "dream" -> dream;
            case "ashen" -> ashen;
            case "iron" -> iron;
            case "ta" -> ta;
            case "netrunners" -> netrunners;
            case "crystellum" -> crystellum;
            case "natau" -> natau;
            case "valhavn" -> valhavn;
            case "migo" -> migo;
            case "deep" -> deep;
            case "bloom" -> bloom;
            case "choir" -> choir;

            case "brynfolk" -> brynfolk;
            case "jotunn" -> jotunn;
            case "vaettir" -> vaettir;
            case "valdyrjur" -> valdyrjur;

            case "arachnera" -> arachnera;
            case "psm" -> psm;
            case "opa" -> opa;

            case "xyrix" -> xyrix;

            case "netharii" -> netharii;
            case "drahn" -> Drahn;
            default -> null;
        };
    }
}
