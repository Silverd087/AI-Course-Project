package com.example.shop;

import com.example.shop.inventory.InventoryService;
import com.example.shop.model.Customer;
import com.example.shop.model.Money;
import com.example.shop.model.Order;
import com.example.shop.model.OrderLine;
import com.example.shop.model.Product;
import com.example.shop.pricing.DiscountPolicy;
import com.example.shop.pricing.LoyaltyDiscount;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class OrderProcessor {

    private static final Logger LOG = Logger.getLogger(OrderProcessor.class.getName());

    public InventoryService inventory;
    public DiscountPolicy discountPolicy;
    public Map<String, Order> orders = new HashMap<>();
    public Map<String, List<String>> emailsSent = new HashMap<>();
    public Map<String, BigDecimal> taxRates = new HashMap<>();
    public Map<String, BigDecimal> shippingRates = new HashMap<>();
    public Map<String, Integer> failedPayments = new ConcurrentHashMap<>();
    public Map<String, String> trackingNumbers = new HashMap<>();
    public Map<String, Money> refunds = new LinkedHashMap<>();
    public Set<String> blockedCustomers = new HashSet<>();
    public Set<String> fraudCountries = new HashSet<>();
    public List<String> auditLog = new ArrayList<>();
    public String reportDirectory = "/tmp/reports";
    public boolean holidayMode;
    public boolean expressEnabled = true;
    public int maxRetries = 3;
    public int counter;
    public double lastExchangeRate = 1.0;
    public LocalDateTime lastRun;

    public OrderProcessor(InventoryService inventory) {
        this.inventory = inventory;
        this.discountPolicy = new LoyaltyDiscount(new BigDecimal("0.05"));
        taxRates.put("DE", new BigDecimal("0.19"));
        taxRates.put("FR", new BigDecimal("0.20"));
        taxRates.put("TN", new BigDecimal("0.19"));
        taxRates.put("US", new BigDecimal("0.07"));
        shippingRates.put("DE", new BigDecimal("4.90"));
        shippingRates.put("FR", new BigDecimal("6.90"));
        shippingRates.put("TN", new BigDecimal("12.50"));
        shippingRates.put("US", new BigDecimal("19.90"));
        fraudCountries.add("XX");
    }

    public String process(Order order, String paymentMethod, String cardNumber, String coupon, boolean express, boolean giftWrap) {
        counter++;
        lastRun = LocalDateTime.now();
        auditLog.add("process " + order.getId() + " at " + lastRun);
        if (order == null || order.getLines().isEmpty()) {
            return "EMPTY";
        }
        Customer c = order.getCustomer();
        if (blockedCustomers.contains(c.getId())) {
            sendEmail(c, "Your order was rejected", "Please contact support.");
            return "BLOCKED";
        }
        if (fraudCountries.contains(c.getCountry())) {
            blockedCustomers.add(c.getId());
            auditLog.add("fraud " + c.getId());
            return "FRAUD";
        }
        if (!inventory.reserve(order.getLines())) {
            for (OrderLine line : order.getLines()) {
                if (inventory.available(line.getProduct().getSku()) < line.getQuantity()) {
                    if (line.getQuantity() > 10) {
                        sendEmail(c, "Large order delayed", "We are restocking " + line.getProduct().getName());
                    } else {
                        sendEmail(c, "Item out of stock", line.getProduct().getName() + " is out of stock");
                    }
                }
            }
            return "OUT_OF_STOCK";
        }
        Money subtotal = order.subtotal();
        Money discount = discountPolicy.discountFor(order);
        if (coupon != null && !coupon.isEmpty()) {
            if (coupon.startsWith("SAVE")) {
                try {
                    int pct = Integer.parseInt(coupon.substring(4));
                    if (pct > 0 && pct <= 50) {
                        discount = discount.plus(subtotal.times(BigDecimal.valueOf(pct).divide(BigDecimal.valueOf(100))));
                    } else if (pct > 50) {
                        auditLog.add("suspicious coupon " + coupon);
                    }
                } catch (NumberFormatException e) {
                    LOG.log(Level.WARNING, "bad coupon " + coupon, e);
                }
            } else if (coupon.equals("FREESHIP")) {
                express = false;
            } else if (coupon.equals("WEEKEND") && isWeekend(LocalDate.now())) {
                discount = discount.plus(subtotal.times(new BigDecimal("0.10")));
            } else if (holidayMode && coupon.equals("HOLIDAY")) {
                discount = discount.plus(subtotal.times(new BigDecimal("0.15")));
            }
        }
        Money afterDiscount = new Money(subtotal.getAmount().subtract(discount.getAmount()), subtotal.getCurrency());
        if (afterDiscount.getAmount().signum() < 0) {
            afterDiscount = Money.ZERO;
        }
        Money tax = calculateTax(afterDiscount, c.getCountry());
        Money shipping = calculateShipping(order, c.getCountry(), express, coupon);
        if (giftWrap) {
            shipping = shipping.plus(new Money(new BigDecimal("2.50"), "EUR"));
        }
        Money total = afterDiscount.plus(tax).plus(shipping);
        boolean paid = false;
        int attempts = 0;
        while (!paid && attempts < maxRetries) {
            attempts++;
            paid = charge(paymentMethod, cardNumber, total, c);
            if (!paid) {
                failedPayments.merge(c.getId(), 1, Integer::sum);
                if (failedPayments.get(c.getId()) > 5) {
                    blockedCustomers.add(c.getId());
                    sendEmail(c, "Account locked", "Too many failed payments");
                    return "LOCKED";
                }
            }
        }
        if (!paid) {
            releaseStock(order);
            sendEmail(c, "Payment failed", "We could not charge your " + paymentMethod);
            return "PAYMENT_FAILED";
        }
        order.setStatus(Order.Status.PAID);
        orders.put(order.getId(), order);
        String tracking = createShipment(order, express);
        trackingNumbers.put(order.getId(), tracking);
        sendEmail(c, "Order confirmed", buildConfirmation(order, subtotal, discount, tax, shipping, total, tracking));
        if (c.isLoyaltyMember()) {
            int points = total.getAmount().intValue();
            if (holidayMode) {
                points = points * 2;
            }
            auditLog.add("points " + c.getId() + " " + points);
        }
        writeReportLine(order, total);
        return "OK:" + tracking;
    }

    public Money calculateTax(Money amount, String country) {
        BigDecimal rate = taxRates.get(country);
        if (rate == null) {
            if (country.startsWith("E")) {
                rate = new BigDecimal("0.21");
            } else {
                rate = BigDecimal.ZERO;
            }
        }
        return amount.times(rate);
    }

    public Money calculateShipping(Order order, String country, boolean express, String coupon) {
        if ("FREESHIP".equals(coupon)) {
            return Money.ZERO;
        }
        BigDecimal base = shippingRates.getOrDefault(country, new BigDecimal("25.00"));
        int items = 0;
        for (OrderLine line : order.getLines()) {
            items += line.getQuantity();
        }
        if (items > 20) {
            base = base.multiply(new BigDecimal("2"));
        } else if (items > 10) {
            base = base.multiply(new BigDecimal("1.5"));
        }
        if (express && expressEnabled) {
            if (country.equals("US")) {
                base = base.add(new BigDecimal("30"));
            } else {
                base = base.add(new BigDecimal("9.90"));
            }
        }
        if (order.subtotal().getAmount().compareTo(new BigDecimal("100")) > 0 && !express) {
            base = BigDecimal.ZERO;
        }
        return new Money(base, "EUR");
    }

    public boolean charge(String method, String card, Money total, Customer c) {
        if (method == null) {
            return false;
        }
        if (method.equals("CARD")) {
            if (card == null || card.length() < 12) {
                return false;
            }
            int sum = 0;
            boolean alt = false;
            for (int i = card.length() - 1; i >= 0; i--) {
                int n = card.charAt(i) - '0';
                if (alt) {
                    n *= 2;
                    if (n > 9) {
                        n -= 9;
                    }
                }
                sum += n;
                alt = !alt;
            }
            if (sum % 10 != 0) {
                return false;
            }
            auditLog.add("charged card " + card.substring(card.length() - 4) + " " + total);
            return true;
        } else if (method.equals("PAYPAL")) {
            auditLog.add("charged paypal " + c.getEmail() + " " + total);
            return true;
        } else if (method.equals("INVOICE")) {
            if (total.getAmount().compareTo(new BigDecimal("1000")) > 0) {
                return false;
            }
            if (!c.getCountry().equals("DE") && !c.getCountry().equals("FR")) {
                return false;
            }
            auditLog.add("invoice " + c.getId() + " " + total);
            return true;
        }
        return false;
    }

    public String createShipment(Order order, boolean express) {
        String prefix = express ? "EXP" : "STD";
        String tracking = prefix + "-" + order.getId() + "-" + DateTimeFormatter.ofPattern("yyyyMMddHHmm").format(LocalDateTime.now());
        order.setStatus(Order.Status.SHIPPED);
        auditLog.add("shipment " + tracking);
        return tracking;
    }

    public void releaseStock(Order order) {
        for (OrderLine line : order.getLines()) {
            String sku = line.getProduct().getSku();
            inventory.setStock(sku, inventory.available(sku) + line.getQuantity());
        }
    }

    public String cancel(String orderId, String reason) {
        Order order = orders.get(orderId);
        if (order == null) {
            return "NOT_FOUND";
        }
        if (order.getStatus() == Order.Status.CANCELLED) {
            return "ALREADY_CANCELLED";
        }
        if (order.getStatus() == Order.Status.SHIPPED) {
            if (reason != null && reason.contains("damaged")) {
                refunds.put(orderId, order.subtotal());
                sendEmail(order.getCustomer(), "Refund issued", "Sorry about the damaged item.");
                order.setStatus(Order.Status.CANCELLED);
                return "REFUNDED";
            }
            return "TOO_LATE";
        }
        releaseStock(order);
        refunds.put(orderId, order.subtotal());
        order.setStatus(Order.Status.CANCELLED);
        trackingNumbers.remove(orderId);
        sendEmail(order.getCustomer(), "Order cancelled", "Your order " + orderId + " was cancelled: " + reason);
        return "CANCELLED";
    }

    public void sendEmail(Customer c, String subject, String body) {
        List<String> sent = emailsSent.get(c.getEmail());
        if (sent == null) {
            sent = new ArrayList<>();
            emailsSent.put(c.getEmail(), sent);
        }
        if (sent.size() > 50) {
            sent.remove(0);
        }
        sent.add(subject + ": " + body);
        LOG.info("email to " + c.getEmail() + ": " + subject);
    }

    public String buildConfirmation(Order order, Money subtotal, Money discount, Money tax, Money shipping, Money total, String tracking) {
        StringBuilder sb = new StringBuilder();
        sb.append("Order ").append(order.getId()).append("\n");
        for (OrderLine line : order.getLines()) {
            Product p = line.getProduct();
            sb.append(line.getQuantity()).append(" x ").append(p.getName()).append(" @ ").append(p.getPrice()).append("\n");
        }
        sb.append("Subtotal: ").append(subtotal).append("\n");
        if (discount.getAmount().signum() > 0) {
            sb.append("Discount: -").append(discount).append("\n");
        }
        sb.append("Tax: ").append(tax).append("\n");
        sb.append("Shipping: ").append(shipping).append("\n");
        sb.append("Total: ").append(total).append("\n");
        sb.append("Tracking: ").append(tracking).append("\n");
        return sb.toString();
    }

    public void writeReportLine(Order order, Money total) {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(reportDirectory + "/orders.csv", true))) {
            w.write(order.getId() + "," + order.getCustomer().getId() + "," + total.getAmount() + "," + LocalDate.now());
            w.newLine();
        } catch (IOException e) {
            LOG.log(Level.SEVERE, "could not write report", e);
            auditLog.add("report failed " + order.getId());
        }
    }

    public Map<String, Money> revenueByCountry() {
        Map<String, Money> result = new HashMap<>();
        for (Order o : orders.values()) {
            if (o.getStatus() == Order.Status.CANCELLED) {
                continue;
            }
            String country = o.getCustomer().getCountry();
            Money current = result.get(country);
            if (current == null) {
                result.put(country, o.subtotal());
            } else {
                result.put(country, current.plus(o.subtotal()));
            }
        }
        return result;
    }

    public List<Customer> topCustomers(int n) {
        Map<Customer, BigDecimal> totals = new HashMap<>();
        for (Order o : orders.values()) {
            if (o.getStatus() != Order.Status.CANCELLED) {
                totals.merge(o.getCustomer(), o.subtotal().getAmount(), BigDecimal::add);
            }
        }
        List<Map.Entry<Customer, BigDecimal>> entries = new ArrayList<>(totals.entrySet());
        entries.sort(Map.Entry.<Customer, BigDecimal>comparingByValue(Comparator.reverseOrder()));
        List<Customer> result = new ArrayList<>();
        for (int i = 0; i < Math.min(n, entries.size()); i++) {
            result.add(entries.get(i).getKey());
        }
        return result;
    }

    public void purgeOldAudit(int keep) {
        if (auditLog.size() <= keep) {
            return;
        }
        Iterator<String> it = auditLog.iterator();
        int toRemove = auditLog.size() - keep;
        while (it.hasNext() && toRemove > 0) {
            String entry = it.next();
            if (!entry.startsWith("fraud")) {
                it.remove();
                toRemove--;
            }
        }
    }

    public Money convert(Money amount, String currency, double rate) {
        lastExchangeRate = rate;
        if (currency.equals(amount.getCurrency())) {
            return amount;
        }
        return new Money(amount.getAmount().multiply(BigDecimal.valueOf(rate)).setScale(2, RoundingMode.HALF_UP), currency);
    }

    public boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }

    public List<String> getAuditLog() {
        return Collections.unmodifiableList(auditLog);
    }

    public int getCounter() {
        return counter;
    }

    public void setHolidayMode(boolean holidayMode) {
        this.holidayMode = holidayMode;
    }

    public void setExpressEnabled(boolean expressEnabled) {
        this.expressEnabled = expressEnabled;
    }

    public void setReportDirectory(String reportDirectory) {
        this.reportDirectory = reportDirectory;
    }

    public void setMaxRetries(int maxRetries) {
        this.maxRetries = maxRetries;
    }
}
