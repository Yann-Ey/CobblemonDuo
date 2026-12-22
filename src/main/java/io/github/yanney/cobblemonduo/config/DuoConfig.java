package io.github.yanney.cobblemonduo.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import io.github.yanney.cobblemonduo.CobblemonDuo;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Réglages du mod, lus dans {@code config/cobblemonduo.json} (créé au premier lancement). */
public final class DuoConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("cobblemonduo.json");

    private static DuoConfig instance = new DuoConfig();

    /** Combats contre les dresseurs en 2 contre 2. */
    public boolean trainerDoubles = true;

    /** Combats entre joueurs en 2 contre 2. */
    public boolean playerDoubles = true;

    /** Vrai : les deux Pokémon du dresseur se coordonnent (mode « cheaté »). Faux : l'IA de Run and Bun seule. */
    public boolean cheat = true;

    /** Les dresseurs peuvent dynamaxer. Désactivé : ça n'existe pas dans Run and Bun, et le joueur a besoin d'un objet pour le faire. */
    public boolean trainerDynamax = false;

    /** Dresseurs lancés par {@code /duo dresseur <id>}. */
    public List<Trainer> trainers = defaultTrainers();

    /** Un dresseur : son équipe et son niveau par rapport à celle du joueur. */
    public static final class Trainer {
        /** Identifiant court, utilisé par la commande. */
        public String id = "";
        /** Nom affiché. */
        public String name = "";
        /** Niveau de ses Pokémon = moyenne de l'équipe du joueur + ce nombre. */
        public int levelOffset;
        /** Équipe au format Cobblemon, sans le niveau. Les deux premiers commencent le combat. */
        public List<String> team = new ArrayList<>();

        public Trainer() {}

        public Trainer(String id, String name, int levelOffset, String... team) {
            this.id = id;
            this.name = name;
            this.levelOffset = levelOffset;
            this.team = new ArrayList<>(List.of(team));
        }
    }

    /** Le dresseur {@code id}, ou {@code null}. */
    public Trainer trainer(String id) {
        return trainers.stream().filter(trainer -> trainer.id.equals(id)).findFirst().orElse(null);
    }

    /** Équipes faites pour le duo : chacune tourne autour d'une idée que le joueur doit casser. */
    private static List<Trainer> defaultTrainers() {
        return new ArrayList<>(List.of(
                new Trainer("pluie", "Marina, reine de la pluie", 0,
                        "pelipper ability=drizzle nature=modest held_item=cobblemon:sitrus_berry moves=hurricane,weatherball,tailwind,protect",
                        "ludicolo ability=swiftswim nature=modest held_item=cobblemon:life_orb moves=fakeout,hydropump,energyball,icebeam",
                        "kingdra ability=swiftswim nature=modest held_item=cobblemon:choice_specs moves=muddywater,dracometeor,icebeam,hydropump",
                        "archaludon ability=stamina nature=modest held_item=cobblemon:assault_vest moves=flashcannon,dragonpulse,thunderbolt,bodypress"),
                new Trainer("soleil", "Hélios, le brûleur", 0,
                        "torkoal ability=drought nature=quiet held_item=cobblemon:charcoal_stick moves=eruption,heatwave,earthpower,protect",
                        "venusaur ability=chlorophyll nature=modest held_item=cobblemon:life_orb moves=sludgebomb,energyball,earthpower,sleeppowder",
                        "arcanine ability=intimidate nature=adamant held_item=cobblemon:sitrus_berry moves=flareblitz,extremespeed,closecombat,protect",
                        "exeggutor ability=chlorophyll nature=modest held_item=cobblemon:focus_sash moves=psychic,energyball,sludgebomb,protect"),
                new Trainer("sable", "Karim, le désert", 0,
                        "tyranitar ability=sandstream nature=adamant held_item=cobblemon:assault_vest moves=rockslide,crunch,lowkick,icepunch",
                        "excadrill ability=sandrush nature=adamant held_item=cobblemon:life_orb moves=highhorsepower,ironhead,rockslide,protect",
                        "garchomp ability=roughskin nature=jolly held_item=cobblemon:focus_sash moves=earthquake,dragonclaw,rockslide,protect",
                        "milotic ability=competitive nature=modest held_item=cobblemon:sitrus_berry moves=scald,icebeam,recover,protect"),
                new Trainer("distorsion", "Mira, l'horloge à l'envers", 0,
                        "hatterene ability=magicbounce nature=quiet held_item=cobblemon:life_orb moves=dazzlinggleam,psychic,mysticalfire,trickroom",
                        "indeedee ability=psychicsurge nature=sassy held_item=cobblemon:sitrus_berry moves=followme,psychic,helpinghand,trickroom",
                        "rhyperior ability=solidrock nature=brave held_item=cobblemon:assault_vest moves=rockslide,highhorsepower,icepunch,heatcrash",
                        "conkeldurr ability=guts nature=brave held_item=cobblemon:flame_orb moves=drainpunch,facade,machpunch,rockslide"),
                new Trainer("vent", "Éole, plus vite que toi", 0,
                        "whimsicott ability=prankster nature=timid held_item=cobblemon:focus_sash moves=tailwind,moonblast,energyball,encore",
                        "garchomp ability=roughskin nature=adamant held_item=cobblemon:life_orb moves=earthquake,dragonclaw,rockslide,protect",
                        "talonflame ability=galewings nature=adamant held_item=cobblemon:sharp_beak moves=bravebird,flareblitz,tailwind,protect",
                        "gholdengo ability=goodasgold nature=modest held_item=cobblemon:choice_specs moves=makeitrain,shadowball,thunderbolt,powergem"),
                new Trainer("seisme", "Terra, tout sauf son allié", 0,
                        "gyarados ability=intimidate nature=adamant held_item=cobblemon:sitrus_berry moves=waterfall,icefang,dragondance,protect",
                        "garchomp ability=roughskin nature=jolly held_item=cobblemon:life_orb moves=earthquake,dragonclaw,rockslide,protect",
                        "togekiss ability=serenegrace nature=calm held_item=cobblemon:leftovers moves=airslash,dazzlinggleam,followme,protect",
                        "mamoswine ability=thickfat nature=adamant held_item=cobblemon:focus_sash moves=earthquake,iciclecrash,iceshard,protect"),
                new Trainer("bouclier", "Silas, l'homme de l'ombre", 0,
                        "clefairy ability=friendguard nature=calm held_item=cobblemon:eviolite moves=followme,moonblast,helpinghand,protect",
                        "dragonite ability=multiscale nature=adamant held_item=cobblemon:lum_berry moves=dragondance,dragonclaw,extremespeed,icespinner",
                        "volcarona ability=flamebody nature=modest held_item=cobblemon:heavy_duty_boots moves=quiverdance,heatwave,bugbuzz,gigadrain",
                        "metagross ability=clearbody nature=adamant held_item=cobblemon:assault_vest moves=meteormash,zenheadbutt,bulletpunch,stompingtantrum"),
                new Trainer("patron", "Le Patron", 2,
                        "incineroar ability=intimidate nature=careful held_item=cobblemon:sitrus_berry moves=fakeout,flareblitz,knockoff,partingshot",
                        "garchomp ability=roughskin nature=jolly held_item=cobblemon:life_orb moves=earthquake,dragonclaw,rockslide,protect",
                        "togekiss ability=serenegrace nature=calm held_item=cobblemon:leftovers moves=airslash,dazzlinggleam,followme,protect",
                        "metagross ability=clearbody nature=jolly held_item=cobblemon:assault_vest moves=meteormash,zenheadbutt,bulletpunch,rockslide",
                        "gholdengo ability=goodasgold nature=modest held_item=cobblemon:choice_specs moves=makeitrain,shadowball,thunderbolt,powergem",
                        "dragonite ability=multiscale nature=adamant held_item=cobblemon:lum_berry moves=dragondance,dragonclaw,extremespeed,icespinner")));
    }

    public static DuoConfig get() {
        return instance;
    }

    /** Relit le fichier. Un fichier illisible garde les réglages par défaut, sans être écrasé. */
    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
                DuoConfig read = GSON.fromJson(reader, DuoConfig.class);
                instance = read == null ? new DuoConfig() : read;
            } catch (IOException | JsonParseException e) {
                CobblemonDuo.LOGGER.error("Réglages illisibles ({}), valeurs par défaut utilisées", FILE, e);
                instance = new DuoConfig();
                return;
            }
        }
        save(); // ajoute au fichier les réglages apparus avec une nouvelle version
    }

    /** Écrit les réglages actuels. */
    public static void save() {
        try (Writer writer = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            GSON.toJson(instance, writer);
        } catch (IOException e) {
            CobblemonDuo.LOGGER.error("Réglages non enregistrés ({})", FILE, e);
        }
    }
}
