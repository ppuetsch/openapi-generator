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
import org.openapitools.client.apis.BodyApi
import org.openapitools.client.models.ApiPet

class EmptySuccessBodyTest : ShouldSpec({
    should("explain that a required response body is missing") {
        val api = BodyApi(client = FakeServer(contentType = "application/json", body = "").client)

        val exception = shouldThrow<IllegalStateException> { api.testEchoBodyPet() }

        exception.message shouldBe "The API returned no content with status code 200, but the operation testEchoBodyPet requires it."
    }

    should("still return the body if there is one") {
        val api = BodyApi(client = FakeServer(contentType = "application/json", body = """{"name":"rex","photoUrls":[]}""").client)

        api.testEchoBodyPet() shouldBe ApiPet(name = "rex", photoUrls = emptyList())
    }

    should("still return null from the function with HTTP information") {
        val response = BodyApi(client = FakeServer(contentType = "application/json", body = "").client).testEchoBodyPetWithHttpInfo(null)

        response.statusCode shouldBe 200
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
