package com.masakapa.app.data.local

import com.masakapa.app.data.local.entity.PantryIngredientEntity
import com.masakapa.app.data.local.entity.RecipeEntity
import com.masakapa.app.data.model.CookingStep
import com.masakapa.app.data.model.RecipeIngredient
import com.masakapa.app.data.preferences.SessionManager
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Seeds initial recipes and pantry ingredients once on first launch so the app
 * immediately displays rich culinary content offline.
 */
object DatabaseSeeder {
    private val seedMutex = Mutex()

    suspend fun seedIfNeeded(database: MasakApaDatabase, sessionManager: SessionManager) {
        if (sessionManager.isSeeded()) return
        seedMutex.withLock {
            if (sessionManager.isSeeded()) return

            val recipeDao = database.recipeDao()
            val pantryDao = database.pantryDao()

            if (pantryDao.count() == 0) {
                pantryDao.insertAll(defaultPantryIngredients())
            }
            if (recipeDao.count() == 0) {
                recipeDao.insertAll(defaultRecipes())
            }
            sessionManager.markSeeded()
        }
    }

    private fun defaultPantryIngredients(): List<PantryIngredientEntity> = listOf(
        PantryIngredientEntity(
            name = "Udang Windu",
            quantity = "12 ons",
            category = "Protein",
            isOutOfStock = false,
            iconType = "shrimp"
        ),
        PantryIngredientEntity(
            name = "Kwetiau Beras",
            quantity = "8 ons",
            category = "Bahan Pokok",
            isOutOfStock = false,
            iconType = "noodles"
        ),
        PantryIngredientEntity(
            name = "Saus Tomat",
            quantity = "2 sdm",
            category = "Bumbu & Saus",
            isOutOfStock = false,
            iconType = "tomato_sauce"
        ),
        PantryIngredientEntity(
            name = "Paprika Merah",
            quantity = "2 bh",
            category = "Sayur & Rempah",
            isOutOfStock = false,
            iconType = "paprika"
        ),
        PantryIngredientEntity(
            name = "Daun Mint",
            quantity = "1 gelas",
            category = "Sayur & Rempah",
            isOutOfStock = false,
            iconType = "mint"
        ),
        PantryIngredientEntity(
            name = "Tepung Soba",
            quantity = "1,5 gelas",
            category = "Bahan Pokok",
            isOutOfStock = false,
            iconType = "soba"
        )
    )

    private fun defaultRecipes(): List<RecipeEntity> = listOf(
        RecipeEntity(
            title = "Mangkuk Ayam Teriyaki",
            description = "Nasi hangat dengan potongan ayam panggang karamel saus teriyaki, paprika renyah, dan daun mint segar.",
            category = "Menu Harian",
            cookingTimeMinutes = 20,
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
            isUserCreated = false
        ),
        RecipeEntity(
            title = "Rigatoni Tomat",
            description = "Pasta rigatoni al dente berbalut saus tomat krim yang kaya rasa dengan paprika panggang dan rempah segar.",
            category = "Makan Malam",
            cookingTimeMinutes = 20,
            servings = 2,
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
            isUserCreated = false
        ),
        RecipeEntity(
            title = "Salmon Rempah",
            description = "Fillet salmon panggang berkulit renyah dengan baluran tepung soba ringan, paprika panggang, dan daun mint segar.",
            category = "Menu Harian",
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
            isUserCreated = false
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
                        instruction = "Panaskan minyak di wajan besar dengan api besar. Tumis udang windu hingga merah muda, lalu masukkan kwetiau dan saus tomat sambil terus diaduk.",
                        durationSeconds = 300,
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
                        title = "Tabur Soba, Mint & Jeruk Nipis",
                        instruction = "Angkat dari kompor, beri taburan tepung soba sangrai, daun mint segar, dan perasan jeruk nipis sebelum disajikan hangat.",
                        durationSeconds = 90,
                        stepIngredients = listOf("Daun Mint · 1 gelas", "Tepung Soba · 0,5 gelas", "Jeruk Nipis · 1 bh")
                    )
                )
            ),
            isSaved = true,
            isUserCreated = false
        )
    )
}
