package com.fingermemory.server.adventure;

import java.util.List;
import java.util.Map;

public record CampaignPackage(
        Version version,
        String startNodeId,
        List<Day> days,
        List<Task> tasks,
        List<Route> routes,
        List<Directive> directives,
        List<ReportLine> reports,
        List<Epilogue> epilogues,
        Map<String, Integer> capabilities) {

    public CampaignPackage {
        version = version == null ? new Version(1, "campaign-v1") : version;
        startNodeId = startNodeId == null ? "" : startNodeId;
        days = List.copyOf(days == null ? List.of() : days);
        tasks = List.copyOf(tasks == null ? List.of() : tasks);
        routes = List.copyOf(routes == null ? List.of() : routes);
        directives = List.copyOf(directives == null ? List.of() : directives);
        reports = List.copyOf(reports == null ? List.of() : reports);
        epilogues = List.copyOf(epilogues == null ? List.of() : epilogues);
        capabilities = Map.copyOf(capabilities == null ? Map.of() : capabilities);
    }

    public record Version(int schemaVersion, String rulesVersion) {
    }

    public record Day(
            int day,
            String title,
            String briefing,
            String preparation,
            String operation,
            String stronghold,
            String report,
            List<String> taskIds,
            String journalPlace,
            String startNodeId,
            String strongholdNodeId,
            String finaleNodeId,
            String legacyNodeId,
            boolean campaignEnabled,
            List<RouteVariant> variants) {

        public Day {
            title = title == null ? "" : title;
            briefing = briefing == null ? "" : briefing;
            preparation = preparation == null ? "" : preparation;
            operation = operation == null ? "" : operation;
            stronghold = stronghold == null ? "" : stronghold;
            report = report == null ? "" : report;
            taskIds = List.copyOf(taskIds == null ? List.of() : taskIds);
            journalPlace = journalPlace == null ? "旅店" : journalPlace;
            startNodeId = startNodeId == null ? "" : startNodeId;
            strongholdNodeId = strongholdNodeId == null ? "" : strongholdNodeId;
            finaleNodeId = finaleNodeId == null ? "" : finaleNodeId;
            legacyNodeId = legacyNodeId == null ? "" : legacyNodeId;
            campaignEnabled = campaignEnabled || !variants.isEmpty();
            variants = List.copyOf(variants == null ? List.of() : variants);
        }

        public Day variantFor(String preparationRoute, String operationRoute) {
            for (RouteVariant variant : variants) {
                if (variant.matches(preparationRoute, operationRoute)) {
                    return variant.preparationText().isEmpty()
                            ? this
                            : new Day(
                                    day,
                                    title,
                                    briefing,
                                    variant.preparationText(),
                                    variant.operationText().isEmpty()
                                            ? operation
                                            : variant.operationText(),
                                    variant.strongholdText().isEmpty()
                                            ? stronghold
                                            : variant.strongholdText(),
                                    variant.reportText().isEmpty()
                                            ? report
                                            : variant.reportText(),
                                    taskIds,
                                    journalPlace,
                                    startNodeId,
                                    strongholdNodeId,
                                    finaleNodeId,
                                    legacyNodeId,
                                    campaignEnabled,
                                    variants);
                }
            }
            return this;
        }
    }

    public record RouteVariant(
            String preparationRoute,
            String operationRoute,
            String preparationText,
            String operationText,
            String strongholdText,
            String reportText) {

        public RouteVariant {
            preparationRoute = preparationRoute == null ? "*" : preparationRoute;
            operationRoute = operationRoute == null ? "*" : operationRoute;
            preparationText = preparationText == null ? "" : preparationText;
            operationText = operationText == null ? "" : operationText;
            strongholdText = strongholdText == null ? "" : strongholdText;
            reportText = reportText == null ? "" : reportText;
        }

        public boolean matches(String preparation, String operation) {
            return matchesOne(preparationRoute, preparation)
                    && matchesOne(operationRoute, operation);
        }

        private static boolean matchesOne(String expected, String actual) {
            return "*".equals(expected)
                    || expected.equals(actual == null ? "" : actual);
        }
    }

    public record Task(
            String taskId,
            String nodeId,
            String regionId,
            String title,
            String brief,
            String deadline,
            List<String> rewards,
            List<String> missed,
            String sourceText,
            String sourceTranslation,
            int preparationCost,
            int operationCost,
            String recommendedFlag,
            String requiresFlag,
            String excludesFlag,
            String mapDelta,
            String unusedMessage) {

        public Task {
            taskId = taskId == null ? "" : taskId;
            nodeId = nodeId == null ? "" : nodeId;
            regionId = regionId == null ? "" : regionId;
            title = title == null ? "" : title;
            brief = brief == null ? "" : brief;
            deadline = deadline == null ? "" : deadline;
            rewards = List.copyOf(rewards == null ? List.of() : rewards);
            missed = List.copyOf(missed == null ? List.of() : missed);
            sourceText = sourceText == null ? "" : sourceText;
            sourceTranslation = sourceTranslation == null ? "" : sourceTranslation;
            recommendedFlag = recommendedFlag == null ? "" : recommendedFlag;
            requiresFlag = requiresFlag == null ? "" : requiresFlag;
            excludesFlag = excludesFlag == null ? "" : excludesFlag;
            mapDelta = mapDelta == null ? "" : mapDelta;
            unusedMessage = unusedMessage == null ? "" : unusedMessage;
        }
    }

    public record Route(
            String routeId,
            String nodeId,
            String parentNodeId,
            String taskId,
            String label,
            String hint,
            String sourceText,
            String sourceTranslation,
            int cost,
            List<String> clues,
            String arrivalNodeId,
            String nextNodeId,
            String nextNodeIdAfter,
            String kind,
            boolean terminal,
            int row,
            int column,
            String cellType,
            String icon) {

        public Route {
            routeId = routeId == null ? "" : routeId;
            nodeId = nodeId == null ? "" : nodeId;
            parentNodeId = parentNodeId == null ? "" : parentNodeId;
            taskId = taskId == null ? "" : taskId;
            label = label == null ? "" : label;
            hint = hint == null ? "" : hint;
            sourceText = sourceText == null ? "" : sourceText;
            sourceTranslation = sourceTranslation == null ? "" : sourceTranslation;
            clues = List.copyOf(clues == null ? List.of() : clues);
            arrivalNodeId = arrivalNodeId == null ? "" : arrivalNodeId;
            nextNodeId = nextNodeId == null ? "" : nextNodeId;
            nextNodeIdAfter = nextNodeIdAfter == null ? "" : nextNodeIdAfter;
            kind = kind == null ? "explore" : kind;
            cellType = cellType == null ? "event" : cellType;
            icon = icon == null ? "" : icon;
        }
    }

    public record Directive(
            String directiveId,
            String taskId,
            String companionKey,
            String label,
            String commandText,
            String commandMeaning,
            String timingLabel,
            List<String> timings,
            int cost,
            String effectBefore,
            String effectAfter,
            String effectUntil,
            String failureText,
            String correctionText,
            int bonusBefore,
            int bonusAfter,
            int bonusUntil,
            String requiredRouteId,
            String requiredFlag,
            String evidence,
            String apLabel) {

        public Directive {
            directiveId = directiveId == null ? "" : directiveId;
            taskId = taskId == null ? "" : taskId;
            companionKey = companionKey == null ? "" : companionKey;
            label = label == null ? "" : label;
            commandText = commandText == null ? "" : commandText;
            commandMeaning = commandMeaning == null ? "" : commandMeaning;
            timingLabel = timingLabel == null ? "" : timingLabel;
            timings = List.copyOf(timings == null ? List.of() : timings);
            effectBefore = effectBefore == null ? "" : effectBefore;
            effectAfter = effectAfter == null ? "" : effectAfter;
            effectUntil = effectUntil == null ? "" : effectUntil;
            failureText = failureText == null ? "" : failureText;
            correctionText = correctionText == null ? "" : correctionText;
            requiredRouteId = requiredRouteId == null ? "" : requiredRouteId;
            requiredFlag = requiredFlag == null ? "" : requiredFlag;
            evidence = evidence == null ? "" : evidence;
            apLabel = apLabel == null ? "" : apLabel;
        }
    }

    public record ReportLine(
            String lineId,
            String preparationRoute,
            String operationRoute,
            String incidence,
            String sourceText,
            String sourceTranslation,
            String speaker,
            String text) {

        public ReportLine {
            lineId = lineId == null ? "" : lineId;
            preparationRoute = preparationRoute == null ? "*" : preparationRoute;
            operationRoute = operationRoute == null ? "*" : operationRoute;
            incidence = incidence == null ? "*" : incidence;
            sourceText = sourceText == null ? "" : sourceText;
            sourceTranslation = sourceTranslation == null ? "" : sourceTranslation;
            speaker = speaker == null ? "" : speaker;
            text = text == null ? "" : text;
        }

        public boolean matches(String preparation, String operation, String incidenceId) {
            return RouteVariant.matchesOne(preparationRoute, preparation)
                    && RouteVariant.matchesOne(operationRoute, operation)
                    && RouteVariant.matchesOne(incidence, incidenceId);
        }
    }

    public record Epilogue(
            String endingId,
            String title,
            String text,
            String letterText,
            String letterTranslation,
            List<String> recollectionIds) {

        public Epilogue {
            endingId = endingId == null ? "" : endingId;
            title = title == null ? "" : title;
            text = text == null ? "" : text;
            letterText = letterText == null ? "" : letterText;
            letterTranslation = letterTranslation == null ? "" : letterTranslation;
            recollectionIds = List.copyOf(recollectionIds == null ? List.of() : recollectionIds);
        }
    }
}
