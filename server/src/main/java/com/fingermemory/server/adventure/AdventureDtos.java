package com.fingermemory.server.adventure;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public final class AdventureDtos {
    private AdventureDtos() {
    }

    public record StartRequest(
            @NotBlank @Size(max = 36) String installationId,
            @NotBlank @Size(max = 128) String companionKey,
            @Size(max = 36) String sourceCompletionId,
            boolean reduceMotion) {
    }

    public record UpgradeRequest(
            @NotBlank @Size(max = 36) String installationId) {
    }

    public record ReplayRequest(
            @NotBlank @Size(max = 128) String companionKey,
            @Min(0) long expectedVersion) {
    }

    public record ActionRequest(
            @Min(0) long expectedVersion,
            @NotBlank
            @Pattern(regexp = "^(advance|choose|resolve-encounter|claim-reward|select-companion|select-party|complete|begin-day|select-task|select-route|start-operation|enter-stronghold|queue-directive|finish-day|next-day|open-epilogue)$")
            String action,
            @Size(max = 128) String choiceId,
            @Size(max = 36) String battleId,
            @Size(max = 128) String companionKey,
            @Size(max = 128) String routeId,
            @Size(max = 128) String directiveId,
            @Size(max = 16) String timing,
            @Size(max = 128) String incidence,
            @Size(max = 128) String reportId,
            @Size(max = 4) List<@Size(max = 128) String> partyKeys) {
    }

    public record CampaignDirectiveView(
            String directiveId,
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
            String evidence,
            String apLabel,
            boolean inParty) {
    }

    public record CampaignRouteView(
            String routeId,
            String nodeId,
            String label,
            String hint,
            String kind,
            int cost,
            List<String> clues,
            String sourceText,
            String sourceTranslation,
            int row,
            int column,
            String cellType,
            String icon) {
    }

    public record CampaignTaskView(
            String taskId,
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
            String mapDelta,
            boolean available,
            String unavailableReason) {
    }

    public record CampaignReport(
            String reportId,
            int day,
            String taskId,
            String preparationRouteId,
            String operationRouteId,
            String incidence,
            String sourceText,
            String sourceTranslation,
            String letterText,
            String letterTranslation,
            List<String> effects,
            List<String> missed,
            String nextDayTaskId,
            String nextDayPreview) {
    }

    public record CampaignView(
            String rulesVersion,
            String dayId,
            int day,
            String dayTitle,
            String phase,
            String briefing,
            String preparationText,
            String operationText,
            String strongholdText,
            String journalPlace,
            int apMax,
            int apUsed,
            int apRemaining,
            String selectedTaskId,
            String preparationRouteId,
            String operationRouteId,
            String activeRouteNodeId,
            List<String> partyKeys,
            List<String> availablePartyKeys,
            List<CampaignTaskView> tasks,
            List<CampaignRouteView> preparations,
            List<CampaignRouteView> operations,
            List<CampaignDirectiveView> directives,
            List<AdventureDtos.CampaignOrderView> orders,
            String incidence,
            CampaignReport report,
            String endingId,
            String endingTitle,
            String letterText,
            String letterTranslation,
            List<String> recollections,
            List<String> flags) {
    }

    public record CampaignOrderView(
            String directiveId,
            String timing,
            int cost,
            String status,
            int appliedTurn,
            String resultText) {
    }

    public record Choice(
            String choiceId,
            String label) {
    }

    public record Stage(
            String sceneId,
            String focus,
            String lia,
            String serin,
            String prop,
            String light,
            String command) {
    }

    public record Line(
            String lineId,
            String speaker,
            String portraitCharacterId,
            String text,
            Stage stage,
            String sound) {
    }

    public record Node(
            String nodeId,
            String chapterId,
            String type,
            String title,
            String speaker,
            String text,
            String encounterId,
            String portraitCharacterId,
            String sceneId,
            String costumeId,
            String encounterName,
            String encounterDescription,
            List<Choice> choices,
            List<Line> lines) {
    }

    public record Dialogue(
            String welcome,
            String again,
            String rest,
            String training,
            String practice,
            String result) {
    }

    public record Skill(
            String name,
            String description,
            String type,
            int amount) {
    }

    public record Character(
            String characterKey,
            String installationId,
            String name,
            String epithet,
            String description,
            int age,
            String defaultCostumeId,
            Map<String, Map<String, String>> costumes,
            Dialogue dialogue,
            Skill skill) {
    }

    public record Scene(
            String sceneId,
            String name,
            String background,
            String battleTheme,
            String ambientKey) {
    }

    public record RewardChoice(
            String choiceId,
            String cardDefinitionId,
            String name,
            String description) {
    }

    public record RewardOffer(
            String offerId,
            String nodeId,
            List<RewardChoice> choices) {
    }

    public record Run(
            String id,
            String installationId,
            String namespace,
            String bookId,
            String contentVersion,
            String contentHash,
            String title,
            String seriesId,
            String companionKey,
            String status,
            long runVersion,
            String sessionId,
            String battleId,
            Node currentNode,
            List<String> deck,
            List<String> unlockedCharacters,
            List<Character> characters,
            List<Scene> scenes,
            String sourceCompletionId,
            RewardOffer rewardOffer,
            CampaignView campaign,
            Map<String, Boolean> flags,
            long createdAtMs,
            long updatedAtMs) {
    }

    public record StartResult(
            String outcome,
            Run run) {
    }

    public record ActionResult(
            String outcome,
            Run run) {
    }

    public record UpgradeResult(
            String outcome,
            Run run) {
    }

    public record Encounter(
            String outcome,
            String battleId,
            String runId,
            long runVersion) {
    }

    public record Recollection(
            String key,
            String namespace,
            String bookId,
            String chapterId,
            String title,
            String speaker,
            String text,
            long unlockedAtMs) {
    }

    public record Completion(
            String id,
            String runId,
            String namespace,
            String bookId,
            String seriesId,
            String contentVersion,
            String contentHash,
            String endingId,
            String endingTitle,
            String endingText,
            Map<String, Boolean> inheritedFlags,
            long completedAtMs) {
    }
}
