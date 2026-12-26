package org.openapitools.codegen.kotlin;

import org.openapitools.codegen.DefaultGenerator;
import org.openapitools.codegen.config.CodegenConfigurator;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.openapitools.codegen.TestUtils.assertFileContains;
import static org.openapitools.codegen.TestUtils.assertFileNotContains;

public class KotlinClientOneOfDiscriminatorTest {

    @DataProvider
    public static Object[][] serializationLibraries() {
        return new Object[][]{{"moshi"}, {"gson"}, {"jackson"}};
    }

    @Test(dataProvider = "serializationLibraries")
    public void alternativesImplementTheInterface(String serializationLibrary) throws IOException {
        Path models = generate(Map.of("serializationLibrary", serializationLibrary)).resolve("models");

        assertFileContains(models.resolve("Shape.kt"), "interface Shape");
        assertFileNotContains(models.resolve("Shape.kt"), "val kind", "val radius", "val side");
        assertFileContains(models.resolve("Circle.kt"), ") : Shape {", "val kind: kotlin.String", "val radius: kotlin.Int");
        assertFileContains(models.resolve("Square.kt"), ") : Shape {");
    }

    @Test
    public void kotlinxSerializationUsesASealedInterface() throws IOException {
        Path models = generate(Map.of("serializationLibrary", "kotlinx_serialization")).resolve("models");

        assertFileContains(models.resolve("Shape.kt"), "@JsonClassDiscriminator(discriminator = \"kind\")", "sealed interface Shape");
        assertFileContains(models.resolve("Circle.kt"), "@SerialName(value = \"circle\")", ") : Shape {");
        // kotlinx.serialization writes the discriminator itself and rejects a property with the same name
        assertFileNotContains(models.resolve("Circle.kt"), "val kind");
    }

    @Test
    public void schemaNameIsTheValueOfAnAlternativeWithoutAMapping() throws IOException {
        Path jackson = generate(Map.of("serializationLibrary", "jackson", "modelNameSuffix", "Dto")).resolve("models");

        assertFileContains(jackson.resolve("CatDto.kt"), ") : PetDto {");
        assertFileContains(jackson.resolve("PetDto.kt"),
                "JsonSubTypes.Type(value = CatDto::class, name = \"Cat\")",
                "JsonSubTypes.Type(value = DogDto::class, name = \"pup\")");

        Path kotlinx = generate(Map.of("serializationLibrary", "kotlinx_serialization")).resolve("models");

        assertFileContains(kotlinx.resolve("Cat.kt"), "@SerialName(value = \"Cat\")", ") : Pet {");
        assertFileContains(kotlinx.resolve("Dog.kt"), "@SerialName(value = \"pup\")", ") : Pet {");
    }

    @Test
    public void wrappersStayUnchanged() throws IOException {
        Path models = generate(Map.of("serializationLibrary", "gson", "library", "jvm-retrofit2", "generateOneOfAnyOfWrappers", true)).resolve("models");

        assertFileContains(models.resolve("Shape.kt"), "data class Shape(var actualInstance: Any? = null)");
        assertFileNotContains(models.resolve("Circle.kt"), ": Shape");
    }

    private static Path generate(Map<String, Object> properties) throws IOException {
        Path output = Files.createTempDirectory("kotlin-client");
        output.toFile().deleteOnExit();
        new DefaultGenerator(false).opts(new CodegenConfigurator()
                .setGeneratorName("kotlin")
                .setInputSpec("src/test/resources/3_0/kotlin/oneof-discriminator-interface.yaml")
                .setOutputDir(output.toString())
                .setAdditionalProperties(properties)
                .toClientOptInput()).generate();
        return output.resolve("src/main/kotlin/org/openapitools/client");
    }
}
