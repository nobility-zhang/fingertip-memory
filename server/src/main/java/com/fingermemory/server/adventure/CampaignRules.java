package com.fingermemory.server.adventure;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class CampaignRules {
    public static final int DAY_AP = 3;
    public static final int MAX_PARTY_SIZE = 2;
    public static final Set<String> PHASES = Set.of(
            "title", "preparation", "operation", "stronghold", "report",
            "epilogue", "completed", "legacy");
    public static final Set<String> TIMINGS = Set.of("before", "after", "until");

    private CampaignRules() {
    }

    public static List<CampaignPackage.Directive> directivesForTask(
            CampaignPackage campaign,
            String taskId) {
        return campaign.directives().stream()
                .filter(directive -> taskId.equals(directive.taskId()))
                .toList();
    }

    public static CampaignPackage.Task requireTask(
            CampaignPackage campaign,
            String taskId) {
        return campaign.tasks().stream()
                .filter(task -> taskId.equals(task.taskId()))
                .findFirst()
                .orElse(null);
    }

    public static CampaignPackage.Day requireDay(
            CampaignPackage campaign,
            int dayNumber) {
        return campaign.days().stream()
                .filter(day -> day.day() == dayNumber)
                .findFirst()
                .orElse(null);
    }

    public static CampaignPackage.Directive requireDirective(
            CampaignPackage campaign,
            String directiveId) {
        return campaign.directives().stream()
                .filter(directive -> directiveId.equals(directive.directiveId()))
                .findFirst()
                .orElse(null);
    }

    public static CampaignPackage.Route requireRoute(
            CampaignPackage campaign,
            String routeId) {
        return campaign.routes().stream()
                .filter(route -> routeId.equals(route.routeId()))
                .findFirst()
                .orElse(null);
    }

    public static CampaignPackage.Route routeAt(
            CampaignPackage campaign,
            String nodeId) {
        return campaign.routes().stream()
                .filter(route -> nodeId.equals(route.nodeId()))
                .findFirst()
                .orElse(null);
    }

    public static CampaignState start(
            CampaignPackage campaign,
            String dayId,
            String nextDayTaskId) {
        CampaignPackage.Day day = requireDay(campaign, 1);
        if (day == null) {
            return CampaignState.empty();
        }
        return CampaignState.empty().nextDay(
                dayId.isEmpty() ? "day-1" : dayId,
                nextDayTaskId,
                "",
                List.of());
    }

    public static CampaignState beginDay(
            CampaignPackage campaign,
            CampaignState state) {
        if (!"report".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_NOT_REPORT",
                    "只有在战报确认后才能进入下一日");
        }
        CampaignPackage.Day current = requireDay(campaign, state.reportDay());
        if (current == null) {
            throw new CampaignRuleException("CAMPAIGN_DAY_UNKNOWN", "未知行动日");
        }
        CampaignPackage.Day next = requireDay(campaign, current.day() + 1);
        if (next == null) {
            return state
                    .route(current.finaleNodeId(), state.routeCostSpent(), state.availableAp())
                    .phase("epilogue");
        }
        return state.nextDay(
                "day-" + next.day(),
                state.nextDayTaskId(),
                state.epilogueId(),
                state.recollectionIds());
    }

    public static CampaignState chooseTask(
            CampaignPackage campaign,
            CampaignState state,
            String taskId) {
        if (!"preparation".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能在准备阶段选择今日委托");
        }
        CampaignPackage.Task task = requireTask(campaign, taskId);
        if (task == null) {
            throw new CampaignRuleException("CAMPAIGN_TASK_UNKNOWN", "委托不存在");
        }
        CampaignPackage.Day day = requireDay(campaign, dayNumber(state));
        if (day == null || !day.taskIds().contains(taskId)) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TASK_UNAVAILABLE",
                    "本日地图没有该委托");
        }
        if (state.routeCostSpent() + task.preparationCost()
                > DAY_AP) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "准备走访超出本日行动预算");
        }
        return state
                .selectedTask(taskId)
                .selectedPreparation("")
                .party(defaultParty(campaign, state.partyKeys(), taskId))
                .directives(List.of(), DAY_AP);
    }

    public static List<String> defaultParty(
            CampaignPackage campaign,
            List<String> currentParty,
            String taskId) {
        if (!currentParty.isEmpty()) {
            return currentParty;
        }
        List<String> defaults = new ArrayList<>();
        for (CampaignPackage.Directive directive
                : directivesForTask(campaign, taskId)) {
            if (!defaults.contains(directive.companionKey())) {
                defaults.add(directive.companionKey());
            }
        }
        return List.copyOf(defaults);
    }

    public static List<String> partyCandidates(CampaignPackage campaign) {
        List<String> candidates = new ArrayList<>();
        for (CampaignPackage.Directive directive : campaign.directives()) {
            if (!candidates.contains(directive.companionKey())) {
                candidates.add(directive.companionKey());
            }
        }
        return List.copyOf(candidates);
    }

    public static CampaignState chooseParty(
            CampaignPackage campaign,
            CampaignState state,
            List<String> partyKeys) {
        if (!Set.of("preparation", "operation").contains(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PARTY_LOCKED",
                    "编队只能在准备或未排指令的作战阶段调整");
        }
        if (partyKeys.size() > MAX_PARTY_SIZE) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PARTY_TOO_LARGE",
                    "出战席最多安排两名伙伴");
        }
        if (partyKeys.stream().distinct().count() != partyKeys.size()) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PARTY_DUPLICATE",
                    "同一伙伴不能占两个出战席");
        }
        Set<String> taskDirectives = new HashSet<>();
        for (CampaignPackage.Directive directive
                : directivesForTask(campaign, state.taskId())) {
            taskDirectives.add(directive.companionKey());
        }
        for (String partyKey : partyKeys) {
            if (!partyKey.equals("lia")
                    && !partyKey.equals("serin")
                    && !partyKey.equals("fina")
                    && taskDirectives.stream().noneMatch(key -> key.equals(partyKey))) {
                throw new CampaignRuleException(
                        "CAMPAIGN_PARTY_UNKNOWN",
                        "出战伙伴不在当前可用名册");
            }
            if (!state.taskId().isBlank()
                    && !taskDirectives.contains(partyKey)) {
                throw new CampaignRuleException(
                        "CAMPAIGN_PARTY_NO_SKILL",
                        "该伙伴在本场没有可用指令");
            }
        }
        return state.party(partyKeys);
    }

    public static CampaignState choosePreparation(
            CampaignPackage campaign,
            CampaignState state,
            String routeId) {
        if (!Set.of("preparation", "operation").contains(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能在准备或作战前段安排走访");
        }
        CampaignPackage.Route route = requireRoute(campaign, routeId);
        if (route == null) {
            throw new CampaignRuleException("CAMPAIGN_ROUTE_UNKNOWN", "路线不存在");
        }
        if (!"preparation".equals(route.kind())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_KIND_INVALID",
                    "所选路线不是准备走访");
        }
        CampaignPackage.Task task = requireTask(campaign, state.taskId());
        if (task == null
                || task.preparationCost() != route.cost()
                || (!route.taskId().isBlank()
                && !task.taskId().equals(route.taskId()))) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_COST_MISMATCH",
                    "准备路线必须与委托走访费用一致");
        }
        if (state.routeCostSpent() + route.cost() > DAY_AP) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "准备行动超出本日行动预算");
        }
        return state
                .selectedPreparation(route.routeId())
                .route(route.nodeId(), route.cost(), DAY_AP - route.cost())
                .phase("operation");
    }

    public static CampaignState repairDayAp(
            CampaignState state,
            CampaignPackage.Task task) {
        if (!"preparation".equals(state.phase())
                || state.taskId().isBlank()
                || task == null) {
            return state;
        }
        int expectedAp = Math.max(
                0,
                DAY_AP - Math.max(0, state.routeCostSpent()));
        return expectedAp > state.availableAp()
                ? state.directives(state.directives(), expectedAp)
                : state;
    }

    public static CampaignState enterOperation(
            CampaignPackage campaign,
            CampaignState state,
            String startNodeId) {
        if (!"operation".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能在准备阶段完成准备");
        }
        CampaignPackage.Task task = requireTask(campaign, state.taskId());
        if (task == null) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TASK_REQUIRED",
                    "准备阶段必须选定一项委托");
        }
        if (state.availableAp() < 0) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "准备阶段超出行动预算");
        }
        return state.route(
                startNodeId,
                state.routeCostSpent(),
                Math.max(0, DAY_AP - state.routeCostSpent()));
    }

    public static CampaignState stepIntoPreparedCell(
            CampaignPackage campaign,
            CampaignState state,
            String routeId) {
        if (!Set.of("preparation", "operation").contains(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能在准备或作战前段选择一项走访");
        }
        CampaignPackage.Route route = requireRoute(campaign, routeId);
        if (route == null || !"preparation".equals(route.kind())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_KIND_INVALID",
                    "只能进入准备走访格");
        }
        CampaignPackage.Task task = requireTask(campaign, state.taskId());
        if (task == null
                || (!route.taskId().isBlank()
                && !task.taskId().equals(route.taskId()))) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_TASK_MISMATCH",
                    "走访格不属于当前委托");
        }
        if (state.availableAp() < route.cost()) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "走访费用超出行动预算");
        }
        return state
                .selectedPreparation(route.routeId())
                .route(
                        route.nodeId(),
                        state.routeCostSpent() + route.cost(),
                        state.availableAp() - route.cost());
    }

    public static CampaignState chooseOperation(
            CampaignPackage campaign,
            CampaignState state,
            String routeId) {
        if (!"operation".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能作战阶段选择探索路线");
        }
        CampaignPackage.Route route = requireRoute(campaign, routeId);
        if (route == null) {
            throw new CampaignRuleException("CAMPAIGN_ROUTE_UNKNOWN", "探索路线不存在");
        }
        if (!"operation".equals(route.kind())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_KIND_INVALID",
                    "所选路线不是作战路线");
        }
        CampaignPackage.Task task = requireTask(campaign, state.taskId());
        if (task == null) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TASK_REQUIRED",
                    "作战阶段需要对应的委托");
        }
        if (!route.taskId().isBlank() && !task.taskId().equals(route.taskId())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_ROUTE_TASK_MISMATCH",
                    "路线不属于当前委托");
        }
        if (state.routeCostSpent() + route.cost() > DAY_AP) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "作战路线与任务合计超出行动预算");
        }
        if (!route.nextNodeId().isBlank()) {
            return state
                    .selectedOperation(route.routeId())
                    .route(
                            route.nodeId(),
                            state.routeCostSpent() + route.cost(),
                            DAY_AP - state.routeCostSpent() - route.cost());
        }
        return state
                .selectedOperation(route.routeId())
                .route(
                        route.nodeId(),
                        state.routeCostSpent() + route.cost(),
                        DAY_AP - state.routeCostSpent() - route.cost());
    }

    public static CampaignState enterStronghold(
            CampaignPackage campaign,
            CampaignState state,
            String strongholdNodeId) {
        if (!"operation".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只有作战结束后才能进入据点");
        }
        int nextAp = Math.max(0, DAY_AP - state.routeCostSpent());
        return state.route(strongholdNodeId, state.routeCostSpent(), nextAp)
                .phase("stronghold");
    }

    public static CampaignState queueDirective(
            CampaignPackage campaign,
            CampaignState state,
            String directiveId,
            String timing) {
        if (!"operation".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只能在作战阶段安排指令");
        }
        if (!TIMINGS.contains(timing)) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TIMING_INVALID",
                    "指令时机必须是 before、after 或 until");
        }
        CampaignPackage.Directive directive =
                requireDirective(campaign, directiveId);
        if (directive == null) {
            throw new CampaignRuleException(
                    "CAMPAIGN_DIRECTIVE_UNKNOWN",
                    "指令不存在");
        }
        if (!state.taskId().equals(directive.taskId())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_DIRECTIVE_TASK_MISMATCH",
                    "指令不属于当前委托");
        }
        if (!directive.timings().contains(timing)) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TIMING_UNAVAILABLE",
                    "该指令不支持所选时机");
        }
        if (state.directives().stream()
                .anyMatch(order -> order.directiveId().equals(directiveId))) {
            throw new CampaignRuleException(
                    "CAMPAIGN_DIRECTIVE_DUPLICATE",
                    "同一行动只能安排一次");
        }
        if (directive.cost() > DAY_AP) {
            throw new CampaignRuleException(
                    "CAMPAIGN_AP_EXCEEDED",
                    "指令费用超出行动预算");
        }
        List<CampaignState.DirectiveOrder> orders = new ArrayList<>(
                state.directives());
        orders.add(new CampaignState.DirectiveOrder(
                directiveId,
                timing,
                directive.cost(),
                "queued",
                0));
        return state.directives(orders, Math.max(0, state.availableAp() - directive.cost()));
    }

    public static CampaignState resolveDirective(
            CampaignPackage campaign,
            CampaignState state,
            String directiveId,
            int turn) {
        CampaignPackage.Directive directive =
                requireDirective(campaign, directiveId);
        if (directive == null) {
            throw new CampaignRuleException(
                    "CAMPAIGN_DIRECTIVE_UNKNOWN",
                    "指令不存在");
        }
        CampaignState.DirectiveOrder order = state.directives().stream()
                .filter(candidate -> directiveId.equals(candidate.directiveId()))
                .findFirst()
                .orElseThrow(() -> new CampaignRuleException(
                        "CAMPAIGN_DIRECTIVE_NOT_QUEUED",
                        "指令尚未排队"));
        if (!"queued".equals(order.status())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_DIRECTIVE_ALREADY_RESOLVED",
                    "指令已经执行");
        }
        if (order.appliedTurn() != 0 && order.appliedTurn() != turn) {
            throw new CampaignRuleException(
                    "CAMPAIGN_TIMING_MISMATCH",
                    "指令已经绑定到另一拍点");
        }
        List<CampaignState.DirectiveOrder> orders = state.directives().stream()
                .map(candidate -> candidate.directiveId().equals(directiveId)
                        ? new CampaignState.DirectiveOrder(
                                directiveId,
                                candidate.timing(),
                                candidate.cost(),
                                "resolved",
                                turn)
                        : candidate)
                .toList();
        return state.directives(orders, state.availableAp());
    }

    public static String incidenceFor(
            CampaignState state) {
        for (CampaignState.DirectiveOrder order : state.directives()) {
            if (!"resolved".equals(order.status())) {
                continue;
            }
            if ("before".equals(order.timing())) {
                return "early";
            }
            if ("after".equals(order.timing())) {
                return "docked";
            }
            return "lit";
        }
        return "missed";
    }

    public static String timingBonus(
            CampaignPackage.Directive directive,
            String timing) {
        return switch (timing) {
            case "before" -> directive.effectBefore();
            case "after" -> directive.effectAfter();
            case "until" -> directive.effectUntil();
            default -> "";
        };
    }

    public static int timingBonusAmount(
            CampaignPackage.Directive directive,
            String timing) {
        return switch (timing) {
            case "before" -> directive.bonusBefore();
            case "after" -> directive.bonusAfter();
            case "until" -> directive.bonusUntil();
            default -> 0;
        };
    }

    public static CampaignState finishDay(
            CampaignPackage campaign,
            CampaignState state,
            String incidence,
            List<String> recollectionIds) {
        if (!"stronghold".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_PHASE_INVALID",
                    "只有据点活动结束后才能结算战报");
        }
        int day = dayNumber(state);
        CampaignPackage.Task task = requireTask(campaign, state.taskId());
        String reportId = "day-" + day
                + "-report:"
                + (task == null ? "" : task.taskId())
                + ":"
                + state.preparationRouteId()
                + ":"
                + state.operationRouteId()
                + ":"
                + incidence;
        return state.completedDay(
                reportId,
                incidence,
                day,
                state.nextDayTaskId(),
                state.flags(),
                merge(state.recollectionIds(), recollectionIds));
    }

    public static CampaignState nextDay(
            CampaignPackage campaign,
            CampaignState state) {
        if (!"report".equals(state.phase())) {
            throw new CampaignRuleException(
                    "CAMPAIGN_NOT_REPORT",
                    "需要先确认本日战报");
        }
        CampaignPackage.Day next =
                requireDay(campaign, state.reportDay() + 1);
        if (next == null) {
            return state
                    .route(
                            requireDay(campaign, state.reportDay()).finaleNodeId(),
                            state.routeCostSpent(),
                            state.availableAp())
                    .epilogue(epilogueKey(campaign, state.incidence()))
                    .phase("epilogue");
        }
        return state.nextDay(
                "day-" + next.day(),
                "",
                state.epilogueId(),
                state.recollectionIds());
    }

    public static CampaignPackage.Epilogue epilogue(
            CampaignPackage campaign,
            String epilogueId) {
        return campaign.epilogues().stream()
                .filter(epilogue -> epilogue.endingId().equals(epilogueId))
                .findFirst()
                .orElse(null);
    }

    private static String epilogueKey(
            CampaignPackage campaign,
            String incidence) {
        if ("missed".equals(incidence) || "early".equals(incidence)) {
            for (CampaignPackage.Epilogue epilogue : campaign.epilogues()) {
                if ("harbor-closed".equals(epilogue.endingId())) {
                    return epilogue.endingId();
                }
            }
        }
        return campaign.epilogues().isEmpty()
                ? ""
                : campaign.epilogues().get(0).endingId();
    }

    public static List<CampaignPackage.ReportLine> reportLines(
            CampaignPackage campaign,
            String preparation,
            String operation,
            String incidence) {
        return campaign.reports().stream()
                .filter(line -> line.matches(preparation, operation, incidence))
                .toList();
    }

    public static String flagKey(String taskId, String incidence) {
        return "campaign." + taskId + "." + incidence;
    }

    public static String routeFlagKey(String routeId) {
        return "campaign.route." + routeId;
    }

    public static String directiveFlagKey(String directiveId, String timing) {
        return "campaign.directive." + directiveId + "." + timing;
    }

    public static List<String> withFlags(
            List<String> flags,
            String... additions) {
        Set<String> merged = new HashSet<>(flags == null ? List.of() : flags);
        for (String addition : additions) {
            if (addition != null && !addition.isBlank()) {
                merged.add(addition);
            }
        }
        return List.copyOf(merged);
    }

    public static List<String> merge(
            List<String> left,
            List<String> right) {
        Set<String> merged = new HashSet<>(left == null ? List.of() : left);
        merged.addAll(right == null ? List.of() : right);
        return List.copyOf(merged);
    }

    public static Map<String, String> evidence(
            CampaignPackage campaign,
            CampaignState state) {
        Map<String, String> evidence = new HashMap<>();
        evidence.put("preparation", state.preparationRouteId());
        evidence.put("operation", state.operationRouteId());
        evidence.put("incidence", state.incidence());
        evidence.put("task", state.taskId());
        evidence.put("day", String.valueOf(dayNumber(state)));
        CampaignPackage.Directive directive = state.directives().stream()
                .filter(order -> "resolved".equals(order.status()))
                .map(order -> requireDirective(campaign, order.directiveId()))
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        if (directive != null) {
            evidence.put("evidence", directive.evidence());
        }
        return Map.copyOf(evidence);
    }

    public static List<String> taskFlags(
            CampaignState state,
            CampaignPackage.Task task,
            String preparationRouteId,
            String operationRouteId,
            String incidence) {
        return withFlags(
                state.flags(),
                flagKey(task.taskId(), incidence),
                routeFlagKey(preparationRouteId),
                routeFlagKey(operationRouteId));
    }

    public static boolean taskAvailable(
            CampaignPackage.Task task,
            List<String> flags) {
        Set<String> values = new HashSet<>(flags == null ? List.of() : flags);
        if (!task.requiresFlag().isBlank() && !values.contains(task.requiresFlag())) {
            return false;
        }
        return task.excludesFlag().isBlank() || !values.contains(task.excludesFlag());
    }

    public static int dayNumber(CampaignState state) {
        if (state.dayId().startsWith("day-")) {
            try {
                return Integer.parseInt(state.dayId().substring(4));
            } catch (NumberFormatException ignored) {
                return 1;
            }
        }
        return 1;
    }

    public static class CampaignRuleException extends RuntimeException {
        private final String code;

        public CampaignRuleException(String code, String message) {
            super(message);
            this.code = code;
        }

        public String code() {
            return code;
        }
    }
}
