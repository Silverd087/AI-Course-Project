package com.example.shop.reporting;

import com.example.shop.model.Customer;
import com.example.shop.model.Money;
import com.example.shop.model.Order;
import com.example.shop.model.OrderLine;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Builds sales reports (daily, weekly, monthly) and exports them as CSV, JSON or HTML.
 *
 * <p>Each report aggregates revenue per country, per product and per customer, and can
 * apply a currency conversion before export.
 */
public class ReportService {

    /** Default output folder for exported reports. */
    public static final String DEFAULT_OUTPUT = "reports";

    private final List<Order> orders = new ArrayList<>();
    private String outputDirectory = DEFAULT_OUTPUT;
    private String currency = "EUR";
    private BigDecimal exchangeRate = BigDecimal.ONE;
    private boolean includeCancelled;
    private boolean includeTax = true;
    private BigDecimal taxRate = new BigDecimal("0.19");
    private int topProducts = 10;
    private int topCustomers = 10;
    private String title = "Sales report";
    private String author = "shop";
    private DateTimeFormatter dateFormat = DateTimeFormatter.ISO_LOCAL_DATE;

    /**
     * Registers an order so it is included in the next report.
     *
     * @param order the order to include
     */
    public void addOrder(Order order) {
        orders.add(order);
    }

    /**
     * Builds and exports the daily report as CSV.
     *
     * @param day the day to report on
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportDailyCsv(LocalDate day) throws IOException {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        Map<String, BigDecimal> byCustomer = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                byCustomer.merge(order.getCustomer().getId(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/daily-" + day.format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("section,key,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
                writer.write("country," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write("product," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byCustomer.entrySet()) {
                writer.write("customer," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total,," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Builds and exports the weekly report as CSV.
     *
     * @param weekStart the first day of the week
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportWeeklyCsv(LocalDate weekStart) throws IOException {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        Map<String, BigDecimal> byCustomer = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                byCustomer.merge(order.getCustomer().getId(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/weekly-" + weekStart.format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("section,key,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
                writer.write("country," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write("product," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byCustomer.entrySet()) {
                writer.write("customer," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total,," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Builds and exports the monthly report as CSV.
     *
     * @param month any day in the month
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportMonthlyCsv(LocalDate month) throws IOException {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        Map<String, BigDecimal> byCustomer = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                byCustomer.merge(order.getCustomer().getId(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/monthly-" + month.withDayOfMonth(1).format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("section,key,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
                writer.write("country," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write("product," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            for (Map.Entry<String, BigDecimal> e : byCustomer.entrySet()) {
                writer.write("customer," + e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total,," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Builds the daily report as a JSON document.
     *
     * @param day the day to report on
     * @return the JSON text
     */
    public String dailyJson(LocalDate day) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder json = new StringBuilder();
        json.append("{\"title\":\"").append(title).append("\",");
        json.append("\"date\":\"").append(day.format(dateFormat)).append("\",");
        json.append("\"currency\":\"").append(currency).append("\",");
        json.append("\"countries\":{");
        appendJsonMap(json, byCountry);
        json.append("},\"products\":{");
        appendJsonMap(json, byProduct);
        json.append("},\"total\":").append(total).append("}");
        return json.toString();
    }

    /**
     * Builds the weekly report as a JSON document.
     *
     * @param weekStart the first day of the week
     * @return the JSON text
     */
    public String weeklyJson(LocalDate weekStart) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder json = new StringBuilder();
        json.append("{\"title\":\"").append(title).append("\",");
        json.append("\"week\":\"").append(weekStart.format(dateFormat)).append("\",");
        json.append("\"currency\":\"").append(currency).append("\",");
        json.append("\"countries\":{");
        appendJsonMap(json, byCountry);
        json.append("},\"products\":{");
        appendJsonMap(json, byProduct);
        json.append("},\"total\":").append(total).append("}");
        return json.toString();
    }

    /**
     * Builds the monthly report as a JSON document.
     *
     * @param month any day in the month
     * @return the JSON text
     */
    public String monthlyJson(LocalDate month) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder json = new StringBuilder();
        json.append("{\"title\":\"").append(title).append("\",");
        json.append("\"month\":\"").append(month.withDayOfMonth(1).format(dateFormat)).append("\",");
        json.append("\"currency\":\"").append(currency).append("\",");
        json.append("\"countries\":{");
        appendJsonMap(json, byCountry);
        json.append("},\"products\":{");
        appendJsonMap(json, byProduct);
        json.append("},\"total\":").append(total).append("}");
        return json.toString();
    }

    /**
     * Builds the weekly report as an HTML table.
     *
     * @param weekStart the first day of the week
     * @return the HTML text
     */
    public String weeklyHtml(LocalDate weekStart) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder html = new StringBuilder();
        html.append("<h1>").append(title).append(" week of ").append(weekStart.format(dateFormat)).append("</h1>");
        html.append("<p>Author: ").append(author).append("</p><table>");
        for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
            html.append("<tr><td>").append(e.getKey()).append("</td><td>").append(e.getValue()).append("</td></tr>");
        }
        html.append("<tr><th>Total</th><th>").append(total).append(" ").append(currency).append("</th></tr></table>");
        return html.toString();
    }

    /**
     * Builds the daily report as an HTML table.
     *
     * @param day the day to report on
     * @return the HTML text
     */
    public String dailyHtml(LocalDate day) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder html = new StringBuilder();
        html.append("<h1>").append(title).append(" ").append(day.format(dateFormat)).append("</h1>");
        html.append("<p>Author: ").append(author).append("</p><table>");
        for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
            html.append("<tr><td>").append(e.getKey()).append("</td><td>").append(e.getValue()).append("</td></tr>");
        }
        html.append("<tr><th>Total</th><th>").append(total).append(" ").append(currency).append("</th></tr></table>");
        return html.toString();
    }

    /**
     * Builds the daily report as an XML document.
     *
     * @param day the day to report on
     * @return the XML text
     */
    public String dailyXml(LocalDate day) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder xml = new StringBuilder();
        xml.append("<report title=\"").append(title).append("\" period=\"daily\" start=\"")
            .append(day.format(dateFormat)).append("\" currency=\"").append(currency).append("\">");
        xml.append("<countries>");
        for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
            xml.append("<country code=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</country>");
        }
        xml.append("</countries><products>");
        for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
            xml.append("<product name=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</product>");
        }
        xml.append("</products><total>").append(total).append("</total></report>");
        return xml.toString();
    }

    /**
     * Builds the weekly report as an XML document.
     *
     * @param weekStart the first day of the week
     * @return the XML text
     */
    public String weeklyXml(LocalDate weekStart) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder xml = new StringBuilder();
        xml.append("<report title=\"").append(title).append("\" period=\"weekly\" start=\"")
            .append(weekStart.format(dateFormat)).append("\" currency=\"").append(currency).append("\">");
        xml.append("<countries>");
        for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
            xml.append("<country code=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</country>");
        }
        xml.append("</countries><products>");
        for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
            xml.append("<product name=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</product>");
        }
        xml.append("</products><total>").append(total).append("</total></report>");
        return xml.toString();
    }

    /**
     * Builds the monthly report as an XML document.
     *
     * @param month any day in the month
     * @return the XML text
     */
    public String monthlyXml(LocalDate month) {
        Map<String, BigDecimal> byCountry = new TreeMap<>();
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byCountry.merge(order.getCustomer().getCountry(), amount, BigDecimal::add);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        StringBuilder xml = new StringBuilder();
        xml.append("<report title=\"").append(title).append("\" period=\"monthly\" start=\"")
            .append(month.withDayOfMonth(1).format(dateFormat)).append("\" currency=\"").append(currency).append("\">");
        xml.append("<countries>");
        for (Map.Entry<String, BigDecimal> e : byCountry.entrySet()) {
            xml.append("<country code=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</country>");
        }
        xml.append("</countries><products>");
        for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
            xml.append("<product name=\"").append(e.getKey()).append("\">").append(e.getValue()).append("</product>");
        }
        xml.append("</products><total>").append(total).append("</total></report>");
        return xml.toString();
    }

    /**
     * Exports the daily revenue of one country as CSV, one line per product.
     *
     * @param day the day to report on
     * @param country ISO 3166 country code
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportDailyCountryCsv(LocalDate day, String country) throws IOException {
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            if (!order.getCustomer().getCountry().equals(country)) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/daily-" + country + "-" + day.format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("product,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write(e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Exports the weekly revenue of one country as CSV, one line per product.
     *
     * @param weekStart the first day of the week
     * @param country ISO 3166 country code
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportWeeklyCountryCsv(LocalDate weekStart, String country) throws IOException {
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            if (!order.getCustomer().getCountry().equals(country)) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/weekly-" + country + "-" + weekStart.format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("product,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write(e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Exports the monthly revenue of one country as CSV, one line per product.
     *
     * @param month any day in the month
     * @param country ISO 3166 country code
     * @return the path of the written file
     * @throws IOException if the file cannot be written
     */
    public String exportMonthlyCountryCsv(LocalDate month, String country) throws IOException {
        Map<String, BigDecimal> byProduct = new TreeMap<>();
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            if (!order.getCustomer().getCountry().equals(country)) {
                continue;
            }
            for (OrderLine line : order.getLines()) {
                BigDecimal amount = line.total().getAmount().multiply(exchangeRate);
                if (includeTax) {
                    amount = amount.add(amount.multiply(taxRate));
                }
                amount = amount.setScale(2, RoundingMode.HALF_UP);
                byProduct.merge(line.getProduct().getName(), amount, BigDecimal::add);
                total = total.add(amount);
            }
        }
        String file = outputDirectory + "/monthly-" + country + "-" + month.withDayOfMonth(1).format(dateFormat) + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("product,amount," + currency);
            writer.newLine();
            for (Map.Entry<String, BigDecimal> e : byProduct.entrySet()) {
                writer.write(e.getKey() + "," + e.getValue());
                writer.newLine();
            }
            writer.write("total," + total);
            writer.newLine();
        }
        return file;
    }

    /**
     * Returns the customers with the highest revenue.
     *
     * @return up to {@link #getTopCustomers()} customers, best first
     */
    public List<Customer> bestCustomers() {
        Map<Customer, BigDecimal> revenue = new HashMap<>();
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            revenue.merge(order.getCustomer(), order.subtotal().getAmount(), BigDecimal::add);
        }
        List<Map.Entry<Customer, BigDecimal>> entries = new ArrayList<>(revenue.entrySet());
        entries.sort((a, b) -> b.getValue().compareTo(a.getValue()));
        List<Customer> result = new ArrayList<>();
        for (int i = 0; i < Math.min(topCustomers, entries.size()); i++) {
            result.add(entries.get(i).getKey());
        }
        return result;
    }

    /**
     * Returns the total revenue of all included orders.
     *
     * @return the revenue in the report currency
     */
    public Money totalRevenue() {
        BigDecimal total = BigDecimal.ZERO;
        for (Order order : orders) {
            if (!includeCancelled && order.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            total = total.add(order.subtotal().getAmount().multiply(exchangeRate));
        }
        return new Money(total, currency);
    }

    private void appendJsonMap(StringBuilder json, Map<String, BigDecimal> values) {
        boolean first = true;
        for (Map.Entry<String, BigDecimal> e : values.entrySet()) {
            if (!first) {
                json.append(",");
            }
            json.append("\"").append(e.getKey()).append("\":").append(e.getValue());
            first = false;
        }
    }

    /** @return the folder reports are written to */
    public String getOutputDirectory() {
        return outputDirectory;
    }

    /** @param outputDirectory the folder reports are written to */
    public void setOutputDirectory(String outputDirectory) {
        this.outputDirectory = outputDirectory;
    }

    /** @return the report currency */
    public String getCurrency() {
        return currency;
    }

    /** @param currency the report currency */
    public void setCurrency(String currency) {
        this.currency = currency;
    }

    /** @return the rate from EUR to the report currency */
    public BigDecimal getExchangeRate() {
        return exchangeRate;
    }

    /** @param exchangeRate the rate from EUR to the report currency */
    public void setExchangeRate(BigDecimal exchangeRate) {
        this.exchangeRate = exchangeRate;
    }

    /** @return whether cancelled orders are included */
    public boolean isIncludeCancelled() {
        return includeCancelled;
    }

    /** @param includeCancelled whether cancelled orders are included */
    public void setIncludeCancelled(boolean includeCancelled) {
        this.includeCancelled = includeCancelled;
    }

    /** @return whether amounts include tax */
    public boolean isIncludeTax() {
        return includeTax;
    }

    /** @param includeTax whether amounts include tax */
    public void setIncludeTax(boolean includeTax) {
        this.includeTax = includeTax;
    }

    /** @return the tax rate applied when tax is included */
    public BigDecimal getTaxRate() {
        return taxRate;
    }

    /** @param taxRate the tax rate applied when tax is included */
    public void setTaxRate(BigDecimal taxRate) {
        this.taxRate = taxRate;
    }

    /** @return how many products the report lists */
    public int getTopProducts() {
        return topProducts;
    }

    /** @param topProducts how many products the report lists */
    public void setTopProducts(int topProducts) {
        this.topProducts = topProducts;
    }

    /** @return how many customers the report lists */
    public int getTopCustomers() {
        return topCustomers;
    }

    /** @param topCustomers how many customers the report lists */
    public void setTopCustomers(int topCustomers) {
        this.topCustomers = topCustomers;
    }

    /** @return the report title */
    public String getTitle() {
        return title;
    }

    /** @param title the report title */
    public void setTitle(String title) {
        this.title = title;
    }

    /** @return the report author */
    public String getAuthor() {
        return author;
    }

    /** @param author the report author */
    public void setAuthor(String author) {
        this.author = author;
    }

    /** @return the date format used in file names and headers */
    public DateTimeFormatter getDateFormat() {
        return dateFormat;
    }

    /** @param dateFormat the date format used in file names and headers */
    public void setDateFormat(DateTimeFormatter dateFormat) {
        this.dateFormat = dateFormat;
    }
}
