package javaassignment;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class compaignAppMain {
    public static void main(String[] args) {
        System.out.println("=== Email Campaign Manager Demo ===\n");

        CampaignService service = new CampaignService();

        System.out.println("-- Adding Subscribers --");
        service.addSubscriber(new Subscriber("Alice", "alice@example.com", Set.of("prospect", "spring")));
        service.addSubscriber(new Subscriber("Bob", "bob@example.com", Set.of("customer", "vip")));
        service.addSubscriber(new Subscriber("Carol", "carol@example.com", Set.of("prospect")));
        service.addSubscriber(new Subscriber("Dave", "dave@example.com", Set.of("customer")));
        service.addSubscriber(new Subscriber("Eve", "eve@example.com", Set.of("unsubscribe_test")));

        service.printAllSubscribers();
        System.out.println();

        System.out.println("-- Creating Templates --");
        EmailTemplate promoTpl = service.createTemplate("Spring Promo", "Big Savings: {{discount}} off!",
                "Hi {{name}},\nUse code {{discount}} to save big this spring. Visit {{link}}");
        promoTpl.addPlaceholder("discount");
        promoTpl.addPlaceholder("link");

        EmailTemplate orderTpl = service.createTemplate("Order Receipt", "Your Order #{{orderId}}",
                "Hello {{name}},\nThanks for your purchase. Order ID: {{orderId}}.\nTotal: {{total}}");
        orderTpl.addPlaceholder("orderId");
        orderTpl.addPlaceholder("total");

        System.out.println(promoTpl.preview());
        System.out.println(orderTpl.preview());
        System.out.println();

        System.out.println("-- Creating Campaigns --");
        List<Subscriber> prospects = service.createAudience(Set.of("prospect"));
        Campaign promoCampaign = service.createCampaignPromotional("Spring Sale", promoTpl, prospects, LocalDateTime.now().plusSeconds(1), "SPRING50");

        List<Subscriber> customers = service.createAudience(Set.of("customer"));
        Campaign transactionalCampaign = service.createCampaignTransactional("Order Confirmations", orderTpl, customers);

        service.registerCampaign(promoCampaign);
        service.registerCampaign(transactionalCampaign);

        System.out.println("-- Scheduling Campaigns --");
        promoCampaign.schedule(); 
        transactionalCampaign.schedule(LocalDateTime.now().plusSeconds(2)); 
        promoCampaign.schedule(LocalDateTime.now().plusSeconds(5), "DAILY");

        System.out.println();
        System.out.println("-- Sending Campaigns Now (manual triggers for demo) --");
        System.out.println("Sending promotional campaign now:");
        service.sendCampaignNow(promoCampaign.getCampaignId());

        System.out.println("\nSending transactional campaign now (even though scheduled later; sendNow allowed):");
        service.sendCampaignNow(transactionalCampaign.getCampaignId());
        System.out.println();
        System.out.println("-- Updating Metrics (simulated events) --");
        service.updateMetricsOpen(promoCampaign.getCampaignId(), 3);
        service.updateMetricsClick(promoCampaign.getCampaignId(), 1);
        Subscriber maybe = prospects.get(0);
        System.out.println("Simulating unsubscribe by " + maybe.getEmail());
        service.unsubscribeSubscriber(maybe.getId());
        service.updateMetricsUnsubscribe(promoCampaign.getCampaignId(), 1);
        service.updateMetricsOpen(transactionalCampaign.getCampaignId(), 2);
        service.updateMetricsClick(transactionalCampaign.getCampaignId(), 1);

        System.out.println();
        System.out.println("-- Campaign Performance Reports --");
        service.reportAllCampaigns();
        System.out.println();
        System.out.println("-- Subscriber Growth / Status Report --");
        service.printSubscriberGrowthReport();

        System.out.println("\n=== Demo complete ===");
    }
}

class Subscriber {
    private static int NEXT_ID = 1;

    private final int id;
    private String name;
    private String email;
    private SubscriberStatus status;           
    private Set<String> tags;
    private LocalDateTime joinedAt;
    private int opensCount;
    private int clicksCount;

    public Subscriber(String name, String email, Set<String> tags) {
        this.id = NEXT_ID++;
        this.name = name;
        this.email = email;
        this.status = SubscriberStatus.ACTIVE;
        this.tags = new HashSet<>(tags == null ? Set.of() : tags);
        this.joinedAt = LocalDateTime.now();
        this.opensCount = 0;
        this.clicksCount = 0;
    }

  
    public int getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public SubscriberStatus getStatus() { return status; }

    public boolean isActive() { return status == SubscriberStatus.ACTIVE; }

    public void unsubscribe() {
        this.status = SubscriberStatus.UNSUBSCRIBED;
    }

    public void subscribe() {
        this.status = SubscriberStatus.ACTIVE;
    }

    public void addTag(String tag) {
        tags.add(tag);
    }

    public void removeTag(String tag) {
        tags.remove(tag);
    }

    public Set<String> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    public LocalDateTime getJoinedAt() { return joinedAt; }

    public void recordOpen() { opensCount++; }
    public void recordClick() { clicksCount++; }
    public int getOpensCount() { return opensCount; }
    public int getClicksCount() { return clicksCount; }

    @Override
    public String toString() {
        return String.format("Subscriber{id=%d, name=%s, email=%s, status=%s, tags=%s}", id, name, email, status, tags);
    }
}

enum SubscriberStatus {
    ACTIVE, UNSUBSCRIBED
}

class EmailTemplate {
    private static int NEXT_ID = 1;

    private final int templateId;
    private String name;
    private String subject;
    private String body;
    private List<String> placeholders;
    private LocalDateTime createdAt;
    private int version;

    public EmailTemplate(String name, String subject, String body) {
        this.templateId = NEXT_ID++;
        this.name = name;
        this.subject = subject;
        this.body = body;
        this.placeholders = new ArrayList<>();
        this.createdAt = LocalDateTime.now();
        this.version = 1;
    }

    public int getTemplateId() { return templateId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; this.version++; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; this.version++; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; this.version++; }
    public List<String> getPlaceholders() { return Collections.unmodifiableList(placeholders); }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public int getVersion() { return version; }

    public void addPlaceholder(String ph) {
        if (!placeholders.contains(ph)) placeholders.add(ph);
    }
    public void removePlaceholder(String ph) {
        placeholders.remove(ph);
    }

    public String render(Map<String, String> values) {
        String renderedSubject = subject;
        String renderedBody = body;
        for (Map.Entry<String, String> e : values.entrySet()) {
            String token = "{{" + e.getKey() + "}}";
            renderedSubject = renderedSubject.replace(token, e.getValue());
            renderedBody = renderedBody.replace(token, e.getValue());
        }
        return "Subject: " + renderedSubject + "\n\n" + renderedBody;
    }

    public String preview() {
        return String.format("Template[id=%d, name=%s]\nSubject: %s\nBody: %s\nPlaceholders: %s\n",
                templateId, name, subject, body, placeholders);
    }

    @Override
    public String toString() {
        return String.format("EmailTemplate{id=%d, name=%s, placeholders=%s}", templateId, name, placeholders);
    }
}

abstract class Campaign {
    private static int NEXT_ID = 1;

    protected final int campaignId;
    protected String name;
    protected EmailTemplate template;
    protected List<Subscriber> audience;
    protected LocalDateTime scheduleTime;
    protected CampaignMetrics metrics;
    protected CampaignStatus status;
    protected LocalDateTime createdAt;

    public Campaign(String name, EmailTemplate template, List<Subscriber> audience, LocalDateTime scheduleTime) {
        this.campaignId = NEXT_ID++;
        this.name = name;
        this.template = template;
        this.audience = new ArrayList<>(audience == null ? List.of() : audience);
        this.scheduleTime = scheduleTime;
        this.metrics = new CampaignMetrics();
        this.status = CampaignStatus.DRAFT;
        this.createdAt = LocalDateTime.now();
    }

    public int getCampaignId() { return campaignId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public EmailTemplate getTemplate() { return template; }
    public void setTemplate(EmailTemplate t) { this.template = t; }

    public List<Subscriber> getAudience() { return Collections.unmodifiableList(audience); }
    public void addSubscriber(Subscriber s) {
        if (!audience.contains(s)) audience.add(s);
    }
    public void removeSubscriber(Subscriber s) {
        audience.remove(s);
    }

    public LocalDateTime getScheduleTime() { return scheduleTime; }
    public void setScheduleTime(LocalDateTime t) { this.scheduleTime = t; }

    public CampaignMetrics getMetrics() { return metrics; }
    public CampaignStatus getStatus() { return status; }

    public void schedule() {
        this.scheduleTime = LocalDateTime.now();
        this.status = CampaignStatus.SCHEDULED;
        System.out.println("Campaign '" + name + "' scheduled for now: " + format(scheduleTime));
    }

    public void schedule(LocalDateTime when) {
        this.scheduleTime = when;
        this.status = CampaignStatus.SCHEDULED;
        System.out.println("Campaign '" + name + "' scheduled for: " + format(scheduleTime));
    }

    public void schedule(LocalDateTime when, String recurrence) {
        this.scheduleTime = when;
        this.status = CampaignStatus.SCHEDULED;
        System.out.println("Campaign '" + name + "' scheduled for: " + format(scheduleTime) + " with recurrence: " + recurrence);
    }

    public void sendNow() {
        System.out.println("Sending campaign '" + name + "' now to audience size: " + audience.size());
        this.status = CampaignStatus.SENT;
        int sent = 0;
        int delivered = 0;
        for (Subscriber s : audience) {
            sent++;
            if (s.isActive()) {
                delivered++;
                metrics.incrementDelivered();
            } else {
                
            }
            metrics.incrementSent();
        }
        System.out.printf("Send complete: sent=%d, delivered=%d\n", sent, delivered);
    }

    public void send() {
        sendNow();
    }

    public String report() {
        return String.format("Campaign Report [%s] (id=%d): sent=%d, delivered=%d, opens=%d, clicks=%d, unsubscribes=%d",
                name, campaignId, metrics.getSent(), metrics.getDelivered(), metrics.getOpens(), metrics.getClicks(), metrics.getUnsubscribes());
    }

    protected String format(LocalDateTime dt) {
        return dt == null ? "unspecified" : dt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}

enum CampaignStatus {
    DRAFT, SCHEDULED, SENT, PAUSED
}

class CampaignMetrics {
    private int sent;
    private int delivered;
    private int opens;
    private int clicks;
    private int unsubscribes;

    public CampaignMetrics() {
        this.sent = 0;
        this.delivered = 0;
        this.opens = 0;
        this.clicks = 0;
        this.unsubscribes = 0;
    }

    public void incrementSent() { sent++; }
    public void incrementDelivered() { delivered++; }
    public void incrementOpen() { opens++; }
    public void incrementClick() { clicks++; }
    public void incrementUnsubscribe() { unsubscribes++; }

    public void addOpens(int n) { opens += n; }
    public void addClicks(int n) { clicks += n; }
    public void addUnsubscribes(int n) { unsubscribes += n; }

    public int getSent() { return sent; }
    public int getDelivered() { return delivered; }
    public int getOpens() { return opens; }
    public int getClicks() { return clicks; }
    public int getUnsubscribes() { return unsubscribes; }
}

class PromotionalCampaign extends Campaign {
    private String discountCode;
    private double expectedConversionRate;
    private String promoType;
    private int couponUses;

    public PromotionalCampaign(String name, EmailTemplate template, List<Subscriber> audience, LocalDateTime scheduleTime, String discountCode) {
        super(name, template, audience, scheduleTime);
        this.discountCode = discountCode;
        this.expectedConversionRate = 0.05;
        this.promoType = "SEASONAL";
        this.couponUses = 0;
    }

    public void setExpectedConversionRate(double r) { this.expectedConversionRate = r; }
    public double getExpectedConversionRate() { return expectedConversionRate; }
    public String getDiscountCode() { return discountCode; }
    public void setDiscountCode(String code) { this.discountCode = code; }

    public void incrementCouponUse() { couponUses++; }

    @Override
    public void sendNow() {
        System.out.println("PromotionalCampaign: custom send -> applying promo code " + discountCode);
        super.sendNow();
        Random rnd = new Random();
        int delivered = getMetrics().getDelivered();
        for (int i = 0; i < delivered; i++) {
            if (rnd.nextDouble() < expectedConversionRate) couponUses++;
        }
    }

    @Override
    public String report() {
        CampaignMetrics m = getMetrics();
        double openRate = m.getDelivered() == 0 ? 0.0 : (double)m.getOpens() / m.getDelivered();
        double clickRate = m.getDelivered() == 0 ? 0.0 : (double)m.getClicks() / m.getDelivered();
        double conversionRate = m.getDelivered() == 0 ? 0.0 : (double)couponUses / m.getDelivered();
        return String.format(
                "Promotional Campaign Report [%s] (id=%d)\n  sent=%d delivered=%d opens=%d clicks=%d unsubscribes=%d\n  openRate=%.2f%% clickRate=%.2f%% conversions=%d (convRate=%.2f%%) discount=%s",
                name, campaignId, m.getSent(), m.getDelivered(), m.getOpens(), m.getClicks(), m.getUnsubscribes(),
                openRate * 100, clickRate * 100, couponUses, conversionRate * 100, discountCode
        );
    }
}

class TransactionalCampaign extends Campaign {
    private String transactionTag;
    private String sourceSystem;
    private boolean requireReceipt;
    private int confirmedDeliveries;

    public TransactionalCampaign(String name, EmailTemplate template, List<Subscriber> audience, LocalDateTime scheduleTime) {
        super(name, template, audience, scheduleTime);
        this.transactionTag = "TXN";
        this.sourceSystem = "eCommerce";
        this.requireReceipt = true;
        this.confirmedDeliveries = 0;
    }

    public void setTransactionTag(String t) { this.transactionTag = t; }
    public String getTransactionTag() { return transactionTag; }

    @Override
    public void sendNow() {
        System.out.println("TransactionalCampaign: ensuring high deliverability for " + name);
        super.sendNow();
        confirmedDeliveries += getMetrics().getDelivered();
    }

    @Override
    public String report() {
        CampaignMetrics m = getMetrics();
        double deliveryRate = m.getSent() == 0 ? 0.0 : (double)m.getDelivered() / m.getSent();
        return String.format(
                "Transactional Campaign Report [%s] (id=%d)\n  sent=%d delivered=%d confirmedDeliveries=%d opens=%d clicks=%d unsubscribes=%d\n  deliveryRate=%.2f%% source=%s",
                name, campaignId, m.getSent(), m.getDelivered(), confirmedDeliveries, m.getOpens(), m.getClicks(), m.getUnsubscribes(),
                deliveryRate * 100, sourceSystem
        );
    }
}

class CampaignService {
    private Map<Integer, Subscriber> subscribers;
    private Map<Integer, EmailTemplate> templates;
    private Map<Integer, Campaign> campaigns;

    private int subscriberCountAtStart;

    public CampaignService() {
        this.subscribers = new HashMap<>();
        this.templates = new HashMap<>();
        this.campaigns = new HashMap<>();
        this.subscriberCountAtStart = 0;
    }

    public Subscriber addSubscriber(Subscriber s) {
        subscribers.put(s.getId(), s);
        return s;
    }

    public Subscriber getSubscriber(int id) {
        return subscribers.get(id);
    }

    public void unsubscribeSubscriber(int id) {
        Subscriber s = subscribers.get(id);
        if (s != null) {
            s.unsubscribe();
            System.out.println("Subscriber " + s.getEmail() + " unsubscribed.");
        }
    }

    public List<Subscriber> createAudience(Set<String> requiredTags) {
        List<Subscriber> audience = subscribers.values().stream()
                .filter(Subscriber::isActive)
                .filter(s -> !Collections.disjoint(s.getTags(), requiredTags))
                .collect(Collectors.toList());
        System.out.println("Audience created for tags " + requiredTags + " size=" + audience.size());
        return audience;
    }

    public EmailTemplate createTemplate(String name, String subject, String body) {
        EmailTemplate tpl = new EmailTemplate(name, subject, body);
        templates.put(tpl.getTemplateId(), tpl);
        System.out.println("Template created: " + tpl.getName() + " (id=" + tpl.getTemplateId() + ")");
        return tpl;
    }
    
    public PromotionalCampaign createCampaignPromotional(String name, EmailTemplate tpl, List<Subscriber> audience, LocalDateTime when, String discountCode) {
        return new PromotionalCampaign(name, tpl, audience, when, discountCode);
    }

    public TransactionalCampaign createCampaignTransactional(String name, EmailTemplate tpl, List<Subscriber> audience) {

        return new TransactionalCampaign(name, tpl, audience, LocalDateTime.now());
    }

    public void registerCampaign(Campaign c) {
        campaigns.put(c.getCampaignId(), c);
        System.out.println("Registered campaign '" + c.getName() + "' id=" + c.getCampaignId());
    }

    public Campaign getCampaign(int id) {
        return campaigns.get(id);
    }

    public void sendCampaignNow(int campaignId) {
        Campaign c = campaigns.get(campaignId);
        if (c == null) {
            System.out.println("No campaign with id " + campaignId);
            return;
        }
        c.sendNow();
    }

    public void updateMetricsOpen(int campaignId, int count) {
        Campaign c = campaigns.get(campaignId);
        if (c == null) return;
        c.getMetrics().addOpens(count);
        // also reflect on subscribers (distribute equally as demo)
        List<Subscriber> aud = c.getAudience();
        int assigned = 0;
        for (Subscriber s : aud) {
            if (assigned >= count) break;
            if (s.isActive()) {
                s.recordOpen();
                assigned++;
            }
        }
        System.out.println("Recorded " + count + " opens for campaign " + campaignId);
    }

    public void updateMetricsClick(int campaignId, int count) {
        Campaign c = campaigns.get(campaignId);
        if (c == null) return;
        c.getMetrics().addClicks(count);
        List<Subscriber> aud = c.getAudience();
        int assigned = 0;
        for (Subscriber s : aud) {
            if (assigned >= count) break;
            if (s.isActive()) {
                s.recordClick();
                assigned++;
            }
        }
        System.out.println("Recorded " + count + " clicks for campaign " + campaignId);
    }

    public void updateMetricsUnsubscribe(int campaignId, int count) {
        Campaign c = campaigns.get(campaignId);
        if (c == null) return;
        c.getMetrics().addUnsubscribes(count);
        int removed = 0;
        for (Subscriber s : c.getAudience()) {
            if (removed >= count) break;
            if (s.isActive()) {
                s.unsubscribe();
                removed++;
            }
        }
        System.out.println("Recorded " + count + " unsubscribes for campaign " + campaignId);
    }

    public void reportAllCampaigns() {
        System.out.println("=== All Campaign Reports ===");
        for (Campaign c : campaigns.values()) {
            System.out.println(c.report());
            System.out.println();
        }
    }

    public void printAllSubscribers() {
        System.out.println("Subscribers (" + subscribers.size() + "):");
        for (Subscriber s : subscribers.values()) {
            System.out.println("  " + s);
        }
    }

    public void printSubscriberGrowthReport() {
        long total = subscribers.size();
        long active = subscribers.values().stream().filter(Subscriber::isActive).count();
        long unsubscribed = total - active;
        System.out.println(String.format("Total subscribers: %d | Active: %d | Unsubscribed: %d", total, active, unsubscribed));
        Map<String, Long> tagCounts = new HashMap<>();
        for (Subscriber s : subscribers.values()) {
            for (String t : s.getTags()) {
                tagCounts.put(t, tagCounts.getOrDefault(t, 0L) + 1);
            }
        }
        System.out.println("Tag distribution:");
        for (Map.Entry<String, Long> e : tagCounts.entrySet()) {
            System.out.println("  " + e.getKey() + ": " + e.getValue());
        }
    }

}