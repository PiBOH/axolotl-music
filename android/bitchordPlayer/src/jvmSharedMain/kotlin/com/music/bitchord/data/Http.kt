package com.music.bitchord.data

import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/**
 * One shared OkHttp transport for BitChord's stream backend.
 *
 * Ported from BitChord v1.10.1 Hotfix (desktop app) without the WebDAV
 * interceptor: the Android app has no BitChord WebDAV source, so `client` and
 * `transportClient` are the same shared pool.
 */
object Http {

    private val baseClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .dispatcher(Dispatcher().apply { maxRequestsPerHost = 16 })
        .connectionPool(ConnectionPool(16, 5, TimeUnit.MINUTES))
        .build()

    val transportClient: OkHttpClient = baseClient

    val client: OkHttpClient = baseClient
}
