package app.otto.voice

internal object LookUpWords {
    private const val RELATIVE = "(friend|buddy|neighbor|neighbour|sister|brother|wife|husband|mom|mother|dad|father|son|daughter|cousin|uncle|aunt|coworker|boss|" +
        "grandson|grandma|grandpa|granddad|girlfriend|boyfriend|partner|roommate)"
    private const val CAR = "(car|truck|van|suv|pickup|jeep)"
    val OTHER_CAR = saysAnyPhrase("$RELATIVE's", "my (old|previous|first)", "(my|the) (last|other) $CAR", "an? new $CAR")
    val THIS_ONE = saysAnyPhrase("this ($CAR|one|thing)")
    val REQUEST = saysAnyPhrase("(give|walk|talk|take|teach|show|tell|help|read) (me|us)", "(any|list|compare|check|pull up|look up)")
    val LOST = saysAnyPhrase("(no idea|don't know|not sure|can't find|cannot find|couldn't find|can't figure out)")
    val DECLINED = saysAnyPhrase(
        "(don't|do not|no) (need|want)", "(don't|do not) (give|walk|show|tell|teach|check|look)", "never mind", "forget (it|that)",
    )
    val DEFINITION = saysAnyPhrase(
        "what('s| is) an?( recall| freeze frame| snapshot| misfire)", "what does an?$WORDS{1,3} (even )?mean", "what('s| is| does) an?$WORDS{1,4} look like",
    )

    private const val THINGS = "(issue|problem|fault|failure|complaint|trouble|weak (point|spot))s?"
    private const val MY_KIND = "(these|those|my $CAR|this $CAR|this (one|thing|model|engine))"
    val RECALLS = saysAnyPhrase(
        "recalls", "(an?|any|the|that|this|open|safety|active|airbag|factory) recall(?! election)", "recall (notice|letter|check|repair|work|campaign)s?",
        "(been|was|is|were|are|got) recalled", "(an?|any|open|safety|service) campaigns?",
    )
    val COMMON_FAULTS = saysAnyPhrase(
        "(known|common) $THINGS", "how common is", "(other|most|many|(lots?|plenty) of|more) (owner|driver)s",
        "(owners|people|folks|everybody|everyone|others|anyone|anybody)${upTo(8)}(complain|complaining|gripe|griping|report|reporting|reported)",
        "(these|those)$WORDS{0,2} (known for|prone to|have${upTo(3)}$THINGS)", "$MY_KIND (known for|prone to)",
        "(a thing|common) (with|on|for|in) $MY_KIND", "what( (usually|commonly|typically|normally|often))? (goes wrong|breaks?|fails?)$WORDS{0,4} $MY_KIND",
    )

    private const val FIX = "(change|replace|swap|install|remove|fix|repair|clean|bleed|drain|flush|service|top (off|up)|adjust|tighten|refill)"
    private const val FIXING = "(changing|replacing|swapping|installing|removing|fixing|repairing|cleaning|bleeding|draining|flushing|servicing|topping (off|up|it up)|" +
        "adjusting|putting|pulling|doing)"
    private const val A_JOB = "(($FIX|$FIXING|do|put|pull)(?! (it|that|this)$))"
    private const val ON_MY_OWN = "(myself|on my own|at home|in my( own)? (driveway|garage))"
    val NOT_A_JOB = saysAnyPhrase(
        "app", "language", "voice", "phone", "airport", "settings?", "units", "password", "account", "notifications?", "codes?", "joke", "recipe", "house", "kitchen",
        "bathroom", "lanes?", "gears?", "station", "clock", "mode", "music", "volume", "my mind", "email", "plan", "subscription",
    )
    val GUIDES = saysAnyPhrase(
        "how (do|would|can|could|should) (i|we|you)( (even|actually|just|go about))* ($FIX|$FIXING)(?! (it|that|this)$)", "how to ($FIX|$FIXING)",
        "(walk|talk|take|coach|guide|lead) (me|us) through (how to $FIX|$FIXING|the [a-z0-9']+ (change|swap|job|replacement|repair))", "(teach|show) (me|us) (how )?to $FIX",
        "(can|could|should|how|would|want|wanna|like|trying|going|gonna)$WORDS{0,3} $A_JOB${upTo(5)}$ON_MY_OWN",
        "(step by step (guide|instructions?)|an? how to|how tos|(diy|repair) (guides?|instructions|tutorials?|write ups?)|(guides?|instructions|tutorials?|procedure) for)",
    )

    private const val DAY = "(mon|tues|wednes|thurs|fri|satur|sun)day"
    val PAST = saysAnyPhrase(
        "yesterday", "last night", "this (morning|week|weekend)", "(last|past|previous)( (few|couple|couple of|two|three|four|five|six|seven))? (days?|nights?)",
        "(last|past|previous|recent) (drives?|trips?|commute|weekend|$DAY)", DAY, "past week", "lately", "recently", "the other day", "days? (ago|back|over day)", "all week",
        "earlier today", "a while (ago|back)", "(on|during|from) (the|my|our) (way|drive|trip|commute|ride)", "drive home",
    )
    val LOOKS_BACK = saysAnyPhrase("did", "was", "were", "has", "have", "had", "been", "she's been", "it's been", "from", "since", "look back", "recent", "worse", "seen")
    val READING = saysAnyPhrase(
        "temps?", "temperatures?", "coolant", "hot", "warm", "overheat(ed|ing)?", "trims?", "mixture", "lean", "voltage", "volts", "battery", "charging", "alternator", "rpms?",
        "boost", "readings?", "numbers", "data", "codes?", "transmission", "(it|she|he|everything|the car|the truck|my car|my truck) (do|doing|run|running|been)", "she's been",
        "(any|some)thing",
    )
    val HISTORY = saysAnyPhrase("(the|its|car's|truck's) history(?! (of|report|channel|homework|class|test))", "(drive|driving|trip) history", "(past|last|previous|recent|recorded) (drives?|trips?)")
    val NOW = saysAnyPhrase("right (now|this second)", "currently", "next (week|month|time)", "going to", "gonna", "supposed to")

    private const val CAME_ON = "(came on|come on|set|set off|trip(ped)?|lit( up)?|popped( up)?|threw|flagged|trigger(ed)?|hit|logged|showed( up)?|happened|came up|turned on|" +
        "went on|(the|that) (code|light|fault|warning|error))"
    private const val STATE = "(speed|conditions?|load|rpms?|coolant|temps?|temperature|throttle|trims?|voltage|battery|idling|idle|driving|cruise|cruising|accelerating|" +
        "warmed up|cold|hot|boost|going on|happening|doing|pedal|values|captured|recorded|saw)"
    val TROUBLE = saysAnyPhrase("lights?", "codes?", "fault", "warning", "error", "misfire", "dash", "p ?[0-9]{4}")
    val WHEN_IT_CAME_ON = saysAnyPhrase(
        "(when|moment|second|instant|time|before|while|as|conditions)${upTo(4)}$CAME_ON", "(speed|load|did)${upTo(4)}(code|light|fault) $CAME_ON",
    )
    val STATE_ASKED = saysAnyPhrase(
        "(what|what's|which|how)${upTo(6)}$STATE", "how (fast|hot|cold|warm|hard|long)", "(was|were) (i|we|it|the|my)${upTo(4)}$STATE", "did${upTo(5)}(floored|$STATE)", "$STATE (at|when)",
    )
    val FREEZE_FRAME = saysAnyPhrase("freeze frames?", "snapshots?( (stored|from|with))")

    private const val CYLINDER_NUMBER = "(one|two|three|four|five|six|seven|eight|[1-8])"
    private const val MISSES = "(misfir(e|es|ing)|miss(es|ing)?|skip(s|ping)?|firing|acting|lazy|dead|fouled)"
    private const val SELF_TESTED = "(evap|egr|vvt|cat|catalyst|catalytic|converter|oxygen sensors?|o2 sensors?|purge valve)"
    val MONITOR_TESTS = saysAnyPhrase(
        "(which|what|each|every) cylinders?", "(which|what) hole", "misfire (count|data|number)s?", "how many (misfire|misse)s",
        "(which|what) (one|plug|coil|injector)${upTo(4)}$MISSES", "(cylinder|number)( number)? $CYLINDER_NUMBER${upTo(4)}$MISSES",
        "(any|one) (of the )?cylinders?${upTo(4)}$MISSES", "misfiring",
        "(pass|passing|fail|failing|ready for|set for)${upTo(3)}(smog|emissions?|inspection|state (test|inspection))", "readiness",
        "monitors${upTo(2)}(ready|done|complete|finished|run|ran|set)", "$SELF_TESTED${upTo(4)}(tests?|tested|checks?)", "mode (6|six)", "on ?board (test|monitor)s?",
        "(self|own) (checks|tests)",
    )

    private const val FUEL = "(gas|gasoline|fuel|petrol|petroleum|unleaded)(?! (station|mileage|cap|pedal|prices?|gauge|light|money|card|filter))"
    private const val SMELLS = "(smell|smells|smelled|smelling|stinks?|stinking|stunk|reeks?|reeking|odou?r|stench|whiff|fumes)"
    private const val LEAKS = "(leak|leaks|leaking|leaky|dripping|drips?|pouring|spraying|squirting|trickling|gushing|running down|coming out|pooling|puddles?|escap(e|ing))"
    val FUEL_LEAK = saysAnyPhrase("$FUEL${upToInOneClause(4)}($SMELLS|$LEAKS)", "($SMELLS|$LEAKS|losing)${upToInOneClause(5)}$FUEL")
    private const val HOLDS_BRAKE_FLUID = "(brake (fluid|lines?|hoses?)|calipers?|master cylinder|dot [345]|braking system)"
    private const val GETS_OUT = "($LEAKS|losing|wet|spurt(s|ing)?|burst|all over|(going|goes)( down)?$|(keeps|keep) (going down|dropping|disappearing)|empty|" +
        "(keep|kept|always|(having|had) to) (add|adding|top|topping|fill|filling|refill|refilling))"
    val BRAKE_LEAK = saysAnyPhrase(
        "$HOLDS_BRAKE_FLUID${upToInOneClause(4)}$GETS_OUT", "$GETS_OUT${upToInOneClause(4)}$HOLDS_BRAKE_FLUID",
        "brakes?( (is|are))?( (still|also|definitely|probably))? $LEAKS", "$LEAKS (from|out of)$WORDS{0,3} brakes?(?! (light|pedal|dust))",
    )
    val NOT_A_BRAKE_LEAK = saysAnyPhrase("oil", "coolant", "antifreeze", "water", "rain(ing|y)?", "transmission", "power steering", "bleed(ing)?")
    val NO_LEAK = saysAnyPhrase(
        "(no|not|isn't|doesn't|don't|never|without|nothing|nothing's|if it ever)${upToInOneClause(3)}($SMELLS|$LEAKS|fluid)",
        "(fixed|patched|repaired|replaced|used to|spilled|spilling)", "(out of|low on|enough) (gas|fuel|petrol)",
    )
    val NOT_THE_CAR = saysAnyPhrase(
        "stove", "kitchen", "house", "boat", "bike", "bike's", "motorcycle", "trailer", "mower", "furnace", "water heater", "neighborhood", "coffee", "washer fluid",
        "exhaust gas", "exhaust gases", "hands?", "fingers?", "clothes", "jeans", "shirt",
    )

    private const val DIAGNOSTIC = "(obd|obd ?2|obd ?ii|diagnostic|data link|dlc|scanner|scan tool)"
    val PORT = saysAnyPhrase(
        DIAGNOSTIC, "port", "adapter", "dongle", "code reader", "reader", "gadget", "(plug|plugs|plugged|plugging|hook|connect|stick|insert)$WORDS{0,3} (in|up|this|that|you|it)",
    )
    val FIND = saysAnyPhrase(
        "where", "where's", "wheres", "(help me|help us|trying to|need to) find", "find (the|my|this|that|where)", "locate", "location", "(which|what) (panel|side|port|socket)",
        "which one", "show me", "direct me", "point me", "is$WORDS{0,3} (plug|port|connector)$WORDS{0,3} (on|under|behind|by) the",
    )
    val OTHER_PORT = saysAnyPhrase(
        "usb", "hdmi", "aux", "charg(e|er|ing)", "trailer", "outlet", "heater", "phone", "buy", "sell", "order", "another", "drain", "fill", "hose", "vacuum", "exhaust",
        "intake", "spark", "jack", "cooler", "settings?", "app", "bluetooth menu",
    )

    private fun upTo(words: Int) = "$WORDS{0,$words} "

    private fun upToInOneClause(words: Int) = "( (?!(and|but|so|or|though|while|when|because|if|then) )[a-z0-9']+){0,$words} "
}
