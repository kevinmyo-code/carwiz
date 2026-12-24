package app.otto.voice

import app.otto.voice.HardCaseClue.CameBack
import app.otto.voice.HardCaseClue.ChecksFine
import app.otto.voice.HardCaseClue.ComesAndGoes
import app.otto.voice.HardCaseClue.Fixed
import app.otto.voice.HardCaseClue.NoCodes
import app.otto.voice.HardCaseClue.NotFixed
import app.otto.voice.HardCaseClue.PartReplaced
import app.otto.voice.HardCaseClue.ShopFoundIt
import app.otto.voice.HardCaseClue.ShopStumped
import app.otto.voice.HardCaseClue.Trouble
import app.otto.voice.HardCaseRule.Span.Clause
import app.otto.voice.HardCaseRule.Span.Sentence

internal object HardCaseWords {
    private const val TROUBLE = "(die|dies|died|dying|stall(s|ed|ing)?|((wont|wouldnt|doesnt|didnt|cant|not|no|hard to|trouble) (start|starting|turn over|crank|shift|idle|rev))|crank(s|ed|ing)?|" +
        "misfir(e|es|ed|ing)|shak(e|es|ing|y)|rattl(e|es|ing)|squeal(s|ing)?|squeak(s|ing)?|click(s|ing)?|grind(s|ing)?|clunk(s|ing)?|knock(s|ing)?|whin(e|es|ing)|overheat(s|ed|ing)?|" +
        "hesitat(e|es|ing)|stutter(s|ing)?|sputter(s|ing)?|jerk(s|ing)?|surg(e|es|ing)|buck(s|ing)|vibrat(e|es|ing|ion)|leak(s|ing)?|smok(e|es|ing)|smell(s|ing)?|slip(s|ping)?|" +
        "(idle|idles|idling|runs|running|run) (rough|high|low|funny|bad|badly|weird)|rough idle|los(e|es|ing) (power|coolant|oil|fluid|pressure)|burn(s|ing) oil|no power|act(s|ing) up|cut(s|ting)? out|shut(s|ting)? (off|down)|" +
        "problems?|issues?|trouble|noises?)"

    private const val PART = "((oxygen|o2|ect|iat|maf|map|cam|crank|crankshaft|camshaft|temperature|coolant|speed|knock)( [a-z]+)? sensors?|sensors?|coils?|coil packs?|igniter|ignitor|relays?|alternator|starter|battery|distributor|" +
        "pump|injectors?|spark plugs?|plugs|wires|thermostat|radiator|hoses?|gaskets?|converter|cat|manifold|valves?|solenoids?|module|computer|ecu|ecm|pcm|tcm|throttle body|maf|regulator|fuses?|switch|actuator|" +
        "compressor|condenser|blower|motor|mounts?|bearings?|axles?|struts?|shocks?|joints?|tie rods?|control arms?|bushings?|calipers?|booster|master cylinder|clutch|transmission|turbo|intercooler|belt|chain|tensioner|" +
        "pulley|harness|wiring|gas cap|fuel filter|engine|seals?|canister|egr|pcv|connector|carburetor|carb)(?! (oil|fluid|filter|light|noise|sound|code|problem|issue|in (my|the) (key|fob|remote)))"
    private const val ROUTINE = "(oil|filters?|pads?|rotors?|brakes?|tires?|tyres?|wipers?|blades?|bulbs?|fluids?|coolant|antifreeze|floor mats?|windshield|mirrors?|radio|stereo|plates?|car|truck|phone|adapter)"
    private const val REPLACED = "(replaced|replacing|swapped|swapping|changed|changing|installed|installing|rebuilt|new|(put|threw|fitted) (a|an|in|on|another))"
    private val NOT_REPLACED = anyPhrase(
        "(need|needs|needed|should|would|could|might|may|gonna|going to|want|wants|wanna|wanted|thinking|planning|about to|if|unless|whether|before|ordered|order|ordering|bought|buy|buying|quoted?|price|costs?|how much|" +
            "recommend(s|ed)?|suggest(s|ed)?|instead of|without|will|ill|can|to have|to get)$WORDS{0,5} $REPLACED",
        "(never|not|havent|hasnt|hadnt|didnt|dont|wasnt|isnt|arent|werent|nobody|nothing|no one|cant|couldnt|wont|no)$WORDS{0,2} $REPLACED",
        "((last|previous|first) owner|years? ago|last year|when i bought|long ago)",
    )

    private const val SHOP = "(shops?|mechanics?|dealers?|dealerships?|garage|techs?|technicians?|guys?|they|he|she)"
    private const val A_SHOP = "(shops?|mechanics?|dealers?|dealerships?|garage|techs?|technicians?)( (?!(i|we) )[a-z0-9]+){0,12}"
    private const val NOBODY = "(nobody|no one|no shop|no mechanic|none of them|neither of them)"
    private const val COULD_NOT = "(cant|couldnt|could not|can not|cannot|wasnt able to|werent able to|havent been able to|hasnt been able to|not able to|unable to|failed to|didnt|did not|never|dont|doesnt)"
    private const val CAUSE = "(it(?! (in|at|on|for))|anything|nothing|out|(whats|what( is| was)?) (wrong|causing|going on|it is|it was|doing it|happening|the (problem|issue|cause))|why|(the|a|any)( [a-z]+)? (problems?|issues?|causes?|leaks?|noises?|sources?|faults?|reasons?|trouble|shorts?|thing)|any (problems?|issues?|causes?|faults?|thing))"
    private const val FIND = "(find|found|figure|figured|reproduce|reproduced|duplicate|duplicated|recreate|replicate|diagnose|diagnosed|pinpoint|see|know)"
    private const val FINE = "(fine|good|ok|okay|normal|clean|clear|great|perfect|negative|within spec|in spec)"

    val rules: List<HardCaseRule> = listOf(
        HardCaseRule(PartReplaced, Clause, saysAnyPhrase("$REPLACED$WORDS{0,5} $PART", "$PART$WORDS{0,4} (replaced|swapped|changed|rebuilt|(is|are|was|were)( brand)? new)", "(had|got)$WORDS{0,3} $PART done"), saysAnyPhrase(NOT_REPLACED)),
        HardCaseRule(PartReplaced, Clause, saysAnyPhrase("(replaced|replacing)"), saysAnyPhrase(NOT_REPLACED, ROUTINE)),
        HardCaseRule(PartReplaced, Clause, saysAnyPhrase("(after|since|even with) (the|a|that|this|my|your|their|his)$WORDS{0,2} (repair|fix)")),
        HardCaseRule(
            NotFixed, Clause,
            saysAnyPhrase(
                "(didnt|did not|doesnt|does not|hasnt|has not|havent|never)( really| even| actually| seem to| exactly)? (fix|fixed|help|helped|solve|solved|cure|cured|change anything|do anything|make (a|any) difference)",
                "(that|which|neither|none of (it|that|them)|replacing$WORDS{1,4}) (didnt|doesnt|hasnt) work(ed)?", "no (luck|difference|improvement)", "nothing (changed|helped|helps|worked)",
                "(got|getting|gotten|even|made it) worse", "still$WORDS{0,3} $TROUBLE", "still (there|happening|happens|does it|doing it|the same|acting up|not (fixed|right|starting|working|running))",
                "light$WORDS{0,2} still on", "still on$", "still (does|do|wont|doesnt|cant|isnt)$", "(the|exact) same (problem|issue|thing|symptoms?|trouble|noise|code)", "(keeps|continues|kept)$WORDS{0,2} ($TROUBLE|happening|doing it)",
                "(problem|issue|noise|trouble) (remains|persists|persisted|never went away)",
            ),
            saysAnyPhrase("(you|was|were) still", "not the same"),
        ),
        HardCaseRule(
            CameBack, Clause,
            saysAnyPhrase(
                "(came|comes|coming|come|is|its|are|went) (right |straight )?back( again| on)?(?! (clean|clear|fine|normal|good|negative|okay|ok|empty|with|from|to|in|home|at|on (the|a|my|monday)))",
                "back to $TROUBLE", "$TROUBLE$WORDS{0,1} again", "(started|starting|starts) ((doing it|happening|acting up|$TROUBLE) )?again", "(happened|happens|happening|did it|doing it|does it) again",
                "(fixed|worked|good|fine|great|helped|better)( it)? for (a|an|about|one|two|three|a few|like)$WORDS{0,2} (while|days?|weeks?|months?|miles)",
            ),
            saysAnyPhrase("(i|we|he|she|they|you|ill|well|hasnt|havent|not|never|hasnt ever|wont|doesnt|didnt)$WORDS{0,1} (came|comes|coming|come|is|are|went) (right |straight )?back", "(hasnt|not|never|havent|didnt)$WORDS{0,1} (happened|done it|did it|started|$TROUBLE)", "(doesnt|dont|wont)$WORDS{0,1} $TROUBLE"),
        ),
        HardCaseRule(
            Fixed, Clause,
            saysAnyPhrase(
                "(fixed|solved|cured) (it|that|the|my|everything)", "did the trick", "(problem|issue|noise|leak|code|light|shaking|misfire)( is| was| has)? (gone|solved|fixed|went away)", "(is|its|all|been|was) fixed", "good as new",
                "(runs|running|works|working|starts|drives|ran|been)$WORDS{0,1} (great|perfect|perfectly|like new|smooth|smoothly)", "(runs|running|works|working|starts|drives|been|its|is)$WORDS{0,1} $FINE$WORDS{0,1} (now|since|ever since)",
                "(hasnt|has not|not|never) (happened|done it|come back|acted up)",
            ),
            saysAnyPhrase("(thought|think|didnt|hasnt|havent|never|not|doesnt|until|hoping|hoped|supposed|would|should|might|maybe|said|says|claimed|swore|want|need)$WORDS{0,4} (fixed|solved|cured)"),
        ),
        HardCaseRule(
            ShopStumped, Clause,
            saysAnyPhrase(
                "$SHOP$WORDS{0,4} $COULD_NOT$WORDS{0,2} $FIND$WORDS{0,1} $CAUSE", "$SHOP$WORDS{0,4} $COULD_NOT$WORDS{0,1} (reproduce|duplicate|recreate|replicate|figure it out|(get it to|make it) (act up|do it|happen|fail))",
                "$SHOP$WORDS{0,3} no (idea|clue)$WORDS{0,1} $CAUSE",
                "$SHOP$WORDS{0,4} $COULD_NOT (fix|solve) (it(?! (in|at|on|for))|the (problem|issue|leak|noise))",
                "$NOBODY$WORDS{0,4} $FIND$WORDS{0,2} $CAUSE", "$SHOP$WORDS{0,3} (found|finds|sees|saw) (nothing|no (problems?|faults?|issues?|trouble))", "$SHOP$WORDS{0,6} (nothing( is| was|s)?|theres nothing) wrong",
                "(stumped|baffled|no trouble found|(could|can) ?not (be )?(duplicated?|reproduced?)|cant be (reproduced|duplicated)|couldnt be (reproduced|duplicated))",
            ),
            saysAnyPhrase("(until|till|today|tomorrow|this week|next week|without|parts?|appointment|keys|paperwork|records?|slot|warranty)"),
        ),
        HardCaseRule(ShopStumped, Sentence, saysAnyPhrase("$A_SHOP $COULD_NOT (find|figure|reproduce|duplicate|recreate|replicate) $CAUSE", "$A_SHOP $COULD_NOT (get it to|make it) (act up|do it|happen|fail)")),
        HardCaseRule(ShopFoundIt, Clause, saysAnyPhrase("$SHOP$WORDS{0,3} found (it|a|an|the|that|out)", "found (it|the (problem|issue|cause|leak))"), saysAnyPhrase("(never|not|nobody|havent|hasnt)$WORDS{0,2} found", "found the same")),
        HardCaseRule(
            ComesAndGoes, Sentence,
            saysAnyPhrase("(intermittent|intermittently)(?! wipers?)", "(comes|come|came|coming) and (goes|go|went|going)", "(cuts|cut|cutting|kicks) in and out", "(doesnt|dont|not)( always)? (do|doing|happen|happening) (it )?(all the time|every time|always)", "doesnt always"),
            saysAnyPhrase("used to", "wipers?"),
        ),
        HardCaseRule(
            ComesAndGoes, Sentence,
            Regex(
                "(?=.*${saysAnyPhrase(TROUBLE).pattern}).*" + saysAnyPhrase(
                    "(sometimes|some times|occasionally|randomly|at random|random|once in a while|now and then|from time to time|on and off|off and on|some days|every (now and then|now and again|so often|once in a while|few (days|weeks|starts)|couple of (days|weeks)))",
                ).pattern,
            ),
            saysAnyPhrase("used to", "wipers?", "(turn|turned|turning|switch|switched|key|ignition|cycled?)$WORDS{0,3} on and off", "(can|could|will|would) you", "remind me", "how often"),
        ),
        HardCaseRule(
            ChecksFine, Clause,
            saysAnyPhrase(
                "(everything|all of (it|them|that)|all the (tests|checks)|all (the )?tests|tests?|checks?|compression|spark|plugs|fuel pressure|fuel trims?|vacuum|charging|alternator|battery|live data|readings?|sensors?|smoke test|leak down)$WORDS{0,4} " +
                    "(came back|comes back|comes up|came up|checks? out|checked out|tested|tests|looks?|looked|reads?|passed|passes|turned out)( [a-z]+)?( $FINE)?",
                "(compression|spark|fuel pressure|fuel trims?|vacuum|charging|battery|live data|readings?)$WORDS{0,2} (is|are|was|were|all)$WORDS{0,1} $FINE", "passed (every|all|the)( [a-z]+){0,2} (tests?|checks?)",
                "(tried|checked|tested|done|did) (everything|all of that|all of it|the usual)",
            ),
            saysAnyPhrase("(bad|weak|low|dead|failed|failing|leaking|not|isnt|wasnt|didnt|havent|never|need|should|worn|fouled)"),
        ),
        HardCaseRule(
            NoCodes, Sentence,
            saysAnyPhrase(
                "(no|zero|without|without any|not any)( trouble| error| stored| fault| engine| pending| check engine| diagnostic( trouble)?)? codes?(?! (reader|scanner))", "(didnt|doesnt|does not|did not|dont|isnt|arent|not|never|havent|hasnt)$WORDS{0,4} codes?(?! (reader|scanner))",
                "codes?$WORDS{0,2} (came|come|comes) (back|up) (empty|clean|clear)", "no (check )?(engine )?light", "light$WORDS{0,1} (never|isnt|is not|hasnt|doesnt|not|didnt)$WORDS{0,2} on",
            ),
        ),
        HardCaseRule(Trouble, Clause, saysAnyPhrase(TROUBLE)),
    )
}
