// Counts how people play each faction, from the bot's own save files (<name>.txt, one per game).
//   node scripts/human-faction-stats.mjs <maps folder> <output.json>
// Keeps finished 6-player, 10-point Thunder's Edge games without homebrew or draft variants. Read-only.
import fs from 'node:fs';
import path from 'node:path';

const [folder, output] = process.argv.slice(2);
const ON = ['game_has_ended', 'thunders_edge_mode'];
const OFF = ['homebrew_mode', 'base_game_mode', 'twilights_fall_mode', 'red_tape_mode', 'omega_phase_mode', 'absol_mode',
    'votc_mode', 'miltymod_mode', 'discordant_stars_mode', 'blue_reverie_mode', 'facilities_mode', 'minor_factions_mode',
    'total_war_mode', 'dangerous_wilds_mode', 'stellar_atomics_mode', 'age_of_fighters_mode', 'zealous_orthodoxy_mode',
    'advent_of_the_warsun_mode', 'cultural_exchange_program_mode', 'conventions_of_war_abandoned_mode',
    'rapid_mobilization_mode', 'monuments_to_the_ages_mode', 'monuments_mode', 'weird_wormholes_mode',
    'cosmic_convergence_mode', 'muaat_mania_mode', 'call_of_the_void_mode', 'wild_wild_galaxy_mode',
    'feast_or_famine_mode', 'cosmic_phenomenae_mode', 'mercenaries_for_hire_mode', 'civilized_society_mode',
    'age_of_commerce_mode', 'age_of_exploration_mode', 'hidden_agenda_mode', 'ordinian_c1_mode', 'liberation_c4_mode',
    'erwans_gambit_mode', 'homebrew_sc_mode', 'alliance_mode', 'fow_mode', 'light_fog_mode', 'veiled_heart_mode'];
const DATA = 'src/main/resources/data/public_objectives';
const points = {};
for (const file of fs.readdirSync(DATA).filter(name => name.endsWith('.json'))) {
    for (const objective of JSON.parse(fs.readFileSync(path.join(DATA, file), 'utf8'))) {
        points[objective.alias] = objective.points;
    }
}
const items = text => (text ?? '').split(/[;,]/).filter(Boolean);
const entries = text => (text ?? '').split(';').filter(Boolean).map(entry => entry.split(','));

function read(file) {
    const text = fs.readFileSync(file, 'utf8').replace(/\r/g, '');
    const start = text.indexOf('-playerinfo-');
    if (start < 0) return null;
    const head = Object.fromEntries(text.slice(0, start).split('\n').map(line => {
        const space = line.indexOf(' ');
        return space < 0 ? [line, ''] : [line.slice(0, space), line.slice(space + 1)];
    }));
    if (!ON.every(key => head[key] === 'true') || OFF.some(key => head[key] === 'true')) return null;
    if (head.vp_count !== '10' || head.tech_deck_id?.startsWith('techs_pok') !== true) return null;
    const players = text.slice(start).split('\n-player-\n').slice(1).map(section => {
        const lines = section.split('\n-endplayer-')[0].split('\n');
        const player = { id: lines[0] };
        for (const line of lines.slice(2)) {
            const space = line.indexOf(' ');
            if (space > 0) player[line.slice(0, space)] ??= line.slice(space + 1);
        }
        return player;
    }).filter(player => player.faction && player.faction !== 'null' && player.faction !== 'neutral' && player.dummy !== 'true');
    if (players.length !== 6 || new Set(players.map(player => player.faction)).size !== 6) return null;
    if (players.some(player => player.bot_player === 'true' || player.npc === 'true')) return null;
    const custom = Object.fromEntries(entries(head.customPublicVP));
    const scored = entries(head.scoredPublicObjectives);
    const units = {};
    for (const [, color, unit, states] of text.matchAll(/^([a-z]+)—([a-z]+) ([\d,]+)$/gm)) {
        const count = states.split(',').reduce((sum, value) => sum + Number(value), 0);
        units[color + unit] = (units[color + unit] ?? 0) + count;
    }
    return { round: Number(head.round), players, custom, scored, units };
}

function victoryPoints(game, player) {
    let total = entries(player.secret_objectives_scored).length + Number(player.bonus_scored_secrets ?? 0);
    for (const [id, who] of game.scored) {
        const times = (who ?? '').split('-').filter(user => user === player.id).length;
        total += times * Number(game.custom[id] ?? points[id] ?? 0);
    }
    return total + items(player.promissory_notes_play_area).filter(note => note.endsWith('_sftt')).length;
}

const colors = {};
const COLORS = 'src/main/resources/data/colors';
for (const file of fs.readdirSync(COLORS).filter(name => name.endsWith('.json'))) {
    for (const color of JSON.parse(fs.readFileSync(path.join(COLORS, file), 'utf8'))) colors[color.name] = color.alias;
}

const stats = {};
let games = 0;
for (const name of fs.readdirSync(folder).filter(file => file.endsWith('.txt'))) {
    let game = null;
    try {
        game = read(path.join(folder, name));
    } catch {
        continue;
    }
    if (!game) continue;
    const totals = game.players.map(player => victoryPoints(game, player));
    if (Math.max(...totals) < 10) continue;
    games++;
    game.players.forEach((player, index) => {
        const line = stats[player.faction] ??= {
            games: 0, wins: 0, points: 0, rounds: 0, turns: 0, techs: {}, breakthrough: 0, commander: 0, heroUnlocked: 0,
            heroUsed: 0, relics: 0, tradeGoods: 0, units: {}, notesHeldByOthers: {}, planets: 0, techCount: 0,
        };
        const add = (map, key, by = 1) => map[key] = (map[key] ?? 0) + by;
        line.games++;
        if (totals[index] >= 10) line.wins++;
        line.points += totals[index];
        line.rounds += game.round;
        line.turns += Number(player.number_of_turns ?? 0);
        line.tradeGoods += Number(player.trade_goods ?? 0);
        const techs = new Set([...items(player.tech), ...items(player.tech_purged)]);
        techs.forEach(tech => add(line.techs, tech));
        line.techCount += techs.size;
        if (/,true/.test(player.breakthrough_unl_map ?? '')) line.breakthrough++;
        const leaders = entries(player.leaders);
        if (leaders.some(leader => leader[1] === 'commander' && leader[4] === 'false')) line.commander++;
        const hero = leaders.filter(leader => leader[1] === 'hero');
        if (hero.length === 0) line.heroUsed++;
        if (hero.length === 0 || hero.some(leader => leader[4] === 'false')) line.heroUnlocked++;
        line.relics += items(player.relics).length;
        line.planets += items(player.planets).length;
        for (const unit of ['fs', 'ws', 'dn', 'ca', 'cv', 'dd', 'ff', 'mf', 'gf', 'pd', 'sd']) {
            add(line.units, unit, game.units[(colors[player.color] ?? '?') + unit] ?? 0);
        }
        for (const note of items(player.promissory_notes_owned)) {
            const given = game.players.some(other => other !== player
                && (`,${items(other.promissory_notes).join(',')},${items(other.promissory_notes_play_area).join(',')},`).includes(`,${note},`));
            if (given) add(line.notesHeldByOthers, note.replace(/^[a-z]+_(sftt|cf|ta|an|ps)$/, '$1'));
        }
    });
}
fs.writeFileSync(output, JSON.stringify({ games, factions: stats }, null, 1));
console.log(`${games} games, ${Object.keys(stats).length} factions -> ${output}`);
