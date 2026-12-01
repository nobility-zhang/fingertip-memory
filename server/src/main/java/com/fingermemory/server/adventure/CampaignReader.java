package com.fingermemory.server.adventure;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class CampaignReader {
    private static final String FILE_NAME = "campaign.json";

    private final ObjectMapper objectMapper;

    public CampaignReader(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public CampaignPackage read(Path root) {
        Path path = root.resolve(FILE_NAME);
        if (!Files.isRegularFile(path)) {
            return null;
        }
        try {
            JsonNode rootNode = objectMapper.readTree(
                    Files.readString(path, StandardCharsets.UTF_8));
            return new CampaignPackage(
                    new CampaignPackage.Version(
                            rootNode.path("schemaVersion").asInt(1),
                            text(rootNode.path("version"), "rulesVersion", "campaign-v1")),
                    text(rootNode, "startNodeId", ""),
                    readDays(rootNode.path("days")),
                    readTasks(rootNode.path("tasks")),
                    readRoutes(rootNode.path("routes")),
                    readDirectives(rootNode.path("directives")),
                    readReports(rootNode.path("reports")),
                    readEpilogues(rootNode.path("epilogues")),
                    readCapabilities(rootNode.path("capabilities")));
        } catch (IOException | RuntimeException exception) {
            throw new CampaignRules.CampaignRuleException(
                    "CAMPAIGN_CONTENT_INVALID",
                    "战役内容无法读取");
        }
    }

    private List<CampaignPackage.Day> readDays(JsonNode node) {
        List<CampaignPackage.Day> days = new ArrayList<>();
        for (JsonNode day : node) {
            days.add(new CampaignPackage.Day(
                    day.path("day").asInt(0),
                    text(day, "title", ""),
                    text(day, "briefing", ""),
                    text(day, "preparation", ""),
                    text(day, "operation", ""),
                    text(day, "stronghold", ""),
                    text(day, "report", ""),
                    stringList(day.path("taskIds")),
                    text(day, "journalPlace", "旅店"),
                    text(day, "startNodeId", ""),
                    text(day, "strongholdNodeId", ""),
                    text(day, "finaleNodeId", ""),
                    text(day, "legacyNodeId", ""),
                    day.path("campaignEnabled").asBoolean(false),
                    readVariants(day.path("variants"))));
        }
        return List.copyOf(days);
    }

    private List<CampaignPackage.RouteVariant> readVariants(JsonNode node) {
        List<CampaignPackage.RouteVariant> variants = new ArrayList<>();
        for (JsonNode variant : node) {
            variants.add(new CampaignPackage.RouteVariant(
                    text(variant, "preparationRoute", "*"),
                    text(variant, "operationRoute", "*"),
                    text(variant, "preparationText", ""),
                    text(variant, "operationText", ""),
                    text(variant, "strongholdText", ""),
                    text(variant, "reportText", "")));
        }
        return List.copyOf(variants);
    }

    private List<CampaignPackage.Task> readTasks(JsonNode node) {
        List<CampaignPackage.Task> tasks = new ArrayList<>();
        for (JsonNode task : node) {
            tasks.add(new CampaignPackage.Task(
                    text(task, "taskId", ""),
                    text(task, "nodeId", ""),
                    text(task, "regionId", ""),
                    text(task, "title", ""),
                    text(task, "brief", ""),
                    text(task, "deadline", ""),
                    stringList(task.path("rewards")),
                    stringList(task.path("missed")),
                    text(task, "sourceText", ""),
                    text(task, "sourceTranslation", ""),
                    task.path("preparationCost").asInt(0),
                    task.path("operationCost").asInt(0),
                    text(task, "recommendedFlag", ""),
                    text(task, "requiresFlag", ""),
                    text(task, "excludesFlag", ""),
                    text(task, "mapDelta", ""),
                    text(task, "unusedMessage", "")));
        }
        return List.copyOf(tasks);
    }

    private List<CampaignPackage.Route> readRoutes(JsonNode node) {
        List<CampaignPackage.Route> routes = new ArrayList<>();
        for (JsonNode route : node) {
            routes.add(new CampaignPackage.Route(
                    text(route, "routeId", ""),
                    text(route, "nodeId", ""),
                    text(route, "parentNodeId", ""),
                    text(route, "taskId", ""),
                    text(route, "label", ""),
                    text(route, "hint", ""),
                    text(route, "sourceText", ""),
                    text(route, "sourceTranslation", ""),
                    route.path("cost").asInt(0),
                    stringList(route.path("clues")),
                    text(route, "arrivalNodeId", ""),
                    text(route, "nextNodeId", ""),
                    text(route, "nextNodeIdAfter", ""),
                    text(route, "kind", "explore"),
                    route.path("terminal").asBoolean(false),
                    route.path("row").asInt(0),
                    route.path("column").asInt(0),
                    text(route, "cellType", "event"),
                    text(route, "icon", "")));
        }
        return List.copyOf(routes);
    }

    private List<CampaignPackage.Directive> readDirectives(JsonNode node) {
        List<CampaignPackage.Directive> directives = new ArrayList<>();
        for (JsonNode directive : node) {
            directives.add(new CampaignPackage.Directive(
                    text(directive, "directiveId", ""),
                    text(directive, "taskId", ""),
                    text(directive, "companionKey", ""),
                    text(directive, "label", ""),
                    text(directive, "commandText", ""),
                    text(directive, "commandMeaning", ""),
                    text(directive, "timingLabel", ""),
                    stringList(directive.path("timings")),
                    directive.path("cost").asInt(0),
                    text(directive, "effectBefore", ""),
                    text(directive, "effectAfter", ""),
                    text(directive, "effectUntil", ""),
                    text(directive, "failureText", ""),
                    text(directive, "correctionText", ""),
                    directive.path("bonusBefore").asInt(0),
                    directive.path("bonusAfter").asInt(0),
                    directive.path("bonusUntil").asInt(0),
                    text(directive, "requiredRouteId", ""),
                    text(directive, "requiredFlag", ""),
                    text(directive, "evidence", ""),
                    text(directive, "apLabel", "")));
        }
        return List.copyOf(directives);
    }

    private List<CampaignPackage.ReportLine> readReports(JsonNode node) {
        List<CampaignPackage.ReportLine> reports = new ArrayList<>();
        for (JsonNode report : node) {
            reports.add(new CampaignPackage.ReportLine(
                    text(report, "lineId", ""),
                    text(report, "preparationRoute", "*"),
                    text(report, "operationRoute", "*"),
                    text(report, "incidence", "*"),
                    text(report, "sourceText", ""),
                    text(report, "sourceTranslation", ""),
                    text(report, "speaker", ""),
                    text(report, "text", "")));
        }
        return List.copyOf(reports);
    }

    private List<CampaignPackage.Epilogue> readEpilogues(JsonNode node) {
        List<CampaignPackage.Epilogue> epilogues = new ArrayList<>();
        for (JsonNode epilogue : node) {
            epilogues.add(new CampaignPackage.Epilogue(
                    text(epilogue, "endingId", ""),
                    text(epilogue, "title", ""),
                    text(epilogue, "text", ""),
                    text(epilogue, "letterText", ""),
                    text(epilogue, "letterTranslation", ""),
                    stringList(epilogue.path("recollectionIds"))));
        }
        return List.copyOf(epilogues);
    }

    private Map<String, Integer> readCapabilities(JsonNode node) {
        Map<String, Integer> capabilities = new LinkedHashMap<>();
        if (!node.isObject()) {
            return Map.of();
        }
        node.properties().forEach(entry -> {
            if (entry.getValue().isNumber()) {
                capabilities.put(entry.getKey(), entry.getValue().asInt());
            }
        });
        return Map.copyOf(capabilities);
    }

    private List<String> stringList(JsonNode node) {
        if (!node.isArray()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        for (JsonNode value : node) {
            if (value.isString() && !value.stringValue().isBlank()) {
                values.add(value.stringValue());
            }
        }
        return List.copyOf(values);
    }

    private static String text(JsonNode node, String field, String fallback) {
        JsonNode value = node.path(field);
        return value.isString() && !value.stringValue().isBlank()
                ? value.stringValue()
                : fallback;
    }
}
