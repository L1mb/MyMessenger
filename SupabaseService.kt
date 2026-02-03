package com.yourcompany.mymessenger.data.network.service

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.gotrue.GoTrue
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.ktor.client.HttpClient
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseService @Inject constructor(
    private val json: Json,
    private val httpClient: HttpClient
) {
    private val supabaseUrl = "https://dgihftwlgdsdbctrgjlw.supabase.co"
    private val supabaseKey = "sb_publishable_b67qyXttJ-1X_CulmTCHOA_YKrQQHx9"

    val client: SupabaseClient by lazy {
        createSupabaseClient(
            supabaseUrl = supabaseUrl,
            supabaseKey = supabaseKey
        ) {
            defaultSerializer = json
            httpClient = httpClient

            install(GoTrue)
            install(Postgrest)
            install(Realtime)
        }
    }
}