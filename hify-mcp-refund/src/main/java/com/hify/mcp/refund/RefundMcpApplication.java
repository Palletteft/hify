package com.hify.mcp.refund;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.*;

@SpringBootApplication
@RestController
public class RefundMcpApplication {

    @Autowired
    private JdbcTemplate db;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static void main(String[] args) { SpringApplication.run(RefundMcpApplication.class, args); }

    // ---- MCP-compatible HTTP endpoints ----

    @GetMapping("/mcp")
    public Map<String,Object> serverInfo() {
        return Map.of("name", "refund-mcp", "version", "1.0");
    }

    @GetMapping("/tools/list")
    public Map<String,Object> listTools() {
        return Map.of("tools", List.of(
            toolDef("check_refund_policy", "Check refund eligibility. Call when user asks about refund rules, return policy, or can I get a refund.",
                schema(Map.of("product_category","string","is_opened","boolean","days_since_purchase","integer"))),
            toolDef("query_refund_status", "Query refund status by order number. Call when user asks about refund progress or when money arrives.",
                schema(Map.of("order_no","string"))),
            toolDef("submit_refund", "Submit a refund application. Call when user explicitly says I want a refund.",
                schema(Map.of("order_no","string","reason","string"))),
            toolDef("get_refund_timeline", "Get refund timeline by payment method. Call when user asks how long refund takes.",
                schema(Map.of("payment_method","string"))),
            toolDef("cancel_refund", "Cancel a pending refund. Call when user wants to withdraw refund.",
                schema(Map.of("refund_id","string")))
        ));
    }

    @PostMapping("/tools/call")
    public Map<String,Object> callTool(@RequestBody Map<String,Object> body) {
        String name = (String) body.getOrDefault("name", "");
        @SuppressWarnings("unchecked")
        Map<String,Object> args = (Map<String,Object>) body.getOrDefault("arguments", Map.of());
        try {
            String result = switch (name) {
                case "check_refund_policy" -> checkRefundPolicy(args);
                case "query_refund_status" -> queryStatus(args);
                case "submit_refund" -> submit(args);
                case "get_refund_timeline" -> timeline(args);
                case "cancel_refund" -> cancel(args);
                default -> "{\"error\":\"unknown tool: " + name + "\"}";
            };
            return Map.of("content", List.of(Map.of("type","text","text",result)));
        } catch (Exception e) {
            return Map.of("content", List.of(Map.of("type","text","text","{\"error\":\""+e.getMessage()+"\"}")));
        }
    }

    // ---- tool implementations ----

    String checkRefundPolicy(Map<String,Object> a) {
        String cat = str(a, "product_category");
        boolean opened = Boolean.TRUE.equals(a.get("is_opened"));
        int days = a.get("days_since_purchase") instanceof Number n ? n.intValue() : 999;
        if ("food".equals(cat) || "custom".equals(cat)) return "NOT eligible: "+cat+" items cannot be refunded.";
        if (opened && days > 7) return "NOT eligible: opened & over 7 days since purchase.";
        return "ELIGIBLE: Return within 7 days. Shipping paid by company.";
    }

    String queryStatus(Map<String,Object> a) {
        var rows = db.queryForList("SELECT refund_id,status,amount,progress_note,estimated_arrival FROM refund_application WHERE order_no=?", str(a,"order_no"));
        return rows.isEmpty() ? "No refund found for this order" : toJson(rows);
    }

    String submit(Map<String,Object> a) {
        String o = str(a, "order_no"), r = str(a, "reason");
        String rf = "RF" + UUID.randomUUID().toString().substring(0,8).toUpperCase();
        db.update("INSERT INTO refund_application (order_no,refund_id,reason,amount,status,applied_at) VALUES (?,?,?,0,'pending',?)", o, rf, r, LocalDateTime.now());
        return toJson(Map.of("refund_id",rf,"status","pending","message","Refund submitted"));
    }

    String timeline(Map<String,Object> a) {
        String m = str(a, "payment_method");
        int d = "card".equals(m) ? 7 : ("alipay".equals(m) ? 2 : 3);
        return toJson(Map.of("payment_method",m,"estimated_days",d,"steps",
                List.of(Map.of("step","review","duration","1-2 days"),Map.of("step","process","duration","1-3 days"),Map.of("step","arrival","duration","1-2 days"))));
    }

    String cancel(Map<String,Object> a) {
        int n = db.update("UPDATE refund_application SET status='cancelled' WHERE refund_id=? AND status='pending'", str(a,"refund_id"));
        return n > 0 ? "{\"success\":true,\"message\":\"Cancelled\"}" : "{\"success\":false,\"message\":\"Not found or already processed\"}";
    }

    // ---- helpers ----
    static String str(Map m, String k) { Object v = m.get(k); return v != null ? v.toString() : ""; }
    static String toJson(Object o) { try { return MAPPER.writeValueAsString(o); } catch(Exception e){ return String.valueOf(o); } }
    static Map<String,Object> schema(Map<String,String> fields) {
        Map<String,Object> props = new LinkedHashMap<>();
        fields.forEach((k,v) -> props.put(k, Map.of("type", v, "description", k)));
        return Map.of("type","object","properties",props,"required",new ArrayList<>(fields.keySet()));
    }
    static Map<String,Object> toolDef(String name, String desc, Map<String,Object> inputSchema) {
        return Map.of("name",name,"description",desc,"inputSchema",inputSchema);
    }
}
