package com.example.multiweather.logic.dao

import android.content.Context
import androidx.core.content.edit
import com.example.multiweather.MultiWeatherApplication
import com.example.multiweather.logic.model.Place
import com.example.multiweather.logic.network.MultiWeatherNetwork
import com.google.gson.Gson

object PlaceDao {
    fun savePlace(place: Place) {
        sharedPreferences().edit(){
            putString("place", Gson().toJson(place))
        }
    }

    fun getSavedPlace(): Place {
        val placeJson = sharedPreferences().getString("place", "")
        return Gson().fromJson(placeJson, Place::class.java)
    }

    fun isPlaceSaved(): Boolean {
        return sharedPreferences().contains("place")
    }

    private fun sharedPreferences() = MultiWeatherApplication.context.getSharedPreferences("multi_weather",
        Context.MODE_PRIVATE)

}