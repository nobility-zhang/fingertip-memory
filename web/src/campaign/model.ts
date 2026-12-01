import type {
  AdventureNodeView,
  AdventureRunView,
  CampaignDirectiveView,
  CampaignPhase,
  CampaignReportView,
  CampaignRouteView,
  CampaignTaskView,
  CampaignView,
} from '../api/contracts';
import { campaignForRun } from './runtime';

export type CampaignStepKind =
  | 'title'
  | 'map'
  | 'preparation'
  | 'route'
  | 'directive'
  | 'story'
  | 'battle'
  | 'stronghold'
  | 'report'
  | 'epilogue'
  | 'legacy';

export interface CampaignStep {
  kind: CampaignStepKind;
  label: string;
  detail: string;
  actionable: boolean;
}

export interface CampaignTaskSignal {
  task: CampaignTaskView;
  recommended: boolean;
  reason: string;
}

export interface CampaignOrderPreview {
  directive: CampaignDirectiveView;
  timing: 'before' | 'after' | 'until';
  result: string;
  cost: number;
}

export const CAMPAIGN_PHASE_ORDER: CampaignPhase[] = [
  'preparation',
  'operation',
  'stronghold',
  'report',
];

export function campaignStep(
  campaignInput: CampaignView | undefined,
  run: AdventureRunView,
): CampaignStep {
  const campaign = campaignInput ?? campaignForRun(run);
  const node = run.currentNode;
  if (campaign.phase === 'legacy') {
    return {
      kind: 'legacy',
      label: '旧版路线',
      detail: '这本书没有战役元数据，保留原有节点与合法战斗。',
      actionable: node.type !== 'camp',
    };
  }
  if (node.type === 'encounter') {
    return {
      kind: 'battle',
      label: '队伍指令战',
      detail: '先完成学习，再按已排队的拍点执行灯与铃；AP 只在真实行动时扣除。',
      actionable: false,
    };
  }
  switch (campaign.phase) {
    case 'title':
      return {
        kind: 'title',
        label: '标题',
        detail: '从当前存档开始新的行动日。',
        actionable: true,
      };
    case 'preparation':
      const opening = campaignOpeningPending(campaign);
      return {
        kind: opening
          ? 'title'
          : campaign.selectedTaskId === ''
            ? 'route'
            : 'preparation',
        label: opening
          ? '作战桌 · 开场'
          : campaign.selectedTaskId === ''
            ? '作战地图'
            : '准备走访',
        detail: opening
          ? '先读第一封船长便条，再进入今日作战地图。'
          : campaign.selectedTaskId === ''
            ? '先查看地区与委托，再选择今日目标；作战阶段用战棋格推进。'
            : '已固定目标；本日可以安排一次有效走访。',
        actionable: true,
      };
    case 'operation':
      if (campaign.selectedTaskId === ''
          && campaign.preparationRouteId !== '') {
        return {
          kind: 'story',
          label: '调查格',
          detail: '点击地图格进入原剧情，完成走访后再回作战桌。',
          actionable: true,
        };
      }
      return {
        kind: 'route',
        label: campaign.orders.length === 0 ? '分路探索' : '指令确认',
        detail: campaign.orders.length === 0
          ? '在确认前可以重读口信、查看失去的机会。'
          : '指令已排队；进入遭遇后会被冻结。',
        actionable: campaign.orders.length > 0,
      };
    case 'stronghold':
      return {
        kind: 'stronghold',
        label: '据点回访',
        detail: '同一张旅店背景里挑选一位伙伴，或只读回忆。',
        actionable: true,
      };
    case 'report':
      return {
        kind: 'report',
        label: '战报',
        detail: '自动汇总已处理与错过的委托，并说明明日地图变化。',
        actionable: true,
      };
    case 'epilogue':
      return {
        kind: 'epilogue',
        label: '结局',
        detail: '最终回信随结局收入回忆册。',
        actionable: true,
      };
    case 'completed':
      return {
        kind: 'epilogue',
        label: '已通关',
        detail: '可以继续下一本，或开启同书新周目。',
        actionable: true,
      };
    default:
      return {
        kind: 'story',
        label: '剧情',
        detail: '阅读原文，确认下一步。',
        actionable: true,
      };
  }
}

export function campaignOpeningPending(campaign: CampaignView): boolean {
  return campaign.phase === 'title'
    || (campaign.phase === 'preparation'
      && campaign.selectedTaskId === ''
      && campaign.activeRouteNodeId === '');
}

export function campaignPhaseLabel(phase: CampaignPhase): string {
  switch (phase) {
    case 'preparation':
      return '准备';
    case 'operation':
      return '作战';
    case 'stronghold':
      return '据点';
    case 'report':
      return '战报';
    case 'epilogue':
      return '结局';
    case 'completed':
      return '已通关';
    case 'legacy':
      return '旧存档';
    default:
      return '标题';
  }
}

export function taskSignal(
  task: CampaignTaskView,
  flags: readonly string[],
): CampaignTaskSignal {
  const flagSet = new Set(flags);
  return {
    task,
    recommended:
      !task.recommendedFlag
      || flagSet.has(task.recommendedFlag),
    reason: !task.available
      ? task.unavailableReason
      : task.recommendedFlag
        ? task.mapDelta || '与昨日情报相连'
        : '本日独立开放',
  };
}

export function routeAvailability(
  route: CampaignRouteView,
  apRemaining: number,
): { disabled: boolean; reason: string } {
  if (route.cost > apRemaining) {
    return {
      disabled: true,
      reason: `需要 ${route.cost} AP，当前只剩 ${apRemaining}`,
    };
  }
  return { disabled: false, reason: '' };
}

export function orderPreview(
  directive: CampaignDirectiveView,
): Array<CampaignOrderPreview> {
  return directive.timings.map((timing) => ({
    directive,
    timing,
    cost: directive.cost,
    result:
      timing === 'before'
        ? directive.effectBefore
        : timing === 'after'
          ? directive.effectAfter
          : directive.effectUntil,
  }));
}

export function reportHasMissed(report: CampaignReportView | null): boolean {
  return report !== null && report.missed.length > 0;
}

export function isAdjacentGridCell(
  from: CampaignRouteView | undefined,
  to: CampaignRouteView,
): boolean {
  if (from === undefined) {
    return true;
  }
  return (Math.abs(from.row - to.row) === 1
      && Math.abs(from.column - to.column) <= 1)
    || (Math.abs(from.column - to.column) === 1
      && Math.abs(from.row - to.row) <= 1);
}

export function routeCellKindLabel(
  cellType: CampaignRouteView['cellType'],
): string {
  switch (cellType) {
    case 'start':
      return '出发点';
    case 'battle':
      return '战斗格';
    case 'treasure':
      return '宝藏格';
    case 'supply':
      return '补给格';
    case 'goal':
      return '终点格';
    default:
      return '事件格';
  }
}

export function currentNodeCanAdvance(node: AdventureNodeView): boolean {
  return node.type === 'dialogue'
    || node.type === 'explore'
    || node.type === 'camp';
}

export function campaignCanQueue(
  campaign: CampaignView,
  directiveId: string,
): boolean {
  const directive = campaign.directives.find(
    (item) => item.directiveId === directiveId,
  );
  return campaign.phase === 'operation'
    && directive?.inParty === true
    && campaign.orders.every((order) => order.directiveId !== directiveId)
    && !campaign.orders.some((order) => order.status === 'resolved');
}
