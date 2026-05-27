package cn.clexus.cMisc.modules.mythicmobs.placeholders;

import io.lumine.mythic.core.skills.placeholders.PlaceholderContext;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholder;
import io.lumine.mythic.core.skills.placeholders.types.GenericPlaceholderTypes.ListPlaceholder;
import io.lumine.mythic.core.utils.annotations.MythicPlaceholder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

@MythicPlaceholder(placeholder = "points", usedPlaceholderArguments = -1)
public class RandomPoints extends GenericPlaceholder<List> implements ListPlaceholder {

    private static final int ATTRIBUTE_COUNT = 6;
    private static final int DEFAULT_TOTAL_POINTS = 60;
    private static final int DEFAULT_MAX_POINTS_PER_ATTRIBUTE = 30;
    private static final String POINTS_PREFIX = "points";

    public RandomPoints(GenericPlaceholderArguments arguments) {
        super(arguments);
    }

    @Override
    public List<String> applyWithMetaKeywords(PlaceholderContext placeholderContext) {
        Config config = parseConfig();
        int[] values = generateValues(config);

        List<String> result = new ArrayList<>(ATTRIBUTE_COUNT);
        for (int value : values) {
            result.add(String.valueOf(value));
        }
        return result;
    }

    private Config parseConfig() {
        String raw = this.getInstanceData().unparsedPlaceholder;
        if (raw == null || raw.isBlank()) {
            return new Config(Mode.AVERAGE, DEFAULT_TOTAL_POINTS, DEFAULT_MAX_POINTS_PER_ATTRIBUTE);
        }

        String normalized = raw.trim().toLowerCase(Locale.ROOT);
        normalized = normalized.substring(0, normalized.length() - 1);
        int pointsIndex = normalized.indexOf(POINTS_PREFIX);
        if (pointsIndex >= 0) {
            normalized = normalized.substring(pointsIndex + POINTS_PREFIX.length());
        }

        while (!normalized.isEmpty() && !Character.isLetterOrDigit(normalized.charAt(0))) {
            normalized = normalized.substring(1);
        }

        if (normalized.isEmpty()) {
            return new Config(Mode.AVERAGE, DEFAULT_TOTAL_POINTS, DEFAULT_MAX_POINTS_PER_ATTRIBUTE);
        }

        String[] parts = normalized.split("\\.");
        int index = 0;
        Mode mode = Mode.AVERAGE;

        if (index < parts.length && !isInteger(parts[index])) {
            mode = parseMode(parts[index]);
            index++;
        }

        int totalPoints = DEFAULT_TOTAL_POINTS;
        if (index < parts.length && isInteger(parts[index])) {
            totalPoints = Math.max(ATTRIBUTE_COUNT, parsePositiveInt(parts[index], DEFAULT_TOTAL_POINTS));
            index++;
        }

        int maxPoints = DEFAULT_MAX_POINTS_PER_ATTRIBUTE;
        if (index < parts.length && isInteger(parts[index])) {
            maxPoints = parsePositiveInt(parts[index], DEFAULT_MAX_POINTS_PER_ATTRIBUTE);
        }

        int minAllowedMax = (int) Math.ceil(totalPoints / (double) ATTRIBUTE_COUNT);
        maxPoints = Math.clamp(maxPoints, minAllowedMax, totalPoints);
        return new Config(mode, totalPoints, maxPoints);
    }

    private Mode parseMode(String token) {
        return switch (token) {
            case "attack", "combat", "offense", "offensive" -> Mode.ATTACK;
            case "defense", "defence", "tank", "guard" -> Mode.DEFENSE;
            default -> Mode.AVERAGE;
        };
    }

    private boolean isInteger(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }

        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private int parsePositiveInt(String value, int fallback) {
        try {
            int parsed = Integer.parseInt(value);
            return parsed > 0 ? parsed : fallback;
        } catch (Exception ignore) {
            return fallback;
        }
    }

    private int[] generateValues(Config config) {
        double[] weights = buildWeights(config);
        int[] targets = buildTargets(config, weights);
        int[] values = new int[ATTRIBUTE_COUNT];

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            double probability = Math.clamp(targets[i] / (double) config.maxPoints(), 0D, 1D);
            values[i] = sampleBinomial(config.maxPoints(), probability);
        }

        rebalance(values, targets, config);
        return values;
    }

    private double[] buildWeights(Config config) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double baseWeight = 1D / ATTRIBUTE_COUNT;
        double maxWeight = config.maxPoints() / (double) config.totalPoints();
        double flex = Math.clamp((maxWeight - baseWeight) / (1D - baseWeight), 0D, 1D);
        double[] profile = createProfile(config.mode(), random);
        double[] weights = new double[ATTRIBUTE_COUNT];
        double sum = 0D;

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            weights[i] = Math.max(0D, baseWeight + flex * profile[i]);
            sum += weights[i];
        }

        if (sum <= 0D) {
            Arrays.fill(weights, baseWeight);
            return weights;
        }

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            weights[i] /= sum;
        }
        return weights;
    }

    private double[] createProfile(Mode mode, ThreadLocalRandom random) {
        double[] profile = new double[ATTRIBUTE_COUNT];

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            profile[i] = switch (mode) {
                case ATTACK -> random.nextDouble(0.02D, 0.18D) * (i < 3 ? 1D : -1D);
                case DEFENSE -> random.nextDouble(0.02D, 0.18D) * (i < 3 ? -1D : 1D);
                case AVERAGE -> random.nextDouble(-0.10D, 0.10D);
            };

            profile[i] += random.nextDouble(-0.01D, 0.01D);
        }

        double mean = 0D;
        for (double value : profile) {
            mean += value;
        }
        mean /= ATTRIBUTE_COUNT;

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            profile[i] -= mean;
        }
        return profile;
    }

    private int[] buildTargets(Config config, double[] weights) {
        int[] targets = new int[ATTRIBUTE_COUNT];
        double[] fractions = new double[ATTRIBUTE_COUNT];
        int floorSum = 0;

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            double expected = config.totalPoints() * weights[i];
            targets[i] = (int) Math.floor(expected);
            fractions[i] = expected - targets[i];
            floorSum += targets[i];
        }

        int remaining = config.totalPoints() - floorSum;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        while (remaining > 0) {
            int index = pickFractionIndex(targets, fractions, config.maxPoints(), random);
            if (index < 0) {
                break;
            }

            targets[index]++;
            fractions[index] = 0D;
            remaining--;
        }

        return targets;
    }

    private int pickFractionIndex(int[] targets, double[] fractions, int maxPoints, ThreadLocalRandom random) {
        double totalWeight = 0D;
        double[] weights = new double[ATTRIBUTE_COUNT];

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            if (targets[i] >= maxPoints) {
                continue;
            }
            weights[i] = Math.max(0.0001D, fractions[i]);
            totalWeight += weights[i];
        }

        if (totalWeight <= 0D) {
            for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
                if (targets[i] < maxPoints) {
                    return i;
                }
            }
            return -1;
        }

        double roll = random.nextDouble(totalWeight);
        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            if (weights[i] <= 0D) {
                continue;
            }

            roll -= weights[i];
            if (roll < 0D) {
                return i;
            }
        }

        return -1;
    }

    private int sampleBinomial(int trials, double probability) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int successes = 0;
        for (int i = 0; i < trials; i++) {
            if (random.nextDouble() < probability) {
                successes++;
            }
        }
        return successes;
    }

    private void rebalance(int[] values, int[] targets, Config config) {
        int sum = sum(values);
        int guard = 0;

        while (sum != config.totalPoints() && guard < 1000) {
            boolean increase = sum < config.totalPoints();
            int index = pickIndex(values, targets, config.maxPoints(), increase);
            if (index < 0) {
                break;
            }

            values[index] += increase ? 1 : -1;
            sum += increase ? 1 : -1;
            guard++;
        }

        if (sum != config.totalPoints()) {
            forceRebalance(values, targets, config);
        }
    }

    private int pickIndex(int[] values, int[] targets, int maxPoints, boolean increase) {
        int totalWeight = 0;
        int[] weights = new int[ATTRIBUTE_COUNT];

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            if (increase) {
                if (values[i] >= maxPoints) {
                    continue;
                }
                weights[i] = Math.max(1, targets[i] - values[i] + 1);
            } else {
                if (values[i] <= 0) {
                    continue;
                }
                weights[i] = Math.max(1, values[i] - targets[i] + 1);
            }

            totalWeight += weights[i];
        }

        if (totalWeight <= 0) {
            return -1;
        }

        int roll = ThreadLocalRandom.current().nextInt(totalWeight);
        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            if (weights[i] <= 0) {
                continue;
            }

            roll -= weights[i];
            if (roll < 0) {
                return i;
            }
        }

        return -1;
    }

    private void forceRebalance(int[] values, int[] targets, Config config) {
        int sum = sum(values);

        while (sum < config.totalPoints()) {
            int index = bestIndex(values, targets, config.maxPoints(), true);
            if (index < 0) {
                break;
            }
            values[index]++;
            sum++;
        }

        while (sum > config.totalPoints()) {
            int index = bestIndex(values, targets, config.maxPoints(), false);
            if (index < 0) {
                break;
            }
            values[index]--;
            sum--;
        }
    }

    private int bestIndex(int[] values, int[] targets, int maxPoints, boolean increase) {
        int bestIndex = -1;
        int bestScore = Integer.MIN_VALUE;

        for (int i = 0; i < ATTRIBUTE_COUNT; i++) {
            if (increase && values[i] >= maxPoints) {
                continue;
            }
            if (!increase && values[i] <= 0) {
                continue;
            }

            int score = increase ? targets[i] - values[i] : values[i] - targets[i];
            if (score > bestScore) {
                bestScore = score;
                bestIndex = i;
            }
        }

        return bestIndex;
    }

    private int sum(int[] values) {
        int total = 0;
        for (int value : values) {
            total += value;
        }
        return total;
    }


    private enum Mode {
        ATTACK,
        DEFENSE,
        AVERAGE
    }

    private record Config(Mode mode, int totalPoints, int maxPoints) {
    }
}

