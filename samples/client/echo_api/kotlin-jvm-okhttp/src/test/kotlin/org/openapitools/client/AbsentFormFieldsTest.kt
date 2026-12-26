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
import org.openapitools.client.apis.BodyApi
import org.openapitools.client.apis.FormApi
import org.openapitools.client.infrastructure.ApiClient
import org.openapitools.client.infrastructure.PartConfig
import org.openapitools.client.infrastructure.RequestConfig
import org.openapitools.client.infrastructure.RequestMethod

class AbsentFormFieldsTest : ShouldSpec({
    should("omit absent fields of a url-encoded form") {
        val server = FakeServer()

        FormApi(client = server.client).testFormIntegerBooleanString(booleanForm = true)

        server.requestBody() shouldBe "boolean_form=true"
    }

    should("still send fields with an empty value") {
        val server = FakeServer()

        FormApi(client = server.client).testFormIntegerBooleanString(stringForm = "")

        server.requestBody() shouldBe "string_form="
    }

    should("send a multipart body without parts if every field is absent") {
        val server = FakeServer()

        BodyApi(client = server.client).testBodyMultipartFormdataSingleBinary(null)

        val boundary = server.request.body?.contentType()?.parameter("boundary")
        server.requestBody() shouldBe "--$boundary--\r\n"
    }

    should("omit only the absent parts of a multipart body") {
        val server = FakeServer()

        MultipartClient(server.client).send(mapOf("absent" to PartConfig(body = null), "present" to PartConfig(body = "text")))

        server.requestBody().contains("absent") shouldBe false
        server.requestBody().contains("name=\"present\"") shouldBe true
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

private class MultipartClient(client: OkHttpClient) : ApiClient("http://localhost", client) {
    fun send(parts: Map<String, PartConfig<*>>) = request<Map<String, PartConfig<*>>, Unit>(
        RequestConfig(
            method = RequestMethod.POST,
            path = "/",
            headers = mutableMapOf("Content-Type" to "multipart/form-data"),
            requiresAuthentication = false,
            body = parts
        )
    )
}
