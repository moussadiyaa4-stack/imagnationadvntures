package com.example

import com.example.data.model.ChapterAccess
import com.example.data.model.NovelStatus
import com.example.data.supabase.SupabaseClientProvider
import com.example.data.supabase.SupabaseNovelRepository
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SupabaseRepositoryIntegrationTest {

    private var server: HttpServer? = null

    @After
    fun tearDown() {
        SupabaseClientProvider.clearTestOverride()
        server?.stop(0)
        server = null
    }

    @Test
    fun `rejects dashboard URL and secret keys in config validation`() {
        SupabaseClientProvider.installTestOverride(
            url = "https://supabase.com/dashboard/project/xyz",
            key = "sb_publishable_123"
        )
        val dashValidation = SupabaseClientProvider.validateConfiguration()
        assertFalse(dashValidation.isValid)
        assertTrue(dashValidation.errorSummary!!.contains("Dashboard"))

        SupabaseClientProvider.installTestOverride(
            url = "https://xyz.supabase.co/",
            key = "sb_secret_dangerous"
        )
        val secretValidation = SupabaseClientProvider.validateConfiguration()
        assertFalse(secretValidation.isValid)
        assertTrue(secretValidation.errorSummary!!.contains("service_role"))
    }

    @Test
    fun `empty Supabase novels table returns empty list without mock fallback`() = runTest {
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/rest/v1/novels") { ex ->
                val body = "[]".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = srv

        SupabaseClientProvider.installTestOverride(
            url = "http://127.0.0.1:${srv.address.port}/rest/v1/",
            key = "sb_publishable_test_key"
        )

        val repo = SupabaseNovelRepository()
        assertTrue(repo.isConfigured())
        assertEquals("http://127.0.0.1:${srv.address.port}", SupabaseClientProvider.supabaseUrl)

        val diag = repo.testConnection()
        assertTrue(diag.success)

        val novels = repo.fetchPublishedNovels()
        assertTrue(novels.isEmpty())
    }

    @Test
    fun `null optional columns in novels and chapters decode cleanly over real HTTP`() = runTest {
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/rest/v1/novels") { ex ->
                val body = """
                    [
                      {
                        "id": "n-1",
                        "title": "Real Novel",
                        "title_ar": null,
                        "description": null,
                        "author": null,
                        "genre": null,
                        "novel_status": null,
                        "publication_status": "PUBLISHED",
                        "is_featured": null,
                        "is_recommended": null,
                        "rating": null,
                        "unknown_extra_col": "ignored"
                      }
                    ]
                """.trimIndent().toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/rest/v1/chapters") { ex ->
                val body = """
                    [
                      {
                        "id": "c-1",
                        "novel_id": "n-1",
                        "chapter_title": null,
                        "chapter_number": 1,
                        "pdf_storage_path": "n-1/ch1.pdf",
                        "access_type": "FREE",
                        "diamond_price": null,
                        "page_count": null,
                        "publication_status": "PUBLISHED"
                      }
                    ]
                """.trimIndent().toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = srv

        SupabaseClientProvider.installTestOverride(
            url = "http://127.0.0.1:${srv.address.port}",
            key = "sb_publishable_test_key"
        )

        val repo = SupabaseNovelRepository()
        val novels = repo.fetchPublishedNovels()
        assertEquals(1, novels.size)
        assertEquals("Real Novel", novels[0].title.en)
        assertEquals(NovelStatus.ONGOING, novels[0].status)
        assertEquals(1, novels[0].chapters.size)
        assertEquals(ChapterAccess.FREE, novels[0].chapters[0].access)
        assertEquals(1, novels[0].chapters[0].pageCount)
    }

    @Test
    fun `missing tables or 401 errors produce clear diagnostic details`() = runTest {
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/rest/v1/novels") { ex ->
                val body = """{"code":"PGRST205","message":"Could not find the table 'public.novels' in the schema cache"}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(404, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = srv

        SupabaseClientProvider.installTestOverride(
            url = "http://127.0.0.1:${srv.address.port}",
            key = "sb_publishable_test_key"
        )

        val repo = SupabaseNovelRepository()
        val diag = repo.testConnection()
        assertFalse(diag.success)
        assertTrue(diag.summary.contains("Not Initialized", ignoreCase = true) || diag.detail.contains("PGRST205"))
    }

    @Test
    fun `missing novels table throws PGRST205 while sibling fetches do not crash`() = runTest {
        val srv = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
            createContext("/rest/v1/novels") { ex ->
                val body = """{"code":"PGRST205","message":"Could not find the table 'public.novels' in the schema cache"}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(404, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/rest/v1/shop_products") { ex ->
                val body = """{"code":"PGRST205","message":"Could not find the table 'public.shop_products' in the schema cache"}""".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(404, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/rest/v1/diamond_packages") { ex ->
                val body = "[]".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            createContext("/rest/v1/app_settings") { ex ->
                val body = "[]".toByteArray()
                ex.responseHeaders.add("Content-Type", "application/json")
                ex.sendResponseHeaders(200, body.size.toLong())
                ex.responseBody.use { it.write(body) }
            }
            start()
        }
        server = srv

        SupabaseClientProvider.installTestOverride(
            url = "http://127.0.0.1:${srv.address.port}",
            key = "sb_publishable_test_key"
        )

        val repo = SupabaseNovelRepository()
        val err = runCatching { repo.fetchPublishedNovels() }.exceptionOrNull()
        assertTrue(err != null)
        val diag = SupabaseClientProvider.diagnoseError(err!!)
        assertEquals("Database Tables Not Initialized", diag.title)
        assertTrue(diag.message.contains("NOTIFY pgrst"))

        assertTrue(repo.fetchShopProducts().isEmpty())
        assertTrue(repo.fetchDiamondPackages().isEmpty())
        assertTrue(repo.fetchAppFeatureFlags().shopEnabled)
    }
}
