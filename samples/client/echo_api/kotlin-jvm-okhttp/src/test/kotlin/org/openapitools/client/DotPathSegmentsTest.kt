package org.openapitools.client

import io.kotlintest.shouldBe
import io.kotlintest.shouldThrow
import io.kotlintest.specs.ShouldSpec
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.openapitools.client.apis.PathApi
import org.openapitools.client.models.ApiStringEnumRef

class DotPathSegmentsTest : ShouldSpec({
    fun requestWith(pathString: String): FakeServer {
        val server = FakeServer()
        PathApi(client = server.client).testsPathStringPathStringIntegerPathIntegerEnumNonrefStringPathEnumRefStringPath(
            pathString,
            1,
            PathApi.EnumNonrefStringPathTestsPathStringPathStringIntegerPathIntegerEnumNonrefStringPathEnumRefStringPath.success,
            ApiStringEnumRef.success
        )
        return server
    }

    listOf("", ".", "..").forEach { value ->
        should("reject the path parameter \"$value\"") {
            shouldThrow<IllegalStateException> { requestWith(value) }
        }
    }

    should("still encode path parameters") {
        requestWith("a/b c...").request.url.encodedPath.startsWith("/path/string/a%2Fb%20c.../integer/1/") shouldBe true
    }
})

/** Answers every request itself and remembers it, so that these tests need no server. */
private class FakeServer(
    private val code: Int = 200,
    private val contentType: String? = "text/plain",
    private val body: String = "",
    private val contentDisposition: String? = null
) : Interceptor {
    lateinit var request: Request
    val client: OkHttpClient = OkHttpClient.Builder().addInterceptor(this).build()

    override fun intercept(chain: Interceptor.Chain): Response {
        request = chain.request()
        return Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("message")
            .apply { contentType?.let { header("Content-Type", it) } }
            .apply { contentDisposition?.let { header("Content-Disposition", it) } }
            .body(body.toResponseBody(contentType?.toMediaTypeOrNull()))
            .build()
    }

    fun requestBody(): String = Buffer().also { request.body?.writeTo(it) }.readUtf8()
}
