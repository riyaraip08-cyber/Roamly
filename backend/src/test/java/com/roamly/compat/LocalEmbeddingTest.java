package com.roamly.compat;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.ai.transformers.TransformersEmbeddingModel;

/** Needs the model files: run scripts/fetch-model.sh first. */
@Tag("model")
class LocalEmbeddingTest {

    private static final Path MODEL_DIR = Path.of("..", "models", "all-MiniLM-L6-v2");

    private static final TransformersEmbeddingModel model = new TransformersEmbeddingModel();

    @BeforeAll
    static void load() throws Exception {
        model.setModelResource(uri("model.onnx"));
        model.setTokenizerResource(uri("tokenizer.json"));
        model.afterPropertiesSet();
    }

    private static String uri(String file) {
        return MODEL_DIR.resolve(file).toAbsolutePath().toUri().toString();
    }

    @Test
    void produces384Dimensions() {
        assertThat(model.embed("Waterfalls near Cherrapunji")).hasSize(384);
    }

    @Test
    void relatedTextIsCloserThanUnrelatedText() {
        float[] query = model.embed("waterfalls and hills");
        float[] related = model.embed("A tall cascade drops from the mountain plateau.");
        float[] unrelated = model.embed("Submit the income tax return before the deadline.");

        assertThat(cosine(query, related)).isGreaterThan(cosine(query, unrelated));
    }

    /**
     * Guards the chunk size in RAG_DESIGN.md. The pinned tokenizer keeps 128 tokens, so later text is silently ignored.
     * Each repeated word below is one token.
     */
    @Test
    void textBeyond128TokensIsIgnored() {
        assertThat(similarityOfDifferentEndingsAfter(100)).isLessThan(0.999999);
        assertThat(similarityOfDifferentEndingsAfter(130)).isGreaterThan(0.999999);
    }

    private static double similarityOfDifferentEndingsAfter(int words) {
        String prefix = "mountain ".repeat(words);
        return cosine(model.embed(prefix + "waterfall"), model.embed(prefix + "taxation"));
    }

    private static double cosine(float[] a, float[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return dot / Math.sqrt(normA * normB);
    }
}
