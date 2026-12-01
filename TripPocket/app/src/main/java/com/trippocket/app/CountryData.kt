package com.trippocket.app

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "countries")
data class CountryEntity(
    @PrimaryKey val code: String,
    val name: String,
    val photoName: String
)

@Dao
interface CountryDao {
    @Query("SELECT * FROM countries ORDER BY name COLLATE NOCASE")
    suspend fun listCountries(): List<CountryEntity>
}

internal fun seedCountries(db: SupportSQLiteDatabase) {
    db.execSQL(
        """
        INSERT OR IGNORE INTO `countries` (`code`, `name`, `photoName`)
        VALUES
            ('DZ', 'Algérie', 'country_algerie'),
            ('ES', 'Espagne', 'country_espagne'),
            ('FR', 'France', 'country_france'),
            ('IT', 'Italie', 'country_italie'),
            ('JP', 'Japon', 'country_japon'),
            ('NL', 'Pays-Bas', 'country_pays_bas')
        """.trimIndent()
    )
}