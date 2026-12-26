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
import org.openapitools.client.apis.AuthApi
import org.openapitools.client.apis.PathApi
import org.openapitools.client.apis.QueryApi
import org.openapitools.client.infrastructure.ApiClient

class OperationSecurityTest : ShouldSpec({
    should("send credentials to an operation with a security requirement") {
        val server = FakeServer()

        AuthApi(client = server.client).apply { userCredentialsProvider = { "user" to "secret" } }.testAuthHttpBasic()

        server.request.header("Authorization") shouldBe "Basic dXNlcjpzZWNyZXQ="
    }

    should("not send credentials to an operation without a security requirement") {
        val server = FakeServer()

        QueryApi(client = server.client).apply { userCredentialsProvider = { "user" to "secret" } }.testQueryIntegerBooleanString()

        server.request.header("Authorization") shouldBe null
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
