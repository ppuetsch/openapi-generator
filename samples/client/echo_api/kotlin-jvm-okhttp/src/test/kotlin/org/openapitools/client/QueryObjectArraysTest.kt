package org.openapitools.client

import io.kotlintest.shouldBe
import io.kotlintest.specs.ShouldSpec
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.openapitools.client.apis.QueryApi
import org.openapitools.client.models.ApiPet
import org.openapitools.client.models.ApiTestQueryStyleFormExplodeTrueArrayStringQueryObjectParameter

class QueryObjectArraysTest : ShouldSpec({
    should("repeat the name for every item of an array in a form style object") {
        val server = FakeServer()
        val query = ApiTestQueryStyleFormExplodeTrueArrayStringQueryObjectParameter(propertyValues = listOf("a", "b"))

        QueryApi(client = server.client).testQueryStyleFormExplodeTrueArrayString(query)

        server.request.url.queryParameterValues("values") shouldBe listOf("a", "b")
    }

    should("repeat the name for every item of an array in a deepObject") {
        val server = FakeServer()

        QueryApi(client = server.client).testQueryStyleDeepObjectExplodeTrueObject(ApiPet(name = "rex", photoUrls = listOf("a", "b")))

        server.request.url.queryParameterValues("query_object[photoUrls]") shouldBe listOf("a", "b")
    }

    should("omit an empty array") {
        val server = FakeServer()

        QueryApi(client = server.client).testQueryStyleFormExplodeTrueObject(ApiPet(name = "rex", photoUrls = emptyList()))

        server.request.url.queryParameterNames shouldBe setOf("name")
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
