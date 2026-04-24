package com.example.myapplication

import com.google.gson.annotations.SerializedName

data class CocktailResponse(
    @SerializedName("drinks")
    val data: List<Cocktail>?
)

data class Cocktail(
    @SerializedName("idDrink") val id: String,
    @SerializedName("strDrink") val name: String,
    @SerializedName("strInstructions") val instructions: String,
    @SerializedName("strDrinkThumb") val imageUrl: String?,
    val strIngredient1: String?, val strIngredient2: String?,
    val strIngredient3: String?, val strIngredient4: String?,
    val strIngredient5: String?, val strIngredient6: String?,
    val strIngredient7: String?, val strIngredient8: String?,
    val strIngredient9: String?, val strIngredient10: String?,
    val strIngredient11: String?, val strIngredient12: String?,
    val strIngredient13: String?, val strIngredient14: String?,
    val strIngredient15: String?
) : java.io.Serializable {

    fun getIngredientsList(): List<String> {
        return listOfNotNull(
            strIngredient1, strIngredient2, strIngredient3, strIngredient4,
            strIngredient5, strIngredient6, strIngredient7, strIngredient8,
            strIngredient9, strIngredient10, strIngredient11, strIngredient12,
            strIngredient13, strIngredient14, strIngredient15
        ).filter { it.isNotBlank() }
    }
}