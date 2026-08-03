package growthbook.sdk.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

/**
 * Covers the deserialized-feature cache in {@link FeatureEvaluator}.
 *
 * <p>Deserializing a feature definition dominates evaluation cost, and the result depends only on
 * the feature JSON. The cache exists so that a caller building a GrowthBook per evaluation — which
 * is what you do when the context carries per-request attributes — does not re-parse the same
 * definitions on every call. These tests pin the two properties that make it safe: a changed
 * features document must not be served from the old cache, and caching must not change what
 * evaluation returns.
 */
class FeatureEvaluatorParsedFeatureCacheTest {

    private static final String FEATURE_KEY = "cached_feature";

    private GBContext contextReturning(String defaultValue) {
        return GBContext
                .builder()
                .featuresJson("{\"" + FEATURE_KEY + "\":{\"defaultValue\":\"" + defaultValue + "\"}}")
                .attributesJson("{\"id\":\"user-1\"}")
                .build();
    }

    @Test
    void repeatedEvaluationsAgainstOneFeaturesDocumentReturnTheSameValue() {
        FeatureEvaluator evaluator = new FeatureEvaluator();
        GBContext context = contextReturning("hello");

        for (int i = 0; i < 5; i++) {
            FeatureResult<String> result =
                    evaluator.evaluateFeature(FEATURE_KEY, context, String.class, new JsonObject());
            assertNotNull(result);
            assertEquals("hello", result.getValue());
        }
    }

    /**
     * The cache is scoped to a features document by reference, so replacing the document has to
     * replace the cache. If it did not, a feature refresh would keep serving stale definitions for
     * the lifetime of the process — the worst possible failure for a feature flag system.
     */
    @Test
    void replacingTheFeaturesDocumentReplacesTheCachedDefinition() {
        FeatureEvaluator evaluator = new FeatureEvaluator();

        FeatureResult<String> before = evaluator.evaluateFeature(
                FEATURE_KEY, contextReturning("old"), String.class, new JsonObject());
        FeatureResult<String> after = evaluator.evaluateFeature(
                FEATURE_KEY, contextReturning("new"), String.class, new JsonObject());

        assertEquals("old", before.getValue());
        assertEquals("new", after.getValue());
    }

    /**
     * Callers that construct a GrowthBook per evaluation get a fresh FeatureEvaluator each time,
     * which is exactly the case the cache is static for.
     */
    @Test
    void separateEvaluatorsShareTheCacheWithoutAffectingResults() {
        GBContext context = contextReturning("shared");

        FeatureResult<String> first = new FeatureEvaluator()
                .evaluateFeature(FEATURE_KEY, context, String.class, new JsonObject());
        FeatureResult<String> second = new FeatureEvaluator()
                .evaluateFeature(FEATURE_KEY, context, String.class, new JsonObject());

        assertEquals("shared", first.getValue());
        assertEquals("shared", second.getValue());
    }

    @Test
    void anUnknownKeyIsStillUnknownAfterAnotherKeyHasBeenCached() {
        FeatureEvaluator evaluator = new FeatureEvaluator();
        GBContext context = contextReturning("hello");

        evaluator.evaluateFeature(FEATURE_KEY, context, String.class, new JsonObject());
        FeatureResult<String> unknown =
                evaluator.evaluateFeature("no_such_feature", context, String.class, new JsonObject());

        assertEquals(FeatureResultSource.UNKNOWN_FEATURE, unknown.getSource());
    }
}
