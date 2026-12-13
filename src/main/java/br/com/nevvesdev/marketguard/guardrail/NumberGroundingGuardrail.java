package br.com.nevvesdev.marketguard.guardrail;

import br.com.nevvesdev.marketguard.model.GuardrailRule;
import br.com.nevvesdev.marketguard.model.GuardrailViolation;
import br.com.nevvesdev.marketguard.model.SummaryFacts;
import br.com.nevvesdev.marketguard.model.SummaryFacts.AlertFact;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@Component
public class NumberGroundingGuardrail implements Guardrail {

    private static final ZoneId BRASILIA = ZoneId.of("America/Sao_Paulo");

    private static final List<String> TIME_PATTERNS = List.of(
            "yyyy-MM-dd'T'HH:mm", "yyyy-MM-dd", "dd/MM/yyyy", "dd/MM", "HH:mm", "HH");

    private static final List<DateTimeFormatter> FORMATTERS = Stream.<ZoneId>of(ZoneOffset.UTC, BRASILIA)
            .flatMap(zone -> TIME_PATTERNS.stream()
                    .map(pattern -> DateTimeFormatter.ofPattern(pattern).withZone(zone)))
            .toList();

    private static final List<String> MONTHS = List.of(
            "janeiro", "fevereiro", "marco", "abril", "maio", "junho",
            "julho", "agosto", "setembro", "outubro", "novembro", "dezembro");

    private static final Pattern ZONE_OFFSET = Pattern.compile("\\b(?:utc|gmt)\\s*[+-]\\s*\\d{1,2}(?::\\d{2})?");
    private static final Pattern ISO_DATE_TIME =
            Pattern.compile("\\d{4}-\\d{2}-\\d{2}t\\d{2}:\\d{2}(?::\\d{2}(?:\\.\\d+)?)?z?");
    private static final Pattern ISO_DATE = Pattern.compile("\\d{4}-\\d{2}-\\d{2}");
    private static final Pattern SLASH_DATE =
            Pattern.compile("(?<![\\p{L}\\p{N}/])(\\d{1,2})/(\\d{1,2})(?:/(\\d{4}))?(?![\\p{N}/])");
    private static final Pattern LONG_DATE = Pattern.compile(
            "(?<![\\p{L}\\p{N}])(\\d{1,2})\\s+de\\s+"
                    + "(janeiro|fevereiro|marco|abril|maio|junho|julho|agosto|setembro|outubro|novembro|dezembro)"
                    + "(?:\\s+de\\s+(\\d{4}))?");
    private static final Pattern CLOCK =
            Pattern.compile("(?<![\\p{L}\\p{N}:])(\\d{1,2}):(\\d{2})(?::\\d{2})?(?![\\p{N}:])");
    private static final Pattern HOUR_H =
            Pattern.compile("(?<![\\p{L}\\p{N}])(\\d{1,2})h(\\d{2})?(?![\\p{L}\\p{N}])");
    private static final Pattern PERCENT =
            Pattern.compile("(?<![\\p{L}\\p{N}])[+-]?(\\d+(?:[.,]\\d+)*)\\s*%");
    private static final Pattern NUMBER =
            Pattern.compile("(?<![\\p{L}\\p{N}])[+-]?(\\d+(?:[.,]\\d+)*)(?![\\p{N}])");
    private static final Pattern GROUPED_DOT = Pattern.compile("[1-9]\\d{0,2}(?:\\.\\d{3})+");
    private static final Pattern GROUPED_COMMA = Pattern.compile("[1-9]\\d{0,2}(?:,\\d{3})+");

    @Override
    public List<GuardrailViolation> check(String text, SummaryFacts facts) {
        List<GuardrailViolation> violations = new ArrayList<>();
        Set<String> times = allowedTimes(facts);
        List<BigDecimal> amounts = present(facts.price(), facts.high(), facts.low());
        List<BigDecimal> percents = percents(facts);
        List<BigDecimal> counts = counts(facts);

        String rest = TextNormalizer.normalize(text).replace(facts.symbol().toLowerCase(Locale.ROOT), " ");
        rest = ZONE_OFFSET.matcher(rest).replaceAll(" ");
        rest = consumeTimes(rest, ISO_DATE_TIME, m -> m.group().substring(0, 16), times, violations);
        rest = consumeTimes(rest, ISO_DATE, m -> m.group(), times, violations);
        rest = consumeTimes(rest, SLASH_DATE, m -> dayMonth(m.group(1), m.group(2), m.group(3)), times, violations);
        rest = consumeTimes(rest, LONG_DATE,
                m -> dayMonth(m.group(1), String.valueOf(MONTHS.indexOf(m.group(2)) + 1), m.group(3)),
                times, violations);
        rest = consumeTimes(rest, CLOCK, m -> pad(m.group(1)) + ":" + m.group(2), times, violations);
        rest = consumeTimes(rest, HOUR_H,
                m -> m.group(2) == null ? pad(m.group(1)) : pad(m.group(1)) + ":" + m.group(2),
                times, violations);
        rest = consumeNumbers(rest, PERCENT, candidates -> matchesRounded(candidates, percents), violations);
        consumeNumbers(rest, NUMBER,
                candidates -> matchesRounded(candidates, amounts) || matchesExactly(candidates, counts),
                violations);
        return List.copyOf(violations);
    }

    private static String consumeTimes(String text,
                                       Pattern pattern,
                                       Function<Matcher, String> canonical,
                                       Set<String> allowed,
                                       List<GuardrailViolation> violations) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder rest = new StringBuilder();
        while (matcher.find()) {
            String token = canonical.apply(matcher);
            if (!allowed.contains(token)) {
                violations.add(new GuardrailViolation(GuardrailRule.DATA_NAO_FUNDAMENTADA, matcher.group().strip()));
            }
            matcher.appendReplacement(rest, " ");
        }
        matcher.appendTail(rest);
        return rest.toString();
    }

    private static String consumeNumbers(String text,
                                         Pattern pattern,
                                         Predicate<List<BigDecimal>> accepted,
                                         List<GuardrailViolation> violations) {
        Matcher matcher = pattern.matcher(text);
        StringBuilder rest = new StringBuilder();
        while (matcher.find()) {
            if (!accepted.test(candidates(matcher.group(1)))) {
                violations.add(new GuardrailViolation(
                        GuardrailRule.NUMERO_NAO_FUNDAMENTADO, matcher.group().strip()));
            }
            matcher.appendReplacement(rest, " ");
        }
        matcher.appendTail(rest);
        return rest.toString();
    }

    private static List<BigDecimal> candidates(String digits) {
        List<BigDecimal> result = new ArrayList<>();
        boolean hasDot = digits.indexOf('.') >= 0;
        boolean hasComma = digits.indexOf(',') >= 0;
        if (hasDot && hasComma) {
            if (digits.lastIndexOf(',') > digits.lastIndexOf('.')) {
                add(result, digits.replace(".", "").replace(',', '.'));
            } else {
                add(result, digits.replace(",", ""));
            }
        } else if (hasComma) {
            add(result, digits.replace(',', '.'));
            if (GROUPED_COMMA.matcher(digits).matches()) {
                add(result, digits.replace(",", ""));
            }
        } else if (hasDot) {
            add(result, digits);
            if (GROUPED_DOT.matcher(digits).matches()) {
                add(result, digits.replace(".", ""));
            }
        } else {
            add(result, digits);
        }
        return result;
    }

    private static void add(List<BigDecimal> target, String value) {
        try {
            target.add(new BigDecimal(value));
        } catch (NumberFormatException ignored) {
        }
    }

    private static boolean matchesRounded(List<BigDecimal> candidates, List<BigDecimal> allowed) {
        for (BigDecimal candidate : candidates) {
            int scale = Math.max(candidate.scale(), 0);
            for (BigDecimal value : allowed) {
                BigDecimal magnitude = value.abs();
                if (magnitude.setScale(scale, RoundingMode.HALF_UP).compareTo(candidate) == 0
                        || magnitude.setScale(scale, RoundingMode.DOWN).compareTo(candidate) == 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean matchesExactly(List<BigDecimal> candidates, List<BigDecimal> allowed) {
        return candidates.stream().anyMatch(candidate ->
                allowed.stream().anyMatch(value -> value.compareTo(candidate) == 0));
    }

    private static Set<String> allowedTimes(SummaryFacts facts) {
        List<Instant> instants = new ArrayList<>();
        instants.add(facts.marketTime());
        instants.add(facts.fetchedAt());
        instants.add(facts.observedSince());
        for (AlertFact alert : facts.alerts()) {
            instants.add(alert.triggeredAt());
        }
        Set<String> tokens = new HashSet<>();
        for (Instant instant : instants) {
            if (instant == null) {
                continue;
            }
            for (DateTimeFormatter formatter : FORMATTERS) {
                tokens.add(formatter.format(instant).toLowerCase(Locale.ROOT));
            }
        }
        return tokens;
    }

    private static List<BigDecimal> present(BigDecimal... values) {
        return Stream.of(values).filter(Objects::nonNull).toList();
    }

    private static List<BigDecimal> percents(SummaryFacts facts) {
        return Stream.concat(
                        Stream.of(facts.changePercent(), facts.observedChangePercent()),
                        facts.alerts().stream().map(AlertFact::changePercent))
                .filter(Objects::nonNull)
                .toList();
    }

    private static List<BigDecimal> counts(SummaryFacts facts) {
        return Stream.concat(
                        Stream.of(facts.snapshotCount(), facts.alerts().size()),
                        facts.alerts().stream().map(AlertFact::windowMinutes))
                .map(value -> BigDecimal.valueOf(value.longValue()))
                .toList();
    }

    private static String dayMonth(String day, String month, String year) {
        String base = pad(day) + "/" + pad(month);
        return year == null ? base : base + "/" + year;
    }

    private static String pad(String value) {
        return String.format("%02d", Integer.parseInt(value));
    }
}