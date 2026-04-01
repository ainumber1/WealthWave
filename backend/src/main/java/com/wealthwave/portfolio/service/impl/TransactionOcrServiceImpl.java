package com.wealthwave.portfolio.service.impl;

import com.wealthwave.portfolio.common.BusinessException;
import com.wealthwave.portfolio.dto.TransactionOcrResultView;
import com.wealthwave.portfolio.service.TransactionOcrService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TransactionOcrServiceImpl implements TransactionOcrService {

    private static final List<Pattern> TICKER_PATTERNS = List.of(
            Pattern.compile("^\\s*([A-Za-z]{3,16})\\s+(buy|sell)\\s+[0-9]+(?:\\.[0-9]+)?", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE),
            Pattern.compile("(?:ticker|symbol|asset)\\s*[:\\-]?\\s*([A-Z]{1,8})", Pattern.CASE_INSENSITIVE),
            Pattern.compile("\\b([A-Za-z]{2,16})\\b")
    );
    private static final List<Pattern> TYPE_PATTERNS = List.of(
            Pattern.compile("^\\s*[A-Za-z]{3,16}\\s+(BUY|SELL)\\s+[0-9]+(?:\\.[0-9]+)?", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE),
            Pattern.compile("\\b(BUY|SELL)\\b", Pattern.CASE_INSENSITIVE),
            Pattern.compile("(?:side|order type)\\s*[:\\-]?\\s*(BUY|SELL)", Pattern.CASE_INSENSITIVE)
    );
    private static final List<Pattern> QUANTITY_PATTERNS = List.of(
            Pattern.compile("^\\s*[A-Za-z]{3,16}\\s+(?:buy|sell)\\s+([0-9]+(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE),
            Pattern.compile("(?:quantity|qty|filled)\\s*[:\\-]?\\s*([0-9]+(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*(?:shares|units)")
    );
    private static final List<Pattern> PRICE_PATTERNS = List.of(
            Pattern.compile("([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)\\s*[—\\-→>]+\\s*([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)"),
            Pattern.compile("(?:price|avg fill price|filled price|execution price)\\s*[:\\-]?\\s*\\$?([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE),
            Pattern.compile("@\\s*\\$?([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)")
    );
    private static final List<Pattern> FEE_PATTERNS = List.of(
            Pattern.compile("(?:fee|commission)\\s*[:\\-]?\\s*\\$?([0-9]+(?:,[0-9]{3})*(?:\\.[0-9]+)?)", Pattern.CASE_INSENSITIVE)
    );
    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm[:ss]"),
            DateTimeFormatter.ofPattern("MMM d, yyyy h:mm a", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM d, yyyy h:mm a", Locale.ENGLISH)
    );

    @Override
    public TransactionOcrResultView parseTradeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Image file is required");
        }

        try {
            Path tempInput = Files.createTempFile("trade-ocr-", getFileSuffix(file.getOriginalFilename()));
            Path tempOutputBase = Files.createTempFile("trade-ocr-out-", "");
            Files.write(tempInput, file.getBytes());

            Process process = new ProcessBuilder("tesseract", tempInput.toString(), tempOutputBase.toString(), "--psm", "6")
                    .redirectErrorStream(true)
                    .start();

            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new BusinessException("OCR failed: " + output);
            }

            Path textFile = Path.of(tempOutputBase + ".txt");
            String rawText = Files.readString(textFile, StandardCharsets.UTF_8).trim();

            Files.deleteIfExists(tempInput);
            Files.deleteIfExists(textFile);
            Files.deleteIfExists(tempOutputBase);

            if (rawText.isBlank()) {
                throw new BusinessException("No readable trade details were found in the image");
            }

            String normalizedType = extractPattern(rawText, TYPE_PATTERNS).orElse("BUY").toUpperCase(Locale.ROOT);

            return TransactionOcrResultView.builder()
                    .ticker(extractTicker(rawText))
                    .type(normalizedType)
                    .quantity(extractDecimal(rawText, QUANTITY_PATTERNS))
                    .price(extractPrice(rawText, normalizedType))
                    .fee(extractDecimal(rawText, FEE_PATTERNS, BigDecimal.ZERO))
                    .tradeTime(extractTradeTime(rawText, normalizedType))
                    .rawText(rawText)
                    .build();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new BusinessException("Image parsing was interrupted");
        } catch (IOException exception) {
            throw new BusinessException("Unable to process the uploaded image");
        }
    }

    private String extractTicker(String rawText) {
        return extractPattern(rawText, TICKER_PATTERNS)
                .orElseThrow(() -> new BusinessException("Unable to identify a ticker from the uploaded image"))
                .toUpperCase(Locale.ROOT);
    }

    private Optional<String> extractPattern(String rawText, List<Pattern> patterns) {
        for (Pattern pattern : patterns) {
            Matcher matcher = pattern.matcher(rawText);
            if (matcher.find()) {
                return Optional.ofNullable(matcher.group(1));
            }
        }
        return Optional.empty();
    }

    private BigDecimal extractDecimal(String rawText, List<Pattern> patterns) {
        return extractDecimal(rawText, patterns, null);
    }

    private BigDecimal extractDecimal(String rawText, List<Pattern> patterns, BigDecimal fallback) {
        Optional<String> match = extractPattern(rawText, patterns);
        if (match.isEmpty()) {
            if (fallback != null) {
                return fallback;
            }
            throw new BusinessException("Unable to extract a required numeric field from the uploaded image");
        }
        return new BigDecimal(match.get().replace(",", ""));
    }

    private BigDecimal extractPrice(String rawText, String type) {
        Matcher rangeMatcher = PRICE_PATTERNS.get(0).matcher(rawText);
        if (rangeMatcher.find()) {
            String openingPrice = rangeMatcher.group(1).replace(",", "");
            String closingPrice = rangeMatcher.group(2).replace(",", "");
            return new BigDecimal("SELL".equalsIgnoreCase(type) ? closingPrice : openingPrice);
        }
        return extractDecimal(rawText, PRICE_PATTERNS.subList(1, PRICE_PATTERNS.size()));
    }

    private LocalDateTime extractTradeTime(String rawText, String type) {
        Matcher rangeMatcher = Pattern.compile(
                "(\\d{4}[./-]\\d{2}[./-]\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})\\s*[—\\-→>]+\\s*(\\d{4}[./-]\\d{2}[./-]\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})"
        ).matcher(rawText);
        if (rangeMatcher.find()) {
            return parseDateTime("SELL".equalsIgnoreCase(type) ? rangeMatcher.group(2) : rangeMatcher.group(1));
        }

        Pattern[] patterns = new Pattern[] {
                Pattern.compile("(\\d{4}[.]\\d{2}[.]\\d{2}\\s+\\d{2}:\\d{2}:\\d{2})"),
                Pattern.compile("(\\d{4}[-/]\\d{2}[-/]\\d{2}\\s+\\d{2}:\\d{2}(?::\\d{2})?)"),
                Pattern.compile("(\\d{1,2}/\\d{1,2}/\\d{4}\\s+\\d{1,2}:\\d{2}(?::\\d{2})?)"),
                Pattern.compile("((?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{1,2},\\s+\\d{4}\\s+\\d{1,2}:\\d{2}\\s*[AP]M)", Pattern.CASE_INSENSITIVE)
        };

        for (Pattern pattern : patterns) {
          Matcher matcher = pattern.matcher(rawText);
          if (matcher.find()) {
              return parseDateTime(matcher.group(1));
          }
        }

        return LocalDateTime.now();
    }

    private LocalDateTime parseDateTime(String value) {
        String normalized = value.replaceAll("\\s+", " ").trim();
        for (DateTimeFormatter formatter : DATE_FORMATTERS) {
            try {
                return LocalDateTime.parse(normalized, formatter);
            } catch (DateTimeParseException ignored) {
            }
        }
        return LocalDateTime.now();
    }

    private String getFileSuffix(String filename) {
        if (filename == null || !filename.contains(".")) {
            return ".png";
        }
        return filename.substring(filename.lastIndexOf('.'));
    }
}
