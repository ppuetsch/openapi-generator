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
import org.openapitools.client.infrastructure.ApiClient
import org.openapitools.client.infrastructure.PartConfig
import org.openapitools.client.infrastructure.RequestConfig
import org.openapitools.client.infrastructure.RequestMethod

class FormArraysTest : ShouldSpec({
    should("repeat the name for every item of an array in a url-encoded form") {
        val server = FakeServer()

        FormClient(server.client).send(mapOf("tags" to PartConfig(body = listOf("a", "b & c")), "name" to PartConfig(body = "rex")))

        server.requestBody() shouldBe "tags=a&tags=b+%26+c&name=rex"
    }

    should("join nested collections without brackets") {
        FormClient(OkHttpClient()).text(listOf(listOf(1, 2), 3)) shouldBe "1,2,3"
        FormClient(OkHttpClient()).text(arrayOf("a", "b")) shouldBe "a,b"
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

private class FormClient(client: OkHttpClient) : ApiClient("http://localhost", client) {
    fun send(fields: Map<String, PartConfig<*>>) = request<Map<String, PartConfig<*>>, Unit>(
        RequestConfig(
            method = RequestMethod.POST,
            path = "/",
            headers = mutableMapOf("Content-Type" to "application/x-www-form-urlencoded"),
            requiresAuthentication = false,
            body = fields
        )
    )

    fun text(value: Any?): String = parameterToString(value)
}
