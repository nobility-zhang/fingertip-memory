import { describe, expect, it } from 'vitest';
import type { AdventureRunView, CampaignView } from '../api/contracts';
import type { CampaignDirectiveView } from '../api/contracts';
import {
  campaignCanQueue,
  campaignOpeningPending,
  campaignStep,
  orderPreview,
  routeAvailability,
  taskSignal,
} from './model';

function campaign(overrides: Partial<CampaignView> = {}): CampaignView {
  return {
    rulesVersion: 'campaign-v1',
    dayId: 'day-1',
    day: 1,
    dayTitle: '雾港来信',
    phase: 'preparation',
    briefing: '今晚只够救一艘船。',
    preparationText: '先走访。',
    operationText: '再分路。',
    strongholdText: '回旅店。',
    journalPlace: '暖灯旅店',
    apMax: 3,
    apUsed: 0,
    apRemaining: 3,
    selectedTaskId: '',
    preparationRouteId: '',
    operationRouteId: '',
    activeRouteNodeId: 'harbor.day1-map',
      partyKeys: [],
      availablePartyKeys: [],
    tasks: [{
      taskId: 'fog-rescue',
      regionId: 'fog-breakwater',
      title: '雾中失踪的送信学徒',
      brief: '两封便条',
      deadline: '今晚',
      rewards: ['学徒'],
      missed: ['邮路'],
      sourceText: 'Ring the bell after we dock.',
      sourceTranslation: '靠岸后摇铃。',
      preparationCost: 1,
      operationCost: 2,
      recommendedFlag: 'campaign.two-ships.until',
      mapDelta: '明日开放两条委托',
      available: true,
      unavailableReason: '',
    }],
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
    ...overrides,
  };
}

function run(overrides: Partial<AdventureRunView> = {}): AdventureRunView {
  return {
    id: 'run',
    installationId: 'installation',
    namespace: 'fm.official',
    bookId: 'fog-harbor',
    contentVersion: '1.0.0',
    contentHash: 'a'.repeat(64),
    title: '雾港来信',
    seriesId: 'starlight-brigade',
    companionKey: 'lia',
    status: 'active',
    runVersion: 3,
    sessionId: 'session',
    currentNode: {
      nodeId: 'harbor.depart',
      chapterId: 'fog-day-1',
      type: 'choice',
      title: '码头',
      speaker: '旅伴',
      text: '两条路。',
      choices: [],
    },
    deck: [],
    unlockedCharacters: ['lia', 'serin'],
    flags: {},
    createdAtMs: 1,
    updatedAtMs: 2,
    ...overrides,
  };
}

describe('campaign model', () => {
  it('uses task selection and actual node type to describe the next action', () => {
    expect(campaignStep(campaign(), run()).kind).toBe('route');
    expect(campaignStep(
      campaign({ selectedTaskId: 'fog-rescue' }),
      run(),
    ).kind).toBe('preparation');
    expect(campaignStep(
      campaign({ phase: 'operation' }),
      run(),
    ).kind).toBe('route');
    expect(campaignStep(
      campaign({ phase: 'operation' }),
      run({
        currentNode: {
          ...run().currentNode,
          type: 'encounter',
        },
      }),
    ).kind).toBe('battle');
  });

  it('keeps the first-day opening distinct from the task map', () => {
    const opening = campaign({
      activeRouteNodeId: '',
    });
    expect(campaignOpeningPending(opening)).toBe(true);
    expect(campaignStep(opening, run()).kind).toBe('title');

    expect(campaignOpeningPending(campaign())).toBe(false);
    expect(campaignStep(campaign(), run()).kind).toBe('route');
    expect(campaignOpeningPending(campaign({ day: 2 }))).toBe(false);
  });

  it('explains why a route cannot be taken', () => {
    expect(routeAvailability({
      routeId: 'lighthouse',
      nodeId: 'harbor.prepare-lighthouse',
      label: '灯塔',
      hint: '',
      kind: 'preparation',
      cost: 2,
      clues: [],
      sourceText: '',
      sourceTranslation: '',
      row: 1,
      column: 1,
      cellType: 'event',
      icon: 'lamp',
    }, 1)).toEqual({
      disabled: true,
      reason: '需要 2 AP，当前只剩 1',
    });
  });

  it('derives a truthful preview for every supported timing', () => {
    const directive: CampaignDirectiveView = {
      directiveId: 'serin-bell',
      companionKey: 'serin',
      label: '对铃',
      commandText: 'Ring the bell after we dock.',
      commandMeaning: '靠岸后摇铃。',
      timingLabel: '靠岸后',
      timings: ['before', 'after'],
      cost: 1,
      effectBefore: '引来雾灵',
      effectAfter: '放下跳板',
      effectUntil: '盖住尾音',
      evidence: 'after we dock',
      apLabel: '1 AP',
      inParty: true,
    };
    expect(orderPreview(directive)).toEqual([
      {
        directive,
        timing: 'before',
        cost: 1,
        result: '引来雾灵',
      },
      {
        directive,
        timing: 'after',
        cost: 1,
        result: '放下跳板',
      },
    ]);
    expect(campaignCanQueue(campaign({
      phase: 'operation',
      directives: [directive],
    }), 'serin-bell')).toBe(true);
  });

  it('flags a task as recommended only when the saved flags agree', () => {
    expect(taskSignal(campaign().tasks[0]!, ['campaign.two-ships.until']))
      .toMatchObject({ recommended: true });
    expect(taskSignal(campaign().tasks[0]!, []))
      .toMatchObject({ recommended: false });
  });
});
