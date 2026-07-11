package com.healthcon.seed

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

/**
 * Reads `dish_master_list.md` (canonical 1–500 list) + `recipes_batch_*.md`
 * and produces `seed_bundle.json` consumed by SeedLoader.
 *
 * Heuristic parser — the markdown is human-authored and varies between batches:
 *   - Batch 01 uses a long-form layout (separate Ingredients / Method / Nutrition sections).
 *   - Batches 02–17 use a compressed inline layout.
 *
 * Strategy: parse what we can cleanly (id, name, category, cuisine, diet, allergens, macros);
 * leave what we can't (free-text method/ingredients in compressed batches) as best-effort.
 * Nutritionist review will tighten this before release.
 *
 * Usage: gradlew :tools:seed-parser:buildSeed
 */
private val json = Json { prettyPrint = true; encodeDefaults = true }

fun main(args: Array<String>) {
    val repoRoot = File(args.getOrNull(0) ?: ".").canonicalFile
    val outFile  = File(args.getOrNull(1) ?: File(repoRoot, "app/src/main/assets/seed/seed_bundle.json").path)

    val masterFile = File(repoRoot, "dish_master_list.md")
    require(masterFile.exists()) { "Missing $masterFile" }

    val master = parseMasterList(masterFile)
    println("Master list: ${master.size} dishes")

    val batches = repoRoot.listFiles { f -> f.name.matches(Regex("recipes_batch_\\d+\\.md")) }
        ?.sortedBy { it.name }
        .orEmpty()
    println("Recipe batches: ${batches.size}")

    val recipesById = mutableMapOf<Int, ParsedRecipe>()
    for (b in batches) {
        val parsed = parseBatch(b, master)
        println("  ${b.name}: ${parsed.size} recipes")
        for (r in parsed) recipesById[r.id] = r
    }

    // After all batches are parsed, rescue method-step stubs of the form "Same as X" /
    // "As <dish-name>, ..." by copying steps from the referenced canonical recipe.
    rescueReferenceSteps(recipesById, master)

    val foodItems = mutableListOf<SeedFoodItem>()
    val recipes   = mutableListOf<SeedRecipe>()

    for (m in master) {
        val r = recipesById[m.id]
        val standardGrams = r?.servingGrams
            ?: defaultServingGrams(m.category, m.servingHint)
        val unit = unitTypeFor(m.category, m.servingHint)
        val kcal = r?.nutrition?.kcal ?: m.kcal.toFloat()

        foodItems += SeedFoodItem(
            id = m.id,
            name = m.name,
            category = m.category,
            cuisine = r?.cuisine ?: cuisineFromCategory(m.category),
            diet = normalizeDiet(r?.diet ?: dietFromCategory(m.category), m.name, m.category),
            unitType = unit,
            standardServingLabel = m.servingHint ?: defaultServingLabel(m.category),
            standardServingGrams = standardGrams,
            kcal = kcal,
            proteinG = r?.nutrition?.proteinG ?: 0f,
            carbsG = r?.nutrition?.carbsG ?: 0f,
            fatG = r?.nutrition?.fatG ?: 0f,
            fiberG = r?.nutrition?.fiberG ?: 0f,
            ironMg = r?.nutrition?.ironMg,
            calciumMg = r?.nutrition?.calciumMg,
            vitAUg = r?.nutrition?.vitAUg,
            vitCMg = r?.nutrition?.vitCMg,
            vitDUg = r?.nutrition?.vitDUg,
            vitB12Ug = r?.nutrition?.vitB12Ug,
            folateUg = r?.nutrition?.folateUg,
            zincMg = r?.nutrition?.zincMg,
            potassiumMg = r?.nutrition?.potassiumMg,
            sodiumMg = r?.nutrition?.sodiumMg,
            allergens = r?.allergens ?: "Unknown",
            aliases = buildAliases(m.name),
        )

        if (r != null) {
            recipes += SeedRecipe(
                foodItemId = m.id,
                difficulty = r.difficulty ?: "Easy",
                prepTimeMin = r.prepMin ?: 0,
                cookTimeMin = r.cookMin ?: 0,
                servings = r.servings ?: 1,
                servingLabel = r.servingLabel ?: m.servingHint.orEmpty(),
                ingredients = r.ingredients.map { SeedIngredient(it.first, it.second) },
                steps = r.steps,
            )
        }
    }

    val bundle = SeedBundle(version = 4, foodItems = foodItems, recipes = recipes)
    outFile.parentFile.mkdirs()
    outFile.writeText(json.encodeToString(bundle))
    println("Wrote ${foodItems.size} food items + ${recipes.size} recipes → ${outFile.relativeTo(repoRoot)}")
    val missing = master.size - recipes.size
    if (missing > 0) println("NOTE: $missing dishes have no parsed recipe (best-effort parser).")
}

// ---------- Master list ----------

// Matches `## <n>. <Header text> (<count>)` allowing arbitrary trailing prose after the count —
// real headers look like `## 2. Dals & Legume Dishes (60) — per katori (~200 ml)`. The original
// `matchEntire(... \(\d+\)\s*$)` only succeeded on `## 1. Breakfast Items (80)` because every
// later header has trailing text, so the parser kept currentCategory="Breakfast" for all 500.
private val masterCategoryHeader = Regex("^##\\s+\\d+\\.\\s+(.+?)\\s*\\(\\d+\\)(?:\\s.*)?$")
private val masterDishLine = Regex("^(\\d+)\\.\\s+(.+?)\\s*(?:\\(([^)]+)\\))?\\s*[—-]\\s*~?(\\d+)\\s*kcal", RegexOption.IGNORE_CASE)

data class MasterDish(val id: Int, val name: String, val category: String, val servingHint: String?, val kcal: Int)

private fun parseMasterList(file: File): List<MasterDish> {
    val out = mutableListOf<MasterDish>()
    var currentCategory = "Other"
    for (raw in file.readLines()) {
        val line = raw.trim()
        masterCategoryHeader.find(line)?.let {
            currentCategory = normalizeCategory(it.groupValues[1])
            return@let
        }
        masterDishLine.find(line)?.let { m ->
            val id = m.groupValues[1].toInt()
            // many dish lines have the name as "Name (3 pcs)" — group 3 captures the parenthetical
            val name = m.groupValues[2].trim()
            val hint = m.groupValues[3].takeIf { it.isNotBlank() }
            val kcal = m.groupValues[4].toInt()
            out += MasterDish(id, name, currentCategory, hint, kcal)
        }
    }
    return out
}

private fun normalizeCategory(rawHeader: String): String {
    val h = rawHeader.lowercase()
    return when {
        "breakfast" in h -> "Breakfast"
        "dal" in h || "legume" in h -> "Dal"
        "sabzi" in h || "curr" in h || "vegetable" in h -> "Sabzi"
        "rice" in h || "grain" in h -> "Rice"
        "roti" in h || "millet" in h || "bread" in h -> "Roti"
        "non-veg" in h || "non veg" in h || "chicken" in h || "fish" in h || "egg" in h -> "NonVeg"
        "salad" in h || "sprout" in h || "raita" in h -> "Salad"
        "soup" in h || "beverage" in h -> "Soup"
        "snack" in h -> "Snack"
        "sweet" in h -> "Sweet"
        else -> rawHeader.trim()
    }
}

// ---------- Recipe batches ----------

private val dishHeader = Regex("^#{2,4}\\s+(\\d+)\\.\\s+(.+?)\\s*$")
private val metaLineLong = Regex("\\*\\*([A-Za-z]+):\\*\\*\\s*([^|]+)")
private val nutritionHeader = Regex("\\*\\*(?:Nutrition\\s+per\\s+serving|Per\\s+serving|Per\\s+[^*]+)[^*]*\\*\\*", RegexOption.IGNORE_CASE)

data class Nutrition(
    val kcal: Float,
    val proteinG: Float,
    val carbsG: Float,
    val fatG: Float,
    val fiberG: Float,
    val ironMg: Float? = null,
    val calciumMg: Float? = null,
    val vitAUg: Float? = null,
    val vitCMg: Float? = null,
    val vitDUg: Float? = null,
    val vitB12Ug: Float? = null,
    val folateUg: Float? = null,
    val zincMg: Float? = null,
    val potassiumMg: Float? = null,
    val sodiumMg: Float? = null,
)

data class ParsedRecipe(
    val id: Int,
    val name: String,
    val cuisine: String?,
    val diet: String?,
    val difficulty: String?,
    val prepMin: Int?,
    val cookMin: Int?,
    val servings: Int?,
    val servingLabel: String?,
    val servingGrams: Float?,
    val allergens: String?,
    val nutrition: Nutrition?,
    val ingredients: List<Pair<String, String>>,
    val steps: List<String>,
)

private fun parseBatch(file: File, master: List<MasterDish>): List<ParsedRecipe> {
    val lines = file.readLines()
    val out = mutableListOf<ParsedRecipe>()
    // Batch 01 uses positional 1–20 numbering, not master-list IDs; remap by name.
    val isBatch01 = file.name == "recipes_batch_01.md"
    var i = 0
    while (i < lines.size) {
        val m = dishHeader.matchEntire(lines[i].trim())
        if (m == null) { i++; continue }
        var id = m.groupValues[1].toIntOrNull()
        if (id == null || id !in 1..500) { i++; continue }

        val name = m.groupValues[2].trim()
        if (isBatch01) {
            val resolved = resolveMasterId(name, master)
            if (resolved != null && resolved != id) {
                println("    batch_01 remap: '$name' #${id} -> master #${resolved}")
                id = resolved
            } else if (resolved == null) {
                println("    batch_01 WARN: '$name' #${id} did not resolve to a master entry; using positional")
            }
        }
        val bodyStart = i + 1
        // body runs until next dish header or end
        var j = bodyStart
        while (j < lines.size && dishHeader.matchEntire(lines[j].trim()) == null) j++
        val body = lines.subList(bodyStart, j)
        out += parseRecipeBlock(id, name, body)
        i = j
    }
    return out
}

private fun normalizeName(s: String): String =
    s.lowercase()
     .replace(Regex("\\([^)]*\\)"), " ")
     .replace(Regex("[^a-z0-9 ]"), " ")
     .replace(Regex("\\s+"), " ")
     .trim()

private val masterNameQualifierStripPrefixes = listOf("vegetable ", "veg ", "fresh ", "home style ", "homestyle ")

private fun resolveMasterId(rawName: String, master: List<MasterDish>): Int? {
    // Candidates in priority order: inside-parens first (often the canonical name in batch 01,
    // e.g. "Poha (Kanda Poha)"), then strip-parens, then drop common leading qualifiers.
    val candidates = mutableListOf<String>()
    Regex("\\(([^)]+)\\)").findAll(rawName).forEach {
        candidates += normalizeName(it.groupValues[1])
    }
    val stripped = normalizeName(rawName.replace(Regex("\\([^)]*\\)"), ""))
    candidates += stripped
    for (q in masterNameQualifierStripPrefixes) {
        if (stripped.startsWith(q)) candidates += stripped.removePrefix(q).trim()
    }
    candidates += normalizeName(rawName)
    val masterByName = master.associateBy { normalizeName(it.name) }
    for (c in candidates.filter { it.isNotBlank() }) {
        masterByName[c]?.let { return it.id }
    }
    return null
}

private fun parseRecipeBlock(id: Int, name: String, body: List<String>): ParsedRecipe {
    var meta = mutableMapOf<String, String>()
    var positional: List<String> = emptyList()
    var nutritionLine: String? = null
    var servingGrams: Float? = null
    val ingredients = mutableListOf<Pair<String, String>>()
    val steps = mutableListOf<String>()
    var section: String? = null   // null | "Ingredients" | "Method"

    for (raw in body) {
        val line = raw.trim()
        if (line.isBlank()) continue

        // Nutrition line — recognize a few prefixes
        if (line.contains("kcal", ignoreCase = true) &&
            (line.startsWith("**Per") || line.startsWith("**Nutrition") ||
             line.contains("Per serving", ignoreCase = true) || line.contains("Per ", ignoreCase = true) && line.contains("kcal"))) {
            nutritionLine = line
            servingGrams = extractGrams(line) ?: servingGrams
            continue
        }

        // Compressed-batch inline ingredients (batches 02–16):
        // "**Ingredients:** Rava 150 g; curd 150 g; carrot 40 g grated; …"
        if (line.startsWith("**Ingredients:**", ignoreCase = true)) {
            val rest = line.removePrefix("**Ingredients:**").removePrefix("**ingredients:**").trim()
            parseInlineIngredients(rest, ingredients)
            continue
        }

        // Compressed-batch inline method (batches 02–16):
        // "**Method:** 1. Step. 2. Step. 3. Step."
        if (line.startsWith("**Method:**", ignoreCase = true)) {
            val rest = line.removePrefix("**Method:**").removePrefix("**method:**").trim()
            parseInlineSteps(rest, steps)
            continue
        }

        // Metadata line: bold pipe-separated header at top of block
        if (line.startsWith("**") && line.contains("|") && meta.isEmpty() && positional.isEmpty()) {
            // long form: **Category:** X | **Cuisine:** Y | ...
            if (line.contains(":**")) {
                metaLineLong.findAll(line).forEach { meta[it.groupValues[1].trim()] = it.groupValues[2].trim().trimEnd('*').trim() }
            } else {
                // Batch 17 closes the metadata mid-line and trails prose:
                // "**Veg | Easy | 5+15 min | 8 pcs | Allergens.** Ragi flour 150 g; …"
                val (positionalSection, trailingProse) = splitPositionalAndTrailingProse(line)
                positional = positionalSection.split("|").map { it.trim() }
                if (trailingProse != null) {
                    parseInlineIngredients(trailingProse, ingredients)
                    steps += trailingProse
                }
            }
            continue
        }

        // Section markers (long form)
        when {
            line.equals("**Ingredients**", ignoreCase = true) -> { section = "Ingredients"; continue }
            line.equals("**Method**",      ignoreCase = true) -> { section = "Method"; continue }
        }

        when (section) {
            "Ingredients" -> if (line.startsWith("-")) {
                val item = line.removePrefix("-").trim()
                val parts = item.split("—", "-").map { it.trim() }
                if (parts.size >= 2) ingredients += parts[0] to parts.drop(1).joinToString(" - ")
                else ingredients += item to ""
            }
            "Method" -> {
                val cleaned = line.removePrefix("**").removeSuffix("**").trim()
                if (cleaned.matches(Regex("^-{3,}$"))) {
                    section = null
                } else if (cleaned.matches(Regex("^\\d+\\..+"))) {
                    steps += cleaned.replaceFirst(Regex("^\\d+\\.\\s*"), "")
                } else if (cleaned.isNotEmpty()) {
                    steps += cleaned
                }
            }
            else -> { /* body prose in compressed batches — ignored for v1 */ }
        }
    }

    // Two positional layouts: batches 02–16 use 8 fields (Category | Cuisine | Diet | Difficulty
    // | Prep | Cook | Serves | Allergens). Batch 17 compresses to 5 fields, omitting category and
    // cuisine and combining prep+cook (Diet | Difficulty | prep+cook | Serves | Allergens).
    val isBatch17 = meta.isEmpty() && positional.size == 5
    val cuisine: String?
    val diet: String?
    val difficulty: String?
    val prepMin: Int?
    val cookMin: Int?
    val servings: Int?
    val servingLabel: String?
    val allergens: String?
    if (isBatch17) {
        cuisine = null
        diet = positional[0]
        difficulty = positional[1]
        val combinedTime = positional[2]
        val plusMatch = Regex("(\\d+)\\s*\\+\\s*(\\d+)").find(combinedTime)
        if (plusMatch != null) {
            prepMin = plusMatch.groupValues[1].toIntOrNull()
            cookMin = plusMatch.groupValues[2].toIntOrNull()
        } else {
            prepMin = extractMinutes(combinedTime)
            cookMin = null
        }
        servings = extractServings(positional[3])
        servingLabel = positional[3]
        allergens = positional[4].trimEnd('.', ' ', '*').trim().takeIf { it.isNotBlank() }
    } else {
        cuisine = meta["Cuisine"] ?: positional.getOrNull(1)
        diet = meta["Diet"] ?: positional.getOrNull(2)
        difficulty = meta["Difficulty"] ?: positional.getOrNull(3)
        prepMin = (meta["Prep"] ?: positional.getOrNull(4))?.let(::extractMinutes)
        cookMin = (meta["Cook"] ?: positional.getOrNull(5))?.let(::extractMinutes)
        servings = (meta["Servings"] ?: positional.getOrNull(6))?.let(::extractServings)
        servingLabel = meta["Servings"] ?: positional.getOrNull(6)
        allergens = meta["Allergens"] ?: positional.getOrNull(7)
    }

    return ParsedRecipe(
        id = id,
        name = name,
        cuisine = cuisine?.takeIf { it.isNotBlank() },
        diet = diet?.takeIf { it.isNotBlank() },
        difficulty = difficulty?.takeIf { it.isNotBlank() },
        prepMin = prepMin,
        cookMin = cookMin,
        servings = servings,
        servingLabel = servingLabel,
        servingGrams = servingGrams,
        allergens = allergens?.takeIf { it.isNotBlank() },
        nutrition = nutritionLine?.let(::parseNutrition),
        ingredients = ingredients,
        steps = steps,
    )
}

private fun extractMinutes(s: String): Int? {
    val m = Regex("(\\d+)\\s*min").find(s) ?: return null
    return m.groupValues[1].toIntOrNull()
}

private fun extractServings(s: String): Int? = Regex("^\\d+").find(s.trim())?.value?.toIntOrNull()

private fun extractGrams(s: String): Float? =
    Regex("~?(\\d+(?:\\.\\d+)?)\\s*g\\b", RegexOption.IGNORE_CASE).find(s)?.groupValues?.get(1)?.toFloatOrNull()

private fun parseNutrition(line: String): Nutrition? {
    // Strip the leading bold prefix up through ":**"
    val payload = line.substringAfter(":**", line)
        .replace("·", "|")              // batch 17 uses middle dots
        .replace("\\*\\*".toRegex(), "")
    val tokens = payload.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    var kcal = 0f; var p = 0f; var c = 0f; var fat = 0f; var fb = 0f
    var fe: Float? = null; var ca: Float? = null; var vitA: Float? = null; var vitC: Float? = null
    var vitD: Float? = null; var b12: Float? = null; var folate: Float? = null
    var zn: Float? = null; var k: Float? = null; var na: Float? = null

    for (raw in tokens) {
        val t = raw.trim().trimStart('~')
        val num = Regex("(\\d+(?:\\.\\d+)?)").find(t)?.value?.toFloatOrNull() ?: continue
        val lower = t.lowercase()
        when {
            "kcal"   in lower || "energy"  in lower -> kcal = num
            lower.startsWith("p ") || "protein" in lower -> p = num
            lower.startsWith("c ") || "carbs"   in lower -> c = num
            lower.startsWith("f ") || "fat"     in lower -> fat = num
            lower.startsWith("fb ")|| "fiber"   in lower -> fb = num
            "iron"   in lower || lower.startsWith("fe ")   -> fe = num
            "calcium" in lower || lower.startsWith("ca ")  -> ca = num
            "vit a" in lower || lower.startsWith("vita ") -> vitA = num
            "vit c" in lower || lower.startsWith("vitc ") -> vitC = num
            "vit d" in lower || lower.startsWith("vitd ") -> vitD = num
            "b12"   in lower                              -> b12 = num
            "folate" in lower                             -> folate = num
            "zinc"  in lower || lower.startsWith("zn ")   -> zn = num
            "potassium" in lower || lower.startsWith("k ") -> k = num
            "sodium" in lower || lower.startsWith("na ")  -> na = num
        }
    }
    if (kcal == 0f) return null
    return Nutrition(kcal, p, c, fat, fb, fe, ca, vitA, vitC, vitD, b12, folate, zn, k, na)
}

// ---------- Defaults ----------

private fun defaultServingGrams(category: String, hint: String?): Float {
    hint?.let { extractGrams(it) }?.let { return it }
    return when (category) {
        "Rice" -> 200f
        "Soup" -> 200f
        "Roti" -> 60f
        "Breakfast" -> 180f
        "Dal", "Sabzi" -> 150f
        "Salad" -> 150f
        "Snack" -> 100f
        "Sweet" -> 40f
        "NonVeg" -> 150f
        else -> 150f
    }
}

private fun defaultServingLabel(category: String): String = when (category) {
    "Dal", "Sabzi" -> "1 katori (150 g)"
    "Rice" -> "1 plate (200 g)"
    "Soup" -> "1 bowl (200 ml)"
    "Roti" -> "1 piece"
    "Salad" -> "1 katori (150 g)"
    else -> ""
}

private fun unitTypeFor(category: String, hint: String?): String {
    if (category == "Soup") return "ml"
    if (hint != null && Regex("\\bml\\b", RegexOption.IGNORE_CASE).containsMatchIn(hint)) return "ml"
    if (category == "Roti" || (hint != null && Regex("\\bpcs?\\b|\\bpiece", RegexOption.IGNORE_CASE).containsMatchIn(hint))) return "piece"
    return "g"
}

private fun cuisineFromCategory(category: String): String = "Indian"

private fun dietFromCategory(category: String): String = when (category) {
    "NonVeg" -> "NonVeg"
    else -> "Veg"
}

/**
 * Collapses raw diet strings from the recipe markdown to the four canonical values
 * (Veg / NonVeg / Vegan / Eggetarian) per FR-1.2. The source uses inconsistent casing
 * ("Non-Veg" vs "Non-veg"), occasional combined forms ("Veg/Vegan"), and protein-named
 * subtypes ("Chicken", "Fish", "Mutton", "Seafood") that all collapse to NonVeg.
 *
 * Ordering matters: check Egg before NonVeg so eggetarian recipes don't land in NonVeg.
 */
internal fun normalizeDiet(raw: String, dishName: String, category: String): String {
    val lower = raw.trim().lowercase().replace("-", "").replace("_", "").replace("/", " ")
    return when {
        lower.contains("vegan") -> "Vegan"
        lower == "egg" || lower == "eggetarian" || lower.startsWith("egg ") || lower.contains(" egg") -> "Eggetarian"
        lower.isBlank() -> dietFromCategory(category)
        lower == "veg" || lower.startsWith("veg ") || lower == "vegetarian" -> "Veg"
        lower.contains("nonveg") || lower.contains("non veg") -> "NonVeg"
        lower in NONVEG_SUBTYPES -> "NonVeg"
        else -> {
            // Last-ditch heuristic: if the dish name itself names a non-veg protein, treat as NonVeg.
            val nameLower = dishName.lowercase()
            if (NONVEG_NAME_HINTS.any { it in nameLower }) "NonVeg" else "Veg"
        }
    }
}

private val NONVEG_SUBTYPES = setOf(
    "nonveg", "chicken", "mutton", "lamb", "goat", "fish", "seafood", "prawn",
    "prawns", "shrimp", "crab", "meat",
)

private val NONVEG_NAME_HINTS = listOf(
    "chicken", "mutton", "lamb", "fish", "prawn", "shrimp", "crab", "egg", "meat", "keema",
)

/**
 * Walks every parsed recipe and, when its only "step" is a reference like
 * "Same as methi thepla" or "As onion uttapam, ...", looks up the referenced master dish
 * and copies its (multi-step) instructions in. This rescues ~30 batch-02..16 content stubs.
 *
 * Only fires when the source recipe has ≤ 1 step AND the reference resolves to a master dish
 * whose recipe has more steps than ours — otherwise we'd happily replace a thin stub with
 * another thin stub.
 */
private fun rescueReferenceSteps(
    recipesById: MutableMap<Int, ParsedRecipe>,
    master: List<MasterDish>,
) {
    var rescued = 0
    val refRegex = Regex(
        "^(?:same\\s+as|as\\s+per|method\\s+as|prepare\\s+as|cook\\s+as|as)\\s+(.+?)(?:[,;.]|\\s+but\\b|\\s+with\\b|\\s+topping\\b|\\s+adding\\b|\\s*$)",
        RegexOption.IGNORE_CASE,
    )
    for ((id, recipe) in recipesById.toMap()) {
        if (recipe.steps.size > 1) continue
        val singleStep = recipe.steps.firstOrNull()?.trim().orEmpty()
        if (singleStep.isEmpty()) continue
        val match = refRegex.find(singleStep) ?: continue
        val refName = match.groupValues[1].trim().trimEnd('.', ',', ';', ' ')
        val refId = resolveMasterId(refName, master) ?: continue
        val refRecipe = recipesById[refId] ?: continue
        if (refRecipe.steps.size <= recipe.steps.size) continue
        // Prepend the reference note as an annotation step so the source intent is preserved.
        val merged = listOf("$singleStep.") + refRecipe.steps
        recipesById[id] = recipe.copy(steps = merged)
        rescued++
    }
    if (rescued > 0) println("Rescued $rescued recipe step list(s) via reference resolution.")
}

// ---------- Aliases / synonyms ----------

/**
 * Hindi/regional ↔ English synonym groups. Each set is mutually synonymous: if any token in a dish
 * name appears in a group, all other tokens in that group are emitted as aliases so FTS finds the
 * dish whether the user searches "bhindi", "okra", or "ladyfinger".
 *
 * Curated — covers the highest-impact mismatches across the 500 dishes. Add lines as users report
 * missing synonyms; no need to be exhaustive.
 */
private val synonymGroups: List<Set<String>> = listOf(
    setOf("dahi", "curd", "yogurt", "yoghurt"),
    setOf("bhindi", "okra", "ladyfinger", "ladiesfinger", "vendakkai"),
    setOf("baingan", "brinjal", "eggplant", "aubergine", "kathirikai", "vangi"),
    setOf("aloo", "alu", "potato"),
    setOf("gobi", "gobhi", "cauliflower"),
    setOf("methi", "fenugreek"),
    setOf("palak", "spinach"),
    setOf("pyaaz", "pyaz", "onion", "kanda"),
    setOf("tamatar", "tomato"),
    setOf("adrak", "ginger"),
    setOf("lehsun", "lasoon", "garlic"),
    setOf("mirch", "mirchi", "chilli", "chili", "chillies", "pepper"),
    setOf("nimbu", "lemon", "lime"),
    setOf("chawal", "rice"),
    setOf("dal", "daal", "lentil", "lentils", "pappu"),
    setOf("moong", "mung", "greengram"),
    setOf("toor", "arhar", "tuvar", "tur"),
    setOf("chana", "chickpea", "chickpeas", "garbanzo", "chole"),
    setOf("rajma", "kidneybeans", "kidneybean"),
    setOf("masoor", "redlentil", "redlentils"),
    setOf("urad", "blackgram"),
    setOf("besan", "gramflour", "chickpeaflour"),
    setOf("atta", "wholewheat", "wholewheatflour"),
    setOf("maida", "refinedflour", "allpurpose", "allpurposeflour"),
    setOf("ghee", "clarifiedbutter"),
    setOf("paneer", "cottagecheese"),
    setOf("jeera", "cumin", "zeera"),
    setOf("haldi", "turmeric"),
    setOf("dhania", "coriander", "cilantro", "kothmir"),
    setOf("pudina", "mint"),
    setOf("karela", "bittergourd", "bittermelon"),
    setOf("lauki", "bottlegourd", "ghiya", "doodhi", "sorakaya"),
    setOf("kaddu", "pumpkin"),
    setOf("mooli", "radish", "daikon", "mullangi"),
    setOf("gajar", "carrot"),
    setOf("shimla", "capsicum", "bellpepper"),
    setOf("kheera", "cucumber", "kakdi"),
    setOf("nariyal", "coconut", "thengai"),
    setOf("imli", "tamarind", "puli"),
    setOf("chai", "tea"),
    setOf("lassi", "yogurtdrink"),
    setOf("murgh", "murg", "chicken", "kozhi"),
    setOf("machli", "machhli", "fish", "meen"),
    setOf("jhinga", "prawn", "prawns", "shrimp", "shrimps", "eral"),
    setOf("anda", "ande", "egg", "eggs", "muttai"),
    setOf("mutton", "lamb", "goat"),
    setOf("keema", "kheema", "mince"),
    setOf("biryani", "biriyani", "biriani"),
    setOf("pulao", "pilaf", "pilau", "pulav"),
    setOf("roti", "chapati", "chapatti", "phulka", "fulka"),
    setOf("paratha", "parantha", "parotta"),
    setOf("naan", "kulcha"),
    setOf("sabzi", "sabji", "subzi", "curry", "kuzhambu"),
    setOf("bhurji", "scramble", "scrambled"),
    setOf("tikka", "kebab", "kabab", "tikki"),
    setOf("pakora", "pakoda", "fritter", "bhajji", "bajji"),
    setOf("raita", "yogurtdip"),
    setOf("chutney", "pachadi", "dip"),
    setOf("papad", "papadum", "popadom", "appalam"),
    setOf("idli", "iddli", "iddly"),
    setOf("dosa", "dosai"),
    setOf("vada", "vadai", "wada"),
    setOf("sambar", "sambhar"),
    setOf("rasam", "charu", "saaru"),
    setOf("upma", "uppittu", "uppumavu"),
    setOf("poha", "pohe", "pauwa"),
    setOf("dhokla", "dhokra"),
    setOf("uttapam", "uthappam"),
    setOf("appam", "aappam"),
    setOf("idiyappam", "stringhopper", "santhakai"),
    setOf("puttu", "pittu"),
    setOf("kheer", "payasam", "phirni"),
    setOf("halwa", "kesari"),
    setOf("ladoo", "laddu", "laddoo"),
    setOf("barfi", "burfi"),
    setOf("samosa", "samusa"),
    setOf("kachori", "kachauri"),
    setOf("vegetable", "veg", "veggie", "sabzi"),
    setOf("milk", "doodh"),
    setOf("butter", "makhan"),
    setOf("cabbage", "patta", "patgobi"),
    setOf("peas", "matar", "mutter"),
    setOf("beans", "phali"),
    setOf("snakegourd", "padwal", "potala"),
    setOf("yam", "suran", "jimikand"),
    setOf("colocasia", "arbi", "arvi", "taro"),
    setOf("rawbanana", "kelaki", "vazhakkai"),
    setOf("clove", "laung", "lavang"),
    setOf("cardamom", "elaichi"),
    setOf("cinnamon", "dalchini"),
    setOf("blackpepper", "kalimirch"),
    setOf("mustard", "rai", "sarson"),
)

private val aliasIndex: Map<String, Set<String>> by lazy {
    val m = mutableMapOf<String, Set<String>>()
    for (group in synonymGroups) for (token in group) m[token] = group
    m
}

private fun tokenize(name: String): List<String> =
    name.lowercase()
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }

internal fun buildAliases(dishName: String): String {
    val tokens = tokenize(dishName)
    val present = tokens.toSet()
    val out = linkedSetOf<String>()
    for (t in tokens) {
        val group = aliasIndex[t] ?: continue
        for (syn in group) if (syn !in present) out += syn
    }
    return out.joinToString(" ")
}

// ---------- Inline parsers for compressed batches ----------

/**
 * For batch 17, the metadata is closed mid-line and free-text prose follows on the same line:
 *   "**Veg | Easy | 5+15 min | 8 pcs | Allergens.** Ragi flour 150 g; …"
 * Returns the positional section (without surrounding `**`) and any trailing prose.
 */
private fun splitPositionalAndTrailingProse(line: String): Pair<String, String?> {
    val stripped = line.trimStart('*')
    val innerClose = stripped.indexOf("**")
    if (innerClose < 0) {
        return stripped.trimEnd('*').trim() to null
    }
    val section = stripped.substring(0, innerClose).trim()
    val prose = stripped.substring(innerClose + 2).trim()
    return section to prose.takeIf { it.isNotBlank() }
}

// Whitespace immediately followed by a digit or Unicode vulgar fraction — splits "Rava 150 g" into
// name="Rava" and qty="150 g". Conservative: only fires on actual numeric quantities.
private val qtyStartRe = Regex("\\s+(?=(?:~?\\d|[¼½¾⅓⅔⅛⅜⅝⅞]))")

private fun parseInlineIngredients(rest: String, out: MutableList<Pair<String, String>>) {
    if (rest.isBlank()) return
    val cleaned = rest.trimEnd('.', ' ', '*').trim()
    val fragments = cleaned.split(";").map { it.trim() }.filter { it.isNotBlank() }
    for (frag in fragments) {
        val qtyMatch = qtyStartRe.find(frag)
        if (qtyMatch != null) {
            val name = frag.substring(0, qtyMatch.range.first).trim().trimEnd(',', '.', ':').trim()
            val qty = frag.substring(qtyMatch.range.last + 1).trim().trimEnd(',', '.').trim()
            if (name.isNotEmpty()) out += name to qty else out += frag to ""
        } else {
            out += frag.trimEnd(',', '.').trim() to ""
        }
    }
}

/**
 * Recovers numbered method steps from inline prose like "1. First. 2. Second. 3. Third."
 * Prepends a "0. " sentinel so the leading step also splits cleanly. If no step numbers are
 * present (some recipes write a single sentence), the whole prose is preserved as one step.
 */
private fun parseInlineSteps(rest: String, out: MutableList<String>) {
    if (rest.isBlank()) return
    val padded = "0. ${rest.trim()}"
    val parts = padded.split(Regex("\\s*\\d{1,2}\\.\\s+"))
        .map { it.trim().trimEnd('.', ' ').trim() }
        .filter { it.isNotBlank() }
    out.addAll(parts)
}
