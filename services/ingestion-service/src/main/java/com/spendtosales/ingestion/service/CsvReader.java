package com.spendtosales.ingestion.service;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// turns the bytes of a CSV file into column names and rows
@Component
public class CsvReader {

    // the column names and all rows of a file
    public record CsvContent(List<String> headers, List<CsvRow> rows) {
    }

    // number = the row number the owner sees in Excel
    public record CsvRow(int number, Map<String, String> values) {
    }

    public CsvContent read(byte[] bytes) {
        String text = decode(bytes);
        // a real text file never has this character, but an Excel file does
        if (text.contains("\0")) {
            throw badRequest("This is not a CSV file. In Excel, choose Save as and then CSV");
        }

        List<CSVRecord> lines = parse(text);
        int headerIndex = findHeader(lines);
        List<String> headers = readHeaders(lines.get(headerIndex));
        List<CsvRow> rows = readRows(lines, headerIndex, headers);
        return new CsvContent(headers, rows);
    }

    // programs save text in different encodings, so we find the right one
    private String decode(byte[] bytes) {
        if (isUtf16(bytes)) {
            return new String(bytes, StandardCharsets.UTF_16);
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        // this character means "could not read it", so the file is not UTF-8
        // Excel on a Bulgarian Windows uses windows-1251
        if (text.contains("\uFFFD")) {
            return new String(bytes, Charset.forName("windows-1251"));
        }
        // Excel sometimes puts an invisible character at the start of the file
        return text.replace("\uFEFF", "");
    }

    // UTF-16 files start with the bytes FF FE or FE FF
    private boolean isUtf16(byte[] bytes) {
        if (bytes.length < 2) {
            return false;
        }
        int first = bytes[0] & 0xFF;
        int second = bytes[1] & 0xFF;
        return (first == 0xFF && second == 0xFE) || (first == 0xFE && second == 0xFF);
    }

    private List<CSVRecord> parse(String text) {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(detectDelimiter(text))
                .setIgnoreEmptyLines(false)  // keep them, so the row numbers are the same as in Excel
                .get();
        try (CSVParser parser = CSVParser.parse(text, format)) {
            return parser.getRecords();
        } catch (Exception e) {
            throw badRequest("Could not read the file as CSV: " + e.getMessage());
        }
    }

    // the separator that is in the most lines
    // the comma is last, because it's also used in amounts like 40,00
    private char detectDelimiter(String text) {
        char best = ',';
        long mostLines = 0;
        for (char delimiter : new char[]{';', '\t', ','}) {
            long lines = text.lines().filter(line -> line.indexOf(delimiter) >= 0).count();
            if (lines > mostLines) {
                best = delimiter;
                mostLines = lines;
            }
        }
        return best;
    }

    // some files start with a title or empty lines
    // the column names are the first line with at least 2 filled cells
    private int findHeader(List<CSVRecord> lines) {
        for (int i = 0; i < lines.size(); i++) {
            if (countFilled(lines.get(i)) >= 2) {
                return i;
            }
        }
        throw badRequest("The file needs at least 2 columns");
    }

    private int countFilled(CSVRecord line) {
        int filled = 0;
        for (String cell : line) {
            if (!clean(cell).isEmpty()) {
                filled++;
            }
        }
        return filled;
    }

    private List<String> readHeaders(CSVRecord line) {
        List<String> headers = new ArrayList<>();
        for (String cell : line) {
            String name = clean(cell);
            // a column without a name gets its number
            headers.add(name.isEmpty() ? "Column " + (headers.size() + 1) : name);
        }
        // two columns with the same name would overwrite each other
        if (new HashSet<>(headers).size() != headers.size()) {
            throw badRequest("Every column must have a different name");
        }
        return headers;
    }

    // all lines after the column names, without the empty ones
    private List<CsvRow> readRows(List<CSVRecord> lines, int headerIndex, List<String> headers) {
        List<CsvRow> rows = new ArrayList<>();
        for (int i = headerIndex + 1; i < lines.size(); i++) {
            if (countFilled(lines.get(i)) > 0) {
                rows.add(new CsvRow(i + 1, readValues(lines.get(i), headers)));
            }
        }
        if (rows.isEmpty()) {
            throw badRequest("The file has no rows");
        }
        return rows;
    }

    // column name -> value
    private Map<String, String> readValues(CSVRecord line, List<String> headers) {
        Map<String, String> values = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            // a short line has no value for the last columns
            values.put(headers.get(i), i < line.size() ? line.get(i) : "");
        }
        return values;
    }

    // Excel sometimes uses special spaces, so we make them normal
    private String clean(String cell) {
        return cell.replaceAll("[\\u00A0\\u202F]", " ").trim();
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}