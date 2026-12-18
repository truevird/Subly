package com.example.subly;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PaymentSmsParser {
    private static final Pattern REJECTED = Pattern.compile(
            "(?:승인|결제)(?:이|가)?\\s*(?:취소|실패|거절)|취소\\s*(?:승인|완료)|환불|미승인"
    );

    private static final String WON =
            "(?<![0-9,.+\\-])([0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)[ \\t]*원";
    private static final String APPROVED = "(?:승인|결제[ \\t]*완료)(?![가-힣])";

    private static final Pattern WON_AMOUNT = Pattern.compile(WON);
    private static final Pattern INLINE_AMOUNT = Pattern.compile(
            WON + "[ \\t]*" + APPROVED
                    + "|" + APPROVED + "[ \\t]*[:：]?[ \\t]*" + WON
    );

    private static final Pattern COMPLETED = Pattern.compile(
            "결제(?:가|이)?\\s*(?:정상적으로\\s*)?완료(?:되었습니다|됐습니다|했습니다)?(?![가-힣])"
    );
    private static final Pattern RECURRING = Pattern.compile("정기\\s*결제");
    private static final String LABEL =
            "(?:결제처|가맹점|이용처|사용처|상품명|결제 *수단|누적 *금액"
                    + "|다음 *결제 *(?:예정일시|예정일|일시|일자|일)"
                    + "|(?:결제|승인|이용|거래) *(?:금액|일시|일자|일))";
    private static final Pattern LABELED_FIELD = Pattern.compile(
            "(?<![\\p{L}\\p{N}])(" + LABEL + ")[ \\t]*:[ \\t]*(.*?)"
                    + "(?=[ \\t]+(?:[•·*\\-][ \\t]*)?" + LABEL + "[ \\t]*:|$)",
            Pattern.MULTILINE
    );

    private static final Pattern CARD_APPROVAL = Pattern.compile(
            "^(?:\\[Web발신\\] *)?[\\p{L}\\p{N} ]{1,24}?카드 *"
                    + "(?:\\([0-9*xX•-]{2,12}\\) *)?(?:(?:해외|국내) *)?승인(?![가-힣])",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern CARD_SUMMARY = Pattern.compile(
            "(?<![\\p{L}\\p{N}])(?:누적(?: *금액)?|누계|합계|잔액|한도)(?= *[:0-9])"
    );
    private static final Pattern WHITESPACE = Pattern.compile("[\\s\\p{Z}]+");

    private static final String DATE_PARTS =
            "(?<![0-9])(?:([0-9]{4})[-/.])?([0-9]{1,2})[-/.]([0-9]{1,2})";
    private static final String TIME_PART =
            "[ \\t]+[0-9]{1,2}:[0-9]{2}(?::[0-9]{2})?(?![0-9:])";
    private static final Pattern DATE_TIME = Pattern.compile(DATE_PARTS + TIME_PART);
    private static final Pattern LABELED_DATE = Pattern.compile(DATE_PARTS + "(?:" + TIME_PART + ")?");

    public static final class ParsedPayment {
        public final String serviceName; // 서비스를 특정할 수 없으면 사용자 입력을 위해 비운다.
        public final long amount;
        public final LocalDate paidDate; // 문자에 날짜가 없거나 해석할 수 없으면 null

        private ParsedPayment(String serviceName, long amount, LocalDate paidDate) {
            this.serviceName = serviceName;
            this.amount = amount;
            this.paidDate = paidDate;
        }
    }

    public static ParsedPayment parse(
            String body, String[] serviceNames, LocalDate receivedDate
    ) {
        if (body == null) {
            return null;
        }

        String text = Normalizer.normalize(body, Normalizer.Form.NFKC);
        if (REJECTED.matcher(text).find()) {
            return null;
        }

        Map<String, String> fields = readFields(text);
        String merchant = firstField(fields, "결제처", "가맹점", "이용처", "사용처");
        if (merchant != null) {
            return parseLabeledPayment(text, fields, merchant, serviceNames, receivedDate);
        }

        String oneLine = WHITESPACE.matcher(text).replaceAll(" ").trim();
        Matcher card = CARD_APPROVAL.matcher(oneLine);
        if (card.find()) {
            String cardBody = oneLine.substring(card.end());
            return parseCardPayment(text, cardBody, serviceNames, receivedDate);
        }

        return parseInlinePayment(text, serviceNames, receivedDate);
    }

    private static Map<String, String> readFields(String text) {
        Map<String, String> fields = new HashMap<>();
        Matcher matcher = LABELED_FIELD.matcher(text);
        while (matcher.find()) {
            String label = matcher.group(1).replace(" ", "");
            fields.putIfAbsent(label, matcher.group(2).trim());
        }
        return fields;
    }

    private static ParsedPayment parseLabeledPayment(
            String text, Map<String, String> fields, String merchant,
            String[] serviceNames, LocalDate receivedDate
    ) {
        String amount = firstField(fields, "결제금액", "승인금액", "이용금액", "거래금액");
        if (amount == null || !COMPLETED.matcher(text).find()) {
            return null;
        }
        Matcher amountMatcher = WON_AMOUNT.matcher(amount);
        if (!amountMatcher.matches()) {
            return null;
        }

        String serviceName = findServiceName(merchant, serviceNames);
        if (serviceName == null && RECURRING.matcher(text).find()) {
            serviceName = "";
        }

        LocalDate paidDate = parseLabeledDate(fields, receivedDate);
        return payment(serviceName, amountMatcher.group(1), paidDate);
    }

    private static LocalDate parseLabeledDate(Map<String, String> fields, LocalDate receivedDate) {
        String date = firstField(fields, "결제일시", "승인일시", "이용일시", "거래일시",
                "결제일자", "승인일자", "결제일", "승인일");
        if (date == null) {
            return null;
        }

        Matcher dateMatcher = LABELED_DATE.matcher(date);
        return dateMatcher.matches() ? parseDate(dateMatcher, receivedDate) : null;
    }

    private static String firstField(Map<String, String> fields, String... labels) {
        for (String label : labels) {
            String value = fields.get(label);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static ParsedPayment parseCardPayment(
            String text, String cardBody, String[] serviceNames, LocalDate receivedDate
    ) {
        Matcher cardDate = DATE_TIME.matcher(cardBody);
        if (!cardDate.find()) {
            return parseInlinePayment(text, serviceNames, receivedDate);
        }

        String beforeDate = removeCardSummary(cardBody.substring(0, cardDate.start()));
        Matcher cardAmount = WON_AMOUNT.matcher(beforeDate);
        if (!cardAmount.find()) {
            return parseInlinePayment(text, serviceNames, receivedDate);
        }

        String amountText = cardAmount.group(1);
        if (cardAmount.find()) {
            return null;
        }

        String cardMerchant = removeCardSummary(cardBody.substring(cardDate.end()));
        String serviceName = findServiceName(cardMerchant, serviceNames);
        return payment(serviceName, amountText, parseDate(cardDate, receivedDate));
    }

    private static String removeCardSummary(String text) {
        Matcher summary = CARD_SUMMARY.matcher(text);
        return summary.find() ? text.substring(0, summary.start()) : text;
    }

    private static ParsedPayment parseInlinePayment(
            String text, String[] serviceNames, LocalDate receivedDate
    ) {
        Matcher amountMatcher = INLINE_AMOUNT.matcher(text);
        if (!amountMatcher.find()) {
            return null;
        }

        String amountText = amountMatcher.group(1);
        if (amountText == null) {
            amountText = amountMatcher.group(2);
        }
        if (amountMatcher.find()) {
            return null;
        }

        Matcher date = DATE_TIME.matcher(text);
        LocalDate paidDate = date.find() ? parseDate(date, receivedDate) : null;
        return payment(findServiceName(text, serviceNames), amountText, paidDate);
    }

    private static String findServiceName(String merchant, String[] serviceNames) {
        String lowerMerchant = merchant.toLowerCase(Locale.ROOT);
        for (String name : serviceNames) {
            if (lowerMerchant.contains(name.toLowerCase(Locale.ROOT))) {
                return name;
            }
        }
        return null;
    }

    private static ParsedPayment payment(String serviceName, String amountText, LocalDate paidDate) {
        if (serviceName == null) {
            return null;
        }
        try {
            long amount = Long.parseLong(amountText.replace(",", ""));
            return new ParsedPayment(serviceName, amount, paidDate);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static LocalDate parseDate(Matcher matcher, LocalDate receivedDate) {
        try {
            int month = Integer.parseInt(matcher.group(2));
            int day = Integer.parseInt(matcher.group(3));
            if (matcher.group(1) != null) {
                return LocalDate.of(Integer.parseInt(matcher.group(1)), month, day);
            }

            if (receivedDate == null) {
                return null;
            }
            MonthDay monthDay = MonthDay.of(month, day);
            int year = receivedDate.getYear();
            if (monthDay.isAfter(MonthDay.from(receivedDate))) {
                year--;
            }
            return LocalDate.of(year, month, day);
        } catch (DateTimeException e) {
            return null;
        }
    }
}
