import type {
  AdventureNodeView,
  AdventureRunView,
  CampaignView,
} from '../api/contracts';

export function legacyCampaign(run: AdventureRunView): CampaignView {
  return {
    rulesVersion: 'legacy',
    dayId: '',
    day: 0,
    dayTitle: run.title,
    phase: run.status === 'completed' ? 'completed' : 'legacy',
    briefing: '',
    preparationText: '',
    operationText: '',
    strongholdText: '',
    journalPlace: '暖灯旅店',
    apMax: 0,
    apUsed: 0,
    apRemaining: 0,
    selectedTaskId: '',
    preparationRouteId: '',
    operationRouteId: '',
    activeRouteNodeId: run.currentNode.nodeId,
    partyKeys: [],
    availablePartyKeys: [],
    tasks: [],
    preparations: [],
    operations: [],
    directives: [],
    orders: [],
    incidence: '',
    report: null,
    endingId: '',
    endingTitle: '',
    letterText: '',
    letterTranslation: '',
    recollections: [],
    flags: [],
  };
}

export function campaignForRun(
  run: AdventureRunView,
  node: AdventureNodeView = run.currentNode,
): CampaignView {
  return run.campaign === undefined
    ? {
        ...legacyCampaign(run),
        activeRouteNodeId: node.nodeId,
      }
    : run.campaign;
}
