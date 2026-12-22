package io.github.yanney.cobblemonduo.ai;

import java.util.Set;

/** Listes d'attaques à traiter à part, par identifiant Showdown. */
final class MoveFacts {
    static final Set<String> PROTECT = Set.of("protect", "detect", "spikyshield", "kingsshield", "banefulbunker", "silktrap",
            "burningbulwark", "obstruct");
    static final Set<String> REDIRECT = Set.of("followme", "ragepowder");
    /** Ne marchent qu'au premier tour du Pokémon sur le terrain. */
    static final Set<String> FIRST_TURN = Set.of("fakeout", "firstimpression");
    /** Changent toute l'équipe pour plusieurs tours : l'IA a rarement tort de les choisir. */
    static final Set<String> FIELD = Set.of("tailwind", "trickroom", "auroraveil", "reflect", "lightscreen");
    /**
     * Attaques dont la simulation d'un seul tour ne voit pas le prix (mise K.O. du lanceur, tour de repos ou de charge,
     * condition). Le mod ne les propose jamais lui-même : seulement si l'IA de Run and Bun les a choisies.
     */
    static final Set<String> ONLY_IF_CHOSEN = Set.of("explosion", "selfdestruct", "mistyexplosion", "finalgambit", "memento",
            "focuspunch", "lastresort", "dreameater", "snore", "steelroller", "belch", "futuresight", "doomdesire",
            "hyperbeam", "gigaimpact", "blastburn", "frenzyplant", "hydrocannon", "rockwrecker", "roaroftime", "prismaticlaser",
            "eternabeam", "meteorassault", "solarbeam", "solarblade", "meteorbeam", "electroshot", "skyattack", "skullbash",
            "razorwind", "fly", "dig", "dive", "bounce", "phantomforce", "shadowforce", "freezeshock", "iceburn");

    private MoveFacts() {}
}
