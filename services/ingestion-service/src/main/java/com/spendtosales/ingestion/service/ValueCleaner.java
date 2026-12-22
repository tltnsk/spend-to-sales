package com.spendtosales.ingestion.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

// cleans messy formats
@Component
public class ValueCleaner {
    // country code for Bulgaria
    private static final String DEFAULT_COUNTRY_CODE = "+359";

    // "03/09/2026", "2026-09-05" or "07.09.2026" -> "2026-09-03"
    public String cleanDate(String value, String dateFormat) {
        String date = value.trim();
        if (date.isEmpty()) {
            throw new IllegalArgumentException("date is missing");
        }
        // ignore the time: "03/09/2026 14:30" -> "03/09/2026"
        if (date.contains(" ")) {
            date = date.substring(0, date.indexOf(" "));
        }
        if (date.contains("T")) {
            date = date.substring(0, date.indexOf("T"));
        }

        // first the format the owner chose
        // then two formats that can't be mixed up
        List<String> formats = List.of(dateFormat, "yyyy-M-d", "d.M.yyyy");
        for (String format : formats) {
            try {
                return LocalDate.parse(date, DateTimeFormatter.ofPattern(format)).toString();
            } catch (DateTimeParseException e) {
                // not this format, try the next one
            }
        }
        throw new IllegalArgumentException("'" + value.trim() + "' is not a valid date");
    }

    // "€40,00" -> "40.00", "1.234,50 €" -> "1234.50"
    public String cleanAmount(String value, String decimalSeparator) {
        if (value.trim().isEmpty()) {
            throw new IllegalArgumentException("amount is missing");
        }

        // keep only digits, separators and a minus sign
        String amount = value.replaceAll("[^0-9,.\\-]", "");

        if (decimalSeparator.equals(",")) {
            amount = amount.replace(".", "").replace(",", ".");  // 1.234,50 -> 1234.50
        } else {
            amount = amount.replace(",", "");                    // 1,234.50 -> 1234.50
        }

        try {
            return new BigDecimal(amount).setScale(2, RoundingMode.HALF_UP).toPlainString();
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + value.trim() + "' is not a valid amount");
        }
    }

    // " Maria.Ivanova@Gmail.com " -> "maria.ivanova@gmail.com"
    public String cleanEmail(String value) {
        String email = value.trim().toLowerCase();
        if (email.isEmpty()) {
            return "";
        }

        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("'" + value.trim() + "' is not a valid email");
        }
        return email;
    }

    // "0888 123 456" -> "+359888123456"
    public String cleanPhone(String value) {
        // remove spaces, dashes, brackets, dots and slashes
        String phone = value.replaceAll("[\\s\\-()./]", "");
        if (phone.isEmpty()) {
            return "";
        }
        if (phone.startsWith("00")) {
            phone = "+" + phone.substring(2);
        } else if (phone.startsWith("0")) {
            phone = DEFAULT_COUNTRY_CODE + phone.substring(1);
        }
        // a plus and 8 to 15 digits
        if (!phone.matches("\\+\\d{8,15}")) {
            throw new IllegalArgumentException("'" + value.trim() + "' is not a valid phone number");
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
        return name;
    }

    // for channel, campaign, source, order id
    // just remove extra spaces
    public String cleanText(String value) {
        return value.trim();
    }
}