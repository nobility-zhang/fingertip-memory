package com.fingermemory.server.adventure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class CampaignRulesTest {
    private final CampaignPackage campaign = new CampaignPackage(
            new CampaignPackage.Version(1, "campaign-v1"),
            "title",
            List.of(new CampaignPackage.Day(
                    1,
                    "雾港来信",
                    "只够一次走访",
                    "准备",
                    "作战",
                    "据点",
                    "战报",
                    List.of("fog-rescue"),
                    "旅店",
                    "map",
                    "camp",
                    "finale",
                    "",
                    true,
                    List.of())),
            List.of(
                    new CampaignPackage.Task(
                            "fog-rescue",
                            "map",
                            "雾港",
                            "救回学徒",
                            "两封相反便条",
                            "今晚",
                            List.of("灯"),
                            List.of("邮班"),
                            "Ring after we dock.",
                            "靠岸后摇铃",
                            1,
                            2,
                            "",
                            "",
                            "",
                            "",
                            "明日开放邮路"),
                    new CampaignPackage.Task(
                            "post-road",
                            "map",
                            "邮路",
                            "邮车",
                            "闸门",
                            "雾前",
                            List.of("信"),
                            List.of("灯"),
                            "Ring before we dock.",
                            "靠岸前摇铃",
                            1,
                            2,
                            "",
                            "",
                            "campaign.two-ships.until",
                            "",
                            "第三日")),
            List.of(
                    new CampaignPackage.Route(
                            "ferryman", "prepare", "map", "fog-rescue",
                            "问船夫", "辨声", "bell", "铃",
                            1, List.of("tail"), "prepare", "prepare", "",
                            "preparation", false, 1, 1, "event", "bell"),
                    new CampaignPackage.Route(
                            "breakwater", "wait", "map", "fog-rescue",
                            "外堤", "听铃", "bell", "铃",
                            1, List.of("listen"), "wait", "battle", "",
                            "operation", false, 2, 2, "battle", "bell")),
            List.of(
                    new CampaignPackage.Directive(
                            "serin-bell", "fog-rescue", "serin", "对铃",
                            "Ring the bell after we dock.",
                            "靠岸之后",
                            "靠岸后",
                            List.of("before", "after"),
                            1,
                            "早响",
                            "正确",
                            "过久",
                            "失败",
                            "纠正",
                            -2,
                            4,
                            0,
                            "ferryman",
                            "",
                            "Ring after we dock.",
                            "1 AP"),
                    new CampaignPackage.Directive(
                            "lia-lamp", "fog-rescue", "lia", "持灯",
                            "Keep the lamp on until we dock.",
                            "亮到靠岸",
                            "持续",
                            List.of("until"),
                            1,
                            "提前灭",
                            "未照到",
                            "正确",
                            "失败",
                            "纠正",
                            0,
                            2,
                            6,
                            "",
                            "",
                            "Keep until we dock.",
                            "1 AP")),
            List.of(),
            List.of(),
            Map.of());

    @Test
    void startsAtPreparationWithNoTaskSelected() {
        CampaignState state = CampaignRules.start(campaign, "", "");
        assertThat(state.phase()).isEqualTo("preparation");
        assertThat(state.dayId()).isEqualTo("day-1");
        assertThat(state.availableAp()).isZero();
    }

    @Test
    void rejectsAnUnknownTaskAndUnavailableSecondDayTask() {
        CampaignState state = CampaignRules.start(campaign, "", "");
        assertThatThrownBy(() -> CampaignRules.chooseTask(
                campaign,
                state,
                "unknown"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("不存在");
        assertThatThrownBy(() -> CampaignRules.chooseTask(
                campaign,
                state,
                "post-road"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("地图");
    }

    @Test
    void rejectsAnOperationRouteForPreparation() {
        CampaignState state = CampaignRules.chooseTask(
                campaign,
                CampaignRules.start(campaign, "", ""),
                "fog-rescue");
        assertThatThrownBy(() -> CampaignRules.choosePreparation(
                campaign,
                state,
                "breakwater"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("准备走访");
    }

    @Test
    void formationSelectsTwoSeatsAndRejectsUnknownOrDuplicateCompanions() {
        CampaignState state = CampaignRules.chooseTask(
                campaign,
                CampaignRules.start(campaign, "", ""),
                "fog-rescue");
        CampaignState party = CampaignRules.chooseParty(
                campaign,
                state,
                List.of("serin"));
        assertThat(party.partyKeys()).containsExactly("serin");
        assertThatThrownBy(() -> CampaignRules.chooseParty(
                campaign,
                state,
                List.of("serin", "serin")))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("两个");
        assertThatThrownBy(() -> CampaignRules.chooseParty(
                campaign,
                state,
                List.of("unknown")))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("名册");
    }

    @Test
    void selectsTheOperationBranchByRouteId() {
        CampaignState preparation = CampaignRules.choosePreparation(
                campaign,
                CampaignRules.chooseTask(
                        campaign,
                        CampaignRules.start(campaign, "", ""),
                        "fog-rescue"),
                "ferryman");
        CampaignState operation = CampaignRules.chooseOperation(
                campaign,
                preparation,
                "breakwater");
        assertThat(operation.phase()).isEqualTo("operation");
        assertThat(operation.operationRouteId()).isEqualTo("breakwater");
        assertThat(operation.activeNodeId()).isEqualTo("wait");
    }

    @Test
    void gridPreparationStaysOnTheCellAndSpendsItsAp() {
        CampaignState base = CampaignRules.chooseTask(
                campaign,
                CampaignRules.start(campaign, "", ""),
                "fog-rescue");
        CampaignState stepped = CampaignRules.stepIntoPreparedCell(
                campaign,
                base,
                "ferryman");
        assertThat(stepped.phase()).isEqualTo("preparation");
        assertThat(stepped.preparationRouteId()).isEqualTo("ferryman");
        assertThat(stepped.activeNodeId()).isEqualTo("prepare");
        assertThat(stepped.routeCostSpent()).isEqualTo(1);
        assertThat(stepped.availableAp()).isEqualTo(2);
        assertThatThrownBy(() -> CampaignRules.stepIntoPreparedCell(
                campaign,
                stepped,
                "breakwater"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("走访");
    }

    @Test
    void aGridOperationSpendsApAndLandsOnItsEncounterCell() {
        CampaignState state = CampaignRules.choosePreparation(
                campaign,
                CampaignRules.chooseTask(
                        campaign,
                        CampaignRules.start(campaign, "", ""),
                        "fog-rescue"),
                "ferryman");
        CampaignState stepped = CampaignRules.chooseOperation(
                campaign,
                state,
                "breakwater");
        assertThat(stepped.operationRouteId()).isEqualTo("breakwater");
        assertThat(stepped.activeNodeId()).isEqualTo("wait");
        assertThat(stepped.availableAp()).isEqualTo(1);
    }

    @Test
    void queuesACommandOnceAndEnforcesItsTiming() {
        CampaignState state = CampaignRules.choosePreparation(
                campaign,
                CampaignRules.chooseTask(
                        campaign,
                        CampaignRules.start(campaign, "", ""),
                        "fog-rescue"),
                "ferryman");
        state = CampaignRules.enterOperation(campaign, state, "map");
        CampaignState queued = CampaignRules.queueDirective(
                campaign,
                state,
                "serin-bell",
                "after");
        assertThat(queued.availableAp()).isEqualTo(1);
        assertThat(queued.directives()).hasSize(1);
        assertThatThrownBy(() -> CampaignRules.queueDirective(
                campaign,
                queued,
                "serin-bell",
                "after"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("一次");
        assertThatThrownBy(() -> CampaignRules.queueDirective(
                campaign,
                queued,
                "serin-bell",
                "until"))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("不支持");
    }

    @Test
    void resolvesDirectiveAndDerivesCorrectIncidence() {
        CampaignState queued = CampaignRules.queueDirective(
                campaign,
                CampaignRules.enterOperation(
                        campaign,
                        CampaignRules.choosePreparation(
                                campaign,
                                CampaignRules.chooseTask(
                                        campaign,
                                        CampaignRules.start(campaign, "", ""),
                                        "fog-rescue"),
                                "ferryman"),
                        "map"),
                "serin-bell",
                "after");
        CampaignState resolved = CampaignRules.resolveDirective(
                campaign,
                queued,
                "serin-bell",
                1);
        assertThat(resolved.directives().getFirst().status()).isEqualTo("resolved");
        assertThat(CampaignRules.timingBonusAmount(
                campaign.directives().get(0),
                "after")).isEqualTo(4);
    }

    @Test
    void blocksTheNextDayUntilReportIsConfirmed() {
        CampaignState dayOne = CampaignRules.start(campaign, "", "");
        assertThatThrownBy(() -> CampaignRules.nextDay(campaign, dayOne))
                .isInstanceOf(CampaignRules.CampaignRuleException.class)
                .hasMessageContaining("战报");
    }
}
