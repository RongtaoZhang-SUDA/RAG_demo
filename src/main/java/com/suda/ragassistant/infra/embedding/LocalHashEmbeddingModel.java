package com.suda.ragassistant.infra.embedding;

import com.suda.ragassistant.common.config.EmbeddingProperties;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.AbstractEmbeddingModel;
import org.springframework.ai.embedding.Embedding;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;
import org.springframework.ai.embedding.EmbeddingResponseMetadata;

public class LocalHashEmbeddingModel extends AbstractEmbeddingModel {

    private static final Pattern TOKEN_PATTERN = Pattern.compile("[\\p{IsHan}A-Za-z0-9]+");

    private final int dimensions;
    private final String modelName;

    public LocalHashEmbeddingModel(EmbeddingProperties embeddingProperties) {
        this.dimensions = Math.max(64, embeddingProperties.getLocalDimensions());
        this.modelName = "local-hash-" + this.dimensions;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        List<Embedding> embeddings = new ArrayList<>();
        List<String> instructions = request.getInstructions();
        for (int index = 0; index < instructions.size(); index++) {
            embeddings.add(new Embedding(embedText(instructions.get(index)), index));
        }
        return new EmbeddingResponse(embeddings, new EmbeddingResponseMetadata(modelName, null));
    }

    @Override
    public float[] embed(Document document) {
        return embedText(document == null ? "" : document.getText());
    }

    @Override
    public int dimensions() {
        return dimensions;
    }

    private float[] embedText(String text) {
        float[] vector = new float[dimensions];
        List<String> features = extractFeatures(text);
        for (String feature : features) {
            float weight = featureWeight(feature);
            int hash = mix(feature.hashCode());
            apply(vector, hash, weight);
            apply(vector, Integer.rotateLeft(hash ^ 0x9E3779B9, 11), weight * 0.5f);
        }
        normalize(vector);
        return vector;
    }

    private List<String> extractFeatures(String text) {
        ArrayList<String> features = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return features;
        }

        String normalized = text.toLowerCase(Locale.ROOT);
        Matcher matcher = TOKEN_PATTERN.matcher(normalized);
        while (matcher.find()) {
            String token = matcher.group();
            features.add(token);
            addNgrams(features, token, 2);
            addNgrams(features, token, 3);
        }
        return features;
    }

    private void addNgrams(List<String> features, String token, int windowSize) {
        int[] codePoints = token.codePoints().toArray();
        if (codePoints.length < windowSize) {
            return;
        }
        for (int start = 0; start <= codePoints.length - windowSize; start++) {
            features.add(new String(codePoints, start, windowSize));
        }
    }

    private void apply(float[] vector, int hash, float weight) {
        int index = Math.floorMod(hash, dimensions);
        float signedWeight = ((hash & 1) == 0 ? 1.0f : -1.0f) * weight;
        vector[index] += signedWeight;
    }

    private float featureWeight(String feature) {
        return switch (Math.min(feature.length(), 4)) {
            case 1 -> 0.8f;
            case 2 -> 1.0f;
            case 3 -> 1.2f;
            default -> 1.4f;
        };
    }

    private void normalize(float[] vector) {
        double sum = 0.0d;
        for (float value : vector) {
            sum += value * value;
        }
        if (sum == 0.0d) {
            return;
        }
        float inverseNorm = (float) (1.0d / Math.sqrt(sum));
        for (int i = 0; i < vector.length; i++) {
            vector[i] *= inverseNorm;
        }
    }

    private int mix(int value) {
        int hash = value;
        hash ^= (hash >>> 16);
        hash *= 0x7feb352d;
        hash ^= (hash >>> 15);
        hash *= 0x846ca68b;
        hash ^= (hash >>> 16);
        return hash;
    }
}
