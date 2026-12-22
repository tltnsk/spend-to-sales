package com.spendtosales.ingestion.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

// cleans messy formats
@Component
public class ValueCleaner {
    // country code for Bulgaria
    private static final String DEFAULT_COUNTRY_CODE = "+359";

    // older dates are a mistake
    private static final LocalDate OLDEST_DATE = LocalDate.of(2000, 1, 1);

    // more than this in one row is surely a mistake for a small business
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");

    // "1234" or "1.234" (groups of 3 digits), then at most 2 decimals
    private static final String AMOUNT_PATTERN = "-?(\\d+|[1-9]\\d{0,2}([.,]\\d{3})+)([.,]\\d{1,2})?";

    // longer text is cut so it fits in attribution's tables
    private static final int MAX_TEXT_LENGTH = 100;

    // "03/09/2026", "3-9-26" or "3.9.2026" -> "2026-09-03"
    public String cleanDate(String value, String dateFormat) {
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("date is missing");
        }
        LocalDate date = parseDate(value, dateFormat);
        if (date.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("'" + cleanText(value) + "' is in the future");
        }
        if (date.isBefore(OLDEST_DATE)) {
            throw new IllegalArgumentException("'" + cleanText(value) + "' is too old");
        }
        return date.toString();
    }

    private LocalDate parseDate(String value, String dateFormat) {
        // "3-9-2026" and "3/9/2026" are the same, so we only use "/"
        String date = removeTime(value.trim()).replace("-", "/");
        String chosenFormat = dateFormat.replace("-", "/");

        // first the format the owner chose
        // then formats that can't be mixed up
        List<String> formats = List.of(chosenFormat, chosenFormat.replace("yyyy", "yy"),
                "yyyy/M/d", "d.M.yyyy", "d.M.yy");
        for (String format : formats) {
            try {
                return LocalDate.parse(date, strictFormat(format));
            } catch (DateTimeParseException e) {
                // not this format, try the next one
            }
        }
        throw new IllegalArgumentException("'" + cleanText(value) + "' is not a valid date");
    }

    // trim time, keep only date
    private String removeTime(String date) {
        if (date.contains(" ")) {
            date = date.substring(0, date.indexOf(" "));
        }
        if (date.contains("T")) {
            date = date.substring(0, date.indexOf("T"));
        }
        return date;
    }

    // 31/02 is an error, not 28 February
    // strict dates need "u" for the year instead of "y"
    private DateTimeFormatter strictFormat(String format) {
        return DateTimeFormatter.ofPattern(format.replace("y", "u"))
                .withResolverStyle(ResolverStyle.STRICT);
    }

    // "€40,00" -> "40.00", "1.234,50 лв." -> "1234.50", "(25.00)" -> "-25.00"
    public String cleanAmount(String value) {
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("amount is missing");
        }
        String amount = removeCurrency(value);
        if (!amount.matches(AMOUNT_PATTERN)) {
            throw new IllegalArgumentException("'" + cleanText(value) + "' is not a valid amount");
        }

        // a separator before 3 digits is for thousands, so we remove it
        // if there is one left, it's for the decimals
        amount = amount.replaceAll("[.,](?=\\d{3})", "").replace(",", ".");

        BigDecimal result = new BigDecimal(amount).setScale(2);
        if (result.abs().compareTo(MAX_AMOUNT) > 0) {
            throw new IllegalArgumentException("'" + cleanText(value) + "' is too big");
        }
        return result.toPlainString();
    }

    // removes spaces and the currency, and writes the minus in one way
    private String removeCurrency(String value) {
        String amount = value.toLowerCase()
                .replaceAll("\\s", "")
                .replaceAll("€|\\$|£|euro|eur|usd|bgn|лв\\.?", "")
                .replace("−", "-");   // a longer minus that some programs use
        // accountants write -25 as (25)
        if (amount.startsWith("(") && amount.endsWith(")")) {
            amount = "-" + amount.substring(1, amount.length() - 1);
        }
        return amount;
    }

    // " Maria.Ivanova@Gmail.com " -> "maria.ivanova@gmail.com"
    // "" if it's not a valid email
    public String cleanEmail(String value) {
        String email = value.trim().toLowerCase();
        if (email.length() > MAX_TEXT_LENGTH || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "";
        }
        return email;
    }

    // "0888 123 456" -> "+359888123456"
    // "" if it's not a valid phone number
    public String cleanPhone(String value) {
        // remove spaces, dashes, brackets, dots, slashes and apostrophes
        String phone = addCountryCode(value.replaceAll("[\\s\\-()./']", ""));
        // a plus and 8 to 15 digits
        if (!phone.matches("\\+\\d{8,15}")) {
            return "";
        }
        return phone;
    }

    private String addCountryCode(String phone) {
        if (phone.startsWith("00")) {
            phone = "+" + phone.substring(2);
        }
        if (phone.startsWith("+3590")) {            // +359 (0) 888 123 456
            return DEFAULT_COUNTRY_CODE + phone.substring(5);
        }
        if (phone.startsWith("0")) {                // 0888 123 456
            return DEFAULT_COUNTRY_CODE + phone.substring(1);
        }
        if (phone.matches("359\\d{8,9}")) {         // 359 888 123 456
            return "+" + phone;
        }
        if (phone.matches("[89]\\d{8}")) {          // 888 123 456 (Excel removes the first 0)
            return DEFAULT_COUNTRY_CODE + phone;
        }
        return phone;
    }

    // "  IVANOVA,   Maria " -> "Maria IVANOVA"
    public String cleanName(String value) {
        String name = value.trim().replaceAll("\\s+", " ");
        if (name.contains(",")) {
            String[] parts = name.split(",", 2);
            name = (parts[1].trim() + " " + parts[0].trim()).trim();
        }
        return cleanText(name);
    }

    // for channel, campaign, source, order id
    // just remove extra spaces and cut very long text
    public String cleanText(String value) {
        String text = value.trim();
        if (text.length() > MAX_TEXT_LENGTH) {
            return text.substring(0, MAX_TEXT_LENGTH).trim();
        }
        return text;
    }
}