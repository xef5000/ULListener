package ca.xef5000.uLListener.filter;

import ca.xef5000.ultimateLogger.api.FilterCondition;
import ca.xef5000.ultimateLogger.api.LogData;

import java.util.ArrayList;
import java.util.List;

/**
 * Evaluates UltimateLogger {@link FilterCondition}s against a {@link LogData} payload.
 * <p>
 * This is a faithful, line-for-line port of UltimateLogger's private {@code WebhookManager.matches*}
 * methods, so ULListener matches a listener's conditions with exactly the same semantics a webhook
 * would — including the global AND/OR bucketing: all AND conditions must pass, at least one OR
 * condition must pass, and when both groups are present both must pass.
 * <p>
 * Evaluation is pure (only reads {@link LogData}) and therefore safe to call off the main thread.
 */
public final class ConditionMatcher {

    private ConditionMatcher() {
    }

    /**
     * @return {@code true} if {@code data} satisfies {@code conditions}; an empty or null list always matches.
     */
    public static boolean matches(LogData data, List<FilterCondition> conditions) {
        if (conditions == null || conditions.isEmpty()) {
            return true;
        }

        List<FilterCondition> andConditions = new ArrayList<>();
        List<FilterCondition> orConditions = new ArrayList<>();
        for (FilterCondition condition : conditions) {
            if (condition.logicalOperator() == FilterCondition.LogicalOperator.OR) {
                orConditions.add(condition);
            } else {
                andConditions.add(condition);
            }
        }

        boolean andResult = andConditions.isEmpty() || matchesAll(data, andConditions);
        boolean orResult = orConditions.isEmpty() || matchesAny(data, orConditions);

        if (!andConditions.isEmpty() && !orConditions.isEmpty()) {
            return andResult && orResult;
        } else if (!andConditions.isEmpty()) {
            return andResult;
        } else {
            return orResult;
        }
    }

    private static boolean matchesAll(LogData data, List<FilterCondition> conditions) {
        for (FilterCondition condition : conditions) {
            if (!matchesSingle(data, condition)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesAny(LogData data, List<FilterCondition> conditions) {
        for (FilterCondition condition : conditions) {
            if (matchesSingle(data, condition)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesSingle(LogData data, FilterCondition condition) {
        String key = condition.key();
        String comparator = condition.comparator();
        String value = condition.value().toString();
        Object dataValue = data.getData().get(key);

        if (dataValue == null) {
            return false;
        }

        String dataValueStr = dataValue.toString();

        return switch (comparator) {
            case "=" -> dataValueStr.equals(value);
            case "!=" -> !dataValueStr.equals(value);
            case ">" -> {
                try {
                    yield Double.parseDouble(dataValueStr) > Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    yield false;
                }
            }
            case "<" -> {
                try {
                    yield Double.parseDouble(dataValueStr) < Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    yield false;
                }
            }
            case ">=" -> {
                try {
                    yield Double.parseDouble(dataValueStr) >= Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    yield false;
                }
            }
            case "<=" -> {
                try {
                    yield Double.parseDouble(dataValueStr) <= Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    yield false;
                }
            }
            case "startswith" -> dataValueStr.startsWith(value);
            case "endswith" -> dataValueStr.endsWith(value);
            case "contains" -> dataValueStr.contains(value);
            default -> false;
        };
    }
}
