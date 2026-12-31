package com.er.forever.core.di

import android.content.Context
import androidx.room.Room
import com.er.forever.BuildConfig
import com.er.forever.core.database.ErDatabase
import com.er.forever.core.database.dao.BucketDao
import com.er.forever.core.database.dao.CoupleDao
import com.er.forever.core.database.dao.DiaryDao
import com.er.forever.core.database.dao.HomeDao
import com.er.forever.core.database.dao.HouseDao
import com.er.forever.core.database.dao.PinDao
import com.er.forever.core.network.AuthInterceptor
import com.er.forever.core.network.PocketBaseApi
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: AuthInterceptor): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)

        if (BuildConfig.DEBUG) {
            val logger = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            }
            builder.addInterceptor(logger)
        }

        return builder.build()
    }

    @Provides
    @Singleton
    @Named("plain")
    fun providePlainOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.DEFAULT_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides
    @Singleton
    fun providePocketBaseApi(retrofit: Retrofit): PocketBaseApi {
        return retrofit.create(PocketBaseApi::class.java)
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ErDatabase {
        return Room.databaseBuilder(
            context,
            ErDatabase::class.java,
            "er_cache.db"
        )
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

    @Provides
    @Singleton
    fun provideCoupleDao(database: ErDatabase): CoupleDao = database.coupleDao()

    @Provides
    @Singleton
    fun provideHomeDao(database: ErDatabase): HomeDao = database.homeDao()

    @Provides
    @Singleton
    fun provideDiaryDao(database: ErDatabase): DiaryDao = database.diaryDao()

    @Provides
    @Singleton
    fun provideHouseDao(database: ErDatabase): HouseDao = database.houseDao()

    @Provides
    @Singleton
    fun providePinDao(database: ErDatabase): PinDao = database.pinDao()

    @Provides
    @Singleton
    fun provideBucketDao(database: ErDatabase): BucketDao = database.bucketDao()
}
