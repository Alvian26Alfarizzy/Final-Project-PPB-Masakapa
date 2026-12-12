package com.masakapa.app.data.local

import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.preferences.SessionManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Seeds initial recipes and pantry ingredients once on first launch (or schema v2 reset)
 * so the app immediately displays rich culinary content matching the Stitch design.
 */
object DatabaseSeeder {
    private const val CURRENT_SEED_VERSION = 4
    private val seedMutex = Mutex()

    val DEFAULT_SAVED_RECIPE_CLOUD_IDS: List<String> = listOf(
        "seed_rigatoni_tomat",
        "seed_salmon_rempah",
        "seed_pad_thai_udang"
    )

    suspend fun seedIfNeeded(database: MasakApaDatabase, sessionManager: SessionManager) {
        if (sessionManager.getSeedVersion() >= CURRENT_SEED_VERSION) return
        seedMutex.withLock {
            if (sessionManager.getSeedVersion() >= CURRENT_SEED_VERSION) return

            val recipeDao = database.recipeDao()
            val pantryDao = database.pantryDao()

            if (pantryDao.count() == 0) {
                pantryDao.insertAll(defaultPantryIngredients())
            }
            if (recipeDao.count() == 0) {
                recipeDao.insertAll(defaultRecipes())
            } else {
                val seedByTitle = defaultRecipes().associateBy { it.title.lowercase() }
                recipeDao.getAllSync().forEach { existing ->
                    if (existing.authorId == 0 && existing.cloudId.isBlank()) {
                        val matchedSeed = seedByTitle[existing.title.lowercase()]
                        if (matchedSeed != null) {
                            recipeDao.update(
                                existing.copy(
                                    cloudId = matchedSeed.cloudId,
                                    youtubeUrl = existing.youtubeUrl.ifBlank { matchedSeed.youtubeUrl }
                                )
                            )
                        }
                    }
                }
            }
            sessionManager.markSeedVersion(CURRENT_SEED_VERSION)
        }
    }

    fun defaultPantryIngredients(): List<PantryIngredientEntity> = listOf(
        PantryIngredientEntity(
            name = "Udang Windu",
            quantity = "12 ons",
            category = "Protein",
            isOutOfStock = false,
            iconType = "shrimp",
            cloudId = "seed_pantry_udang"
        ),
        PantryIngredientEntity(
            name = "Kwetiau Beras",
            quantity = "8 ons",
            category = "Bahan Pokok",
            isOutOfStock = false,
            iconType = "noodles",
            cloudId = "seed_pantry_kwetiau"
        ),
        PantryIngredientEntity(
            name = "Saus Tomat",
            quantity = "2 sdm",
            category = "Bumbu & Saus",
            isOutOfStock = false,
            iconType = "tomato_sauce",
            cloudId = "seed_pantry_saus_tomat"
        ),
        PantryIngredientEntity(
            name = "Paprika Merah",
            quantity = "2 bh",
            category = "Sayur & Rempah",
            isOutOfStock = false,
            iconType = "paprika",
            cloudId = "seed_pantry_paprika"
        ),
        PantryIngredientEntity(
            name = "Daun Mint",
            quantity = "1 gelas",
            category = "Sayur & Rempah",
            isOutOfStock = false,
            iconType = "mint",
            cloudId = "seed_pantry_mint"
        ),
        PantryIngredientEntity(
            name = "Tepung Soba",
            quantity = "1,5 gelas",
            category = "Bahan Pokok",
            isOutOfStock = false,
            iconType = "soba",
            cloudId = "seed_pantry_soba"
        )
    )

    fun defaultRecipes(): List<RecipeEntity> = listOf(
        RecipeEntity(
            title = "Mangkuk Mint Segar",
            description = "Mangkuk nasi hangat dengan sayuran segar, daun mint, paprika renyah, dan taburan tepung soba sangrai.",
            category = "Cepat & Sehat",
            cookingTimeMinutes = 18,
            servings = 2,
            rating = 4.6f,
            imageUrl = "local:ayam_teriyaki",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Daun Mint", "1", "gelas", "Tersedia", "mint"),
                    RecipeIngredient("Paprika Merah", "2", "bh", "Iris tipis", "paprika"),
                    RecipeIngredient("Tepung Soba", "0,5", "gelas", "Taburan renyah", "soba"),
                    RecipeIngredient("Saus Tomat", "2", "sdm", "Saus segar", "tomato_sauce")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Siapkan Sayuran & Daun Mint",
                        instruction = "Cuci bersih daun mint dan iris tipis paprika merah untuk menjaga kesegaran dan kerenyahannya.",
                        durationSeconds = 180,
                        stepIngredients = listOf("Daun Mint · 1 gelas", "Paprika Merah · 2 bh")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Sangrai Tepung Soba",
                        instruction = "Sangrai tepung soba dengan api kecil selama 2 menit hingga harum untuk taburan gurih.",
                        durationSeconds = 120,
                        stepIngredients = listOf("Tepung Soba · 0,5 gelas")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Tata Mangkuk & Sajikan",
                        instruction = "Tata sayuran di mangkuk hangat, beri saus tomat tipis dan taburan soba.",
                        durationSeconds = 90,
                        stepIngredients = listOf("Saus Tomat · 2 sdm")
                    )
                )
            ),
            isSaved = false,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Bima",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Vegetarian", "Sayuran", "Bebas Gluten", "Mudah")),
            cookedCount = 53,
            cloudId = "seed_mint_bowl"
        ),
        RecipeEntity(
            title = "Kwetiau Wajan",
            description = "Tumisan cepat kwetiau beras dengan udang windu, saus tomat gurih, dan paprika merah renyah.",
            category = "Menu Harian",
            cookingTimeMinutes = 15,
            servings = 2,
            rating = 4.7f,
            imageUrl = "local:pad_thai",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Kwetiau Beras", "225", "g", "Tiriskan", "noodles"),
                    RecipeIngredient("Udang Windu", "250", "g", "Kupas bersih", "shrimp"),
                    RecipeIngredient("Saus Tomat", "2", "sdm", "Bumbu tumis", "tomato_sauce"),
                    RecipeIngredient("Paprika Merah", "1", "bh", "Iris memanjang", "paprika"),
                    RecipeIngredient("Bawang Putih", "3", "siung", "Cincang halus", "default")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Tumis Bawang & Udang",
                        instruction = "Panaskan wajan dengan api besar, tumis bawang putih dan udang windu selama 3 menit.",
                        durationSeconds = 180,
                        stepIngredients = listOf("Udang Windu · 250 g", "Bawang Putih · 3 siung")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Aduk Kwetiau & Saus",
                        instruction = "Masukkan kwetiau beras, saus tomat, dan irisan paprika merah lalu aduk cepat hingga merata.",
                        durationSeconds = 180,
                        stepIngredients = listOf("Kwetiau Beras · 225 g", "Saus Tomat · 2 sdm", "Paprika Merah · 1 bh")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Sajikan Panas",
                        instruction = "Angkat kwetiau dari wajan dan sajikan selagi panas.",
                        durationSeconds = 60,
                        stepIngredients = listOf("Kwetiau Beras · 225 g")
                    )
                )
            ),
            isSaved = false,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Rina",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Daging", "Mudah")),
            cookedCount = 112,
            cloudId = "seed_kwetiau_wajan"
        ),
        RecipeEntity(
            title = "Rigatoni Tomat",
            description = "Pasta rigatoni al dente berbalut saus tomat krim yang kaya rasa dengan paprika panggang dan rempah segar.",
            category = "Makan Malam",
            cookingTimeMinutes = 20,
            servings = 3,
            rating = 4.7f,
            imageUrl = "local:rigatoni",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Saus Tomat", "6", "sdm", "Saus utama", "tomato_sauce"),
                    RecipeIngredient("Paprika Merah", "1", "bh", "Potong dadu kecil", "paprika"),
                    RecipeIngredient("Daun Mint", "0,5", "gelas", "Pelengkap segar", "mint"),
                    RecipeIngredient("Tepung Soba", "2", "sdm", "Pengental saus ringan", "soba"),
                    RecipeIngredient("Pasta Rigatoni", "250", "g", "Rebus al dente", "noodles")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Rebus Pasta Rigatoni",
                        instruction = "Didihkan air bergaram, lalu rebus rigatoni hingga al dente selama 9 menit. Sisihkan setengah cangkir air rebusan pasta.",
                        durationSeconds = 540,
                        stepIngredients = listOf("Pasta Rigatoni · 250 g")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Masak Saus Tomat & Paprika",
                        instruction = "Tumis irisan paprika merah hingga lembut, tuangkan saus tomat, tepung soba larut, dan sedikit air rebusan pasta hingga mengental.",
                        durationSeconds = 240,
                        stepIngredients = listOf("Saus Tomat · 6 sdm", "Paprika Merah · 1 bh", "Tepung Soba · 2 sdm")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Aduk & Sajikan dengan Rempah",
                        instruction = "Masukkan rigatoni ke dalam saus, aduk rata selama 1 menit, lalu sajikan hangat dengan daun mint segar.",
                        durationSeconds = 60,
                        stepIngredients = listOf("Daun Mint · 0,5 gelas")
                    )
                )
            ),
            isSaved = true,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Marco",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Vegetarian", "Sayuran", "Sulit")),
            cookedCount = 64,
            cloudId = "seed_rigatoni_tomat"
        ),
        RecipeEntity(
            title = "Salmon Rempah",
            description = "Fillet salmon panggang berkulit renyah dengan baluran tepung soba ringan, paprika panggang, dan daun mint segar.",
            category = "Cepat & Sehat",
            cookingTimeMinutes = 25,
            servings = 2,
            rating = 4.9f,
            imageUrl = "local:salmon",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Tepung Soba", "2", "sdm", "Baluran tipis kulit", "soba"),
                    RecipeIngredient("Paprika Merah", "1", "bh", "Panggang bersama", "paprika"),
                    RecipeIngredient("Daun Mint", "0,5", "gelas", "Cincang halus", "mint"),
                    RecipeIngredient("Saus Tomat", "1", "sdm", "Saus pendamping", "tomato_sauce"),
                    RecipeIngredient("Fillet Salmon", "2", "potong", "Keringkan kulitnya", "default"),
                    RecipeIngredient("Lemon Segar", "1", "bh", "Perasan akhir", "default")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Bumbui Fillet Salmon",
                        instruction = "Keringkan fillet salmon dengan tisu dapur, lalu baluri tipis sisi kulit dengan tepung soba, garam, dan lada.",
                        durationSeconds = 180,
                        stepIngredients = listOf("Fillet Salmon · 2 potong", "Tepung Soba · 2 sdm")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Panggang Sisi Kulit hingga Renyah",
                        instruction = "Panaskan wajan dengan sedikit minyak zaitun. Letakkan salmon dengan sisi kulit menghadap bawah selama 4 menit tanpa digeser.",
                        durationSeconds = 240,
                        stepIngredients = listOf("Fillet Salmon · 2 potong")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Tambahkan Paprika & Daun Mint",
                        instruction = "Balik salmon, masukkan irisan paprika merah, siram saus tomat tipis, lalu taburi daun mint dan perasan lemon.",
                        durationSeconds = 180,
                        stepIngredients = listOf("Paprika Merah · 1 bh", "Daun Mint · 0,5 gelas", "Saus Tomat · 1 sdm", "Lemon Segar · 1 bh")
                    )
                )
            ),
            isSaved = true,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Nadia",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Bebas Gluten", "Mudah")),
            cookedCount = 96,
            cloudId = "seed_salmon_rempah"
        ),
        RecipeEntity(
            title = "Mangkuk Ayam Teriyaki",
            description = "Nasi hangat dengan potongan ayam panggang karamel saus teriyaki, paprika renyah, dan daun mint segar.",
            category = "Menu Harian",
            cookingTimeMinutes = 30,
            servings = 2,
            rating = 4.6f,
            imageUrl = "local:ayam_teriyaki",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Paprika Merah", "2", "bh", "Iris tipis", "paprika"),
                    RecipeIngredient("Daun Mint", "1", "gelas", "Segar untuk taburan", "mint"),
                    RecipeIngredient("Saus Tomat", "2", "sdm", "Dasar glasir gurih", "tomato_sauce"),
                    RecipeIngredient("Tepung Soba", "0,5", "gelas", "Taburan renyah", "soba"),
                    RecipeIngredient("Fillet Ayam", "300", "g", "Potong dadu", "default"),
                    RecipeIngredient("Saus Teriyaki", "3", "sdm", "Marinasi & glasir", "tomato_sauce")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Tumis Ayam hingga Karamel",
                        instruction = "Panaskan wajan dengan api sedang-besar, tumis potongan fillet ayam bersama saus teriyaki dan saus tomat hingga kecokelatan dan mengilap.",
                        durationSeconds = 300,
                        stepIngredients = listOf("Fillet Ayam · 300 g", "Saus Teriyaki · 3 sdm", "Saus Tomat · 2 sdm")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Masukkan Paprika & Sangrai Soba",
                        instruction = "Tambahkan irisan paprika merah, aduk cepat selama 2 menit agar tetap renyah, lalu taburkan sedikit tepung soba sangrai.",
                        durationSeconds = 120,
                        stepIngredients = listOf("Paprika Merah · 2 bh", "Tepung Soba · 0,5 gelas")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Tata di Mangkuk Hangat",
                        instruction = "Sajikan ayam dan paprika di atas nasi hangat lalu lengkapi dengan daun mint segar.",
                        durationSeconds = 60,
                        stepIngredients = listOf("Daun Mint · 1 gelas")
                    )
                )
            ),
            isSaved = false,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Bima",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Daging", "Sayuran", "Mudah")),
            cookedCount = 84,
            cloudId = "seed_ayam_teriyaki"
        ),
        RecipeEntity(
            title = "Pad Thai Udang",
            description = "Kwetiau beras tumis dengan udang windu panggang, saus asam jawa-tomat, paprika renyah, dan daun mint segar.",
            category = "Makan Malam",
            cookingTimeMinutes = 35,
            servings = 4,
            rating = 4.8f,
            imageUrl = "local:pad_thai",
            ingredientsJson = RecipeJsonConverter.toIngredientsJson(
                listOf(
                    RecipeIngredient("Kwetiau Beras", "225", "g", "Rendam air hangat", "noodles"),
                    RecipeIngredient("Udang Windu", "340", "g", "Kupas & bersihkan", "shrimp"),
                    RecipeIngredient("Saus Tomat", "2", "sdm", "Dasar asam jawa", "tomato_sauce"),
                    RecipeIngredient("Paprika Merah", "2", "bh", "Iris tipis memanjang", "paprika"),
                    RecipeIngredient("Daun Mint", "1", "gelas", "Pelengkap aroma segar", "mint"),
                    RecipeIngredient("Tepung Soba", "0,5", "gelas", "Sangrai untuk taburan", "soba"),
                    RecipeIngredient("Telur Ayam", "2", "btr", "Orak-arik di wajan", "default"),
                    RecipeIngredient("Jeruk Nipis", "1", "bh", "Peras saat penyajian", "default")
                )
            ),
            stepsJson = RecipeJsonConverter.toStepsJson(
                listOf(
                    CookingStep(
                        stepNumber = 1,
                        title = "Rendam Kwetiau Beras",
                        instruction = "Rendam kwetiau beras dalam air hangat selama 10 menit hingga lentur namun tetap kenyal di bagian tengah, lalu tiriskan.",
                        durationSeconds = 600,
                        stepIngredients = listOf("Kwetiau Beras · 225 g")
                    ),
                    CookingStep(
                        stepNumber = 2,
                        title = "Tumis Udang & Aduk Kwetiau",
                        instruction = "Panaskan minyak wijen di wajan besar dengan api besar. Tumis udang windu selama 90 detik per sisi hingga merah muda, lalu masukkan kwetiau dan saus tomat-asam jawa sambil terus diaduk hingga mengilap.",
                        durationSeconds = 270,
                        stepIngredients = listOf("Udang Windu · 340 g", "Kwetiau Beras · 225 g", "Saus Tomat · 2 sdm")
                    ),
                    CookingStep(
                        stepNumber = 3,
                        title = "Masukkan Paprika & Telur",
                        instruction = "Sisihkan mi ke satu sisi wajan, orak-arik dua butir telur di ruang kosong, lalu campurkan irisan tipis paprika merah agar tetap renyah.",
                        durationSeconds = 120,
                        stepIngredients = listOf("Paprika Merah · 2 bh", "Telur Ayam · 2 btr")
                    ),
                    CookingStep(
                        stepNumber = 4,
                        title = "Tambahkan Daun Mint & Jeruk Nipis",
                        instruction = "Angkat segera dari kompor. Taburkan daun mint segar, daun bawang, dan perasan jeruk nipis sebelum disajikan.",
                        durationSeconds = 60,
                        stepIngredients = listOf("Daun Mint · 1 gelas", "Jeruk Nipis · 1 bh")
                    ),
                    CookingStep(
                        stepNumber = 5,
                        title = "Sangrai Remah Soba",
                        instruction = "Sangrai tepung soba di wajan kering selama 90 detik hingga harum dan keemasan untuk taburan renyah.",
                        durationSeconds = 90,
                        stepIngredients = listOf("Tepung Soba · 0,5 gelas")
                    ),
                    CookingStep(
                        stepNumber = 6,
                        title = "Sajikan Hangat",
                        instruction = "Bagi ke dalam mangkuk keramik hangat, taburi remah soba sangrai dan irisan jeruk nipis, lalu sajikan segera.",
                        durationSeconds = 60,
                        stepIngredients = listOf("Daun Mint · 1 gelas", "Jeruk Nipis · 1 bh")
                    )
                )
            ),
            isSaved = true,
            isUserCreated = false,
            authorId = 0,
            authorName = "Chef Rina",
            tagsJson = RecipeJsonConverter.toTagsJson(listOf("Bebas Gluten", "Mudah")),
            cookedCount = 128,
            youtubeUrl = "https://www.youtube.com/watch?v=b7YnoRFuZ9o",
            cloudId = "seed_pad_thai_udang"
        )
    )
}
