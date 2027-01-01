package org.homeswap.pixel.data

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.Month
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sqrt
import org.json.JSONObject

data class ParsedWidgetResult(
    val spec: LocalWidgetSpec,
    val stage: String,
    val confidence: Float,
)

class LocalWidgetParser(context: Context) {
    private val model: DualHeadModel? = loadModel(context)

    fun parse(rawInput: String): ParsedWidgetResult {
        val input = rawInput.trim()
        if (input.isBlank()) {
            return ParsedWidgetResult(
                spec = LocalWidgetSpec(
                    type = LocalWidgetType.NOTE_CARD,
                    title = "Quick Note",
                    spanX = 4,
                    spanY = 2,
                ),
                stage = "Ready",
                confidence = 1f,
            )
        }

        val tokens = tokenize(input)
        val (predictedIntent, prob) = predictIntent(input, tokens)
        val tagged = predictTokenTags(tokens)

        val titleTokens = tagged.filter { it.second == "TITLE" }.map { it.first }
        val dateTokens = tagged.filter { it.second == "DATE" }.map { it.first }
        val colorTokens = tagged.filter { it.second == "COLOR" }.map { it.first }
        val goalTokens = tagged.filter { it.second == "GOAL" }.map { it.first }
        val cityTokens = tagged.filter { it.second == "CITY" }.map { it.first }

        val lower = input.lowercase()
        val accentToken = resolveAccent(colorTokens.joinToString(" ").ifBlank { input })
        val resolvedDate = resolveFuzzyDateIso(input)
            ?: resolveFuzzyDateIso(dateTokens.joinToString(" "))
        val resolvedGoal = resolveGoal(goalTokens.joinToString(" "))
            ?: resolveGoal(input)
        val worldClockCity = resolveCityOrZoneLabel(input, cityTokens)
        val isWorldClockIntent = Regex("""\b(world\s*clock|timezone|time\s+zone|time\s+in|clock\s+in|local\s+time)\b""").containsMatchIn(lower) ||
            (Regex("""\b(clock|time)\b""").containsMatchIn(lower) && worldClockCity != null)
        val isBatteryIntent = Regex("""\b(battery|charging|charge|power|alarm|alarms)\b""").containsMatchIn(lower)
        val isWeatherIntent = Regex("""\b(weather|forecast|temp|temperature|rain|sunny|snow|uv)\b""").containsMatchIn(lower)
        val isHabitIntent = Regex("""\b(habit|track|counter|streak|daily|goal|glasses|cups|steps|pages|reps|pushups|water)\b""").containsMatchIn(lower)
        val isCountdownIntent = Regex("""\b(countdown|days\s+until|until|till|left|before)\b""").containsMatchIn(lower)

        val resolvedCity = (cityTokens.joinToString(" ").trim().takeIf { it.isNotBlank() } ?: worldClockCity)
            ?.split(" ")
            ?.joinToString(" ") { w -> w.replaceFirstChar { c -> c.titlecase() } }

        val resolvedType = when {
            isWorldClockIntent -> LocalWidgetType.WORLD_CLOCK
            isBatteryIntent -> LocalWidgetType.BATTERY_ALARM
            isWeatherIntent && !isCountdownIntent -> LocalWidgetType.WEATHER
            prob >= 0.52f -> predictedIntent
            isCountdownIntent || (resolvedDate != null && !isHabitIntent) -> LocalWidgetType.COUNTDOWN
            isHabitIntent || (resolvedGoal != null && goalTokens.isNotEmpty()) -> LocalWidgetType.HABIT_COUNTER
            resolvedCity != null && predictedIntent == LocalWidgetType.WEATHER -> LocalWidgetType.WEATHER
            else -> LocalWidgetType.NOTE_CARD
        }
        val stageLabel = "Local AI · ${resolvedType.label}"

        val cleanedTitle = cleanTitleTokens(
            taggedTitle = titleTokens,
            allTokens = tokens,
            dateTokens = dateTokens,
            colorTokens = colorTokens,
            goalTokens = goalTokens,
            cityTokens = cityTokens,
            resolvedType = resolvedType,
        )
        val finalTitle = if (cleanedTitle.isNotBlank()) {
            cleanedTitle.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            defaultTitleFor(resolvedType)
        }

        val (defaultSpanX, defaultSpanY) = defaultSpansFor(resolvedType)
        val finalGoal = if (resolvedType == LocalWidgetType.HABIT_COUNTER) (resolvedGoal ?: 8) else null
        val subtitle = when (resolvedType) {
            LocalWidgetType.WEATHER -> resolvedCity
            LocalWidgetType.WORLD_CLOCK -> resolvedCity ?: "Manila"
            LocalWidgetType.COUNTDOWN -> if (resolvedDate == null) "Tap to set date" else null
            LocalWidgetType.BATTERY_ALARM -> "Device power & alarms"
            LocalWidgetType.HABIT_COUNTER -> if (finalGoal != null) "Daily goal: $finalGoal" else "Tap + to log"
            LocalWidgetType.NOTE_CARD -> null
        }

        val spec = LocalWidgetSpec(
            type = resolvedType,
            title = if (resolvedType == LocalWidgetType.WORLD_CLOCK) "World clock" else finalTitle,
            subtitle = subtitle,
            targetDateIso = if (resolvedType == LocalWidgetType.COUNTDOWN) {
                resolvedDate ?: LocalDate.now().plusDays(7).format(DateTimeFormatter.ISO_LOCAL_DATE)
            } else {
                null
            },
            habitCount = 0,
            habitGoal = finalGoal,
            accentToken = accentToken,
            spanX = defaultSpanX,
            spanY = defaultSpanY,
        )

        return ParsedWidgetResult(spec = spec, stage = stageLabel, confidence = prob)
    }

    fun patch(existing: LocalWidgetSpec, deltaPrompt: String): LocalWidgetSpec {
        val delta = deltaPrompt.trim()
        if (delta.isBlank()) return existing

        val tokens = tokenize(delta)
        val (deltaIntent, deltaProb) = predictIntent(delta, tokens)
        val tagged = predictTokenTags(tokens)

        val dateTokens = tagged.filter { it.second == "DATE" }.map { it.first }
        val colorTokens = tagged.filter { it.second == "COLOR" }.map { it.first }
        val goalTokens = tagged.filter { it.second == "GOAL" }.map { it.first }
        val cityTokens = tagged.filter { it.second == "CITY" }.map { it.first }
        val titleTokens = tagged.filter { it.second == "TITLE" }.map { it.first }

        val newAccent = resolveAccentOrNull(colorTokens.joinToString(" ").ifBlank { delta }) ?: existing.accentToken
        val newDate = resolveFuzzyDateIso(delta) ?: resolveFuzzyDateIso(dateTokens.joinToString(" "))
        val newGoal = resolveGoal(goalTokens.joinToString(" "))
            ?: if (existing.type == LocalWidgetType.HABIT_COUNTER) resolveGoal(delta) else null
        val newCity = (cityTokens.joinToString(" ").trim().takeIf { it.isNotBlank() } ?: resolveCityOrZoneLabel(delta, cityTokens))
            ?.split(" ")
            ?.joinToString(" ") { w -> w.replaceFirstChar { c -> c.titlecase() } }

        val explicitColorOnly = resolveAccentOrNull(delta) != null && titleTokens.none {
            it.lowercase() !in PATCH_STOPWORDS && resolveAccentOrNull(it) == null
        }
        val lower = delta.lowercase()
        val explicitClock = Regex("""\b(world\s*clock|timezone|clock\s+in|time\s+in)\b""").containsMatchIn(lower)
        val explicitBattery = Regex("""\b(battery|alarm)\b""").containsMatchIn(lower)

        val newType = when {
            explicitClock -> LocalWidgetType.WORLD_CLOCK
            explicitBattery -> LocalWidgetType.BATTERY_ALARM
            deltaProb >= 0.78f && !explicitColorOnly -> deltaIntent
            else -> existing.type
        }
        val cleanedTitle = if (explicitColorOnly) "" else {
            cleanTitleTokens(titleTokens, tokens, dateTokens, colorTokens, goalTokens, cityTokens, newType)
        }
        val newTitle = if (cleanedTitle.length >= 2 && newCity == null && newDate == null && newGoal == null) {
            cleanedTitle.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else if (Regex("""\b(title|rename|call\s+it|named)\b""").containsMatchIn(lower) && cleanedTitle.length >= 2) {
            cleanedTitle.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        } else {
            existing.title
        }

        val (sx, sy) = if (newType != existing.type) defaultSpansFor(newType) else (existing.spanX to existing.spanY)

        return existing.copy(
            type = newType,
            title = newTitle,
            subtitle = when (newType) {
                LocalWidgetType.WEATHER, LocalWidgetType.WORLD_CLOCK -> newCity ?: existing.subtitle
                LocalWidgetType.COUNTDOWN -> if (newDate != null) null else existing.subtitle
                LocalWidgetType.HABIT_COUNTER -> {
                    val g = newGoal ?: existing.habitGoal
                    if (g != null) "Daily goal: $g" else existing.subtitle
                }
                else -> existing.subtitle
            },
            targetDateIso = if (newType == LocalWidgetType.COUNTDOWN) {
                newDate ?: existing.targetDateIso
            } else {
                null
            },
            habitGoal = if (newType == LocalWidgetType.HABIT_COUNTER) {
                newGoal ?: existing.habitGoal ?: 8
            } else {
                null
            },
            accentToken = newAccent,
            spanX = sx,
            spanY = sy,
        )
    }

    private fun resolveCityOrZoneLabel(raw: String, cityTokens: List<String>): String? {
        if (cityTokens.isNotEmpty()) return cityTokens.joinToString(" ")
        val lower = raw.lowercase()
        val knownCities = listOf(
            "manila", "tokyo", "london", "new york", "paris", "berlin", "bratislava",
            "prague", "vienna", "sydney", "los angeles", "san francisco", "dubai",
            "singapore", "seoul", "toronto", "chicago", "madrid", "rome", "amsterdam",
        )
        knownCities.firstOrNull { lower.contains(it) }?.let { return it }
        Regex("""\bin\s+([A-Z][a-zA-Z]+(?:\s+[A-Z][a-zA-Z]+)?)\b""").find(raw)?.let { m ->
            return m.groupValues[1]
        }
        return null
    }

    private fun cleanTitleTokens(
        taggedTitle: List<String>,
        allTokens: List<String>,
        dateTokens: List<String>,
        colorTokens: List<String>,
        goalTokens: List<String>,
        cityTokens: List<String>,
        resolvedType: LocalWidgetType,
    ): String {
        val dateKeywords = setOf(
            "today", "tomorrow", "yesterday", "week", "weekend", "month", "year", "days", "day",
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "jan", "january", "feb", "february", "mar", "march", "apr", "april", "may",
            "jun", "june", "jul", "july", "aug", "august", "sep", "sept", "september",
            "oct", "october", "nov", "november", "dec", "december",
        )
        val filteredTagged = taggedTitle
            .dropWhile { it.lowercase() in BOILERPLATE_WORDS }
            .dropLastWhile { it.lowercase() in BOILERPLATE_WORDS }
            .filterNot {
                val l = it.lowercase()
                l in FILLER_AUXILIARIES || (resolvedType == LocalWidgetType.COUNTDOWN && l in dateKeywords && taggedTitle.size > 1)
            }
        if (filteredTagged.isNotEmpty()) return filteredTagged.joinToString(" ")

        val slotWords = (dateTokens + colorTokens + goalTokens + cityTokens).map { it.lowercase() }.toSet()
        return allTokens
            .filter {
                val l = it.lowercase()
                l !in slotWords && l !in BOILERPLATE_WORDS && l !in FILLER_AUXILIARIES &&
                    l !in setOf("weather", "countdown", "battery", "alarm", "habit", "track", "note", "memo", "world", "clock", "time", "timezone", "phone")
            }
            .joinToString(" ")
    }

    companion object {
        private val FILLER_AUXILIARIES = setOf(
            "will", "be", "is", "are", "was", "were", "am", "have", "got", "i", "widget", "widgets",
            "days", "until", "till", "left", "countdown", "named", "rename",
        )
        private val BOILERPLATE_WORDS = setOf(
            "make", "create", "add", "build", "show", "give", "me", "a", "an", "the", "my",
            "for", "to", "on", "at", "in", "by", "until", "till", "after", "from", "now", "please",
            "change", "color", "colour", "title", "set", "it", "remind", "focus", "goal",
        )
        private val PATCH_STOPWORDS = BOILERPLATE_WORDS + FILLER_AUXILIARIES + setOf("red", "blue", "green", "mono", "primary", "default")
    }

    // --- Head 1: Sentence Intent Classification (Unigrams + Bigrams + Char 3-grams) ---

    private fun predictIntent(text: String, tokens: List<String>): Pair<LocalWidgetType, Float> {
        val m = model ?: return LocalWidgetType.NOTE_CARD to 0f
        if (tokens.isEmpty()) return LocalWidgetType.NOTE_CARD to 0f

        val feats = sentenceFeatures(text, tokens)
        val logits = FloatArray(m.intents.size) { idx ->
            val clsName = m.intents[idx]
            val wMap = m.intentWeights[clsName].orEmpty()
            var sum = m.intentBias.getOrElse(idx) { 0f }
            for ((k, v) in feats) {
                sum += (wMap[k] ?: 0f) * v
            }
            sum
        }

        val maxL = logits.maxOrNull() ?: 0f
        val exps = FloatArray(logits.size) { i -> exp((logits[i] - maxL).toDouble()).toFloat() }
        val sumExp = exps.sum().coerceAtLeast(1e-6f)
        var bestIdx = 0
        var bestProb = exps[0] / sumExp
        for (i in 1 until exps.size) {
            val p = exps[i] / sumExp
            if (p > bestProb) {
                bestProb = p
                bestIdx = i
            }
        }
        val bestType = runCatching { LocalWidgetType.valueOf(m.intents[bestIdx]) }
            .getOrDefault(LocalWidgetType.NOTE_CARD)
        return bestType to bestProb
    }

    private fun sentenceFeatures(text: String, origTokens: List<String>): Map<String, Float> {
        val toks = origTokens.map { it.lowercase() }
        val feats = HashMap<String, Float>(toks.size * 6)
        fun add(key: String, v: Float) {
            feats[key] = (feats[key] ?: 0f) + v
        }
        for (t in toks) {
            add("w:$t", 1.0f)
            for (g in charNgrams(t, 3)) {
                add("c:$g", 0.35f)
            }
        }
        for (i in 0 until toks.size - 1) {
            add("b:${toks[i]}_${toks[i + 1]}", 1.2f)
        }
        if (Regex("""\b20\d{2}-\d{1,2}-\d{1,2}\b""").containsMatchIn(text)) {
            feats["f:iso_date"] = 1.5f
        }
        if (Regex("""\b\d{1,3}/\d{1,4}\b""").containsMatchIn(text)) {
            feats["f:ratio"] = 1.5f
        }
        if (Regex("""\b\d+\b""").containsMatchIn(text)) {
            feats["f:has_num"] = 0.7f
        }
        var normSq = 0f
        for (v in feats.values) normSq += v * v
        val norm = sqrt(normSq).coerceAtLeast(1f)
        for (k in feats.keys.toList()) {
            feats[k] = feats.getValue(k) / norm
        }
        return feats
    }

    // --- Head 2: Per-Token Sequence Slot Tagger (O / TITLE / DATE / COLOR / GOAL / CITY) ---

    private fun predictTokenTags(origTokens: List<String>): List<Pair<String, String>> {
        val m = model ?: return origTokens.map { it to "TITLE" }
        val n = origTokens.size
        val result = ArrayList<Pair<String, String>>(n)
        for (i in 0 until n) {
            val feats = tokenFeatures(origTokens, i)
            var bestIdx = 0
            var bestLogit = Float.NEGATIVE_INFINITY
            for (tagIdx in m.tags.indices) {
                val tagName = m.tags[tagIdx]
                val wMap = m.tagWeights[tagName].orEmpty()
                var score = m.tagBias.getOrElse(tagIdx) { 0f }
                for ((k, v) in feats) {
                    score += (wMap[k] ?: 0f) * v
                }
                if (score > bestLogit) {
                    bestLogit = score
                    bestIdx = tagIdx
                }
            }
            result.add(origTokens[i] to m.tags[bestIdx])
        }
        return result
    }

    private fun tokenFeatures(toksOrig: List<String>, i: Int): Map<String, Float> {
        val n = toksOrig.size
        val w = toksOrig[i].lowercase()
        val feats = HashMap<String, Float>(24)
        fun add(key: String, v: Float) {
            feats[key] = (feats[key] ?: 0f) + v
        }

        feats["w:$w"] = 1.3f
        if (w.length >= 3) {
            feats["pre:${w.substring(0, 3)}"] = 0.7f
            feats["suf:${w.substring(w.length - 3)}"] = 0.7f
        }
        for (g in charNgrams(w, 3)) {
            add("c:$g", 0.35f)
        }

        val prev1 = if (i - 1 >= 0) toksOrig[i - 1].lowercase() else "<BOS>"
        val prev2 = if (i - 2 >= 0) toksOrig[i - 2].lowercase() else "<BOS2>"
        val next1 = if (i + 1 < n) toksOrig[i + 1].lowercase() else "<EOS>"
        val next2 = if (i + 2 < n) toksOrig[i + 2].lowercase() else "<EOS2>"
        feats["p1:$prev1"] = 0.9f
        feats["p2:$prev2"] = 0.5f
        feats["n1:$next1"] = 0.9f
        feats["n2:$next2"] = 0.5f
        feats["p1w:${prev1}_$w"] = 0.8f
        feats["wn1:${w}_$next1"] = 0.8f

        if (toksOrig[i].isNotEmpty() && toksOrig[i][0].isUpperCase() && i > 0) {
            feats["shape:cap_mid"] = 0.8f
        }
        if (w.all { it.isDigit() }) {
            feats["shape:digit"] = 1.1f
        }
        if ('/' in w) {
            feats["shape:slash"] = 1.2f
        }
        val posBucket = when {
            i == 0 -> "first"
            i == n - 1 -> "last"
            else -> "mid"
        }
        feats["pos:$posBucket"] = 0.5f

        var normSq = 0f
        for (v in feats.values) normSq += v * v
        val norm = sqrt(normSq).coerceAtLeast(1f)
        for (k in feats.keys.toList()) {
            feats[k] = feats.getValue(k) / norm
        }
        return feats
    }

    private fun tokenize(text: String): List<String> =
        Regex("""[A-Za-z0-9]+(?:/[0-9]+)?""").findAll(text).map { it.value }.toList()

    private fun charNgrams(word: String, n: Int): List<String> {
        val padded = "^$word$"
        if (padded.length < n) return listOf(padded)
        return (0..padded.length - n).map { padded.substring(it, it + n) }
    }

    // --- Slot Normalizers (Fuzzy date spelling, colors, integers) ---

    private fun resolveAccentOrNull(raw: String): WidgetAccentToken? {
        val lower = raw.lowercase()
        return when {
            Regex("""\b(red|crimson|coral)\b""").containsMatchIn(lower) -> WidgetAccentToken.RED
            Regex("""\b(blue|cyan|sky|ocean)\b""").containsMatchIn(lower) -> WidgetAccentToken.BLUE
            Regex("""\b(green|emerald|mint)\b""").containsMatchIn(lower) -> WidgetAccentToken.GREEN
            Regex("""\b(mono|monochrome|black|white|grey|gray)\b""").containsMatchIn(lower) -> WidgetAccentToken.MONO
            Regex("""\b(primary|default|theme)\b""").containsMatchIn(lower) -> WidgetAccentToken.PRIMARY
            else -> null
        }
    }

    private fun resolveAccent(raw: String): WidgetAccentToken =
        resolveAccentOrNull(raw) ?: WidgetAccentToken.PRIMARY

    private fun resolveGoal(raw: String): Int? {
        Regex("""\b\d{1,3}/(\d{1,4})\b""").find(raw)?.let { m ->
            return m.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
        }
        Regex("""\b(\d{1,4})\b""").find(raw)?.let { m ->
            return m.groupValues[1].toIntOrNull()?.takeIf { it > 0 }
        }
        return null
    }

    private fun normalizeDateTokens(raw: String): String {
        val vocab = listOf(
            "today", "tomorrow", "yesterday", "week", "weekend", "month",
            "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday",
            "january", "february", "march", "april", "june", "july", "august",
            "september", "october", "november", "december",
        )
        return raw.lowercase().split(Regex("""\s+""")).joinToString(" ") { w ->
            if (w.length >= 5 && w.all { it.isLetter() }) {
                val match = vocab.minByOrNull { levenshtein(w, it) }
                if (match != null && levenshtein(w, match) <= 2) match else w
            } else {
                w
            }
        }
    }

    private fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        var prev = IntArray(b.length + 1) { it }
        var cur = IntArray(b.length + 1)
        for (i in a.indices) {
            cur[0] = i + 1
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                cur[j + 1] = min(min(cur[j] + 1, prev[j + 1] + 1), prev[j] + cost)
            }
            val tmp = prev; prev = cur; cur = tmp
        }
        return prev[b.length]
    }

    private fun resolveFuzzyDateIso(raw: String): String? {
        if (raw.isBlank()) return null
        val lower = normalizeDateTokens(raw)
        val today = LocalDate.now()
        val fmt = DateTimeFormatter.ISO_LOCAL_DATE

        Regex("""\b(20\d{2})-(\d{1,2})-(\d{1,2})\b""").find(lower)?.let { m ->
            val y = m.groupValues[1].toIntOrNull()
            val mo = m.groupValues[2].toIntOrNull()
            val d = m.groupValues[3].toIntOrNull()
            if (y != null && mo != null && d != null) {
                runCatching { LocalDate.of(y, mo, d).format(fmt) }.getOrNull()?.let { return it }
            }
        }

        if (Regex("""\btomorrow\b""").containsMatchIn(lower)) return today.plusDays(1).format(fmt)
        if (Regex("""\btoday\b""").containsMatchIn(lower)) return today.format(fmt)

        val weekdays = mapOf(
            "monday" to DayOfWeek.MONDAY, "mon" to DayOfWeek.MONDAY,
            "tuesday" to DayOfWeek.TUESDAY, "tue" to DayOfWeek.TUESDAY,
            "wednesday" to DayOfWeek.WEDNESDAY, "wed" to DayOfWeek.WEDNESDAY,
            "thursday" to DayOfWeek.THURSDAY, "thu" to DayOfWeek.THURSDAY,
            "friday" to DayOfWeek.FRIDAY, "fri" to DayOfWeek.FRIDAY,
            "saturday" to DayOfWeek.SATURDAY, "sat" to DayOfWeek.SATURDAY,
            "sunday" to DayOfWeek.SUNDAY, "sun" to DayOfWeek.SUNDAY,
        )
        val wdPat = weekdays.keys.joinToString("|")

        Regex("""\bnext\s+(?:week\s+)?($wdPat)\b""").find(lower)?.let { m ->
            val dow = weekdays[m.groupValues[1]] ?: return@let
            val startOfNextWeek = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).plusWeeks(1)
            return startOfNextWeek.with(TemporalAdjusters.nextOrSame(dow)).format(fmt)
        }
        Regex("""\bthis\s+($wdPat)\b""").find(lower)?.let { m ->
            val dow = weekdays[m.groupValues[1]] ?: return@let
            return today.with(TemporalAdjusters.nextOrSame(dow)).format(fmt)
        }
        Regex("""\b($wdPat)\b""").find(lower)?.let { m ->
            val dow = weekdays[m.groupValues[1]] ?: return@let
            return today.with(TemporalAdjusters.next(dow)).format(fmt)
        }

        if (Regex("""\bnext\s+weekend\b""").containsMatchIn(lower)) {
            return today.with(TemporalAdjusters.next(DayOfWeek.SATURDAY)).format(fmt)
        }

        Regex("""\b(?:in|after)\s+(\d{1,3})\s+(day|days|week|weeks|month|months)\b""").find(lower)?.let { m ->
            val n = m.groupValues[1].toLongOrNull() ?: 1L
            val unit = m.groupValues[2]
            val target = when {
                unit.startsWith("day") -> today.plusDays(n)
                unit.startsWith("week") -> today.plusWeeks(n)
                else -> today.plusMonths(n)
            }
            return target.format(fmt)
        }

        if (Regex("""\bnext\s+week\b""").containsMatchIn(lower)) return today.plusWeeks(1).format(fmt)
        if (Regex("""\bnext\s+month\b""").containsMatchIn(lower)) return today.plusMonths(1).format(fmt)

        val months = mapOf(
            "jan" to Month.JANUARY, "january" to Month.JANUARY,
            "feb" to Month.FEBRUARY, "february" to Month.FEBRUARY,
            "mar" to Month.MARCH, "march" to Month.MARCH,
            "apr" to Month.APRIL, "april" to Month.APRIL,
            "may" to Month.MAY,
            "jun" to Month.JUNE, "june" to Month.JUNE,
            "jul" to Month.JULY, "july" to Month.JULY,
            "aug" to Month.AUGUST, "august" to Month.AUGUST,
            "sep" to Month.SEPTEMBER, "sept" to Month.SEPTEMBER, "september" to Month.SEPTEMBER,
            "oct" to Month.OCTOBER, "october" to Month.OCTOBER,
            "nov" to Month.NOVEMBER, "november" to Month.NOVEMBER,
            "dec" to Month.DECEMBER, "december" to Month.DECEMBER,
        )
        val moPat = months.keys.joinToString("|")
        Regex("""\b($moPat)\s+(\d{1,2})\b""").find(lower)?.let { m ->
            val mo = months[m.groupValues[1]]
            val d = m.groupValues[2].toIntOrNull()
            if (mo != null && d != null) {
                runCatching { LocalDate.of(today.year, mo, d) }.getOrNull()?.let { cand ->
                    return (if (cand.isBefore(today)) cand.plusYears(1) else cand).format(fmt)
                }
            }
        }
        Regex("""\b(\d{1,2})\s+($moPat)\b""").find(lower)?.let { m ->
            val d = m.groupValues[1].toIntOrNull()
            val mo = months[m.groupValues[2]]
            if (mo != null && d != null) {
                runCatching { LocalDate.of(today.year, mo, d) }.getOrNull()?.let { cand ->
                    return (if (cand.isBefore(today)) cand.plusYears(1) else cand).format(fmt)
                }
            }
        }

        Regex("""\b(\d{1,2})/(\d{1,2})\b""").find(lower)?.let { m ->
            val a = m.groupValues[1].toIntOrNull() ?: return@let
            val b = m.groupValues[2].toIntOrNull() ?: return@let
            runCatching { LocalDate.of(today.year, a, b) }.getOrNull()?.let { cand ->
                return (if (cand.isBefore(today)) cand.plusYears(1) else cand).format(fmt)
            }
        }

        // Named holidays & calendar milestones
        val holidayTarget: LocalDate? = when {
            Regex("""\b(christmas|xmas)\b""").containsMatchIn(lower) -> LocalDate.of(today.year, Month.DECEMBER, 25)
            Regex("""\b(new\s+year|nye)\b""").containsMatchIn(lower) -> LocalDate.of(today.year + 1, Month.JANUARY, 1)
            Regex("""\bhalloween\b""").containsMatchIn(lower) -> LocalDate.of(today.year, Month.OCTOBER, 31)
            Regex("""\bvalentine\b""").containsMatchIn(lower) -> LocalDate.of(today.year, Month.FEBRUARY, 14)
            Regex("""\b(end\s+of\s+month|month\s+end)\b""").containsMatchIn(lower) -> today.with(TemporalAdjusters.lastDayOfMonth())
            Regex("""\b(end\s+of\s+year|year\s+end)\b""").containsMatchIn(lower) -> LocalDate.of(today.year, Month.DECEMBER, 31)
            Regex("""\bweekend\b""").containsMatchIn(lower) -> today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
            else -> null
        }
        if (holidayTarget != null) {
            val upcoming = if (holidayTarget.isBefore(today)) holidayTarget.plusYears(1) else holidayTarget
            return upcoming.format(fmt)
        }

        return null
    }

    private fun defaultTitleFor(type: LocalWidgetType): String = when (type) {
        LocalWidgetType.COUNTDOWN -> "Countdown"
        LocalWidgetType.WEATHER -> "Weather"
        LocalWidgetType.HABIT_COUNTER -> "Daily Habit"
        LocalWidgetType.BATTERY_ALARM -> "Battery & Alarm"
        LocalWidgetType.WORLD_CLOCK -> "World clock"
        LocalWidgetType.NOTE_CARD -> "Quick Note"
    }

    private fun defaultSpansFor(type: LocalWidgetType): Pair<Int, Int> = when (type) {
        LocalWidgetType.COUNTDOWN -> 2 to 2
        LocalWidgetType.WEATHER -> 2 to 2
        LocalWidgetType.HABIT_COUNTER -> 2 to 2
        LocalWidgetType.WORLD_CLOCK -> 2 to 2
        LocalWidgetType.NOTE_CARD -> 4 to 2
        LocalWidgetType.BATTERY_ALARM -> 4 to 1
    }

    private data class DualHeadModel(
        val intents: List<String>,
        val intentBias: List<Float>,
        val intentWeights: Map<String, Map<String, Float>>,
        val tags: List<String>,
        val tagBias: List<Float>,
        val tagWeights: Map<String, Map<String, Float>>,
    )

    private fun loadModel(context: Context): DualHeadModel? {
        return try {
            val raw = context.assets.open("local_widget_model.json").bufferedReader().use { it.readText() }
            val json = JSONObject(raw)

            val intentsArr = json.getJSONArray("intents")
            val intents = List(intentsArr.length()) { intentsArr.getString(it) }
            val iBiasArr = json.getJSONArray("intentBias")
            val iBias = List(iBiasArr.length()) { iBiasArr.getDouble(it).toFloat() }
            val iWeightsObj = json.getJSONObject("intentWeights")
            val iWeights = buildMap {
                intents.forEach { cls ->
                    val obj = iWeightsObj.optJSONObject(cls)
                    val map = HashMap<String, Float>()
                    obj?.keys()?.forEach { k -> map[k] = obj.getDouble(k).toFloat() }
                    put(cls, map)
                }
            }

            val tagsArr = json.getJSONArray("tags")
            val tags = List(tagsArr.length()) { tagsArr.getString(it) }
            val tBiasArr = json.getJSONArray("tagBias")
            val tBias = List(tBiasArr.length()) { tBiasArr.getDouble(it).toFloat() }
            val tWeightsObj = json.getJSONObject("tagWeights")
            val tWeights = buildMap {
                tags.forEach { tag ->
                    val obj = tWeightsObj.optJSONObject(tag)
                    val map = HashMap<String, Float>()
                    obj?.keys()?.forEach { k -> map[k] = obj.getDouble(k).toFloat() }
                    put(tag, map)
                }
            }

            DualHeadModel(intents, iBias, iWeights, tags, tBias, tWeights)
        } catch (_: Throwable) {
            null
        }
    }
}
