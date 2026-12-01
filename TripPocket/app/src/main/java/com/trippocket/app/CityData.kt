package com.trippocket.app

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(
    tableName = "cities",
    foreignKeys = [
        ForeignKey(
            entity = CountryEntity::class,
            parentColumns = ["code"],
            childColumns = ["countryCode"]
        )
    ],
    indices = [Index(value = ["countryCode"])]
)
data class CityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val countryCode: String,
    val photoName: String
)

data class DestinationSuggestion(
    val cityId: String,
    val cityName: String,
    val countryName: String,
    val photoName: String
)

@Dao
interface CityDao {
    @Query(
        """
        SELECT cities.id AS cityId,
               cities.name AS cityName,
               countries.name AS countryName,
               cities.photoName AS photoName
        FROM cities
        INNER JOIN countries ON countries.code = cities.countryCode
        ORDER BY cities.name COLLATE NOCASE
        """
    )
    suspend fun listDestinations(): List<DestinationSuggestion>
}

internal fun seedCities(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        INSERT OR IGNORE INTO `cities` (`id`, `name`, `countryCode`, `photoName`)
        VALUES
            ('dz-alger', 'Alger', 'DZ', 'city_alger'),
            ('dz-oran', 'Oran', 'DZ', 'city_oran'),
            ('es-barcelona', 'Barcelone', 'ES', 'city_barcelone'),
            ('fr-paris', 'Paris', 'FR', 'city_paris'),
            ('fr-lyon', 'Lyon', 'FR', 'city_lyon'),
            ('it-rome', 'Rome', 'IT', 'city_rome'),
            ('jp-tokyo', 'Tokyo', 'JP', 'city_tokyo'),
            ('nl-amsterdam', 'Amsterdam', 'NL', 'city_amsterdam')
        """.trimIndent()
    )
}