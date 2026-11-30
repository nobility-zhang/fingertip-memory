package com.fingermemory.server.adventure;

import java.util.List;

public record CampaignState(
        int schemaVersion,
        String rulesVersion,
        String dayId,
        String phase,
        String preparationRouteId,
        String operationRouteId,
        String taskId,
        String activeNodeId,
        int nextNodeVersion,
        int routeCostSpent,
        int availableAp,
        List<String> partyKeys,
        List<DirectiveOrder> directives,
        List<String> flags,
        String reportId,
        String incidence,
        int reportDay,
        String nextDayTaskId,
        String epilogueId,
        List<String> recollectionIds) {

    public static CampaignState empty() {
        return new CampaignState(
                1,
                "campaign-v1",
                "",
                "preparation",
                "",
                "",
                "",
                "",
                0,
                0,
                0,
                List.of(),
                List.of(),
                List.of(),
                "",
                "",
                0,
                "",
                "",
                List.of());
    }

    public CampaignState {
        dayId = dayId == null ? "" : dayId;
        phase = phase == null ? "title" : phase;
        preparationRouteId = preparationRouteId == null ? "" : preparationRouteId;
        operationRouteId = operationRouteId == null ? "" : operationRouteId;
        taskId = taskId == null ? "" : taskId;
        activeNodeId = activeNodeId == null ? "" : activeNodeId;
        partyKeys = List.copyOf(partyKeys == null ? List.of() : partyKeys);
        directives = List.copyOf(directives == null ? List.of() : directives);
        flags = List.copyOf(flags == null ? List.of() : flags);
        reportId = reportId == null ? "" : reportId;
        incidence = incidence == null ? "" : incidence;
        nextDayTaskId = nextDayTaskId == null ? "" : nextDayTaskId;
        epilogueId = epilogueId == null ? "" : epilogueId;
        recollectionIds = List.copyOf(recollectionIds == null ? List.of() : recollectionIds);
    }

    public record DirectiveOrder(
            String directiveId,
            String timing,
            int cost,
            String status,
            int appliedTurn) {

        public DirectiveOrder {
            directiveId = directiveId == null ? "" : directiveId;
            timing = timing == null ? "" : timing;
            status = status == null ? "queued" : status;
        }
    }

    public CampaignState phase(String nextPhase) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                nextPhase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState selectedTask(String nextTaskId) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                nextTaskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState party(List<String> nextPartyKeys) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                nextPartyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState selectedPreparation(String nextRouteId) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                nextRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState preparationResolvedRoute(
            String nextRouteNodeId) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                nextRouteNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState selectedOperation(String nextRouteId) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                nextRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState route(String nextNodeId, int nextCostSpent, int nextAp) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                nextNodeId,
                nextNodeVersion,
                nextCostSpent,
                nextAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState atNode(String nextNodeId) {
        return atNode(nextNodeId, nextNodeVersion + 1);
    }

    public CampaignState atNode(String nextNodeId, int nextStoryVersion) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                nextNodeId,
                nextStoryVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState directives(
            List<DirectiveOrder> nextDirectives,
            int nextAp) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                nextAp,
                partyKeys,
                nextDirectives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState completedDay(
            String nextReportId,
            String nextIncidence,
            int completedDay,
            String nextTaskId,
            List<String> nextFlags,
            List<String> nextRecollections) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                "report",
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                nextFlags,
                nextReportId,
                nextIncidence,
                completedDay,
                nextTaskId,
                epilogueId,
                nextRecollections);
    }

    public CampaignState nextDay(
            String nextDayId,
            String nextTaskId,
            String nextEpilogueId,
            List<String> nextRecollections) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                nextDayId,
                "preparation",
                "",
                "",
                nextTaskId,
                "",
                0,
                0,
                0,
                List.of(),
                List.of(),
                flags,
                reportId,
                incidence,
                reportDay,
                "",
                nextEpilogueId,
                nextRecollections);
    }

    public CampaignState flags(List<String> nextFlags) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                nextFlags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }

    public CampaignState epilogue(String nextEpilogueId) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                incidence,
                reportDay,
                nextDayTaskId,
                nextEpilogueId,
                recollectionIds);
    }

    public CampaignState incidence(String nextIncidence) {
        return new CampaignState(
                schemaVersion,
                rulesVersion,
                dayId,
                phase,
                preparationRouteId,
                operationRouteId,
                taskId,
                activeNodeId,
                nextNodeVersion,
                routeCostSpent,
                availableAp,
                partyKeys,
                directives,
                flags,
                reportId,
                nextIncidence,
                reportDay,
                nextDayTaskId,
                epilogueId,
                recollectionIds);
    }
}
