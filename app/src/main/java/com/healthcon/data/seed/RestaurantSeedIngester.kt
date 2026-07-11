package com.healthcon.data.seed

import android.content.Context
import com.healthcon.data.dao.FoodItemDao
import com.healthcon.data.entity.FoodItem

/**
 * Ingests `assets/seed/restaurant_nutrition.csv` (restaurant Indian dishes — what users actually eat,
 * distinct from the 500-dish healthy master list used by FoodSuggester) into the `food_item` table.
 *
 * IDs are offset by [ID_OFFSET] to keep them out of the master (1–500) and custom (10000+) ranges.
 * Aliases (CSV `keywords` column, pipe-separated) feed the FTS shadow so users searching for regional
 * names ("sada dosa", "vengaya uttapam") still hit the canonical row.
 */
internal class RestaurantSeedIngester(
    private val context: Context,
    private val foodItemDao: FoodItemDao,
) {
    suspend fun ingest(): Int {
        val rows = readCsv() ?: return 0
        val items = rows.mapNotNull { parseRow(it) }
        if (items.isEmpty()) return 0
        foodItemDao.upsertAll(items)
        // Drop any restaurant-range rows from a previous catalog version that aren't in the
        // current CSV (e.g. duplicates that were merged + removed). The DAO query is FK-safe:
        // it skips any row still referenced by a FoodLog (`onDelete = RESTRICT`).
        val keptIds = items.map { it.id }
        foodItemDao.deleteStaleRestaurantRows(keptIds)
        return items.size
    }

    private fun readCsv(): List<String>? = runCatching {
        context.assets.open(ASSET_PATH).bufferedReader(Charsets.UTF_8).useLines { lines ->
            lines.drop(1).filter { it.isNotBlank() }.toList()
        }
    }.getOrNull()

    private fun parseRow(line: String): FoodItem? {
        val cols = splitCsvRow(line)
        if (cols.size < 12) return null
        val rawId = cols[0].trim().toIntOrNull() ?: return null
        val name = cols[1].trim()
        val category = cols[2].trim()
        val (servingGrams, unitType) = parseServing(cols[3].trim()) ?: return null
        val kcal = cols[4].trim().toFloatOrNull() ?: return null
        val carbs = cols[5].trim().toFloatOrNull() ?: 0f
        val protein = cols[6].trim().toFloatOrNull() ?: 0f
        val fat = cols[7].trim().toFloatOrNull() ?: 0f
        val fiber = cols[8].trim().toFloatOrNull() ?: 0f
        val micros = parseMicros(cols[9] + "; " + cols[10])
        val aliases = cols[11].replace('|', ' ').trim()

        return FoodItem(
            id = ID_OFFSET + rawId,
            name = name,
            category = category,
            cuisine = inferCuisine(category),
            diet = inferDiet(category, name),
            unitType = unitType,
            standardServingLabel = cols[3].trim(),
            standardServingGrams = servingGrams,
            kcal = kcal,
            proteinG = protein,
            carbsG = carbs,
            fatG = fat,
            fiberG = fiber,
            ironMg = micros[Micro.Iron],
            calciumMg = micros[Micro.Calcium],
            vitAUg = micros[Micro.VitA],
            vitCMg = micros[Micro.VitC],
            vitDUg = micros[Micro.VitD],
            vitB12Ug = micros[Micro.VitB12],
            folateUg = micros[Micro.Folate],
            zincMg = micros[Micro.Zinc],
            potassiumMg = micros[Micro.Potassium],
            sodiumMg = micros[Micro.Sodium],
            allergens = "None",
            isUserCustom = false,
            aliases = aliases,
        )
    }

    private fun parseServing(raw: String): Pair<Float, String>? {
        val parts = raw.split(' ').filter { it.isNotBlank() }
        if (parts.size < 2) return null
        val qty = parts[0].toFloatOrNull() ?: return null
        val unit = parts[1].lowercase()
        return if (unit == "g" || unit == "ml") qty to unit else null
    }

    private fun inferCuisine(category: String): String = when {
        category.startsWith("South Indian", ignoreCase = true) -> "South Indian"
        category.startsWith("North Indian", ignoreCase = true) -> "North Indian"
        else -> "Indian"
    }

    /**
     * Order matters: an "Egg Dosa" sits in category "South Indian Tiffin", so checking the broad
     * Veg keywords first would mark it Veg. Tokenise the haystack and look for explicit protein
     * words before falling through to the canonical 4-value enum (FR-1.2):
     * Vegan / NonVeg / Eggetarian / Veg.
     */
    private fun inferDiet(category: String, name: String): String {
        val tokens = "$category $name".lowercase().split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }.toSet()
        val haystack = "$category $name".lowercase()
        return when {
            "vegan" in tokens -> "Vegan"
            "non-veg" in haystack || "nonveg" in haystack -> "NonVeg"
            NONVEG_PROTEIN_WORDS.any { it in tokens } -> "NonVeg"
            EGG_WORDS.any { it in tokens } -> "Eggetarian"
            else -> "Veg"
        }
    }

    private val NONVEG_PROTEIN_WORDS = setOf(
        "chicken", "mutton", "lamb", "fish", "prawn", "prawns", "shrimp", "crab",
        "keema", "seafood", "meat", "goat",
    )

    private val EGG_WORDS = setOf("egg", "eggs", "anda", "ande", "muttai")

    /**
     * Parses fragments like `Folate 28 µg; Iron 0.8 mg; Vit C 14 mg` into a map keyed by [Micro].
     * Unknown tokens are skipped. Numbers may be integers or decimals; the unit is the next whitespace
     * token after the number.
     */
    private fun parseMicros(raw: String): Map<Micro, Float> {
        val out = mutableMapOf<Micro, Float>()
        raw.split(';').forEach { fragment ->
            val cleaned = fragment.trim()
            if (cleaned.isEmpty()) return@forEach
            val match = MICRO_PATTERN.find(cleaned) ?: return@forEach
            val (labelRaw, valueRaw) = match.destructured
            val value = valueRaw.toFloatOrNull() ?: return@forEach
            val micro = matchMicro(labelRaw.trim()) ?: return@forEach
            out[micro] = value
        }
        return out
    }

    private fun matchMicro(label: String): Micro? {
        val l = label.lowercase().replace(".", "").replace("-", "").trim()
        return when {
            l == "iron" || l == "fe" -> Micro.Iron
            l == "calcium" || l == "ca" -> Micro.Calcium
            l == "vit a" || l == "vitamin a" -> Micro.VitA
            l == "vit c" || l == "vitamin c" -> Micro.VitC
            l == "vit d" || l == "vitamin d" -> Micro.VitD
            l == "b12" || l == "vit b12" || l == "vitamin b12" -> Micro.VitB12
            l == "folate" || l == "folic acid" -> Micro.Folate
            l == "zinc" || l == "zn" -> Micro.Zinc
            l == "potassium" || l == "k" -> Micro.Potassium
            l == "sodium" || l == "na" -> Micro.Sodium
            else -> null
        }
    }

    private enum class Micro { Iron, Calcium, VitA, VitC, VitD, VitB12, Folate, Zinc, Potassium, Sodium }

    private fun splitCsvRow(line: String): List<String> = splitRfc4180Row(line)

    companion object {
        const val ASSET_PATH = "seed/restaurant_nutrition.csv"
        const val ID_OFFSET = 20000

        // Matches "<label> <number> <unit>" where label is letters/spaces, number is int or decimal,
        // unit is mg/µg/g. The unit is captured implicitly via the rest of the fragment but ignored —
        // each known label has a fixed unit in the underlying schema.
        private val MICRO_PATTERN = Regex(
            pattern = "^([A-Za-z][A-Za-z0-9\\s\\-.]*?)\\s+(\\d+(?:\\.\\d+)?)\\s*(?:mg|µg|ug|g)?\\s*$",
        )

        /**
         * Minimal RFC-4180 row splitter — needed because some dish names contain commas
         * (`"Tea (milk, no sugar)"`, `"Lassi (plain, no sugar)"`). A field is quoted when
         * the first non-whitespace char is `"`; inside a quoted field commas are literal
         * and `""` is the escape for a literal quote. Unquoted fields split on `,` as before.
         * The CSV uses no embedded newlines, so single-line handling is sufficient.
         */
        internal fun splitRfc4180Row(line: String): List<String> {
            val out = mutableListOf<String>()
            val cur = StringBuilder()
            var inQuotes = false
            var i = 0
            while (i < line.length) {
                val c = line[i]
                when {
                    inQuotes && c == '"' && i + 1 < line.length && line[i + 1] == '"' -> {
                        cur.append('"'); i += 2
                    }
                    c == '"' -> { inQuotes = !inQuotes; i++ }
                    c == ',' && !inQuotes -> { out += cur.toString(); cur.setLength(0); i++ }
                    else -> { cur.append(c); i++ }
                }
            }
            out += cur.toString()
            return out
        }
    }
}
